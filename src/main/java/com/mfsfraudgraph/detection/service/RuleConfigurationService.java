package com.mfsfraudgraph.detection.service;

import com.mfsfraudgraph.detection.domain.DetectionRule;
import com.mfsfraudgraph.service.RuleService;
import com.mfsfraudgraph.service.RuleIdentity;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class RuleConfigurationService {
    private final RuleService rules;
    public RuleConfigurationService(RuleService rules) { this.rules = rules; }

    public record Applied(DetectionRule rule, String managedId, String managedName, String primaryParameter) {}

    public Applied resolve(DetectionRule fallback) {
        String feature = "F" + fallback.getRuleId();
        String key = switch (feature) {
            case "F11", "F12" -> "maxDurationMinutes";
            case "F13" -> "maxGapMinutes";
            case "F14" -> "minCounterparties";
            case "F15" -> "minTransfers";
            default -> throw new IllegalArgumentException("Unknown detector");
        };
        var candidates = rules.getAllRules().stream().filter(rule ->
                RuleIdentity.key(feature).equals(RuleIdentity.key(rule.getName()))).toList();
        if (candidates.isEmpty()) return new Applied(fallback, null, null, key);
        if (candidates.size() != 1) throw new IllegalArgumentException("Multiple rules configured for " + feature);
        var managed = candidates.get(0);
        int limit;
        try { limit = managed.getLimit().intValueExact(); }
        catch (ArithmeticException ex) { throw new IllegalArgumentException("Managed limit must be a whole number"); }
        if (limit < 1 || limit > 10080) throw new IllegalArgumentException("Managed limit must be between 1 and 10080");
        var parameters = new TreeMap<>(fallback.getParameters());
        parameters.put(key, String.valueOf(limit));
        return new Applied(new DetectionRule(fallback.getRuleId(), managed.getCurrentVersion(),
                fallback.getRuleType(), parameters, managed.isEnabled()), managed.getId(), managed.getName(), key);
    }
}
