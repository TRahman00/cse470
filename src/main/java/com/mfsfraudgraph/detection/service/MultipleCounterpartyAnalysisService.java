package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.detection.detector.MultipleCounterpartyDetector;
import com.mfsfraudgraph.detection.domain.DetectionRule;
import com.mfsfraudgraph.detection.domain.GraphSnapshot;
import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.detection.domain.Transaction;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class MultipleCounterpartyAnalysisService {

    public List<PatternMatch> run(GraphSnapshot snapshot, DetectionRule rule) {
        return new MultipleCounterpartyDetector(rule).detect(snapshot);
    }

    public DetectionRule defaultRule(int minCounterparties, int windowMinutes) {
        return new DetectionRule(
                14L,
                1,
                MultipleCounterpartyDetector.PATTERN_TYPE,
                Map.of(
                        MultipleCounterpartyDetector.PARAM_MIN_COUNTERPARTIES,
                        String.valueOf(minCounterparties),
                        MultipleCounterpartyDetector.PARAM_WINDOW_MINUTES,
                        String.valueOf(windowMinutes)
                ),
                true
        );
    }

    /** Synthetic demo data for F14. */
    public GraphSnapshot demoSnapshot() {
        LocalDateTime t = LocalDateTime.of(2026, 11, 10, 10, 0);

        return new GraphSnapshot(14L, t, List.of(
                tx("M1", "BKASH:A01", "BKASH:B02", 1000, t),
                tx("M2", "BKASH:A01", "NAGAD:C03", 1500, t.plusMinutes(10)),
                tx("M3", "BKASH:A01", "ROCKET:D04", 2000, t.plusMinutes(20)),
                tx("M4", "BKASH:A01", "BKASH:B02", 500, t.plusMinutes(25)),

                tx("M5", "BKASH:E05", "BKASH:A02", 1200, t.plusMinutes(5)),
                tx("M6", "NAGAD:F06", "BKASH:A02", 1800, t.plusMinutes(15)),
                tx("M7", "ROCKET:G07", "BKASH:A02", 900, t.plusMinutes(30))
        ));
    }

    private static Transaction tx(
            String id,
            String from,
            String to,
            int amount,
            LocalDateTime at
    ) {
        return new Transaction(
                id,
                from,
                to,
                BigDecimal.valueOf(amount),
                at,
                "Completed"
        );
    }
}
