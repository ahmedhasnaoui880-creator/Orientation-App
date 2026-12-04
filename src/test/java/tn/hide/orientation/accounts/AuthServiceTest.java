package tn.hide.orientation.accounts;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Unit tests of AuthService: no web server, no database (the repository is a Mockito mock). */
class AuthServiceTest {
    private UserRepository users;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private AuthService auth;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0)); // save returns what it receives
        auth = new AuthService(users, encoder);
    }

    @Test
    void registerStoresBcryptHashNotThePassword() {
        Student s = auth.register("ali@test.tn", "password123");
        assertNotEquals("password123", s.getPasswordHash());
        assertTrue(s.getPasswordHash().startsWith("$2a$"));          // BCrypt format
        assertTrue(encoder.matches("password123", s.getPasswordHash()));
        assertNotNull(s.getConsentAt());                               // NFR-5
        assertNotNull(s.getCreatedAt());
    }

    @Test
    void sameInputGivesDifferentHashesBecauseOfRandomSalt() {
        String h1 = auth.register("a@test.tn", "password123").getPasswordHash();
        String h2 = auth.register("b@test.tn", "password123").getPasswordHash();
        assertNotEquals(h1, h2);
    }

    @Test
    void registerNormalizesEmail() {
        assertEquals("ali@test.tn", auth.register("  Ali@TEST.tn ", "password123").getEmail());
    }

    @Test
    void registerRejectsDuplicateEmailWhateverTheCase() {
        when(users.findByEmail("ali@test.tn")).thenReturn(Optional.of(new Student("ali@test.tn", "h", Instant.now())));
        assertThrows(IllegalArgumentException.class, () -> auth.register("ALI@test.tn", "password123"));
        verify(users, never()).save(any());
    }

    @Test
    void registerRejectsShortPassword() {
        assertThrows(IllegalArgumentException.class, () -> auth.register("ali@test.tn", "1234567"));
        verify(users, never()).save(any());
    }

    @Test
    void authenticateGivesTokenWithRoleStudentOrAdmin() {
        when(users.findByEmail("s@test.tn")).thenReturn(Optional.of(new Student("s@test.tn", encoder.encode("password123"), Instant.now())));
        when(users.findByEmail("a@test.tn")).thenReturn(Optional.of(new Admin("a@test.tn", encoder.encode("admin1234"))));
        Authentication s = auth.authenticate(" S@Test.tn", "password123");
        assertTrue(s.isAuthenticated());
        assertEquals("s@test.tn", s.getName());
        assertEquals("ROLE_STUDENT", s.getAuthorities().iterator().next().getAuthority());
        assertEquals("ROLE_ADMIN", auth.authenticate("a@test.tn", "admin1234").getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void authenticateRejectsWrongPassword() {
        when(users.findByEmail("s@test.tn")).thenReturn(Optional.of(new Student("s@test.tn", encoder.encode("password123"), Instant.now())));
        assertThrows(BadCredentialsException.class, () -> auth.authenticate("s@test.tn", "wrong-pass"));
    }

    @Test
    void authenticateGivesSameErrorForUnknownEmail() {
        when(users.findByEmail(any())).thenReturn(Optional.empty());
        BadCredentialsException e = assertThrows(BadCredentialsException.class, () -> auth.authenticate("nobody@test.tn", "x"));
        assertEquals("Identifiants incorrects.", e.getMessage());
    }

    @Test
    void verifyPasswordComparesWithTheHash() {
        Student s = new Student("s@test.tn", encoder.encode("password123"), Instant.now());
        assertTrue(s.verifyPassword("password123", encoder));
        assertFalse(s.verifyPassword("Password123", encoder));
        assertFalse(s.verifyPassword(null, encoder));
    }
}
