
package com.mfsfraudgraph;

import com.mfsfraudgraph.model.ReviewEvent;
import com.mfsfraudgraph.repository.InvestigationCaseRepository;
import com.mfsfraudgraph.repository.ReviewEventRepository;
import com.mfsfraudgraph.service.ReviewEventService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewEventServiceTest {

    @Mock
    private ReviewEventRepository reviewEventRepository;

    @Mock
    private InvestigationCaseRepository caseRepository;

    @InjectMocks
    private ReviewEventService reviewEventService;

    @Test
    void recordsDecisionWithReviewerReasonAndTimestamp() {

        when(caseRepository.existsById("case-1")).thenReturn(true);

        when(reviewEventRepository.insert(any(ReviewEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ReviewEvent result = reviewEventService.recordDecision(
                "case-1",
                "Escalate for further review",
                "Several linked alerts require review.",
                "reviewer1"
        );

        assertEquals("case-1", result.getCaseId());
        assertEquals("Escalate for further review", result.getDecision());
        assertEquals("Several linked alerts require review.", result.getReason());
        assertEquals("reviewer1", result.getReviewer());
        assertNotNull(result.getRecordedAt());

        verify(reviewEventRepository).insert(any(ReviewEvent.class));
    }

    @Test
    void savesChangedConclusionAsAnotherEventWithoutReplacingEarlierEvent() {

        when(caseRepository.existsById("case-1")).thenReturn(true);

        ReviewEvent first = new ReviewEvent();
        first.setCaseId("case-1");
        first.setDecision("Suspicious");
        first.setReason("Initial assessment.");
        first.setReviewer("reviewer1");

        ReviewEvent second = new ReviewEvent();
        second.setCaseId("case-1");
        second.setDecision("Not suspicious");
        second.setReason("New evidence changed the conclusion.");
        second.setReviewer("reviewer2");

        when(reviewEventRepository.insert(any(ReviewEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        reviewEventService.recordDecision(
                "case-1",
                first.getDecision(),
                first.getReason(),
                first.getReviewer()
        );

        reviewEventService.recordDecision(
                "case-1",
                second.getDecision(),
                second.getReason(),
                second.getReviewer()
        );

        verify(reviewEventRepository, times(2))
                .insert(any(ReviewEvent.class));

        verify(reviewEventRepository, never())
                .save(any(ReviewEvent.class));

        verify(reviewEventRepository, never())
                .delete(any(ReviewEvent.class));
    }

    @Test
    void rejectsBlankDecision() {

        assertThrows(
                IllegalArgumentException.class,
                () -> reviewEventService.recordDecision(
                        "case-1", " ", "Reason", "reviewer1"
                )
        );

        verify(reviewEventRepository, never())
                .insert(any(ReviewEvent.class));
    }

    @Test
    void rejectsBlankReason() {

        assertThrows(
                IllegalArgumentException.class,
                () -> reviewEventService.recordDecision(
                        "case-1", "Decision", " ", "reviewer1"
                )
        );

        verify(reviewEventRepository, never())
                .insert(any(ReviewEvent.class));
    }

    @Test
    void rejectsBlankReviewer() {

        assertThrows(
                IllegalArgumentException.class,
                () -> reviewEventService.recordDecision(
                        "case-1", "Decision", "Reason", " "
                )
        );

        verify(reviewEventRepository, never())
                .insert(any(ReviewEvent.class));
    }

    @Test
    void rejectsUnknownCase() {

        when(caseRepository.existsById("missing")).thenReturn(false);

        assertThrows(
                IllegalArgumentException.class,
                () -> reviewEventService.recordDecision(
                        "missing", "Decision", "Reason", "reviewer1"
                )
        );

        verify(reviewEventRepository, never())
                .insert(any(ReviewEvent.class));
    }

    @Test
    void returnsCaseHistoryNewestFirstFromRepository() {

        when(caseRepository.existsById("case-1")).thenReturn(true);

        ReviewEvent event = new ReviewEvent();
        event.setCaseId("case-1");

        when(reviewEventRepository.findByCaseIdOrderByRecordedAtDesc("case-1"))
                .thenReturn(List.of(event));

        List<ReviewEvent> result =
                reviewEventService.getDecisionHistory("case-1");

        assertEquals(1, result.size());
        assertSame(event, result.get(0));
    }
}
