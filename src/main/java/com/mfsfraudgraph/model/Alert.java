package com.mfsfraudgraph.model;

import java.math.BigDecimal;
import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * An individual alert raised by a detection rule.
 *
 * Rule fields are copied into this document when the alert is created.
 * They are a historical snapshot and are not read dynamically from
 * DetectionRule, so later rule edits do not rewrite old alerts.
 */
@Document(collection = "alerts")
public class Alert {

    @Id
    private String id;

    private String ruleId;
    private String ruleName;
    private int ruleVersion;
    private BigDecimal ruleLimit;
    private boolean ruleEnabled;

    private String supportingTransactionId;
    private String reason;
    private Instant createdAt;

    public Alert() {
    }

    public Alert(String ruleId, String ruleName, int ruleVersion,
                 BigDecimal ruleLimit, boolean ruleEnabled,
                 String supportingTransactionId, String reason,
                 Instant createdAt) {
        this.ruleId = ruleId;
        this.ruleName = ruleName;
        this.ruleVersion = ruleVersion;
        this.ruleLimit = ruleLimit;
        this.ruleEnabled = ruleEnabled;
        this.supportingTransactionId = supportingTransactionId;
        this.reason = reason;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getRuleId() { return ruleId; }
    public void setRuleId(String ruleId) { this.ruleId = ruleId; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public int getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(int ruleVersion) { this.ruleVersion = ruleVersion; }

    public BigDecimal getRuleLimit() { return ruleLimit; }
    public void setRuleLimit(BigDecimal ruleLimit) { this.ruleLimit = ruleLimit; }

    public boolean isRuleEnabled() { return ruleEnabled; }
    public void setRuleEnabled(boolean ruleEnabled) { this.ruleEnabled = ruleEnabled; }

    public String getSupportingTransactionId() { return supportingTransactionId; }
    public void setSupportingTransactionId(String supportingTransactionId) {
        this.supportingTransactionId = supportingTransactionId;
    }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
