package de.mervekardes.backend.ticket;

import de.mervekardes.backend.TestcontainersConfiguration;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static de.mervekardes.backend.security.CsrfTestSupport.csrfCookieAndHeader;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(username = TicketCommentControllerIntegrationTest.TENANT, roles = "TENANT")
class TicketCommentControllerIntegrationTest {

    static final String TENANT = "ayse.demir@lindenhof.example";
    static final String OTHER_TENANT = "jonas.becker@lindenhof.example";
    static final String MANAGER = "sabine.weber@lindenhof.example";
    static final String CRAFTSMAN = "max.schmidt@glaserei-schmidt.example";
    static final String OTHER_CRAFTSMAN = "emre.yilmaz@sanitaer-yilmaz.example";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TicketCommentRepository ticketCommentRepository;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    private Ticket ticket;

    @BeforeEach
    void setUp() {
        ticketCommentRepository.deleteAll();
        ticketRepository.deleteAll();

        Ticket newTicket = new Ticket("Fenster kaputt", "Glas hat einen Riss", TicketCategory.WINDOWS_DOORS,
                TicketLocation.APARTMENT);
        newTicket.setCreatedBy(user(TENANT));
        newTicket.setApartment(user(TENANT).getApartment());
        newTicket.setStatus(TicketStatus.IN_PROGRESS);
        newTicket.setAssignee(user(CRAFTSMAN));
        ticket = ticketRepository.save(newTicket);
    }

    // POST /api/tickets/{id}/comments

    @Test
    void addComment_asOwner_returns201WithAuthor() throws Exception {
        mockMvc.perform(post("/api/tickets/{id}/comments", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentJson("Ich bin ab 9 Uhr zu Hause")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.body").value("Ich bin ab 9 Uhr zu Hause"))
                .andExpect(jsonPath("$.authorId").value(user(TENANT).getId()))
                .andExpect(jsonPath("$.authorName").value("Ayşe Demir"))
                .andExpect(jsonPath("$.authorRole").value("TENANT"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        assertThat(ticketCommentRepository.count()).isEqualTo(1);
    }

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void addComment_asAssignedCraftsman_returnsCompanyName() throws Exception {
        mockMvc.perform(post("/api/tickets/{id}/comments", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentJson("Komme Donnerstag")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorName").value("Glaserei Schmidt"))
                .andExpect(jsonPath("$.authorRole").value("CRAFTSMAN"));
    }

    @Test
    void addComment_withBlankBody_returns400ValidationFailed() throws Exception {
        mockMvc.perform(post("/api/tickets/{id}/comments", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentJson(" ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("body: must not be blank"));

        assertThat(ticketCommentRepository.count()).isZero();
    }

    @Test
    void addComment_withTooLongBody_returns400ValidationFailed() throws Exception {
        mockMvc.perform(post("/api/tickets/{id}/comments", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentJson("a".repeat(1001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        assertThat(ticketCommentRepository.count()).isZero();
    }

    @Test
    void addComment_withMaxLengthBody_returns201() throws Exception {
        mockMvc.perform(post("/api/tickets/{id}/comments", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentJson("a".repeat(1000))))
                .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(username = OTHER_CRAFTSMAN, roles = "CRAFTSMAN")
    void addComment_asUnassignedCraftsman_returns403() throws Exception {
        mockMvc.perform(post("/api/tickets/{id}/comments", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentJson("Hallo")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TICKET_ACCESS_DENIED"));

        assertThat(ticketCommentRepository.count()).isZero();
    }

    @Test
    void addComment_withoutCsrfToken_returns403() throws Exception {
        mockMvc.perform(post("/api/tickets/{id}/comments", ticket.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(commentJson("Hallo")))
                .andExpect(status().isForbidden());

        assertThat(ticketCommentRepository.count()).isZero();
    }

    // GET /api/tickets/{id}/comments

    @Test
    void getComments_returnsOldestFirst() throws Exception {
        ticketCommentRepository.save(new TicketComment(ticket, user(TENANT), "Fenster ist kaputt"));
        ticketCommentRepository.save(new TicketComment(ticket, user(CRAFTSMAN), "Komme Donnerstag"));

        mockMvc.perform(get("/api/tickets/{id}/comments", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].body").value("Fenster ist kaputt"))
                .andExpect(jsonPath("$[0].authorName").value("Ayşe Demir"))
                .andExpect(jsonPath("$[1].body").value("Komme Donnerstag"))
                .andExpect(jsonPath("$[1].authorName").value("Glaserei Schmidt"));
    }

    @Test
    void getComments_returnsOnlyCommentsOfThatTicket() throws Exception {
        Ticket otherTicket = new Ticket("Tor klemmt", "Garagentor geht nicht auf", TicketCategory.OTHER,
                TicketLocation.GARAGE);
        otherTicket.setCreatedBy(user(TENANT));
        otherTicket = ticketRepository.save(otherTicket);
        ticketCommentRepository.save(new TicketComment(ticket, user(TENANT), "Fenster"));
        ticketCommentRepository.save(new TicketComment(otherTicket, user(TENANT), "Tor"));

        mockMvc.perform(get("/api/tickets/{id}/comments", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].body").value("Fenster"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void getComments_asManager_returns200() throws Exception {
        ticketCommentRepository.save(new TicketComment(ticket, user(TENANT), "Fenster ist kaputt"));

        mockMvc.perform(get("/api/tickets/{id}/comments", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @WithMockUser(username = OTHER_TENANT, roles = "TENANT")
    void getComments_asOtherTenant_returns403() throws Exception {
        mockMvc.perform(get("/api/tickets/{id}/comments", ticket.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TICKET_ACCESS_DENIED"));
    }

    @Test
    void getComments_ofUnknownTicket_returns404() throws Exception {
        mockMvc.perform(get("/api/tickets/{id}/comments", ticket.getId() + 1000))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
    }

    private static String commentJson(String body) {
        return "{ \"body\": \"" + body + "\" }";
    }

    private AppUser user(String email) {
        return appUserRepository.findByEmail(email).orElseThrow();
    }
}
