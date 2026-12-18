package com.bracu.fraudgraph.service;

import com.bracu.fraudgraph.domain.AlertRecord;
import com.bracu.fraudgraph.domain.CaseExport;
import com.bracu.fraudgraph.domain.CaseRecord;
import com.bracu.fraudgraph.domain.CaseSnapshot;
import com.bracu.fraudgraph.domain.ReviewRecord;
import com.bracu.fraudgraph.repository.AlertRecordRepository;
import com.bracu.fraudgraph.repository.CaseExportRepository;
import com.bracu.fraudgraph.repository.CaseRecordRepository;
import com.bracu.fraudgraph.repository.ReviewRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** F5 acceptance checks. The four repositories are Mockito fakes. */
@ExtendWith(MockitoExtension.class)
class ExportServiceTest {

    private static final ZoneId DHAKA = ZoneId.of("Asia/Dhaka");

    @Mock CaseRecordRepository caseRepository;
    @Mock AlertRecordRepository alertRepository;
    @Mock ReviewRecordRepository reviewRepository;
    @Mock CaseExportRepository exportRepository;

    private final CaseReportRenderer renderer = new CaseReportRenderer();
    private ExportService service;

    @BeforeEach
    void setUp() {
        // 08:30 UTC = 14:30 in Dhaka
        Clock fixed = Clock.fixed(Instant.parse("2026-12-18T08:30:00Z"), DHAKA);
        service = new ExportService(caseRepository, alertRepository, reviewRepository,
                exportRepository, renderer, fixed);
    }

    private static CaseRecord caseWith(String... alertIds) {
        CaseRecord c = new CaseRecord();
        c.setId("c1");
        c.setTitle("Rapid forwarding ring");
        c.setStatus("Under Review");
        c.setAssignedReviewer("investigator");
        c.setCreatedAt(LocalDateTime.of(2026, 12, 1, 9, 0));
        c.setAlertIds(List.of(alertIds));
        return c;
    }

    private static AlertRecord alert(String id, String rule, int version, String limit, String txId) {
        AlertRecord a = new AlertRecord();
        a.setId(id);
        a.setRuleName(rule);
        a.setRuleVersion(version);
        a.setRuleLimit(new BigDecimal(limit));
        a.setSupportingTransactionId(txId);
        a.setReason("reason of " + id);
        a.setCreatedAt(Instant.parse("2026-12-01T02:00:00Z"));   // 08:00 in Dhaka
        return a;
    }

    private static ReviewRecord decision(String text, String reason, LocalDateTime at) {
        ReviewRecord r = new ReviewRecord();
        r.setCaseId("c1");
        r.setDecision(text);
        r.setReason(reason);
        r.setReviewer("investigator");
        r.setRecordedAt(at);
        return r;
    }

    private void saveReturnsWhatItGets() {
        when(exportRepository.save(any(CaseExport.class))).thenAnswer(call -> call.getArgument(0));
    }

    /** Acceptance: the export holds the supporting transaction IDs, rule versions and decisions. */
    @Test
    void exportHoldsTransactionIdsRuleVersionsAndDecisions() {
        when(caseRepository.findById("c1")).thenReturn(Optional.of(caseWith("a1", "a2", "a3")));
        when(alertRepository.findByIdIn(List.of("a1", "a2", "a3"))).thenReturn(List.of(
                alert("a1", "Quick Onward Transfer", 2, "5", "T101"),
                alert("a2", "Quick Onward Transfer", 2, "5", "T102"),
                alert("a3", "Cycle Detection", 1, "15", "T101")));      // T101 again
        when(reviewRepository.findByCaseIdOrderByRecordedAtAsc("c1")).thenReturn(List.of(
                decision("Escalate", "first look", LocalDateTime.of(2026, 12, 2, 10, 0)),
                decision("Confirm", "second look", LocalDateTime.of(2026, 12, 3, 10, 0))));
        saveReturnsWhatItGets();

        CaseExport export = service.exportCase("c1", "investigator");
        CaseSnapshot s = export.getSnapshot();

        assertEquals(List.of("T101", "T102"), s.transactionIds());            // distinct, in order
        assertEquals(2, s.ruleVersions().size());
        assertEquals("Quick Onward Transfer", s.ruleVersions().get(0).ruleName());
        assertEquals(2, s.ruleVersions().get(0).ruleVersion());
        assertEquals(2, s.ruleVersions().get(0).alertCount());
        assertEquals(1, s.ruleVersions().get(1).ruleVersion());
        assertEquals(List.of("Escalate", "Confirm"),
                s.decisions().stream().map(d -> d.decision()).toList());     // oldest first
        assertEquals(LocalDateTime.of(2026, 12, 1, 8, 0), s.alerts().get(0).raisedAt());
        assertEquals("investigator", export.getGeneratedBy());
        assertEquals(LocalDateTime.of(2026, 12, 18, 14, 30), export.getGeneratedAt());
    }

