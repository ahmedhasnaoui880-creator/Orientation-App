package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.Criterion;
import tn.hide.orientation.catalog.CutoffHistory;
import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.catalog.Opportunity;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Fit score in [0, 1] for opportunities that are already eligible (FR-5.2), with the reasons (FR-5.3).
 * score = w.field * field + w.level * level + w.margin * margin, each part in [0, 1].
 * A part that cannot be judged (no interests, no target level, no threshold) counts 0.5 (neutral).
 * Pure logic: no database access.
 */
@Component
public class FitScorer {
    static final double NEUTRAL = 0.5;
    /** Score FG points above the threshold that give a full margin. */
    static final double FG_FULL_MARGIN = 20.0;
    /** Average points (out of 20) above the threshold that give a full margin. */
    static final double AVG_FULL_MARGIN = 4.0;

    private final ScoringWeights w;

    public FitScorer() { this(ScoringWeights.defaults()); }
    public FitScorer(ScoringWeights weights) { this.w = weights; }

    public double score(ProfileSnapshot p, Opportunity o) { return compute(p, o).value(); }

    /** Human-readable reasons behind the fit score. */
    public List<String> explain(ProfileSnapshot p, Opportunity o) { return compute(p, o).reasons(); }

    record Fit(double value, List<String> reasons) {}

    Fit compute(ProfileSnapshot p, Opportunity o) {
        List<String> reasons = new ArrayList<>();
        double field = fieldPart(p, o, reasons);
        double level = levelPart(p, o, reasons);
        double margin = marginPart(p, o, reasons);
        double value = w.fieldMatch() * field + w.levelMatch() * level + w.marginOverCutoff() * margin;
        return new Fit(Math.round(value * 1000) / 1000.0, List.copyOf(reasons));
    }

    private double fieldPart(ProfileSnapshot p, Opportunity o, List<String> reasons) {
        if (p.fields() == null || p.fields().isEmpty()) {
            reasons.add("Ajoutez vos domaines d'interet au profil pour un meilleur classement");
            return NEUTRAL;
        }
        StringBuilder text = new StringBuilder(RuleSupport.normalize(o.getTitle())).append(' ')
            .append(RuleSupport.normalize(o.getDescription()));
        for (EligibilityRule r : o.getRules())
            if (r.getCriterion() == Criterion.FIELD) text.append(' ').append(RuleSupport.normalize(r.getValue()));
        for (String f : p.fields()) {
            String n = RuleSupport.normalize(f);
            // whole words only: the interest "IA" must not match inside "social" or "commercial"
            if (!n.isEmpty() && Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(n) + "(?![\\p{L}\\p{N}])").matcher(text).find()) {
                reasons.add("Correspond a votre domaine d'interet : " + f);
                return 1.0;
            }
        }
        reasons.add("Hors de vos domaines d'interet");
        return 0.0;
    }

    private double levelPart(ProfileSnapshot p, Opportunity o, List<String> reasons) {
        if (p.targetLevel() == null || o.getLevel() == null) return NEUTRAL;
        if (p.targetLevel() == o.getLevel()) {
            reasons.add("Niveau vise atteint : " + o.getLevel());
            return 1.0;
        }
        reasons.add("Niveau " + o.getLevel() + " (vous visez " + p.targetLevel() + ")");
        return 0.0;
    }

    /** Margin over the strongest threshold we know: past cut-off, then MIN_SCORE_FG rule, then MIN_AVERAGE rule. */
    private double marginPart(ProfileSnapshot p, Opportunity o, List<String> reasons) {
        Optional<CutoffHistory> cutoff = EligibilityChecker.latestCutoff(o);
        if (p.getScoreFG() != null && cutoff.isPresent()) {
            BigDecimal c = cutoff.get().getLastAdmittedScore();
            double diff = p.getScoreFG().subtract(c).doubleValue();
            reasons.add(String.format(Locale.ROOT, "Score FG %s pour un dernier admis a %s (%d) : marge %+.2f",
                p.getScoreFG(), c, cutoff.get().getYear(), diff));
            return clamp(diff / FG_FULL_MARGIN);
        }
        Optional<BigDecimal> minFg = threshold(o, Criterion.MIN_SCORE_FG);
        if (p.getScoreFG() != null && minFg.isPresent()) {
            double diff = p.getScoreFG().subtract(minFg.get()).doubleValue();
            reasons.add(String.format(Locale.ROOT, "Marge de %+.2f points sur le Score FG minimal", diff));
            return clamp(diff / FG_FULL_MARGIN);
        }
        Optional<BigDecimal> minAvg = threshold(o, Criterion.MIN_AVERAGE);
        if (p.getAverage() != null && minAvg.isPresent()) {
            double diff = p.getAverage().subtract(minAvg.get()).doubleValue();
            reasons.add(String.format(Locale.ROOT, "Marge de %+.2f points sur la moyenne minimale", diff));
            return clamp(diff / AVG_FULL_MARGIN);
        }
        return NEUTRAL;
    }

    private static Optional<BigDecimal> threshold(Opportunity o, Criterion c) {
        return o.getRules().stream().filter(r -> r.getCriterion() == c)
            .map(r -> { try { return new BigDecimal(r.getValue().trim()); } catch (RuntimeException e) { return null; } })
            .filter(v -> v != null).max(BigDecimal::compareTo);
    }

    private static double clamp(double v) { return Math.max(0.0, Math.min(1.0, v)); }
}
