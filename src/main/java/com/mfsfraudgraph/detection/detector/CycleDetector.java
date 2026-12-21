package com.mfsfraudgraph.detection.detector;

import com.mfsfraudgraph.detection.domain.DetectionRule;
import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.detection.domain.Transaction;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * F12: Detects time-ordered transfer cycles.
 */
public class CycleDetector extends PatternDetector {

    public static final String PATTERN_TYPE = "TIME_ORDERED_CYCLE";

    public static final String PARAM_MAX_DURATION_MINUTES =
            "maxDurationMinutes";

    // Implementation default; the SRS does not prescribe a default.
    public static final int DEFAULT_MAX_DURATION_MINUTES = 15;

    private final DetectionRule rule;

    public CycleDetector(DetectionRule rule) {
        if (rule == null) {
            throw new IllegalArgumentException("rule must not be null");
        }
        this.rule = rule;
    }

    public static int readMaxDurationMinutes(DetectionRule rule) {

        String raw = rule.getParameters()
                .get(PARAM_MAX_DURATION_MINUTES);

        if (raw == null || raw.isBlank()) {
            return DEFAULT_MAX_DURATION_MINUTES;
        }

        try {
            int value = Integer.parseInt(raw.trim());

            if (value <= 0) {
                throw new NumberFormatException();
            }

            return value;

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    PARAM_MAX_DURATION_MINUTES
                            + " must be a positive whole number, got: "
                            + raw);
        }
    }

    @Override
    public List<PatternMatch> detect(GraphSnapshot graph) {

        if (graph == null
                || !rule.isApplicable()
                || !PATTERN_TYPE.equals(rule.getRuleType())) {
            return List.of();
        }

        Duration maxDuration =
                Duration.ofMinutes(readMaxDurationMinutes(rule));

        Comparator<Transaction> byTimeThenId =
                Comparator.comparing(Transaction::getOccurredAt)
                        .thenComparing(Transaction::getTransactionId);

        List<Transaction> transactions =
                new ArrayList<>(graph.getCompletedTransactions());

        transactions.sort(byTimeThenId);

        List<PatternMatch> matches = new ArrayList<>();
        long nextId = 1;

        for (Transaction first : transactions) {

            String startingAccount = first.getSenderAccountKey();

            List<Transaction> path = new ArrayList<>();
            path.add(first);

            Set<String> visitedTransactions = new HashSet<>();
            visitedTransactions.add(first.getTransactionId());

            Set<String> visitedAccounts = new HashSet<>();
            visitedAccounts.add(startingAccount);
            visitedAccounts.add(first.getReceiverAccountKey());

            nextId = findCycles(
                    first,
                    first,
                    startingAccount,
                    transactions,
                    path,
                    visitedTransactions,
                    visitedAccounts,
                    maxDuration,
                    matches,
                    nextId
            );
        }

        return matches;
    }

    private long findCycles(
            Transaction first,
            Transaction current,
            String startingAccount,
            List<Transaction> transactions,
            List<Transaction> path,
            Set<String> visitedTransactions,
            Set<String> visitedAccounts,
            Duration maxDuration,
            List<PatternMatch> matches,
            long nextId) {

        for (Transaction next : transactions) {

            // The next transfer must start from the current receiver.
            if (!current.getReceiverAccountKey()
                    .equals(next.getSenderAccountKey())) {
                continue;
            }

            // Do not reuse a transaction.
            if (visitedTransactions.contains(next.getTransactionId())) {
                continue;
            }

            // Transfers must be in chronological order.
            if (next.getOccurredAt().isBefore(current.getOccurredAt())) {
                continue;
            }

            // Measure the total cycle duration from its first transfer.
            Duration elapsed = Duration.between(
                    first.getOccurredAt(),
                    next.getOccurredAt()
            );

            if (elapsed.isNegative()
                    || elapsed.compareTo(maxDuration) > 0) {
                continue;
            }

            // A cycle is complete when it returns to its starting account.
            if (startingAccount.equals(next.getReceiverAccountKey())) {

                path.add(next);

                matches.add(new PatternMatch(
                        nextId++,
                        PATTERN_TYPE,
                        path,
                        rule.getRuleId(),
                        rule.getVersion(),
                        explain(path, maxDuration)
                ));

                path.remove(path.size() - 1);

                continue;
            }

            // Avoid revisiting intermediate accounts.
            if (visitedAccounts.contains(next.getReceiverAccountKey())) {
                continue;
            }

            path.add(next);
            visitedTransactions.add(next.getTransactionId());
            visitedAccounts.add(next.getReceiverAccountKey());

            nextId = findCycles(
                    first,
                    next,
                    startingAccount,
                    transactions,
                    path,
                    visitedTransactions,
                    visitedAccounts,
                    maxDuration,
                    matches,
                    nextId
            );

            // Backtrack to explore other possible cycles.
            path.remove(path.size() - 1);
            visitedTransactions.remove(next.getTransactionId());
            visitedAccounts.remove(next.getReceiverAccountKey());
        }

        return nextId;
    }

    private static String explain(
            List<Transaction> path, Duration maxDuration) {

        Transaction first = path.get(0);
        Transaction last = path.get(path.size() - 1);

        Duration elapsed = Duration.between(
                first.getOccurredAt(),
                last.getOccurredAt()
        );

        return "A time-ordered transfer cycle was detected. Account "
                + first.getSenderAccountKey()
                + " received a sequence of "
                + path.size()
                + " transfers that returned to the starting account. "
                + "Total cycle duration: "
                + elapsed.toMinutes()
                + " minutes. Rule limit: "
                + maxDuration.toMinutes()
                + " minutes. This pattern requires review and does not "
                + "by itself prove fraudulent activity.";
    }
}