package tn.hide.orientation.engagement;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tn.hide.orientation.accounts.AuthService;
import tn.hide.orientation.accounts.Student;
import tn.hide.orientation.catalog.CatalogService;
import tn.hide.orientation.catalog.Level;
import tn.hide.orientation.catalog.Opportunity;
import tn.hide.orientation.catalog.OpportunityForm;

/**
 * Real database (in memory), real repositories: the wish list page must render an item whose opportunity
 * has a provider. With mocked repositories this failed unnoticed (LazyInitializationException on provider.name).
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:wishlistpage;DB_CLOSE_DELAY=-1;NON_KEYWORDS=YEAR")
class WishlistPageIntegrationTest {
    private static final String EMAIL = "wishlist-page@etu.tn";

    @Autowired WebApplicationContext context;
    @Autowired AuthService auth;
    @Autowired CatalogService catalog;
    @Autowired WishlistService wishlist;
    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    @WithMockUser(username = EMAIL, roles = "STUDENT")
    void wishlistPageShowsTheProviderNameOfAnItem() throws Exception {
        Student student = auth.register(EMAIL, "password123");
        OpportunityForm form = new OpportunityForm();
        form.setType("TRAINING");
        form.setTitle("Stage de test wishlist");
        form.setLevel(Level.TRAINING);
        form.setProviderName("Fournisseur de test");
        form.setDeadline(LocalDate.now().plusMonths(1));
        Opportunity o = catalog.create(form, true);
        wishlist.add(student.getId(), o.getId());

        mvc.perform(get("/wishlist"))
           .andExpect(status().isOk())
           .andExpect(content().string(containsString("Stage de test wishlist")))
           .andExpect(content().string(containsString("Fournisseur de test")));
    }
}
