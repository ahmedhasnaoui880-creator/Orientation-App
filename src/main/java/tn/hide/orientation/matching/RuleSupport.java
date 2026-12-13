package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.catalog.Operator;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Small helpers shared by the concrete evaluators (Strategy pattern).
 * Pure functions: no state, no database access.
 */
final class RuleSupport {
    private RuleSupport() {}

    /** Compares a student value with the rule threshold using the rule operator (default GTE). */
    static boolean compare(BigDecimal actual, Operator op, BigDecimal required) {
        int c = actual.compareTo(required);
        return switch (op == null ? Operator.GTE : op) {
            case GTE -> c >= 0;
            case LTE -> c <= 0;
            case EQ, IN -> c == 0;
        };
    }

    /** Lower case, no accents, trimmed: "Économie " and "economie" are the same value. */
    static String normalize(String s) {
        if (s == null) return "";
        String n = Normalizer.normalize(s.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return n.toLowerCase(Locale.ROOT);
    }

    /** "INFO, MATH" -> ["info", "math"]. */
    static List<String> splitNormalized(String value) {
        return Arrays.stream(value.split(",")).map(RuleSupport::normalize).filter(s -> !s.isEmpty()).toList();
    }

    static String symbol(Operator op) {
        return switch (op == null ? Operator.GTE : op) {
            case GTE -> ">=";
            case LTE -> "<=";
            case EQ -> "=";
            case IN -> "dans";
        };
    }

    static String mandatoryTag(EligibilityRule rule) {
        return rule.isMandatory() ? "" : " (critere souhaite)";
    }
}
