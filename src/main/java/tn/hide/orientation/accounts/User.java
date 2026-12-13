package tn.hide.orientation.accounts;

import jakarta.persistence.*;
import java.time.Instant;
import org.springframework.security.crypto.password.PasswordEncoder;

@Entity
@Table(name = "app_user")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(unique = true, nullable = false) private String email;
    @Column(nullable = false) private String passwordHash;
    private boolean isActive = true;
    private Instant consentAt;
    private Instant createdAt;

    protected User() {}
    protected User(String email, String passwordHash, Instant consentAt) {
        this.email = email; this.passwordHash = passwordHash; this.consentAt = consentAt;
        this.createdAt = Instant.now();
    }
    public abstract String getRoleName(); // "STUDENT" / "ADMIN" (no Role enum in the class diagram)

    /** Class diagram: verifyPassword() : bool. Re-hashes the typed password with BCrypt and compares. */
    public boolean verifyPassword(String rawPassword, PasswordEncoder encoder) {
        return rawPassword != null && encoder.matches(rawPassword, passwordHash);
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isActive() { return isActive; }
    public Instant getConsentAt() { return consentAt; }
    public Instant getCreatedAt() { return createdAt; }
}
