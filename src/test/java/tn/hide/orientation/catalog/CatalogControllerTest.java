package tn.hide.orientation.catalog;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class CatalogControllerTest {
    private CatalogService catalog;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        catalog = mock(CatalogService.class);
        mvc = MockMvcBuilders.standaloneSetup(new CatalogController(catalog)).build();
    }

    @Test
    void invalidLevelGivesAFrenchBadRequestAndNoSearch() throws Exception {
        mvc.perform(get("/catalog").param("level", "BOGUS"))
            .andExpect(status().isBadRequest())
            .andExpect(content().encoding(StandardCharsets.UTF_8))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Valeur invalide pour le paramètre « level »")));
        verify(catalog, never()).search(org.mockito.ArgumentMatchers.any());
    }
}
