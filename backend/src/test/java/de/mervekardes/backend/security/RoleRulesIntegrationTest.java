package de.mervekardes.backend.security;

import de.mervekardes.backend.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import static de.mervekardes.backend.security.CsrfTestSupport.csrfCookieAndHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RoleRulesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest(name = "{0} {1} {2} -> 403")
    @CsvSource(delimiter = '|', textBlock = """
            MANAGER   | POST   | /api/tickets
            CRAFTSMAN | POST   | /api/tickets
            MANAGER   | PUT    | /api/tickets/1
            CRAFTSMAN | PUT    | /api/tickets/1
            TENANT    | PATCH  | /api/tickets/1/assignee
            CRAFTSMAN | PATCH  | /api/tickets/1/assignee
            TENANT    | PATCH  | /api/tickets/1/status
            TENANT    | PATCH  | /api/tickets/1/appointment
            TENANT    | PUT    | /api/tickets/1/appointment-proposals
            TENANT    | GET    | /api/craftsmen
            CRAFTSMAN | GET    | /api/craftsmen
            CRAFTSMAN | GET    | /api/announcements
            TENANT    | POST   | /api/announcements
            CRAFTSMAN | POST   | /api/announcements
            TENANT    | PUT    | /api/announcements/1
            TENANT    | DELETE | /api/announcements/1
            MANAGER   | POST   | /api/announcements/1
            MANAGER   | PUT    | /api/announcements
            MANAGER   | DELETE | /api/announcements
            CRAFTSMAN | GET    | /api/posts
            CRAFTSMAN | POST   | /api/posts
            CRAFTSMAN | GET    | /api/posts/1/comments
            CRAFTSMAN | POST   | /api/posts/1/comments
            CRAFTSMAN | PATCH  | /api/posts/1/close
            MANAGER   | GET    | /api/rent-account/me
            CRAFTSMAN | GET    | /api/rent-account/me
            TENANT    | GET    | /api/rent-account/1
            CRAFTSMAN | GET    | /api/rent-account/1
            TENANT    | POST   | /api/rent-charges/generate
            CRAFTSMAN | POST   | /api/rent-charges/generate
            TENANT    | POST   | /api/payments
            CRAFTSMAN | POST   | /api/payments
            TENANT    | GET    | /api/buildings
            CRAFTSMAN | GET    | /api/buildings
            TENANT    | GET    | /api/buildings/1/apartments
            CRAFTSMAN | GET    | /api/buildings/1/apartments
            MANAGER   | GET    | /api/not-in-the-table
            """)
    void forbiddenRole_returns403WithErrorResponse(String role, String method, String url) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), url)
                        .with(user("test@lindenhof.example").roles(role))
                        .with(csrfCookieAndHeader()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @ParameterizedTest(name = "{0} {1} {2} -> allowed")
    @CsvSource(delimiter = '|', textBlock = """
            TENANT    | GET    | /api/tickets
            MANAGER   | GET    | /api/tickets
            CRAFTSMAN | GET    | /api/tickets
            TENANT    | GET    | /api/tickets/1
            MANAGER   | GET    | /api/tickets/1
            CRAFTSMAN | GET    | /api/tickets/1
            TENANT    | POST   | /api/tickets
            TENANT    | PUT    | /api/tickets/1
            MANAGER   | PATCH  | /api/tickets/1/assignee
            MANAGER   | PATCH  | /api/tickets/1/status
            CRAFTSMAN | PATCH  | /api/tickets/1/status
            MANAGER   | PATCH  | /api/tickets/1/appointment
            CRAFTSMAN | PATCH  | /api/tickets/1/appointment
            MANAGER   | PUT    | /api/tickets/1/appointment-proposals
            CRAFTSMAN | PUT    | /api/tickets/1/appointment-proposals
            TENANT    | GET    | /api/tickets/1/comments
            MANAGER   | GET    | /api/tickets/1/comments
            CRAFTSMAN | GET    | /api/tickets/1/comments
            TENANT    | POST   | /api/tickets/1/comments
            MANAGER   | POST   | /api/tickets/1/comments
            CRAFTSMAN | POST   | /api/tickets/1/comments
            MANAGER   | GET    | /api/craftsmen
            TENANT    | GET    | /api/announcements
            MANAGER   | GET    | /api/announcements
            MANAGER   | POST   | /api/announcements
            MANAGER   | PUT    | /api/announcements/1
            MANAGER   | DELETE | /api/announcements/1
            TENANT    | GET    | /api/posts
            MANAGER   | GET    | /api/posts
            TENANT    | POST   | /api/posts
            MANAGER   | POST   | /api/posts
            TENANT    | GET    | /api/posts/1/comments
            MANAGER   | POST   | /api/posts/1/comments
            TENANT    | PATCH  | /api/posts/1/close
            MANAGER   | PATCH  | /api/posts/1/close
            TENANT    | GET    | /api/rent-account/me
            MANAGER   | GET    | /api/rent-account/1
            MANAGER   | POST   | /api/rent-charges/generate
            MANAGER   | POST   | /api/payments
            MANAGER   | GET    | /api/buildings
            MANAGER   | GET    | /api/buildings/1/apartments
            """)
    void allowedRole_passesRoleCheck(String role, String method, String url) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), url)
                        .with(user("test@lindenhof.example").roles(role))
                        .with(csrfCookieAndHeader()))
                .andExpect(notRejectedBySecurity());
    }

    @Test
    void unknownApiPath_withoutLogin_returns401() throws Exception {
        mockMvc.perform(get("/api/not-in-the-table"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    private static ResultMatcher notRejectedBySecurity() {
        return result -> assertThat(result.getResponse().getStatus()).isNotIn(401, 403);
    }
}
