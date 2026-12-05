# Etiqa Digital Payout System — SCSE 3203

Spring MVC / Spring Boot 4.2.0, Thymeleaf and Java 21. This branch adds Member 4's Phase 1 views to the existing transaction application.

## Run the progress demo

Requires JDK 21+ and internet access on the first run. Maven is downloaded by the included wrapper; a separate Maven installation is unnecessary.

macOS / Linux:

```sh
sh scripts/run-demo.sh
```

Open <http://127.0.0.1:8081/> and choose **Customer Portal → Bank accounts**. Direct module entry: <http://127.0.0.1:8081/banking/accounts>.

If 8081 is occupied, use `PORT=8082 sh scripts/run-demo.sh`. Stop with Ctrl+C. The script keeps Maven downloads in ignored `.build/` inside the project.

Windows PowerShell (standard Maven cache):

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081 --server.address=127.0.0.1"
```

Tests, macOS / Linux:

```sh
MAVEN_USER_HOME="$PWD/.build/maven" sh mvnw -Dmaven.repo.local="$PWD/.build/repository" test
```

## Module ownership and routes

| Area | Entry | Scope in this checkout |
|---|---|---|
| Shared landing page | `/` | Existing customer/admin entry points |
| Member 3 transactions | `/transactions/customer`, `/transactions/admin` | Existing transaction views and scripts |
| Member 4 / Module 7 | `/banking/accounts` | List, add, details, edit, remove/blocked-removal views |
| Member 4 / Module 8 | `/banking/withdrawals/new` | Details, review, confirmation, history, request details, cancellation |

The existing `/transactions/customer/withdrawal` link redirects into the Member 4 withdrawal flow. Other transaction features remain in their own namespace. The earlier single-page withdrawal template/script are retained as legacy files for reference, but are no longer served by that route.

Wallet and payout modules are not implemented by this Member 4 change. Other members still need to provide their assigned views for a complete eight-module team demo.

## Phase 1 boundaries

The project briefing requires complete JSP/Thymeleaf views, clear layout/navigation, individual ownership and integration into one team application. The supplied rubric explicitly says backend functionality is not required for this phase.

Member 4's controller supplies fictional per-session data so navigation and form results can be demonstrated coherently. It is **not a database or an authentication system**. Restarting the app or losing the session resets these records. The reset button affects only this browser session's Member 4 demo. No real money is moved, ownership verified, or email/OTP sent.

The existing dashboard and transaction module still have their own sample data. Member 4 starts from the same RM2,450 figure, but changes do not synchronize with their static dashboard/history. Shared wallet/transaction integration belongs to Phase 2. Do not describe the current app as production-secure or financially integrated.

## Code map

- `src/main/java/com/example/demo/member4/BankingController.java` — request mapping, model attributes and redirects.
- `src/main/java/com/example/demo/member4/BankingDemoState.java` — session-only sample state and validation used by the views.
- `src/main/java/com/example/demo/member4/BankAccountForm.java` — explicit form binding.
- `src/main/java/com/example/demo/member4/BankAccount.java` — saved demo bank details and masked display.
- `src/main/java/com/example/demo/member4/WithdrawalRequest.java` — request/history snapshots.
- `src/main/resources/templates/banking/layout.html` — reusable Thymeleaf customer shell.
- `src/main/resources/templates/banking/*.html` — individual views.
- `src/main/resources/static/css/banking.css` — scoped, compact styling over the team's `customer.css`.
- `docs/member4-progress-demo.md` — walkthrough, route checklist, code explanation and remaining work.

## Validation

The tests render actual Thymeleaf pages through embedded Tomcat and exercise the complete Member 4 form journey using separate HTTP sessions. Unit tests cover reservation/cancellation, duplicate account prevention, default reassignment, invalid amounts, pending-account protection and stale submissions. The original application-context test remains included.

Before the assessed demo, review the code, run the checklist, and be ready to explain the modules and implementation decisions independently.
