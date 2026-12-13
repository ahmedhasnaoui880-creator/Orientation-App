package tn.hide.orientation.profiles;

import tn.hide.orientation.catalog.Level;
import tn.hide.orientation.scoring.BacSection;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Entity
public class StudentProfile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    private String firstName, lastName, governorate, nationality;
    private LocalDate dateOfBirth;
    @Enumerated(EnumType.STRING) private Level targetLevel;
    private BigDecimal bacAverage;
    private BigDecimal scoreFG;
    private boolean mobility;
    @ManyToOne private BacSection bacSection;
    @ElementCollection private Map<String, BigDecimal> bacGrades = new HashMap<>();   // subject code -> grade
    @ElementCollection private Set<String> skills = new HashSet<>();
    @ElementCollection private Map<String, String> languages = new HashMap<>();       // language -> level (A1..C2)
    @ElementCollection private Set<String> degrees = new HashSet<>();
    @ElementCollection private Set<String> interests = new HashSet<>();               // preferred fields
    @Column(length = 2000) private String experience;

    public List<String> missingFields() {
        List<String> m = new ArrayList<>();
        if (firstName == null || firstName.isBlank()) m.add("firstName");
        if (lastName == null || lastName.isBlank()) m.add("lastName");
        if (dateOfBirth == null) m.add("dateOfBirth");
        if (targetLevel == null) m.add("targetLevel");
        if (bacSection == null) m.add("bacSection");
        if (bacAverage == null) m.add("bacAverage");
        return m;
    }
    public boolean isComplete() { return missingFields().isEmpty(); }

    /** Immutable copy for the matching engine: no live Hibernate collections inside. */
    public ProfileSnapshot toSnapshot() {
        return new ProfileSnapshot(bacAverage, scoreFG, Set.copyOf(degrees), bacSection == null ? null : bacSection.getCode(),
            Set.copyOf(interests), dateOfBirth == null ? null : java.time.Period.between(dateOfBirth, LocalDate.now()).getYears(),
            Map.copyOf(languages), targetLevel);
    }

    public Long getId() { return id; }
    public String getFirstName() { return firstName; } public void setFirstName(String v) { firstName = v; }
    public String getLastName() { return lastName; } public void setLastName(String v) { lastName = v; }
    public String getGovernorate() { return governorate; } public void setGovernorate(String v) { governorate = v; }
    public String getNationality() { return nationality; } public void setNationality(String v) { nationality = v; }
    public LocalDate getDateOfBirth() { return dateOfBirth; } public void setDateOfBirth(LocalDate v) { dateOfBirth = v; }
    public Level getTargetLevel() { return targetLevel; } public void setTargetLevel(Level v) { targetLevel = v; }
    public BigDecimal getBacAverage() { return bacAverage; } public void setBacAverage(BigDecimal v) { bacAverage = v; }
    public BigDecimal getScoreFG() { return scoreFG; } public void setScoreFG(BigDecimal v) { scoreFG = v; }
    public boolean isMobility() { return mobility; } public void setMobility(boolean v) { mobility = v; }
    public BacSection getBacSection() { return bacSection; } public void setBacSection(BacSection v) { bacSection = v; }
    public Map<String, BigDecimal> getBacGrades() { return bacGrades; }
    public Set<String> getSkills() { return skills; }
    public Map<String, String> getLanguages() { return languages; }
    public Set<String> getDegrees() { return degrees; }
    public Set<String> getInterests() { return interests; }
    public String getExperience() { return experience; } public void setExperience(String v) { experience = v; }
}