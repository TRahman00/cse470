package com.bracu.fraudgraph.service;

import com.bracu.fraudgraph.domain.CaseSnapshot;
import com.bracu.fraudgraph.domain.CaseSnapshot.AlertEntry;
import com.bracu.fraudgraph.domain.CaseSnapshot.DecisionEntry;
import com.bracu.fraudgraph.domain.CaseSnapshot.RuleVersionEntry;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** F5: the report text is built only from the snapshot. */
class CaseReportRendererTest {

    private final CaseReportRenderer renderer = new CaseReportRenderer();
    private final LocalDateTime generatedAt = LocalDateTime.of(2026, 12, 18, 14, 30, 0);

    private CaseSnapshot fullSnapshot() {
        return new CaseSnapshot("c1", "Rapid forwarding ring", "Check T101 and T102",
                "Under Review", "investigator", null,
                LocalDateTime.of(2026, 12, 1, 9, 0), LocalDateTime.of(2026, 12, 2, 9, 0), null,
                List.of(new AlertEntry("a1", "Quick Onward Transfer", 2, new BigDecimal("5.00"),
                        "T101", "Out in 3 minutes", LocalDateTime.of(2026, 12, 1, 8, 0))),
                List.of("T101"),
                List.of(new RuleVersionEntry("Quick Onward Transfer", 2, new BigDecimal("5.00"), 1)),
                List.of(new DecisionEntry("Escalate", "Pattern repeats", "investigator",
                        LocalDateTime.of(2026, 12, 2, 10, 0))),
                List.of());
    }

    @Test
    void reportContainsAllSnapshotParts() {
        String report = renderer.render("e1", generatedAt, "investigator", fullSnapshot());

        assertTrue(report.contains("Export ID : e1"));
        assertTrue(report.contains("2026-12-18 14:30:00"));
        assertTrue(report.contains("Rapid forwarding ring"));
        assertTrue(report.contains("Quick Onward Transfer, version 2, limit 5  [1 alert(s)]"));
        assertTrue(report.contains("Supporting transaction : T101"));
        assertTrue(report.contains("SUPPORTING TRANSACTION IDS (1)"));
        assertTrue(report.contains("2026-12-02 10:00:00 | Escalate | reviewer: investigator"));
        assertTrue(report.contains("Reason: Pattern repeats"));
    }

    @Test
    void sameSnapshotAlwaysGivesIdenticalText() {
        String first = renderer.render("e1", generatedAt, "investigator", fullSnapshot());
        String second = renderer.render("e1", generatedAt, "investigator", fullSnapshot());
        assertEquals(first, second);
    }

    @Test
    void emptyAndMissingValuesAreShownAsDashesNotErrors() {
        CaseSnapshot empty = new CaseSnapshot("c2", "Bare case", null, "Open", null, null,
                null, null, null, List.of(), List.of(), List.of(), List.of(), List.of("gone-1"));

        String report = renderer.render("e2", generatedAt, "investigator", empty);

        assertTrue(report.contains("Description       : -"));
        assertTrue(report.contains("RULE VERSIONS USED (0)"));
        assertTrue(report.contains("(no decisions recorded)"));
        assertTrue(report.contains("no longer found: gone-1"));
    }
}
