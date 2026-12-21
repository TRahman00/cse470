package com.mfsfraudgraph.detection.detector;

import com.mfsfraudgraph.detection.domain.DetectionRule;
import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.detection.domain.Transaction;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TransferChainDetectorTest {

    private final LocalDateTime baseTime =
            LocalDateTime.of(2026, 11, 10, 10, 0);

    private Transaction tx(
            String id, String from, String to,
            int minutes, String status) {

        return new Transaction(
                id, from, to,
                BigDecimal.valueOf(1000),
                baseTime.plusMinutes(minutes),
                status
        );
    }

    private DetectionRule rule(
            int maxHops, int maxDuration, boolean enabled) {

        return new DetectionRule(
                11L,
                1,
                TransferChainDetector.PATTERN_TYPE,
                Map.of(
                        TransferChainDetector.PARAM_MAX_HOPS,
                        String.valueOf(maxHops),
                        TransferChainDetector.PARAM_MAX_DURATION_MINUTES,
                        String.valueOf(maxDuration)
                ),
                enabled
        );
    }

    private GraphSnapshot snapshot(Transaction... transactions) {
        return new GraphSnapshot(
                1L, baseTime, List.of(transactions));
    }

    private List<PatternMatch> detect(
            GraphSnapshot graph, DetectionRule rule) {

        return new TransferChainDetector(rule).detect(graph);
    }

    @Test
    void detectsTimeOrderedPath() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 3, "Completed"),
                tx("T3", "C", "D", 7, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(3, 15, true));

        assertTrue(matches.stream().anyMatch(
                match -> match.getOrderedTransactionIds()
                        .equals(List.of("T1", "T2", "T3"))
        ));
    }

    @Test
    void excludesReversedTimeTransfers() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 5, "Completed"),
                tx("T2", "B", "C", 2, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(3, 15, true));

        assertTrue(matches.isEmpty());
    }

    @Test
    void excludesPathExceedingMaximumDuration() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 16, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(3, 15, true));

        assertTrue(matches.isEmpty());
    }

    @Test
    void excludesPathExceedingMaximumHops() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 2, "Completed"),
                tx("T3", "C", "D", 4, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(2, 15, true));

        assertFalse(matches.stream().anyMatch(
                match -> match.getOrderedTransactionIds()
                        .equals(List.of("T1", "T2", "T3"))
        ));
    }

    @Test
    void ignoresNonCompletedTransactions() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 2, "Pending")
        );

        List<PatternMatch> matches =
                detect(graph, rule(3, 15, true));

        assertTrue(matches.isEmpty());
    }

    @Test
    void disabledRuleReturnsNoMatches() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 2, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(3, 15, false));

        assertTrue(matches.isEmpty());
    }

    @Test
    void wrongRuleTypeReturnsNoMatches() {

        DetectionRule wrongRule = new DetectionRule(
                11L, 1, "OTHER_PATTERN",
                Map.of(), true
        );

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 2, "Completed")
        );

        assertTrue(detect(graph, wrongRule).isEmpty());
    }

    @Test
    void usesDefaultParametersWhenMissing() {

        DetectionRule defaultRule = new DetectionRule(
                11L, 1,
                TransferChainDetector.PATTERN_TYPE,
                Map.of(), true
        );

        assertEquals(
                TransferChainDetector.DEFAULT_MAX_HOPS,
                TransferChainDetector.readMaxHops(defaultRule)
        );

        assertEquals(
                TransferChainDetector.DEFAULT_MAX_DURATION_MINUTES,
                TransferChainDetector.readMaxDurationMinutes(defaultRule)
        );
    }

    @Test
    void rejectsInvalidParameters() {

        DetectionRule invalidRule = new DetectionRule(
                11L, 1,
                TransferChainDetector.PATTERN_TYPE,
                Map.of(
                        TransferChainDetector.PARAM_MAX_HOPS, "0"
                ),
                true
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> TransferChainDetector.readMaxHops(invalidRule)
        );
    }

    @Test
    void evidenceIsInChronologicalOrder() {

        GraphSnapshot graph = snapshot(
                tx("T3", "C", "D", 7, "Completed"),
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 3, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(3, 15, true));

        assertTrue(matches.stream().anyMatch(
                match -> match.getOrderedTransactionIds()
                        .equals(List.of("T1", "T2", "T3"))
        ));
    }
}