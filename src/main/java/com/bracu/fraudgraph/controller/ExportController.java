package com.bracu.fraudgraph.controller;

import com.bracu.fraudgraph.domain.CaseExport;
import com.bracu.fraudgraph.service.ExportService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.nio.charset.StandardCharsets;
import java.security.Principal;

/**
 * F5 - ExportPage.
 *
 * GET  /export                    -> cases that can be exported + saved exports
 * POST /export/cases/{caseId}     -> save a new export of the case
 * GET  /export/{exportId}         -> view one saved report
 * GET  /export/{exportId}/download-> download the saved report as a .txt file
 *
 * Every /export/** URL is limited to the INVESTIGATOR role in SecurityConfig.
 */
@Controller
@RequestMapping("/export")
public class ExportController {

    private final ExportService exportService;

    public ExportController(ExportService exportService) {
        this.exportService = exportService;
    }

    @GetMapping
    public String exportPage(Model model) {
        model.addAttribute("cases", exportService.allCases());
        model.addAttribute("exports", exportService.allExports());
        return "export-cases";
    }

    @PostMapping("/cases/{caseId}")
    public String createExport(@PathVariable String caseId, Principal principal) {
        CaseExport export = exportService.exportCase(caseId, principal.getName());
        return "redirect:/export/" + export.getId();
    }

    @GetMapping("/{exportId}")
    public String viewExport(@PathVariable String exportId, Model model) {
        model.addAttribute("export", exportService.getExport(exportId));
        return "export-report";
    }

    @GetMapping("/{exportId}/download")
    public ResponseEntity<byte[]> download(@PathVariable String exportId) {
        CaseExport export = exportService.getExport(exportId);
        byte[] body = export.getReportText().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(export.getFileName()).build().toString())
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(body);
    }
}
