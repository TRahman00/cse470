package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.detection.detector.TransferChainDetector;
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
public class TransferChainAnalysisService {

    public List<PatternMatch> run(GraphSnapshot snapshot, DetectionRule rule) {
        return new TransferChainDetector(rule).detect(snapshot);
    }

    public DetectionRule defaultRule(int maxHops, int maxDurationMinutes) {
        return new DetectionRule(
                11L,
                1,
                "TIME_ORDERED_PATH",
                Map.of(
                        TransferChainDetector.PARAM_MAX_HOPS, String.valueOf(maxHops),
                        TransferChainDetector.PARAM_MAX_DURATION_MINUTES,
                        String.valueOf(maxDurationMinutes)
                ),
                true
        );
    }

    public GraphSnapshot demoSnapshot() {
        LocalDateTime t = LocalDateTime.of(2026, 11, 10, 10, 0);

        return new GraphSnapshot(11L, t, List.of(
                tx("P1", "BKASH:A01", "BKASH:B02", 5000, t),
                tx("P2", "BKASH:B02", "NAGAD:C03", 4500, t.plusMinutes(4)),
                tx("P3", "NAGAD:C03", "ROCKET:D04", 4000, t.plusMinutes(9)),
                tx("P4", "BKASH:E05", "NAGAD:F06", 2000, t.plusMinutes(2))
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