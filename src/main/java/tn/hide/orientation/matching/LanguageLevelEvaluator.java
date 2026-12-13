package tn.hide.orientation.matching;

import tn.hide.orientation.catalog.EligibilityRule;
import tn.hide.orientation.profiles.ProfileSnapshot;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Concrete strategy for Criterion.LANGUAGE_LEVEL. Rule value = "LANG:LEVEL", e.g. "EN:B2" (CEFR levels A1..C2).
 * The profile stores languages by name ("Anglais=C1"), so names are mapped to ISO codes before comparing.
 */
public class LanguageLevelEvaluator implements RuleEvaluator {
    static final List<String> ORDER = List.of("A1", "A2", "B1", "B2", "C1", "C2");

    private static final Map<String, String> NAMES = Map.ofEntries(
        Map.entry("en", "EN"), Map.entry("anglais", "EN"), Map.entry("english", "EN"),
        Map.entry("fr", "FR"), Map.entry("francais", "FR"), Map.entry("french", "FR"),
        Map.entry("ar", "AR"), Map.entry("arabe", "AR"), Map.entry("arabic", "AR"),
        Map.entry("de", "DE"), Map.entry("allemand", "DE"), Map.entry("german", "DE"),
        Map.entry("es", "ES"), Map.entry("espagnol", "ES"), Map.entry("spanish", "ES"),
        Map.entry("it", "IT"), Map.entry("italien", "IT"), Map.entry("italian", "IT"),
        Map.entry("tr", "TR"), Map.entry("turc", "TR"), Map.entry("turkish", "TR"),
        Map.entry("zh", "ZH"), Map.entry("chinois", "ZH"), Map.entry("chinese", "ZH"));

    /** "Anglais", "english", "EN" -> "EN". Unknown names are returned upper-cased. */
    static String code(String language) {
        String n = RuleSupport.normalize(language);
        return NAMES.getOrDefault(n, n.toUpperCase(Locale.ROOT));
    }

    @Override
    public RuleResult evaluate(ProfileSnapshot profile, EligibilityRule rule) {
        String[] p = rule.getValue().trim().split(":");
        String lang = code(p[0]);
        String required = p[1].trim().toUpperCase(Locale.ROOT);
        String have = null;
        if (profile.languages() != null) {
            for (Map.Entry<String, String> e : profile.languages().entrySet()) {
                if (code(e.getKey()).equals(lang)) { have = e.getValue() == null ? null : e.getValue().trim().toUpperCase(Locale.ROOT); break; }
            }
        }
        boolean ok = have != null && ORDER.contains(have) && ORDER.indexOf(have) >= ORDER.indexOf(required);
        String message = have == null
            ? "Langue " + lang + " niveau " + required + " requis (langue absente de votre profil)"
            : "Langue " + lang + " : votre niveau " + have + " (requis " + required + ")";
        return new RuleResult(ok, rule.getCriterion(), message + RuleSupport.mandatoryTag(rule));
    }
}
