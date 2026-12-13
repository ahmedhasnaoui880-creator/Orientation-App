package tn.hide.orientation.matching;

import static org.junit.jupiter.api.Assertions.*;
import static tn.hide.orientation.matching.Fixtures.*;

import tn.hide.orientation.catalog.*;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EligibilityCheckerTest {
    private final EligibilityChecker checker = new EligibilityChecker(new EvaluatorFactory());

    @Test void allMandatoryRulesPassedMeansEligible() {
        var o = scholarship("S", Level.BACHELOR, rule(Criterion.MIN_AVERAGE, "14"), rule(Criterion.MAX_AGE, "20"));
        EligibilityResult r = checker.check(mathStudent(), o);
        assertTrue(r.isEligible());
        assertEquals(2, r.results().size());
        assertTrue(r.getBlocking().isEmpty());
    }

    @Test void oneMandatoryFailureExcludes() {
        var o = scholarship("S", Level.BACHELOR, rule(Criterion.MIN_AVERAGE, "14"), rule(Criterion.MAX_AGE, "18"));
        EligibilityResult r = checker.check(mathStudent(), o);
        assertFalse(r.isEligible());
        assertEquals(Criterion.MAX_AGE, r.getBlocking().get(0).criterion());
    }

    @Test void optionalFailureIsReportedButDoesNotExclude() {
        var o = scholarship("S", Level.BACHELOR, rule(Criterion.MIN_AVERAGE, "14"), optional(Criterion.LANGUAGE_LEVEL, "EN:C1"));
        EligibilityResult r = checker.check(mathStudent(), o);
        assertTrue(r.isEligible());
        RuleResult lang = r.results().get(1);
        assertFalse(lang.isPassed());
        assertFalse(lang.isMandatory());
    }

    @Test void noRulesMeansOpenToEveryone() {
        assertTrue(checker.check(mathStudent(), scholarship("S", Level.TRAINING)).isEligible());
    }

    @Test void programUsesLatestCutoffAsImplicitScoreRule() {   // FR-3.3
        var p = program("Licence informatique", "ISI", 2024, "170.00", 2025, "155.00");
        EligibilityResult r = checker.check(mathStudent(), p);         // Score FG 160 >= 155 (2025)
        assertTrue(r.isEligible());
        assertEquals(Criterion.MIN_SCORE_FG, r.results().get(0).criterion());

        var strict = program("Medecine", "FMT", 2025, "190.00");
        assertFalse(checker.check(mathStudent(), strict).isEligible());
    }

    @Test void explicitScoreRuleReplacesTheImplicitCutoffRule() {
        var p = program("Licence", "x", 2025, "190.00");
        p.addRule(rule(Criterion.MIN_SCORE_FG, "150"));
        EligibilityResult r = checker.check(mathStudent(), p);
        assertTrue(r.isEligible());
        assertEquals(1, r.results().size());
    }

    @Test void malformedRuleIsReportedNotThrown() {
        var o = scholarship("S", Level.BACHELOR, rule(Criterion.MIN_AVERAGE, "douze"));
        EligibilityResult r = checker.check(mathStudent(), o);
        assertFalse(r.isEligible());
        assertTrue(r.results().get(0).message().contains("mal definie"));
    }

    @Test void studentWithoutLanguagesFailsLanguageRule() {
        var p = student("15", "150", Set.of(), "MATH", Set.of(), 19, Map.of(), Level.BACHELOR);
        var o = scholarship("S", Level.BACHELOR, rule(Criterion.LANGUAGE_LEVEL, "EN:B1"));
        assertFalse(checker.check(p, o).isEligible());
    }
}
