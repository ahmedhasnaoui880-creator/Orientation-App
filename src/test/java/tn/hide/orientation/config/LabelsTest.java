package tn.hide.orientation.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import tn.hide.orientation.catalog.Level;
import tn.hide.orientation.catalog.OpportunityStatus;

class LabelsTest {
    private final Labels labels = new Labels();

    @Test void everyTypeLevelAndStatusHasAFrenchLabel() {
        assertEquals("Bourse", labels.type("SCHOLARSHIP"));
        assertEquals("Programme universitaire", labels.type("PROGRAM"));
        assertEquals("Stage / formation", labels.type("training"));
        for (Level l : Level.values()) assertEquals(false, labels.level(l).equals(l.name()), l.name());
        for (OpportunityStatus s : OpportunityStatus.values()) assertEquals(false, labels.status(s).equals(s.name()), s.name());
    }

    @Test void nullAndUnknownValuesDoNotCrash() {
        assertEquals("", labels.type(null));
        assertEquals("AUTRE", labels.type("AUTRE"));
        assertEquals("", labels.level(null));
        assertEquals("", labels.status(null));
    }
}
