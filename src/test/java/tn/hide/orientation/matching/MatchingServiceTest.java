package tn.hide.orientation.matching;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static tn.hide.orientation.matching.Fixtures.*;

import tn.hide.orientation.catalog.*;
import tn.hide.orientation.profiles.ProfileProvider;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;

/** Facade tests: hard filter, ranking, alt flow "profile incomplete" (SD3). */
class MatchingServiceTest {
    private final ProfileProvider profiles = mock(ProfileProvider.class);
    private final OpportunityProvider catalog = mock(OpportunityProvider.class);
    private final MatchingService service = new MatchingService(
        new EligibilityChecker(new EvaluatorFactory()), new FitScorer(), profiles, catalog);

    private ProfileSnapshot profile(String avg) {
        return new ProfileSnapshot(new BigDecimal(avg), null, Set.of(), "TEST", Set.of(), 20, Map.of(), Level.BACHELOR);
    }
    private Opportunity scholarship(String minAvg) {
        Opportunity o = new Scholarship("S", "d", Level.BACHELOR, "Tunis", null, null, null);
        o.addRule(new EligibilityRule(Criterion.MIN_AVERAGE, Operator.GTE, minAvg, true));
        return o;
    }

    @Test void averageExactlyAtThresholdIsEligible() {
        assertEquals(1, service.recommend(profile("14.00"), List.of(scholarship("14.00"))).size());
    }
    @Test void averageJustBelowThresholdIsExcluded() {
        assertTrue(service.recommend(profile("13.99"), List.of(scholarship("14.00"))).isEmpty());
    }
    @Test void unsupportedCriterionIsRejectedByFactory() {
        assertThrows(IllegalArgumentException.class, () -> new EvaluatorFactory().create(null));
    }

    @Test void resultsAreRankedByFitScoreWithReasons() {
        var info = Fixtures.program("Licence en Informatique", "ISI", 2025, "140.00");          // fit 1.0
        var other = Fixtures.scholarship("Bourse Lettres", Level.BACHELOR, rule(Criterion.MIN_AVERAGE, "15.5")); // fit 0.3
        var excluded = Fixtures.scholarship("Bourse Excellence", Level.BACHELOR, rule(Criterion.MIN_AVERAGE, "18"));
        List<MatchResult> r = service.recommend(mathStudent(), List.of(other, excluded, info));
        assertEquals(2, r.size());
        assertSame(info, r.get(0).opportunity());
        assertTrue(r.get(0).getFitScore() >= r.get(1).getFitScore());
        assertFalse(r.get(1).getReasons().isEmpty());
        assertTrue(r.stream().allMatch(MatchResult::isEligible));
    }

    @Test void incompleteProfileRaisesMissingFields() {
        when(profiles.missingFields(7L)).thenReturn(List.of("dateOfBirth", "bacSection"));
        var e = assertThrows(MatchingService.IncompleteProfileException.class, () -> service.recommend(7L));
        assertEquals(List.of("dateOfBirth", "bacSection"), e.getMissing());
        verifyNoInteractions(catalog);
    }

    @Test void completeProfileUsesSnapshotAndPublishedCatalog() {
        when(profiles.missingFields(7L)).thenReturn(List.of());
        when(profiles.snapshotOf(7L)).thenReturn(mathStudent());
        when(catalog.findPublished()).thenReturn(List.of(scholarship("14"), scholarship("19")));
        assertEquals(1, service.recommend(7L).size());
    }

    @Test void explainReturnsBlockingRulesForIneligibleOpportunity() {
        Opportunity o = spy(scholarship("19"));
        when(o.getId()).thenReturn(42L);
        when(catalog.findPublished()).thenReturn(List.of(o));
        when(profiles.snapshotOf(7L)).thenReturn(mathStudent());
        MatchResult m = service.explain(7L, 42L);
        assertFalse(m.isEligible());
        assertEquals(1, m.getBlocking().size());
        assertThrows(NoSuchElementException.class, () -> service.explain(7L, 99L));
    }

    @Test void recommendationsUnderThreeSecondsForALargeCatalog() {   // NFR-2
        List<Opportunity> many = new ArrayList<>();
        for (int i = 0; i < 5000; i++) many.add(scholarship(String.valueOf(i % 20)));
        long start = System.nanoTime();
        service.recommend(mathStudent(), many);
        assertTrue((System.nanoTime() - start) / 1_000_000 < 3000);
    }
}
