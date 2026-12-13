package tn.hide.orientation.profiles;

import tn.hide.orientation.catalog.Level;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** Data typed in the profile form (FR-2.1, FR-2.3, FR-2.4). Not a database entity. */
public class ProfileForm {
    @Size(max = 100) private String firstName;
    @Size(max = 100) private String lastName;
    @Past(message = "La date de naissance doit être dans le passé")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate dateOfBirth;
    @Size(max = 100) private String governorate;
    @Size(max = 100) private String nationality;
    private Level targetLevel;
    @DecimalMin(value = "0.0", message = "La moyenne doit être entre 0 et 20")
    @DecimalMax(value = "20.0", message = "La moyenne doit être entre 0 et 20")
    private BigDecimal bacAverage;
    private boolean mobility;

    @Size(max = 500) private String skills;      // example: Java, Python
    @Size(max = 500)
    @Pattern(regexp = "(?i)^\\s*$|^\\s*[^,=]+=\\s*[ABC][12]\\s*(,\\s*[^,=]+=\\s*[ABC][12]\\s*)*$",
             message = "Format attendu : Français=B2, Anglais=C1 (niveaux A1 à C2)")
    private String languages;                    // example: Français=B2, Anglais=C1
    @Size(max = 500) private String degrees;     // example: Licence, Master
    @Size(max = 500) private String interests;   // example: Informatique, Gestion
    @Size(max = 2000) private String experience;

    public String getFirstName() { return firstName; } public void setFirstName(String v) { firstName = v; }
    public String getLastName() { return lastName; } public void setLastName(String v) { lastName = v; }
    public LocalDate getDateOfBirth() { return dateOfBirth; } public void setDateOfBirth(LocalDate v) { dateOfBirth = v; }
    public String getGovernorate() { return governorate; } public void setGovernorate(String v) { governorate = v; }
    public String getNationality() { return nationality; } public void setNationality(String v) { nationality = v; }
    public Level getTargetLevel() { return targetLevel; } public void setTargetLevel(Level v) { targetLevel = v; }
    public BigDecimal getBacAverage() { return bacAverage; } public void setBacAverage(BigDecimal v) { bacAverage = v; }
    public boolean isMobility() { return mobility; } public void setMobility(boolean v) { mobility = v; }
    public String getSkills() { return skills; } public void setSkills(String v) { skills = v; }
    public String getLanguages() { return languages; } public void setLanguages(String v) { languages = v; }
    public String getDegrees() { return degrees; } public void setDegrees(String v) { degrees = v; }
    public String getInterests() { return interests; } public void setInterests(String v) { interests = v; }
    public String getExperience() { return experience; } public void setExperience(String v) { experience = v; }
}