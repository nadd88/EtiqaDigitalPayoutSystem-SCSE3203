# Etiqa Digital Payout System

**SCSE3203 – Special Topics | Integrated Demo and Week 11 Banking Persistence**

An eMoney wallet and digital payout management prototype built with Spring Boot, Spring MVC and Thymeleaf. The system integrates eight modules across administrator and customer portals, covering wallets, payouts, transactions, receipts, bank accounts and withdrawals.

## Demo Accounts

| Portal | Username / Email | Password |
|---|---|---|
| Administrator / Staff | `staff` | `EtiqaStaff123!` |
| Customer | `alex.morgan@example.test` | `EtiqaCustomer123!` |

After starting the application, use your local server address and the following routes: **Homepage** (`/`), **Admin Login** (`/login/admin`), or **Customer Login** (`/login/customer`). The port depends on your own run configuration.

> This application uses simulated data for academic demonstration purposes. Run the application locally before accessing the routes above.

## System Screenshots

| Admin Dashboard | Customer Dashboard |
|:---:|:---:|
| ![Admin Dashboard](docs/screenshots/admin-dashboard.png) | ![Customer Dashboard](docs/screenshots/customer-dashboard.png) |

## System Modules

| No. | Module | Owner | Key Features |
|:---:|---|---|---|
| 1 | Wallet Management | [Nawseedah Malick](https://github.com/nawseedah) | Create, view, edit and deactivate wallets |
| 2 | Wallet Balance Viewing | [Nawseedah Malick](https://github.com/nawseedah) | Current balance, available funds, reserved funds and status |
| 3 | Payout Management | [Wu Yuqi](https://github.com/wuyuqi880) | Create, view, edit, cancel and update payout status |
| 4 | Payout Tracking | [Wu Yuqi](https://github.com/wuyuqi880) | Payout details, progress timeline and status history |
| 5 | Transaction Management | [Nada Mohammed Ibrahim Ali](https://github.com/nadd88) | Record, manage, update and audit transactions |
| 6 | Transaction Receipt Generation | [Nada Mohammed Ibrahim Ali](https://github.com/nadd88) | Preview and download completed transaction receipts |
| 7 | Bank Account Management | [Shahtaj Zimly Shiney](https://github.com/TAJzen) | Add, view, edit and remove saved accounts |
| 8 | Withdrawal Request | [Shahtaj Zimly Shiney](https://github.com/TAJzen) | Submit, review, track and cancel withdrawals |

## System Architecture

```mermaid
flowchart TD
    A[Admin Portal] --> P[Presentation Layer]
    C[Customer Portal] --> P
    P[Thymeleaf, HTML, CSS and JavaScript] <-->|HTTP requests and responses| S[Spring Security and MVC Controllers]
    S --> D[Wallet, Banking and Demo Integration Services]
    D --> M[Shared in-memory wallet and linked transaction records]
    D --> H[Per-session withdrawal reviews]
    D --> B[Banking and credited-payout JPA repositories with local H2]
    P <-->|Browser data| L[localStorage: payout and legacy transaction records]
```

The browser handles interactive views and local demo records. Spring MVC renders Thymeleaf templates, while the Java services coordinate the shared simulated wallet balance and linked transactions.

## Integrated Demo Workflow

1. Sign in as staff and create a payout using the sample values below. Update its status from Pending to Processing and Completed.
2. Sign out and sign in as the customer in the same browser profile. Check **My Wallet Balance**, **Payouts**, and **Transactions** for the linked credit, tracking timeline and receipt.
3. Request a withdrawal from a saved bank account. Verify that the amount is reserved, then cancel the request to release the funds.

| Payout demo field | Value |
|---|---|
| Customer ID | `CUS1001` (Alex Morgan) |
| Payout type | Cashback |
| Amount | RM 350.00 |
| Payment method | eMoney Wallet |

| Example with fresh demo data | Current Balance | Available Funds | Reserved Funds |
|---|---:|---:|---:|
| Initial wallet | RM 2,450.00 | RM 2,450.00 | RM 0.00 |
| Complete RM 350 payout | RM 2,800.00 | RM 2,800.00 | RM 0.00 |
| Request RM 250 withdrawal | RM 2,800.00 | RM 2,550.00 | RM 250.00 |
| Cancel withdrawal | RM 2,800.00 | RM 2,800.00 | RM 0.00 |

## Technology Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC |
| Frontend | Thymeleaf, HTML, CSS, JavaScript |
| Demo authentication | Spring Security |
| Demo storage | Java in-memory state, HTTP session, localStorage |
| Build and testing | Maven Wrapper, JUnit |
| Receipts | jsPDF |

## Getting Started

**Prerequisites:** Git, JDK 21 and internet access for the initial dependency download. Receipt PDF generation uses the bundled jsPDF library.

```bash
git clone https://github.com/nadd88/EtiqaDigitalPayoutSystem-SCSE3203.git
cd EtiqaDigitalPayoutSystem-SCSE3203
```

**Windows (PowerShell)**

```powershell
java -version
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --server.address=127.0.0.1"
```

**macOS / Linux**

```bash
sh scripts/run-demo.sh
```

The commands above use port 8081 as an example (the shell script default). Check the Spring Boot startup log for your actual port and open the corresponding local address, such as `http://127.0.0.1:8081/`. Use the accounts above. Stop the application with `Ctrl+C`. If the port is occupied, choose any available port in the launch command (or set PORT for the shell script) and use that port in your browser.

<details>
<summary>Windows setup and troubleshooting</summary>

If Java 21 is installed but the terminal uses a different version, set `JAVA_HOME` to your JDK 21 installation and add its `bin` directory to `PATH`.

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
```

Adjust the example installation path for your computer. If a Windows AF_UNIX selector error occurs because the temporary directory path is too long, use a shorter writable temporary directory:

```powershell
$env:TEMP = "C:\Windows\Temp"
$env:TMP = $env:TEMP
$env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=C:\Windows\Temp"
```

Then run the PowerShell launch command above.

</details>

## Application Routes

| Area | Route |
|---|---|
| Homepage | `/` |
| Admin Login / Customer Login | `/login/admin`, `/login/customer` |
| Admin Dashboard / Customer Dashboard | `/transactions/admin`, `/transactions/customer` |
| Wallet Management | `/wallets` |
| Wallet Balance | `/wallets/balance` |
| Payout Management / Record Payout | `/payouts/admin`, `/payouts/admin/record` |
| Payout Tracking | `/payouts/customer` |
| Transaction Management | `/transactions/admin/manage` |
| Transaction History and Receipts | `/transactions/customer/history` |
| Bank Accounts | `/banking/accounts` |
| Withdrawal Request / History | `/banking/withdrawals/new`, `/banking/withdrawals` |
| Staff simulated withdrawal processing | `/banking-admin/withdrawals` |

## Source Code Guide

| Area | Main source files |
|---|---|
| Wallets and demo security | [Java wallet module](src/main/java/com/example/demo/member1/), [Wallet views](src/main/resources/templates/wallets/) |
| Payouts | [PayoutController](src/main/java/com/example/demo/PayoutController.java), [Payout views](src/main/resources/templates/payout/), [Admin payout JS](src/main/resources/static/js/admin-payouts.js), [Customer payout JS](src/main/resources/static/js/customer-payouts.js), [Shared payout store](src/main/resources/static/js/payout-demo-store.js) |
| Transactions and receipts | [AdminController](src/main/java/com/example/demo/AdminController.java), [CustomerController](src/main/java/com/example/demo/CustomerController.java), [Transaction views](src/main/resources/templates/transaction/), [Receipt JS](src/main/resources/static/js/transaction-receipts.js) |
| Bank accounts and withdrawals | [Java banking module](src/main/java/com/example/demo/member4/), [Banking views](src/main/resources/templates/banking/) |
| Shared navigation and integration | [Sidebar](src/main/resources/templates/fragments/sidebar.html), [DemoIntegration](src/main/java/com/example/demo/DemoIntegration.java), [Integration controller](src/main/java/com/example/demo/DemoIntegrationController.java), [Portal model advice](src/main/java/com/example/demo/DemoPortalAdvice.java) |

## Testing

Run `.\mvnw.cmd test` on Windows, or `sh mvnw test` on macOS / Linux.

The Java suite covers navigation, account CRUD, withdrawal validation, shared demo credit and reservations, cancellation, and file-database recovery across application restarts. Tests use disposable databases and never modify the local demo database.

## Week 11 banking database

Sign in as the sample customer to save bank accounts, withdrawal records and the primary classroom wallet balance in H2 at `data/etiqa_banking.mv.db`. Banking screens require customer sign-in. Start the app from the project folder so it uses the same database path each time. The `data/` folder is excluded from Git.

JPA creates the tables automatically on first launch. A new database receives the existing fictional bank accounts once; deleting all accounts does not seed them again. Pending requests and their reserved funds survive restart; unfinished review forms do not. The reset button deliberately replaces the signed-in customer's saved banking sample records.

See [Week 11 banking guide](docs/member4-week11.md) for the learning steps, database tables, SQL inspection and restart checklist. This storage is for one fictional classroom customer. Other members' complete wallet catalogues, payout-management/browser records and production ownership/payment controls remain separate work. Credited payout references and entries now persist with the banking balance.

The [Member 4 course coverage map](docs/member4-course-coverage.md) links the supplied Weeks 1-11 topics to banking requirements, code and regression checks. It includes the later Week 11 relationship, JPQL and transaction worksheets.

## Demo audit and quality check

Run `sh scripts/check-demo.sh` for regression tests, JavaScript syntax checks (when Node is installed), executable packaging and SpotBugs static analysis. See the [readiness audit and full demo path](docs/demo-readiness-audit.md) for fixed bugs, verification details, staff completion/rejection and remaining classroom limits. No real bank transfer occurs.

See [flow and security verification](docs/flow-security-checks.md) for login continuation, connected journeys, the navigation crawl, patched Tomcat/jsPDF versions and the repeatable OSV dependency check.
