
package com.mfsfraudgraph.detection.detector;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mfsfraudgraph.detection.domain.DetectionRule;
import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.detection.domain.Transaction;

public class RepeatedEqualValueDetector extends PatternDetector {

    public static final String PATTERN_TYPE = "REPEATED_EQUAL_VALUE";
    public static final String PARAM_MIN_TRANSFERS = "minTransfers";
    public static final String PARAM_WINDOW_MINUTES = "windowMinutes";

    public static final int DEFAULT_MIN_TRANSFERS = 3;
    public static final int DEFAULT_WINDOW_MINUTES = 60;

    private final DetectionRule rule;

    public RepeatedEqualValueDetector(DetectionRule rule) {
        if (rule == null) {
            throw new IllegalArgumentException("rule must not be null");
        }
        this.rule = rule;
    }

    public static int readMinTransfers(DetectionRule rule) {
        return readPositiveParameter(
                rule, PARAM_MIN_TRANSFERS, DEFAULT_MIN_TRANSFERS);
    }

    public static int readWindowMinutes(DetectionRule rule) {
        return readPositiveParameter(
                rule, PARAM_WINDOW_MINUTES, DEFAULT_WINDOW_MINUTES);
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

    @Override
    public List<PatternMatch> detect(GraphSnapshot graph) {

        if (graph == null || !rule.isApplicable()
                || !PATTERN_TYPE.equals(rule.getRuleType())) {
            return List.of();
        }

        int minimum = readMinTransfers(rule);
        Duration window = Duration.ofMinutes(readWindowMinutes(rule));

        List<Transaction> transactions =
                new ArrayList<>(graph.getCompletedTransactions());

        transactions.sort(
                Comparator.comparing(Transaction::getOccurredAt)
                        .thenComparing(Transaction::getTransactionId));

        Map<BigDecimal, List<Transaction>> byAmount = new LinkedHashMap<>();

        for (Transaction transaction : transactions) {
            BigDecimal amount = transaction.getAmount();

            BigDecimal matchingKey = byAmount.keySet().stream()
                    .filter(existing -> existing.compareTo(amount) == 0)
                    .findFirst()
                    .orElse(amount);

            byAmount.computeIfAbsent(
                    matchingKey, key -> new ArrayList<>()).add(transaction);
        }

        List<PatternMatch> matches = new ArrayList<>();
        long nextId = 1;

        for (Map.Entry<BigDecimal, List<Transaction>> entry
                : byAmount.entrySet()) {

            List<Transaction> amountTransactions = entry.getValue();

            for (int start = 0;
                 start <= amountTransactions.size() - minimum;
                 start++) {

                Transaction first = amountTransactions.get(start);
                List<Transaction> evidence = new ArrayList<>();

                for (int end = start; end < amountTransactions.size(); end++) {
                    Transaction current = amountTransactions.get(end);

                    Duration elapsed = Duration.between(
                            first.getOccurredAt(), current.getOccurredAt());

                    if (elapsed.compareTo(window) > 0) {
                        break;
                    }

                    evidence.add(current);
                }

                if (evidence.size() >= minimum) {
                    evidence = List.copyOf(evidence);

                    String explanation =
                            evidence.size() + " completed transfers of "
                                    + entry.getKey().toPlainString()
                                    + " occurred within "
                                    + window.toMinutes()
                                    + " minutes. This repeated equal-value "
                                    + "pattern requires review; it does not "
                                    + "prove fraud.";

                    matches.add(new PatternMatch(
                            nextId++,
                            PATTERN_TYPE,
                            evidence,
                            rule.getRuleId(),
                            rule.getVersion(),
                            explanation));

                    break;
                }
            }
        }

        return matches;
    }
}
