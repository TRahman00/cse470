package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.importing.domain.DatasetSnapshot;
import com.mfsfraudgraph.importing.repository.DatasetSnapshotRepository;
import com.mfsfraudgraph.importing.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/** Maps one persisted CSV dataset snapshot into the five pattern detectors' input. */
@Service
public class ImportedSnapshotService {
    private final DatasetSnapshotRepository snapshots;
    private final TransactionRepository transactions;

    public ImportedSnapshotService(DatasetSnapshotRepository snapshots,
                                   TransactionRepository transactions) {
        this.snapshots = snapshots;
        this.transactions = transactions;
    }

    public record LoadedDataset(String snapshotId, String fileName, int transactionCount, GraphSnapshot graph) { }

    public LoadedDataset loadLatest() {
        DatasetSnapshot snapshot = snapshots.findTopByOrderByVersionDesc()
                .orElseThrow(() -> new IllegalStateException(
                        "No imported CSV dataset found. Visit /imports and upload a dataset first."));

        List<com.mfsfraudgraph.detection.domain.Transaction> mapped = transactions
                .findBySnapshotId(snapshot.getId())
                .stream()
                .map(t -> new com.mfsfraudgraph.detection.domain.Transaction(
                        t.getTransactionId(),
                        t.getSenderProvider() + ":" + t.getSenderAccountId(),
                        t.getReceiverProvider() + ":" + t.getReceiverAccountId(),
                        t.getAmount(),
                        t.getOccurredAt(),
                        t.getStatus()))
                .toList();

        // GraphSnapshot filters out non-Completed transactions for detection.
        GraphSnapshot graph = new GraphSnapshot((long) snapshot.getVersion(),
                LocalDateTime.now(ZoneId.of("Asia/Dhaka")), mapped);
        return new LoadedDataset(snapshot.getId(), snapshot.getFileName(), mapped.size(), graph);
    }
}