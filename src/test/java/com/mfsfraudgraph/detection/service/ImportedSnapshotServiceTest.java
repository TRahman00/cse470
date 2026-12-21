package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.importing.domain.DatasetSnapshot;
import com.mfsfraudgraph.importing.domain.Transaction;
import com.mfsfraudgraph.importing.repository.DatasetSnapshotRepository;
import com.mfsfraudgraph.importing.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImportedSnapshotServiceTest {
    @Mock DatasetSnapshotRepository snapshots;
    @Mock TransactionRepository transactions;
    @InjectMocks ImportedSnapshotService service;

    @Test
    void loadsLatestCsvAndRetainsProviderQualifiedAccountKeys() {
        DatasetSnapshot snapshot = new DatasetSnapshot(1, "valid_10_rows.csv", "batch-1", 2);
        snapshot.setId("snap-1");
        when(snapshots.findTopByOrderByVersionDesc()).thenReturn(Optional.of(snapshot));

        Transaction completed = transaction("T001", "Completed");
        Transaction failed = transaction("T002", "Failed");
        when(transactions.findBySnapshotId("snap-1")).thenReturn(List.of(completed, failed));

        var loaded = service.loadLatest();
        assertEquals("valid_10_rows.csv", loaded.fileName());
        assertEquals(2, loaded.transactionCount());
        assertEquals(1, loaded.graph().getCompletedTransactions().size());
        var first = loaded.graph().getCompletedTransactions().get(0);
        assertEquals("BKASH:A001", first.getSenderAccountKey());
        assertEquals("NAGAD:B001", first.getReceiverAccountKey());
        assertEquals("T001", first.getTransactionId());
    }

    @Test
    void reportsMissingDatasetWithoutInventingDemoTransactions() {
        when(snapshots.findTopByOrderByVersionDesc()).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> service.loadLatest());
    }

    private static Transaction transaction(String id, String status) {
        Transaction t = new Transaction();
        t.setTransactionId(id);
        t.setSenderProvider("BKASH");
        t.setSenderAccountId("A001");
        t.setReceiverProvider("NAGAD");
        t.setReceiverAccountId("B001");
        t.setAmount(new BigDecimal("100"));
        t.setOccurredAt(LocalDateTime.of(2026, 11, 1, 10, 0));
        t.setStatus(status);
        return t;
    }
}