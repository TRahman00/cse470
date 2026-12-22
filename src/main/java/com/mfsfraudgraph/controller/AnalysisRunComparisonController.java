
package com.mfsfraudgraph.controller;

import com.mfsfraudgraph.model.AnalysisRun;
import com.mfsfraudgraph.repository.AnalysisRunRepository;
import com.mfsfraudgraph.service.AnalysisRunComparisonService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
public class AnalysisRunComparisonController {

    private final AnalysisRunRepository repository;
    private final AnalysisRunComparisonService comparisonService;

    public AnalysisRunComparisonController(
            AnalysisRunRepository repository,
            AnalysisRunComparisonService comparisonService) {

        this.repository = repository;
        this.comparisonService = comparisonService;
    }

    // F10: Compare two analysis runs by their IDs
    @GetMapping("/api/analysis-runs/compare")
    public ResponseEntity<?> compareRuns(
            @RequestParam String firstId,
            @RequestParam String secondId) {

        // Validate provided IDs
        if (firstId.isBlank() || secondId.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("error", "Both run IDs are required"));
        }

        // Prevent comparing a run with itself
        if (firstId.equals(secondId)) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "error",
                            "Please select two different analysis runs"));
        }

        // Find the first analysis run
        Optional<AnalysisRun> first = repository.findById(firstId);

        if (first.isEmpty()) {
            return ResponseEntity.status(404).body(
                    Map.of("error", "First analysis run not found"));
        }

        // Find the second analysis run
        Optional<AnalysisRun> second = repository.findById(secondId);

        if (second.isEmpty()) {
            return ResponseEntity.status(404).body(
                    Map.of("error", "Second analysis run not found"));
        }

        // Generate comparison results
        return ResponseEntity.ok(
                comparisonService.compare(
                        first.get(),
                        second.get()));
    }
}
