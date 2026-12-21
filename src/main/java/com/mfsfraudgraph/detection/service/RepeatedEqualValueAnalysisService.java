
package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.detection.detector.RepeatedEqualValueDetector;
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
public class RepeatedEqualValueAnalysisService {

    public List<PatternMatch> run(GraphSnapshot snapshot, DetectionRule rule) {
        return new RepeatedEqualValueDetector(rule).detect(snapshot);
    }

    public DetectionRule defaultRule(int minTransfers, int windowMinutes) {
        return new DetectionRule(
                15L,
                1,
                RepeatedEqualValueDetector.PATTERN_TYPE,
                Map.of(
                        RepeatedEqualValueDetector.PARAM_MIN_TRANSFERS,
                        String.valueOf(minTransfers),
                        RepeatedEqualValueDetector.PARAM_WINDOW_MINUTES,
                        String.valueOf(windowMinutes)
                ),
                true
        );
    }

    /** Synthetic demo data for F15. */
    public GraphSnapshot demoSnapshot() {
        LocalDateTime t = LocalDateTime.of(2026, 11, 10, 10, 0);

        return new GraphSnapshot(15L, t, List.of(
                // Three equal-value transfers within 60 minutes: should match.
                tx("E1", "BKASH:A01", "BKASH:B02", 500, t),
                tx("E2", "NAGAD:C03", "ROCKET:D04", 500, t.plusMinutes(10)),
                tx("E3", "BKASH:E05", "NAGAD:F06", 500, t.plusMinutes(20)),

                // Only two transfers of BDT 700: should not match.
                tx("E4", "BKASH:G07", "BKASH:H08", 700, t.plusMinutes(5)),
                tx("E5", "NAGAD:I09", "ROCKET:J10", 700, t.plusMinutes(15)),

                // Three BDT 900 transfers spread beyond 60 minutes: no match.
                tx("E6", "BKASH:K11", "BKASH:L12", 900, t),
                tx("E7", "NAGAD:M13", "ROCKET:N14", 900, t.plusMinutes(40)),
                tx("E8", "BKASH:O15", "NAGAD:P16", 900, t.plusMinutes(80))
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