    /** Acceptance: the report matches the saved case snapshot. */
    @Test
    void savedReportTextIsExactlyTheReportOfTheSavedSnapshot() throws Exception {
        when(caseRepository.findById("c1")).thenReturn(Optional.of(caseWith("a1")));
        when(alertRepository.findByIdIn(List.of("a1")))
                .thenReturn(List.of(alert("a1", "Quick Onward Transfer", 2, "5", "T101")));
        when(reviewRepository.findByCaseIdOrderByRecordedAtAsc("c1"))
                .thenReturn(List.of(decision("Escalate", "x", LocalDateTime.of(2026, 12, 2, 10, 0))));
        saveReturnsWhatItGets();

        CaseExport export = service.exportCase("c1", "investigator");

        String rebuilt = renderer.render(export.getId(), export.getGeneratedAt(),
                export.getGeneratedBy(), export.getSnapshot());
        assertEquals(rebuilt, export.getReportText());

        String expectedHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(export.getReportText().getBytes(StandardCharsets.UTF_8)));
        assertEquals(expectedHash, export.getReportSha256());
        assertTrue(export.getFileName().endsWith(".txt"));
    }

    /** Acceptance: a later change to the alert or rule does not change a saved export. */
    @Test
    void snapshotKeepsOriginalRuleVersionAfterLaterChanges() {
        AlertRecord a1 = alert("a1", "Quick Onward Transfer", 2, "5", "T101");
        when(caseRepository.findById("c1")).thenReturn(Optional.of(caseWith("a1")));
        when(alertRepository.findByIdIn(List.of("a1"))).thenReturn(List.of(a1));
        saveReturnsWhatItGets();

        CaseExport export = service.exportCase("c1", "investigator");

        a1.setRuleVersion(9);                       // the rule is edited afterwards
        a1.setRuleLimit(new BigDecimal("99"));

        assertEquals(2, export.getSnapshot().alerts().get(0).ruleVersion());
        assertEquals(0, new BigDecimal("5").compareTo(export.getSnapshot().alerts().get(0).ruleLimit()));
        assertTrue(export.getReportText().contains("version 2"));
    }

    @Test
    void caseWithoutAlertsOrDecisionsStillExports() {
        CaseRecord empty = caseWith();
        when(caseRepository.findById("c1")).thenReturn(Optional.of(empty));
        saveReturnsWhatItGets();

        CaseExport export = service.exportCase("c1", "investigator");

        assertTrue(export.getSnapshot().alerts().isEmpty());
        assertTrue(export.getSnapshot().transactionIds().isEmpty());
        assertTrue(export.getSnapshot().decisions().isEmpty());
        verify(alertRepository, never()).findByIdIn(any());
    }

    @Test
    void alertThatNoLongerExistsIsReportedNotHidden() {
        when(caseRepository.findById("c1")).thenReturn(Optional.of(caseWith("a1", "ghost")));
        when(alertRepository.findByIdIn(List.of("a1", "ghost")))
                .thenReturn(List.of(alert("a1", "Quick Onward Transfer", 2, "5", "T101")));
        saveReturnsWhatItGets();

        CaseExport export = service.exportCase("c1", "investigator");

        assertEquals(List.of("ghost"), export.getSnapshot().missingAlertIds());
        assertTrue(export.getReportText().contains("no longer found: ghost"));
    }

    @Test
    void unknownCaseIsNotFoundAndNothingIsSaved() {
        when(caseRepository.findById("nope")).thenReturn(Optional.empty());

        assertThrows(ExportNotFoundException.class, () -> service.exportCase("nope", "investigator"));
        verify(exportRepository, never()).save(any());
    }

    @Test
    void unknownExportIsNotFound() {
        when(exportRepository.findById("nope")).thenReturn(Optional.empty());

        assertThrows(ExportNotFoundException.class, () -> service.getExport("nope"));
    }
}
