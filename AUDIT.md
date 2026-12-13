# AUDIT — Orientation-App against its requirements

Audit date: 2026-12-13. Code audited: `origin/main` at `35b8543` (PRs #8 and #9 merged) plus the wishlist
fix `f81e99a` (found by this audit). JDK 26 on the machine, project targets Java 25.

**What "guidebook" means here.** The course guideline itself (cited in the repo as "guideline §6/§12/§15") was not
available. As agreed, the checklist is built from (1) the task text you pasted (hard rules, baseline, P0 item 1;
the paste was cut off after item P0-1, so P0 items 2+ and P1+ are NOT audited), (2) `docs/report/03-requirements.md`
(FR table + NFR list), (3) `docs/CONTRACTS.md`, (4) `README.md` / `CONTRIBUTING.md`.

Statuses: PASS, FAIL, PARTIAL, MISSING. "Initial" = state when the audit started. "Now" = after the fixes of this audit.
Evidence comes from running the app (in-memory database, curl script `e2e` of 97 checks, browser) and from `mvn test`.

## A. Task rules and baseline

| # | Item | Initial | Now | Evidence |
|---|---|---|---|---|
| 1 | `mvn clean test` is green | PASS | PASS | 158 tests, 0 failures on main; 163 after this audit's tests |
| 2 | `mvn spring-boot:run` starts, seed data loads | PASS | PASS | Started on in-memory DB, login page 200, demo accounts work |
| 3 | `thymeleaf-extras-springsecurity6` works with Boot 4.2 (`sec:authorize` in layout) | PASS | PASS | Logged in as student: nav shows "Notes du bac", "Ma liste" (sec:authorize rendered) |
| 4 | Java version consistent in pom, README, docs, CI | PARTIAL | PARTIAL | pom/README/docs all say 25; no CI workflow exists (see D1) |
| 5 | Controller -> Service -> Repository; matching engine never touches the DB | PARTIAL | PASS | Matching package has no repository/JPA import. `WishlistController` injected `UserRepository` directly: fixed |
| 6 | Contracts #1-#4 unchanged | PASS | PASS | `computeScoreFG(BacSection, Map, int)`, `recommend(Long)`, `ProfileSnapshot`, `EligibilityRule` signatures present |
| 7 | All user-facing text in French | FAIL | PASS | Catalog, details, recommendations, wishlist, admin pages showed raw `PROGRAM`, `BACHELOR`, `PUBLISHED`: fixed with `Labels` |
| 8 | `th:action`/`th:field` so CSRF is in every form | PASS | PASS | No `<form>` without `th:action`; POST without CSRF refused (login, register, wishlist) |
| 9 | No invented real-world data; placeholders only in `docs/DATA_NEEDED.md` | PARTIAL | PASS | No fake cut-offs in seeds, but `docs/DATA_NEEDED.md` did not exist: created |
| 10 | P0-1 wishlist page: lists items by rank, rank/status/remove controls, empty state, links | FAIL | PASS | Page existed but `GET /wishlist` returned 500 as soon as an item had a provider (LazyInitializationException). Fixed in `WishlistRepository` + integration test |
| 11 | No view names with a leading slash | PASS | PASS | The `"/wishlist"` strings are only used after `redirect:` |

## B. Functional requirements (docs/report/03-requirements.md)

| # | ID | Requirement | Initial | Now | Evidence |
|---|---|---|---|---|---|
| 12 | FR-1.1 | Register with email and password | PASS | PASS | Valid register -> `/login?registered`; short password, bad email, no consent, duplicate all refused |
| 13 | FR-1.2 | Log in, role-based functions | PASS | PASS | Student -> `/profile`, admin -> `/admin/opportunities`; student gets 403 on `/admin`; wrong password and unknown email give the same error |
| 14 | FR-1.3 | Reset password by email | MISSING | MISSING | Design only per the docs; no endpoint |
| 15 | FR-2.1 | Enter and edit personal information | PASS | PASS | Saved and read back (name, birth date, governorate, nationality) |
| 16 | FR-2.2 | Academic records (section, grades, average, degrees) | PASS | PASS | Grades page saves MATH grades; average comes from MG; degrees saved |
| 17 | FR-2.3 | Skills, languages with level, experience | PASS | PASS | Saved including `Français=B2`; bad language format refused |
| 18 | FR-2.4 | Interests, target level, fields, mobility | PASS | PASS | Saved and used by recommendations |
| 19 | FR-2.5 | Upload a CV file | MISSING | MISSING | Design only; no upload |
| 20 | FR-3.1 | Compute Score FG | PASS | PASS | MATH 14/16/13/12/11/15 gives 139.5 (hand: 56+32+19.5+6+11+15); grade 25 and missing grade refused; `1,5` accepted |
| 21 | FR-3.2 | Show calculation details | PASS | PASS | Page shows `4×14 + 2×16 + ... = 139.5` |
| 22 | FR-3.3 | Score FG as eligibility criterion, past cut-offs | PARTIAL | PARTIAL | `MIN_SCORE_FG` works (unit tests); no cut-off data and no way to enter it (D2) |
| 23 | FR-4.1 | Three opportunity types | PASS | PASS | Admin created a SCHOLARSHIP; catalog filter by type works |
| 24 | FR-4.2 | Eligibility rules as structured data | PASS | PASS | Rules stored as rows, edited through the admin form |
| 25 | FR-4.3 | Six criteria | PASS | PASS | `RuleEvaluatorsTest` (37 matching tests) covers all six; `MIN_AVERAGE` also checked live (avg 15 eligible at 12, not at 19) |
| 26 | FR-4.4 | Cut-off history per program and year | PARTIAL | PARTIAL | Entity and scoring use exist; no seed rows, no admin input (D2) |
| 27 | FR-4.5 | Hide expired opportunities | PASS | PASS | Withdrawn hidden from catalog; deadline check in `isOpen()` (unit test). The docs table says "no": contradiction (D3) |
| 28 | FR-4.6 | Search and filter catalog | PASS | PASS | Keyword, type, level filters tested; no-match gives 0 |
| 29 | FR-5.1 | Hard filters exclude ineligible | PASS | PASS | Rule changed to average 19: item leaves the recommendations |
| 30 | FR-5.2 | Fit score for eligible | PASS | PASS | "Adequation n %" shown; `FitScorerTest` |
| 31 | FR-5.3 | Ranked list with reasons | PASS | PASS | `/recommendations` lists ✓/✗ reasons; details page works |
| 32 | FR-5.4 | Near misses | MISSING | MISSING | Design only |
| 33 | FR-6.1 | Ranked wish list with status | FAIL | PASS | See item 10. Add, duplicate add, rank move, valid status change, invalid transition, remove, other student's item all checked live |
| 34 | FR-6.3 | Deadline notifications by email | MISSING | MISSING | Design only; no mail dependency |
| 35 | FR-8.2 | Manage reference data | PARTIAL | PARTIAL | Reference data only loaded from CSV at start; no admin screen, but the docs table says "yes" (D3) |
| 36 | FR-8.3 | Admin creates/edits/publishes/withdraws | PASS | PASS | All five actions run live; invalid rule value, missing title, past deadline refused |
| 37 | FR-8.4 | Manage users, statistics | MISSING | MISSING | Design only |

## C. Non-functional requirements

| # | ID | Requirement | Initial | Now | Evidence |
|---|---|---|---|---|---|
| 38 | NFR-3 | French UI | FAIL | PASS | Same as item 7 |
| 39 | NFR-4 | Security | PASS | PASS | BCrypt, CSRF on, `/admin` role-only, same login error, `<script>` title escaped, error page shows no stack trace, no `/h2-console` or `/actuator` |
| 40 | NFR-5 | Consent stored | PASS | PASS | Registration refused without consent; `consentAt` stored (`AuthServiceTest`) |
| 41 | NFR-6 | Rules, coefficients, cut-offs are data | PARTIAL | PARTIAL | Rules and coefficients are data (CSV/DB); cut-offs have no input path (D2) |
| 42 | NFR-7 | Extensible criteria | PASS | PASS | Strategy + factory; unknown criterion rejected by the factory (`MatchingServiceTest`), `RuleEvaluatorsTest` |
| 43 | NFR-1, 2, 8 | (defined in guideline §6) | not auditable | not auditable | Guideline §6 not provided (D4) |

## D. Needs my decision (not changed)

1. **CI.** The task asks for the Java version to be consistent in "CI" but there is no `.github/workflows`. Adding a GitHub Actions workflow (JDK 25, `mvn test`) is small. Add it?
2. **Cut-off data (FR-3.3, FR-4.4, NFR-6).** Needs real Score FG cut-offs per program and year, which cannot be invented. `docs/DATA_NEEDED.md` lists exactly what to provide. Also decide whether to add a cut-off input to the admin form (new UI, larger change).
3. **Docs contradict code.** `03-requirements.md` says FR-4.5 "no" (code does it) and FR-8.2 "yes (MVP)" (code only loads CSV). Which side is right? I did not edit the requirements file.
4. **Design-only requirements** (FR-1.3, 2.5, 5.4, 6.3, 8.4): implementing password reset, CV upload, near misses, e-mail notifications and user management is large, needs a mail service and storage choices. Left as MISSING.
5. **Guideline §6 (NFR-1, 2, 8) and the rest of your pasted task (P0 items 2+, P1+)** were not available: send them and I will audit them.
6. `docs/CONTRACTS.md` has all four contracts still unticked ("Signed [ ]").

## E. Things the code does that the requirements do not mention

- `/recommendations/{id}` detail page, grades page `/profile/grades`, Arabic message bundle, `Referer` open-redirect protection in the wishlist, session id regeneration at login, `/` redirect by role (PR #9).
- The seven bac sections have coefficients summing to 10 (checked by a test); the values themselves cannot be verified without the official guide.

## F. Contradictions inside the documents

- `03-requirements.md` FR-4.5 "no" vs code (done); FR-8.2 "yes" vs code (CSV only).
- `SecurityConfig` comment mentions `/student/**`, real student pages are `/profile`, `/catalog`, `/wishlist`.
- `README.md` deadline text (8 Dec) is in the past.

## G. Summary and how to re-run

- Items audited: 43 (item 43 groups three NFRs that cannot be audited).
- At the start: 26 PASS, 4 FAIL (items 7, 10, 33, 38), 7 PARTIAL, 5 MISSING, 1 not auditable.
- Now: 32 PASS, 0 FAIL, 5 PARTIAL (items 4, 22, 26, 35, 41), 5 MISSING (items 14, 19, 32, 34, 37), 1 not auditable.
  The PARTIAL and MISSING items all need your decision or real data (section D).

Fixes (one commit each, branch `audit/requirements`):
1. `f81e99a` fix(engagement): load the provider with the wish list items (`WishlistRepository`, new `WishlistPageIntegrationTest`).
2. `b5d2c2c` fix(ui): French labels (`config/Labels`, 7 templates, `LabelsTest`).
3. `553a719` refactor(engagement): wish list controller goes through `WishlistService` (+2 tests).
4. `94c171f` + follow-up: `docs/DATA_NEEDED.md`.

Re-run it yourself (PowerShell, in the `Orientation-App` folder):

```
mvn clean test
mvn spring-boot:run "-Dspring-boot.run.arguments=--spring.datasource.url=jdbc:h2:mem:demo;DB_CLOSE_DELAY=-1;NON_KEYWORDS=YEAR"
```
The second command starts the app on a throw-away in-memory database (the `./data` file is untouched); open
http://localhost:8080 and log in with `student@demo.tn` / `student123` or `admin@demo.tn` / `admin123`.
