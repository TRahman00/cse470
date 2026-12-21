package com.mfsfraudgraph.detection.controller;

import com.mfsfraudgraph.detection.service.DetectionPersistenceService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Explicit POST to store detector matches; GET detection pages stay read-only. */
@Controller
@RequestMapping("/analysis")
public class SaveDetectionController {
    private final DetectionPersistenceService persistence;

    public SaveDetectionController(DetectionPersistenceService persistence) {
        this.persistence = persistence;
    }

    @PostMapping("/{feature}/save")
    public String save(@PathVariable String feature, @RequestParam Map<String, String> request,
                       RedirectAttributes flash) {
        if (!java.util.Set.of("paths", "cycles", "forwarding", "counterparties", "equal-value")
                .contains(feature)) {
            return "redirect:/analysis/paths";
        }
        Map<String, Integer> p = new TreeMap<>();
        try {
            switch (feature) {
                case "paths" -> {
                    p.put("maxHops", read(request, "maxHops", 3));
                    p.put("maxDurationMinutes", read(request, "maxDurationMinutes", 15));
                }
                case "cycles" -> p.put("maxDurationMinutes", read(request, "maxDurationMinutes", 15));
                case "forwarding" -> p.put("maxGapMinutes", read(request, "maxGapMinutes", 5));
                case "counterparties" -> {
                    p.put("minCounterparties", read(request, "minCounterparties", 3));
                    p.put("windowMinutes", read(request, "windowMinutes", 60));
                }
                case "equal-value" -> {
                    p.put("minTransfers", read(request, "minTransfers", 3));
                    p.put("windowMinutes", read(request, "windowMinutes", 60));
                }
                default -> throw new IllegalArgumentException("Unknown detector");
            }
            var result = persistence.save(feature, p);
            flash.addFlashAttribute("saveSuccess", result.alertsCreated() +
                    " new alert(s) saved; " + result.alreadySaved() +
                    " already stored. Analysis run ID: " + result.runId() +
                    ". You can now create a case from /cases.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            flash.addFlashAttribute("saveError", ex.getMessage());
        }
        String query = p.entrySet().stream()
                .map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("&"));
        return "redirect:/analysis/" + feature + (query.isEmpty() ? "" : "?" + query);
    }

    private static int read(Map<String, String> request, String key, int fallback) {
        if (!request.containsKey(key)) return fallback;
        try {
            return Integer.parseInt(request.get(key));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(key + " must be an integer");
        }
    }
}