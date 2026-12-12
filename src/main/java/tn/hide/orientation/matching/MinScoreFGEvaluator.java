package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.math.BigDecimal;

/** Concrete strategy for Criterion.MIN_SCORE_FG (FR-3.3): Score FG compared with the rule value or a past cut-off. */
public class MinScoreFGEvaluator implements RuleEvaluator {
    @Override
    public RuleResult evaluate(ProfileSnapshot profile, EligibilityRule rule) {
        BigDecimal required = new BigDecimal(rule.getValue().trim());
        String op = RuleSupport.symbol(rule.getOperator());
        if (profile.getScoreFG() == null) {
            return RuleResult.fail(rule.getCriterion(),
                "Score FG non calcule : saisissez vos notes du bac (requis " + op + " " + required + ")");
        }
        boolean ok = RuleSupport.compare(profile.getScoreFG(), rule.getOperator(), required);
        return new RuleResult(ok, rule.getCriterion(),
            "Score FG " + profile.getScoreFG() + " (requis " + op + " " + required + ")" + RuleSupport.mandatoryTag(rule));
    }
}
