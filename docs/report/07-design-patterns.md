# 9. Design patterns (D13) — Member 6

We implemented three design patterns, all in the matching engine (`src/main/java/tn/hide/orientation/matching`).
Each is presented with the problem, why the pattern fits, the classes involved, a code excerpt copied from the
repository, and how the code respects the pattern.

## Pattern 1: Strategy — one evaluator per eligibility criterion

**Problem.** Each eligibility criterion is checked in a different way: a minimum average and a minimum Score FG
compare numbers, an age limit compares in the other direction, accepted degrees check a list, a language level
compares CEFR levels (A1 to C2). New criteria will appear (for example a nationality or a governorate). A single
method with a large `if / else if` on the criterion would grow with every criterion and break NFR-7
("a new rule criterion needs a new class, not changes to existing ones").

**Why Strategy.** Strategy puts each algorithm in its own class behind a common interface, so the code that
uses the algorithms does not change when one is added.

**Classes.**
- Strategy interface: `RuleEvaluator`
- Concrete strategies: `MinAverageEvaluator`, `MinScoreFGEvaluator`, `AcceptedDegreeEvaluator`,
  `FieldEvaluator`, `MaxAgeEvaluator`, `LanguageLevelEvaluator`
- Context: `EligibilityChecker`

**Code (real excerpt).**

```java
/** Pattern 1 - Strategy: one implementation per criterion (NFR-7). */
public interface RuleEvaluator {
    RuleResult evaluate(ProfileSnapshot profile, EligibilityRule rule);
}

/** Concrete strategy for Criterion.MIN_AVERAGE: bac average compared with the rule value (out of 20). */
public class MinAverageEvaluator implements RuleEvaluator {
    @Override
    public RuleResult evaluate(ProfileSnapshot profile, EligibilityRule rule) {
        BigDecimal required = new BigDecimal(rule.getValue().trim());
        String op = RuleSupport.symbol(rule.getOperator());
        if (profile.getAverage() == null) {
            return RuleResult.fail(rule.getCriterion(),
                "Moyenne du bac non renseignee (requis " + op + " " + required + ")");
        }
        boolean ok = RuleSupport.compare(profile.getAverage(), rule.getOperator(), required);
        return new RuleResult(ok, rule.getCriterion(),
            "Moyenne du bac " + profile.getAverage() + " (requis " + op + " " + required + ")" + RuleSupport.mandatoryTag(rule));
    }
}

/** The context: it only knows the interface. */
public EligibilityResult check(ProfileSnapshot profile, Opportunity opp) {
    List<RuleResult> results = new ArrayList<>();
    boolean eligible = true;
    for (EligibilityRule rule : rulesOf(opp)) {
        RuleResult r = evaluate(profile, rule);     // factory.create(criterion).evaluate(profile, rule)
        results.add(r);
        if (rule.isMandatory() && !r.isPassed()) eligible = false;
    }
    return new EligibilityResult(eligible, results);
}
```

**How the code respects the pattern.** `EligibilityChecker` never names a concrete evaluator: it calls
`evaluate` through the `RuleEvaluator` interface. Every evaluator has the same signature and returns a
`RuleResult` with a message, which gives the explanation shown to the student (NFR-8). Adding a criterion
means adding one enum value and one new class; the checker, the other evaluators and the service are not
modified. Each strategy is tested alone in `RuleEvaluatorsTest` with boundary cases (for example an average
of exactly 14.00 against a minimum of 14 passes, 13.99 fails).

## Pattern 2: Factory — choosing the evaluator from the stored criterion

**Problem.** Rules are data in the database (`criterion`, `operator`, `value`, `mandatory`, NFR-6). At run
time the checker reads a `Criterion` value and must get the right evaluator object, without knowing all the
concrete classes and without creating objects itself.

**Why Factory.** A factory centralises object creation in one place: the client asks for "the evaluator for
this criterion" and receives an object of the interface type.

**Classes.** `EvaluatorFactory` (factory), `RuleEvaluator` (product interface), the six concrete evaluators
(products), `Criterion` (the key). The catalog module uses the same idea with `OpportunityFactory`
(Program, Training or Scholarship from a type string, SD4).

**Code (real excerpt).**

