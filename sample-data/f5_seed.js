// F5 demo data. Run once with mongosh:
//
//     mongosh mongodb://localhost:27017/fraudgraph sample-data/f5_seed.js
//
// It writes fake cases, alerts and decisions into the same collections that
// F17-F20 (Labib) use, so F5 can be tried before those branches are merged.
// Running it again first removes the rows it created earlier (fixed _ids).
// Synthetic data only.

const alertIds = ["66f000000000000000000a01", "66f000000000000000000a02",
                  "66f000000000000000000a03", "66f000000000000000000a04"].map(h => ObjectId(h));
const caseIds  = ["66f000000000000000000c01", "66f000000000000000000c02",
                  "66f000000000000000000c03"].map(h => ObjectId(h));
const eventIds = ["66f000000000000000000e01", "66f000000000000000000e02"].map(h => ObjectId(h));

db.alerts.deleteMany({ _id: { $in: alertIds } });
db.investigation_cases.deleteMany({ _id: { $in: caseIds } });
db.review_events.deleteMany({ _id: { $in: eventIds } });

db.alerts.insertMany([
  { _id: alertIds[0], ruleId: "rule-quick", ruleName: "Quick Onward Transfer", ruleVersion: 2,
    ruleLimit: "5", ruleEnabled: true, supportingTransactionId: "T101",
    reason: "Outgoing transfer 3 minutes after an incoming one (limit 5 minutes)",
    createdAt: ISODate("2026-12-01T02:00:00Z") },
  { _id: alertIds[1], ruleId: "rule-quick", ruleName: "Quick Onward Transfer", ruleVersion: 2,
    ruleLimit: "5", ruleEnabled: true, supportingTransactionId: "T102",
    reason: "Outgoing transfer 4 minutes after an incoming one (limit 5 minutes)",
    createdAt: ISODate("2026-12-01T02:10:00Z") },
  { _id: alertIds[2], ruleId: "rule-cycle", ruleName: "Cycle Detection", ruleVersion: 1,
    ruleLimit: "15", ruleEnabled: true, supportingTransactionId: "T101",
    reason: "Funds returned to the first account within 12 minutes (limit 15 minutes)",
    createdAt: ISODate("2026-12-01T03:00:00Z") },
  { _id: alertIds[3], ruleId: "rule-many", ruleName: "Many Counterparties", ruleVersion: 3,
    ruleLimit: "3", ruleEnabled: true, supportingTransactionId: "T205",
    reason: "3 different recipients inside the time window (limit 3)",
    createdAt: ISODate("2026-12-02T04:00:00Z") }
]);

db.investigation_cases.insertMany([
  { _id: caseIds[0], title: "Rapid forwarding ring", description: "Check T101 and T102 and the cycle back to the first account",
    alertIds: [alertIds[0].toString(), alertIds[1].toString(), alertIds[2].toString()],
    assignedReviewer: "investigator", status: "Under Review",
    createdAt: ISODate("2026-12-01T04:00:00Z"), updatedAt: ISODate("2026-12-03T04:00:00Z") },
  { _id: caseIds[1], title: "Many recipients on one account", description: "Single alert, not reviewed yet",
    alertIds: [alertIds[3].toString()],
    assignedReviewer: "investigator", status: "Open",
    createdAt: ISODate("2026-12-02T05:00:00Z"), updatedAt: ISODate("2026-12-02T05:00:00Z") },
  { _id: caseIds[2], title: "Empty case (edge case)", description: "No alerts attached",
    alertIds: [], status: "Open",
    createdAt: ISODate("2026-12-03T05:00:00Z"), updatedAt: ISODate("2026-12-03T05:00:00Z") }
]);

db.review_events.insertMany([
  { _id: eventIds[0], caseId: caseIds[0].toString(), decision: "Escalate",
    reason: "Pattern repeats across two accounts", reviewer: "investigator",
    recordedAt: ISODate("2026-12-02T04:00:00Z") },
  { _id: eventIds[1], caseId: caseIds[0].toString(), decision: "Needs more evidence",
    reason: "Check the third provider as well", reviewer: "investigator",
    recordedAt: ISODate("2026-12-03T04:00:00Z") }
]);

print("F5 demo data written: 4 alerts, 3 cases, 2 decisions.");
