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

class CycleDetectorTest {

    private final LocalDateTime baseTime =
            LocalDateTime.of(2026, 11, 10, 10, 0);

    private Transaction tx(
            String id, String from, String to,
            int minutes, String status) {

        return new Transaction(
                id,
                from,
                to,
                BigDecimal.valueOf(1000),
                baseTime.plusMinutes(minutes),
                status
        );
    }

    private DetectionRule rule(
            int maxDuration, boolean enabled) {

        return new DetectionRule(
                12L,
                1,
                CycleDetector.PATTERN_TYPE,
                Map.of(
                        CycleDetector.PARAM_MAX_DURATION_MINUTES,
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

        return new CycleDetector(rule).detect(graph);
    }

    @Test
    void detectsCycleWithinMaximumDuration() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 5, "Completed"),
                tx("T3", "C", "A", 12, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(15, true));

        assertTrue(matches.stream().anyMatch(
                match -> match.getOrderedTransactionIds()
                        .equals(List.of("T1", "T2", "T3"))
        ));
    }

    @Test
    void excludesCycleExceedingMaximumDuration() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 8, "Completed"),
                tx("T3", "C", "A", 16, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(15, true));

        assertFalse(matches.stream().anyMatch(
                match -> match.getOrderedTransactionIds()
                        .equals(List.of("T1", "T2", "T3"))
        ));
    }

    @Test
    void detectsCycleExactlyAtMaximumDuration() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 7, "Completed"),
                tx("T3", "C", "A", 15, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(15, true));

        assertTrue(matches.stream().anyMatch(
                match -> match.getOrderedTransactionIds()
                        .equals(List.of("T1", "T2", "T3"))
        ));
    }

    @Test
    void doesNotDetectNormalPathAsCycle() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 5, "Completed"),
                tx("T3", "C", "D", 10, "Completed")
        );

        assertTrue(detect(graph, rule(15, true)).isEmpty());
    }

    @Test
    void excludesReversedTimeTransfers() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 10, "Completed"),
                tx("T3", "C", "A", 5, "Completed")
        );

        assertTrue(detect(graph, rule(15, true)).isEmpty());
    }

    @Test
    void ignoresNonCompletedTransactions() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 5, "Pending"),
                tx("T3", "C", "A", 10, "Completed")
        );

        assertTrue(detect(graph, rule(15, true)).isEmpty());
    }

    @Test
    void disabledRuleReturnsNoMatches() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 5, "Completed"),
                tx("T3", "C", "A", 10, "Completed")
        );

        assertTrue(detect(graph, rule(15, false)).isEmpty());
    }

    @Test
    void wrongRuleTypeReturnsNoMatches() {

        DetectionRule wrongRule = new DetectionRule(
                12L, 1, "OTHER_PATTERN",
                Map.of(), true
        );

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "A", 5, "Completed")
        );

        assertTrue(detect(graph, wrongRule).isEmpty());
    }

    @Test
    void usesDefaultDurationWhenParameterMissing() {

        DetectionRule defaultRule = new DetectionRule(
                12L,
                1,
                CycleDetector.PATTERN_TYPE,
                Map.of(),
                true
        );

        assertEquals(
                CycleDetector.DEFAULT_MAX_DURATION_MINUTES,
                CycleDetector.readMaxDurationMinutes(defaultRule)
        );
    }

    @Test
    void rejectsInvalidDuration() {

        DetectionRule invalidRule = new DetectionRule(
                12L,
                1,
                CycleDetector.PATTERN_TYPE,
                Map.of(
                        CycleDetector.PARAM_MAX_DURATION_MINUTES,
                        "0"
                ),
                true
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> CycleDetector.readMaxDurationMinutes(invalidRule)
        );
    }

    @Test
    void evidenceIsInChronologicalOrder() {

        GraphSnapshot graph = snapshot(
                tx("T3", "C", "A", 12, "Completed"),
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "C", 5, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(15, true));

        assertTrue(matches.stream().anyMatch(
                match -> match.getOrderedTransactionIds()
                        .equals(List.of("T1", "T2", "T3"))
        ));
    }

    @Test
    void explanationIdentifiesCycleAndDuration() {

        GraphSnapshot graph = snapshot(
                tx("T1", "A", "B", 0, "Completed"),
                tx("T2", "B", "A", 12, "Completed")
        );

        List<PatternMatch> matches =
                detect(graph, rule(15, true));

        assertFalse(matches.isEmpty());

        assertTrue(matches.get(0).getExplanation()
                .contains("12 minutes"));

        assertTrue(matches.get(0).getExplanation()
                .contains("returned to the starting account"));
    }
}