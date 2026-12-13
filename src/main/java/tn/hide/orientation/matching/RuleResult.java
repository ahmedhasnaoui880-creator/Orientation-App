package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.Criterion;

/** Outcome of one rule for one student (NFR-8: every decision carries a readable message). */
public record RuleResult(boolean passed, Criterion criterion, String message, boolean mandatory) {
    public RuleResult(boolean passed, Criterion criterion, String message) { this(passed, criterion, message, true); }

    static RuleResult fail(Criterion criterion, String message) { return new RuleResult(false, criterion, message); }

    /** Same result, tagged with the mandatory flag of the rule it came from. */
    RuleResult withMandatory(boolean m) { return new RuleResult(passed, criterion, message, m); }

    public boolean isPassed() { return passed; }
    public boolean isMandatory() { return mandatory; }
    public String getMessage() { return message; }
    public Criterion getCriterion() { return criterion; }
}
