package com.mfsfraudgraph.importing.service;

import com.mfsfraudgraph.importing.domain.CaseSnapshot;
import com.mfsfraudgraph.importing.domain.CaseSnapshot.AlertEntry;
import com.mfsfraudgraph.importing.domain.CaseSnapshot.DecisionEntry;
import com.mfsfraudgraph.importing.domain.CaseSnapshot.RuleVersionEntry;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * F5: turns a CaseSnapshot into the plain-text report.
 *
 * The report is built ONLY from the values passed in (nothing is read from the
 * database), so the same snapshot always gives exactly the same text.
 */
@Component
public class CaseReportRenderer {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public String render(String exportId, LocalDateTime generatedAt, String generatedBy, CaseSnapshot s) {
        StringBuilder out = new StringBuilder();

        line(out, "MFS FRAUDGRAPH - CASE SUMMARY REPORT");
        line(out, "====================================");
        line(out, "Synthetic demonstration data. An alert means a pattern needs human review;");
        line(out, "it does not prove fraud.");
        line(out, "");
        line(out, "Export ID : " + exportId);
        line(out, "Generated : " + time(generatedAt) + " (Asia/Dhaka) by " + text(generatedBy));
        line(out, "");

        heading(out, "CASE");
        line(out, "Case ID           : " + text(s.caseId()));
        line(out, "Title             : " + text(s.title()));
        line(out, "Description       : " + text(s.description()));
        line(out, "Status            : " + text(s.status()));
        line(out, "Assigned reviewer : " + text(s.assignedReviewer()));
        line(out, "Created           : " + time(s.createdAt()));
        line(out, "Last updated      : " + time(s.updatedAt()));
        line(out, "Closed            : " + time(s.closedAt()));
        line(out, "Closure reason    : " + text(s.closureReason()));
        line(out, "");

        List<RuleVersionEntry> rules = s.ruleVersions();
        heading(out, "RULE VERSIONS USED (" + rules.size() + ")");
        if (rules.isEmpty()) {
            line(out, "  (none)");
        }
        for (RuleVersionEntry r : rules) {
            line(out, "  " + text(r.ruleName()) + ", version " + r.ruleVersion()
                    + ", limit " + number(r.ruleLimit()) + "  [" + r.alertCount() + " alert(s)]");
        }
        line(out, "");

        List<AlertEntry> alerts = s.alerts();
        heading(out, "ALERTS (" + alerts.size() + ")");
        if (alerts.isEmpty()) {
            line(out, "  (none)");
        }
        int n = 1;
        for (AlertEntry a : alerts) {
            line(out, "  " + n++ + ". Alert " + text(a.alertId()));
            line(out, "     Rule                   : " + text(a.ruleName()) + " v" + a.ruleVersion()
                    + " (limit " + number(a.ruleLimit()) + ")");
            line(out, "     Supporting transaction : " + text(a.supportingTransactionId()));
            line(out, "     Raised                 : " + time(a.raisedAt()));
            line(out, "     Reason                 : " + text(a.reason()));
        }
        if (!s.missingAlertIds().isEmpty()) {
            line(out, "  Alerts listed in the case but no longer found: "
                    + String.join(", ", s.missingAlertIds()));
        }
        line(out, "");

        heading(out, "SUPPORTING TRANSACTION IDS (" + s.transactionIds().size() + ")");
        line(out, s.transactionIds().isEmpty() ? "  (none)" : "  " + String.join(", ", s.transactionIds()));
        line(out, "");

        List<DecisionEntry> decisions = s.decisions();
        heading(out, "DECISION HISTORY, oldest first (" + decisions.size() + ")");
        if (decisions.isEmpty()) {
            line(out, "  (no decisions recorded)");
        }
        n = 1;
        for (DecisionEntry d : decisions) {
            line(out, "  " + n++ + ". " + time(d.recordedAt()) + " | " + text(d.decision())
                    + " | reviewer: " + text(d.reviewer()));
            line(out, "     Reason: " + text(d.reason()));
        }
        line(out, "");
        line(out, "End of report.");

        return out.toString();
    }

    /** A heading with an underline of the same length. */
    private static void heading(StringBuilder out, String title) {
        line(out, title);
        line(out, "-".repeat(title.length()));
    }

    /** Always "\n", never the computer's own line ending, so the text is identical everywhere. */
    private static void line(StringBuilder out, String text) {
        out.append(text).append('\n');
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String time(LocalDateTime value) {
        return value == null ? "-" : value.format(TIME);
    }

    private static String number(BigDecimal value) {
        return value == null ? "-" : value.stripTrailingZeros().toPlainString();
    }
}
