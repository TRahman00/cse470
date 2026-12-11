package com.mfsfraudgraph.service;

import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.InvestigationCase;
import com.mfsfraudgraph.repository.AlertRepository;
import com.mfsfraudgraph.repository.InvestigationCaseRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class InvestigationCaseService {

    private final InvestigationCaseRepository caseRepository;
    private final AlertRepository alertRepository;

    public InvestigationCaseService(InvestigationCaseRepository caseRepository,
                                    AlertRepository alertRepository) {
        this.caseRepository = caseRepository;
        this.alertRepository = alertRepository;
    }

    public List<InvestigationCase> getAllCases() {
        return caseRepository.findAll();
    }

    public InvestigationCase getCaseById(String id) {
        return caseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Investigation case not found."));
    }

    public List<Alert> getAllAlerts() {
        return alertRepository.findAll();
    }

    public List<Alert> getAlertsForCase(String caseId) {
        InvestigationCase investigationCase = getCaseById(caseId);
        return alertRepository.findAllById(investigationCase.getAlertIds());
    }

    public InvestigationCase createCase(String title, String description,
                                         List<String> alertIds, String assignedReviewer) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Case title is required.");
        }
        if (assignedReviewer == null || assignedReviewer.isBlank()) {
            throw new IllegalArgumentException("A reviewer must be assigned to the case.");
        }
        if (alertIds == null || alertIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one alert for the case.");
        }

        List<String> cleanAlertIds = new ArrayList<>(
                new LinkedHashSet<>(alertIds.stream()
                        .filter(id -> id != null && !id.isBlank())
                        .map(String::trim)
                        .toList())
        );
        if (cleanAlertIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one valid alert.");
        }

        List<Alert> foundAlerts = alertRepository.findAllById(cleanAlertIds);
        if (foundAlerts.size() != cleanAlertIds.size()) {
            throw new IllegalArgumentException("One or more selected alerts do not exist.");
        }

        LocalDateTime now = LocalDateTime.now();
        InvestigationCase investigationCase = new InvestigationCase();
        investigationCase.setTitle(title.trim());
        investigationCase.setDescription(description == null ? "" : description.trim());
        investigationCase.setAlertIds(cleanAlertIds);
        investigationCase.setAssignedReviewer(assignedReviewer.trim());
        investigationCase.setStatus(InvestigationCase.OPEN);
        investigationCase.setCreatedAt(now);
        investigationCase.setUpdatedAt(now);
        return caseRepository.save(investigationCase);
    }

    public InvestigationCase assignReviewer(String caseId, String reviewer) {
        if (reviewer == null || reviewer.isBlank()) {
            throw new IllegalArgumentException("Reviewer name is required.");
        }
        InvestigationCase investigationCase = getCaseById(caseId);
        if (InvestigationCase.CLOSED.equals(investigationCase.getStatus())) {
            throw new IllegalArgumentException("A closed case cannot be reassigned.");
        }
        investigationCase.setAssignedReviewer(reviewer.trim());
        investigationCase.setUpdatedAt(LocalDateTime.now());
        return caseRepository.save(investigationCase);
    }

    public InvestigationCase updateStatus(String caseId, String newStatus, String closureReason) {
        InvestigationCase investigationCase = getCaseById(caseId);
        String currentStatus = investigationCase.getStatus();

        if (InvestigationCase.OPEN.equals(currentStatus)
                && InvestigationCase.UNDER_REVIEW.equals(newStatus)) {
            investigationCase.setStatus(InvestigationCase.UNDER_REVIEW);
            investigationCase.setClosureReason(null);
        } else if (InvestigationCase.UNDER_REVIEW.equals(currentStatus)
                && InvestigationCase.CLOSED.equals(newStatus)) {
            if (closureReason == null || closureReason.isBlank()) {
                throw new IllegalArgumentException("A closure reason is required before closing a case.");
            }
            investigationCase.setStatus(InvestigationCase.CLOSED);
            investigationCase.setClosureReason(closureReason.trim());
            investigationCase.setClosedAt(LocalDateTime.now());
        } else {
            throw new IllegalArgumentException(
                    "Invalid case status transition. Allowed workflow: Open → Under Review → Closed."
            );
        }

        investigationCase.setUpdatedAt(LocalDateTime.now());
        return caseRepository.save(investigationCase);
    }
}
