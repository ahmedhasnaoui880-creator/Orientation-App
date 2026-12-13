# Module: Matching and recommendation engine (M6 - Youssef B.)

The matching module turns a student profile into a ranked, explained list of opportunities (UC5, UC7;
FR-5.1 to FR-5.3, FR-3.3). `MatchingService` (Facade) checks that the profile is complete, takes the immutable
`ProfileSnapshot` from Profiles and the open published opportunities from Catalog, and runs `EligibilityChecker`
on each one. The checker asks `EvaluatorFactory` (Factory) for the `RuleEvaluator` (Strategy) of each rule's
criterion: minimum average, minimum Score FG, accepted degree or bac section, field, maximum age and language
level. Every evaluator returns a `RuleResult` with a readable message. An opportunity is kept only if every
mandatory rule passes; optional rules are shown but never exclude. For a bachelor program with a cut-off history
and no explicit Score FG rule, the last admitted score of the latest year becomes an implicit rule (FR-3.3).
`FitScorer` then gives eligible opportunities a score in [0, 1]: field of interest (weight 0.5), target level
(0.3) and margin above the cut-off, Score FG or average threshold (0.2); a part that cannot be judged counts as
neutral (0.5). Results are sorted by fit score, then nearest deadline. The page `/recommendations` shows each
result with ✓/✗ for every condition and the ranking reasons; `/recommendations/{id}` explains any opportunity,
including why the student is not eligible. The engine has no database access, so it is tested with fake data:
`RuleEvaluatorsTest` (operator boundary cases), `EligibilityCheckerTest`, `FitScorerTest` and
`MatchingServiceTest` (ranking, incomplete profile, NFR-2 timing). Diagrams: class diagram (matching part) and SD3.