```java
/** Pattern 2 - Factory: picks the evaluator for a criterion. */
@Component
public class EvaluatorFactory {
    private final Map<Criterion, RuleEvaluator> evaluators = Map.of(
        Criterion.MIN_AVERAGE, new MinAverageEvaluator(),
        Criterion.MIN_SCORE_FG, new MinScoreFGEvaluator(),
        Criterion.ACCEPTED_DEGREE, new AcceptedDegreeEvaluator(),
        Criterion.FIELD, new FieldEvaluator(),
        Criterion.MAX_AGE, new MaxAgeEvaluator(),
        Criterion.LANGUAGE_LEVEL, new LanguageLevelEvaluator());

    public RuleEvaluator create(Criterion criterion) {
        RuleEvaluator e = evaluators.get(criterion);
        if (e == null) throw new IllegalArgumentException("Unsupported criterion: " + criterion);
        return e;
    }
}
```

**How the code respects the pattern.** The return type of `create` is the interface `RuleEvaluator`, so the
caller depends only on the abstraction. The mapping from criterion to class exists in exactly one place.
The evaluators have no state, so the factory creates each one once and returns the same instance
(a registry-based factory). An unknown criterion is rejected with a clear exception; the test
`everyCriterionHasAnEvaluator` checks that every value of the `Criterion` enum has an evaluator, so a new
criterion cannot be forgotten in the factory.

## Pattern 3: Facade — one entry point for recommendations

**Problem.** Producing recommendations needs several steps and several collaborators: check that the profile
is complete, build the `ProfileSnapshot`, load the published opportunities, run the eligibility checker on
each one, score the eligible ones, build the explanations and sort. If the controller coordinated this, the
presentation layer would contain business logic and depend on five classes (against the layered architecture).

**Why Facade.** A facade gives a simple interface to a subsystem. The controller calls one method and the
facade coordinates the subsystem.

**Classes.** `MatchingService` (facade); subsystem: `ProfileProvider`, `OpportunityProvider`,
`EligibilityChecker`, `FitScorer`; client: `RecommendationController`.

**Code (real excerpt).**

```java
/** Pattern 3 - Facade (Contract #4). */
@Service
public class MatchingService {
    private final EligibilityChecker checker;
    private final FitScorer scorer;
    private final ProfileProvider profiles;
    private final OpportunityProvider catalog;

    @Transactional(readOnly = true)
    public List<MatchResult> recommend(Long studentId) {
        List<String> missing = profiles.missingFields(studentId);
        if (!missing.isEmpty()) throw new IncompleteProfileException(missing);
        return recommend(profiles.snapshotOf(studentId), catalog.findPublished());
    }

    public List<MatchResult> recommend(ProfileSnapshot profile, List<Opportunity> opportunities) {
        List<MatchResult> results = new ArrayList<>();
        for (Opportunity opp : opportunities) {
            MatchResult r = evaluate(profile, opp);
            if (r.isEligible()) results.add(r);
        }
        results.sort(RANKING);
        return results;
    }

    MatchResult evaluate(ProfileSnapshot profile, Opportunity opp) {
        EligibilityResult eligibility = checker.check(profile, opp);
        if (!eligibility.isEligible())
            return new MatchResult(opp, false, 0.0, eligibility.results(), List.of());
        return new MatchResult(opp, true, scorer.score(profile, opp), eligibility.results(), scorer.explain(profile, opp));
    }
}

// The client only sees the facade:
List<MatchResult> results = matching.recommend(studentId);   // RecommendationController
```

**How the code respects the pattern.** `RecommendationController` depends on `MatchingService` only; it does not
know the checker, the scorer or the factory. The subsystem classes stay usable on their own (they are unit
tested without the facade) and do not know the facade exists. The facade depends on the *interfaces*
`ProfileProvider` and `OpportunityProvider` of the component diagram, not on the profile and catalog
implementations, so the matching engine never touches the database. The second `recommend` method takes the
data directly, which makes the whole engine testable without Spring and without a database
(`MatchingServiceTest`).

## Patterns designed but not coded (future work)

- **State** for the opportunity lifecycle (draft, published, withdrawn, expired): today a simple status enum with
  `publish()`, `withdraw()` and `expire()` is enough.
- **Observer** for deadline notifications (UC9): the wish list would notify subscribers when a deadline approaches.
- **Adapter** for the email sender (SMTP provider behind our own `Notifier` interface).
- Architectural patterns used: **Layered architecture** (controllers, services, repositories) and **Repository**
  (Spring Data interfaces hide the SQL).

**Deliberate decision.** The Score FG formula does *not* use Strategy: the formulas of all bac sections have the
same shape (weighted sum of grades), only the coefficients change, and the coefficients are data in the
`FormulaCoefficient` table (NFR-6). One calculator with data-driven coefficients is simpler than one class per
section, and the yearly update needs no new code.
