
package com.mfsfraudgraph;

import com.mfsfraudgraph.service.GraphTransactionService;
import com.mfsfraudgraph.service.GraphTransactionService.Transaction;
import com.mfsfraudgraph.service.GraphTransactionService.TimelineEntry;
import com.mfsfraudgraph.service.GraphTransactionService.Direction;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GraphTransactionServiceTest {

    private GraphTransactionService service;
    private List<Transaction> transactions;

    @BeforeEach
    void setUp() {
        service = new GraphTransactionService();

        transactions = List.of(
                new Transaction(
                        "T003", "C", "A", 9500,
                        Instant.parse("2026-11-29T10:12:00Z")),
                new Transaction(
                        "T001", "A", "B", 10000,
                        Instant.parse("2026-11-29T10:00:00Z")),
                new Transaction(
                        "T004", "A", "D", 3000,
                        Instant.parse("2026-11-29T10:20:00Z")),
                new Transaction(
                        "T002", "B", "C", 9800,
                        Instant.parse("2026-11-29T10:05:00Z")));
    }

    @Test
    void accountTimelineShouldBeChronological() {
        List<TimelineEntry> timeline = service.getAccountTimeline("A", transactions);

        assertEquals(3, timeline.size());

        assertEquals("T001", timeline.get(0).transaction().id());
        assertEquals("T003", timeline.get(1).transaction().id());
        assertEquals("T004", timeline.get(2).transaction().id());
    }

    @Test
    void accountTimelineShouldIdentifyDirections() {
        List<TimelineEntry> timeline = service.getAccountTimeline("A", transactions);

        assertEquals(
                Direction.OUTGOING,
                timeline.get(0).direction());

        assertEquals(
                Direction.INCOMING,
                timeline.get(1).direction());

        assertEquals(
                Direction.OUTGOING,
                timeline.get(2).direction());
    }

    @Test
    void replayShouldFollowChronologicalOrder() {
        List<Transaction> replay = service.getReplaySequence(
                List.of("T003", "T001", "T002"),
                transactions);

        assertEquals(3, replay.size());
        assertEquals("T001", replay.get(0).id());
        assertEquals("T002", replay.get(1).id());
        assertEquals("T003", replay.get(2).id());
    }

    @Test
    void unknownAccountShouldHaveEmptyTimeline() {
        List<TimelineEntry> timeline = service.getAccountTimeline("UNKNOWN", transactions);

        assertTrue(timeline.isEmpty());
    }

    @Test
    void replayShouldIgnoreUnknownTransactionIds() {
        List<Transaction> replay = service.getReplaySequence(
                List.of("T001", "UNKNOWN"),
                transactions);

        assertEquals(1, replay.size());
        assertEquals("T001", replay.get(0).id());
    }
}
