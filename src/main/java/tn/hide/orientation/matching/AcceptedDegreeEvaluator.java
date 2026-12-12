package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.util.List;
import java.util.stream.Stream;

/**
 * Concrete strategy for Criterion.ACCEPTED_DEGREE.
 * Rule value = comma-separated accepted degrees or bac section codes (e.g. "INFO,MATH" or "Licence informatique").
 * Comparison ignores case and accents.
 */
public class AcceptedDegreeEvaluator implements RuleEvaluator {
    @Override
    public RuleResult evaluate(ProfileSnapshot profile, EligibilityRule rule) {
        List<String> accepted = RuleSupport.splitNormalized(rule.getValue());
        List<String> held = Stream.concat(
                profile.degrees() == null ? Stream.empty() : profile.degrees().stream(),
                Stream.ofNullable(profile.bacSectionCode()))
            .toList();
        String match = held.stream().filter(h -> accepted.contains(RuleSupport.normalize(h))).findFirst().orElse(null);
        String message = match != null
            ? "Diplome ou section accepte : " + match + " (acceptes : " + rule.getValue() + ")"
            : "Aucun diplome ou section accepte (acceptes : " + rule.getValue() + ")";
        return new RuleResult(match != null, rule.getCriterion(), message + RuleSupport.mandatoryTag(rule));
    }
}
