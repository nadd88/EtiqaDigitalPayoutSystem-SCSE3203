# Member 4: course coverage through Week 11

## Scope and verified sources

Reviewed the supplied ST folders for Weeks 1-7, 9, 10 and 11. There is no Week 8 folder in that supplied set. This is a learning-to-code map for bank accounts and withdrawal requests, not an official marking checklist or a claim that the entire team's production system is complete.

| Material | Source | Application in Member 4 |
|---|---|---|
| Week 1: web and HTTP | Week01 slides | GET pages, POST mutations, redirects, 404 responses; inspect and explain the HTTP flow |
| Week 2: development environment | Week02 lecture slides | Java 21, Maven wrapper, embedded Tomcat, templates/static files, executable build and Git branch |
| Week 3: SDLC and Agile | SDLC and Agile planning slides | Small banking scope, acceptance criteria, commits and test evidence below |
| Week 4: requirements | Requirements Analysis | Account CRUD and withdrawal stories mapped to rules and tests below |
| Week 5: application design | Web Application Design | MVC/layers, domain model, keys and relationship diagram below |
| Week 6: Spring MVC | Spring Web MVC | BankingController mappings, path variables, model attributes, redirects and constructor dependencies |
| Week 7: views/forms | SpringMVC-Thymeleaf | Shared fragments, th:object/th:field, BindingResult field/global errors and Post/Redirect/Get |
| Week 9: DI | Dependency Injection | Constructor-injected integration, validator, repositories and DataSource; Spring supplies the beans |
| Week 10: JDBC | Database Persistence | JdbcBankingAudit uses DataSource, PreparedStatement, bound values, ResultSet and try-with-resources |
| Week 11: JPA | JPA and Hibernate V2.0; SPM activities | Entities, repositories, derived query, JPQL, many-to-one association, service transactions and rollback |

The earlier update covered basic JPA CRUD and restart persistence. The follow-up adds the relationship, JPQL, derived-query, JDBC comparison and failure/rollback checks confirmed in the full source set. It also adds the Week 7 field-binding feedback.

Original source folder: supplied ST course folder. The Week 11 core lecture's learning outcomes include relationships, derived queries/JPQL and commit/rollback; these are not inferred from the basic SPM CRUD activity alone. The SPM Entity Relationships, JPQL and Transaction Management worksheets were checked separately. The Week 10 lecture describes JDBC as the step before JPA, so JDBC is a read-only learning/verification path here, not a competing second CRUD store.

## Small backlog and acceptance criteria

| ID | Customer story / acceptance criterion | Implementation | Evidence |
|---|---|---|---|
| M4-01 | Save a bank account; invalid fields redisplay without inserting; duplicates are rejected | BankAccountForm, BankAccountValidator, controller BindingResult, account-form.html | BankingPageFlowTests account binding/duplicate check and CRUD journey |
| M4-02 | Read/edit/remove saved destinations; pending requests prevent removal or changing bank identity | BankingDemoState business rules, bank_accounts table | BankingDemoStateTests; rendered account/withdrawal journeys |
| M4-03 | Review and submit a valid amount once; insufficient funds fail; pending funds are reserved | Review token, validation, metadata/withdrawal transaction | Journey, stale token tests, signed-in wallet integration test |
| M4-04 | See history by status and selected account, newest first | account-details link, controller filters, JPQL repository query | HTTP filter checks; BankingCourseConceptTests query checks |
| M4-05 | Cancel an eligible request, release funds, retain history after account removal | cancel rule, optional FK link, immutable historical destination fields | Related-record deletion test; restart test |
| M4-06 | Keep records and reservations after restart | H2 file database and JPA persistence service | BankingRestartTests closes/reopens real application contexts |
| M4-07 | A failed multi-table save must not leave a request row or reservation behind | public transactional save boundary; last-saved state restoration | BankingCourseConceptTests forces metadata failure after request flush |

Implementation stages: MVC and forms -> integrated demo -> basic database CRUD -> relationships/queries -> rollback and regression checks. Remaining backlog belongs to the separate limits below; it is not marked complete merely because a design or test plan exists.

## Design and data flow

```mermaid
flowchart LR
    Browser --> BankingController
    BankingController --> BankAccountValidator
    BankingController --> BankingDemoState
    BankingDemoState --> BankingPersistenceService
    BankingPersistenceService --> JpaRepository
    JpaRepository --> Hibernate
    Hibernate --> DataSource
    DataSource --> H2
    JdbcBankingAudit --> DataSource
```

