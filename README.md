# Etiqa Digital Payout System — SCSE 3203

Spring MVC / Spring Boot 4.2.0, Thymeleaf, Spring Security and Java 21. This Phase 1 classroom prototype combines all eight assigned modules in a shared application.

## Run the progress demo

Requires JDK 21+ and internet access on the first run. Maven is downloaded by the included wrapper; a separate Maven installation is unnecessary.

macOS / Linux:

```sh
sh scripts/run-demo.sh
```

Open <http://127.0.0.1:8081/> and choose **Admin Portal** or **Customer Portal**. Sign in using the corresponding demo account below.

If 8081 is occupied, use `PORT=8082 sh scripts/run-demo.sh`. Stop with Ctrl+C. The script keeps Maven downloads in ignored `.build/` inside the project.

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

Open <http://127.0.0.1:8081/> for the landing page, then choose **Admin Portal** or **Customer Portal**. Sign in with one of the two demo roles below. The first start needs internet access to download Maven and project dependencies; it may take a few minutes. Stop the server with Ctrl+C.

This project targets Java 21. The pasted error was caused by the long Codex sandbox temp path used by Java's Windows selector socket; set its temp path to `C:\Windows\Temp` as shown above. The Java setting is independent: check `java -version` and use JDK 21. If your JDK 21 is installed elsewhere, change `JAVA_HOME` to that JDK's folder. If the same AF_UNIX error remains in a Codex-launched terminal, open a normal Windows Terminal or Command Prompt from the Start menu and run the commands there. If port 8081 is busy, change `--server.port=8081` to `--server.port=8082` and open port 8082 in your browser.

Presentation demo accounts (fictional, local-use only):

| Role | Username | Password | Access |
|---|---|---|---|
| Staff | `staff` | `EtiqaStaff123!` | Create, view, update and deactivate any wallet |
| Customer | `alex.morgan@example.test` | `EtiqaCustomer123!` | View only the wallet(s) linked to this email |

These are fixed, in-memory presentation accounts. Wallet records are shared across sessions while the app is running and reset when it restarts. This role demo is not production account provisioning or real customer authentication.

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

## Module ownership and routes

| Area | Entry | Scope in this checkout |
|---|---|---|
| Shared landing page | `/` | Existing customer/admin entry points |
| Member 3 transactions | `/transactions/customer`, `/transactions/admin` | Existing transaction views and scripts |
| Member 1 / Module 1 | `/wallets` | Staff wallet list, create, details, update and deactivate pages |
| Member 1 / Module 2 | `/wallets/balance` | Staff read-only balance overview; customer view limited to wallets linked to their account |
| Member 2 / Module 3 | `/payouts/admin` | Create, edit, cancel and update payout status |
| Member 2 / Module 4 | `/payouts/customer` | Payout details, timeline and status history |
| Member 3 / Module 5 | `/transactions/admin/manage` | Transaction management and audit |
| Member 3 / Module 6 | `/transactions/customer/history` | Completed transaction receipt preview and PDF download |
| Member 4 / Module 7 | `/banking/accounts` | List, add, details, edit, remove/blocked-removal views |
| Member 4 / Module 8 | `/banking/withdrawals/new` | Details, review, confirmation, history, request details, cancellation |

The existing `/transactions/customer/withdrawal` link redirects into the Member 4 withdrawal flow. Other transaction features remain in their own namespace. The earlier single-page withdrawal template/script are retained as legacy files for reference, but are no longer served by that route.

All eight assigned modules have implemented views. Sign in as staff to complete a linked demo payout for CUS1001, then sign out and sign in as the customer to inspect the shared wallet balance, transaction and receipt. Submit a withdrawal and cancel it to demonstrate reservation and release of available funds.

## Phase 1 boundaries

The project briefing requires complete JSP/Thymeleaf views, clear layout/navigation, individual ownership and integration into one team application. The supplied rubric explicitly says backend functionality is not required for this phase.

The application uses fictional classroom data only. Signed-in staff can credit linked active MYR sample wallets when completing a payout, creating a corresponding server-memory transaction with duplicate-credit protection. Signed-in customer withdrawal requests reserve funds from the same sample wallet; cancellation releases them. The initial Alex Morgan sample balance is RM2,450.00. Server-memory state resets on application restart; payout records and legacy transaction samples use browser localStorage, which can persist across restarts.

Some original Phase 1 views remain accessible without authentication for demonstration. Anonymous banking views use isolated session samples, and anonymous payout completion does not credit the shared wallet. Use the signed-in role workflow for the integrated demonstration. Existing sample transaction records are illustrative; this is not a reconciled financial ledger. The demo reset button resets banking sample records (including shared signed-in banking records), not all application data.

Production authentication, comprehensive role enforcement, database persistence, real payment settlement and security hardening are Phase 2 work. No real money is moved or ownership verified. Do not enter real customer data or reuse the demo passwords.

## Code map

- `src/main/java/com/example/demo/member4/BankingController.java` — request mapping, model attributes and redirects.
- `src/main/java/com/example/demo/member1/WalletController.java` — Member 1 wallet routes and form handling.
- `src/main/java/com/example/demo/member1/WalletDemoState.java` — shared in-memory sample wallets and input validation.
- `src/main/java/com/example/demo/member1/WalletSecurityConfig.java` — demo Staff and Customer accounts and login/logout configuration.
- `src/main/resources/templates/wallets/*.html` — wallet management, wallet details, deactivation and balance views.
- `src/main/resources/static/css/wallets.css` — responsive wallet summary, search filters, status cards and balance breakdown styling.
- `src/main/java/com/example/demo/member4/BankingDemoState.java` — sample banking state and validation used by the views.
- `src/main/java/com/example/demo/member4/BankAccountForm.java` — explicit form binding.
- `src/main/java/com/example/demo/member4/BankAccount.java` — saved demo bank details and masked display.
- `src/main/java/com/example/demo/member4/WithdrawalRequest.java` — request/history snapshots.
- `src/main/resources/templates/banking/layout.html` — reusable Thymeleaf customer shell.
- `src/main/resources/templates/banking/*.html` — individual views.
- `src/main/resources/static/css/banking.css` — scoped, compact styling over the team's `customer.css`.
- `docs/member4-progress-demo.md` — walkthrough, route checklist, code explanation and remaining work.

- `src/main/java/com/example/demo/DemoIntegration.java` — shared simulated wallet credit and linked transaction records.
- `src/main/java/com/example/demo/DemoIntegrationController.java` — staff-only demo credit endpoint.

## Validation

The tests render actual Thymeleaf pages through embedded Tomcat and exercise the complete Member 4 form journey using separate HTTP sessions. Unit tests cover reservation/cancellation, duplicate account prevention, default reassignment, invalid amounts, pending-account protection and stale submissions. The original application-context test remains included.

Before the assessed demo, review the code, run the checklist, and be ready to explain the modules and implementation decisions independently.
