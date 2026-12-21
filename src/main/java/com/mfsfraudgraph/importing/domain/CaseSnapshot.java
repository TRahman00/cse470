package com.mfsfraudgraph.importing.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * F5: a frozen copy of one case at the moment it was exported.
 *
 * Everything an investigator needs is copied here (case details, alerts, the
 * rule version each alert used, supporting transaction IDs and decisions).
 * Records cannot be changed after creation, and later changes to the case,
 * its alerts or its rules do not touch an export that was already saved.
 */
public record CaseSnapshot(
        String caseId,
        String title,
        String description,
        String status,
        String assignedReviewer,
        String closureReason,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime closedAt,
        List<AlertEntry> alerts,
        List<String> transactionIds,
        List<RuleVersionEntry> ruleVersions,
        List<DecisionEntry> decisions,
        List<String> missingAlertIds) {

    /** One alert of the case, with the rule version it used when it was raised. */
    public record AlertEntry(
            String alertId,
            String ruleName,
            int ruleVersion,
            BigDecimal ruleLimit,
            String supportingTransactionId,
            String reason,
            LocalDateTime raisedAt) {
    }

    /** One rule version used by the case, and how many of its alerts used it. */
    public record RuleVersionEntry(
            String ruleName,
            int ruleVersion,
            BigDecimal ruleLimit,
            int alertCount) {
    }

    /** One decision from the case's history (F20). */
    public record DecisionEntry(
            String decision,
            String reason,
            String reviewer,
            LocalDateTime recordedAt) {
    }
}
