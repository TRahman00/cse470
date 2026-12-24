
# MongoDB Setup and Migration

## 1. Database Setup

Install MongoDB Community Server and start the MongoDB service.

Default connection URI:

mongodb://127.0.0.1:27017/mfs_fraudgraph

MongoDB Compass can be used to inspect the database and its collections.

## 2. Fresh Installation

For a fresh installation, start the application using the Maven Wrapper. Spring Data MongoDB manages the required collections as records are stored.

The application enables automatic index creation through its configuration.

## 3. Existing Database Migration

Before starting the updated application with an existing database:

1. Stop the application.
2. Back up the existing MongoDB database.
3. Open MongoDB Compass and connect to the database.
4. Open the MongoDB shell.
5. Select the mfs_fraudgraph database.

Run:

```javascript
use mfs_fraudgraph

db.detection_rules.find(
    {},
    { name: 1, ruleKey: 1, currentVersion: 1 }
).toArray()
```

Each detection rule must have a unique canonical ruleKey.

| Feature | Canonical ruleKey |
|---|---|
| F11 - Time-Ordered Transfer Paths | feature:f11 |
| F12 - Time-Ordered Cycle Detection | feature:f12 |
| F13 - Rapid Onward Transfers | feature:f13 |
| F14 - Multiple Counterparties | feature:f14 |
| F15 - Repeated Equal-Value Transfers | feature:f15 |

Custom rules use the prefix `name:` followed by their trimmed, lowercase name.

For existing records without a ruleKey, assign the correct canonical key using the actual document ID. Follow the naming logic in RuleIdentity.java.

Example:

```javascript
db.detection_rules.updateOne(
    { _id: ObjectId("REPLACE_WITH_ACTUAL_ID") },
    { $set: { ruleKey: "feature:f11" } }
)
```

Do not copy document IDs from another developer's database.

If duplicate rules exist, review their references in saved alerts and analysis runs before resolving them. Do not delete referenced rules automatically.

## 4. Unique Index

Check for missing or invalid keys:

```javascript
db.detection_rules.find({
    $or: [
        { ruleKey: { $exists: false } },
        { ruleKey: null },
        { ruleKey: "" }
    ]
}).toArray()
```

Check for duplicate keys:

```javascript
db.detection_rules.aggregate([
    {
        $group: {
            _id: "$ruleKey",
            count: { $sum: 1 }
        }
    },
    {
        $match: {
            count: { $gt: 1 }
        }
    }
]).toArray()
```

Resolve any missing or duplicate keys before creating the index.

```javascript
db.detection_rules.createIndex(
    { ruleKey: 1 },
    {
        unique: true,
        name: "uk_detection_rule_key"
    }
)
```

The unique index prevents multiple records from using the same canonical rule key.

## 5. Database Collections

- transactions
- import_batches
- dataset_snapshots
- detection_rules
- analysis_runs
- alerts
- alert_groups
- investigation_cases
- review_events
- case_exports

## 6. Sample Data

Import sample-data/valid_10_rows.csv through the application's CSV import interface.

All supplied transaction records are intended for academic demonstration.

## 7. Security

The default configuration is intended for local development. Production deployment requires secure credentials, database authentication, network restrictions and additional security controls.
