package com.mfsfraudgraph.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.AlertGroup;
import com.mfsfraudgraph.repository.AlertGroupRepository;
import com.mfsfraudgraph.repository.AlertRepository;

@Service
public class AlertGroupingService {

    private final AlertRepository alertRepository;
    private final AlertGroupRepository alertGroupRepository;

    public AlertGroupingService(AlertRepository alertRepository,
                                AlertGroupRepository alertGroupRepository) {
        this.alertRepository = alertRepository;
        this.alertGroupRepository = alertGroupRepository;
    }

    public List<AlertGroup> getAllGroups() {
        return alertGroupRepository.findAll();
    }

    public AlertGroup getGroupById(String groupId) {
        return alertGroupRepository.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Alert group not found: " + groupId));
    }

    public Alert getAlertById(String alertId) {
        return alertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Alert not found: " + alertId));
    }

    public List<Alert> getAlertsForGroup(String groupId) {
        AlertGroup group = getGroupById(groupId);
        List<Alert> alerts = new ArrayList<>();
        for (String alertId : group.getAlertIds()) {
            alertRepository.findById(alertId).ifPresent(alerts::add);
        }
        return alerts;
    }

    /**
     * Groups all existing alerts that share the supplied supporting transaction.
     * Repeating the operation updates the existing group instead of creating a
     * second group for the same transaction.
     */
    public AlertGroup groupAlerts(String supportingTransactionId, String reason) {
        if (supportingTransactionId == null || supportingTransactionId.isBlank()) {
            throw new IllegalArgumentException("Supporting transaction ID is required.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A grouping reason is required.");
        }

        String transactionId = supportingTransactionId.trim();
        List<Alert> matchingAlerts =
                alertRepository.findBySupportingTransactionId(transactionId);

        Set<String> uniqueAlertIds = new LinkedHashSet<>();
        for (Alert alert : matchingAlerts) {
            if (alert.getId() != null) {
                uniqueAlertIds.add(alert.getId());
            }
        }

        if (uniqueAlertIds.size() < 2) {
            throw new IllegalArgumentException(
                    "At least two separate alerts must share this supporting transaction.");
        }

        Instant now = Instant.now();
        AlertGroup group = alertGroupRepository
                .findBySupportingTransactionId(transactionId)
                .orElseGet(() -> new AlertGroup(
                        transactionId, new ArrayList<>(), reason.trim(), now, now));

        Set<String> combinedIds = new LinkedHashSet<>(group.getAlertIds());
        combinedIds.addAll(uniqueAlertIds);

        group.setAlertIds(new ArrayList<>(combinedIds));
        group.setReason(reason.trim());
        group.setUpdatedAt(now);

        if (group.getCreatedAt() == null) {
            group.setCreatedAt(now);
        }

        return alertGroupRepository.save(group);
    }
}
