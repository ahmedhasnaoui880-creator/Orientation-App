package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.*;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/** Fake data for the engine tests: no database, no Spring (M6 works against the contracts). */
final class Fixtures {
    private Fixtures() {}

    static ProfileSnapshot student(String avg, String fg, Set<String> degrees, String section, Set<String> fields,
                                   Integer age, Map<String, String> languages, Level target) {
        return new ProfileSnapshot(avg == null ? null : new BigDecimal(avg), fg == null ? null : new BigDecimal(fg),
            degrees, section, fields, age, languages, target);
    }

    /** A complete, typical bachelor applicant from the MATH section. */
    static ProfileSnapshot mathStudent() {
        return student("15.50", "160.00", Set.of(), "MATH", Set.of("Informatique"), 19,
            Map.of("Anglais", "B2", "Francais", "C1"), Level.BACHELOR);
    }

    static EligibilityRule rule(Criterion c, String value) {
        return new EligibilityRule(c, CatalogService.defaultOperator(c), value, true);
    }

    static EligibilityRule optional(Criterion c, String value) {
        return new EligibilityRule(c, CatalogService.defaultOperator(c), value, false);
    }

    static Scholarship scholarship(String title, Level level, EligibilityRule... rules) {
        Scholarship s = new Scholarship(title, "Bourse", level, "Tunis", null, null, null);
        for (EligibilityRule r : rules) s.addRule(r);
        return s;
    }

    static Program program(String title, String description, Object... cutoffsYearScore) {
        Program p = new Program(title, description, Level.BACHELOR, "Tunis", null, null, null);
        for (int i = 0; i < cutoffsYearScore.length; i += 2)
            p.getCutoffs().add(new CutoffHistory((Integer) cutoffsYearScore[i], new BigDecimal((String) cutoffsYearScore[i + 1])));
        return p;
    }
}
