package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.Criterion;
import tn.hide.orientation.catalog.CutoffHistory;
import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.catalog.Operator;
import tn.hide.orientation.catalog.Opportunity;
import tn.hide.orientation.catalog.Program;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Pattern 1 - Strategy: this is the context. For every rule it asks the factory for the matching
 * {@link RuleEvaluator} and never knows the concrete classes. Pure logic: no database access.
 *
 * FR-5.1: an opportunity is eligible when every mandatory rule passes; optional rules are only reported.
 * FR-3.3: a bachelor program with a cut-off history and no explicit MIN_SCORE_FG rule gets an implicit
 * rule "Score FG >= last admitted score of the latest year".
 */
@Component
public class EligibilityChecker {
    private final EvaluatorFactory factory;

    public EligibilityChecker(EvaluatorFactory factory) { this.factory = factory; }

    public EligibilityResult check(ProfileSnapshot profile, Opportunity opp) {
        List<RuleResult> results = new ArrayList<>();
        boolean eligible = true;
        for (EligibilityRule rule : rulesOf(opp)) {
            RuleResult r = evaluate(profile, rule);
            results.add(r);
            if (rule.isMandatory() && !r.isPassed()) eligible = false;
        }
        return new EligibilityResult(eligible, results);
    }

    private RuleResult evaluate(ProfileSnapshot profile, EligibilityRule rule) {
        try {
            return factory.create(rule.getCriterion()).evaluate(profile, rule).withMandatory(rule.isMandatory());
        } catch (RuntimeException e) {
            // A malformed rule must not break the whole recommendation page: it is reported as not met.
            return new RuleResult(false, rule.getCriterion(),
                "Regle mal definie (" + rule.getCriterion() + " = " + rule.getValue() + ")", rule.isMandatory());
        }
    }

    /** Stored rules plus the implicit cut-off rule of FR-3.3. */
    static List<EligibilityRule> rulesOf(Opportunity opp) {
        List<EligibilityRule> rules = new ArrayList<>(opp.getRules());
        boolean hasScoreRule = rules.stream().anyMatch(r -> r.getCriterion() == Criterion.MIN_SCORE_FG);
        if (!hasScoreRule) latestCutoff(opp).ifPresent(c -> rules.add(
            new EligibilityRule(Criterion.MIN_SCORE_FG, Operator.GTE, c.getLastAdmittedScore().toPlainString(), true)));
        return rules;
    }

    /** Most recent cut-off of a program (null-safe; empty for trainings and scholarships). */
    static Optional<CutoffHistory> latestCutoff(Opportunity opp) {
        if (!(opp instanceof Program p) || p.getCutoffs() == null) return Optional.empty();
        return p.getCutoffs().stream()
            .filter(c -> c.getLastAdmittedScore() != null)
            .max(Comparator.comparingInt(CutoffHistory::getYear));
    }
}
