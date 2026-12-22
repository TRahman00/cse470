package com.mfsfraudgraph.graph;

import com.mfsfraudgraph.detection.domain.DetectionRule;
import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.detection.service.CycleAnalysisService;
import com.mfsfraudgraph.detection.service.ImportedSnapshotService;
import com.mfsfraudgraph.importing.domain.Transaction;
import com.mfsfraudgraph.importing.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GraphCsvServiceTest {
    @Mock ImportedSnapshotService imported;
    @Mock TransactionRepository transactions;
    @Mock CycleAnalysisService cycles;
    @InjectMocks GraphCsvService service;

    @Test
    void mapsLatestCsvAndRetainsFailedTransactionStatus() {
        var snapshot = new GraphSnapshot(1L, LocalDateTime.of(2026,11,1,10,0), List.of());
        when(imported.loadLatest()).thenReturn(new ImportedSnapshotService.LoadedDataset(
                "snap-1", "valid_10_rows.csv", 2, snapshot));
        when(transactions.findBySnapshotId("snap-1")).thenReturn(List.of(
                tx("T002", "Failed", LocalDateTime.of(2026,11,1,10,3)),
                tx("T001", "Completed", LocalDateTime.of(2026,11,1,10,0))));
        var rule = new DetectionRule(12L, 1, "TIME_ORDERED_CYCLE", Map.of("x","15"), true);
        when(cycles.defaultRule(15)).thenReturn(rule);
        when(cycles.run(snapshot, rule)).thenReturn(List.of());

        var response = service.latest();
        assertEquals("valid_10_rows.csv", response.fileName());
        assertEquals(2, response.nodes().size());
        assertEquals(2, response.transactions().size());
        assertEquals("T001", response.transactions().get(0).id());
        assertEquals("Failed", response.transactions().get(1).status());
        assertEquals("BKASH:A001", response.transactions().get(0).source());
        assertEquals("NAGAD:B001", response.transactions().get(0).target());
        assertTrue(response.cycleIds().isEmpty());
    }

    @Test
    void replaySequenceUsesDetectedCycleEvidenceInsteadOfFixedIds() {
        var t = LocalDateTime.of(2026,11,1,10,0);
        var a = new com.mfsfraudgraph.detection.domain.Transaction("X1", "BKASH:A001", "NAGAD:B001", new BigDecimal("10"), t, "Completed");
        var b = new com.mfsfraudgraph.detection.domain.Transaction("X2", "NAGAD:B001", "BKASH:A001", new BigDecimal("10"), t.plusMinutes(2), "Completed");
        var snapshot = new GraphSnapshot(1L, t, List.of(a,b));
        when(imported.loadLatest()).thenReturn(new ImportedSnapshotService.LoadedDataset(
                "snap-1", "other.csv", 2, snapshot));
        when(transactions.findBySnapshotId("snap-1")).thenReturn(List.of(
                tx("X1", "Completed", t)));
        var rule = new DetectionRule(12L, 1, "TIME_ORDERED_CYCLE", Map.of("x","15"), true);
        when(cycles.defaultRule(15)).thenReturn(rule);
        when(cycles.run(snapshot, rule)).thenReturn(List.of(new PatternMatch(
                1L, "TIME_ORDERED_CYCLE", List.of(a,b), 12L, 1, "test cycle")));
        assertEquals(List.of("X1", "X2"), service.latest().cycleIds());
    }

    private static Transaction tx(String id, String status, LocalDateTime at) {
        var t = new Transaction();
        t.setTransactionId(id);
        t.setSenderProvider("BKASH"); t.setSenderAccountId("A001");
        t.setReceiverProvider("NAGAD"); t.setReceiverAccountId("B001");
        t.setAmount(new BigDecimal("1500.50"));
        t.setOccurredAt(at); t.setStatus(status);
        return t;
    }
}