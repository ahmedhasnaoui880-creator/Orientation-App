# Data needed from the team

The application has the mechanism for the items below but **no real data**, and nothing may be invented
(Score FG cut-offs and scholarship criteria are official figures). Nothing in the seed files is a placeholder.

## 1. Cut-off history (FR-3.3, FR-4.4, NFR-6)

Used by: `CutoffHistory` (table `cutoff_history`), `EligibilityChecker.latestCutoff` and the margin part of
`FitScorer`. Today no program has cut-offs, so for programs the Score FG margin is neutral (0.5).

For each **university program** (type `PROGRAM`, level `BACHELOR`) the team must provide, from the official
orientation guide:

| Field | Example format | Source to cite |
|---|---|---|
| Program title and provider (university / institute) | "Licence en informatique - FST Tunis" | Official orientation guide |
| Year | 2025 | Same guide, one row per year |
| Score FG of the last admitted student | a number with a dot, e.g. 130.5 | Same guide |
| Accepted bac sections (rule `ACCEPTED_DEGREE`) | `INFO,MATH` (codes of `seed/bac_sections.csv`) | Same guide |

Also needed to use them: either rows in `seed/opportunities.csv` of type `PROGRAM`, or a decision to add a cut-off
input to the admin form (see AUDIT.md, "Needs my decision" 2).

## 2. Verification of the Score FG coefficients (NFR-6)

`seed/coefficients.csv` holds 46 coefficient rows for the year 2026 (each section sums to 10). Someone must check
them against the official guide of the year and replace any wrong value. If the guide for another year is used,
change `app.score-fg.default-year` and add the rows for that year.

## 3. Scholarship and training criteria

The 10 opportunities of `seed/opportunities.csv` (8 trainings, 2 scholarships and no program) come with official links,
but only one of them (a scholarship) has eligibility rules (maximum age, minimum average). The other nine have none,
so every profile is eligible for them. The team must read each official page and add the rules it states (minimum
average, accepted sections, maximum age, language level), with the page link as source.
