package de.mervekardes.backend.user;

import de.mervekardes.backend.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(username = "sabine.weber@lindenhof.example", roles = "MANAGER")
class CraftsmanControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getCraftsmen_withoutTrade_returnsAllCraftsmenSortedByCompany() throws Exception {
        mockMvc.perform(get("/api/craftsmen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[*].companyName", contains(
                        "Elektro Wagner",
                        "Glaserei Schmidt",
                        "Hausmeisterservice Berger",
                        "Heizungsbau Novák",
                        "Sanitär Yılmaz")));
    }

    @Test
    void getCraftsmen_withTrade_returnsOnlyThatTrade() throws Exception {
        mockMvc.perform(get("/api/craftsmen").param("trade", "GLAZIER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].fullName").value("Max Schmidt"))
                .andExpect(jsonPath("$[0].companyName").value("Glaserei Schmidt"))
                .andExpect(jsonPath("$[0].trade").value("GLAZIER"))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());
    }

    @Test
    void getCraftsmen_withTradeWithoutCraftsmen_returnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/craftsmen").param("trade", "OTHER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void getCraftsmen_withInvalidTrade_returns400() throws Exception {
        mockMvc.perform(get("/api/craftsmen").param("trade", "ASTRONAUT"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }
}
