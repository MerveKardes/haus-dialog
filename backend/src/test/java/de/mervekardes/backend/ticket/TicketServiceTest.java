package de.mervekardes.backend.ticket;

import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.common.exception.BadRequestException;
import de.mervekardes.backend.common.exception.ForbiddenException;
import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.ticket.dto.AssignTicketRequest;
import de.mervekardes.backend.ticket.dto.CreateTicketRequest;
import de.mervekardes.backend.ticket.dto.TicketResponse;
import de.mervekardes.backend.ticket.dto.UpdateTicketStatusRequest;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import de.mervekardes.backend.user.Role;
import de.mervekardes.backend.user.Trade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T09:00:00Z");

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private AppUserRepository appUserRepository;

    private TicketService ticketService;

    private Apartment apartment;
    private AppUser tenant;
    private AppUser otherTenant;
    private AppUser craftsman;
    private AppUser otherCraftsman;
    private AppUser manager;

    @BeforeEach
    void setUp() {
        ticketService = new TicketService(ticketRepository, appUserRepository, new TicketMapper(),
                Clock.fixed(NOW, ZoneOffset.UTC));

        apartment = new Apartment(new Building("Haus 7", "Lindenhofstraße 7"), "3B", 3);
        tenant = withId(1L, AppUser.tenant("ayse@lindenhof.example", "hash", "Ayşe Demir", apartment));
        otherTenant = withId(2L, AppUser.tenant("jonas@lindenhof.example", "hash", "Jonas Becker", apartment));
        craftsman = withId(3L, AppUser.craftsman("max@glaserei.example", "hash", "Max Schmidt",
                "Glaserei Schmidt", Trade.GLAZIER));
        otherCraftsman = withId(4L, AppUser.craftsman("emre@sanitaer.example", "hash", "Emre Yılmaz",
                "Sanitär Yılmaz", Trade.PLUMBER));
        manager = withId(5L, AppUser.manager("sabine@lindenhof.example", "hash", "Sabine Weber"));
    }

    // getAllTickets

    @Test
    void getAllTickets_asTenant_returnsOwnTickets() {
        loggedIn(tenant);
        when(ticketRepository.findAllByCreatedByOrderByCreatedAtDesc(tenant))
                .thenReturn(List.of(ticket(1L, "Fenster kaputt")));

        List<TicketResponse> result = ticketService.getAllTickets(tenant.getEmail(), null);

        assertThat(result).extracting(TicketResponse::title).containsExactly("Fenster kaputt");
        verify(ticketRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void getAllTickets_asTenantWithStatus_returnsOwnTicketsWithThatStatus() {
        loggedIn(tenant);
        when(ticketRepository.findAllByCreatedByAndStatusOrderByCreatedAtDesc(tenant, TicketStatus.DONE))
                .thenReturn(List.of(ticket(1L, "Fenster kaputt")));

        List<TicketResponse> result = ticketService.getAllTickets(tenant.getEmail(), TicketStatus.DONE);

        assertThat(result).hasSize(1);
        verify(ticketRepository, never()).findAllByStatusOrderByCreatedAtDesc(any());
    }

    @Test
    void getAllTickets_asCraftsman_returnsAssignedTickets() {
        loggedIn(craftsman);
        when(ticketRepository.findAllByAssigneeOrderByCreatedAtDesc(craftsman))
                .thenReturn(List.of(ticket(1L, "Fenster kaputt")));

        List<TicketResponse> result = ticketService.getAllTickets(craftsman.getEmail(), null);

        assertThat(result).extracting(TicketResponse::title).containsExactly("Fenster kaputt");
        verify(ticketRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void getAllTickets_asCraftsmanWithStatus_returnsAssignedTicketsWithThatStatus() {
        loggedIn(craftsman);
        when(ticketRepository.findAllByAssigneeAndStatusOrderByCreatedAtDesc(craftsman, TicketStatus.IN_PROGRESS))
                .thenReturn(List.of(ticket(1L, "Fenster kaputt")));

        List<TicketResponse> result = ticketService.getAllTickets(craftsman.getEmail(), TicketStatus.IN_PROGRESS);

        assertThat(result).hasSize(1);
        verify(ticketRepository, never()).findAllByStatusOrderByCreatedAtDesc(any());
    }

    @Test
    void getAllTickets_asManager_returnsAllTickets() {
        loggedIn(manager);
        when(ticketRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(ticket(1L, "Fenster kaputt"), ticket(2L, "Tor klemmt")));

        List<TicketResponse> result = ticketService.getAllTickets(manager.getEmail(), null);

        assertThat(result).extracting(TicketResponse::title).containsExactly("Fenster kaputt", "Tor klemmt");
    }

    @Test
    void getAllTickets_asManagerWithStatus_returnsAllTicketsWithThatStatus() {
        loggedIn(manager);
        when(ticketRepository.findAllByStatusOrderByCreatedAtDesc(TicketStatus.OPEN))
                .thenReturn(List.of(ticket(1L, "Fenster kaputt")));

        List<TicketResponse> result = ticketService.getAllTickets(manager.getEmail(), TicketStatus.OPEN);

        assertThat(result).hasSize(1);
        verify(ticketRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void getAllTickets_withUnknownUser_throwsNotFoundException() {
        when(appUserRepository.findByEmail("deleted@lindenhof.example")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getAllTickets("deleted@lindenhof.example", null))
                .isInstanceOf(NotFoundException.class)
                .extracting("code")
                .isEqualTo("USER_NOT_FOUND");
    }

    // getTicketById

    @Test
    void getTicketById_asOwner_returnsTicket() {
        loggedIn(tenant);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        TicketResponse result = ticketService.getTicketById(tenant.getEmail(), 1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.title()).isEqualTo("Fenster kaputt");
        assertThat(result.description()).isEqualTo("Glas hat einen Riss");
        assertThat(result.category()).isEqualTo(TicketCategory.WINDOWS_DOORS);
        assertThat(result.location()).isEqualTo(TicketLocation.APARTMENT);
        assertThat(result.status()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void getTicketById_asOtherTenant_throwsForbiddenException() {
        loggedIn(otherTenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticketCreatedBy(1L, tenant)));

        assertThatThrownBy(() -> ticketService.getTicketById(otherTenant.getEmail(), 1L))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("No access to ticket 1")
                .extracting("code")
                .isEqualTo("TICKET_ACCESS_DENIED");
    }

    @Test
    void getTicketById_asTenantForTicketWithoutAuthor_throwsForbiddenException() {
        loggedIn(tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket(1L, "Fenster kaputt")));

        assertThatThrownBy(() -> ticketService.getTicketById(tenant.getEmail(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getTicketById_asAssignedCraftsman_returnsTicket() {
        loggedIn(craftsman);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setAssignee(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        TicketResponse result = ticketService.getTicketById(craftsman.getEmail(), 1L);

        assertThat(result.id()).isEqualTo(1L);
    }

    @Test
    void getTicketById_asCraftsmanOfUnassignedTicket_throwsForbiddenException() {
        loggedIn(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticketCreatedBy(1L, tenant)));

        assertThatThrownBy(() -> ticketService.getTicketById(craftsman.getEmail(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getTicketById_asOtherCraftsman_throwsForbiddenException() {
        loggedIn(otherCraftsman);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setAssignee(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.getTicketById(otherCraftsman.getEmail(), 1L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getTicketById_asManager_returnsAnyTicket() {
        loggedIn(manager);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticketCreatedBy(1L, tenant)));

        TicketResponse result = ticketService.getTicketById(manager.getEmail(), 1L);

        assertThat(result.id()).isEqualTo(1L);
    }

    @Test
    void getTicketById_whenTicketDoesNotExist_throwsNotFoundException() {
        loggedIn(tenant);
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getTicketById(tenant.getEmail(), 99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Ticket 99 not found")
                .extracting("code")
                .isEqualTo("TICKET_NOT_FOUND");
    }

    // createTicket

    @Test
    void createTicket_setsAuthorAndApartmentFromLoggedInTenant() {
        loggedIn(tenant);
        CreateTicketRequest request = new CreateTicketRequest(
                "Tor klemmt", "Garagentor geht nicht auf", TicketCategory.OTHER, TicketLocation.GARAGE);
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TicketResponse result = ticketService.createTicket(tenant.getEmail(), request);

        ArgumentCaptor<Ticket> captor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(captor.capture());
        Ticket saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("Tor klemmt");
        assertThat(saved.getDescription()).isEqualTo("Garagentor geht nicht auf");
        assertThat(saved.getCategory()).isEqualTo(TicketCategory.OTHER);
        assertThat(saved.getLocation()).isEqualTo(TicketLocation.GARAGE);
        assertThat(saved.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(saved.getCreatedBy()).isSameAs(tenant);
        assertThat(saved.getApartment()).isSameAs(apartment);
        assertThat(result.status()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void createTicket_forTenantWithoutApartment_throwsIllegalStateException() {
        AppUser tenantWithoutApartment = withId(6L, AppUser.tenant("ohne@lindenhof.example", "hash", "Ohne Wohnung", null));
        loggedIn(tenantWithoutApartment);
        CreateTicketRequest request = new CreateTicketRequest(
                "Tor klemmt", "Garagentor geht nicht auf", TicketCategory.OTHER, TicketLocation.GARAGE);

        assertThatThrownBy(() -> ticketService.createTicket(tenantWithoutApartment.getEmail(), request))
                .isInstanceOf(IllegalStateException.class);
        verify(ticketRepository, never()).save(any());
    }

    // updateStatus

    @ParameterizedTest(name = "{2}: {0} -> {1} allowed={3}")
    @CsvSource(delimiter = '|', textBlock = """
            OPEN        | OPEN        | TENANT    | false
            OPEN        | OPEN        | CRAFTSMAN | false
            OPEN        | OPEN        | MANAGER   | false
            OPEN        | IN_PROGRESS | TENANT    | false
            OPEN        | IN_PROGRESS | CRAFTSMAN | false
            OPEN        | IN_PROGRESS | MANAGER   | false
            OPEN        | DONE        | TENANT    | false
            OPEN        | DONE        | CRAFTSMAN | false
            OPEN        | DONE        | MANAGER   | false
            IN_PROGRESS | OPEN        | TENANT    | false
            IN_PROGRESS | OPEN        | CRAFTSMAN | false
            IN_PROGRESS | OPEN        | MANAGER   | false
            IN_PROGRESS | IN_PROGRESS | TENANT    | false
            IN_PROGRESS | IN_PROGRESS | CRAFTSMAN | false
            IN_PROGRESS | IN_PROGRESS | MANAGER   | false
            IN_PROGRESS | DONE        | TENANT    | false
            IN_PROGRESS | DONE        | CRAFTSMAN | true
            IN_PROGRESS | DONE        | MANAGER   | true
            DONE        | OPEN        | TENANT    | false
            DONE        | OPEN        | CRAFTSMAN | false
            DONE        | OPEN        | MANAGER   | true
            DONE        | IN_PROGRESS | TENANT    | false
            DONE        | IN_PROGRESS | CRAFTSMAN | false
            DONE        | IN_PROGRESS | MANAGER   | false
            DONE        | DONE        | TENANT    | false
            DONE        | DONE        | CRAFTSMAN | false
            DONE        | DONE        | MANAGER   | false
            """)
    void updateStatus_followsTransitionRules(TicketStatus from, TicketStatus to, Role role, boolean allowed) {
        AppUser user = userWithRole(role);
        loggedIn(user);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setAssignee(craftsman);
        ticket.setStatus(from);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(to);

        if (allowed) {
            when(ticketRepository.save(ticket)).thenReturn(ticket);

            TicketResponse result = ticketService.updateStatus(user.getEmail(), 1L, request);

            assertThat(result.status()).isEqualTo(to);
        } else {
            assertThatThrownBy(() -> ticketService.updateStatus(user.getEmail(), 1L, request))
                    .isInstanceOf(BadRequestException.class)
                    .hasFieldOrPropertyWithValue("code", "INVALID_STATUS_TRANSITION");
            assertThat(ticket.getStatus()).isEqualTo(from);
            verify(ticketRepository, never()).save(any());
        }
    }

    @Test
    void updateStatus_toDoneAsManager_setsDoneAt() {
        loggedIn(manager);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignee(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse result = ticketService.updateStatus(
                manager.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.DONE));

        assertThat(result.status()).isEqualTo(TicketStatus.DONE);
        assertThat(result.doneAt()).isEqualTo(NOW);
        assertThat(ticket.getDoneAt()).isEqualTo(NOW);
        assertThat(ticket.getAssignee()).isSameAs(craftsman);
    }

    @Test
    void updateStatus_toDoneAsAssignedCraftsman_setsDoneAt() {
        loggedIn(craftsman);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignee(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse result = ticketService.updateStatus(
                craftsman.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.DONE));

        assertThat(result.status()).isEqualTo(TicketStatus.DONE);
        assertThat(ticket.getDoneAt()).isEqualTo(NOW);
    }

    @Test
    void updateStatus_openPaymentTicketToDoneAsManager_setsDoneAt() {
        loggedIn(manager);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setCategory(TicketCategory.PAYMENT);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse result = ticketService.updateStatus(
                manager.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.DONE));

        assertThat(result.status()).isEqualTo(TicketStatus.DONE);
        assertThat(ticket.getDoneAt()).isEqualTo(NOW);
        assertThat(ticket.getAssignee()).isNull();
    }

    @Test
    void updateStatus_openPaymentTicketToDoneAsTenant_throwsBadRequestAndDoesNotSave() {
        loggedIn(tenant);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setCategory(TicketCategory.PAYMENT);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(TicketStatus.DONE);

        assertThatThrownBy(() -> ticketService.updateStatus(tenant.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_STATUS_TRANSITION");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void updateStatus_reopenAsManager_clearsAssignmentAppointmentAndDoneAt() {
        loggedIn(manager);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(TicketStatus.DONE);
        ticket.setAssignee(craftsman);
        ticket.setAssignedAt(NOW.minusSeconds(172_800));
        ticket.setAppointmentFrom(NOW.minusSeconds(90_000));
        ticket.setAppointmentTo(NOW.minusSeconds(82_800));
        ticket.setDoneAt(NOW.minusSeconds(3_600));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse result = ticketService.updateStatus(
                manager.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.OPEN));

        assertThat(result.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(result.assignee()).isNull();
        assertThat(ticket.getAssignee()).isNull();
        assertThat(ticket.getAssignedAt()).isNull();
        assertThat(ticket.getAppointmentFrom()).isNull();
        assertThat(ticket.getAppointmentTo()).isNull();
        assertThat(ticket.getDoneAt()).isNull();
    }

    @Test
    void updateStatus_asUnassignedCraftsman_throwsForbiddenAndDoesNotSave() {
        loggedIn(otherCraftsman);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignee(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(TicketStatus.DONE);

        assertThatThrownBy(() -> ticketService.updateStatus(otherCraftsman.getEmail(), 1L, request))
                .isInstanceOf(ForbiddenException.class);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getDoneAt()).isNull();
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void updateStatus_whenTicketDoesNotExist_throwsNotFoundException() {
        loggedIn(manager);
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(TicketStatus.DONE);

        assertThatThrownBy(() -> ticketService.updateStatus(manager.getEmail(), 99L, request))
                .isInstanceOf(NotFoundException.class);
        verify(ticketRepository, never()).save(any());
    }

    // assignCraftsman

    @Test
    void assignCraftsman_toOpenTicket_setsAssigneeStatusAndAssignedAt() {
        Ticket ticket = ticketCreatedBy(1L, tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(appUserRepository.findById(3L)).thenReturn(Optional.of(craftsman));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse result = ticketService.assignCraftsman(1L, new AssignTicketRequest(3L));

        assertThat(ticket.getAssignee()).isSameAs(craftsman);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getAssignedAt()).isEqualTo(NOW);
        assertThat(result.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(result.assignedAt()).isEqualTo(NOW);
        assertThat(result.assignee().id()).isEqualTo(3L);
        assertThat(result.assignee().companyName()).isEqualTo("Glaserei Schmidt");
    }

    @Test
    void assignCraftsman_toInProgressTicket_reassignsAndClearsAppointment() {
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignee(craftsman);
        ticket.setAssignedAt(NOW.minusSeconds(86_400));
        ticket.setAppointmentFrom(NOW.plusSeconds(3_600));
        ticket.setAppointmentTo(NOW.plusSeconds(7_200));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(appUserRepository.findById(4L)).thenReturn(Optional.of(otherCraftsman));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        ticketService.assignCraftsman(1L, new AssignTicketRequest(4L));

        assertThat(ticket.getAssignee()).isSameAs(otherCraftsman);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getAssignedAt()).isEqualTo(NOW);
        assertThat(ticket.getAppointmentFrom()).isNull();
        assertThat(ticket.getAppointmentTo()).isNull();
    }

    @Test
    void assignCraftsman_toPaymentTicket_throwsBadRequestAndDoesNotSave() {
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setCategory(TicketCategory.PAYMENT);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        AssignTicketRequest request = new AssignTicketRequest(3L);

        assertThatThrownBy(() -> ticketService.assignCraftsman(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "PAYMENT_TICKET_NOT_ASSIGNABLE");
        assertThat(ticket.getAssignee()).isNull();
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void assignCraftsman_toDoneTicket_throwsBadRequestAndDoesNotSave() {
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(TicketStatus.DONE);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        AssignTicketRequest request = new AssignTicketRequest(3L);

        assertThatThrownBy(() -> ticketService.assignCraftsman(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_STATUS_TRANSITION");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.DONE);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void assignCraftsman_toTenant_throwsBadRequestAndDoesNotSave() {
        Ticket ticket = ticketCreatedBy(1L, tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(appUserRepository.findById(1L)).thenReturn(Optional.of(tenant));
        AssignTicketRequest request = new AssignTicketRequest(1L);

        assertThatThrownBy(() -> ticketService.assignCraftsman(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_ASSIGNEE");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void assignCraftsman_toUnknownUser_throwsBadRequestAndDoesNotSave() {
        Ticket ticket = ticketCreatedBy(1L, tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(appUserRepository.findById(99L)).thenReturn(Optional.empty());
        AssignTicketRequest request = new AssignTicketRequest(99L);

        assertThatThrownBy(() -> ticketService.assignCraftsman(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_ASSIGNEE");
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void assignCraftsman_whenTicketDoesNotExist_throwsNotFoundException() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());
        AssignTicketRequest request = new AssignTicketRequest(3L);

        assertThatThrownBy(() -> ticketService.assignCraftsman(99L, request))
                .isInstanceOf(NotFoundException.class);
        verify(ticketRepository, never()).save(any());
    }

    private void loggedIn(AppUser user) {
        when(appUserRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    private AppUser userWithRole(Role role) {
        return switch (role) {
            case TENANT -> tenant;
            case CRAFTSMAN -> craftsman;
            case MANAGER -> manager;
        };
    }

    private static AppUser withId(Long id, AppUser user) {
        user.setId(id);
        return user;
    }

    private static Ticket ticketCreatedBy(Long id, AppUser author) {
        Ticket ticket = ticket(id, "Fenster kaputt");
        ticket.setCreatedBy(author);
        return ticket;
    }

    private static Ticket ticket(Long id, String title) {
        Ticket ticket = new Ticket(title, "Glas hat einen Riss", TicketCategory.WINDOWS_DOORS, TicketLocation.APARTMENT);
        ticket.setId(id);
        return ticket;
    }
}
