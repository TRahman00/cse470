package com.bracu.fraudgraph.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * F5 reads investigation cases created by F19 (collection "investigation_cases").
 * This class only mirrors the fields F5 needs. F5 never writes to this collection.
 */
@Document("investigation_cases")
public class CaseRecord {

    @Id
    private String id;
    private String title;
    private String description;
    private List<String> alertIds = new ArrayList<>();
    private String assignedReviewer;
    private String status;
    private String closureReason;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime closedAt;

    public CaseRecord() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public List<String> getAlertIds() { return alertIds; }
    public void setAlertIds(List<String> alertIds) { this.alertIds = alertIds; }
    public String getAssignedReviewer() { return assignedReviewer; }
    public void setAssignedReviewer(String assignedReviewer) { this.assignedReviewer = assignedReviewer; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getClosureReason() { return closureReason; }
    public void setClosureReason(String closureReason) { this.closureReason = closureReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
}
