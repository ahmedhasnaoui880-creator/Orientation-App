package tn.hide.orientation.profiles;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tn.hide.orientation.accounts.Student;
import tn.hide.orientation.accounts.UserRepository;
import tn.hide.orientation.catalog.Level;
import tn.hide.orientation.scoring.BacSection;
import tn.hide.orientation.scoring.BacSectionRepository;
import tn.hide.orientation.scoring.FormulaCoefficient;
import tn.hide.orientation.scoring.ReferenceDataRepository;
import tn.hide.orientation.scoring.ScoreCalculator;
import tn.hide.orientation.scoring.Subject;

class ProfileServiceTest {

    private ProfileService service(UserRepository users, BacSectionRepository sections,
                                   ReferenceDataRepository reference, ScoreCalculator calculator) {
        return new ProfileService(users, sections, reference, calculator, 2026);
    }

    @Test
    void updateProfileCopiesEveryFormField() {
        UserRepository users = mock(UserRepository.class);
        Student student = new Student("omnia@test.com", "hash", Instant.now());
        when(users.findById(1L)).thenReturn(Optional.of(student));
        ProfileService service = service(users, mock(BacSectionRepository.class),
                mock(ReferenceDataRepository.class), mock(ScoreCalculator.class));

        ProfileForm f = new ProfileForm();
        f.setFirstName("Omnia");
        f.setLastName("Gtari");
        f.setDateOfBirth(LocalDate.of(2006, 7, 22));
        f.setGovernorate("Tunis");
        f.setNationality("tunisienne");
        f.setTargetLevel(Level.MASTER);
        f.setBacAverage(new BigDecimal("15.5"));
        f.setMobility(true);
        f.setSkills("Java, Python, ");
        f.setLanguages("Francais=b2, Anglais=C1");
        f.setDegrees("Licence");
        f.setInterests("Informatique");
        f.setExperience("Stage 2026");

        service.updateProfile(1L, f);

        StudentProfile p = student.getProfile();
        assertEquals("Omnia", p.getFirstName());
        assertEquals("Gtari", p.getLastName());
        assertEquals(Level.MASTER, p.getTargetLevel());
        assertEquals(new BigDecimal("15.5"), p.getBacAverage());
        assertTrue(p.isMobility());
        assertEquals(2, p.getSkills().size());
        assertEquals("B2", p.getLanguages().get("Francais"));
        assertEquals("C1", p.getLanguages().get("Anglais"));
        assertTrue(p.getDegrees().contains("Licence"));
        assertTrue(p.getInterests().contains("Informatique"));
        assertEquals("Stage 2026", p.getExperience());
    }

    @Test
    void saveGradesStoresGradesScoreAndAverage() {
        UserRepository users = mock(UserRepository.class);
        BacSectionRepository sections = mock(BacSectionRepository.class);
        ReferenceDataRepository reference = mock(ReferenceDataRepository.class);
        ScoreCalculator calculator = mock(ScoreCalculator.class);
        Student student = new Student("omnia@test.com", "hash", Instant.now());
        BacSection math = new BacSection("MATH", "Mathematiques");
        FormulaCoefficient mgCoefficient = mock(FormulaCoefficient.class);
        when(mgCoefficient.getSubject()).thenReturn(new Subject("MG", "Moyenne generale"));
        when(users.findById(1L)).thenReturn(Optional.of(student));
        when(sections.findByCode("MATH")).thenReturn(Optional.of(math));
        when(reference.getCoefficients(math, 2026)).thenReturn(List.of(mgCoefficient));
        when(calculator.computeScoreFG(eq(math), anyMap(), eq(2026))).thenReturn(new BigDecimal("139.5"));

        BigDecimal score = service(users, sections, reference, calculator)
                .saveGrades(1L, "MATH", Map.of("MG", new BigDecimal("14.5")));

        StudentProfile p = student.getProfile();
        assertEquals(new BigDecimal("139.5"), score);
        assertEquals(new BigDecimal("139.5"), p.getScoreFG());
        assertEquals(math, p.getBacSection());
        assertEquals(new BigDecimal("14.5"), p.getBacGrades().get("MG"));
        assertEquals(new BigDecimal("14.5"), p.getBacAverage());
    }

    @Test
    void saveGradesRejectsAGradeAbove20() {
        UserRepository users = mock(UserRepository.class);
        BacSectionRepository sections = mock(BacSectionRepository.class);
        Student student = new Student("omnia@test.com", "hash", Instant.now());
        when(users.findById(1L)).thenReturn(Optional.of(student));
        when(sections.findByCode("MATH")).thenReturn(Optional.of(new BacSection("MATH", "Mathematiques")));
        ProfileService service = service(users, sections, mock(ReferenceDataRepository.class),
                mock(ScoreCalculator.class));

        assertThrows(IllegalArgumentException.class,
                () -> service.saveGrades(1L, "MATH", Map.of("MG", new BigDecimal("25"))));
        assertNull(student.getProfile().getBacSection());
    }
}