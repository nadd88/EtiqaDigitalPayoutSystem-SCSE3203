# Etiqa Digital Payout System

**SCSE3203 – Special Topics | Phase 1: Progress Demo**

An eMoney wallet and digital payout management prototype built with Spring Boot, Spring MVC and Thymeleaf. The system integrates eight modules across administrator and customer portals, covering wallets, payouts, transactions, receipts, bank accounts and withdrawals.

## Demo Accounts

| Portal | Username / Email | Password |
|---|---|---|
| Administrator / Staff | `staff` | `EtiqaStaff123!` |
| Customer | `alex.morgan@example.test` | `EtiqaCustomer123!` |

After starting the application, open the [Homepage](http://127.0.0.1:8081/), [Admin Login](http://127.0.0.1:8081/login/admin) or [Customer Login](http://127.0.0.1:8081/login/customer).

> These are fictional classroom demo accounts for local use only. Sign in to demonstrate linked wallet and transaction data. Use separate browser profiles for independent role sessions; payout tracking itself shares localStorage within the same browser profile and origin.

## System Modules

| No. | Module | Owner | Key Features |
|:---:|---|---|---|
| 1 | Wallet Management | Naws | Create, view, edit and deactivate wallets |
| 2 | Wallet Balance Viewing | Naws | Current balance, available funds, reserved funds and status |
| 3 | Payout Management | Wu Yuqi | Create, view, edit, cancel and update payout status |
| 4 | Payout Tracking | Wu Yuqi | Payout details, progress timeline and status history |
| 5 | Transaction Management | Nada | Record, manage, update and audit transactions |
| 6 | Transaction Receipt Generation | Nada | Preview and download completed transaction receipts |
| 7 | Bank Account Management | Shahtaj | Add, view, edit and remove saved accounts |
| 8 | Withdrawal Request | Shahtaj | Submit, review, track and cancel withdrawals |

## System Architecture

```mermaid
flowchart TD
    A[Admin Portal] --> V[Spring MVC and Thymeleaf]
    C[Customer Portal] --> V
    V --> S[Demo Services and JavaScript]
    S --> M[Shared in-memory wallets and linked transactions]
    S --> L[Browser localStorage for payouts and legacy transactions]
    S --> B[Banking demo state]
    B --> M
```

## Integrated Demo Workflow

1. Sign in as staff and create a payout for `CUS1001` (Alex Morgan). Update its status from Pending to Processing and Completed.
2. Sign out and sign in as the customer in the same browser profile. Check **My Wallet Balance**, **Payouts**, and **Transactions** for the linked credit, tracking timeline and receipt.
3. Request a withdrawal from a saved bank account. Verify that the amount is reserved, then cancel the request to release the funds.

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

**Prerequisites:** Git, JDK 21 and internet access for the initial dependency download.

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

Open http://127.0.0.1:8081/ and use the accounts above. Stop the application with `Ctrl+C`. If the port is occupied, change it to another available port and update the browser URL.

<details>
<summary>Windows setup and troubleshooting</summary>

Windows PowerShell (from the project folder; keeps Maven downloads inside ignored `.build/`):

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
$env:TEMP = "C:\Windows\Temp"
$env:TMP = "C:\Windows\Temp"
$env:JAVA_TOOL_OPTIONS = "$env:JAVA_TOOL_OPTIONS -Djdk.net.unixdomain.tmpdir=C:\Windows\Temp"
$env:MAVEN_USER_HOME = "$PWD\.build\maven"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --server.address=127.0.0.1"
```

Command Prompt (`C:\...>` prompt) equivalent:

```bat
set "JAVA_HOME=C:\Program Files\Java\jdk-21"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "TEMP=C:\Windows\Temp"
set "TMP=C:\Windows\Temp"
set "JAVA_TOOL_OPTIONS=%JAVA_TOOL_OPTIONS% -Djdk.net.unixdomain.tmpdir=C:\Windows\Temp"
java -version
mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --server.address=127.0.0.1"
```

Use the PowerShell version only in a PowerShell terminal; `$env:...` commands are not valid in Command Prompt.

Open <http://127.0.0.1:8081/> for the landing page, then choose **Admin Portal** or **Customer Portal**. Sign in with one of the two demo roles above. The first start needs internet access to download Maven and project dependencies; it may take a few minutes. Stop the server with Ctrl+C.

This project targets Java 21. If Java reports an AF_UNIX selector socket error caused by a long Windows temporary directory path, set its temp path to `C:\Windows\Temp` as shown above. The Java setting is independent: check `java -version` and use JDK 21. If your JDK 21 is installed elsewhere, change `JAVA_HOME` to that JDK's folder. If the same AF_UNIX error remains in a Codex-launched terminal, open a normal Windows Terminal or Command Prompt from the Start menu and run the commands there. If port 8081 is busy, change `--server.port=8081` to `--server.port=8082` and open port 8082 in your browser.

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

## Source Code Guide

| Area | Source |
|---|---|
| Wallets and demo security | `src/main/java/com/example/demo/member1/`, `templates/wallets/` |
| Payouts | `PayoutController.java`, `templates/payout/`, `static/js/admin-payouts.js`, `static/js/customer-payouts.js`, `static/js/payout-demo-store.js` |
| Transactions and receipts | `AdminController.java`, `CustomerController.java`, `templates/transaction/`, `static/js/admin-transactions.js`, `static/js/customer-history.js`, `static/js/transaction-receipts.js` |
| Banking and withdrawals | `src/main/java/com/example/demo/member4/`, `templates/banking/` |
| Shared navigation and integration | `templates/fragments/sidebar.html`, `DemoIntegration.java`, `DemoIntegrationController.java`, `DemoPortalAdvice.java` |

Paths starting with `static/` or `templates/` are relative to `src/main/resources/`; controller and integration classes are under `src/main/java/com/example/demo/`.

<details>
<summary>Additional wallet and banking demo notes</summary>

## Member 1 wallet demo walkthrough

1. Sign in as staff. Use the sidebar to move between **Wallet Management** and **Wallet Balance Overview**.
2. In Module 1, search by wallet ID, customer or email; filter by Active/Inactive status. Create a wallet linked to `alex.morgan@example.test`; it starts Active with a zero sample balance. View its details and edit its customer information.
3. Open Module 2 and show its read-only balance cards. For the seeded example, point out MYR 2,450.00 total, MYR 2,450.00 available, MYR 0.00 reserved, Active status and the balance breakdown.
4. Return to Module 1, deactivate the created wallet, and show that the record remains with Inactive status.
5. Sign out and sign in as the customer. The customer sidebar shows My Wallet Balance, and the customer sees only wallets linked to their email. Visiting `/wallets/new` is blocked by the server-side role check.
6. In the editor, show `WalletController`, `WalletSecurityConfig`, `WalletDemoState`, and `templates/wallets/`. Explain that Spring Security checks each operation's role, the controller routes requests, and Thymeleaf renders separate staff and customer pages.

Wallet records are fictional and shared in server memory; restarting the app resets them. Do not enter real customer details or describe the balance as connected to actual money.

Tests, macOS / Linux:

```sh
MAVEN_USER_HOME="$PWD/.build/maven" sh mvnw -Dmaven.repo.local="$PWD/.build/repository" test
```

See also [Member 4 progress demo guide](docs/member4-progress-demo.md).

</details>

## Testing

Run `.\mvnw.cmd test` on Windows, or `sh mvnw test` on macOS / Linux.

The integrated Phase 1 version passed 18 Java tests and separate browser regression checks for Payout Management (24) and Payout Tracking (18). These checks cover navigation, form handling, shared demo credit and reservations, and payout status updates.

## Phase 1 Scope and Limitations

The project briefing requires complete JSP/Thymeleaf views, clear layout/navigation, individual ownership and integration into one team application. The supplied rubric explicitly says backend functionality is not required for this phase.

The application uses fictional classroom data only. Signed-in staff can credit linked active MYR sample wallets when completing a payout, creating a corresponding server-memory transaction with duplicate-credit protection. Signed-in customer withdrawal requests reserve funds from the same sample wallet; cancellation releases them. The initial Alex Morgan sample balance is RM2,450.00. Server-memory state resets on application restart; payout records and legacy transaction samples use browser localStorage, which can persist across restarts.

Some original Phase 1 views remain accessible without authentication for demonstration. Anonymous banking views use isolated session samples, and anonymous payout completion does not credit the shared wallet. Use the signed-in role workflow for the integrated demonstration. Existing sample transaction records are illustrative; this is not a reconciled financial ledger. The demo reset button resets banking sample records (including shared signed-in banking records), not all application data.

Production authentication, comprehensive role enforcement, database persistence, real payment settlement and security hardening are Phase 2 work. No real money is moved or ownership verified. Do not enter real customer data or reuse the demo passwords.

Do not enter real customer information or reuse these demonstration passwords outside the local prototype.
