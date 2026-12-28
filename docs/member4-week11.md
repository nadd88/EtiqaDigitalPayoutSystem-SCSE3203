# Member 4: learning steps through Week 11

## Course basis

The supplied Week 11 SPM activity teaches database configuration, `@Entity`, `@Id`, `JpaRepository`, CRUD, and inspecting Hibernate SQL. The CBS v3.1 starter additionally uses Controller -> Service -> Repository with H2 file storage and restart verification. This change applies those concepts to Etiqa instead of adding unrelated products or campus bookings. It is not a claim about a separate graded project deadline.

## Step 1: connect a database

`pom.xml` adds Spring Data JPA and H2. `application.properties` uses `jdbc:h2:file:./data/etiqa_banking`. Hibernate `ddl-auto=update` creates/updates the classroom tables. Run from the project folder. No separate database server is required. Keep real bank details out of this demo.

## Step 2: map Java objects to tables

In `member4/persistence`:

| Entity | Table | What it stores |
|---|---|---|
| BankAccountEntity | bank_accounts | Saved destination, nickname, default flag and display order |
| WithdrawalEntity | withdrawal_requests | Reference, amount, destination snapshot, date and status |
| BankingMetadataEntity | banking_metadata | Next reference and the primary demo wallet's balance/reservation snapshot |

The existing UUID account IDs and WD request references remain assigned string primary keys, like the assigned IDs in the CBS starter. Keeping these IDs avoids changing existing URLs. The SPM generated numeric ID is another valid pattern, not needed for these existing identifiers. Money uses BigDecimal and database DECIMAL(19,2).

## Step 3: use repositories and a service

Each repository extends `JpaRepository<Entity, String>`. Read `BankingPersistenceService.load()` first, then `save()`. `findById()` and `findAll()` read records; `save()`/`saveAll()` insert or update; `deleteAllById()` removes records. `@Transactional` commits the account rows, withdrawal rows and metadata together.

The flow remains BankingController -> BankingDemoState rules -> BankingPersistenceService -> repositories -> H2. In-memory rule state is loaded at startup and saved after a successful mutation. A failed database save restores the last saved snapshot before propagating the failure. The service supports the single shared fictional customer in the existing integrated demo; it is not a general multi-customer banking service.

## Step 4: check the result slowly

1. Run `sh scripts/run-demo.sh` from the project folder; open `http://127.0.0.1:8081/login/customer`.
2. Sign in with the customer account documented in README. The banking banner says records are saved locally.
3. Add a fictional Public Bank account, open details, edit its nickname and save.
4. Request RM250 from the initial RM2,450 balance. Available funds become RM2,200; reserved funds become RM250. Note the request reference.
5. Stop the application with Ctrl+C in its terminal. Run the same command from the same project folder and sign in again.
6. Check the account nickname, request reference, Pending status and RM250 reservation are still present.
7. Cancel the request. Available funds return to RM2,450; the retained record becomes Cancelled. Remove the account after cancellation.
8. Restart again and check that the deleted account stays deleted and the cancelled request stays in history.

Existing payout credits can change the starting balance, so use the amounts actually shown. Resetting banking data intentionally deletes/reseeds saved banking demo records; it does not reset every team's module.

## Inspect database tables

After running the app once, stop it and run `sh scripts/inspect-banking-db.sh` from the project folder. This opens the existing database in read-only mode and prints account nicknames/default flags, withdrawal amounts/statuses, and the saved balance/reference counter. It omits full account numbers. Restart the app afterwards. The app must be stopped because H2's local file is locked while it is running.

## Observe generated SQL

Start with `ETIQA_SHOW_SQL=true sh scripts/run-demo.sh` on macOS/Linux. PowerShell: set `$env:ETIQA_SHOW_SQL="true"` before the usual launch command. Watch the terminal while adding, viewing, editing, removing and cancelling. Hibernate emits SELECT, INSERT, UPDATE and DELETE. Only use fictional account details because SQL logging may reveal submitted data.

Tests: `MAVEN_USER_HOME="$PWD/.build/maven" sh mvnw -Dmaven.repo.local="$PWD/.build/repository" test`.
`BankingRestartTests` launches and closes two real application contexts against a temporary file database. It checks saved edits, pending history, reservation/balance recovery, cancellation, deletion, unique next references and empty account lists. Existing rendered HTTP tests cover the forms and shared portal integration.

## What remains beyond this update

- Real bank verification, OTP, transfers and settlement. Staff can now record simulated completion/rejection.
- Durable storage of teammates' entire wallet catalogues, payout-management browser records and legacy browser transactions. Credited payout references/entries now persist atomically with the primary banking balance; duplicate credits are prevented after restart.
- General customer ownership and a shared production ledger across all modules. Reviews are now isolated per session and invalidated after use/reset; they deliberately do not survive server restarts. Current sign-in uses fixed classroom accounts.
- Database migrations and production concurrency/reconciliation. Run only one app process against this local database.

## Full course-material review

The subsequent review of the original Week 11 lecture and three supplementary worksheets confirmed that relationships, JPQL and rollback also belong to the supplied material. These are now implemented; see [course coverage through Week 11](member4-course-coverage.md) for the source/topic map, linked account history, field errors, JDBC comparison and failure tests.

Stop at these Week 11 learning concepts before taking on external banking integration.

The [demo readiness audit](demo-readiness-audit.md) supersedes earlier limitations for staff processing, session reviews and durable payout replay protection.
