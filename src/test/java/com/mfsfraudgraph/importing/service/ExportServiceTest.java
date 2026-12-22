package com.mfsfraudgraph.importing.service;

import com.mfsfraudgraph.importing.domain.CaseExport;
import com.mfsfraudgraph.importing.repository.CaseExportRepository;
import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.InvestigationCase;
import com.mfsfraudgraph.model.ReviewEvent;
import com.mfsfraudgraph.repository.AlertRepository;
import com.mfsfraudgraph.repository.InvestigationCaseRepository;
import com.mfsfraudgraph.repository.ReviewEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExportServiceTest {
    @Mock InvestigationCaseRepository caseRepository;
    @Mock AlertRepository alertRepository;
    @Mock ReviewEventRepository reviewRepository;
    @Mock CaseExportRepository exportRepository;
    private ExportService service;

    @BeforeEach
    void setup() {
        service = new ExportService(caseRepository, alertRepository,
                reviewRepository, exportRepository, new CaseReportRenderer());
    }

    @Test
    void missingCaseGivesNotFound() {
        when(caseRepository.findById("missing")).thenReturn(Optional.empty());
        assertThrows(ExportNotFoundException.class,
                () -> service.exportCase("missing", "investigator"));
        verify(exportRepository, never()).save(any());
    }

    @Test
    void exportUsesOriginalInvestigationCaseAndAlertWithSavedReport() {
        InvestigationCase c = new InvestigationCase();
        c.setId("case-1"); c.setTitle("Demonstration investigation");
        c.setDescription("Simulated account cycle");
        c.setAlertIds(List.of("alert-1"));
        c.setStatus("Open");
        c.setAssignedReviewer("investigator");
        c.setCreatedAt(LocalDateTime.parse("2026-11-01T10:00:00"));
        Alert a = new Alert("rule-1", "Cycle", 2, new BigDecimal("500"), true,
                "T001", "Simulated cycle flagged for review", Instant.parse("2026-11-01T04:00:00Z"));
        a.setId("alert-1");
        when(caseRepository.findById("case-1")).thenReturn(Optional.of(c));
        when(alertRepository.findAllById(List.of("alert-1"))).thenReturn(List.of(a));
        when(reviewRepository.findByCaseIdOrderByRecordedAtDesc("case-1"))
                .thenReturn(List.of());
        when(exportRepository.save(any(CaseExport.class))).thenAnswer(inv -> inv.getArgument(0));

        CaseExport result = service.exportCase("case-1", "investigator");
        assertEquals("case-1", result.getCaseId());
        assertEquals("investigator", result.getGeneratedBy());
        assertEquals(List.of("T001"), result.getSnapshot().transactionIds());
        assertEquals(2, result.getSnapshot().alerts().get(0).ruleVersion());
        assertTrue(result.getReportText().contains("MFS FRAUDGRAPH - CASE SUMMARY REPORT"));
        assertTrue(result.getReportText().contains("Simulated cycle flagged for review"));
        assertEquals(64, result.getReportSha256().length());
        verify(exportRepository).save(any(CaseExport.class));
    }

    @Test
    void decisionsAreSavedOldestFirstEvenIfRepositoryReturnsNewestFirst() {
        InvestigationCase c = new InvestigationCase();
        c.setId("case-2"); c.setTitle("Demo"); c.setAlertIds(List.of());
        ReviewEvent earlier = new ReviewEvent();
        earlier.setDecision("Open"); earlier.setReviewer("A"); earlier.setReason("Review");
        earlier.setRecordedAt(LocalDateTime.parse("2026-11-01T10:00:00"));
        ReviewEvent later = new ReviewEvent();
        later.setDecision("Escalate"); later.setReviewer("B"); later.setReason("More context");
        later.setRecordedAt(LocalDateTime.parse("2026-11-02T10:00:00"));
        when(reviewRepository.findByCaseIdOrderByRecordedAtDesc("case-2"))
                .thenReturn(List.of(later, earlier));
        assertEquals("Open", service.buildSnapshot(c).decisions().get(0).decision());
        assertEquals("Escalate", service.buildSnapshot(c).decisions().get(1).decision());
    }

    @Test
    void missingAlertsAreRecordedRatherThanInvented() {
        InvestigationCase c = new InvestigationCase();
        c.setId("case-3"); c.setAlertIds(List.of("not-present"));
        when(alertRepository.findAllById(List.of("not-present"))).thenReturn(List.of());
        assertEquals(List.of("not-present"), service.buildSnapshot(c).missingAlertIds());
    }
}
