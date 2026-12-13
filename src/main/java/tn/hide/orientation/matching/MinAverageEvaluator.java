package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.math.BigDecimal;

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