```mermaid
classDiagram
    BankAccountEntity "0..1" <-- "0..*" WithdrawalEntity : linkedAccount
    class WithdrawalEntity {
        String id
        String accountId
        String maskedNumber
        BigDecimal amount
        String status
    }
    class BankAccountEntity {
        String id
        String bank
        String nickname
        boolean defaultAccount
    }
```

Each withdrawal can point to a saved account using `@ManyToOne` and `@JoinColumn`. A removed account's historical requests keep their original account ID and destination snapshot; the optional link is detached before deletion. There is no cascading deletion of history. Pending-account protection still applies. Existing databases receive the new nullable link column through the classroom `ddl-auto=update` setting, then saved rows are linked on load.

Assigned string identifiers retain existing account URLs and WD references; the lecture covers assigned identifiers as well as generated identifiers. No unrelated product/category features are added.

## What changed on screen

- Account forms show individual field errors; malformed default-checkbox input returns the form rather than an HTTP 400 page.
- Bank account details include **View account withdrawals**.
- History preserves the selected account when changing status tabs; **Show all accounts** clears the filter.
- Existing add/edit/remove and review/submit/cancel flows remain available.

## Run, inspect and explain

1. Run `sh scripts/run-demo.sh`. Sign in as the sample customer using README's demo credentials. Banking screens now require customer sign-in.
2. Open Bank accounts, view an account and click View account withdrawals. Change status tabs, then Show all accounts.
3. Review the field-error test to see server-side validation; normal browser validation catches many invalid entries before submission.
4. For the Week 10 comparison, launch with `ETIQA_VERIFY_DB=true sh scripts/run-demo.sh`. The console prints the pending request count from a parameterized JDBC SELECT. It does not write records.
5. To inspect the stored tables, stop the app and run `sh scripts/inspect-banking-db.sh`. Use `ETIQA_SHOW_SQL=true` during a normal launch to see Hibernate SQL; use fictional data only.
6. Run Maven tests. Read the forced-failure test: the request INSERT is flushed before metadata saving fails, and rollback removes it while keeping the earlier balance. The original exception escapes the transactional service.
7. Explain the three query styles: inherited `findById`, derived `existsByLinkedAccount_IdAndStatus`, and JPQL `findHistory` with named parameters. Explain that JPQL uses Java entity fields and JDBC uses SQL table/column names.

## Limits and next weeks

This remains the existing one-customer classroom integration. Account ownership for arbitrary customers, complete wallet catalogue and browser payout metadata persistence, a shared production ledger, migrations, concurrency across processes, real banking verification and transfers remain beyond this update. The numeric primary-wallet snapshot is durable; teammates' complete memory/browser histories are not. Credited payout references and entries now persist with the balance, so duplicate submissions after restart cannot add the same credit again. Browser payout-management metadata remains separate.

Weeks 12 onward are outside this review. Existing team code in later topics was retained, but no claim is made that later course work is complete. No team-wide data model, external bank integration, deployment or professor submission was performed.

## Source links checked

- [ST material folders, Weeks 1-11](https://drive.google.com/drive/folders/1RX8xtuvtdeJL2flqMR9ifGYnsSjxXdZG)
- [Week 7: Thymeleaf and forms](https://drive.google.com/file/d/1fPuHlYNXWmW83FjOD_XtoRJrKA8Xz9uJ/view)
- [Week 9: dependency injection](https://drive.google.com/file/d/1sDop2ZLN-e3aIaRfkmaqOMNJI-vqXelt/view)
- [Week 10: JDBC and database persistence](https://drive.google.com/file/d/10qhkjcMoBz-u0VUbc4RrongUxdFheZzm/view)
- [Week 11: JPA and Hibernate V2.0](https://drive.google.com/file/d/1_ZsQ99OQilT87qy12duGmO6k4g511sMc/view)
- [Week 11: entity relationships activity](https://drive.google.com/file/d/1eMzrCrM7AUwRa2WD80gCsMOfk66rSziW/view)
- [Week 11: JPQL activity](https://drive.google.com/file/d/1ocC7ZGN2tqBqAVFFi81HbAHfFa3aAF1Y/view)
- [Week 11: transaction management activity](https://drive.google.com/file/d/1ruAPt0L0mJzVYUyicTcAhbt6gk66WgUy/view)

See the subsequent [demo readiness audit](demo-readiness-audit.md) for the role checks, session reviews, staff simulation and additional regression coverage.
