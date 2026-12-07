package com.mfsfraudgraph.controller;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.AlertGroup;
import com.mfsfraudgraph.service.AlertGroupingService;

@Controller
public class AlertController {

    private final AlertGroupingService alertGroupingService;

    public AlertController(AlertGroupingService alertGroupingService) {
        this.alertGroupingService = alertGroupingService;
    }

    @GetMapping("/alerts/groups")
    public String showGroups(Model model) {
        model.addAttribute("groups", alertGroupingService.getAllGroups());
        return "groups";
    }

    @PostMapping("/alerts/groups")
    public String createGroup(
            @RequestParam String supportingTransactionId,
            @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        try {
            AlertGroup group = alertGroupingService.groupAlerts(
                    supportingTransactionId, reason);
            redirectAttributes.addFlashAttribute(
                    "successMessage", "Alert group saved successfully. Group ID: " + group.getId());
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/alerts/groups";
    }

    @GetMapping("/alerts/groups/{groupId}")
    public String showGroup(@PathVariable String groupId, Model model,
                            RedirectAttributes redirectAttributes) {
        try {
            AlertGroup group = alertGroupingService.getGroupById(groupId);
            List<Alert> alerts = alertGroupingService.getAlertsForGroup(groupId);
            model.addAttribute("group", group);
            model.addAttribute("alerts", alerts);
            return "group-detail";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/alerts/groups";
        }
    }

    @GetMapping("/alerts/{alertId}")
    public String showAlert(@PathVariable String alertId, Model model,
                            RedirectAttributes redirectAttributes) {
        try {
            model.addAttribute("alert", alertGroupingService.getAlertById(alertId));
            return "alert-detail";
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/alerts/groups";
        }
    }
}
