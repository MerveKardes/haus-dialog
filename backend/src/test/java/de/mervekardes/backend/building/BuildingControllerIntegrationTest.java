package de.mervekardes.backend.building;

import de.mervekardes.backend.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(username = "sabine.weber@lindenhof.example", roles = "MANAGER")
class BuildingControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getBuildings_returnsAllBuildingsInCreationOrder() throws Exception {
        mockMvc.perform(get("/api/buildings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(22)))
                .andExpect(jsonPath("$[0].id").isNumber())
                .andExpect(jsonPath("$[0].name").value("Haus 1"))
                .andExpect(jsonPath("$[1].name").value("Haus 2"))
                .andExpect(jsonPath("$[9].name").value("Haus 10"))
                .andExpect(jsonPath("$[0].address").doesNotExist());
    }

    @Test
    @WithMockUser(username = "ayse.demir@lindenhof.example", roles = "TENANT")
    void getBuildings_asTenant_returns403() throws Exception {
        mockMvc.perform(get("/api/buildings"))
                .andExpect(status().isForbidden());
    }
}
