package tn.hide.orientation.config;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import tn.hide.orientation.catalog.*;

/**
 * M5 - guards seed/opportunities.csv: every row loads, and every rule passes the same
 * validation the admin form uses, so a bad edit of the CSV fails here and not at start-up.
 * Columns: 0 type, 1 title, 2 provider, 3 provider_type, 4 provider_city, 5 level, 6 location,
 *          7 deadline, 8 link, 9 description, 10 criterion, 11 operator, 12 value, 13 mandatory.
 */
class OpportunityCsvTest {
    private final CatalogService catalog =
            new CatalogService(mock(OpportunityRepository.class), mock(ProviderRepository.class));

    @Test
    void parseLineHandlesQuotedCommasAndEscapedQuotes() {
        assertArrayEquals(new String[]{"a", "b,c", "d\"e", ""}, OpportunitySeeder.parseLine("a,\"b,c\",\"d\"\"e\","));
    }

    @Test
    void everyRowIsWellFormed() {
        List<String[]> rows = OpportunitySeeder.readCsv("seed/opportunities.csv");
        assertFalse(rows.isEmpty());
        for (String[] r : rows) {
            String title = r[1];
            assertTrue(Set.of("PROGRAM", "TRAINING", "SCHOLARSHIP").contains(r[0].toUpperCase()), title + ": type");
            assertFalse(r[1].isBlank(), "title");
            assertFalse(r[2].isBlank(), title + ": provider");
            assertDoesNotThrow(() -> Level.valueOf(r[5]), title + ": level");
            if (!r[7].isBlank()) assertDoesNotThrow(() -> LocalDate.parse(r[7]), title + ": deadline");
            assertTrue(r[8].startsWith("https://"), title + ": official link");
            assertFalse(r[9].isBlank(), title + ": description");
        }
    }

    @Test
    void atLeastTenOpportunitiesAreSeeded() {
        long titles = OpportunitySeeder.readCsv("seed/opportunities.csv").stream().map(r -> r[1]).distinct().count();
        assertTrue(titles >= 10, "expected 10 real opportunities but found " + titles);
    }

    @Test
    void rowsOfTheSameOpportunityAgreeOnTheirCommonColumns() {
        Map<String, String[]> first = new HashMap<>();
        for (String[] r : OpportunitySeeder.readCsv("seed/opportunities.csv")) {
            String[] ref = first.putIfAbsent(r[1], r);
            if (ref != null) assertArrayEquals(Arrays.copyOfRange(ref, 0, 10), Arrays.copyOfRange(r, 0, 10), r[1]);
        }
    }

    @Test
    void everyRuleInTheSeedPassesTheAdminValidation() {
        for (String[] r : OpportunitySeeder.readCsv("seed/opportunities.csv")) {
            if (r[10].isBlank()) continue;
            EligibilityRule rule = new EligibilityRule(Criterion.valueOf(r[10]), Operator.valueOf(r[11]), r[12],
                    Boolean.parseBoolean(r[13]));
            assertDoesNotThrow(() -> catalog.validateRule(rule), r[1] + " / " + r[10] + "=" + r[12]);
        }
    }

    @Test
    void demoOpportunitiesAreWellFormedFictionalAndCoverEveryCriterion() {
        List<String[]> rows = OpportunitySeeder.readCsv("seed/demo-opportunities.csv");
        Set<String> criteria = new HashSet<>();
        for (String[] r : rows) {
            assertTrue(r[1].startsWith("[DÉMO]"), r[1] + ": demo titles must be marked");
            assertTrue(r[2].contains("fictif"), r[1] + ": demo provider must be marked fictional");
            assertDoesNotThrow(() -> Level.valueOf(r[5]), r[1] + ": level");
            assertDoesNotThrow(() -> LocalDate.parse(r[7]), r[1] + ": deadline");
            assertTrue(LocalDate.parse(r[7]).isAfter(LocalDate.now().plusYears(1)), r[1] + ": deadline must stay in the future");
            if (r[10].isBlank()) continue;
            criteria.add(r[10]);
            EligibilityRule rule = new EligibilityRule(Criterion.valueOf(r[10]), Operator.valueOf(r[11]), r[12],
                    Boolean.parseBoolean(r[13]));
            assertDoesNotThrow(() -> catalog.validateRule(rule), r[1] + " / " + r[10] + "=" + r[12]);
        }
        assertEquals(EnumSet.allOf(Criterion.class).stream().map(Enum::name).collect(java.util.stream.Collectors.toSet()), criteria);
        assertTrue(rows.stream().map(r -> r[1]).distinct().count() >= 10);
        assertTrue(rows.stream().anyMatch(r -> r[0].equals("PROGRAM")));
    }
}
