package com.mfsfraudgraph.graph;

import com.mfsfraudgraph.detection.service.CycleAnalysisService;
import com.mfsfraudgraph.detection.service.ImportedSnapshotService;
import com.mfsfraudgraph.importing.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Builds the F06-F09 Cytoscape graph from the latest persisted CSV snapshot. */
@Service
public class GraphCsvService {
    private final ImportedSnapshotService imported;
    private final TransactionRepository transactions;
    private final CycleAnalysisService cycles;

    public GraphCsvService(ImportedSnapshotService imported,
                           TransactionRepository transactions,
                           CycleAnalysisService cycles) {
        this.imported = imported;
        this.transactions = transactions;
        this.cycles = cycles;
    }

    public record Node(String id, String label, String provider) { }
    public record Edge(String id, String source, String target,
                       BigDecimal amount, String time, String status) { }
    public record GraphData(String fileName, String snapshotId,
                            List<Node> nodes, List<Edge> transactions,
                            List<String> cycleIds) { }

    public GraphData latest() {
        var dataset = imported.loadLatest();
        var rows = new ArrayList<>(transactions.findBySnapshotId(dataset.snapshotId()));
        rows.sort(Comparator
                .comparing(com.mfsfraudgraph.importing.domain.Transaction::getOccurredAt,
                           Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(t -> t.getTransactionId() == null ? "" : t.getTransactionId()));

        Map<String, Node> nodes = new LinkedHashMap<>();
        List<Edge> edges = new ArrayList<>();
        for (var row : rows) {
            String sender = key(row.getSenderProvider(), row.getSenderAccountId());
            String receiver = key(row.getReceiverProvider(), row.getReceiverAccountId());
            nodes.putIfAbsent(sender,
                    new Node(sender, row.getSenderAccountId() + "\n" +
                            prettyProvider(row.getSenderProvider()), prettyProvider(row.getSenderProvider())));
            nodes.putIfAbsent(receiver,
                    new Node(receiver, row.getReceiverAccountId() + "\n" +
                            prettyProvider(row.getReceiverProvider()), prettyProvider(row.getReceiverProvider())));
            edges.add(new Edge(row.getTransactionId(), sender, receiver, row.getAmount(),
                    row.getOccurredAt() == null ? "" : row.getOccurredAt().toString(),
                    row.getStatus()));
        }

        var matchedCycles = cycles.run(dataset.graph(), cycles.defaultRule(15));
        var cycleIds = matchedCycles.isEmpty() ? List.<String>of()
                : matchedCycles.get(0).getOrderedTransactionIds();
        return new GraphData(dataset.fileName(), dataset.snapshotId(),
                List.copyOf(nodes.values()), List.copyOf(edges), List.copyOf(cycleIds));
    }

    private static String key(String provider, String accountId) {
        return provider.trim().toUpperCase(Locale.ROOT) + ":" + accountId.trim();
    }

    private static String prettyProvider(String provider) {
        return switch (provider.trim().toUpperCase(Locale.ROOT)) {
            case "BKASH" -> "bKash";
            case "NAGAD" -> "Nagad";
            case "ROCKET" -> "Rocket";
            default -> provider;
        };
    }
}