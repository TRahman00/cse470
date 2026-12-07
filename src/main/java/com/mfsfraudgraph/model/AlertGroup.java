package com.mfsfraudgraph.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A grouping of separate alerts that reference the same supporting transaction.
 * The original Alert documents are never deleted or merged into this document.
 */
@Document(collection = "alert_groups")
public class AlertGroup {

    @Id
    private String id;

    private String supportingTransactionId;
    private List<String> alertIds = new ArrayList<>();
    private String reason;
    private Instant createdAt;
    private Instant updatedAt;

    public AlertGroup() {
    }

    public AlertGroup(String supportingTransactionId, List<String> alertIds,
                      String reason, Instant createdAt, Instant updatedAt) {
        this.supportingTransactionId = supportingTransactionId;
        this.alertIds = alertIds == null ? new ArrayList<>() : new ArrayList<>(alertIds);
        this.reason = reason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSupportingTransactionId() { return supportingTransactionId; }
    public void setSupportingTransactionId(String supportingTransactionId) {
        this.supportingTransactionId = supportingTransactionId;
    }

    public List<String> getAlertIds() { return alertIds; }
    public void setAlertIds(List<String> alertIds) {
        this.alertIds = alertIds == null ? new ArrayList<>() : new ArrayList<>(alertIds);
    }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
