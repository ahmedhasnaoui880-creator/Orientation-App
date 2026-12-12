package tn.hide.orientation.matching;

/**
 * Weights of the fit score (FR-5.2). They sum to 1 so the fit score stays in [0, 1].
 * <ul>
 *   <li>fieldMatch (0.5): the opportunity is in one of the student's preferred fields; the main wish of a student.</li>
 *   <li>levelMatch (0.3): the opportunity has the level the student targets (licence, master, ...).</li>
 *   <li>marginOverCutoff (0.2): how far the student is above the threshold (cut-off, Score FG or average);
 *       a bigger margin means a safer admission.</li>
 * </ul>
 */
public record ScoringWeights(double fieldMatch, double levelMatch, double marginOverCutoff) {
    public ScoringWeights {
        if (fieldMatch < 0 || levelMatch < 0 || marginOverCutoff < 0)
            throw new IllegalArgumentException("Weights must be positive");
        if (Math.abs(fieldMatch + levelMatch + marginOverCutoff - 1.0) > 1e-9)
            throw new IllegalArgumentException("Weights must sum to 1");
    }
    public static ScoringWeights defaults() { return new ScoringWeights(0.5, 0.3, 0.2); }
}
