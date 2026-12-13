package tn.hide.orientation.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.hide.orientation.catalog.*;

/**
 * Member 5 - loads the real opportunities from src/main/resources/seed/opportunities.csv.
 *
 * CSV: one row per eligibility rule; the opportunity columns repeat on each row and rows
 * are grouped by title. A row with an empty "criterion" means the opportunity has no rule.
 * Safe to run on every start: an opportunity whose title is already stored is skipped.
 *
 * Demo opportunities (seed/demo-opportunities.csv, same format) are fictional, titled "[DÉMO]" and use a
 * fictional provider; they exist to try every eligibility rule. Set app.seed.demo=false to skip them.
 */
@Component
@Order(2)
public class OpportunitySeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(OpportunitySeeder.class);

    private static final int TYPE = 0, TITLE = 1, PROVIDER = 2, PROVIDER_TYPE = 3, PROVIDER_CITY = 4,
            LEVEL = 5, LOCATION = 6, DEADLINE = 7, LINK = 8, DESCRIPTION = 9,
            CRITERION = 10, OPERATOR = 11, VALUE = 12, MANDATORY = 13, COLUMNS = 14;

    private final OpportunityRepository opportunities;
    private final ProviderRepository providers;
    private final boolean loadDemo;

    public OpportunitySeeder(OpportunityRepository opportunities, ProviderRepository providers,
                             @Value("${app.seed.demo:true}") boolean loadDemo) {
        this.opportunities = opportunities;
        this.providers = providers;
        this.loadDemo = loadDemo;
    }

    @Override
    @Transactional
    public void run(String... args) {
        load("seed/opportunities.csv");
        if (loadDemo) load("seed/demo-opportunities.csv");
    }

    private void load(String path) {
        Map<String, List<String[]>> byTitle = new LinkedHashMap<>();
        for (String[] row : readCsv(path))
            byTitle.computeIfAbsent(row[TITLE], k -> new ArrayList<>()).add(row);

        int added = 0;
        for (Map.Entry<String, List<String[]>> entry : byTitle.entrySet()) {
            String title = entry.getKey();
            if (opportunities.existsByTitle(title)) continue;
            String[] first = entry.getValue().get(0);
            try {
                Provider provider = providers.findByName(first[PROVIDER]).orElseGet(() ->
                        providers.save(new Provider(first[PROVIDER], first[PROVIDER_TYPE], first[PROVIDER_CITY], null)));
                LocalDate deadline = first[DEADLINE].isBlank() ? null : LocalDate.parse(first[DEADLINE]);
                Opportunity o = OpportunityFactory.create(first[TYPE], title, first[DESCRIPTION],
                        Level.valueOf(first[LEVEL]), first[LOCATION], deadline, first[LINK], provider);
                for (String[] row : entry.getValue()) {
                    if (row[CRITERION].isBlank()) continue;
                    o.addRule(new EligibilityRule(Criterion.valueOf(row[CRITERION]), Operator.valueOf(row[OPERATOR]),
                            row[VALUE], Boolean.parseBoolean(row[MANDATORY])));
                }
                o.publish();
                opportunities.save(o);
                added++;
            } catch (RuntimeException e) {
                throw new IllegalStateException(path + ": invalid row for \"" + title + "\": " + e.getMessage(), e);
            }
        }
        log.info("OpportunitySeeder: {} new opportunities loaded from {}", added, path);
    }

    static List<String[]> readCsv(String path) {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(new ClassPathResource(path).getInputStream(), StandardCharsets.UTF_8))) {
            in.readLine(); // header
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] cells = parseLine(line);
                if (cells.length != COLUMNS)
                    throw new IllegalStateException(path + ": expected " + COLUMNS + " columns but found " + cells.length + " in: " + line);
                rows.add(cells);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return rows;
    }

    /** Minimal CSV line parser: handles commas inside double-quoted cells and "" escapes. */
    static String[] parseLine(String line) {
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') { cell.append('"'); i++; }
                else if (c == '"') quoted = false;
                else cell.append(c);
            } else if (c == '"') quoted = true;
            else if (c == ',') { cells.add(cell.toString()); cell.setLength(0); }
            else cell.append(c);
        }
        cells.add(cell.toString());
        return cells.toArray(new String[0]);
    }
}
