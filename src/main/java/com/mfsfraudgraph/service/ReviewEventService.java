package com.mfsfraudgraph.service;

import com.mfsfraudgraph.model.InvestigationCase;
import com.mfsfraudgraph.model.ReviewEvent;
import com.mfsfraudgraph.repository.InvestigationCaseRepository;
import com.mfsfraudgraph.repository.ReviewEventRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReviewEventService {

    private final ReviewEventRepository reviewEventRepository;
    private final InvestigationCaseRepository caseRepository;

    public ReviewEventService(ReviewEventRepository reviewEventRepository,
                              InvestigationCaseRepository caseRepository) {
        this.reviewEventRepository = reviewEventRepository;
        this.caseRepository = caseRepository;
    }

    public ReviewEvent recordDecision(String caseId, String decision,
                                      String reason, String reviewer) {
        if (caseId == null || caseId.isBlank()) {
            throw new IllegalArgumentException("Case ID is required.");
        }
        if (decision == null || decision.isBlank()) {
            throw new IllegalArgumentException("A decision is required.");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required.");
        }
        if (reviewer == null || reviewer.isBlank()) {
            throw new IllegalArgumentException("Reviewer is required.");
        }

        if (!caseRepository.existsById(caseId)) {
            throw new IllegalArgumentException("Investigation case not found.");
        }

        ReviewEvent event = new ReviewEvent();
        event.setCaseId(caseId);
        event.setDecision(decision.trim());
        event.setReason(reason.trim());
        event.setReviewer(reviewer.trim());
        event.setRecordedAt(LocalDateTime.now());

        // Always insert a new event. Existing review events are never updated or deleted.
        return reviewEventRepository.insert(event);
    }

    public List<ReviewEvent> getDecisionHistory(String caseId) {
        if (caseId == null || caseId.isBlank()) {
            throw new IllegalArgumentException("Case ID is required.");
        }
        if (!caseRepository.existsById(caseId)) {
            throw new IllegalArgumentException("Investigation case not found.");
        }
        return reviewEventRepository.findByCaseIdOrderByRecordedAtDesc(caseId);
    }
}
