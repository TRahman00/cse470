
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

class RepeatedEqualValueDetectorTest {

    private final LocalDateTime t =
            LocalDateTime.of(2026, 11, 10, 10, 0);

    private DetectionRule rule(int minimum, int window) {
        return new DetectionRule(
                15L, 1,
                RepeatedEqualValueDetector.PATTERN_TYPE,
                Map.of(
                        "minTransfers", String.valueOf(minimum),
                        "windowMinutes", String.valueOf(window)
                ),
                true
        );
    }

    private Transaction tx(
            String id, String from, String to,
            String amount, int minutes, String status) {

        return new Transaction(
                id, from, to,
                new BigDecimal(amount),
                t.plusMinutes(minutes),
                status
        );
    }

    private GraphSnapshot snapshot(Transaction... transactions) {
        return new GraphSnapshot(15L, t, List.of(transactions));
    }

    @Test
    void detectsThreeEqualValueTransfersWithinWindow() {
        var detector = new RepeatedEqualValueDetector(rule(3, 60));

        var matches = detector.detect(snapshot(
                tx("T1", "A", "B", "500", 0, "Completed"),
                tx("T2", "C", "D", "500", 10, "Completed"),
                tx("T3", "E", "F", "500", 20, "Completed")
        ));

        assertEquals(1, matches.size());
        assertEquals(List.of("T1", "T2", "T3"),
                matches.get(0).getOrderedTransactionIds());
    }

    @Test
    void doesNotDetectWhenOnlyTwoTransfersExist() {
        var detector = new RepeatedEqualValueDetector(rule(3, 60));

        var matches = detector.detect(snapshot(
                tx("T1", "A", "B", "500", 0, "Completed"),
                tx("T2", "C", "D", "500", 10, "Completed")
        ));

        assertTrue(matches.isEmpty());
    }

    @Test
    void doesNotDetectWhenTransfersExceedTimeWindow() {
        var detector = new RepeatedEqualValueDetector(rule(3, 30));

        var matches = detector.detect(snapshot(
                tx("T1", "A", "B", "500", 0, "Completed"),
                tx("T2", "C", "D", "500", 15, "Completed"),
                tx("T3", "E", "F", "500", 31, "Completed")
        ));

        assertTrue(matches.isEmpty());
    }

    @Test
    void detectsAmountsWithDifferentDecimalScalesAsEqual() {
        var detector = new RepeatedEqualValueDetector(rule(3, 60));

        var matches = detector.detect(snapshot(
                tx("T1", "A", "B", "500.00", 0, "Completed"),
                tx("T2", "C", "D", "500.0", 10, "Completed"),
                tx("T3", "E", "F", "500", 20, "Completed")
        ));

        assertEquals(1, matches.size());
    }

   
        @Test
        void ignoresNonCompletedTransactions() {
                var detector = new RepeatedEqualValueDetector(rule(3, 60));

                var matches = detector.detect(snapshot(
                        tx("T1", "A", "B", "500", 0, "Completed"),
                        tx("T2", "C", "D", "500", 10, "Pending"),
                        tx("T3", "E", "F", "500", 20, "Completed"),
                        tx("T4", "G", "H", "500", 30, "Pending")
                ));

                assertTrue(matches.isEmpty());
        }


    @Test
    void detectsDifferentAmountsSeparately() {
        var detector = new RepeatedEqualValueDetector(rule(3, 60));

        var matches = detector.detect(snapshot(
                tx("T1", "A", "B", "500", 0, "Completed"),
                tx("T2", "C", "D", "600", 5, "Completed"),
                tx("T3", "E", "F", "500", 10, "Completed"),
                tx("T4", "G", "H", "600", 15, "Completed"),
                tx("T5", "I", "J", "500", 20, "Completed"),
                tx("T6", "K", "L", "600", 25, "Completed")
        ));

        assertEquals(2, matches.size());
    }

    @Test
    void acceptsTransfersExactlyAtWindowBoundary() {
        var detector = new RepeatedEqualValueDetector(rule(3, 30));

        var matches = detector.detect(snapshot(
                tx("T1", "A", "B", "500", 0, "Completed"),
                tx("T2", "C", "D", "500", 15, "Completed"),
                tx("T3", "E", "F", "500", 30, "Completed")
        ));

        assertEquals(1, matches.size());
    }

    @Test
    void returnsNoMatchesForNullGraph() {
        var detector = new RepeatedEqualValueDetector(rule(3, 60));

        assertTrue(detector.detect(null).isEmpty());
    }

    @Test
    void returnsNoMatchesWhenRuleIsDisabled() {
        var disabledRule = new DetectionRule(
                15L, 1,
                RepeatedEqualValueDetector.PATTERN_TYPE,
                Map.of("minTransfers", "3", "windowMinutes", "60"),
                false
        );

        var detector = new RepeatedEqualValueDetector(disabledRule);

        assertTrue(detector.detect(snapshot(
                tx("T1", "A", "B", "500", 0, "Completed"),
                tx("T2", "C", "D", "500", 10, "Completed"),
                tx("T3", "E", "F", "500", 20, "Completed")
        )).isEmpty());
    }

    @Test
    void returnsNoMatchesForDifferentRuleType() {
        var wrongRule = new DetectionRule(
                15L, 1, "OTHER_PATTERN",
                Map.of("minTransfers", "3", "windowMinutes", "60"),
                true
        );

        assertTrue(new RepeatedEqualValueDetector(wrongRule)
                .detect(snapshot()).isEmpty());
    }
}
