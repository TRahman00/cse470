package com.bracu.fraudgraph.service;

import com.bracu.fraudgraph.config.ClockConfig;
import com.bracu.fraudgraph.domain.AlertRecord;
import com.bracu.fraudgraph.domain.CaseExport;
import com.bracu.fraudgraph.domain.CaseRecord;
import com.bracu.fraudgraph.domain.CaseSnapshot;
import com.bracu.fraudgraph.domain.CaseSnapshot.AlertEntry;
import com.bracu.fraudgraph.domain.CaseSnapshot.DecisionEntry;
import com.bracu.fraudgraph.domain.CaseSnapshot.RuleVersionEntry;
import com.bracu.fraudgraph.domain.ReviewRecord;
import com.bracu.fraudgraph.repository.AlertRecordRepository;
import com.bracu.fraudgraph.repository.CaseExportRepository;
import com.bracu.fraudgraph.repository.CaseRecordRepository;
import com.bracu.fraudgraph.repository.ReviewRecordRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * F5: export a case summary.
 *
 * exportCase() does four things:
 *   1. reads the case, its alerts and its decisions,
 *   2. freezes them into a CaseSnapshot,
 *   3. renders the report text from that snapshot,
 *   4. saves snapshot + report text as a CaseExport.
 *
 * Who may call it is decided by SecurityConfig (investigators only).
 */
@Service
public class ExportService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final CaseRecordRepository caseRepository;
    private final AlertRecordRepository alertRepository;
    private final ReviewRecordRepository reviewRepository;
    private final CaseExportRepository exportRepository;
    private final CaseReportRenderer renderer;
    private final Clock clock;

    public ExportService(CaseRecordRepository caseRepository,
                         AlertRecordRepository alertRepository,
                         ReviewRecordRepository reviewRepository,
                         CaseExportRepository exportRepository,
                         CaseReportRenderer renderer,
                         Clock clock) {
        this.caseRepository = caseRepository;
        this.alertRepository = alertRepository;
        this.reviewRepository = reviewRepository;
        this.exportRepository = exportRepository;
        this.renderer = renderer;
        this.clock = clock;
    }

    /** Cases an investigator can export, newest first. */
    public List<CaseRecord> allCases() {
        return caseRepository.findAllByOrderByCreatedAtDesc();
    }

    /** Exports that were already saved, newest first. */
    public List<CaseExport> allExports() {
        return exportRepository.findAllByOrderByGeneratedAtDesc();
    }

    public CaseExport getExport(String exportId) {
        return exportRepository.findById(exportId)
                .orElseThrow(() -> new ExportNotFoundException("Export not found: " + exportId));
    }

    public CaseExport exportCase(String caseId, String username) {
        CaseRecord investigationCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new ExportNotFoundException("Case not found: " + caseId));

        CaseSnapshot snapshot = buildSnapshot(investigationCase);
        LocalDateTime now = LocalDateTime.now(clock);

        CaseExport export = new CaseExport();
        export.setId(UUID.randomUUID().toString());      // set now, because the report prints it
        export.setCaseId(investigationCase.getId());
        export.setCaseTitle(investigationCase.getTitle());
        export.setGeneratedAt(now);
        export.setGeneratedBy(username);
        export.setFileName("case-" + investigationCase.getId() + "-" + now.format(FILE_TIME) + ".txt");
        export.setSnapshot(snapshot);

        String report = renderer.render(export.getId(), now, username, snapshot);
        export.setReportText(report);
        export.setReportSha256(sha256(report));

        return exportRepository.save(export);
    }

    /** Copies the case, its alerts and its decisions into one frozen CaseSnapshot. */
    CaseSnapshot buildSnapshot(CaseRecord c) {
        // alert IDs of the case, without repeats, in the order the case lists them
        List<String> alertIds = c.getAlertIds() == null
                ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(c.getAlertIds()));

        Map<String, AlertRecord> foundById = new HashMap<>();
        if (!alertIds.isEmpty()) {
            for (AlertRecord a : alertRepository.findByIdIn(alertIds)) {
                foundById.put(a.getId(), a);
            }
        }

        List<AlertEntry> alerts = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String alertId : alertIds) {
            AlertRecord a = foundById.get(alertId);
            if (a == null) {
                missing.add(alertId);
            } else {
                alerts.add(new AlertEntry(a.getId(), a.getRuleName(), a.getRuleVersion(),
                        a.getRuleLimit(), a.getSupportingTransactionId(), a.getReason(),
                        a.getCreatedAt() == null ? null
                                : LocalDateTime.ofInstant(a.getCreatedAt(), ClockConfig.BANGLADESH)));
            }
        }

        // distinct supporting transaction IDs, in the order the alerts mention them
        LinkedHashSet<String> transactionIds = new LinkedHashSet<>();
        for (AlertEntry a : alerts) {
            String t = a.supportingTransactionId();
            if (t != null && !t.isBlank()) {
                transactionIds.add(t);
            }
        }

        // one line per rule version, with the number of alerts that used it
        Map<String, RuleVersionEntry> rules = new LinkedHashMap<>();
        for (AlertEntry a : alerts) {
            String key = a.ruleName() + "#" + a.ruleVersion();
            RuleVersionEntry old = rules.get(key);
            int count = old == null ? 1 : old.alertCount() + 1;
            rules.put(key, new RuleVersionEntry(a.ruleName(), a.ruleVersion(), a.ruleLimit(), count));
        }

        List<DecisionEntry> decisions = new ArrayList<>();
        for (ReviewRecord r : reviewRepository.findByCaseIdOrderByRecordedAtAsc(c.getId())) {
            decisions.add(new DecisionEntry(r.getDecision(), r.getReason(), r.getReviewer(), r.getRecordedAt()));
        }

        return new CaseSnapshot(c.getId(), c.getTitle(), c.getDescription(), c.getStatus(),
                c.getAssignedReviewer(), c.getClosureReason(),
                c.getCreatedAt(), c.getUpdatedAt(), c.getClosedAt(),
                List.copyOf(alerts), List.copyOf(transactionIds),
                List.copyOf(rules.values()), List.copyOf(decisions), List.copyOf(missing));
    }

    static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);   // cannot happen on Java 21
        }
    }
}
