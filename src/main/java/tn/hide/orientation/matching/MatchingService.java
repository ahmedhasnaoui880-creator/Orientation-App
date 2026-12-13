package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.Opportunity;
import tn.hide.orientation.catalog.OpportunityProvider;
import tn.hide.orientation.profiles.ProfileProvider;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pattern 3 - Facade (Contract #4). Controllers call one method; this class coordinates the profile
 * snapshot, the published catalog, the {@link EligibilityChecker}, the {@link FitScorer} and the sorting.
 * Sequence diagram SD3 "Get recommendations".
 */
@Service
public class MatchingService {
    /** Highest fit first; on a tie, the nearest deadline first, then the title. */
    static final Comparator<MatchResult> RANKING = Comparator
        .comparingDouble(MatchResult::getFitScore).reversed()
        .thenComparing(m -> m.opportunity().getDeadline(), Comparator.nullsLast(Comparator.<LocalDate>naturalOrder()))
        .thenComparing(m -> m.opportunity().getTitle(), Comparator.nullsLast(Comparator.<String>naturalOrder()));

    private final EligibilityChecker checker;
    private final FitScorer scorer;
    private final ProfileProvider profiles;
    private final OpportunityProvider catalog;

    public MatchingService(EligibilityChecker checker, FitScorer scorer, ProfileProvider profiles, OpportunityProvider catalog) {
        this.checker = checker; this.scorer = scorer; this.profiles = profiles; this.catalog = catalog;
    }

    /**
     * UC5 (FR-5.1 to FR-5.3). Alt flow: incomplete profile -> {@link IncompleteProfileException} with the missing fields.
     * The transaction keeps the lazy rules and cut-offs of the opportunities loadable while they are evaluated.
     */
    @Transactional(readOnly = true)
    public List<MatchResult> recommend(Long studentId) {
        List<String> missing = profiles.missingFields(studentId);
        if (!missing.isEmpty()) throw new IncompleteProfileException(missing);
        return recommend(profiles.snapshotOf(studentId), catalog.findPublished());
    }

    /** Engine entry point without any database access (used by the unit tests). */
    public List<MatchResult> recommend(ProfileSnapshot profile, List<Opportunity> opportunities) {
        List<MatchResult> results = new ArrayList<>();
        for (Opportunity opp : opportunities) {
            MatchResult r = evaluate(profile, opp);
            if (r.isEligible()) results.add(r);
        }
        results.sort(RANKING);
        return results;
    }

    /** UC7: full explanation of one published opportunity for the student, eligible or not. */
    @Transactional(readOnly = true)
    public MatchResult explain(Long studentId, Long opportunityId) {
        Opportunity opp = catalog.findPublished().stream()
            .filter(o -> o.getId() != null && o.getId().equals(opportunityId))
            .findFirst()
            .orElseThrow(() -> new NoSuchElementException("Opportunite introuvable : " + opportunityId));
        return evaluate(profiles.snapshotOf(studentId), opp);
    }

    /** Number of open opportunities the engine looked at (shown on the page next to the results). */
    @Transactional(readOnly = true)
    public int publishedCount() { return catalog.findPublished().size(); }

    MatchResult evaluate(ProfileSnapshot profile, Opportunity opp) {
        EligibilityResult eligibility = checker.check(profile, opp);
        if (!eligibility.isEligible())
            return new MatchResult(opp, false, 0.0, eligibility.results(), List.of());
        return new MatchResult(opp, true, scorer.score(profile, opp), eligibility.results(), scorer.explain(profile, opp));
    }

    public static class IncompleteProfileException extends RuntimeException {
        private final List<String> missing;
        public IncompleteProfileException(List<String> missing) { super("Incomplete profile: " + missing); this.missing = List.copyOf(missing); }
        public List<String> getMissing() { return missing; }
    }
}
