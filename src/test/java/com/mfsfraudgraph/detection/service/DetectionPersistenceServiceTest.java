package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.detection.domain.Transaction;
import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.AnalysisRun;
import com.mfsfraudgraph.repository.AlertRepository;
import com.mfsfraudgraph.service.AnalysisRunService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DetectionPersistenceServiceTest {
    @Mock ImportedSnapshotService imported;
    @Mock TransferChainAnalysisService paths;
    @Mock CycleAnalysisService cycles;
    @Mock ForwardingAnalysisService forwarding;
    @Mock MultipleCounterpartyAnalysisService counterparties;
    @Mock RepeatedEqualValueAnalysisService equalValue;
    @Mock AlertRepository alerts;
    @Mock AnalysisRunService runs;
    @Mock RuleConfigurationService configurations;
    @InjectMocks DetectionPersistenceService service;

    private PatternMatch prepare(boolean existing, String runStatus) {
        Transaction t1 = new Transaction("T001", "BKASH:A001", "NAGAD:B001",
                new BigDecimal("1500"), LocalDateTime.of(2026, 11, 1, 10, 0), "Completed");
        Transaction t2 = new Transaction("T002", "NAGAD:B001", "ROCKET:C001",
                new BigDecimal("1450"), LocalDateTime.of(2026, 11, 1, 10, 3), "Completed");
        Transaction t3 = new Transaction("T003", "ROCKET:C001", "BKASH:A001",
                new BigDecimal("1400"), LocalDateTime.of(2026, 11, 1, 10, 12), "Completed");
        GraphSnapshot graph = new GraphSnapshot(1L, LocalDateTime.now(), List.of(t1, t2, t3));
        when(imported.loadLatest()).thenReturn(
                new ImportedSnapshotService.LoadedDataset("snapshot-one", "valid_10_rows.csv", 3, graph));
        PatternMatch match = new PatternMatch(1L, "TIME_ORDERED_CYCLE", List.of(t1, t2, t3),
                12L, 1, "A 12-minute time-ordered cycle was found.");
        when(cycles.defaultRule(15)).thenReturn(new com.mfsfraudgraph.detection.domain.DetectionRule(
                12L, 1, "TIME_ORDERED_CYCLE", Map.of("maxDurationMinutes", "15"), true));
        when(configurations.resolve(any())).thenAnswer(invocation -> new RuleConfigurationService.Applied(invocation.getArgument(0), null, null, "maxDurationMinutes"));
        when(cycles.run(any(), any())).thenReturn(List.of(match));
        AnalysisRun run = new AnalysisRun();
        run.setId("run-one");
        run.setStatus(runStatus);
        when(runs.startRun(anyString(), anyMap())).thenReturn(run);
        when(alerts.existsById(anyString())).thenReturn(existing);
        return match;
    }

    @Test
    void createsTraceableAlertAndCompletesAnalysisRun() {
        PatternMatch match = prepare(false, "RUNNING");
        var result = service.save("cycles", Map.of("maxDurationMinutes", 15));
        assertEquals(1, result.alertsCreated());
        assertEquals(0, result.alreadySaved());
        ArgumentCaptor<Alert> capture = ArgumentCaptor.forClass(Alert.class);
        verify(alerts).save(capture.capture());
        Alert alert = capture.getValue();
        assertEquals("F12", alert.getRuleId());
        assertEquals("T001", alert.getSupportingTransactionId());
        assertTrue(alert.getId().startsWith("det-"));
        assertTrue(alert.getReason().contains("T001 -> T002 -> T003"));
        verify(runs).completeRun("run-one", List.of(match.getFingerprint()));
    }

    @Test
    void runningSameConfigAgainDoesNotDuplicateAlertsOrCompleteRunTwice() {
        prepare(true, "COMPLETED");
        var result = service.save("cycles", Map.of("maxDurationMinutes", 15));
        assertEquals(0, result.alertsCreated());
        assertEquals(1, result.alreadySaved());
        verify(alerts, never()).save(any());
        verify(runs, never()).completeRun(anyString(), anyList());
    }

    @Test
    void rejectsInvalidThresholdWithoutTouchingMongoDb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.save("cycles", Map.of("maxDurationMinutes", -1)));
        verifyNoInteractions(imported, alerts, runs);
    }
}