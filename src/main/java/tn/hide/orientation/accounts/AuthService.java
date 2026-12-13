package tn.hide.orientation.accounts;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    public AuthService(UserRepository users, PasswordEncoder encoder) { this.users = users; this.encoder = encoder; }

    /** One spelling per email: " Ali@X.tn " and "ali@x.tn" are the same account. */
    static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /** FR-1.1 Register (SD0 messages 3-7). NFR-4: only the BCrypt hash is stored. NFR-5: consent date stored. */
    public Student register(String email, String rawPassword) {
        String normalized = normalize(email);
        if (rawPassword == null || rawPassword.length() < 8)
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caracteres.");
        if (users.findByEmail(normalized).isPresent())
            throw new IllegalArgumentException("Cet email est deja utilise.");
        return users.save(new Student(normalized, encoder.encode(rawPassword), Instant.now()));
    }

    /**
     * FR-1.2 Log in (SD0 messages 13-22): findByEmail, verifyPassword, then a token carrying the role.
     * The same exception is thrown for "unknown email", "wrong password" and "inactive account",
     * so the login page cannot reveal which emails are registered.
     */
    public UsernamePasswordAuthenticationToken authenticate(String email, String rawPassword) {
        User user = users.findByEmail(normalize(email))
            .orElseThrow(() -> new BadCredentialsException("Identifiants incorrects."));
        if (!user.isActive() || !user.verifyPassword(rawPassword, encoder))
            throw new BadCredentialsException("Identifiants incorrects.");
        return UsernamePasswordAuthenticationToken.authenticated(
            user.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRoleName())));
    }
}
