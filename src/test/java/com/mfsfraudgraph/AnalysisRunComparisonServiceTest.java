package com.mfsfraudgraph;

import com.mfsfraudgraph.model.AnalysisRun;
import com.mfsfraudgraph.service.AnalysisRunComparisonService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AnalysisRunComparisonServiceTest {

    private AnalysisRunComparisonService service;
    private AnalysisRun first;
    private AnalysisRun second;

    @BeforeEach
    void setUp() {
        service = new AnalysisRunComparisonService();

        first = new AnalysisRun();
        first.setId("run-1");
        first.setDatasetId("demo-dataset");
        first.setStatus("COMPLETED");
        first.setRuleVersions(Map.of(
                "cycleDetection", 1,
                "rapidTransfer", 1));
        first.setGeneratedFindings(List.of(
                "Cycle detected",
                "Rapid transfer"));

        second = new AnalysisRun();
        second.setId("run-2");
        second.setDatasetId("demo-dataset");
        second.setStatus("COMPLETED");
        second.setRuleVersions(Map.of(
                "cycleDetection", 2,
                "rapidTransfer", 1,
                "multiCounterparty", 1));
        second.setGeneratedFindings(List.of(
                "Cycle detected",
                "Multiple counterparties",
                "High-frequency transfers"));
    }

    @Test
    void shouldCountFindingsCorrectly() {
        var result = service.compare(first, second);

        assertEquals(2, result.firstFindingCount());
        assertEquals(3, result.secondFindingCount());
    }

    @Test
    void shouldIdentifyAddedRemovedAndCommonFindings() {
        var result = service.compare(first, second);

        assertEquals(
                List.of("Cycle detected"),
                result.commonFindings());

        assertEquals(
                List.of(
                        "Multiple counterparties",
                        "High-frequency transfers"),
                result.addedFindings());

        assertEquals(
                List.of("Rapid transfer"),
                result.removedFindings());
    }

    @Test
    void shouldDetectRuleVersionChanges() {
        var result = service.compare(first, second);

        assertEquals(2, result.changedRules().size());

        var cycleChange = result.changedRules().get("cycleDetection");

        assertEquals(1, cycleChange.previousVersion());
        assertEquals(2, cycleChange.currentVersion());

        var newRule = result.changedRules().get("multiCounterparty");

        assertNull(newRule.previousVersion());
        assertEquals(1, newRule.currentVersion());

        assertFalse(
                result.changedRules().containsKey("rapidTransfer"));
    }

    @Test
    void shouldRejectMissingAnalysisRuns() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.compare(null, second));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.compare(first, null));
    }
}
