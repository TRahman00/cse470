
# MFS FraudGraph
### Mobile Financial Services Fraud Pattern Detection

**Course:** CSE470 - Software Engineering  
**University:** BRAC University  
**Group:** 06

## Project Overview

MFS FraudGraph is a web-based system designed to help investigators identify and review potentially suspicious transaction patterns in mobile financial services.

The project focuses on Bangladesh's mobile financial service environment, using synthetic transaction data representing providers such as bKash, Nagad, and Rocket.

It uses explainable, rule-based detection and transaction network visualization to support investigation. A detected pattern is not proof of fraud, and all findings require human review.

## Technology Stack

- **Backend:** Java 21, Spring Boot 4.1.2
- **Frontend:** HTML, CSS, JavaScript, Thymeleaf
- **Database:** MongoDB
- **Graph Visualization:** Cytoscape.js
- **Build and Testing:** Maven, JUnit

## Functional Features

### F01-F05: Data Import and Transaction Analysis
- **F01:** CSV transaction import and dataset snapshots
- **F02:** Transaction data validation and error reporting
- **F03:** Account-level incoming and outgoing transfers
- **F04:** Transaction activity comparison across periods
- **F05:** Investigation case report export

### F06-F10: Graph Visualization and Exploration
- **F06:** Interactive transaction network visualization
- **F07:** Account-centered transaction timeline
- **F08:** Connected accounts exploration
- **F09:** Transaction pattern replay
- **F10:** Analysis-run comparison

### F11-F15: Fraud Pattern Detection
- **F11:** Time-ordered transfer path detection
- **F12:** Time-ordered cycle detection
- **F13:** Rapid onward transfer detection
- **F14:** Multiple counterparty detection
- **F15:** Repeated equal-value transfer detection

### F16-F20: Investigation and Review
- **F16:** Analysis-run tracking and duplicate prevention
- **F17:** Detection rule configuration and versioning
- **F18:** Alert grouping and evidence review
- **F19:** Investigation case creation and reviewer assignment
- **F20:** Investigation decisions and review history

## Team Members and Responsibilities

| Team Member | GitHub Username | Responsibilities |
|---|---|---|
| Tashfin Rahman | TRahman00 | F01-F05 |
| Fahima Kamal Pranty | fahimapranty-coder | F06-F10, final integration and testing |
| Humayra Adiba | Ayra0101 | F11-F15 |
| Labib Muhtasim | labibmuhtasim101 | F16-F20 |

The project combines feature implementations from all four members. Original contribution histories are preserved in the repository.

## Installation and Setup

### Prerequisites

- Java Development Kit (JDK) 21
- MongoDB installed and running locally
- Git
- A modern web browser
- Internet connection for the externally loaded Cytoscape.js library

### 1. Clone the Repository

```bash
git clone https://github.com/cse470fall26/cse470.git
cd cse470
```

### 2. Configure MongoDB

Start MongoDB on your local computer.

The application uses:

```text
mongodb://127.0.0.1:27017/mfs_fraudgraph
```

The connection is configured in `src/main/resources/application.properties`.

### 3. Run the Application

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

The default application address is:

http://localhost:8080

### 4. Sign In

The project includes development-only user accounts with Admin, Analyst, Investigator, and Tester roles.

Demo credentials are defined in `SecurityConfig.java` and must not be used for production deployment.

## How to Demonstrate the System

1. Sign in to the application.
2. Open `/imports` and upload `sample-data/valid_10_rows.csv`.
3. View the imported transactions through `/accounts` and `/activity`.
4. Open `/graph` to explore the account network, timeline, connected accounts, and transaction replay.
5. Run the five detection features under `/analysis`.
6. Save detected findings as alerts.
7. Open `/cases`, create an investigation case, and assign a reviewer.
8. Record an investigation decision and inspect its history.
9. Use `/compare` for analysis-run comparison.
10. Use `/export` as an Investigator to generate a case report.

## Testing

Run the automated test suite on Windows:

```powershell
.\mvnw.cmd test
```

The integrated project previously completed a local test run with:

**141 tests, 0 failures, 0 errors.**

Final verification should also include the application's interactive features and MongoDB connectivity.

## Sample Data

The `sample-data` directory contains example CSV files for successful imports and validation testing.

All supplied example transactions are synthetic and intended for educational demonstrations.

## Important Disclaimer

MFS FraudGraph is an academic software engineering project. It identifies transaction patterns that may require investigation. It does not establish criminal activity, make automated accusations, or block financial accounts.

## Repository

**Project:** https://github.com/cse470fall26/cse470

**Final integration:** https://github.com/cse470fall26/cse470/pull/14

**Contribution history:** https://github.com/cse470fall26/cse470/pull/15
