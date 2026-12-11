package com.mfsfraudgraph.controller;

import com.mfsfraudgraph.model.InvestigationCase;
import com.mfsfraudgraph.service.InvestigationCaseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/cases")
public class CaseController {

    private final InvestigationCaseService caseService;

    public CaseController(InvestigationCaseService caseService) {
        this.caseService = caseService;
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
