
package com.mfsfraudgraph.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.mfsfraudgraph.model.DetectionRule;
import com.mfsfraudgraph.model.DetectionRule.RuleVersion;
import com.mfsfraudgraph.repository.DetectionRuleRepository;

@Service
public class RuleService {

    private final DetectionRuleRepository ruleRepository;

    public RuleService(DetectionRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    public List<DetectionRule> getAllRules() {
        return ruleRepository.findAllByOrderByNameAsc();
    }

    public DetectionRule getRuleById(String id) {
        return ruleRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Detection rule not found."));
    }

    public DetectionRule createRule(
            String name,
            String description,
            BigDecimal limit,
            String username) {

        validateRule(name, limit);

        DetectionRule rule = new DetectionRule();

        Instant now = Instant.now();

        rule.setName(name.trim());
        rule.setDescription(description == null ? "" : description.trim());
        rule.setLimit(limit);
        rule.setEnabled(true);
        rule.setCurrentVersion(1);
        rule.setVersionHistory(new ArrayList<>());
        rule.setCreatedAt(now);
        rule.setUpdatedAt(now);

        return ruleRepository.save(rule);
    }

    public DetectionRule updateRule(
            String id,
            BigDecimal newLimit,
            boolean enabled,
            String changeNote,
            String username) {

        if (newLimit == null || newLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Rule limit must be greater than zero.");
        }

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "A valid administrator is required.");
        }

        DetectionRule rule = getRuleById(id);

        // Do not create a new version if nothing changed.
        boolean limitChanged =
                rule.getLimit().compareTo(newLimit) != 0;

        boolean enabledChanged =
                rule.isEnabled() != enabled;

        if (!limitChanged && !enabledChanged) {
            return rule;
        }

        Instant now = Instant.now();

        // Preserve the old version before changing the rule.
        RuleVersion oldVersion = new RuleVersion(
                rule.getCurrentVersion(),
                rule.getLimit(),
                rule.isEnabled(),
                now,
                username,
                changeNote == null ? "Rule updated" : changeNote.trim()
        );

        if (rule.getVersionHistory() == null) {
            rule.setVersionHistory(new ArrayList<>());
        }

        rule.getVersionHistory().add(oldVersion);

        rule.setLimit(newLimit);
        rule.setEnabled(enabled);
        rule.setCurrentVersion(rule.getCurrentVersion() + 1);
        rule.setUpdatedAt(now);

        return ruleRepository.save(rule);
    }

    public List<RuleVersion> getVersionHistory(String id) {
        DetectionRule rule = getRuleById(id);

        if (rule.getVersionHistory() == null) {
            return List.of();
        }

        return rule.getVersionHistory();
    }

    public RuleVersion getSpecificVersion(String id, int versionNumber) {
        DetectionRule rule = getRuleById(id);

        if (rule.getCurrentVersion() == versionNumber) {
            return new RuleVersion(
                    rule.getCurrentVersion(),
                    rule.getLimit(),
                    rule.isEnabled(),
                    rule.getUpdatedAt(),
                    "Current version",
                    "Current rule configuration"
            );
        }

        return rule.getVersionHistory().stream()
                .filter(version -> version.getVersion() == versionNumber)
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Requested rule version not found."));
    }

    private void validateRule(String name, BigDecimal limit) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Rule name cannot be empty.");
        }

        if (limit == null || limit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Rule limit must be greater than zero.");
        }
    }
}
