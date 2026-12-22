package com.mfsfraudgraph.detection.detector;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.mfsfraudgraph.detection.domain.DetectionRule;
import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.detection.domain.Transaction;

class MultipleCounterpartyDetectorTest {

    private static final LocalDateTime T0 =
            LocalDateTime.of(2026, 11, 10, 10, 0, 0);

    private static Transaction tx(
            String id, String from, String to,
            LocalDateTime at, String status) {

        return new Transaction(
                id, from, to, BigDecimal.valueOf(1000), at, status);
    }

    private static DetectionRule rule(
            String minimum, String window, boolean enabled) {

        Map<String, String> parameters = new java.util.HashMap<>();

        if (minimum != null) {
            parameters.put("minCounterparties", minimum);
        }

        if (window != null) {
            parameters.put("windowMinutes", window);
        }

        return new DetectionRule(
                14L, 1, "MULTIPLE_COUNTERPARTY", parameters, enabled);
    }

    private static GraphSnapshot snap(Transaction... transactions) {
        return new GraphSnapshot(14L, T0, List.of(transactions));
    }

    private static List<PatternMatch> run(
            DetectionRule rule, Transaction... transactions) {

        return new MultipleCounterpartyDetector(rule).detect(snap(transactions));
    }

    @Test
    void threeDistinctRecipientsTriggerOutgoingMatch() {
        var matches = run(rule("3", "60", true),
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(10), "Completed"),
                tx("T3", "A", "D", T0.plusMinutes(20), "Completed"));

        assertEquals(1, matches.size());
        assertEquals("MULTIPLE_COUNTERPARTY", matches.get(0).getPatternType());
        assertEquals(List.of("T1", "T2", "T3"),
                matches.get(0).getOrderedTransactionIds());
        assertTrue(matches.get(0).getExplanation().contains("sent to"));
    }

    @Test
    void repeatedTransfersToSameRecipientDoNotMeetThreshold() {
        assertTrue(run(rule("3", "60", true),
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "B", T0.plusMinutes(5), "Completed"),
                tx("T3", "A", "B", T0.plusMinutes(10), "Completed"))
                .isEmpty());
    }

    @Test
    void threeDistinctSendersTriggerIncomingMatch() {
        var matches = run(rule("3", "60", true),
                tx("T1", "B", "A", T0, "Completed"),
                tx("T2", "C", "A", T0.plusMinutes(10), "Completed"),
                tx("T3", "D", "A", T0.plusMinutes(20), "Completed"));

        assertEquals(1, matches.size());
        assertTrue(matches.get(0).getExplanation().contains("received from"));
    }

    @Test
    void transactionsOutsideWindowDoNotMatch() {
        assertTrue(run(rule("3", "10", true),
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(6), "Completed"),
                tx("T3", "A", "D", T0.plusMinutes(11), "Completed"))
                .isEmpty());
    }

    @Test
    void exactlyAtWindowLimitMatches() {
        assertEquals(1, run(rule("3", "10", true),
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(5), "Completed"),
                tx("T3", "A", "D", T0.plusMinutes(10), "Completed"))
                .size());
    }

    @Test
    void nonCompletedTransactionsAreIgnored() {
        assertTrue(run(rule("3", "60", true),
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(5), "Failed"),
                tx("T3", "A", "D", T0.plusMinutes(10), "Pending"))
                .isEmpty());
    }

    @Test
    void disabledRuleProducesNothing() {
        assertTrue(run(rule("3", "60", false),
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(5), "Completed"),
                tx("T3", "A", "D", T0.plusMinutes(10), "Completed"))
                .isEmpty());
    }

    @Test
    void differentRuleTypeProducesNothing() {
        DetectionRule other = new DetectionRule(
                17L, 1, "OTHER_PATTERN", Map.of(), true);

        assertTrue(run(other,
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(5), "Completed"),
                tx("T3", "A", "D", T0.plusMinutes(10), "Completed"))
                .isEmpty());
    }

    @Test
    void missingParametersUseDefaults() {
        assertEquals(1, run(rule(null, null, true),
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(10), "Completed"),
                tx("T3", "A", "D", T0.plusMinutes(20), "Completed"))
                .size());
    }

    @Test
    void invalidParametersAreRejected() {
        var snapshot = snap(tx("T1", "A", "B", T0, "Completed"));

        assertThrows(IllegalArgumentException.class,
                () -> new MultipleCounterpartyDetector(
                        rule("0", "60", true)).detect(snapshot));

        assertThrows(IllegalArgumentException.class,
                () -> new MultipleCounterpartyDetector(
                        rule("3", "-5", true)).detect(snapshot));

        assertThrows(IllegalArgumentException.class,
                () -> new MultipleCounterpartyDetector(
                        rule("abc", "60", true)).detect(snapshot));
    }

    @Test
    void sameSnapshotProducesIdenticalFingerprints() {
        Transaction[] transactions = {
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(5), "Completed"),
                tx("T3", "A", "D", T0.plusMinutes(10), "Completed")
        };

        var first = run(rule("3", "60", true), transactions)
                .stream().map(PatternMatch::getFingerprint).toList();

        var second = run(rule("3", "60", true), transactions)
                .stream().map(PatternMatch::getFingerprint).toList();

        assertEquals(first, second);
    }

    @Test
    void explanationDoesNotClaimFraud() {
        var matches = run(rule("3", "60", true),
                tx("T1", "A", "B", T0, "Completed"),
                tx("T2", "A", "C", T0.plusMinutes(5), "Completed"),
                tx("T3", "A", "D", T0.plusMinutes(10), "Completed"));

        assertTrue(matches.get(0).getExplanation().contains("does not prove fraud"));
    }
}
