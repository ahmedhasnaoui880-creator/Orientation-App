package tn.hide.orientation.catalog;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** M5 - catalog rules: validation, search filters, admin create/publish/withdraw (SD4). */
class CatalogServiceTest {
    private OpportunityRepository repo;
    private ProviderRepository providers;
    private CatalogService service;
    private final Provider acme = new Provider("Acme", "Entreprise", "Tunis", null);

    @BeforeEach
    void setUp() {
        repo = mock(OpportunityRepository.class);
        providers = mock(ProviderRepository.class);
        service = new CatalogService(repo, providers);
        when(repo.save(any(Opportunity.class))).thenAnswer(i -> i.getArgument(0));
        when(providers.save(any(Provider.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static EligibilityRule rule(Criterion c, String value) {
        return new EligibilityRule(c, CatalogService.defaultOperator(c), value, true);
    }

    private Opportunity published(String type, String title, Level level, LocalDate deadline) {
        Opportunity o = OpportunityFactory.create(type, title, "description", level, "Tunis", deadline, "https://x.tn", acme);
        o.publish();
        return o;
    }

    private static OpportunityForm form(String type, String title) {
        OpportunityForm f = new OpportunityForm();
        f.setType(type);
        f.setTitle(title);
        f.setDescription("d");
        f.setLevel(Level.BACHELOR);
        f.setLocation("Tunis");
        f.setDeadline(LocalDate.now().plusDays(30));
        f.setLink("https://example.org");
        f.setProviderName("Acme");
        return f;
    }

    // ---------- rule validation ----------

    @Test
    void validRulesAreAccepted() {
        assertDoesNotThrow(() -> {
            service.validateRule(rule(Criterion.MIN_AVERAGE, "14"));
            service.validateRule(rule(Criterion.MIN_AVERAGE, "12.5"));
            service.validateRule(rule(Criterion.MIN_SCORE_FG, "110.5"));
            service.validateRule(rule(Criterion.MAX_AGE, "20"));
            service.validateRule(rule(Criterion.ACCEPTED_DEGREE, "INFO,MATH"));
            service.validateRule(rule(Criterion.FIELD, "Informatique"));
            service.validateRule(rule(Criterion.LANGUAGE_LEVEL, "EN:B2"));
        });
    }

    @Test
    void badRuleValuesAreRejectedBeforeTheyCanBreakMatching() {
        assertRejected(Criterion.MIN_AVERAGE, "abc");
        assertRejected(Criterion.MIN_AVERAGE, "25");
        assertRejected(Criterion.MIN_AVERAGE, "12,5");
        assertRejected(Criterion.MIN_SCORE_FG, "-1");
        assertRejected(Criterion.MAX_AGE, "x");
        assertRejected(Criterion.MAX_AGE, "5");
        assertRejected(Criterion.ACCEPTED_DEGREE, "INFO,,MATH");
        assertRejected(Criterion.FIELD, "Informatique,Gestion");
        assertRejected(Criterion.LANGUAGE_LEVEL, "EN B2");
        assertRejected(Criterion.LANGUAGE_LEVEL, "en:b2");
        assertRejected(Criterion.LANGUAGE_LEVEL, "EN:D1");
        assertRejected(Criterion.FIELD, "   ");
    }

    private void assertRejected(Criterion c, String value) {
        assertThrows(IllegalArgumentException.class, () -> service.validateRule(rule(c, value)),
                c + " / '" + value + "' should be rejected");
    }

    @Test
    void ruleWithoutCriterionOrOperatorIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.validateRule(new EligibilityRule(null, Operator.GTE, "14", true)));
        assertThrows(IllegalArgumentException.class,
                () -> service.validateRule(new EligibilityRule(Criterion.MIN_AVERAGE, null, "14", true)));
    }

    @Test
    void operatorIsDerivedFromTheCriterion() {
        assertEquals(Operator.LTE, CatalogService.defaultOperator(Criterion.MAX_AGE));
        assertEquals(Operator.GTE, CatalogService.defaultOperator(Criterion.MIN_AVERAGE));
        assertEquals(Operator.IN, CatalogService.defaultOperator(Criterion.ACCEPTED_DEGREE));
    }

    @Test
    void describeGivesAReadableFrenchLine() {
        assertEquals("Age maximum : 20 ans (obligatoire)", CatalogService.describe(rule(Criterion.MAX_AGE, "20")));
        assertEquals("Langue EN, niveau minimal B2 (obligatoire)",
                CatalogService.describe(rule(Criterion.LANGUAGE_LEVEL, "EN:B2")));
        assertTrue(CatalogService.describe(new EligibilityRule(Criterion.FIELD, Operator.EQ, "Finance", false))
                .endsWith("(souhaite)"));
    }

    // ---------- search / filters (UC6) ----------

    @Test
    void searchWithoutFilterReturnsOnlyOpenOpportunities() {
        Opportunity open = published("TRAINING", "PFE Finance", Level.TRAINING, LocalDate.now().plusDays(5));
        Opportunity closed = published("TRAINING", "PFE Ancien", Level.TRAINING, LocalDate.now().minusDays(1));
        Opportunity draft = OpportunityFactory.create("TRAINING", "Brouillon", "d", Level.TRAINING, "Tunis", null, null, acme);
        when(repo.findAll()).thenReturn(List.of(open, closed, draft));

        assertEquals(List.of(open), service.search(OpportunityFilter.none()));
    }

    @Test
    void keywordMatchesTheTitleIgnoringCaseAndSpaces() {
        Opportunity pfe = published("TRAINING", "PFE Finance", Level.TRAINING, null);
        Opportunity other = published("TRAINING", "Stage Droit", Level.TRAINING, null);
        when(repo.findAll()).thenReturn(List.of(pfe, other));

        assertEquals(List.of(pfe), service.search(new OpportunityFilter("  pfe ", null, null, null)));
    }

    @Test
    void keywordIgnoresAccentsInBothDirections() {
        Opportunity tr = published("SCHOLARSHIP", "Türkiye Bursları – Licence", Level.BACHELOR, null);
        Opportunity eco = published("TRAINING", "Économie appliquée", Level.TRAINING, null);
        Opportunity other = published("TRAINING", "Stage Droit", Level.TRAINING, null);
        when(repo.findAll()).thenReturn(List.of(tr, eco, other));

        assertEquals(List.of(tr), service.search(new OpportunityFilter("turkiye", null, null, null)));
        assertEquals(List.of(tr), service.search(new OpportunityFilter("TÜRKIYE bursları", null, null, null)));
        assertEquals(List.of(eco), service.search(new OpportunityFilter("economie", null, null, null)));
        assertEquals(List.of(eco), service.search(new OpportunityFilter("Économie", null, null, null)));
        assertEquals(List.of(), service.search(new OpportunityFilter("zzz", null, null, null)));
    }

    @Test
    void typeLevelAndFieldNarrowTheResult() {
        Opportunity grant = published("SCHOLARSHIP", "Bourse licence", Level.BACHELOR, null);
        Opportunity pfe = published("TRAINING", "PFE Finance", Level.TRAINING, null);
        Opportunity ai = published("TRAINING", "PFE IA", Level.TRAINING, null);
        ai.addRule(rule(Criterion.FIELD, "Informatique"));
        when(repo.findAll()).thenReturn(List.of(grant, pfe, ai));

        assertEquals(List.of(grant), service.search(new OpportunityFilter(null, "scholarship", null, null)));
        assertEquals(List.of(pfe, ai), service.search(new OpportunityFilter(null, null, Level.TRAINING, null)));
        assertEquals(List.of(ai), service.search(new OpportunityFilter(null, null, null, "informatique"))); // FIELD rule
        assertEquals(List.of(pfe), service.search(new OpportunityFilter(null, null, null, "FINANCE")));    // title match
    }

    // ---------- admin create / edit / publish / withdraw (UC10, SD4) ----------

    @Test
    void createDraftBuildsTheRightTypeWithRulesAndStaysDraft() {
        OpportunityForm f = form("scholarship", "Bourse test");
        f.getRules().get(0).setCriterion(Criterion.MAX_AGE);
        f.getRules().get(0).setValue(" 20 ");

        Opportunity o = service.create(f, false);

        assertInstanceOf(Scholarship.class, o);
        assertEquals(OpportunityStatus.DRAFT, o.getStatus());
        assertEquals(1, o.getRules().size());
        assertEquals("20", o.getRules().get(0).getValue());
        assertEquals(Operator.LTE, o.getRules().get(0).getOperator());
        verify(providers).save(any(Provider.class));
    }

    @Test
    void createAndPublishMakesItPublished() {
        Opportunity o = service.create(form("TRAINING", "Stage"), true);
        assertEquals(OpportunityStatus.PUBLISHED, o.getStatus());
    }

    @Test
    void existingProviderIsReusedNotDuplicated() {
        when(providers.findByName("Acme")).thenReturn(Optional.of(acme));
        Opportunity o = service.create(form("TRAINING", "Stage"), false);
        assertSame(acme, o.getProvider());
        verify(providers, never()).save(any(Provider.class));
    }

    @Test
    void invalidRuleOrMissingFieldsSaveNothing() {
        OpportunityForm badRule = form("TRAINING", "Stage");
        badRule.getRules().get(0).setCriterion(Criterion.MIN_AVERAGE);
        badRule.getRules().get(0).setValue("abc");
        assertThrows(IllegalArgumentException.class, () -> service.create(badRule, true));

        OpportunityForm noTitle = form("TRAINING", " ");
        assertThrows(IllegalArgumentException.class, () -> service.create(noTitle, false));

        OpportunityForm noLevel = form("TRAINING", "Stage");
        noLevel.setLevel(null);
        assertThrows(IllegalArgumentException.class, () -> service.create(noLevel, false));

        OpportunityForm valueWithoutCriterion = form("TRAINING", "Stage");
        valueWithoutCriterion.getRules().get(0).setValue("14");
        assertThrows(IllegalArgumentException.class, () -> service.create(valueWithoutCriterion, false));

        verify(repo, never()).save(any(Opportunity.class));
    }

    @Test
    void cannotPublishWithAPastDeadlineButCanSaveADraft() {
        OpportunityForm f = form("TRAINING", "Stage");
        f.setDeadline(LocalDate.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.create(f, true));
        assertEquals(OpportunityStatus.DRAFT, service.create(f, false).getStatus());
    }

    @Test
    void emptyRuleSlotsAreIgnored() {
        Opportunity o = service.create(form("TRAINING", "Stage"), false);
        assertTrue(o.getRules().isEmpty());
    }

    @Test
    void updateChangesFieldsAndReplacesRulesButKeepsStatus() {
        Opportunity existing = published("TRAINING", "Ancien titre", Level.TRAINING, null);
        existing.addRule(rule(Criterion.MAX_AGE, "25"));
        when(repo.findById(7L)).thenReturn(Optional.of(existing));

        OpportunityForm f = form("TRAINING", "Nouveau titre");
        f.getRules().get(0).setCriterion(Criterion.MIN_AVERAGE);
        f.getRules().get(0).setValue("14");
        Opportunity o = service.update(7L, f, false);

        assertEquals("Nouveau titre", o.getTitle());
        assertEquals(Level.BACHELOR, o.getLevel());
        assertEquals(1, o.getRules().size());
        assertEquals(Criterion.MIN_AVERAGE, o.getRules().get(0).getCriterion());
        assertEquals(OpportunityStatus.PUBLISHED, o.getStatus());
    }

    @Test
    void withdrawAndPublishById() {
        Opportunity o = published("TRAINING", "Stage", Level.TRAINING, null);
        when(repo.findById(1L)).thenReturn(Optional.of(o));

        assertEquals(OpportunityStatus.WITHDRAWN, service.withdrawById(1L).getStatus());
        assertEquals(OpportunityStatus.PUBLISHED, service.publishById(1L).getStatus());
    }

    @Test
    void unknownIdIsReportedAsNotFound() {
        when(repo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> service.withdrawById(99L));
        assertThrows(NoSuchElementException.class, () -> service.publishById(99L));
        assertThrows(NoSuchElementException.class, () -> service.formFor(99L));
    }

    @Test
    void expireOverdueOnlyTouchesPublishedPastDeadline() {
        Opportunity late = published("TRAINING", "Late", Level.TRAINING, LocalDate.now().minusDays(2));
        Opportunity fine = published("TRAINING", "Fine", Level.TRAINING, LocalDate.now().plusDays(2));
        Opportunity always = published("TRAINING", "Always", Level.TRAINING, null);
        when(repo.findByStatus(OpportunityStatus.PUBLISHED)).thenReturn(List.of(late, fine, always));

        assertEquals(1, service.expireOverdue());
        assertEquals(OpportunityStatus.EXPIRED, late.getStatus());
        assertEquals(OpportunityStatus.PUBLISHED, fine.getStatus());
        assertEquals(OpportunityStatus.PUBLISHED, always.getStatus());
    }

    @Test
    void formForRoundTripsTheOpportunityWithPaddedRuleSlots() {
        Opportunity o = published("PROGRAM", "Licence", Level.BACHELOR, null);
        o.addRule(rule(Criterion.MIN_SCORE_FG, "110"));
        when(repo.findById(3L)).thenReturn(Optional.of(o));

        OpportunityForm f = service.formFor(3L);

        assertEquals("PROGRAM", f.getType());
        assertEquals("Acme", f.getProviderName());
        assertEquals(CatalogService.RULE_SLOTS, f.getRules().size());
        assertEquals(Criterion.MIN_SCORE_FG, f.getRules().get(0).getCriterion());
        assertNull(f.getRules().get(1).getCriterion());
    }
}
