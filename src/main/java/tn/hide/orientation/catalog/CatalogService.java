package tn.hide.orientation.catalog;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Catalog module (M5). Sequence diagrams: SD0 phases 3 and 5, SD4 (admin publishes).
 * Rule values must follow what the matching evaluators parse (see {@link #validateRule}).
 */
@Service
public class CatalogService implements OpportunityProvider {
    static final int RULE_SLOTS = 4;
    private static final Pattern LANGUAGE_RULE = Pattern.compile("^[A-Z]{2}:(A1|A2|B1|B2|C1|C2)$");

    private final OpportunityRepository repo;
    private final ProviderRepository providers;

    public CatalogService(OpportunityRepository repo, ProviderRepository providers) {
        this.repo = repo;
        this.providers = providers;
    }

    // ---------- student side (UC6, UC7) ----------

    @Override
    public List<Opportunity> findPublished() {
        return repo.findByStatus(OpportunityStatus.PUBLISHED).stream().filter(Opportunity::isOpen).toList();
    }

    /**
     * Keyword searches the title (as in SD0), ignoring case and accents ("turkiye" finds "Türkiye");
     * type, level and field then narrow the result. Open opportunities only.
     */
    @Transactional(readOnly = true)
    public List<Opportunity> search(OpportunityFilter f) {
        String needle = blank(f.keyword()) ? null : fold(f.keyword());
        return repo.findAll().stream()
                .filter(Opportunity::isOpen)
                .filter(o -> needle == null || fold(o.getTitle()).contains(needle))
                .filter(o -> blank(f.type()) || o.getType().equalsIgnoreCase(f.type().trim()))
                .filter(o -> f.level() == null || o.getLevel() == f.level())
                .filter(o -> blank(f.field()) || matchesField(o, f.field().trim()))
                .toList();
    }

    /** The field matches a FIELD rule, or appears in the title or description. */
    private static boolean matchesField(Opportunity o, String field) {
        boolean inRule = o.getRules().stream().anyMatch(r -> r.getCriterion() == Criterion.FIELD
                && r.getValue() != null && r.getValue().equalsIgnoreCase(field));
        String needle = field.toLowerCase(Locale.ROOT);
        return inRule || contains(o.getTitle(), needle) || contains(o.getDescription(), needle);
    }

    private static boolean contains(String text, String lowerNeedle) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }

    /** Loads rules and documents inside the transaction (open-in-view is off). */
    @Transactional(readOnly = true)
    public Optional<Opportunity> findDetails(Long id) {
        Optional<Opportunity> o = repo.findById(id);
        o.ifPresent(x -> { x.getRules().size(); x.getRequiredDocuments().size(); });
        return o;
    }

    // ---------- admin side (UC10) ----------

    @Transactional(readOnly = true)
    public List<Opportunity> findAllForAdmin() {
        return repo.findAll().stream().sorted(Comparator.comparing(Opportunity::getId).reversed()).toList();
    }

    /** Marks published opportunities whose deadline has passed as EXPIRED. Returns how many changed. */
    @Transactional
    public int expireOverdue() {
        int count = 0;
        for (Opportunity o : repo.findByStatus(OpportunityStatus.PUBLISHED)) {
            if (o.getDeadline() != null && o.getDeadline().isBefore(LocalDate.now())) {
                o.expire();
                repo.save(o);
                count++;
            }
        }
        return count;
    }

    @Transactional(readOnly = true)
    public OpportunityForm formFor(Long id) {
        Opportunity o = require(id);
        OpportunityForm f = new OpportunityForm();
        f.setType(o.getType());
        f.setTitle(o.getTitle());
        f.setDescription(o.getDescription());
        f.setLevel(o.getLevel());
        f.setLocation(o.getLocation());
        f.setDeadline(o.getDeadline());
        f.setLink(o.getLink());
        if (o.getProvider() != null) {
            f.setProviderName(o.getProvider().getName());
            f.setProviderType(o.getProvider().getType());
            f.setProviderCity(o.getProvider().getCity());
        }
        List<RuleForm> rules = new ArrayList<>();
        for (EligibilityRule r : o.getRules()) rules.add(new RuleForm(r.getCriterion(), r.getValue(), r.isMandatory()));
        while (rules.size() < RULE_SLOTS) rules.add(new RuleForm());
        f.setRules(rules);
        return f;
    }

    /** SD4: OpportunityFactory.create, rules validated, then saved as a draft or published. */
    @Transactional
    public Opportunity create(OpportunityForm f, boolean publishNow) {
        if (blank(f.getType())) throw new IllegalArgumentException("Le type est obligatoire");
        requireCommonFields(f);
        List<EligibilityRule> rules = buildRules(f);
        Provider provider = resolveProvider(f);
        Opportunity o = OpportunityFactory.create(f.getType().trim(), f.getTitle().trim(), clean(f.getDescription()),
                f.getLevel(), clean(f.getLocation()), f.getDeadline(), clean(f.getLink()), provider);
        rules.forEach(o::addRule);
        if (publishNow) {
            checkPublishable(o);
            o.publish();
        }
        return repo.save(o);
    }

    /** Edits an opportunity. Saving keeps its status; "publishNow" publishes it. */
    @Transactional
    public Opportunity update(Long id, OpportunityForm f, boolean publishNow) {
        Opportunity o = require(id);
        requireCommonFields(f);
        List<EligibilityRule> rules = buildRules(f);
        o.update(f.getTitle().trim(), clean(f.getDescription()), f.getLevel(), clean(f.getLocation()),
                f.getDeadline(), clean(f.getLink()), resolveProvider(f));
        o.replaceRules(rules);
        if (publishNow) {
            checkPublishable(o);
            o.publish();
        }
        return repo.save(o);
    }

    @Transactional
    public Opportunity publish(Opportunity o) {
        checkPublishable(o);
        o.publish();
        return repo.save(o);
    }

    @Transactional
    public Opportunity publishById(Long id) { return publish(require(id)); }

    @Transactional
    public Opportunity withdrawById(Long id) {
        Opportunity o = require(id);
        o.withdraw();
        return repo.save(o);
    }

    // ---------- rule validation (UC10, FR-8.x) ----------

    public void validateRules(Opportunity o) {
        o.getRules().forEach(this::validateRule);
    }

    /**
     * A bad value would crash an evaluator when recommendations are computed, so it is rejected here.
     * Formats follow the evaluators in tn.hide.orientation.matching.
     */
    public void validateRule(EligibilityRule r) {
        if (r.getCriterion() == null || r.getOperator() == null || r.getValue() == null || r.getValue().isBlank())
            throw new IllegalArgumentException("Regle invalide : critere, operateur et valeur sont obligatoires");
        String v = r.getValue().trim();
        switch (r.getCriterion()) {
            case MIN_AVERAGE -> requireDecimal(r, v, BigDecimal.ZERO, new BigDecimal("20"),
                    "un nombre entre 0 et 20, avec un point (ex. 14 ou 12.5)");
            case MIN_SCORE_FG -> requireDecimal(r, v, BigDecimal.ZERO, null,
                    "un nombre positif, avec un point (ex. 110.5)");
            case MAX_AGE -> requireInteger(r, v, 10, 100, "un age entier entre 10 et 100 (ex. 20)");
            case ACCEPTED_DEGREE -> {
                if (Arrays.stream(v.split(",", -1)).anyMatch(String::isBlank))
                    throw invalid(r, "une liste separee par des virgules, sans element vide (ex. INFO,MATH)");
            }
            case FIELD -> {
                if (v.contains(",")) throw invalid(r, "un seul domaine, sans virgule (ex. Informatique)");
            }
            case LANGUAGE_LEVEL -> {
                if (!LANGUAGE_RULE.matcher(v).matches())
                    throw invalid(r, "le format LANGUE:NIVEAU, niveaux A1 a C2 (ex. EN:B2)");
            }
        }
    }

    /** The evaluators ignore the operator; it is derived from the criterion so the admin cannot pick a wrong one. */
    public static Operator defaultOperator(Criterion c) {
        return switch (c) {
            case MIN_AVERAGE, MIN_SCORE_FG, LANGUAGE_LEVEL -> Operator.GTE;
            case MAX_AGE -> Operator.LTE;
            case ACCEPTED_DEGREE -> Operator.IN;
            case FIELD -> Operator.EQ;
        };
    }

    /** Human-readable rule line shown to students (UC7). */
    public static String describe(EligibilityRule r) {
        String v = r.getValue();
        String text = switch (r.getCriterion()) {
            case MIN_AVERAGE -> "Moyenne du bac minimale : " + v;
            case MIN_SCORE_FG -> "Score FG minimal : " + v;
            case ACCEPTED_DEGREE -> "Diplomes ou sections acceptes : " + v;
            case FIELD -> "Domaine : " + v;
            case MAX_AGE -> "Age maximum : " + v + " ans";
            case LANGUAGE_LEVEL -> {
                String[] p = v.split(":");
                yield p.length == 2 ? "Langue " + p[0] + ", niveau minimal " + p[1] : "Langue : " + v;
            }
        };
        return text + (r.isMandatory() ? " (obligatoire)" : " (souhaite)");
    }

    // ---------- helpers ----------

    private void checkPublishable(Opportunity o) {
        if (blank(o.getTitle())) throw new IllegalArgumentException("Le titre est obligatoire");
        if (o.getLevel() == null) throw new IllegalArgumentException("Le niveau est obligatoire");
        if (o.getDeadline() != null && o.getDeadline().isBefore(LocalDate.now()))
            throw new IllegalArgumentException("La date limite est deja depassee");
        validateRules(o);
    }

    private static void requireCommonFields(OpportunityForm f) {
        if (blank(f.getTitle())) throw new IllegalArgumentException("Le titre est obligatoire");
        if (f.getLevel() == null) throw new IllegalArgumentException("Le niveau est obligatoire");
        if (blank(f.getProviderName())) throw new IllegalArgumentException("Le fournisseur est obligatoire");
    }

    private List<EligibilityRule> buildRules(OpportunityForm f) {
        List<EligibilityRule> out = new ArrayList<>();
        for (RuleForm rf : f.getRules()) {
            if (rf.getCriterion() == null && blank(rf.getValue())) continue; // empty slot
            if (rf.getCriterion() == null)
                throw new IllegalArgumentException("Choisissez un critere pour la valeur '" + rf.getValue() + "'");
            String value = rf.getValue() == null ? null : rf.getValue().trim();
            EligibilityRule r = new EligibilityRule(rf.getCriterion(), defaultOperator(rf.getCriterion()),
                    value, rf.isMandatory());
            validateRule(r);
            out.add(r);
        }
        return out;
    }

    private Provider resolveProvider(OpportunityForm f) {
        String name = f.getProviderName().trim();
        return providers.findByName(name).orElseGet(() ->
                providers.save(new Provider(name, clean(f.getProviderType()), clean(f.getProviderCity()), null)));
    }

    private Opportunity require(Long id) {
        return repo.findById(id).orElseThrow(() -> new NoSuchElementException("Opportunite introuvable : " + id));
    }

    private static IllegalArgumentException invalid(EligibilityRule r, String expected) {
        return new IllegalArgumentException("Regle " + r.getCriterion() + " : valeur '" + r.getValue()
                + "' invalide, attendu " + expected);
    }

    private static void requireDecimal(EligibilityRule r, String v, BigDecimal min, BigDecimal max, String hint) {
        BigDecimal n;
        try { n = new BigDecimal(v); } catch (NumberFormatException e) { throw invalid(r, hint); }
        if (n.compareTo(min) < 0 || (max != null && n.compareTo(max) > 0)) throw invalid(r, hint);
    }

    private static void requireInteger(EligibilityRule r, String v, int min, int max, String hint) {
        int n;
        try { n = Integer.parseInt(v); } catch (NumberFormatException e) { throw invalid(r, hint); }
        if (n < min || n > max) throw invalid(r, hint);
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    /** Lower case without accents, trimmed: "  Türkiye " and "turkiye" give the same text. */
    static String fold(String s) {
        if (s == null) return "";
        return java.text.Normalizer.normalize(s.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
    private static String clean(String s) { return blank(s) ? null : s.trim(); }
}
