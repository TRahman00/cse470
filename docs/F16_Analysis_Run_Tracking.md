# F16 — Analysis Run Tracking

**Project:** MFS FraudGraph — Mobile Financial Service Fraud Pattern Detection  
**Course:** CSE470  
**Feature ID:** F16  
**Developer:** Labib Muhtasim  
**Technology:** Java 21, Spring Boot 4.1.2, Spring Data MongoDB, MongoDB, Maven, JUnit 5

---

## 1. Feature Overview

Analysis Run Tracking records and manages the execution history of fraud analysis runs.

The feature stores information about each analysis run, including:

- Dataset identifier
- Fraud detection rule versions
- Run start timestamp
- Run completion timestamp
- Execution duration
- Execution status
- Generated finding identifiers
- Unique run fingerprint

The feature also prevents duplicate analysis-run records when the same dataset and rule versions are submitted more than once.

## 2. Objectives

1. Record every analysis run.
2. Track the dataset and rule versions used.
3. Record execution start and completion times.
4. Calculate execution duration.
5. Store generated finding identifiers.
6. Prevent duplicate run records for identical dataset and rule-version combinations.
7. Retrieve individual and historical analysis runs.

## 3. Technology Stack

| Component | Technology |
|---|---|
| Programming language | Java 21 |
| Backend framework | Spring Boot 4.1.2 |
| API framework | Spring MVC |
| Database | MongoDB |
| Database integration | Spring Data MongoDB |
| Build tool | Maven |
| Testing | JUnit 5 and Mockito |
| API testing | Postman |
| Version control | Git and GitHub |

## 4. Architecture

The feature follows a layered architecture.

**Controller Layer**

`AnalysisRunController.java`

Handles HTTP requests and responses.

**Service Layer**

`AnalysisRunService.java`

Contains validation, fingerprint generation, duplicate-run prevention, and execution tracking logic.

**Repository Layer**

`AnalysisRunRepository.java`

Provides database operations through Spring Data MongoDB.

**Model Layer**

`AnalysisRun.java`

Defines the MongoDB document structure.

## 5. MongoDB Data Model

**Collection:** `analysis_runs`

| Field | Data type | Description |
|---|---|---|
| id | String | Unique document identifier |
| datasetId | String | Dataset identifier |
| ruleVersions | Map<String, Integer> | Rule names and versions |
| startedAt | Instant | Run start timestamp |
| completedAt | Instant | Run completion timestamp |
| executionTimeMs | Long | Execution duration in milliseconds |
| status | String | RUNNING or COMPLETED |
| generatedFindings | List<String> | Finding identifiers |
| runFingerprint | String | Unique analysis-run fingerprint |

A unique MongoDB index is defined on `runFingerprint`.

## 6. Duplicate-Run Prevention

The service generates a SHA-256 fingerprint using:

- Dataset identifier
- Canonically sorted rule-version map

Sorting the rule map ensures that the same rule versions produce the same fingerprint regardless of map-entry order.

Before inserting a new run, the service searches for an existing fingerprint.

If a matching run exists, the existing record is returned instead of inserting another record.

A unique MongoDB index provides an additional database-level safeguard against duplicate fingerprints.

## 7. API Documentation

Base URL:

`http://localhost:8080/api/analysis-runs`

Authentication: HTTP Basic Authentication.

### 7.1 Start an Analysis Run

**Endpoint:** `POST /start`

Example request:

```json
{
  "datasetId": "DATASET_001",
  "ruleVersions": {
    "RAPID_TRANSFER": 1,
    "HIGH_FREQUENCY": 1
  }
}
```

The service validates the input, generates a fingerprint, checks for an existing run, and creates a new run when necessary.

A newly created run has status `RUNNING`.

### 7.2 Complete an Analysis Run

**Endpoint:** `POST /{id}/complete`

Example request:

```json
[
  "FINDING_001",
  "FINDING_002"
]
```

The service records the findings, completion timestamp, execution duration, and `COMPLETED` status.

### 7.3 Retrieve All Analysis Runs

**Endpoint:** `GET /`

Returns the stored analysis-run records.

### 7.4 Retrieve One Analysis Run

**Endpoint:** `GET /{id}`

Returns the analysis run matching the supplied identifier. Returns HTTP 404 when the requested record does not exist.

## 8. Input Validation

The service rejects:

- Null or empty dataset identifiers.
- Null or empty rule-version maps.
- Blank rule names.
- Null rule versions.
- Rule versions less than one.
- Empty run identifiers.
- Null generated-findings lists.

Invalid input is handled by the controller and returned as HTTP 400 Bad Request for `IllegalArgumentException`.

## 9. Testing and Verification

### Automated Testing

The final automated test execution reported:

| Metric | Result |
|---|---:|
| Total tests | 14 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build result | SUCCESS |

The tests cover:

1. Successful analysis-run creation.
2. Duplicate request handling.
3. Empty dataset validation.
4. Empty rule-version validation.
5. Invalid rule-version validation.
6. Successful run completion.
7. Rejection of already-completed runs.
8. Rejection of nonexistent runs.
9. Duplicate-key exception handling.
10. Fingerprint consistency regardless of rule-map ordering.
11. Different fingerprints for different rule versions.
12. Rejection of null generated findings.
13. Rejection of empty run identifiers.
14. Spring Boot application context loading.

### Manual API Testing

The following API scenarios were also tested using Postman:

- Starting an analysis run.
- Completing an analysis run.
- Submitting an identical analysis-run request.
- Retrieving all analysis runs.
- Retrieving an individual analysis run.
- Submitting an empty dataset identifier.
- Submitting an invalid rule version.

The manual tests confirmed the expected responses for these scenarios.

## 10. Known Limitations

1. Generated finding identifiers are currently supplied through the completion API. Automatic integration with the fraud detection engine remains future work.
2. The current implementation does not provide an atomic conditional update for concurrent completion requests.
3. Rule-version management is handled separately by F17.
4. The current API uses a development authentication configuration and requires production security hardening.
5. Findings are stored as identifiers rather than embedded finding documents.

## 11. Future Improvements

- Integrate analysis execution with the fraud detection engine.
- Introduce atomic state transitions for concurrent requests.
- Use typed request DTOs and stronger request validation.
- Improve exception handling for missing records and invalid state transitions.
- Integrate with F17 Rule Version Management.
- Add integration tests against a real MongoDB test instance.

## 12. GitHub Contribution

**Feature branch:**

`feature/labib-f16-analysis-run-tracking`

**Commits:**

- `7bb48e9` — F16: implement analysis run tracking
- `f7e8a57` — F16: improve API authentication and validation
- `4ca03b8` — F16: expand analysis run validation tests

**Pull Request:** PR #3 — F16: Analysis Run Tracking

**Target branch:** `feature/fahima-sprint1`

**Status:** Open, awaiting team review and approval.

---

*This document describes the current F16 implementation. Features listed under future improvements are not claimed as completed.*