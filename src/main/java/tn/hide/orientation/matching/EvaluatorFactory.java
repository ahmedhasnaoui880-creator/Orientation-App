package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.Criterion;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Pattern 2 - Factory: picks the evaluator for a criterion. */
@Component
public class EvaluatorFactory {
    private final Map<Criterion, RuleEvaluator> evaluators = Map.of(
        Criterion.MIN_AVERAGE, new MinAverageEvaluator(),
        Criterion.MIN_SCORE_FG, new MinScoreFGEvaluator(),
        Criterion.ACCEPTED_DEGREE, new AcceptedDegreeEvaluator(),
        Criterion.FIELD, new FieldEvaluator(),
        Criterion.MAX_AGE, new MaxAgeEvaluator(),
        Criterion.LANGUAGE_LEVEL, new LanguageLevelEvaluator());

    public RuleEvaluator create(Criterion criterion) {
        RuleEvaluator e = criterion == null ? null : evaluators.get(criterion);   // Map.of rejects null keys
        if (e == null) throw new IllegalArgumentException("Unsupported criterion: " + criterion);
        return e;
    }
}
