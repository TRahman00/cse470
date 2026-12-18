package com.bracu.fraudgraph.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * F5 reads alerts raised by the detection rules (collection "alerts").
 * The alert already carries a copy of the rule name, version and limit that
 * were valid when it was raised (F17), so F5 reads them from here.
 * F5 never writes to this collection.
 */
@Document("alerts")
public class AlertRecord {

    @Id
    private String id;
    private String ruleName;
    private int ruleVersion;
    private BigDecimal ruleLimit;
    private String supportingTransactionId;
    private String reason;
    private Instant createdAt;

    public AlertRecord() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }
    public int getRuleVersion() { return ruleVersion; }
    public void setRuleVersion(int ruleVersion) { this.ruleVersion = ruleVersion; }
    public BigDecimal getRuleLimit() { return ruleLimit; }
    public void setRuleLimit(BigDecimal ruleLimit) { this.ruleLimit = ruleLimit; }
    public String getSupportingTransactionId() { return supportingTransactionId; }
    public void setSupportingTransactionId(String supportingTransactionId) {
        this.supportingTransactionId = supportingTransactionId;
    }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
