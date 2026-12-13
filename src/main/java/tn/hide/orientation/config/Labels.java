package tn.hide.orientation.config;

import java.util.Map;
import org.springframework.stereotype.Component;
import tn.hide.orientation.catalog.Level;
import tn.hide.orientation.catalog.OpportunityStatus;

/** French labels for the enum codes shown in the pages (NFR-3). Used in templates as {@code @labels.type(...)}. */
@Component("labels")
public class Labels {
    private static final Map<String, String> TYPES = Map.of(
        "PROGRAM", "Programme universitaire", "TRAINING", "Stage / formation", "SCHOLARSHIP", "Bourse");
    private static final Map<Level, String> LEVELS = Map.of(
        Level.BACHELOR, "Licence", Level.MASTER, "Master", Level.PHD, "Doctorat", Level.TRAINING, "Formation");
    private static final Map<OpportunityStatus, String> STATUSES = Map.of(
        OpportunityStatus.DRAFT, "Brouillon", OpportunityStatus.PUBLISHED, "Publiée",
        OpportunityStatus.WITHDRAWN, "Retirée", OpportunityStatus.EXPIRED, "Expirée");

    public String type(String code) { return code == null ? "" : TYPES.getOrDefault(code.toUpperCase(), code); }
    public String level(Level level) { return level == null ? "" : LEVELS.getOrDefault(level, level.name()); }
    public String status(OpportunityStatus status) { return status == null ? "" : STATUSES.getOrDefault(status, status.name()); }
}
