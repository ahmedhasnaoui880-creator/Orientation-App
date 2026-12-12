package tn.hide.orientation.matching;

import java.util.List;

/** All rule results of one opportunity for one student. */
public record EligibilityResult(boolean eligible, List<RuleResult> results) {
    public boolean isEligible() { return eligible; }
    public List<String> getReasons() { return results.stream().map(RuleResult::message).toList(); }
    /** Mandatory rules that failed (empty when eligible). */
    public List<RuleResult> getBlocking() { return results.stream().filter(r -> r.isMandatory() && !r.isPassed()).toList(); }
}
