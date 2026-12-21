
package com.mfsfraudgraph.detection.controller;

import com.mfsfraudgraph.detection.service.ImportedSnapshotService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.mfsfraudgraph.detection.service.CycleAnalysisService;
import com.mfsfraudgraph.detection.service.ForwardingAnalysisService;
import com.mfsfraudgraph.detection.service.TransferChainAnalysisService;
import com.mfsfraudgraph.detection.service.MultipleCounterpartyAnalysisService;
import com.mfsfraudgraph.detection.service.RepeatedEqualValueAnalysisService;

@Controller
public class AnalysisController {

    private final ForwardingAnalysisService forwardingService;
    private final TransferChainAnalysisService pathService;
    private final CycleAnalysisService cycleService;
    private final MultipleCounterpartyAnalysisService counterpartyService;
    private final RepeatedEqualValueAnalysisService equalValueService;
    private final ImportedSnapshotService importedSnapshotService;

    public AnalysisController(
            ForwardingAnalysisService forwardingService,
            TransferChainAnalysisService pathService,
            CycleAnalysisService cycleService,
            MultipleCounterpartyAnalysisService counterpartyService,
            RepeatedEqualValueAnalysisService equalValueService,
            ImportedSnapshotService importedSnapshotService
    ) {
        this.forwardingService = forwardingService;
        this.pathService = pathService;
        this.cycleService = cycleService;
        this.counterpartyService = counterpartyService;
        this.equalValueService = equalValueService;
        this.importedSnapshotService = importedSnapshotService;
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
            model.addAttribute("error",
                    "Hop limit and time limit must be positive numbers.");
            return "transfer-paths";
        }

        var dataset = importedSnapshotService.loadLatest();
        model.addAttribute("datasetLabel", "Imported CSV: " + dataset.fileName() + " (" + dataset.transactionCount() + " transactions)");
        var matches = pathService.run(
                dataset.graph(),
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
            model.addAttribute("error",
                    "Time limit must be a positive number of minutes.");
            return "transfer-cycles";
        }

        var dataset = importedSnapshotService.loadLatest();
        model.addAttribute("datasetLabel", "Imported CSV: " + dataset.fileName() + " (" + dataset.transactionCount() + " transactions)");
        var matches = cycleService.run(
                dataset.graph(),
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
            model.addAttribute("error",
                    "Time limit must be a positive number of minutes.");
            return "forwarding";
        }

        var dataset = importedSnapshotService.loadLatest();
        model.addAttribute("datasetLabel", "Imported CSV: " + dataset.fileName() + " (" + dataset.transactionCount() + " transactions)");
        var matches = forwardingService.run(
                dataset.graph(),
                forwardingService.defaultRule(maxGapMinutes)
        );

        model.addAttribute("matches", matches);
        return "forwarding";
    }

    // F14: Multiple Counterparty Detection
    @GetMapping("/analysis/counterparties")
    public String counterparties(
            @RequestParam(defaultValue = "3") int minCounterparties,
            @RequestParam(defaultValue = "60") int windowMinutes,
            Model model
    ) {
        model.addAttribute("minCounterparties", minCounterparties);
        model.addAttribute("windowMinutes", windowMinutes);

        if (minCounterparties <= 0 || windowMinutes <= 0) {
            model.addAttribute("error",
                    "Counterparty threshold and time window must be positive numbers.");
            return "multiple-counterparty";
        }

        var dataset = importedSnapshotService.loadLatest();
        model.addAttribute("datasetLabel", "Imported CSV: " + dataset.fileName() + " (" + dataset.transactionCount() + " transactions)");
        var matches = counterpartyService.run(
                dataset.graph(),
                counterpartyService.defaultRule(minCounterparties, windowMinutes)
        );

        model.addAttribute("matches", matches);
        return "multiple-counterparty";
    }

    // F15: Repeated Equal-Value Transfer Detection
    @GetMapping("/analysis/equal-value")
    public String equalValue(
            @RequestParam(defaultValue = "3") int minTransfers,
            @RequestParam(defaultValue = "60") int windowMinutes,
            Model model
    ) {
        model.addAttribute("minTransfers", minTransfers);
        model.addAttribute("windowMinutes", windowMinutes);

        if (minTransfers <= 0 || windowMinutes <= 0) {
            model.addAttribute(
                    "error",
                    "Minimum transfers and time window must be positive numbers."
            );
            return "repeated-equal-value";
        }

        var dataset = importedSnapshotService.loadLatest();
        model.addAttribute("datasetLabel", "Imported CSV: " + dataset.fileName() + " (" + dataset.transactionCount() + " transactions)");
        var matches = equalValueService.run(
                dataset.graph(),
                equalValueService.defaultRule(minTransfers, windowMinutes)
        );

        model.addAttribute("matches", matches);
        return "repeated-equal-value";
    }
}
