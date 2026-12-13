package tn.hide.orientation.matching;

import static org.junit.jupiter.api.Assertions.*;
import static tn.hide.orientation.matching.Fixtures.*;

import tn.hide.orientation.catalog.*;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Rule operator boundary cases (report section 10, NFR-1/NFR-8). One block per concrete strategy. */
class RuleEvaluatorsTest {
    private final EvaluatorFactory factory = new EvaluatorFactory();

    private RuleResult eval(ProfileSnapshot p, EligibilityRule r) { return factory.create(r.getCriterion()).evaluate(p, r); }

    @ParameterizedTest(name = "average {0} vs min {1} -> {2}")
    @CsvSource({"14.00,14,true", "13.99,14,false", "14.01,14,true", "20,20,true", "0,0,true"})
    void minAverageBoundaries(String avg, String min, boolean expected) {
        var p = student(avg, null, Set.of(), "MATH", Set.of(), 19, Map.of(), Level.BACHELOR);
        RuleResult r = eval(p, rule(Criterion.MIN_AVERAGE, min));
        assertEquals(expected, r.isPassed());
        assertTrue(r.message().contains(avg));
    }

    @Test void minAverageMissingFailsWithMessage() {
        var p = student(null, null, Set.of(), null, Set.of(), 19, Map.of(), null);
        RuleResult r = eval(p, rule(Criterion.MIN_AVERAGE, "12"));
        assertFalse(r.isPassed());
        assertTrue(r.message().contains("non renseignee"));
    }

    @ParameterizedTest(name = "Score FG {0} vs min {1} -> {2}")
    @CsvSource({"150.25,150.25,true", "150.24,150.25,false", "180,150.25,true"})
    void minScoreFgBoundaries(String fg, String min, boolean expected) {
        var p = student("12", fg, Set.of(), "MATH", Set.of(), 19, Map.of(), Level.BACHELOR);
        assertEquals(expected, eval(p, rule(Criterion.MIN_SCORE_FG, min)).isPassed());
    }

    @Test void minScoreFgWithoutGradesFails() {
        var p = student("12", null, Set.of(), "MATH", Set.of(), 19, Map.of(), Level.BACHELOR);
        RuleResult r = eval(p, rule(Criterion.MIN_SCORE_FG, "100"));
        assertFalse(r.isPassed());
        assertTrue(r.message().contains("Score FG non calcule"));
    }

    @ParameterizedTest(name = "age {0} vs max {1} -> {2}")
    @CsvSource({"20,20,true", "21,20,false", "17,20,true"})
    void maxAgeBoundaries(int age, String max, boolean expected) {
        var p = student("12", null, Set.of(), "MATH", Set.of(), age, Map.of(), Level.BACHELOR);
        assertEquals(expected, eval(p, rule(Criterion.MAX_AGE, max)).isPassed());
    }

    @Test void maxAgeWithoutBirthDateFails() {
        var p = student("12", null, Set.of(), "MATH", Set.of(), null, Map.of(), Level.BACHELOR);
        assertFalse(eval(p, rule(Criterion.MAX_AGE, "25")).isPassed());
    }

    @Test void acceptedDegreeMatchesBacSectionOrDegreeIgnoringCaseAndAccents() {
        var math = student("12", null, Set.of(), "MATH", Set.of(), 19, Map.of(), Level.BACHELOR);
        assertTrue(eval(math, rule(Criterion.ACCEPTED_DEGREE, "info, math")).isPassed());
        assertFalse(eval(math, rule(Criterion.ACCEPTED_DEGREE, "LET,ECO")).isPassed());
        var graduate = student("12", null, Set.of("Licence en Génie logiciel"), "INFO", Set.of(), 23, Map.of(), Level.MASTER);
        assertTrue(eval(graduate, rule(Criterion.ACCEPTED_DEGREE, "Licence en genie logiciel")).isPassed());
    }

    @Test void fieldIgnoresCaseAndAccents() {
        var p = student("12", null, Set.of(), "ECO", Set.of("Économie"), 19, Map.of(), Level.BACHELOR);
        assertTrue(eval(p, rule(Criterion.FIELD, "economie")).isPassed());
        assertFalse(eval(p, rule(Criterion.FIELD, "Medecine")).isPassed());
    }

    @ParameterizedTest(name = "{0}={1} vs {2} -> {3}")
    @CsvSource({"Anglais,B2,EN:B2,true", "Anglais,B1,EN:B2,false", "english,C2,EN:B2,true", "EN,b2,EN:B2,true",
                "Français,C1,FR:B2,true", "Allemand,A2,EN:A1,false"})
    void languageLevelMapsNamesToCodes(String lang, String level, String rule, boolean expected) {
        var p = student("12", null, Set.of(), "MATH", Set.of(), 19, Map.of(lang, level), Level.BACHELOR);
        assertEquals(expected, eval(p, rule(Criterion.LANGUAGE_LEVEL, rule)).isPassed());
    }

    @Test void everyCriterionHasAnEvaluator() {
        for (Criterion c : Criterion.values()) assertNotNull(factory.create(c));
    }

    @Test void unknownCriterionIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> factory.create(null));
    }

    @Test void factoryReturnsTheRightStrategy() {
        assertInstanceOf(MinAverageEvaluator.class, factory.create(Criterion.MIN_AVERAGE));
        assertInstanceOf(MinScoreFGEvaluator.class, factory.create(Criterion.MIN_SCORE_FG));
        assertInstanceOf(LanguageLevelEvaluator.class, factory.create(Criterion.LANGUAGE_LEVEL));
    }

    @Test void operatorLteIsHonoured() {
        var p = student("12", null, Set.of(), "MATH", Set.of(), 19, Map.of(), Level.BACHELOR);
        var r = new EligibilityRule(Criterion.MIN_AVERAGE, Operator.LTE, "11", true);
        assertFalse(eval(p, r).isPassed());
    }
}
