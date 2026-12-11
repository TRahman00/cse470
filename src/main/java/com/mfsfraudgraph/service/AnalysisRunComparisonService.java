package com.mfsfraudgraph.service;

import com.mfsfraudgraph.model.AnalysisRun;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

@Service
public class AnalysisRunComparisonService {

    public record RuleChange(
            Integer previousVersion,
            Integer currentVersion) {
    }

    public record ComparisonResult(
            String firstRunId,
            String secondRunId,
            String firstDatasetId,
            String secondDatasetId,
            String firstStatus,
            String secondStatus,
            int firstFindingCount,
            int secondFindingCount,
            List<String> commonFindings,
            List<String> addedFindings,
            List<String> removedFindings,
            Map<String, RuleChange> changedRules) {
    }

    // F10: Compare two existing analysis runs
    public ComparisonResult compare(
            AnalysisRun first,
            AnalysisRun second) {
        if (first == null || second == null) {
            throw new IllegalArgumentException(
                    "Both analysis runs are required");
        }

        Set<String> firstFindings = new LinkedHashSet<>(
                first.getGeneratedFindings() == null
                        ? List.of()
                        : first.getGeneratedFindings());

        Set<String> secondFindings = new LinkedHashSet<>(
                second.getGeneratedFindings() == null
                        ? List.of()
                        : second.getGeneratedFindings());

        List<String> common = new ArrayList<>();
        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();

        for (String finding : secondFindings) {
            if (firstFindings.contains(finding)) {
                common.add(finding);
            } else {
                added.add(finding);
            }
        }

        for (String finding : firstFindings) {
            if (!secondFindings.contains(finding)) {
                removed.add(finding);
            }
        }

        Map<String, Integer> firstRules = first.getRuleVersions() == null
                ? Map.of()
                : first.getRuleVersions();

        Map<String, Integer> secondRules = second.getRuleVersions() == null
                ? Map.of()
                : second.getRuleVersions();

        Map<String, RuleChange> changedRules = new TreeMap<>();

        Set<String> allRuleNames = new TreeSet<>();
        allRuleNames.addAll(firstRules.keySet());
        allRuleNames.addAll(secondRules.keySet());

        for (String ruleName : allRuleNames) {
            Integer before = firstRules.get(ruleName);
            Integer after = secondRules.get(ruleName);

            if (!Objects.equals(before, after)) {
                changedRules.put(
                        ruleName,
                        new RuleChange(before, after));
            }
        }

        return new ComparisonResult(
                first.getId(),
                second.getId(),
                first.getDatasetId(),
                second.getDatasetId(),
                first.getStatus(),
                second.getStatus(),
                firstFindings.size(),
                secondFindings.size(),
                List.copyOf(common),
                List.copyOf(added),
                List.copyOf(removed),
                Map.copyOf(changedRules));
    }
}
