package de.mervekardes.backend.common.web;

import de.mervekardes.backend.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Uses src/test/resources/static/index.html as a stand-in for the React build.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SpaForwardingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    // Spring Boot's welcome page forwards "/" to index.html; MockMvc does not follow forwards.
    @Test
    void rootPath_forwardsToIndexHtml() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
    }

    @Test
    void frontendRoute_returnsIndexHtml() throws Exception {
        mockMvc.perform(get("/meldungen"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("spa-index")));
    }

    @Test
    void nestedFrontendRoute_returnsIndexHtml() throws Exception {
        mockMvc.perform(get("/meldungen/5"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("spa-index")));
    }

    @Test
    void existingStaticFile_isServedDirectly() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("spa-index")));
    }

    @Test
    void missingFileWithExtension_returns404() throws Exception {
        mockMvc.perform(get("/assets/missing.js"))
                .andExpect(status().isNotFound());
    }

    // The frontend tests above run without login: static files are public.

    @Test
    @WithMockUser(roles = "MANAGER")
    void unknownApiPath_returns403JsonInsteadOfIndexHtml() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    @WithMockUser(username = "sabine.weber@lindenhof.example", roles = "MANAGER")
    void apiEndpoint_stillReturnsJson() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }
}
