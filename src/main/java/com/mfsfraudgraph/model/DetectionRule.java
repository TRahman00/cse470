
package com.mfsfraudgraph.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "detection_rules")
public class DetectionRule {

    @Id
    private String id;

    private String name;

    @Indexed(name = "uk_detection_rule_key", unique = true)
    private String ruleKey;

    private String description;
    private BigDecimal limit;
    private boolean enabled = true;
    private int currentVersion = 1;

    // Immutable snapshots of previous rule versions.
    private List<RuleVersion> versionHistory = new ArrayList<>();

    private Instant createdAt;
    private Instant updatedAt;

    public DetectionRule() {
    }

    public static class RuleVersion {

        private int version;
        private BigDecimal limit;
        private boolean enabled;
        private Instant changedAt;
        private String changedBy;
        private String changeNote;

        public RuleVersion() {
        }

        public RuleVersion(int version, BigDecimal limit,
                boolean enabled, Instant changedAt,
                String changedBy, String changeNote) {
            this.version = version;
            this.limit = limit;
            this.enabled = enabled;
            this.changedAt = changedAt;
            this.changedBy = changedBy;
            this.changeNote = changeNote;
        }

        public int getVersion() {
            return version;
        }

        public void setVersion(int version) {
            this.version = version;
        }

        public BigDecimal getLimit() {
            return limit;
        }

        public void setLimit(BigDecimal limit) {
            this.limit = limit;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public Instant getChangedAt() {
            return changedAt;
        }

        public void setChangedAt(Instant changedAt) {
            this.changedAt = changedAt;
        }

        public String getChangedBy() {
            return changedBy;
        }

        public void setChangedBy(String changedBy) {
            this.changedBy = changedBy;
        }

        public String getChangeNote() {
            return changeNote;
        }

        public void setChangeNote(String changeNote) {
            this.changeNote = changeNote;
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRuleKey() {
        return ruleKey;
    }

    public void setRuleKey(String ruleKey) {
        this.ruleKey = ruleKey;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getLimit() {
        return limit;
    }

    public void setLimit(BigDecimal limit) {
        this.limit = limit;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getCurrentVersion() {
        return currentVersion;
    }

    public void setCurrentVersion(int currentVersion) {
        this.currentVersion = currentVersion;
    }

    public List<RuleVersion> getVersionHistory() {
        return versionHistory;
    }

    public void setVersionHistory(List<RuleVersion> versionHistory) {
        this.versionHistory = versionHistory;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
