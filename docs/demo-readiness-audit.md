# Demo readiness audit

## Scope

Audit of the integrated course demo, centred on Member 4's banking modules and their wallet, payout and transaction links. This is a working classroom simulation with local persistence, not a bank connection. The original presentation script was not edited.

## Problems fixed

| Finding | Result |
|---|---|
| Customer/admin screens could be opened directly without sign-in | Server-side route roles now protect both portals, banking and the staff review desk; CSRF remains enabled |
| One customer's review object was shared between browser sessions | Review drafts now live in the requesting session; changed accounts, resets and used tokens invalidate submission |
| Session review was not serializable; record lists could expose mutable state | Review/account records support session serialization; history/snapshot collections are defensively copied |
| Completed payout replay protection disappeared after restart | Credited payout records, references and unique payout IDs are persisted with the primary balance in one transaction; replay returns the original result or rejects a changed payload |
| No way to demonstrate a new withdrawal reaching a final state | Staff can complete or reject a pending request in an explicitly labelled simulation; completion debits the reserved amount, rejection releases it |
| Staff decisions lacked dates or explanations | Processing timestamps/notes survive restart; rejection requires a reason visible to the customer |
| Reset could leave a simulated debit behind and reuse request references | Banking rehearsal reset restores its simulated debits, releases holds, preserves payout credits, invalidates old drafts and keeps the next request reference increasing |
| Database write failures could leave the screen implying success | Atomic rollback and state restoration are checked; banking database failures receive a friendly 503 response |
| Login offered inactive remember/registration/recovery controls | Unsupported controls were removed; the supplied classroom accounts remain the sign-in method |
| Receipt export depended on public CDN access | jsPDF is served locally with its original license and verified integrity; the later security review upgraded it to 4.2.1 |

## Checks performed

- 40 Java tests pass, including real rendered form journeys, permissions/CSRF, two independent browser sessions, simultaneous over-balance submissions, stale/duplicate reviews, staff completion/rejection, database rollback and full application restart recovery.
- JavaScript syntax checks pass, including the local PDF bundle.
- The executable JAR builds and starts against the preserved local database. Read-only running-app smoke checks pass for customer banking/wallet pages, the staff desk, cross-role 403 responses, the local PDF asset, and application health.
- SpotBugs runs with Max effort and Low threshold: zero remaining findings after nine narrow, documented exclusions in `config/spotbugs-exclude.xml`. These cover intentional shared Spring/DataSource references, the coordinator's shared state accessor, restoring state before rethrowing an unchecked failure, and the Spring security builder's checked-exception contract. No bug category is globally disabled.
- Tests verify that a credited payout survives restart without a second credit, and that a failed credit record write rolls back the balance.
- Tests verify that two concurrent RM2,000 requests against RM2,450 accept exactly one and leave RM450 available with RM2,000 reserved.

Run all checks with `sh scripts/check-demo.sh`. Detailed generated reports are in `target/surefire-reports/` and `target/spotbugsXml.xml` and stay out of Git. The subsequent [flow/security verification](flow-security-checks.md) also documents an OSV dependency scan and remediation. These checks are not a guarantee of production security.

## Full working demonstration

- Run `sh scripts/run-demo.sh`, then open `http://127.0.0.1:8081/login/customer`.
- Sign in as `alex.morgan@example.test` using `EtiqaCustomer123!`. Bank accounts, requests and the shared wallet are now the customer's signed-in data; there is no anonymous banking workspace.
- Show My Wallet Balance. Explain that this is the customer's money already in their eMoney wallet. Saved bank accounts belong to that customer and are destinations for withdrawal.
- Open Bank accounts, add fictional details, view, edit and save. Open removal confirmation and return without removing if you will use this account for the withdrawal.
- Request RM250, review and submit. With an initial RM2,450, available funds become RM2,200 and reserved funds RM250. The current balance stays RM2,450 while pending.
- Sign out, choose the Admin Portal, sign in as `staff` using `EtiqaStaff123!`, and open **Withdrawal requests** in the left sidebar.
- Click **Complete simulation** for the new reference. This changes the demo balance to RM2,200 and clears the RM250 reservation. It does not connect to or credit an external bank.
- Sign out and return as the customer. Show the completed request, processing note/time, updated wallet and linked transaction. The team's receipt view/download is available for completed transactions using the bundled PDF library.
- For the alternative path, create a new request and reject it as staff with a reason. Return as the customer to show the retained reason and released reservation. Customer cancellation also releases a pending request; a final request cannot be cancelled/completed twice.
- Restart the app and sign in again to demonstrate that banking history, balances and credited payout entries persist.

Use one browser profile and sign out when switching roles. For simultaneous customer/staff windows, use separate browser profiles or a private window; tabs in one profile share their login. Use the balance actually displayed if earlier payout credits have changed the starting example.

The reset button is a classroom rehearsal tool. It replaces banking sample accounts/history and undoes this module's simulated withdrawal debits; it deliberately preserves credited payouts and other modules' browser data. Saved next references do not restart at WD-1002 after every reset.

## Remaining concrete boundaries

- Authentication still uses the team's fixed demo accounts; this is not arbitrary customer registration or account recovery.
- Bank ownership/OTP, external transfers and settlement are simulated or absent.
- Payout management form records and legacy transaction records still use the teammate's browser storage. Credited payout entries and Member 4 records are durable on the server; this does not persist every other module's full data model. Keep the same browser profile for the team's existing payout management demo.
- The shared wallet catalogue/status changes outside the primary banking balance are still the existing classroom implementation. General customer isolation, a production ledger and multiple app instances require a separate team design.
- Live visual automation could not start in this environment. Perform a short manual browser rehearsal, including the staff desk on your recording window size, before submitting a demo.

These fixes remain on the Shahtaj branch; the shared main branch is not merged or deployed by this audit.
