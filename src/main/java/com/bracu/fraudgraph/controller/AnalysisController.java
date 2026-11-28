package com.bracu.fraudgraph.controller;

import com.bracu.fraudgraph.service.ForwardingAnalysisService;
import com.bracu.fraudgraph.service.TransferChainAnalysisService;
import com.bracu.fraudgraph.service.CycleAnalysisService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class AnalysisController {

    private final ForwardingAnalysisService forwardingService;
    private final TransferChainAnalysisService pathService;
    private final CycleAnalysisService cycleService;

    public AnalysisController(
            ForwardingAnalysisService forwardingService,
            TransferChainAnalysisService pathService,
            CycleAnalysisService cycleService
    ) {
        this.forwardingService = forwardingService;
        this.pathService = pathService;
        this.cycleService = cycleService;
    }

    // F11: Time-Ordered Transfer Path
    @GetMapping("/analysis/paths")
    public String paths(
            @RequestParam(defaultValue = "3") int maxHops,
            @RequestParam(defaultValue = "15") int maxDurationMinutes,
            Model model
    ) {
        model.addAttribute("maxHops", maxHops);
        model.addAttribute("maxDurationMinutes", maxDurationMinutes);

        if (maxHops <= 0 || maxDurationMinutes <= 0) {
            model.addAttribute("error", "Hop limit and time limit must be positive numbers.");
            return "transfer-paths";
        }

        var matches = pathService.run(
                pathService.demoSnapshot(),
                pathService.defaultRule(maxHops, maxDurationMinutes)
        );

        model.addAttribute("matches", matches);
        return "transfer-paths";
    }

    // F12: Time-Ordered Cycle Detection
    @GetMapping("/analysis/cycles")
    public String cycles(
            @RequestParam(defaultValue = "15") int maxDurationMinutes,
            Model model
    ) {
        model.addAttribute("maxDurationMinutes", maxDurationMinutes);

        if (maxDurationMinutes <= 0) {
            model.addAttribute("error", "Time limit must be a positive number of minutes.");
            return "transfer-cycles";
        }

        var matches = cycleService.run(
                cycleService.demoSnapshot(),
                cycleService.defaultRule(maxDurationMinutes)
        );

        model.addAttribute("matches", matches);
        return "transfer-cycles";
    }

    // F13: Rapid Onward Transfer
    @GetMapping("/analysis/forwarding")
    public String forwarding(
            @RequestParam(defaultValue = "5") int maxGapMinutes,
            Model model
    ) {
        model.addAttribute("maxGapMinutes", maxGapMinutes);

        if (maxGapMinutes <= 0) {
            model.addAttribute("error", "Time limit must be a positive number of minutes.");
            return "forwarding";
        }

        var matches = forwardingService.run(
                forwardingService.demoSnapshot(),
                forwardingService.defaultRule(maxGapMinutes)
        );

        model.addAttribute("matches", matches);
        return "forwarding";
    }
}