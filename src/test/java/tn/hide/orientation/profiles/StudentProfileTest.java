package tn.hide.orientation.profiles;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tn.hide.orientation.catalog.Level;
import tn.hide.orientation.scoring.BacSection;

class StudentProfileTest {

    private StudentProfile completeProfile() {
        StudentProfile p = new StudentProfile();
        p.setFirstName("Omnia");
        p.setLastName("Gtari");
        p.setDateOfBirth(LocalDate.now().minusYears(20));
        p.setTargetLevel(Level.BACHELOR);
        p.setBacSection(new BacSection("MATH", "Mathematiques"));
        p.setBacAverage(new BigDecimal("15.5"));
        return p;
    }

    @Test
    void emptyProfileIsNotComplete() {
        StudentProfile p = new StudentProfile();
        assertFalse(p.isComplete());
        assertEquals(6, p.missingFields().size());
    }

    @Test
    void missingFieldsListsTheEmptyFields() {
        StudentProfile p = completeProfile();
        p.setLastName("");
        assertFalse(p.isComplete());
        assertTrue(p.missingFields().contains("lastName"));
        assertEquals(1, p.missingFields().size());
    }

    @Test
    void fullProfileIsComplete() {
        StudentProfile p = completeProfile();
        assertTrue(p.isComplete());
        assertTrue(p.missingFields().isEmpty());
    }

    @Test
    void snapshotCopiesTheProfileData() {
        StudentProfile p = completeProfile();
        p.getLanguages().put("Francais", "B2");
        ProfileSnapshot s = p.toSnapshot();
        assertEquals(new BigDecimal("15.5"), s.getAverage());
        assertEquals(20, s.getAge());
        assertEquals("MATH", s.bacSectionCode());
        assertEquals("B2", s.languages().get("Francais"));
        assertEquals(Level.BACHELOR, s.targetLevel());
    }

    @Test
    void snapshotIsACopyNotALiveView() {
        StudentProfile p = completeProfile();
        p.getDegrees().add("Licence");
        ProfileSnapshot s = p.toSnapshot();
        p.getDegrees().add("Master");
        assertEquals(1, s.degrees().size());
    }

    @Test
    void snapshotOfEmptyProfileHandlesNulls() {
        ProfileSnapshot s = new StudentProfile().toSnapshot();
        assertNull(s.bacSectionCode());
        assertNull(s.getAge());
        assertTrue(s.degrees().isEmpty());
    }
}