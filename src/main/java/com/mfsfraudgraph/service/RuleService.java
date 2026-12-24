
package com.mfsfraudgraph.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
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
                .orElseThrow(() -> new IllegalArgumentException("Rule not found."));
    }

    public synchronized DetectionRule createRule(
            String name,
            String description,
            BigDecimal limit,
            String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "A valid administrator is required.");
        }

        validateRule(name, limit);
        validateManagedLimit(name, limit);

        String key = RuleIdentity.key(name);

        if (getAllRules().stream().anyMatch(rule -> RuleIdentity.key(rule.getName()).equals(key))) {
            throw duplicateRuleException();
        }

        DetectionRule rule = new DetectionRule();
        Instant now = Instant.now();

        rule.setName(name.trim());
        rule.setRuleKey(key);
        rule.setDescription(
                description == null ? "" : description.trim());
        rule.setLimit(limit);
        rule.setEnabled(true);
        rule.setCurrentVersion(1);
        rule.setVersionHistory(new ArrayList<>());
        rule.setCreatedAt(now);
        rule.setUpdatedAt(now);

        try {
            return ruleRepository.save(rule);
        } catch (DuplicateKeyException ex) {
            throw duplicateRuleException();
        }
    }

    public DetectionRule updateRule(
            String id,
            BigDecimal newLimit,
            boolean enabled,
            String changeNote,
            String username) {

        if (newLimit == null ||
                newLimit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Rule limit must be greater than zero.");
        }

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "A valid administrator is required.");
        }

        DetectionRule rule = getRuleById(id);

        validateManagedLimit(rule.getName(), newLimit);

        boolean limitChanged = rule.getLimit().compareTo(newLimit) != 0;

        boolean enabledChanged = rule.isEnabled() != enabled;

        if (!limitChanged && !enabledChanged) {
            return rule;
        }

        Instant now = Instant.now();

        RuleVersion oldVersion = new RuleVersion(
                rule.getCurrentVersion(),
                rule.getLimit(),
                rule.isEnabled(),
                now,
                username,
                changeNote == null
                        ? "Rule updated"
                        : changeNote.trim());

        if (rule.getVersionHistory() == null) {
            rule.setVersionHistory(new ArrayList<>());
        }

        rule.getVersionHistory().add(oldVersion);

        rule.setRuleKey(RuleIdentity.key(rule.getName()));
        rule.setLimit(newLimit);
        rule.setEnabled(enabled);
        rule.setCurrentVersion(rule.getCurrentVersion() + 1);
        rule.setUpdatedAt(now);

        try {
            return ruleRepository.save(rule);
        } catch (DuplicateKeyException ex) {
            throw duplicateRuleException();
        }
    }

    public List<RuleVersion> getVersionHistory(String id) {

        DetectionRule rule = getRuleById(id);

        if (rule.getVersionHistory() == null) {
            return List.of();
        }

        return rule.getVersionHistory();
    }

    public RuleVersion getSpecificVersion(
            String id, int versionNumber) {

        DetectionRule rule = getRuleById(id);

        if (rule.getCurrentVersion() == versionNumber) {
            return new RuleVersion(
                    rule.getCurrentVersion(),
                    rule.getLimit(),
                    rule.isEnabled(),
                    rule.getUpdatedAt(),
                    "Current version",
                    "Current rule configuration");
        }

        return getVersionHistory(id).stream()
                .filter(version -> version.getVersion() == versionNumber)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Requested rule version not found."));
    }

    private IllegalArgumentException duplicateRuleException() {
        return new IllegalArgumentException(
                "A rule already exists for this name or feature. "
                        + "Use Save New Version instead.");
    }

    private void validateManagedLimit(
            String name, BigDecimal limit) {

        if (!RuleIdentity.key(name).startsWith("feature:")) {
            return;
        }

        try {
            int value = limit.intValueExact();

            if (value >= 1 && value <= 10080) {
                return;
            }

        } catch (ArithmeticException ignored) {
            // Reject fractional or out-of-range values.
        }

        throw new IllegalArgumentException(
                "Managed rule limit must be a whole number "
                        + "between 1 and 10080.");
    }

    private void validateRule(String name, BigDecimal limit) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Rule name cannot be empty.");
        }

        if (limit == null ||
                limit.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Rule limit must be greater than zero.");
        }
    }
}
