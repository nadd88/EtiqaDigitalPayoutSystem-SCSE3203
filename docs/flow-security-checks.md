# Flow and security verification

## Journey changes

- A protected deep link resumes after successful sign-in if the account's role can access it. Redirects stay on this application; the internal request-cache marker is removed.
- Opening your own sign-in page while already signed in continues to your dashboard. The other portal still offers its sign-in form and explains that switching applies to this browser. Authentication clears old withdrawal drafts.
- An account's **Request withdrawal** link carries that exact account into the form. Adding an account from the withdrawal form offers **Save and continue**, then returns with the new account selected. The continuation is a fixed enum, never an arbitrary redirect URL.
- Wallet balance links to withdrawal. Submission links directly to that request; request details link back to wallet balance and transaction history. Integrated withdrawal transactions link back to their request.
- Access-denied, missing-record, server-error and temporary-unavailability pages offer working recovery links instead of a dead end. Error details/stack traces are not shown to users.
- Expired or forbidden payout requests show an understandable staff-session message instead of a JSON-parsing error. Missing creation history is rejected before attempting a credit.
- Receipt exports use the upgraded, local jsPDF library. Integrated customer IDs display the correct names and the amount label works for withdrawals as well as payouts.

## Checks and evidence

- **40 Java tests pass**, including rendered HTTP journeys, request continuation, role switching/logout, selected-account preservation, add-account continuation, missing-record recovery, ownership enforcement and escaped processing notes.
- The navigation crawl passes **100 role-specific GET checks** and **110 native form-destination checks**: customer 57/81, staff 43/29. Repeated forms are checked on each page; these counts are not unique route counts. It checks local assets, anchors and controller mappings. Existing JavaScript-only browser-store forms are not treated as native POST forms.
- A pure-JavaScript test runs the actual receipt code with the actual PDF bundle and a fake DOM, verifies a generated PDF, verifies the integrated customer's name, rejects a pending receipt and parses the admin data bootstrap. Dynamic code generation is disabled in the test. It is not a visual browser test.
- All project JavaScript passes syntax checks; the executable JAR builds; SpotBugs passes using the existing narrow documented framework/control-flow exclusions.
- Read-only live smoke checks pass for customer/staff deep-link continuation, own-portal continuation, the missing-record recovery page, CSP response headers, valid admin JSON and the locally served PDF library. The running server reports Tomcat 11.0.30.
- Security checks cover unauthenticated access, customer/staff separation, CSRF rejection, another customer's wallet, text escaping, no-store responses, frame protection, MIME sniffing protection and the Content Security Policy.
- OSV queried **96 resolved runtime Maven/direct vendor package versions** and returned **zero packages with known advisories** after the updates. This is a database result for those versions, not proof that every dependency or bundled subcomponent is vulnerability-free. Full embedded JavaScript dependency enumeration and penetration testing were not performed.

## Dependency remediation

The inventory reported `GHSA-hjgg-fgrg-v37h` for `tomcat-embed-core` 11.0.27. The advisory identifies 11.0.29 as fixed. This branch pins the compatible Tomcat 11 line to **11.0.30**, including the associated embedded modules, while keeping the team's Spring Boot baseline. The app does not configure the advisory's RewriteValve feature; no exploitability claim is made. Revisit this temporary override when upgrading the Boot baseline.

The old jsPDF **2.5.1** bundle was replaced with **4.2.1** from the official npm package. Archive integrity was verified against registry metadata and the browser asset has an integrity attribute. The MIT license and provenance are retained under `static/vendor`. Upstream 4.2.1 release notes include security fixes; the relevant basic receipt API is exercised by the export test.

Sources: [Tomcat advisory](https://github.com/advisories/GHSA-hjgg-fgrg-v37h), [jsPDF release](https://github.com/parallax/jsPDF/releases/tag/v4.2.1), [OSV API](https://google.github.io/osv.dev/api/).

## Repeat the checks

1. Run `sh scripts/check-demo.sh` from the project folder. This runs the JavaScript checks/PDF unit test when Node is available, Java tests, executable packaging and static analysis.
2. Generate the current dependency inventory with `MAVEN_USER_HOME="$PWD/.build/maven" sh mvnw -Dmaven.repo.local="$PWD/.build/repository" dependency:list -DincludeScope=runtime -DoutputFile=.build/runtime-dependencies.txt`.
3. Run `python3 scripts/audit-dependencies.py`. It sends only public package names/versions to OSV and fails if the scan cannot complete or known advisories are returned. Read `target/dependency-audit.json`.
4. Start with `sh scripts/run-demo.sh` and follow the [full demo path](demo-readiness-audit.md). The security headers allow local scripts; inline admin state is now inert JSON read by an external bootstrap.

The CSP intentionally permits inline styles for the existing Thymeleaf percentage meters, but does not permit inline script execution or eval. Routes not explicitly classified are denied. The classroom demo's fixed accounts, browser-stored payout-management metadata, simulated transfers and single-customer banking design remain the limits described in the readiness audit. A manual visual rehearsal is still needed when browser automation is unavailable.

## Browser record storage follow-up

Payout pages validate stored record structure before rendering. Missing storage is seeded once; valid empty lists stay empty. Unreadable or damaged originals are preserved, with an accessible warning instead of a page crash. Failed writes restore the last saved in-memory list, retain the form/dialog and suppress success messages. Saves also reject a changed storage snapshot so another tab's newer records are not silently overwritten. Reload before retrying a conflicting save. This comparison reduces stale-tab mistakes; localStorage is not a transactional multi-user database.

The new fake-DOM storage unit test covers malformed JSON and records, duplicate IDs, invalid dates/times, numeric validation, blocked reads, quota failures, failed-save rollback, explicit repair and stale-tab conflicts. The full Java tests, PDF export test, syntax checks, packaging and SpotBugs also pass after this change. If a payout credit reached the server before a browser save failed, it remains visible in server wallet/transaction history; the warning explicitly explains this boundary. Browser storage is not trusted authorization or the wallet ledger.

Transaction-management pages now use the same guarded store. Failed create, status-update and void writes retain their dialogs and do not report success. Server-supplied integrated transaction records stay in memory during rollback and are excluded from browser writes. These records also reject frontend update/void actions; withdrawal processing remains in its dedicated server workflow. Tests execute the actual payout and transaction record handlers with a fake DOM, confirming that entered values survive a quota error, success remains hidden, retry creates only one record and integrated records survive rollback without being persisted locally.
