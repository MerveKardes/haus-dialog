package de.mervekardes.backend.ticket;

import de.mervekardes.backend.TestcontainersConfiguration;
import de.mervekardes.backend.building.BuildingRepository;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static de.mervekardes.backend.security.CsrfTestSupport.csrfCookieAndHeader;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(username = TicketControllerIntegrationTest.TENANT, roles = "TENANT")
class TicketControllerIntegrationTest {

    static final String TENANT = "ayse.demir@lindenhof.example";
    static final String OTHER_TENANT = "jonas.becker@lindenhof.example";
    static final String MANAGER = "sabine.weber@lindenhof.example";
    static final String CRAFTSMAN = "max.schmidt@glaserei-schmidt.example";
    static final String OTHER_CRAFTSMAN = "emre.yilmaz@sanitaer-yilmaz.example";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TicketCommentRepository ticketCommentRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private BuildingRepository buildingRepository;

    @BeforeEach
    void cleanDatabase() {
        ticketCommentRepository.deleteAll();
        ticketRepository.deleteAll();
    }

    // POST /api/tickets

    @Test
    void createTicket_returns201AndOpenTicket() throws Exception {
        String body = """
                {
                  "title": "Fenster kaputt",
                  "description": "Glas im Wohnzimmer hat einen Riss",
                  "category": "WINDOWS_DOORS",
                  "location": "APARTMENT"
                }
                """;

        mockMvc.perform(post("/api/tickets").with(csrfCookieAndHeader()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Fenster kaputt"))
                .andExpect(jsonPath("$.category").value("WINDOWS_DOORS"))
                .andExpect(jsonPath("$.location").value("APARTMENT"))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        AppUser tenant = user(TENANT);
        Ticket saved = ticketRepository.findAll().getFirst();
        assertThat(saved.getCreatedBy().getId()).isEqualTo(tenant.getId());
        assertThat(saved.getApartment().getId()).isEqualTo(tenant.getApartment().getId());
    }

    @Test
    void createTicket_withBlankTitle_returns400ValidationFailed() throws Exception {
        String body = """
                {
                  "title": " ",
                  "description": "Glas hat einen Riss",
                  "category": "WINDOWS_DOORS",
                  "location": "APARTMENT"
                }
                """;

        mockMvc.perform(post("/api/tickets").with(csrfCookieAndHeader()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("title: must not be blank"));

        assertThat(ticketRepository.count()).isZero();
    }

    @Test
    void createTicket_withUnknownCategory_returns400MalformedRequest() throws Exception {
        String body = """
                {
                  "title": "Fenster kaputt",
                  "description": "Glas hat einen Riss",
                  "category": "KAPUTT",
                  "location": "APARTMENT"
                }
                """;

        mockMvc.perform(post("/api/tickets").with(csrfCookieAndHeader()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    // GET /api/tickets

    @Test
    void getAllTickets_returnsNewestFirst() throws Exception {
        saveTicket("Alt", TicketStatus.OPEN);
        saveTicket("Neu", TicketStatus.OPEN);

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Neu"))
                .andExpect(jsonPath("$[1].title").value("Alt"));
    }

    @Test
    void getAllTickets_withStatus_returnsOnlyMatchingTickets() throws Exception {
        saveTicket("Offen", TicketStatus.OPEN);
        saveTicket("Erledigt", TicketStatus.DONE);

        mockMvc.perform(get("/api/tickets").param("status", "DONE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Erledigt"));
    }

    @Test
    void getAllTickets_asTenant_returnsOnlyOwnTickets() throws Exception {
        saveTicket("Meins", TicketStatus.OPEN);
        saveTicket("Vom Nachbarn", TicketStatus.OPEN, user(OTHER_TENANT));

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Meins"));
    }

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void getAllTickets_asCraftsman_returnsOnlyAssignedTickets() throws Exception {
        assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);
        assign(saveTicket("Rohr leckt", TicketStatus.IN_PROGRESS), OTHER_CRAFTSMAN);
        saveTicket("Nicht zugewiesen", TicketStatus.OPEN);

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Fenster kaputt"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void getAllTickets_asManager_returnsAllTickets() throws Exception {
        saveTicket("Meins", TicketStatus.OPEN);
        saveTicket("Vom Nachbarn", TicketStatus.OPEN, user(OTHER_TENANT));

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void getAllTickets_withCategory_returnsOnlyMatchingTickets() throws Exception {
        saveTicket("Heizung kalt", TicketCategory.HEATING, TicketLocation.APARTMENT, user(TENANT));
        saveTicket("Fenster kaputt", TicketCategory.WINDOWS_DOORS, TicketLocation.APARTMENT, user(TENANT));

        mockMvc.perform(get("/api/tickets").param("category", "HEATING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Heizung kalt"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void getAllTickets_withLocation_returnsOnlyMatchingTickets() throws Exception {
        saveTicket("Licht defekt", TicketCategory.ELECTRICAL, TicketLocation.GARAGE, user(TENANT));
        saveTicket("Tonne kaputt", TicketCategory.OTHER, TicketLocation.WASTE_AREA, user(TENANT));

        mockMvc.perform(get("/api/tickets").param("location", "WASTE_AREA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Tonne kaputt"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void getAllTickets_withBuildingId_returnsOnlyTicketsOfThatBuilding() throws Exception {
        saveTicket("Aus Haus 7", TicketStatus.OPEN, user(TENANT));
        saveTicket("Aus Haus 12", TicketStatus.OPEN, user(OTHER_TENANT));

        mockMvc.perform(get("/api/tickets").param("buildingId", String.valueOf(buildingId("Haus 7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Aus Haus 7"))
                .andExpect(jsonPath("$[0].buildingName").value("Haus 7"))
                .andExpect(jsonPath("$[0].apartmentNumber").value("3B"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void getAllTickets_withSeveralFilters_combinesThem() throws Exception {
        Ticket match = saveTicket("Treffer", TicketCategory.HEATING, TicketLocation.APARTMENT, user(TENANT));
        saveTicket("Falscher Ort", TicketCategory.HEATING, TicketLocation.BASEMENT, user(TENANT));
        saveTicket("Falsches Haus", TicketCategory.HEATING, TicketLocation.APARTMENT, user(OTHER_TENANT));
        Ticket done = saveTicket("Erledigt", TicketCategory.HEATING, TicketLocation.APARTMENT, user(TENANT));
        done.setStatus(TicketStatus.DONE);
        ticketRepository.save(done);

        mockMvc.perform(get("/api/tickets")
                        .param("status", "OPEN")
                        .param("category", "HEATING")
                        .param("location", "APARTMENT")
                        .param("buildingId", String.valueOf(buildingId("Haus 7"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(match.getId()));
    }

    @Test
    void getAllTickets_asTenantWithOtherBuilding_stillReturnsOnlyOwnTickets() throws Exception {
        saveTicket("Meins", TicketStatus.OPEN);
        saveTicket("Vom Nachbarn", TicketStatus.OPEN, user(OTHER_TENANT));

        mockMvc.perform(get("/api/tickets").param("buildingId", String.valueOf(buildingId("Haus 12"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void getAllTickets_withUnknownCategory_returns400MalformedRequest() throws Exception {
        mockMvc.perform(get("/api/tickets").param("category", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void getAllTickets_withUnknownStatus_returns400MalformedRequest() throws Exception {
        mockMvc.perform(get("/api/tickets").param("status", "XYZ"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    // GET /api/tickets/{id}

    @Test
    void getTicket_returnsTicket() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticket.getId()))
                .andExpect(jsonPath("$.title").value("Fenster kaputt"));
    }

    @Test
    @WithMockUser(username = OTHER_TENANT, roles = "TENANT")
    void getTicket_ofOtherTenant_returns403TicketAccessDenied() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TICKET_ACCESS_DENIED"));
    }

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void getTicket_asAssignedCraftsman_returnsTicket() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fenster kaputt"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void getTicket_asManager_returnsAnyTicket() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fenster kaputt"));
    }

    @Test
    void getTicket_withUnknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/tickets/{id}", 999999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Ticket 999999 not found"));
    }

    // PUT /api/tickets/{id}

    @Test
    void updateTicket_asOwnerWhileOpen_returns200AndSavesChanges() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);
        Instant createdAt = ticket.getCreatedAt();
        Instant updatedAt = ticket.getUpdatedAt();

        mockMvc.perform(put("/api/tickets/{id}", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Fenster im Bad kaputt")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fenster im Bad kaputt"))
                .andExpect(jsonPath("$.description").value("Scheibe hat einen Sprung"))
                .andExpect(jsonPath("$.category").value("WINDOWS_DOORS"))
                .andExpect(jsonPath("$.location").value("APARTMENT"))
                .andExpect(jsonPath("$.status").value("OPEN"));

        Ticket saved = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(saved.getTitle()).isEqualTo("Fenster im Bad kaputt");
        assertThat(saved.getCreatedAt()).isEqualTo(createdAt);
        assertThat(saved.getUpdatedAt()).isAfter(updatedAt);
    }

    @Test
    @WithMockUser(username = OTHER_TENANT, roles = "TENANT")
    void updateTicket_ofOtherTenant_returns403AndKeepsTicket() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(put("/api/tickets/{id}", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Fremd geändert")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TICKET_ACCESS_DENIED"));

        assertThat(ticketRepository.findById(ticket.getId()).orElseThrow().getTitle()).isEqualTo("Fenster kaputt");
    }

    @ParameterizedTest
    @CsvSource({"IN_PROGRESS", "DONE"})
    void updateTicket_whenNotOpen_returns400TicketNotEditable(TicketStatus status) throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", status);

        mockMvc.perform(put("/api/tickets/{id}", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Zu spät geändert")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_EDITABLE"));

        assertThat(ticketRepository.findById(ticket.getId()).orElseThrow().getTitle()).isEqualTo("Fenster kaputt");
    }

    @Test
    void updateTicket_withBlankTitle_returns400ValidationFailed() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(put("/api/tickets/{id}", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson(" ")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("title: must not be blank"));
    }

    @Test
    void updateTicket_withUnknownId_returns404() throws Exception {
        mockMvc.perform(put("/api/tickets/{id}", 999999).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson("Fenster kaputt")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
    }

    // PATCH /api/tickets/{id}/status

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_toDoneAsManager_setsDoneAt() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DONE" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.doneAt").isNotEmpty())
                .andExpect(jsonPath("$.assignee.companyName").value("Glaserei Schmidt"));

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(TicketStatus.DONE);
        assertThat(updated.getDoneAt()).isNotNull();
        assertThat(updated.getUpdatedAt()).isAfter(ticket.getUpdatedAt());
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_toInProgress_returns400AndKeepsStatus() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "IN_PROGRESS" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

        assertThat(ticketRepository.findById(ticket.getId()).orElseThrow().getStatus())
                .isEqualTo(TicketStatus.OPEN);
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_openPaymentTicketToDoneAsManager_returns200() throws Exception {
        Ticket ticket = saveTicket("Miete August", TicketStatus.OPEN);
        ticket.setCategory(TicketCategory.PAYMENT);
        ticketRepository.save(ticket);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DONE", "reason": "Zahlung am 03.08. gebucht" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.doneAt").isNotEmpty())
                .andExpect(jsonPath("$.assignee").isEmpty());
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_openTicketToDoneWithoutReason_returns400CloseReasonRequired() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DONE" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CLOSE_REASON_REQUIRED"));

        assertThat(ticketRepository.findById(ticket.getId()).orElseThrow().getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticketCommentRepository.count()).isZero();
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_openTicketToDoneWithReason_closesItAndAddsTheReasonAsComment() throws Exception {
        Ticket ticket = saveTicket("Licht im Treppenhaus", TicketStatus.OPEN);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DONE", "reason": "Doppelt gemeldet, siehe Meldung Nr. 19" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.doneAt").isNotEmpty())
                .andExpect(jsonPath("$.assignee").isEmpty())
                .andExpect(jsonPath("$.assignedAt").isEmpty());

        mockMvc.perform(get("/api/tickets/{id}/comments", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].body").value("Doppelt gemeldet, siehe Meldung Nr. 19"))
                .andExpect(jsonPath("$[0].authorRole").value("MANAGER"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_withTooLongReason_returns400ValidationFailed() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);
        String body = "{ \"status\": \"DONE\", \"reason\": \"" + "x".repeat(1001) + "\" }";

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_reopenAsManager_clearsAssignment() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.DONE), CRAFTSMAN);
        Instant assignedAt = Instant.parse("2026-12-10T08:00:00Z");
        ticket.setAssignedAt(assignedAt);
        ticket.setAppointmentFrom(assignedAt.plusSeconds(86_400));
        ticket.setAppointmentTo(assignedAt.plusSeconds(97_200));
        ticket.setDoneAt(assignedAt.plusSeconds(100_000));
        Instant proposalStart = Instant.now().plus(Duration.ofDays(3));
        ticket.getProposals().add(
                new AppointmentProposal(ticket, proposalStart, proposalStart.plus(Duration.ofHours(3))));
        ticketRepository.save(ticket);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "OPEN" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.assignee").isEmpty())
                .andExpect(jsonPath("$.assignedAt").isEmpty())
                .andExpect(jsonPath("$.doneAt").isEmpty())
                .andExpect(jsonPath("$.proposals").isEmpty());

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(updated.getAssignee()).isNull();
        assertThat(updated.getAssignedAt()).isNull();
        assertThat(updated.getAppointmentFrom()).isNull();
        assertThat(updated.getAppointmentTo()).isNull();
        assertThat(updated.getDoneAt()).isNull();
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_withUnknownId_returns404() throws Exception {
        mockMvc.perform(patch("/api/tickets/{id}/status", 999999).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DONE" }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void updateStatus_withoutStatus_returns400ValidationFailed() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("status: must not be null"));
    }

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void updateStatus_asAssignedCraftsman_changesStatus() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DONE" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.doneAt").isNotEmpty());

        assertThat(ticketRepository.findById(ticket.getId()).orElseThrow().getStatus())
                .isEqualTo(TicketStatus.DONE);
    }

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void updateStatus_reopenAsCraftsman_returns400AndKeepsStatus() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.DONE), CRAFTSMAN);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "OPEN" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));

        Ticket unchanged = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(unchanged.getStatus()).isEqualTo(TicketStatus.DONE);
        assertThat(unchanged.getAssignee()).isNotNull();
    }

    @Test
    @WithMockUser(username = OTHER_CRAFTSMAN, roles = "CRAFTSMAN")
    void updateStatus_asUnassignedCraftsman_returns403AndKeepsStatus() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);

        mockMvc.perform(patch("/api/tickets/{id}/status", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "DONE" }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TICKET_ACCESS_DENIED"));

        assertThat(ticketRepository.findById(ticket.getId()).orElseThrow().getStatus())
                .isEqualTo(TicketStatus.IN_PROGRESS);
    }

    // PATCH /api/tickets/{id}/assignee

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void assignCraftsman_setsAssigneeAndInProgress() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);
        AppUser glazier = user(CRAFTSMAN);

        mockMvc.perform(patch("/api/tickets/{id}/assignee", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "craftsmanId": %d }
                                """.formatted(glazier.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.assignee.id").value(glazier.getId()))
                .andExpect(jsonPath("$.assignee.companyName").value("Glaserei Schmidt"))
                .andExpect(jsonPath("$.assignee.trade").value("GLAZIER"))
                .andExpect(jsonPath("$.assignedAt").isNotEmpty());

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(updated.getAssignee().getId()).isEqualTo(glazier.getId());
        assertThat(updated.getAssignedAt()).isNotNull();
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void assignCraftsman_withoutCraftsmanId_returns400ValidationFailed() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(patch("/api/tickets/{id}/assignee", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("craftsmanId: must not be null"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void assignCraftsman_toTenant_returns400AndKeepsTicketOpen() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(patch("/api/tickets/{id}/assignee", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "craftsmanId": %d }
                                """.formatted(user(OTHER_TENANT).getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ASSIGNEE"));

        Ticket unchanged = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertThat(unchanged.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(unchanged.getAssignee()).isNull();
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void assignCraftsman_toPaymentTicket_returns400() throws Exception {
        Ticket ticket = saveTicket("Miete August", TicketStatus.OPEN);
        ticket.setCategory(TicketCategory.PAYMENT);
        ticketRepository.save(ticket);

        mockMvc.perform(patch("/api/tickets/{id}/assignee", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "craftsmanId": %d }
                                """.formatted(user(CRAFTSMAN).getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PAYMENT_TICKET_NOT_ASSIGNABLE"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void assignCraftsman_withUnknownTicket_returns404() throws Exception {
        mockMvc.perform(patch("/api/tickets/{id}/assignee", 999999).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "craftsmanId": %d }
                                """.formatted(user(CRAFTSMAN).getId())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
    }

    // PUT /api/tickets/{id}/appointment-proposals

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void proposeAppointments_asAssignedCraftsman_returnsTicketWithProposals() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);
        Instant first = daysFromNow(2);
        Instant second = daysFromNow(3);

        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalsJson(first, second)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointmentFrom").isEmpty())
                .andExpect(jsonPath("$.proposals.length()").value(2))
                .andExpect(jsonPath("$.proposals[0].id").isNumber())
                .andExpect(jsonPath("$.proposals[0].appointmentFrom").value(first.toString()))
                .andExpect(jsonPath("$.proposals[1].appointmentTo").value(second.plus(Duration.ofHours(3)).toString()));

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposals.length()").value(2));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void proposeAppointments_again_replacesOldProposalsAndConfirmedAppointment() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);
        ticket.setAppointmentFrom(daysFromNow(1));
        ticket.setAppointmentTo(daysFromNow(1).plus(Duration.ofHours(3)));
        ticketRepository.save(ticket);
        proposeAsCurrentUser(ticket, daysFromNow(2), daysFromNow(3));
        Instant newProposal = daysFromNow(4);

        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalsJson(newProposal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointmentFrom").isEmpty())
                .andExpect(jsonPath("$.appointmentTo").isEmpty())
                .andExpect(jsonPath("$.proposals.length()").value(1))
                .andExpect(jsonPath("$.proposals[0].appointmentFrom").value(newProposal.toString()));

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(jsonPath("$.proposals.length()").value(1));
    }

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void proposeAppointments_overlappingConfirmedAppointmentElsewhere_returns400() throws Exception {
        Instant booked = daysFromNow(2);
        Ticket other = assign(saveTicket("Heizung kalt", TicketStatus.IN_PROGRESS), CRAFTSMAN);
        other.setAppointmentFrom(booked);
        other.setAppointmentTo(booked.plus(Duration.ofHours(3)));
        ticketRepository.save(other);
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);

        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalsJson(booked.plus(Duration.ofHours(1)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_SLOT_TAKEN"));

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(jsonPath("$.proposals").isEmpty());
    }

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void proposeAppointments_rightAfterConfirmedAppointmentElsewhere_returns200() throws Exception {
        Instant booked = daysFromNow(2);
        Ticket other = assign(saveTicket("Heizung kalt", TicketStatus.IN_PROGRESS), CRAFTSMAN);
        other.setAppointmentFrom(booked);
        other.setAppointmentTo(booked.plus(Duration.ofHours(3)));
        ticketRepository.save(other);
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);

        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalsJson(booked.plus(Duration.ofHours(3)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposals.length()").value(1));
    }

    @Test
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void proposeAppointments_inThePast_returns400() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);

        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalsJson(daysFromNow(-1))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_IN_PAST"));
    }

    @Test
    @WithMockUser(username = MANAGER, roles = "MANAGER")
    void proposeAppointments_onOpenTicket_returns400() throws Exception {
        Ticket ticket = saveTicket("Fenster kaputt", TicketStatus.OPEN);

        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalsJson(daysFromNow(2))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_IN_PROGRESS"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(delimiter = '|', textBlock = """
            empty list         | { "proposals": [] }
            missing list       | {}
            four windows       | { "proposals": [W, W, W, W] }
            missing end        | { "proposals": [{ "appointmentFrom": "2099-01-01T08:00:00Z" }] }
            null window        | { "proposals": [null] }
            """)
    @WithMockUser(username = CRAFTSMAN, roles = "CRAFTSMAN")
    void proposeAppointments_withInvalidBody_returns400ValidationFailed(String name, String body) throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);
        String window = """
                { "appointmentFrom": "2099-01-01T08:00:00Z", "appointmentTo": "2099-01-01T11:00:00Z" }""";

        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.replace("W", window)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    @WithMockUser(username = OTHER_CRAFTSMAN, roles = "CRAFTSMAN")
    void proposeAppointments_asUnassignedCraftsman_returns403() throws Exception {
        Ticket ticket = assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN);

        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalsJson(daysFromNow(2))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TICKET_ACCESS_DENIED"));
    }

    // PATCH /api/tickets/{id}/appointment

    @Test
    void pickAppointment_asOwner_confirmsTheWindowAndDeletesProposals() throws Exception {
        Ticket ticket = withProposals(assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN),
                daysFromNow(2), daysFromNow(3));
        AppointmentProposal picked = ticket.getProposals().get(1);

        mockMvc.perform(patch("/api/tickets/{id}/appointment", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickJson(picked.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.appointmentFrom").value(picked.getAppointmentFrom().toString()))
                .andExpect(jsonPath("$.appointmentTo").value(picked.getAppointmentTo().toString()))
                .andExpect(jsonPath("$.proposals").isEmpty());

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(jsonPath("$.appointmentFrom").value(picked.getAppointmentFrom().toString()))
                .andExpect(jsonPath("$.proposals").isEmpty());
    }

    @Test
    void pickAppointment_withProposalOfAnotherTicket_returns400() throws Exception {
        Ticket other = withProposals(assign(saveTicket("Heizung kalt", TicketStatus.IN_PROGRESS), CRAFTSMAN),
                daysFromNow(2));
        Ticket ticket = withProposals(assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN),
                daysFromNow(3));

        mockMvc.perform(patch("/api/tickets/{id}/appointment", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickJson(other.getProposals().getFirst().getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROPOSAL_NOT_FOUND"));

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(jsonPath("$.appointmentFrom").isEmpty())
                .andExpect(jsonPath("$.proposals.length()").value(1));
    }

    @Test
    void pickAppointment_whenCraftsmanWasBookedElsewhereMeanwhile_returns400AndKeepsProposals() throws Exception {
        Instant start = daysFromNow(2);
        Ticket ticket = withProposals(assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN),
                start);
        Ticket other = assign(saveTicket("Heizung kalt", TicketStatus.IN_PROGRESS, user(OTHER_TENANT)), CRAFTSMAN);
        other.setAppointmentFrom(start.plus(Duration.ofHours(1)));
        other.setAppointmentTo(start.plus(Duration.ofHours(4)));
        ticketRepository.save(other);

        mockMvc.perform(patch("/api/tickets/{id}/appointment", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickJson(ticket.getProposals().getFirst().getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_SLOT_TAKEN"));

        mockMvc.perform(get("/api/tickets/{id}", ticket.getId()))
                .andExpect(jsonPath("$.appointmentFrom").isEmpty())
                .andExpect(jsonPath("$.proposals.length()").value(1));
    }

    @Test
    void pickAppointment_whenProposalIsInThePast_returns400() throws Exception {
        Ticket ticket = withProposals(assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN),
                daysFromNow(-1));

        mockMvc.perform(patch("/api/tickets/{id}/appointment", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickJson(ticket.getProposals().getFirst().getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("APPOINTMENT_IN_PAST"));
    }

    @Test
    void pickAppointment_withoutProposalId_returns400ValidationFailed() throws Exception {
        Ticket ticket = withProposals(assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN),
                daysFromNow(2));

        mockMvc.perform(patch("/api/tickets/{id}/appointment", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    @WithMockUser(username = OTHER_TENANT, roles = "TENANT")
    void pickAppointment_asOtherTenant_returns403() throws Exception {
        Ticket ticket = withProposals(assign(saveTicket("Fenster kaputt", TicketStatus.IN_PROGRESS), CRAFTSMAN),
                daysFromNow(2));

        mockMvc.perform(patch("/api/tickets/{id}/appointment", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pickJson(ticket.getProposals().getFirst().getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("TICKET_ACCESS_DENIED"));
    }

    // Without login

    @ParameterizedTest(name = "{0} {1} -> 401")
    @CsvSource(delimiter = '|', textBlock = """
            GET   | /api/tickets
            GET   | /api/tickets/1
            POST  | /api/tickets
            PUT   | /api/tickets/1
            PATCH | /api/tickets/1/status
            PATCH | /api/tickets/1/assignee
            PUT   | /api/tickets/1/appointment-proposals
            PATCH | /api/tickets/1/appointment
            """)
    @WithAnonymousUser
    void ticketEndpoint_withoutLogin_returns401(String method, String url) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), url).with(csrfCookieAndHeader()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        assertThat(ticketRepository.count()).isZero();
    }

    private void proposeAsCurrentUser(Ticket ticket, Instant... starts) throws Exception {
        mockMvc.perform(put("/api/tickets/{id}/appointment-proposals", ticket.getId()).with(csrfCookieAndHeader())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(proposalsJson(starts)))
                .andExpect(status().isOk());
    }

    private static String proposalsJson(Instant... starts) {
        StringBuilder windows = new StringBuilder();
        for (Instant start : starts) {
            if (!windows.isEmpty()) {
                windows.append(", ");
            }
            windows.append("{ \"appointmentFrom\": \"").append(start)
                    .append("\", \"appointmentTo\": \"").append(start.plus(Duration.ofHours(3))).append("\" }");
        }
        return "{ \"proposals\": [" + windows + "] }";
    }

    private Ticket withProposals(Ticket ticket, Instant... starts) {
        for (Instant start : starts) {
            ticket.getProposals().add(new AppointmentProposal(ticket, start, start.plus(Duration.ofHours(3))));
        }
        return ticketRepository.save(ticket);
    }

    private static String updateJson(String title) {
        return """
                {
                  "title": "%s",
                  "description": "Scheibe hat einen Sprung",
                  "category": "WINDOWS_DOORS",
                  "location": "APARTMENT"
                }
                """.formatted(title);
    }

    private static String pickJson(Long proposalId) {
        return "{ \"proposalId\": " + proposalId + " }";
    }

    private static Instant daysFromNow(int days) {
        return Instant.now().truncatedTo(ChronoUnit.HOURS).plus(Duration.ofDays(days));
    }

    private Ticket saveTicket(String title, TicketStatus status) {
        return saveTicket(title, status, user(TENANT));
    }

    private Ticket saveTicket(String title, TicketStatus status, AppUser author) {
        Ticket ticket = new Ticket(title, "Beschreibung", TicketCategory.OTHER, TicketLocation.GARAGE);
        ticket.setStatus(status);
        ticket.setCreatedBy(author);
        ticket.setApartment(author.getApartment());
        return ticketRepository.save(ticket);
    }

    private Ticket saveTicket(String title, TicketCategory category, TicketLocation location, AppUser author) {
        Ticket ticket = new Ticket(title, "Beschreibung", category, location);
        ticket.setCreatedBy(author);
        ticket.setApartment(author.getApartment());
        return ticketRepository.save(ticket);
    }

    private Long buildingId(String name) {
        return buildingRepository.findAll(Sort.by("id")).stream()
                .filter(building -> building.getName().equals(name))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private Ticket assign(Ticket ticket, String craftsmanEmail) {
        ticket.setAssignee(user(craftsmanEmail));
        return ticketRepository.save(ticket);
    }

    private AppUser user(String email) {
        return appUserRepository.findByEmail(email).orElseThrow();
    }
}
