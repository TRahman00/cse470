package com.mfsfraudgraph.importing.domain;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * F5: one saved export of a case.
 *
 * It keeps the frozen CaseSnapshot AND the exact report text made from it.
 * Opening or downloading the export later always returns this saved text,
 * so the report always matches the snapshot it was made from.
 */
@Document("case_exports")
public class CaseExport {

    @Id
    private String id;

    private String caseId;
    private String caseTitle;          // copied so the list page needs no extra lookups
    private String fileName;           // name used when the report is downloaded
    private LocalDateTime generatedAt;
    private String generatedBy;        // username of the investigator
    private CaseSnapshot snapshot;
    private String reportText;
    private String reportSha256;       // fingerprint of reportText, to check a downloaded file

    public CaseExport() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCaseId() { return caseId; }
    public void setCaseId(String caseId) { this.caseId = caseId; }
    public String getCaseTitle() { return caseTitle; }
    public void setCaseTitle(String caseTitle) { this.caseTitle = caseTitle; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    public String getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(String generatedBy) { this.generatedBy = generatedBy; }
    public CaseSnapshot getSnapshot() { return snapshot; }
    public void setSnapshot(CaseSnapshot snapshot) { this.snapshot = snapshot; }
    public String getReportText() { return reportText; }
    public void setReportText(String reportText) { this.reportText = reportText; }
    public String getReportSha256() { return reportSha256; }
    public void setReportSha256(String reportSha256) { this.reportSha256 = reportSha256; }
}
