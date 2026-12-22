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
 * F11: Detects time-ordered paths of money transfers.
 */
public class TransferChainDetector extends PatternDetector {

    public static final String PATTERN_TYPE = "TIME_ORDERED_PATH";

    public static final String PARAM_MAX_HOPS = "maxHops";
    public static final String PARAM_MAX_DURATION_MINUTES = "maxDurationMinutes";

    // Implementation defaults; the SRS does not prescribe these values.
    public static final int DEFAULT_MAX_HOPS = 3;
    public static final int DEFAULT_MAX_DURATION_MINUTES = 15;

    private final DetectionRule rule;

    public TransferChainDetector(DetectionRule rule) {
        if (rule == null) {
            throw new IllegalArgumentException("rule must not be null");
        }
        this.rule = rule;
    }

    private static int readPositiveParameter(
            DetectionRule rule, String parameter, int defaultValue) {

        String raw = rule.getParameters().get(parameter);

        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }

        try {
            int value = Integer.parseInt(raw.trim());

            if (value <= 0) {
                throw new NumberFormatException();
            }

            return value;

        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    parameter + " must be a positive whole number, got: " + raw);
        }
    }

    public static int readMaxHops(DetectionRule rule) {
        return readPositiveParameter(
                rule, PARAM_MAX_HOPS, DEFAULT_MAX_HOPS);
    }

    public static int readMaxDurationMinutes(DetectionRule rule) {
        return readPositiveParameter(
                rule, PARAM_MAX_DURATION_MINUTES,
                DEFAULT_MAX_DURATION_MINUTES);
    }

    @Override
    public List<PatternMatch> detect(GraphSnapshot graph) {

        if (graph == null
                || !rule.isApplicable()
                || !PATTERN_TYPE.equals(rule.getRuleType())) {
            return List.of();
        }

        int maxHops = readMaxHops(rule);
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

            List<Transaction> path = new ArrayList<>();
            path.add(first);

            Set<String> visitedAccounts = new HashSet<>();
            visitedAccounts.add(first.getSenderAccountKey());
            visitedAccounts.add(first.getReceiverAccountKey());

            nextId = findPaths(
                    first,
                    first,
                    transactions,
                    path,
                    visitedAccounts,
                    maxHops,
                    maxDuration,
                    matches,
                    nextId
            );
        }

        return matches;
    }

    private long findPaths(
            Transaction first,
            Transaction current,
            List<Transaction> transactions,
            List<Transaction> path,
            Set<String> visitedAccounts,
            int maxHops,
            Duration maxDuration,
            List<PatternMatch> matches,
            long nextId) {

        // A path with at least two transfers is a detected chain.
        if (path.size() >= 2) {
            matches.add(new PatternMatch(
                    nextId++,
                    PATTERN_TYPE,
                    path,
                    rule.getRuleId(),
                    rule.getVersion(),
                    explain(path, maxDuration)
            ));
        }

        // Stop when the maximum number of transfers is reached.
        if (path.size() >= maxHops) {
            return nextId;
        }

        for (Transaction next : transactions) {

            // The next transfer must start from the current receiver.
            if (!current.getReceiverAccountKey()
                    .equals(next.getSenderAccountKey())) {
                continue;
            }

            // Do not reuse a transaction.
            if (path.stream().anyMatch(
                    t -> t.getTransactionId()
                            .equals(next.getTransactionId()))) {
                continue;
            }

            // Transfers must not move backward in time.
            Duration elapsed = Duration.between(
                    first.getOccurredAt(),
                    next.getOccurredAt()
            );

            if (elapsed.isNegative() || elapsed.compareTo(maxDuration) > 0) {
                continue;
            }

            // Avoid revisiting accounts within the same path.
            if (visitedAccounts.contains(next.getReceiverAccountKey())) {
                continue;
            }

            path.add(next);
            visitedAccounts.add(next.getReceiverAccountKey());

            nextId = findPaths(
                    first,
                    next,
                    transactions,
                    path,
                    visitedAccounts,
                    maxHops,
                    maxDuration,
                    matches,
                    nextId
            );

            // Backtrack so other possible paths can be explored.
            path.remove(path.size() - 1);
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

        return "A time-ordered transfer path was detected from account "
                + first.getSenderAccountKey()
                + " through "
                + path.size()
                + " transfers, ending at account "
                + last.getReceiverAccountKey()
                + ". Total elapsed time: "
                + elapsed.toMinutes()
                + " minutes. Rule limit: "
                + maxDuration.toMinutes()
                + " minutes. This pattern requires review and does not "
                + "by itself prove fraudulent activity.";
    }
}