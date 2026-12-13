package tn.hide.orientation.accounts;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Integration tests: the whole application + the real Spring Security filter chain,
 * with an in-memory database (the demo file database in ./data is not touched).
 * Seed accounts: student@demo.tn / student123, admin@demo.tn / admin123.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:securitytest;DB_CLOSE_DELAY=-1;NON_KEYWORDS=YEAR")
class SecurityAccessTest {
    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(SecurityMockMvcConfigurers.springSecurity()).build();
    }

    // ---------- public pages ----------
    @Test void loginAndRegisterArePublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/register")).andExpect(status().isOk());
    }

    // ---------- start page: "/" sends each visitor to the right place ----------
    @Test void homeSendsAnonymousVisitorToLogin() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
    }

    @Test @WithMockUser(roles = "STUDENT")
    void homeSendsStudentToProfile() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/profile"));
    }

    @Test @WithMockUser(roles = "ADMIN")
    void homeSendsAdminToOpportunityManagement() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/admin/opportunities"));
    }

    // ---------- authentication (FR-1.2) ----------
    private org.springframework.test.web.servlet.ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/login").with(csrf()).param("email", email).param("password", password));
    }

    @Test void correctPasswordLogsIn() throws Exception {
        login("student@demo.tn", "student123")
           .andExpect(authenticated().withRoles("STUDENT")).andExpect(redirectedUrl("/"));
        login("admin@demo.tn", "admin123").andExpect(authenticated().withRoles("ADMIN"));
    }

    @Test void sessionKeepsTheUserLoggedIn() throws Exception {
        MockHttpSession session = (MockHttpSession) login("STUDENT@demo.tn", "student123")
            .andReturn().getRequest().getSession();
        // next request with the same session: the student rule lets it through (404 = no page yet, not 302/403)
        mvc.perform(get("/student/profile").session(session)).andExpect(status().isNotFound());
        mvc.perform(get("/admin/opportunities").session(session)).andExpect(status().isForbidden());
    }

    @Test void wrongPasswordIsRejected() throws Exception {
        login("student@demo.tn", "wrong-password")
           .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
    }

    @Test void unknownEmailGivesSameErrorAsWrongPassword() throws Exception {
        login("nobody@demo.tn", "whatever1")
           .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
    }

    @Test void loginWithoutCsrfTokenIsRefused() throws Exception {
        mvc.perform(post("/login").param("email", "student@demo.tn").param("password", "student123"))
           .andExpect(status().isForbidden());
    }

    // ---------- authorization (role-based access) ----------
    @Test void anonymousIsSentToLogin() throws Exception {
        mvc.perform(get("/student/profile")).andExpect(status().is3xxRedirection())
           .andExpect(redirectedUrl("/login"));
        mvc.perform(get("/admin/opportunities")).andExpect(status().is3xxRedirection())
           .andExpect(redirectedUrl("/login"));
    }

    @Test @WithMockUser(roles = "STUDENT")
    void studentCannotOpenAdminPages() throws Exception {
        mvc.perform(get("/admin/opportunities")).andExpect(status().isForbidden());
    }

    @Test @WithMockUser(roles = "ADMIN")
    void adminCannotOpenStudentPages() throws Exception {
        mvc.perform(get("/student/profile")).andExpect(status().isForbidden());
    }

    @Test @WithMockUser(roles = "STUDENT")
    void studentPassesTheStudentRule() throws Exception {
        // No page exists yet at this URL, so 404 (not 403) proves the security rule let the request through.
        mvc.perform(get("/student/profile")).andExpect(status().isNotFound());
    }

    // ---------- registration (FR-1.1, input validation, NFR-5) ----------
    @Test void validRegistrationCreatesStudentWithHashedPassword() throws Exception {
        mvc.perform(post("/register").with(csrf())
                .param("email", "New.Student@Test.tn").param("password", "password123").param("consent", "true"))
           .andExpect(redirectedUrl("/login?registered"));
        User u = users.findByEmail("new.student@test.tn").orElseThrow();
        assertTrue(u instanceof Student);
        assertTrue(u.getPasswordHash().startsWith("$2a$"));
        assertNotNull(u.getConsentAt());
    }

    @Test void invalidRegistrationIsRefusedOnTheServer() throws Exception {
        mvc.perform(post("/register").with(csrf())
                .param("email", "not-an-email").param("password", "123").param("consent", "true"))
           .andExpect(status().isOk()).andExpect(view().name("register"))
           .andExpect(model().attributeHasFieldErrors("form", "email", "password"));
        assertTrue(users.findByEmail("not-an-email").isEmpty());
    }

    @Test void registrationWithoutConsentIsRefused() throws Exception {
        mvc.perform(post("/register").with(csrf())
                .param("email", "noconsent@test.tn").param("password", "password123"))
           .andExpect(model().attributeHasFieldErrors("form", "consent"));
        assertTrue(users.findByEmail("noconsent@test.tn").isEmpty());
    }

    @Test void duplicateEmailIsRefused() throws Exception {
        mvc.perform(post("/register").with(csrf())
                .param("email", "STUDENT@demo.tn").param("password", "password123").param("consent", "true"))
           .andExpect(model().attributeHasFieldErrors("form", "email"));
    }

    @Test void registrationWithoutCsrfTokenIsRefused() throws Exception {
        mvc.perform(post("/register")
                .param("email", "csrf@test.tn").param("password", "password123").param("consent", "true"))
           .andExpect(status().isForbidden());
        assertTrue(users.findByEmail("csrf@test.tn").isEmpty());
    }
}
