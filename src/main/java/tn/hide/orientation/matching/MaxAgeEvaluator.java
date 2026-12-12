package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.catalog.Operator;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.math.BigDecimal;

/** Concrete strategy for Criterion.MAX_AGE: age compared with the rule value (default operator LTE). */
public class MaxAgeEvaluator implements RuleEvaluator {
    @Override
    public RuleResult evaluate(ProfileSnapshot profile, EligibilityRule rule) {
        int max = Integer.parseInt(rule.getValue().trim());
        Operator op = rule.getOperator() == null ? Operator.LTE : rule.getOperator();
        if (profile.getAge() == null) {
            return RuleResult.fail(rule.getCriterion(), "Date de naissance non renseignee (age " + RuleSupport.symbol(op) + " " + max + ")");
        }
        boolean ok = RuleSupport.compare(BigDecimal.valueOf(profile.getAge()), op, BigDecimal.valueOf(max));
        return new RuleResult(ok, rule.getCriterion(),
            "Age " + profile.getAge() + " ans (requis " + RuleSupport.symbol(op) + " " + max + ")" + RuleSupport.mandatoryTag(rule));
    }
}
