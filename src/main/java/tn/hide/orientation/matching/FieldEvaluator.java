package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.profiles.ProfileSnapshot;

/** Concrete strategy for Criterion.FIELD: the field must be one of the student's preferred fields (case and accents ignored). */
public class FieldEvaluator implements RuleEvaluator {
    @Override
    public RuleResult evaluate(ProfileSnapshot profile, EligibilityRule rule) {
        String required = RuleSupport.normalize(rule.getValue());
        boolean ok = profile.fields() != null
            && profile.fields().stream().anyMatch(f -> RuleSupport.normalize(f).equals(required));
        String message = ok
            ? "Domaine " + rule.getValue() + " dans vos centres d'interet"
            : "Domaine requis : " + rule.getValue() + " (absent de vos centres d'interet)";
        return new RuleResult(ok, rule.getCriterion(), message + RuleSupport.mandatoryTag(rule));
    }
}
