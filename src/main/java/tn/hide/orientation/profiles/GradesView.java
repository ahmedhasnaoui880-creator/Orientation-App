package tn.hide.orientation.profiles;

import tn.hide.orientation.scoring.ScoreBreakdown;
import java.math.BigDecimal;
import java.util.List;

/** Data shown on the grades page: one row per subject of the section, plus the Score FG details. */
public record GradesView(String sectionCode, List<Row> rows, ScoreBreakdown breakdown, BigDecimal scoreFG) {
    public record Row(String code, String name, BigDecimal coefficient, BigDecimal grade) {}
}