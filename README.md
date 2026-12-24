
# MFS FraudGraph

Mobile Financial Fraud Pattern Detection System

**Course:** CSE470 – Software Engineering  
**University:** BRAC University  
**Group:** 06

## Project Overview

MFS FraudGraph is a web-based transaction analysis and investigation system designed for mobile financial services in Bangladesh. It uses graph-based visualization and explainable detection rules to identify potentially suspicious transaction patterns involving bKash, Nagad and Rocket accounts.

The system supports transaction importing, pattern detection, alert management, investigation workflows and report generation. Detected patterns are indicators for further investigation rather than confirmation of fraudulent activity.

## Features

- Role-based authentication and authorization
- CSV transaction import and validation
- Transaction graph visualization
- Account transaction history and activity comparison
- Time-ordered transfer path detection
- Time-ordered cycle detection
- Rapid onward transfer detection
- Multiple counterparty detection
- Repeated equal-value transfer detection
- Analysis run tracking and comparison
- Detection rule configuration and version history
- Alert persistence and duplicate prevention
- Related alert grouping
- Investigation case management
- Investigator assignment and status management
- Investigation decision history
- Case report generation and download

## Technology Stack

| Component | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.1.2 |
| Security | Spring Security, BCrypt |
| Database | MongoDB |
| Frontend | HTML, CSS, JavaScript, Thymeleaf |
| Graph Visualization | Cytoscape.js |
| Build Tool | Maven Wrapper |
| Testing | JUnit 5, Mockito |
| Version Control | Git and GitHub |

## Prerequisites

- Java Development Kit (JDK) 21
- MongoDB Community Server
- Git
- VS Code or another Java-compatible IDE
- Internet connection for initial dependency installation

MongoDB Compass is recommended for database inspection.

## Installation

Clone the repository:

```bash
git clone https://github.com/TRahman00/cse470.git
cd cse470
```

During integration, use the integration branch:

```bash
git switch integration/all-features-fahima
```

Ensure MongoDB is running locally before starting the application.

## Database Configuration

The default MongoDB connection is:

```text
mongodb://127.0.0.1:27017/mfs_fraudgraph
```

Configuration is located in:

```text
src/main/resources/application.properties
```

The application supports environment variables for the MongoDB URI, server port and server address.

For an existing database created before rule identity integration, follow the migration instructions in `docs/Database_Setup.md` before starting the updated application.

## Running the Application

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On Linux or macOS:

```bash
./mvnw spring-boot:run
```

Default application URL:

```text
http://localhost:8080/login
```

To use an alternative port on Windows:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8095"
```

## Demo Accounts

| Role | Username | Password |
|---|---|---|
| Administrator | admin | admin123 |
| Analyst | analyst | analyst123 |
| Investigator | investigator | investigator123 |
| Tester | tester | tester123 |

These accounts are intended exclusively for local academic demonstrations.

## User Roles

- Administrator: manages detection rules and their version history.
- Analyst: imports transactions, analyzes patterns and saves alerts.
- Investigator: reviews alerts, manages investigations, records decisions and exports case reports.
- Tester: accesses authenticated read-only workflows.

## Sample Dataset

Sample CSV files are available in the `sample-data` directory.

| File | Purpose |
|---|---|
| valid_10_rows.csv | Valid transaction dataset |
| with_errors.csv | Transaction validation scenarios |
| bad_header.csv | Invalid CSV header scenario |

Required CSV header:

```csv
transactionId,senderProvider,senderAccountId,receiverProvider,receiverAccountId,amount,timestamp,status
```

The provided datasets contain synthetic transaction records for academic demonstration.

## Detection Rules

| Feature | Detection Method |
|---|---|
| F11 | Time-ordered transfer paths |
| F12 | Time-ordered cycle detection |
| F13 | Rapid onward transfers |
| F14 | Multiple counterparties |
| F15 | Repeated equal-value transfers |

Administrators can configure supported detection thresholds, enable or disable rules and maintain rule version history.

Saved detection findings retain relevant rule information and supporting transaction evidence.

## Typical Workflow

1. Log in using an authorized account.
2. Import and validate a transaction CSV file.
3. Open the transaction graph.
4. Analyze transaction patterns.
5. Save relevant detection findings as alerts.
6. Group related alerts.
7. Create an investigation case.
8. Assign an investigator.
9. Record investigation decisions.
10. Generate and download a case report.

## Project Structure

```text
cse470/
├── docs/
├── sample-data/
├── src/
│   ├── main/
│   │   ├── java/com/mfsfraudgraph/
│   │   │   ├── config/
│   │   │   ├── controller/
│   │   │   ├── detection/
│   │   │   ├── graph/
│   │   │   ├── importing/
│   │   │   ├── model/
│   │   │   ├── repository/
│   │   │   └── service/
│   │   └── resources/
│   │       ├── static/
│   │       ├── templates/
│   │       └── application.properties
│   └── test/
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

## Automated Testing

Run the automated test suite using:

```powershell
.\mvnw.cmd clean test
```

Recorded regression results before the final security and frontend updates:

| Metric | Result |
|---|---:|
| Tests executed | 145 |
| Passed | 145 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

The test suite covers detection algorithms, transaction validation, graph services, rule management, analysis runs, alert grouping, investigation cases, review history and report generation.

Application startup was also confirmed after the frontend update. Full regression testing was not repeated after the final security and frontend changes.

## Limitations

- The system uses synthetic transaction data.
- Detection is based on predefined and configurable rules.
- Suspicious patterns do not establish proof of fraud.
- Investigation decisions require human review.
- Demo authentication and API security settings are intended for local academic use, not production deployment.
- The system does not automatically block financial transactions.

## Repository

https://github.com/TRahman00/cse470

Developed as a group project for CSE470 Software Engineering at BRAC University.
