package com.mfsfraudgraph.detection.detector;

import com.mfsfraudgraph.detection.domain.DetectionRule;
import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.detection.domain.Transaction;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MultipleCounterpartyDetector extends PatternDetector {

    public static final String PATTERN_TYPE = "MULTIPLE_COUNTERPARTY";
    public static final String PARAM_MIN_COUNTERPARTIES = "minCounterparties";
    public static final String PARAM_WINDOW_MINUTES = "windowMinutes";

    public static final int DEFAULT_MIN_COUNTERPARTIES = 3;
    public static final int DEFAULT_WINDOW_MINUTES = 60;

    private final DetectionRule rule;

    public MultipleCounterpartyDetector(DetectionRule rule) {
        if (rule == null) {
            throw new IllegalArgumentException("rule must not be null");
        }
        this.rule = rule;
    }

    public static int readMinCounterparties(DetectionRule rule) {
        return readPositiveParameter(
                rule, PARAM_MIN_COUNTERPARTIES, DEFAULT_MIN_COUNTERPARTIES);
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

        int minimum = readMinCounterparties(rule);
        Duration window = Duration.ofMinutes(readWindowMinutes(rule));

        Comparator<Transaction> byTimeThenId =
                Comparator.comparing(Transaction::getOccurredAt)
                        .thenComparing(Transaction::getTransactionId);

        List<Transaction> completed =
                new ArrayList<>(graph.getCompletedTransactions());

        completed.sort(byTimeThenId);

        Map<String, List<Transaction>> outgoingByAccount =
                new LinkedHashMap<>();

        Map<String, List<Transaction>> incomingByAccount =
                new LinkedHashMap<>();

        for (Transaction transaction : completed) {

            outgoingByAccount
                    .computeIfAbsent(
                            transaction.getSenderAccountKey(),
                            key -> new ArrayList<>())
                    .add(transaction);

            incomingByAccount
                    .computeIfAbsent(
                            transaction.getReceiverAccountKey(),
                            key -> new ArrayList<>())
                    .add(transaction);
        }

        List<PatternMatch> matches = new ArrayList<>();
        long nextId = 1;

        nextId = detectDirection(
                outgoingByAccount, true, minimum, window, matches, nextId);

        detectDirection(
                incomingByAccount, false, minimum, window, matches, nextId);

        return matches;
    }

    private long detectDirection(
            Map<String, List<Transaction>> transactionsByAccount,
            boolean outgoing,
            int minimum,
            Duration window,
            List<PatternMatch> matches,
            long nextId) {

        for (Map.Entry<String, List<Transaction>> entry
                : transactionsByAccount.entrySet()) {

            String account = entry.getKey();
            List<Transaction> transactions = entry.getValue();

            List<Transaction> evidence =
                    findFirstQualifyingWindow(
                            transactions, outgoing, minimum, window);

            if (evidence.isEmpty()) {
                continue;
            }

            String direction = outgoing ? "sent to" : "received from";

            String explanation =
                    "Account " + account + " " + direction + " "
                            + distinctCounterpartyCount(evidence, outgoing)
                            + " distinct counterparties within "
                            + window.toMinutes() + " minutes. "
                            + "This pattern requires review; it does not prove fraud.";

            matches.add(new PatternMatch(
                    nextId++,
                    PATTERN_TYPE,
                    evidence,
                    rule.getRuleId(),
                    rule.getVersion(),
                    explanation));
        }

        return nextId;
    }

    private static List<Transaction> findFirstQualifyingWindow(
            List<Transaction> transactions,
            boolean outgoing,
            int minimum,
            Duration window) {

        for (int start = 0; start < transactions.size(); start++) {

            Transaction first = transactions.get(start);

            Map<String, Transaction> uniqueCounterparties =
                    new LinkedHashMap<>();

            for (int end = start; end < transactions.size(); end++) {

                Transaction current = transactions.get(end);

                Duration elapsed = Duration.between(
                        first.getOccurredAt(), current.getOccurredAt());

                if (elapsed.compareTo(window) > 0) {
                    break;
                }

                String counterparty = outgoing
                        ? current.getReceiverAccountKey()
                        : current.getSenderAccountKey();

                uniqueCounterparties.putIfAbsent(counterparty, current);

                if (uniqueCounterparties.size() >= minimum) {
                    return uniqueCounterparties.values().stream()
                            .sorted(Comparator
                                    .comparing(Transaction::getOccurredAt)
                                    .thenComparing(Transaction::getTransactionId))
                            .toList();
                }
            }
        }

        return List.of();
    }

    private static int distinctCounterpartyCount(
            List<Transaction> evidence, boolean outgoing) {

        return (int) evidence.stream()
                .map(transaction -> outgoing
                        ? transaction.getReceiverAccountKey()
                        : transaction.getSenderAccountKey())
                .distinct()
                .count();
    }
}
