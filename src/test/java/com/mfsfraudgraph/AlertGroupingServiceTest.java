package com.mfsfraudgraph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.AlertGroup;
import com.mfsfraudgraph.repository.AlertGroupRepository;
import com.mfsfraudgraph.repository.AlertRepository;
import com.mfsfraudgraph.service.AlertGroupingService;

@ExtendWith(MockitoExtension.class)
class AlertGroupingServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private AlertGroupRepository alertGroupRepository;

    @InjectMocks
    private AlertGroupingService alertGroupingService;

    private Alert firstAlert;
    private Alert secondAlert;

    @BeforeEach
    void setUp() {
        firstAlert = new Alert("rule-1", "Fast Transfer", 1,
                new BigDecimal("5000"), true, "TXN-1001",
                "Transfer exceeded the configured limit.", Instant.parse("2026-12-01T10:00:00Z"));
        firstAlert.setId("alert-1");

        secondAlert = new Alert("rule-2", "Rapid Movement", 3,
                new BigDecimal("3"), true, "TXN-1001",
                "Transaction is part of a rapid movement pattern.", Instant.parse("2026-12-01T10:02:00Z"));
        secondAlert.setId("alert-2");
    }

    @Test
    void groupsTwoAlertsSharingSameSupportingTransaction() {
        when(alertRepository.findBySupportingTransactionId("TXN-1001"))
                .thenReturn(List.of(firstAlert, secondAlert));
        when(alertGroupRepository.findBySupportingTransactionId("TXN-1001"))
                .thenReturn(Optional.empty());
        when(alertGroupRepository.save(any(AlertGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AlertGroup result = alertGroupingService.groupAlerts(
                "TXN-1001", "Both alerts reference the same supporting transaction.");

        assertEquals("TXN-1001", result.getSupportingTransactionId());
        assertEquals(List.of("alert-1", "alert-2"), result.getAlertIds());
        verify(alertGroupRepository).save(any(AlertGroup.class));
    }

    @Test
    void rejectsGroupingWhenFewerThanTwoAlertsMatch() {
        when(alertRepository.findBySupportingTransactionId("TXN-1001"))
                .thenReturn(List.of(firstAlert));

        assertThrows(IllegalArgumentException.class,
                () -> alertGroupingService.groupAlerts("TXN-1001", "Shared evidence"));

        verify(alertGroupRepository, never()).save(any(AlertGroup.class));
    }

    @Test
    void rejectsBlankTransactionId() {
        assertThrows(IllegalArgumentException.class,
                () -> alertGroupingService.groupAlerts(" ", "Reason"));
    }

    @Test
    void rejectsBlankGroupingReason() {
        assertThrows(IllegalArgumentException.class,
                () -> alertGroupingService.groupAlerts("TXN-1001", " "));

        verify(alertRepository, never()).findBySupportingTransactionId(any());
    }

    @Test
    void repeatedGroupingUpdatesExistingGroupInsteadOfCreatingDuplicate() {
        AlertGroup existing = new AlertGroup(
                "TXN-1001", List.of("alert-1"), "Earlier reason",
                Instant.parse("2026-12-01T10:00:00Z"),
                Instant.parse("2026-12-01T10:00:00Z"));
        existing.setId("group-1");

        when(alertRepository.findBySupportingTransactionId("TXN-1001"))
                .thenReturn(List.of(firstAlert, secondAlert));
        when(alertGroupRepository.findBySupportingTransactionId("TXN-1001"))
                .thenReturn(Optional.of(existing));
        when(alertGroupRepository.save(any(AlertGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AlertGroup result = alertGroupingService.groupAlerts(
                "TXN-1001", "Updated explanation");

        assertEquals("group-1", result.getId());
        assertEquals(List.of("alert-1", "alert-2"), result.getAlertIds());
        assertEquals("Updated explanation", result.getReason());
        verify(alertGroupRepository).save(existing);
    }

    @Test
    void alertRuleVersionSnapshotIsNotReplacedDuringGrouping() {
        when(alertRepository.findBySupportingTransactionId("TXN-1001"))
                .thenReturn(List.of(firstAlert, secondAlert));
        when(alertGroupRepository.findBySupportingTransactionId("TXN-1001"))
                .thenReturn(Optional.empty());
        when(alertGroupRepository.save(any(AlertGroup.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        alertGroupingService.groupAlerts("TXN-1001", "Shared transaction");

        assertEquals(1, firstAlert.getRuleVersion());
        assertEquals(new BigDecimal("5000"), firstAlert.getRuleLimit());
        assertEquals(3, secondAlert.getRuleVersion());
        assertEquals(new BigDecimal("3"), secondAlert.getRuleLimit());
    }
}
