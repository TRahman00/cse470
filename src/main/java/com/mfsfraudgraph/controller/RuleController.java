
package com.mfsfraudgraph.controller;

import java.math.BigDecimal;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.mfsfraudgraph.service.RuleService;

@Controller
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    // All authenticated users can view the rules page.
    @GetMapping("/rules")
    public String rulesPage(Model model) {
        model.addAttribute("rules", ruleService.getAllRules());
        return "rules";
    }

    // Only administrators can create rules.
    @PostMapping("/rules/create")
    public String createRule(
            @RequestParam String name,
            @RequestParam(required = false) String description,
            @RequestParam BigDecimal limit,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            ruleService.createRule(
                    name,
                    description,
                    limit,
                    authentication.getName()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Detection rule created successfully.");

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", ex.getMessage());
        }

        return "redirect:/rules";
    }

    // Only administrators can update rules.
    @PostMapping("/rules/{id}/update")
    public String updateRule(
            @PathVariable String id,
            @RequestParam BigDecimal limit,
            @RequestParam(defaultValue = "false") boolean enabled,
            @RequestParam(required = false) String changeNote,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            ruleService.updateRule(
                    id,
                    limit,
                    enabled,
                    changeNote,
                    authentication.getName()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage", "Detection rule updated successfully.");

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", ex.getMessage());
        }

        return "redirect:/rules";
    }

    // View the previous versions of a rule.
    @GetMapping("/rules/{id}/history")
    public String ruleHistory(
            @PathVariable String id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            model.addAttribute("rules", ruleService.getAllRules());
            model.addAttribute("rule", ruleService.getRuleById(id));
            model.addAttribute(
                    "versions", ruleService.getVersionHistory(id));

            return "rules";

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", ex.getMessage());

            return "redirect:/rules";
        }
    }
}
