package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.Opportunity;
import java.util.ArrayList;
import java.util.List;

/**
 * One opportunity evaluated for one student (FR-5.3, NFR-8).
 * Composed of the {@link RuleResult}s (why it is eligible or not) and the fit reasons (why it is ranked here).
 */
public record MatchResult(Opportunity opportunity, boolean eligible, double fitScore,
                          List<RuleResult> ruleResults, List<String> fitReasons) {

    public MatchResult {
        ruleResults = List.copyOf(ruleResults);
        fitReasons = List.copyOf(fitReasons);
    }

    public Opportunity getOpportunity() { return opportunity; }
    public boolean isEligible() { return eligible; }
    public double getFitScore() { return fitScore; }
    /** Fit score as a percentage, for the page. */
    public int getFitPercent() { return (int) Math.round(fitScore * 100); }
    public List<RuleResult> getRuleResults() { return ruleResults; }
    public List<String> getFitReasons() { return fitReasons; }
    /** Mandatory rules that are not met (empty for an eligible result). */
    public List<RuleResult> getBlocking() { return ruleResults.stream().filter(r -> r.isMandatory() && !r.isPassed()).toList(); }

    /** All reasons as text: rule messages first, then fit reasons. */
    public List<String> getReasons() {
        List<String> all = new ArrayList<>();
        ruleResults.forEach(r -> all.add(r.message()));
        all.addAll(fitReasons);
        return all;
    }
}
