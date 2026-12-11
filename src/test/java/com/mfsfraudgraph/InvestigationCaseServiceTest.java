package com.mfsfraudgraph;

import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.InvestigationCase;
import com.mfsfraudgraph.repository.AlertRepository;
import com.mfsfraudgraph.repository.InvestigationCaseRepository;
import com.mfsfraudgraph.service.InvestigationCaseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvestigationCaseServiceTest {

    @Mock
    private InvestigationCaseRepository caseRepository;

    @Mock
    private AlertRepository alertRepository;

    @InjectMocks
    private InvestigationCaseService caseService;

    private Alert alert;

    @BeforeEach
    void setUp() {
        alert = new Alert();
        alert.setId("alert-1");
        alert.setRuleName("Fast Onward Transfer");
        alert.setRuleVersion(1);
        alert.setSupportingTransactionId("T1");
        alert.setReason("Synthetic test alert");
    }

    @Test
    void createsCaseFromExistingAlertAndAssignsReviewer() {
        when(alertRepository.findAllById(List.of("alert-1"))).thenReturn(List.of(alert));
        when(caseRepository.save(any(InvestigationCase.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InvestigationCase result = caseService.createCase(
                "Transfer review", "Check linked activity", List.of("alert-1"), "reviewer1"
        );

        assertEquals("Transfer review", result.getTitle());
        assertEquals(List.of("alert-1"), result.getAlertIds());
        assertEquals("reviewer1", result.getAssignedReviewer());
        assertEquals(InvestigationCase.OPEN, result.getStatus());
        verify(caseRepository).save(any(InvestigationCase.class));
    }

    @Test
    void rejectsCaseWithoutAlerts() {
        assertThrows(IllegalArgumentException.class,
                () -> caseService.createCase("Case", "", List.of(), "reviewer1"));
        verify(caseRepository, never()).save(any());
    }

    @Test
    void rejectsUnknownAlertId() {
        when(alertRepository.findAllById(List.of("missing"))).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> caseService.createCase("Case", "", List.of("missing"), "reviewer1"));
        verify(caseRepository, never()).save(any());
    }

    @Test
    void rejectsMissingReviewer() {
        assertThrows(IllegalArgumentException.class,
                () -> caseService.createCase("Case", "", List.of("alert-1"), " "));
    }

    @Test
    void movesCaseFromOpenToUnderReview() {
        InvestigationCase item = existingCase(InvestigationCase.OPEN);
        when(caseRepository.findById("case-1")).thenReturn(Optional.of(item));
        when(caseRepository.save(any(InvestigationCase.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InvestigationCase result = caseService.updateStatus(
                "case-1", InvestigationCase.UNDER_REVIEW, null
        );

        assertEquals(InvestigationCase.UNDER_REVIEW, result.getStatus());
    }

    @Test
    void rejectsClosingWithoutReason() {
        InvestigationCase item = existingCase(InvestigationCase.UNDER_REVIEW);
        when(caseRepository.findById("case-1")).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class,
                () -> caseService.updateStatus("case-1", InvestigationCase.CLOSED, "  "));
        verify(caseRepository, never()).save(any());
    }

    @Test
    void closesCaseWhenReasonIsProvided() {
        InvestigationCase item = existingCase(InvestigationCase.UNDER_REVIEW);
        when(caseRepository.findById("case-1")).thenReturn(Optional.of(item));
        when(caseRepository.save(any(InvestigationCase.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        InvestigationCase result = caseService.updateStatus(
                "case-1", InvestigationCase.CLOSED, "No further suspicious activity found."
        );

        assertEquals(InvestigationCase.CLOSED, result.getStatus());
        assertEquals("No further suspicious activity found.", result.getClosureReason());
        assertNotNull(result.getClosedAt());
    }

    @Test
    void rejectsSkippingDirectlyFromOpenToClosed() {
        InvestigationCase item = existingCase(InvestigationCase.OPEN);
        when(caseRepository.findById("case-1")).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class,
                () -> caseService.updateStatus("case-1", InvestigationCase.CLOSED, "Reason"));
        verify(caseRepository, never()).save(any());
    }

    private InvestigationCase existingCase(String status) {
        InvestigationCase item = new InvestigationCase();
        item.setId("case-1");
        item.setTitle("Existing case");
        item.setAlertIds(List.of("alert-1"));
        item.setAssignedReviewer("reviewer1");
        item.setStatus(status);
        return item;
    }
}
