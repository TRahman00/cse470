package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.detection.detector.CycleDetector;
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
public class CycleAnalysisService {

    public List<PatternMatch> run(GraphSnapshot snapshot, DetectionRule rule) {
        return new CycleDetector(rule).detect(snapshot);
    }

    public DetectionRule defaultRule(int maxDurationMinutes) {
        return new DetectionRule(
                12L,
                1,
                "TIME_ORDERED_CYCLE",
                Map.of(
                        CycleDetector.PARAM_MAX_DURATION_MINUTES,
                        String.valueOf(maxDurationMinutes)
                ),
                true
        );
    }

    public GraphSnapshot demoSnapshot() {
        LocalDateTime t = LocalDateTime.of(2026, 11, 10, 11, 0);

        return new GraphSnapshot(12L, t, List.of(
                tx("C1", "BKASH:A01", "BKASH:B02", 5000, t),
                tx("C2", "BKASH:B02", "NAGAD:C03", 4500, t.plusMinutes(5)),
                tx("C3", "NAGAD:C03", "BKASH:A01", 4000, t.plusMinutes(12)),

                tx("C4", "BKASH:D04", "NAGAD:E05", 3000, t.plusMinutes(1)),
                tx("C5", "NAGAD:E05", "ROCKET:F06", 2500, t.plusMinutes(17))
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