package com.mfsfraudgraph.importing.controller;

import com.mfsfraudgraph.importing.domain.DatasetSnapshot;
import com.mfsfraudgraph.importing.service.ActivityService;
import com.mfsfraudgraph.importing.service.ImportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

/** GET /activity -> ActivityPage (F4) */
@Controller
public class ActivityController {

    private final ActivityService activityService;
    private final ImportService importService;

    public ActivityController(ActivityService activityService, ImportService importService) {
        this.activityService = activityService;
        this.importService = importService;
    }

    @GetMapping("/activity")
    public String activityPage(@RequestParam(required = false) String snapshotId,
                               @RequestParam(required = false) String provider,
                               @RequestParam(required = false) String accountId,
                               @RequestParam(defaultValue = "7") int periodDays,
                               @RequestParam(required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate recentEnd,
                               Model model) {

        List<DatasetSnapshot> snapshots = importService.allSnapshots();
        model.addAttribute("snapshots", snapshots);
        if (snapshots.isEmpty()) {
            return "activity";
        }

        if (snapshotId == null || snapshotId.isBlank()) {
            snapshotId = snapshots.get(0).getId();
        }
        periodDays = Math.max(1, Math.min(periodDays, 365));    // keep it between 1 and 365 days

        model.addAttribute("snapshotId", snapshotId);
        model.addAttribute("provider", provider);
        model.addAttribute("accountId", accountId);
        model.addAttribute("periodDays", periodDays);
        model.addAttribute("recentEnd", recentEnd);

        if (provider != null && !provider.isBlank() && accountId != null && !accountId.isBlank()) {
            // if no end date was typed, the recent period ends on the newest transaction
            LocalDate end = recentEnd != null
                    ? recentEnd
                    : activityService.latestDate(snapshotId).orElse(LocalDate.now());
            model.addAttribute("activity",
                    activityService.compare(snapshotId, provider, accountId, periodDays, end));
        }
        return "activity";
    }
}