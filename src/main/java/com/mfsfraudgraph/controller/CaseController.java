package com.mfsfraudgraph.controller;

import com.mfsfraudgraph.model.InvestigationCase;
import com.mfsfraudgraph.service.InvestigationCaseService;
import com.mfsfraudgraph.service.ReviewEventService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/cases")
public class CaseController {

    private final InvestigationCaseService caseService;
    private final ReviewEventService reviewEventService;

    public CaseController(InvestigationCaseService caseService,
                          ReviewEventService reviewEventService) {
        this.caseService = caseService;
        this.reviewEventService = reviewEventService;
    }

    @GetMapping
    public String listCases(Model model) {
        model.addAttribute("cases", caseService.getAllCases());
        model.addAttribute("alerts", caseService.getAllAlerts());
        return "cases";
    }

    @GetMapping("/{caseId}")
    public String caseDetails(@PathVariable String caseId, Model model) {
        model.addAttribute("investigationCase", caseService.getCaseById(caseId));
        model.addAttribute("alerts", caseService.getAlertsForCase(caseId));
        return "case-detail";
    }

    @GetMapping("/{caseId}/history")
    public String decisionHistory(@PathVariable String caseId, Model model) {
        model.addAttribute("investigationCase", caseService.getCaseById(caseId));
        model.addAttribute("reviewEvents", reviewEventService.getDecisionHistory(caseId));
        return "history";
    }

    @PostMapping("/{caseId}/decisions")
    public String recordDecision(@PathVariable String caseId,
                                 @RequestParam String decision,
                                 @RequestParam String reason,
                                 @RequestParam String reviewer,
                                 RedirectAttributes redirectAttributes) {
        try {
            reviewEventService.recordDecision(caseId, decision, reason, reviewer);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Decision recorded. Earlier review history was preserved."
            );
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cases/" + caseId;
    }

    @PostMapping
    public String createCase(@RequestParam String title,
                             @RequestParam(required = false) String description,
                             @RequestParam(required = false) List<String> alertIds,
                             @RequestParam String assignedReviewer,
                             RedirectAttributes redirectAttributes) {
        try {
            InvestigationCase created = caseService.createCase(
                    title, description, alertIds, assignedReviewer
            );
            redirectAttributes.addFlashAttribute("successMessage", "Investigation case created.");
            return "redirect:/cases/" + created.getId();
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/cases";
        }
    }

    @PostMapping("/{caseId}/assign")
    public String assignReviewer(@PathVariable String caseId,
                                 @RequestParam String assignedReviewer,
                                 RedirectAttributes redirectAttributes) {
        try {
            caseService.assignReviewer(caseId, assignedReviewer);
            redirectAttributes.addFlashAttribute("successMessage", "Reviewer assignment updated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cases/" + caseId;
    }

    @PostMapping("/{caseId}/status")
    public String updateStatus(@PathVariable String caseId,
                               @RequestParam String status,
                               @RequestParam(required = false) String closureReason,
                               RedirectAttributes redirectAttributes) {
        try {
            caseService.updateStatus(caseId, status, closureReason);
            redirectAttributes.addFlashAttribute("successMessage", "Case status updated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/cases/" + caseId;
    }
}
