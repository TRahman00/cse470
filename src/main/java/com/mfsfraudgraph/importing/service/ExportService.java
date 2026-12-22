package com.mfsfraudgraph.importing.service;

import com.mfsfraudgraph.importing.domain.CaseExport;
import com.mfsfraudgraph.importing.domain.CaseSnapshot;
import com.mfsfraudgraph.importing.domain.CaseSnapshot.AlertEntry;
import com.mfsfraudgraph.importing.domain.CaseSnapshot.DecisionEntry;
import com.mfsfraudgraph.importing.domain.CaseSnapshot.RuleVersionEntry;
import com.mfsfraudgraph.importing.repository.CaseExportRepository;
import com.mfsfraudgraph.model.Alert;
import com.mfsfraudgraph.model.InvestigationCase;
import com.mfsfraudgraph.model.ReviewEvent;
import com.mfsfraudgraph.repository.AlertRepository;
import com.mfsfraudgraph.repository.InvestigationCaseRepository;
import com.mfsfraudgraph.repository.ReviewEventRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** F05: export Labib's existing F19/F20 cases, not a separate case database. */
@Service
public class ExportService {
    private static final ZoneId BANGLADESH = ZoneId.of("Asia/Dhaka");
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final InvestigationCaseRepository caseRepository;
    private final AlertRepository alertRepository;
    private final ReviewEventRepository reviewRepository;
    private final CaseExportRepository exportRepository;
    private final CaseReportRenderer renderer;

    public ExportService(InvestigationCaseRepository caseRepository,
                         AlertRepository alertRepository,
                         ReviewEventRepository reviewRepository,
                         CaseExportRepository exportRepository,
                         CaseReportRenderer renderer) {
        this.caseRepository = caseRepository;
        this.alertRepository = alertRepository;
        this.reviewRepository = reviewRepository;
        this.exportRepository = exportRepository;
        this.renderer = renderer;
    }

    public List<InvestigationCase> allCases() {
        return caseRepository.findAll().stream()
                .sorted(Comparator.comparing(InvestigationCase::getCreatedAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public List<CaseExport> allExports() {
        return exportRepository.findAllByOrderByGeneratedAtDesc();
    }

    public CaseExport getExport(String exportId) {
        return exportRepository.findById(exportId)
                .orElseThrow(() -> new ExportNotFoundException("Export not found: " + exportId));
    }

    public CaseExport exportCase(String caseId, String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Authenticated investigator is required.");
        }
        InvestigationCase investigationCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new ExportNotFoundException("Case not found: " + caseId));

        CaseSnapshot snapshot = buildSnapshot(investigationCase);
        LocalDateTime generatedAt = LocalDateTime.now(BANGLADESH);

        CaseExport result = new CaseExport();
        result.setId(UUID.randomUUID().toString());
        result.setCaseId(investigationCase.getId());
        result.setCaseTitle(investigationCase.getTitle());
        result.setGeneratedAt(generatedAt);
        result.setGeneratedBy(username);
        result.setFileName("case-" + investigationCase.getId() + "-"
                + generatedAt.format(FILE_TIME) + ".txt");
        result.setSnapshot(snapshot);
        String report = renderer.render(result.getId(), generatedAt, username, snapshot);
        result.setReportText(report);
        result.setReportSha256(sha256(report));
        return exportRepository.save(result);
    }

    CaseSnapshot buildSnapshot(InvestigationCase c) {
        List<String> alertIds = c.getAlertIds() == null ? List.of()
                : new ArrayList<>(new LinkedHashSet<>(c.getAlertIds()));
        Map<String, Alert> byId = new HashMap<>();
        if (!alertIds.isEmpty()) {
            for (Alert a : alertRepository.findAllById(alertIds)) {
                byId.put(a.getId(), a);
            }
        }

        List<AlertEntry> alerts = new ArrayList<>();
        List<String> missingAlertIds = new ArrayList<>();
        for (String id : alertIds) {
            Alert a = byId.get(id);
            if (a == null) {
                missingAlertIds.add(id);
                continue;
            }
            alerts.add(new AlertEntry(a.getId(), a.getRuleName(), a.getRuleVersion(),
                    a.getRuleLimit(), a.getSupportingTransactionId(), a.getReason(),
                    a.getCreatedAt() == null ? null
                            : LocalDateTime.ofInstant(a.getCreatedAt(), BANGLADESH)));
        }

        LinkedHashSet<String> transactionIds = new LinkedHashSet<>();
        Map<String, RuleVersionEntry> ruleVersions = new LinkedHashMap<>();
        for (AlertEntry a : alerts) {
            if (a.supportingTransactionId() != null && !a.supportingTransactionId().isBlank()) {
                transactionIds.add(a.supportingTransactionId());
            }
            String key = a.ruleName() + "#" + a.ruleVersion();
            RuleVersionEntry prior = ruleVersions.get(key);
            int count = prior == null ? 1 : prior.alertCount() + 1;
            ruleVersions.put(key, new RuleVersionEntry(
                    a.ruleName(), a.ruleVersion(), a.ruleLimit(), count));
        }

        List<ReviewEvent> events = new ArrayList<>(
                reviewRepository.findByCaseIdOrderByRecordedAtDesc(c.getId()));
        events.sort(Comparator.comparing(ReviewEvent::getRecordedAt,
                Comparator.nullsLast(Comparator.naturalOrder())));
        List<DecisionEntry> decisions = events.stream()
                .map(e -> new DecisionEntry(e.getDecision(), e.getReason(),
                        e.getReviewer(), e.getRecordedAt()))
                .toList();

        return new CaseSnapshot(c.getId(), c.getTitle(), c.getDescription(),
                c.getStatus(), c.getAssignedReviewer(), c.getClosureReason(),
                c.getCreatedAt(), c.getUpdatedAt(), c.getClosedAt(),
                List.copyOf(alerts), List.copyOf(transactionIds),
                List.copyOf(ruleVersions.values()), decisions,
                List.copyOf(missingAlertIds));
    }

    private static String sha256(String text) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
