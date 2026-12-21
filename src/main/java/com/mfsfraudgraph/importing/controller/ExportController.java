package com.mfsfraudgraph.importing.controller;

import com.mfsfraudgraph.importing.domain.CaseExport;
import com.mfsfraudgraph.importing.service.ExportService;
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
        CaseExport result = exportService.exportCase(caseId, principal.getName());
        return "redirect:/export/" + result.getId();
    }

    @GetMapping("/{exportId}")
    public String viewExport(@PathVariable String exportId, Model model) {
        model.addAttribute("export", exportService.getExport(exportId));
        return "export-report";
    }

    @GetMapping("/{exportId}/download")
    public ResponseEntity<byte[]> download(@PathVariable String exportId) {
        CaseExport result = exportService.getExport(exportId);
        byte[] data = result.getReportText().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(result.getFileName()).build().toString())
                .contentType(new MediaType("text", "plain", StandardCharsets.UTF_8))
                .body(data);
    }
}
