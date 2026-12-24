package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.detection.domain.PatternMatch;
import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.AnalysisRun;
import com.mfsfraudgraph.repository.AlertRepository;
import com.mfsfraudgraph.service.AnalysisRunService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Explicitly persist matches to the existing Alert/AnalysisRun schema (never on GET). */
@Service
public class DetectionPersistenceService {
    private final ImportedSnapshotService imported;
    private final TransferChainAnalysisService paths;
    private final CycleAnalysisService cycles;
    private final ForwardingAnalysisService forwarding;
    private final MultipleCounterpartyAnalysisService counterparties;
    private final RepeatedEqualValueAnalysisService equalValue;
    private final AlertRepository alerts;
    private final AnalysisRunService runs;
    private final RuleConfigurationService configurations;

    public DetectionPersistenceService(ImportedSnapshotService imported,
            TransferChainAnalysisService paths, CycleAnalysisService cycles,
            ForwardingAnalysisService forwarding,
            MultipleCounterpartyAnalysisService counterparties,
            RepeatedEqualValueAnalysisService equalValue, AlertRepository alerts,
            AnalysisRunService runs, RuleConfigurationService configurations) {
        this.imported = imported;
        this.paths = paths;
        this.cycles = cycles;
        this.forwarding = forwarding;
        this.counterparties = counterparties;
        this.equalValue = equalValue;
        this.alerts = alerts;
        this.runs = runs;
        this.configurations = configurations;
    }

    public record SaveResult(String feature, int matchCount,
                             int alertsCreated, int alreadySaved, String runId) { }

    public SaveResult save(String feature, Map<String, Integer> supplied) {
        Map<String, Integer> p = new TreeMap<>(supplied);
        validate(feature, p);
        var dataset = imported.loadLatest();
        if (dataset.snapshotId() == null || dataset.snapshotId().isBlank()) {
            throw new IllegalStateException("Imported dataset has no persistent ID");
        }

        var fallback = switch (feature) {
            case "paths" -> paths.defaultRule(p.get("maxHops"), p.get("maxDurationMinutes"));
            case "cycles" -> cycles.defaultRule(p.get("maxDurationMinutes"));
            case "forwarding" -> forwarding.defaultRule(p.get("maxGapMinutes"));
            case "counterparties" -> counterparties.defaultRule(p.get("minCounterparties"), p.get("windowMinutes"));
            case "equal-value" -> equalValue.defaultRule(p.get("minTransfers"), p.get("windowMinutes"));
            default -> throw new IllegalArgumentException("Unknown detection module");
        };

        var applied = configurations.resolve(fallback);
        if (!applied.rule().isEnabled()) throw new IllegalStateException("Detection rule is disabled");
        if (applied.managedId() != null && !applied.rule().getParameters().get(applied.primaryParameter())
                .equals(String.valueOf(p.get(applied.primaryParameter())))) {
            throw new IllegalArgumentException("Rule limit changed; refresh detection before saving");
        }
        List<PatternMatch> matches = switch (feature) {
            case "paths" -> paths.run(dataset.graph(), applied.rule());
            case "cycles" -> cycles.run(dataset.graph(), applied.rule());
            case "forwarding" -> forwarding.run(dataset.graph(), applied.rule());
            case "counterparties" -> counterparties.run(dataset.graph(), applied.rule());
            case "equal-value" -> equalValue.run(dataset.graph(), applied.rule());
            default -> throw new IllegalArgumentException("Unknown detection module");
        };

        String ruleId = switch (feature) {
            case "paths" -> "F11";
            case "cycles" -> "F12";
            case "forwarding" -> "F13";
            case "counterparties" -> "F14";
            case "equal-value" -> "F15";
            default -> throw new IllegalArgumentException("Unknown detection module");
        };
        String ruleName = switch (feature) {
            case "paths" -> "F11 Time-Ordered Transfer Paths";
            case "cycles" -> "F12 Time-Ordered Cycles";
            case "forwarding" -> "F13 Rapid Onward Transfers";
            case "counterparties" -> "F14 Multiple Counterparties";
            case "equal-value" -> "F15 Repeated Equal-Value Transfers";
            default -> throw new IllegalArgumentException("Unknown detection module");
        };
        if (applied.managedId() != null) { ruleId = applied.managedId(); ruleName = applied.managedName(); }
        int threshold = switch (feature) {
            case "paths", "cycles" -> p.get("maxDurationMinutes");
            case "forwarding" -> p.get("maxGapMinutes");
            case "counterparties" -> p.get("minCounterparties");
            case "equal-value" -> p.get("minTransfers");
            default -> throw new IllegalArgumentException("Unknown detection module");
        };
        String parameters = p.toString();
        // Include the applied rule identity, parameters and version.
        String runRuleKey = ruleId + parameters;
        AnalysisRun run = runs.startRun(dataset.snapshotId(), Map.of(runRuleKey, applied.rule().getVersion()));
        int created = 0;
        int existing = 0;
        List<String> findingFingerprints = new ArrayList<>();

        for (PatternMatch match : matches) {
            if (match.getOrderedTransactionIds().isEmpty()) {
                throw new IllegalStateException("Detector returned a match without evidence");
            }
            // Semantic fingerprint (without threshold) enables meaningful F10 comparisons.
            findingFingerprints.add(match.getFingerprint());
            String id = "det-" + sha256(dataset.snapshotId() + "|" + ruleId + "|" +
                    parameters + "|" + match.getFingerprint()).substring(0, 32);
            if (alerts.existsById(id)) {
                existing++;
                continue;
            }
            String evidenceIds = String.join(" -> ", match.getOrderedTransactionIds());
            String reason = "Imported CSV: " + dataset.fileName() +
                    "; pattern: " + match.getPatternType() +
                    "; transaction evidence: " + evidenceIds +
                    "; parameters: " + parameters + ". " + match.getExplanation() +
                    " A match requires human review and does not prove fraud.";
            Alert alert = new Alert(ruleId, ruleName, match.getRuleVersion(),
                    BigDecimal.valueOf(threshold), true,
                    match.getOrderedTransactionIds().get(0), reason, Instant.now());
            alert.setId(id);
            alerts.save(alert);
            created++;
        }

        // Re-run is idempotent: complete only a run still in RUNNING state.
        if ("RUNNING".equals(run.getStatus())) {
            runs.completeRun(run.getId(), findingFingerprints);
        } else if (!"COMPLETED".equals(run.getStatus())) {
            throw new IllegalStateException("Analysis run is in unexpected state: " + run.getStatus());
        }
        return new SaveResult(feature, matches.size(), created, existing, run.getId());
    }

    private static void validate(String feature, Map<String, Integer> p) {
        List<String> required = switch (feature) {
            case "paths" -> List.of("maxHops", "maxDurationMinutes");
            case "cycles" -> List.of("maxDurationMinutes");
            case "forwarding" -> List.of("maxGapMinutes");
            case "counterparties" -> List.of("minCounterparties", "windowMinutes");
            case "equal-value" -> List.of("minTransfers", "windowMinutes");
            default -> throw new IllegalArgumentException("Unknown detection module: " + feature);
        };
        if (!p.keySet().equals(new java.util.HashSet<>(required))) {
            throw new IllegalArgumentException("Unexpected detection parameters");
        }
        for (Map.Entry<String, Integer> e : p.entrySet()) {
            int value = e.getValue();
            int max = e.getKey().equals("maxHops") ? 10 : 10080;
            if (value < 1 || value > max) {
                throw new IllegalArgumentException(e.getKey() + " must be between 1 and " + max);
            }
        }
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}