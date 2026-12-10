package de.mervekardes.backend.security;

import de.mervekardes.backend.TestcontainersConfiguration;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static de.mervekardes.backend.security.CsrfTestSupport.csrfCookieAndHeader;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Tests run with the default "dev" profile, so the demo accounts of DemoDataSeeder exist.
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthControllerIntegrationTest {

    private static final String TENANT = "ayse.demir@lindenhof.example";
    private static final String MANAGER = "sabine.weber@lindenhof.example";
    private static final String CRAFTSMAN = "max.schmidt@glaserei-schmidt.example";

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.seed.demo-password}")
    private String demoPassword;

    // POST /api/auth/login

    @Test
    void login_asTenant_returnsUserWithApartmentAndBuilding() throws Exception {
        login(TENANT, demoPassword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(TENANT))
                .andExpect(jsonPath("$.fullName").value("Ayşe Demir"))
                .andExpect(jsonPath("$.role").value("TENANT"))
                .andExpect(jsonPath("$.apartmentNumber").value("3B"))
                .andExpect(jsonPath("$.buildingName").value("Haus 7"))
                .andExpect(jsonPath("$.companyName").isEmpty())
                .andExpect(jsonPath("$.trade").isEmpty());
    }

    @Test
    void login_asCraftsman_returnsCompanyAndTrade() throws Exception {
        login(CRAFTSMAN, demoPassword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("CRAFTSMAN"))
                .andExpect(jsonPath("$.companyName").value("Glaserei Schmidt"))
                .andExpect(jsonPath("$.trade").value("GLAZIER"))
                .andExpect(jsonPath("$.apartmentId").isEmpty());
    }

    @Test
    void login_ignoresCaseOfEmail() throws Exception {
        login("Sabine.Weber@Lindenhof.example", demoPassword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(MANAGER))
                .andExpect(jsonPath("$.role").value("MANAGER"));
    }

    // Session fixation: a session id known before login must not be valid after login.
    @Test
    void login_withExistingSession_changesSessionId() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String idBeforeLogin = session.getId();

        mockMvc.perform(post("/api/auth/login")
                        .session(session)
                        .with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(TENANT, demoPassword)))
                .andExpect(status().isOk());

        assertThat(session.getId()).isNotEqualTo(idBeforeLogin);
    }

    @Test
    void login_withWrongPassword_returns401InvalidCredentials() throws Exception {
        login(TENANT, "wrong-password")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    // Same answer as a wrong password, so nobody can find out which e-mails exist.
    @Test
    void login_withUnknownEmail_returns401InvalidCredentials() throws Exception {
        login("nobody@lindenhof.example", demoPassword)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void login_withBlankEmail_returns400ValidationFailed() throws Exception {
        login(" ", demoPassword)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void login_withoutCsrfToken_returns403() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(TENANT, demoPassword)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    // GET /api/auth/me

    @Test
    void me_afterLogin_returnsUserFromSession() throws Exception {
        MockHttpSession session = loginAndGetSession(TENANT);

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(TENANT))
                .andExpect(jsonPath("$.role").value("TENANT"));
    }

    @Test
    @WithMockUser(username = MANAGER)
    void me_asManager_returnsUserWithoutApartmentAndCompany() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Sabine Weber"))
                .andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.apartmentId").isEmpty())
                .andExpect(jsonPath("$.companyName").isEmpty());
    }

    @Test
    void me_withoutLogin_returns401Unauthorized() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    // The session belongs to a user that no longer exists in the database.
    @Test
    @WithMockUser(username = "deleted@lindenhof.example")
    void me_withUnknownUser_returns404() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
    }

    // POST /api/auth/logout

    // Uses the CSRF token like the frontend does: read the XSRF-TOKEN cookie, send it back as X-XSRF-TOKEN header.
    @Test
    void logout_withCsrfHeaderFromCookie_endsSession() throws Exception {
        MockHttpSession session = loginAndGetSession(TENANT);
        Cookie csrfCookie = mockMvc.perform(get("/api/auth/me").session(session))
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(csrfCookie).isNotNull();

        mockMvc.perform(post("/api/auth/logout")
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfCookie.getValue()))
                .andExpect(status().isNoContent());

        assertThat(session.isInvalid()).isTrue();
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    // GET /api/auth/csrf

    @Test
    void csrf_withoutLogin_returns204AndSetsCsrfCookie() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void loginAfterLogout_worksWithFreshCsrfToken() throws Exception {
        MockHttpSession session = loginAndGetSession(TENANT);
        mockMvc.perform(post("/api/auth/logout").session(session).with(csrfCookieAndHeader()))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("XSRF-TOKEN", 0));

        Cookie freshCookie = mockMvc.perform(get("/api/auth/csrf"))
                .andReturn().getResponse().getCookie("XSRF-TOKEN");
        assertThat(freshCookie).isNotNull();

        mockMvc.perform(post("/api/auth/login")
                        .cookie(freshCookie)
                        .header("X-XSRF-TOKEN", freshCookie.getValue())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(TENANT, demoPassword)))
                .andExpect(status().isOk());
    }

    // Security rules (SecurityConfig)

    @Test
    void apiRequest_withoutLogin_returns401() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void anyRequest_setsCsrfCookieForTheFrontend() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .with(csrfCookieAndHeader())
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginBody(email, password)));
    }

    private MockHttpSession loginAndGetSession(String email) throws Exception {
        MockHttpSession session = (MockHttpSession) login(email, demoPassword)
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
        assertThat(session).isNotNull();
        return session;
    }

    private static String loginBody(String email, String password) {
        return """
                { "email": "%s", "password": "%s" }
                """.formatted(email, password);
    }
}
