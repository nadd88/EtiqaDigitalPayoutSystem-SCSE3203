# Member 4 — Phase 1 readiness and demo notes

Historical Phase 1 baseline. The current branch has since added Week 11 persistence and demo hardening. Use [the current demo audit](demo-readiness-audit.md) for current behaviour and limits.

## What the documents require now

The project briefing sets Phase 1 in week 9, **7–13 December 2026**, during class, with a **10–15 minute team demo**. Monday is **7 December**; the provided documents do not confirm your exact class slot.

Each student must attend and demonstrate both assigned modules. Explain the team's modules and MVC architecture, show complete JSP/Thymeleaf views, clear navigation and a consistent UI in one team project.

The supplied rubric awards Phase 1's 3% for three equally weighted areas: views, design/layout, and page navigation (weight 8 each). Backend functionality is explicitly not required in this phase. You still need to identify and explain your own view code.

Sources supplied by the user: `Project Briefing Semester 1 20262027-Etiqa.pdf` (pages 3–7), `Etiqa-UTM FC Case Study Description.pdf`, and the `2027_Project_Rubric_Special Topics.xlsx` Drive link. The case study describes a full future eMoney initiative; it does not make every production integration a Phase 1 requirement.

## What is ready in this branch

- Module 7: list, new account form, saved details, edit form and removal confirmation; a blocked-removal view when a pending withdrawal uses the account.
- Module 8: form, review, submission confirmation, filterable request history, request details and cancellation confirmation.
- Shared template navigation, labels and status colours; compact forms and responsive CSS.
- Entry links in the existing customer portal. The older withdrawal route redirects to this flow.
- Server-rendered sample values and demo transitions using a per-session state object. No real bank integration or database.
- Explicit empty states, invalid form feedback and not-found responses.
- A small automated suite checking rendered views and the sample journeys.

## Suggested 3–4 minute personal demo

The 10–15 minutes in the briefing is for the team, not automatically each person. Agree a split with the group.

1. Open the team landing page, enter Customer Portal, then Bank accounts. Point out that your routes are part of the same running Spring application.
2. Add **Public Bank**, holder **Alex Morgan**, number **123456789012**, nickname **Demo savings**. Use fictional data only. Explain that saving a payout destination does not verify bank ownership.
3. View the saved details, edit the nickname and save. Open removal confirmation, choose Keep account first to show the return path, then remove the added account.
4. Open Request withdrawal. Enter **3000** and review: the sample RM2,450 balance produces an error. Change it to **250** and proceed.
5. Review the destination and amount; show Back to edit if time permits. Submit once. The confirmation contains a reference; history shows Pending and **RM2,200 available / RM250 reserved**.
6. Open request details, cancel and confirm. The record becomes Cancelled and the available sample balance returns to **RM2,450**.
7. In the editor, show `BankingController`, `layout.html`, `accounts.html` and `withdrawal-form.html`. Explain the flow below. Do not spend the whole slot on code.

Optional if questioned: a pending withdrawal blocks bank-account removal; a separate browser session has independent sample data; the status filters have a useful empty state.

## Explain the MVC flow in your own words

“Clicking Bank accounts sends a GET request to `/banking/accounts`. Spring dispatches that request to `BankingController`. Its shared model method provides sample data and the controller returns the view name `banking/accounts`. Thymeleaf renders the view with the reusable layout and creates real navigation links using `th:href`.

“The form posts to a controller mapping. It binds allowed input fields to `BankAccountForm`, checks the demo values and returns the form with feedback if they are invalid. On success, it redirects to the details page so refreshing the page does not repeat a save. The withdrawal review similarly separates entering, reviewing and submitting a request.

“`BankingDemoState` holds fictional records only for this session. This is enough to show consistent page flow now. In Phase 2, persistent services/repositories, authentication, authorization and shared wallet data will replace that demo boundary.”

Useful Thymeleaf constructs:

- `th:each` iterates over accounts or requests.
- `th:text` renders values as escaped text.
- `th:field` connects an input to the form object.
- `th:if` / `th:unless` show errors, empty states and allowed actions.
- `th:href` / `th:action` generate context-aware links and form targets.
- `th:replace` composes the shared shell and page content.

## Do before class

- Run `sh scripts/run-demo.sh` with Java 21 installed. Allow the first dependency download to finish before class.
- Open `/banking/accounts`, then rehearse every required view and transition.
- Reset sample data using the footer button before your turn.
- Know which files you changed and why. Review the implementation and be ready to explain it independently.
- Coordinate integration of this branch with the team; a branch alone is not the final integrated submission.
- Have each teammate run the project. The other members must finish and demonstrate their own views; this change does not implement their wallet/payout modules.
- Confirm the exact demo day/time with your class announcement. The linked spreadsheet is a rubric, not a schedule.
- If browser preview cannot run in the assistant's environment, inspect the actual desktop/mobile layout yourself before presenting.

## Later — Phase 2, not today's milestone

1. Persist customers, bank accounts and requests using agreed database entities/repositories.
2. Enforce authenticated customer ownership, at least two roles, authorization, CSRF protection and session lifecycle rules.
3. Integrate the team's wallet balance/reservations and transaction records; use atomic database operations and controlled status transitions.
4. Implement durable history/reporting and record retention instead of demo-only state.
5. Keep sample verification/payment behaviour labelled until the team explicitly agrees a supported integration. Do not build real bank login or real transfers for this front-end milestone.
6. Expand tests for the persistent service and cross-module workflows.

## Known limits

There is no authentication or durable persistence in this Member 4 demo. The customer name is fixed. The sample account-number rule is generic (8–18 digits), not bank-specific validation. New requests do not settle through a bank; Completed is a seeded history example. Other modules' sample balances do not update. The per-session review token prevents repeat submissions; it is not a substitute for production CSRF/authentication controls.
