package com.mfsfraudgraph.importing.controller;

import com.mfsfraudgraph.importing.domain.DatasetSnapshot;
import com.mfsfraudgraph.importing.service.AccountService;
import com.mfsfraudgraph.importing.service.ImportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

/** GET /accounts -> AccountPage (F3) */
@Controller
public class AccountController {

    private final AccountService accountService;
    private final ImportService importService;

    public AccountController(AccountService accountService, ImportService importService) {
        this.accountService = accountService;
        this.importService = importService;
    }

    @GetMapping("/accounts")
    public String accountPage(@RequestParam(required = false) String snapshotId,
                              @RequestParam(required = false) String provider,
                              @RequestParam(required = false) String accountId,
                              @RequestParam(defaultValue = "ALL") String direction,
                              @RequestParam(required = false)
                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam(required = false)
                              @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                              Model model) {

        List<DatasetSnapshot> snapshots = importService.allSnapshots();
        model.addAttribute("snapshots", snapshots);
        if (snapshots.isEmpty()) {
            return "account";           // the page tells the user to import a file first
        }

        // default to the newest snapshot
        if (snapshotId == null || snapshotId.isBlank()) {
            snapshotId = snapshots.get(0).getId();
        }
        model.addAttribute("snapshotId", snapshotId);
        model.addAttribute("provider", provider);
        model.addAttribute("accountId", accountId);
        model.addAttribute("direction", direction);
        model.addAttribute("from", from);
        model.addAttribute("to", to);

        // only search once a provider and an account ID were typed
        if (provider != null && !provider.isBlank() && accountId != null && !accountId.isBlank()) {
            model.addAttribute("transfers",
                    accountService.findTransfers(snapshotId, provider, accountId, direction, from, to));
        }
        return "account";
    }
}