
package com.mfsfraudgraph.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class GraphTransactionService {

        public record Transaction(
                        String id,
                        String source,
                        String target,
                        long amount,
                        Instant timestamp) {
        }

        public enum Direction {
                INCOMING,
                OUTGOING
        }

        public record TimelineEntry(
                        Transaction transaction,
                        Direction direction) {
        }

        private static final Comparator<Transaction> BY_TIME = Comparator.comparing(Transaction::timestamp)
                        .thenComparing(Transaction::id);

        // F07: Retrieve an account's chronological transaction history
        public List<TimelineEntry> getAccountTimeline(
                        String accountId,
                        List<Transaction> transactions) {
                List<TimelineEntry> timeline = new ArrayList<>();

                for (Transaction transaction : transactions) {
                        boolean outgoing = transaction.source().equals(accountId);

                        boolean incoming = transaction.target().equals(accountId);

                        if (outgoing || incoming) {
                                Direction direction = outgoing
                                                ? Direction.OUTGOING
                                                : Direction.INCOMING;

                                timeline.add(
                                                new TimelineEntry(transaction, direction));
                        }
                }

                timeline.sort(
                                Comparator.comparing(
                                                TimelineEntry::transaction,
                                                BY_TIME));

                return timeline;
        }

        // F09: Retrieve selected replay transactions in time order
        public List<Transaction> getReplaySequence(
                        List<String> transactionIds,
                        List<Transaction> transactions) {
                Set<String> selectedIds = new HashSet<>(transactionIds);

                return transactions.stream()
                                .filter(t -> selectedIds.contains(t.id()))
                                .sorted(BY_TIME)
                                .toList();
        }
}
