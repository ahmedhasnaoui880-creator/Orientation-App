package tn.hide.orientation.matching;

import static org.junit.jupiter.api.Assertions.*;
import static tn.hide.orientation.matching.Fixtures.*;

import tn.hide.orientation.catalog.*;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FitScorerTest {
    private final FitScorer scorer = new FitScorer();

    @Test void perfectFitIsOne() {
        // field in title (0.5), same level (0.3), Score FG 20+ points over the cut-off (0.2)
        var p = program("Licence en Informatique", "ISI Ariana", 2025, "140.00");
        assertEquals(1.0, scorer.score(mathStudent(), p), 1e-9);
    }

    @Test void neutralPartsWhenNothingToCompare() {
        var p = student("12", null, Set.of(), "MATH", Set.of(), 19, Map.of(), null);
        // no interests (0.5*0.5) + no target level (0.3*0.5) + no threshold (0.2*0.5)
        assertEquals(0.5, scorer.score(p, scholarship("S", Level.MASTER)), 1e-9);
    }

    @Test void wrongFieldAndLevelLowerTheScore() {
        var o = scholarship("Bourse en medecine", Level.MASTER);
        // field 0, level 0, margin neutral 0.5 -> 0.1
        assertEquals(0.1, scorer.score(mathStudent(), o), 1e-9);
    }

    @Test void marginGrowsWithTheAverageOverTheMinimum() {
        var low = scholarship("Bourse Informatique", Level.BACHELOR, rule(Criterion.MIN_AVERAGE, "15.5"));
        var high = scholarship("Bourse Informatique", Level.BACHELOR, rule(Criterion.MIN_AVERAGE, "12"));
        assertTrue(scorer.score(mathStudent(), high) > scorer.score(mathStudent(), low));
        assertEquals(0.8, scorer.score(mathStudent(), low), 1e-9);   // margin 0 -> 0.5 + 0.3
    }

    @Test void scoreIsAlwaysBetweenZeroAndOne() {
        var p = program("Licence", "x", 2025, "300.00");   // student far below: margin clamped to 0
        double s = scorer.score(mathStudent(), p);
        assertTrue(s >= 0 && s <= 1);
    }

    @Test void explainGivesReadableReasons() {
        var p = program("Licence en Informatique", "ISI", 2025, "150.00");
        var reasons = scorer.explain(mathStudent(), p);
        assertTrue(reasons.stream().anyMatch(r -> r.contains("Informatique")));
        assertTrue(reasons.stream().anyMatch(r -> r.contains("+10.00")));
    }

    @Test void weightsMustSumToOne() {
        assertThrows(IllegalArgumentException.class, () -> new ScoringWeights(0.5, 0.5, 0.5));
    }

    @Test void interestMatchesWholeWordsOnly() {
        var p = Fixtures.student("12", null, java.util.Set.of(), "MATH", java.util.Set.of("IA"), 19, java.util.Map.of(), Level.TRAINING);
        var social = scholarship("Community manager reseaux sociaux", Level.TRAINING);
        var ai = scholarship("PFE IA generative", Level.TRAINING);
        assertTrue(scorer.score(p, ai) > scorer.score(p, social));
    }
}
