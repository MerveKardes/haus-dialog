package de.mervekardes.backend.ticket;

import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.common.exception.BadRequestException;
import de.mervekardes.backend.common.exception.ForbiddenException;
import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.ticket.dto.AppointmentWindow;
import de.mervekardes.backend.ticket.dto.AssignTicketRequest;
import de.mervekardes.backend.ticket.dto.CreateTicketRequest;
import de.mervekardes.backend.ticket.dto.PickAppointmentRequest;
import de.mervekardes.backend.ticket.dto.ProposeAppointmentsRequest;
import de.mervekardes.backend.ticket.dto.TicketFilter;
import de.mervekardes.backend.ticket.dto.TicketResponse;
import de.mervekardes.backend.ticket.dto.UpdateTicketRequest;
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
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-14T09:00:00Z");
    private static final TicketFilter NO_FILTER = new TicketFilter(null, null, null, null);

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketCommentRepository ticketCommentRepository;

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
        ticketService = new TicketService(ticketRepository, ticketCommentRepository, appUserRepository, new TicketMapper(),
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

    @ParameterizedTest
    @EnumSource(Role.class)
    void getAllTickets_returnsTicketsFromRepositoryNewestFirst(Role role) {
        AppUser currentUser = userWithRole(role);
        loggedIn(currentUser);
        when(ticketRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(ticket(2L, "Tor klemmt"), ticket(1L, "Fenster kaputt")));

        List<TicketResponse> result = ticketService.getAllTickets(currentUser.getEmail(), NO_FILTER);

        assertThat(result).extracting(TicketResponse::title).containsExactly("Tor klemmt", "Fenster kaputt");
        verify(ticketRepository).findAll(any(Specification.class), eq(Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @Test
    void getAllTickets_withAllFilters_queriesRepositoryOnce() {
        loggedIn(manager);
        when(ticketRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        TicketFilter filter = new TicketFilter(TicketStatus.OPEN, TicketCategory.HEATING,
                TicketLocation.APARTMENT, 7L);

        List<TicketResponse> result = ticketService.getAllTickets(manager.getEmail(), filter);

        assertThat(result).isEmpty();
        verify(ticketRepository).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    void getAllTickets_withUnknownUser_throwsNotFoundException() {
        when(appUserRepository.findByEmail("deleted@lindenhof.example")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getAllTickets("deleted@lindenhof.example", NO_FILTER))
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
        assertThat(result.buildingName()).isNull();
        assertThat(result.apartmentNumber()).isNull();
    }

    @Test
    void getTicketById_withApartment_returnsBuildingAndApartmentNumber() {
        loggedIn(tenant);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setApartment(apartment);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        TicketResponse result = ticketService.getTicketById(tenant.getEmail(), 1L);

        assertThat(result.buildingName()).isEqualTo("Haus 7");
        assertThat(result.apartmentNumber()).isEqualTo("3B");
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

    // updateTicket

    @Test
    void updateTicket_asOwnerWhileOpen_changesAllFieldsAndSaves() {
        loggedIn(tenant);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);
        UpdateTicketRequest request = new UpdateTicketRequest(
                "Garagentor klemmt", "Tor geht nur halb auf", TicketCategory.OTHER, TicketLocation.GARAGE);

        TicketResponse result = ticketService.updateTicket(tenant.getEmail(), 1L, request);

        assertThat(ticket.getTitle()).isEqualTo("Garagentor klemmt");
        assertThat(ticket.getDescription()).isEqualTo("Tor geht nur halb auf");
        assertThat(ticket.getCategory()).isEqualTo(TicketCategory.OTHER);
        assertThat(ticket.getLocation()).isEqualTo(TicketLocation.GARAGE);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(result.title()).isEqualTo("Garagentor klemmt");
    }

    @Test
    void updateTicket_asOtherTenant_throwsForbiddenAndDoesNotSave() {
        loggedIn(otherTenant);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        UpdateTicketRequest request = updateRequest();

        assertThatThrownBy(() -> ticketService.updateTicket(otherTenant.getEmail(), 1L, request))
                .isInstanceOf(ForbiddenException.class)
                .hasFieldOrPropertyWithValue("code", "TICKET_ACCESS_DENIED");
        assertThat(ticket.getTitle()).isEqualTo("Fenster kaputt");
        verify(ticketRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"IN_PROGRESS", "DONE"})
    void updateTicket_whenNotOpen_throwsBadRequestAndDoesNotSave(TicketStatus status) {
        loggedIn(tenant);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(status);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        UpdateTicketRequest request = updateRequest();

        assertThatThrownBy(() -> ticketService.updateTicket(tenant.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "TICKET_NOT_EDITABLE");
        assertThat(ticket.getTitle()).isEqualTo("Fenster kaputt");
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void updateTicket_whenTicketDoesNotExist_throwsNotFoundException() {
        loggedIn(tenant);
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());
        UpdateTicketRequest request = updateRequest();

        assertThatThrownBy(() -> ticketService.updateTicket(tenant.getEmail(), 99L, request))
                .isInstanceOf(NotFoundException.class)
                .hasFieldOrPropertyWithValue("code", "TICKET_NOT_FOUND");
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
            OPEN        | DONE        | MANAGER   | true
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
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(to, "Erledigt");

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
                manager.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.DONE, null));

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
                craftsman.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.DONE, null));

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
                manager.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.DONE, "Zahlung am 03.08. gebucht"));

        assertThat(result.status()).isEqualTo(TicketStatus.DONE);
        assertThat(ticket.getDoneAt()).isEqualTo(NOW);
        assertThat(ticket.getAssignee()).isNull();
    }

    @Test
    void updateStatus_openTicketToDoneAsManager_savesTrimmedReasonAsCommentAndLeavesAssigneeEmpty() {
        loggedIn(manager);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(
                TicketStatus.DONE, "  Doppelt gemeldet, siehe Meldung Nr. 19  ");

        TicketResponse result = ticketService.updateStatus(manager.getEmail(), 1L, request);

        ArgumentCaptor<TicketComment> captor = ArgumentCaptor.forClass(TicketComment.class);
        verify(ticketCommentRepository).save(captor.capture());
        TicketComment comment = captor.getValue();
        assertThat(comment.getBody()).isEqualTo("Doppelt gemeldet, siehe Meldung Nr. 19");
        assertThat(comment.getAuthor()).isSameAs(manager);
        assertThat(comment.getTicket()).isSameAs(ticket);
        assertThat(result.status()).isEqualTo(TicketStatus.DONE);
        assertThat(ticket.getDoneAt()).isEqualTo(NOW);
        assertThat(ticket.getAssignee()).isNull();
        assertThat(ticket.getAssignedAt()).isNull();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void updateStatus_openTicketToDoneWithoutReason_throwsBadRequestAndSavesNothing(String reason) {
        loggedIn(manager);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(TicketStatus.DONE, reason);

        assertThatThrownBy(() -> ticketService.updateStatus(manager.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "CLOSE_REASON_REQUIRED");
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(ticket.getDoneAt()).isNull();
        verify(ticketRepository, never()).save(any());
        verify(ticketCommentRepository, never()).save(any());
    }

    @Test
    void updateStatus_inProgressToDoneWithoutReason_savesNoComment() {
        loggedIn(craftsman);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        ticketService.updateStatus(craftsman.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.DONE, null));

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.DONE);
        verify(ticketCommentRepository, never()).save(any());
    }

    @Test
    void updateStatus_openPaymentTicketToDoneAsTenant_throwsBadRequestAndDoesNotSave() {
        loggedIn(tenant);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setCategory(TicketCategory.PAYMENT);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(TicketStatus.DONE, null);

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
        addProposal(ticket, NOW.plusSeconds(86_400));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse result = ticketService.updateStatus(
                manager.getEmail(), 1L, new UpdateTicketStatusRequest(TicketStatus.OPEN, null));

        assertThat(result.status()).isEqualTo(TicketStatus.OPEN);
        assertThat(result.assignee()).isNull();
        assertThat(ticket.getAssignee()).isNull();
        assertThat(ticket.getAssignedAt()).isNull();
        assertThat(ticket.getAppointmentFrom()).isNull();
        assertThat(ticket.getAppointmentTo()).isNull();
        assertThat(ticket.getDoneAt()).isNull();
        assertThat(ticket.getProposals()).isEmpty();
    }

    @Test
    void updateStatus_asUnassignedCraftsman_throwsForbiddenAndDoesNotSave() {
        loggedIn(otherCraftsman);
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignee(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(TicketStatus.DONE, null);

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
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(TicketStatus.DONE, null);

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
        addProposal(ticket, NOW.plusSeconds(86_400));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(appUserRepository.findById(4L)).thenReturn(Optional.of(otherCraftsman));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        ticketService.assignCraftsman(1L, new AssignTicketRequest(4L));

        assertThat(ticket.getAssignee()).isSameAs(otherCraftsman);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getAssignedAt()).isEqualTo(NOW);
        assertThat(ticket.getAppointmentFrom()).isNull();
        assertThat(ticket.getAppointmentTo()).isNull();
        assertThat(ticket.getProposals()).isEmpty();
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

    // proposeAppointments

    @Test
    void proposeAppointments_asAssignedCraftsman_replacesProposalsAndClearsAppointment() {
        loggedIn(craftsman);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        ticket.setAppointmentFrom(NOW.plus(Duration.ofDays(1)));
        ticket.setAppointmentTo(NOW.plus(Duration.ofDays(1)).plus(Duration.ofHours(3)));
        addProposal(ticket, NOW.plus(Duration.ofDays(5)));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);
        AppointmentWindow first = window(Duration.ofDays(2));
        AppointmentWindow second = window(Duration.ofDays(3));

        TicketResponse result = ticketService.proposeAppointments(
                craftsman.getEmail(), 1L, new ProposeAppointmentsRequest(List.of(first, second)));

        assertThat(ticket.getProposals())
                .extracting(AppointmentProposal::getAppointmentFrom, AppointmentProposal::getAppointmentTo)
                .containsExactly(
                        tuple(first.appointmentFrom(), first.appointmentTo()),
                        tuple(second.appointmentFrom(), second.appointmentTo()));
        assertThat(ticket.getProposals()).allSatisfy(proposal -> assertThat(proposal.getTicket()).isSameAs(ticket));
        assertThat(ticket.getAppointmentFrom()).isNull();
        assertThat(ticket.getAppointmentTo()).isNull();
        assertThat(result.proposals()).hasSize(2);
        assertThat(result.appointmentFrom()).isNull();
    }

    @Test
    void proposeAppointments_asManager_checksTheAssignedCraftsmansCalendar() {
        loggedIn(manager);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);
        AppointmentWindow window = window(Duration.ofDays(2));

        ticketService.proposeAppointments(manager.getEmail(), 1L, new ProposeAppointmentsRequest(List.of(window)));

        verify(ticketRepository).existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
                craftsman, 1L, window.appointmentTo(), window.appointmentFrom());
        assertThat(ticket.getProposals()).hasSize(1);
    }

    @Test
    void proposeAppointments_startingExactlyNow_isAccepted() {
        loggedIn(craftsman);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);
        AppointmentWindow window = new AppointmentWindow(NOW, NOW.plus(Duration.ofHours(3)));

        ticketService.proposeAppointments(craftsman.getEmail(), 1L, new ProposeAppointmentsRequest(List.of(window)));

        assertThat(ticket.getProposals()).hasSize(1);
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"OPEN", "DONE"})
    void proposeAppointments_whenNotInProgress_throwsBadRequestAndDoesNotSave(TicketStatus status) {
        loggedIn(manager);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        ticket.setStatus(status);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        ProposeAppointmentsRequest request = new ProposeAppointmentsRequest(List.of(window(Duration.ofDays(2))));

        assertThatThrownBy(() -> ticketService.proposeAppointments(manager.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "TICKET_NOT_IN_PROGRESS");
        assertThat(ticket.getProposals()).isEmpty();
        verify(ticketRepository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -60})
    void proposeAppointments_whenEndIsNotAfterStart_throwsBadRequest(long minutesAfterStart) {
        loggedIn(craftsman);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        Instant start = NOW.plus(Duration.ofDays(2));
        ProposeAppointmentsRequest request = new ProposeAppointmentsRequest(
                List.of(new AppointmentWindow(start, start.plus(Duration.ofMinutes(minutesAfterStart)))));

        assertThatThrownBy(() -> ticketService.proposeAppointments(craftsman.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_APPOINTMENT_WINDOW");
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void proposeAppointments_whenWindowIsInThePast_throwsBadRequest() {
        loggedIn(craftsman);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        ProposeAppointmentsRequest request = new ProposeAppointmentsRequest(
                List.of(new AppointmentWindow(NOW.minus(Duration.ofHours(1)), NOW.plus(Duration.ofHours(2)))));

        assertThatThrownBy(() -> ticketService.proposeAppointments(craftsman.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "APPOINTMENT_IN_PAST");
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void proposeAppointments_whenCraftsmanIsBookedElsewhere_throwsBadRequest() {
        loggedIn(craftsman);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        AppointmentWindow window = window(Duration.ofDays(2));
        when(ticketRepository.existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
                craftsman, 1L, window.appointmentTo(), window.appointmentFrom())).thenReturn(true);
        ProposeAppointmentsRequest request = new ProposeAppointmentsRequest(List.of(window));

        assertThatThrownBy(() -> ticketService.proposeAppointments(craftsman.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "APPOINTMENT_SLOT_TAKEN");
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void proposeAppointments_whenOneWindowIsInvalid_keepsExistingAppointmentAndProposals() {
        loggedIn(craftsman);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        Instant confirmedFrom = NOW.plus(Duration.ofDays(1));
        ticket.setAppointmentFrom(confirmedFrom);
        ticket.setAppointmentTo(confirmedFrom.plus(Duration.ofHours(3)));
        addProposal(ticket, NOW.plus(Duration.ofDays(5)));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        Instant start = NOW.plus(Duration.ofDays(3));
        ProposeAppointmentsRequest request = new ProposeAppointmentsRequest(List.of(
                window(Duration.ofDays(2)),
                new AppointmentWindow(start, start.minus(Duration.ofHours(1)))));

        assertThatThrownBy(() -> ticketService.proposeAppointments(craftsman.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_APPOINTMENT_WINDOW");
        assertThat(ticket.getAppointmentFrom()).isEqualTo(confirmedFrom);
        assertThat(ticket.getProposals()).hasSize(1);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void proposeAppointments_asUnassignedCraftsman_throwsForbiddenAndDoesNotSave() {
        loggedIn(otherCraftsman);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        ProposeAppointmentsRequest request = new ProposeAppointmentsRequest(List.of(window(Duration.ofDays(2))));

        assertThatThrownBy(() -> ticketService.proposeAppointments(otherCraftsman.getEmail(), 1L, request))
                .isInstanceOf(ForbiddenException.class);
        assertThat(ticket.getProposals()).isEmpty();
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void proposeAppointments_whenTicketDoesNotExist_throwsNotFoundException() {
        loggedIn(craftsman);
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());
        ProposeAppointmentsRequest request = new ProposeAppointmentsRequest(List.of(window(Duration.ofDays(2))));

        assertThatThrownBy(() -> ticketService.proposeAppointments(craftsman.getEmail(), 99L, request))
                .isInstanceOf(NotFoundException.class);
        verify(ticketRepository, never()).save(any());
    }

    // pickAppointment

    @Test
    void pickAppointment_asOwner_copiesTheWindowAndDeletesAllProposals() {
        loggedIn(tenant);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        addProposal(ticket, 11L, NOW.plus(Duration.ofDays(2)));
        AppointmentProposal picked = addProposal(ticket, 12L, NOW.plus(Duration.ofDays(3)));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse result = ticketService.pickAppointment(tenant.getEmail(), 1L, new PickAppointmentRequest(12L));

        verify(ticketRepository).existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
                craftsman, 1L, picked.getAppointmentTo(), picked.getAppointmentFrom());
        assertThat(ticket.getAppointmentFrom()).isEqualTo(picked.getAppointmentFrom());
        assertThat(ticket.getAppointmentTo()).isEqualTo(picked.getAppointmentTo());
        assertThat(ticket.getProposals()).isEmpty();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(result.appointmentFrom()).isEqualTo(picked.getAppointmentFrom());
        assertThat(result.appointmentTo()).isEqualTo(picked.getAppointmentTo());
        assertThat(result.proposals()).isEmpty();
    }

    @Test
    void pickAppointment_withProposalOfAnotherTicket_throwsBadRequestAndDoesNotSave() {
        loggedIn(tenant);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        addProposal(ticket, 11L, NOW.plus(Duration.ofDays(2)));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        PickAppointmentRequest request = new PickAppointmentRequest(99L);

        assertThatThrownBy(() -> ticketService.pickAppointment(tenant.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "PROPOSAL_NOT_FOUND");
        assertThat(ticket.getProposals()).hasSize(1);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void pickAppointment_whenProposalIsInThePast_throwsBadRequestAndKeepsProposals() {
        loggedIn(tenant);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        addProposal(ticket, 11L, NOW.minus(Duration.ofHours(1)));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        PickAppointmentRequest request = new PickAppointmentRequest(11L);

        assertThatThrownBy(() -> ticketService.pickAppointment(tenant.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "APPOINTMENT_IN_PAST");
        assertThat(ticket.getAppointmentFrom()).isNull();
        assertThat(ticket.getProposals()).hasSize(1);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void pickAppointment_whenCraftsmanWasBookedElsewhereMeanwhile_throwsBadRequestAndKeepsProposals() {
        loggedIn(tenant);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        AppointmentProposal proposal = addProposal(ticket, 11L, NOW.plus(Duration.ofDays(2)));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
                craftsman, 1L, proposal.getAppointmentTo(), proposal.getAppointmentFrom())).thenReturn(true);
        PickAppointmentRequest request = new PickAppointmentRequest(11L);

        assertThatThrownBy(() -> ticketService.pickAppointment(tenant.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "APPOINTMENT_SLOT_TAKEN");
        assertThat(ticket.getAppointmentFrom()).isNull();
        assertThat(ticket.getProposals()).hasSize(1);
        verify(ticketRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"OPEN", "DONE"})
    void pickAppointment_whenNotInProgress_throwsBadRequestAndDoesNotSave(TicketStatus status) {
        loggedIn(tenant);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        addProposal(ticket, 11L, NOW.plus(Duration.ofDays(2)));
        ticket.setStatus(status);
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        PickAppointmentRequest request = new PickAppointmentRequest(11L);

        assertThatThrownBy(() -> ticketService.pickAppointment(tenant.getEmail(), 1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasFieldOrPropertyWithValue("code", "TICKET_NOT_IN_PROGRESS");
        assertThat(ticket.getAppointmentFrom()).isNull();
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void pickAppointment_asOtherTenant_throwsForbiddenAndDoesNotSave() {
        loggedIn(otherTenant);
        Ticket ticket = inProgressTicketAssignedTo(craftsman);
        addProposal(ticket, 11L, NOW.plus(Duration.ofDays(2)));
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        PickAppointmentRequest request = new PickAppointmentRequest(11L);

        assertThatThrownBy(() -> ticketService.pickAppointment(otherTenant.getEmail(), 1L, request))
                .isInstanceOf(ForbiddenException.class);
        assertThat(ticket.getAppointmentFrom()).isNull();
        assertThat(ticket.getProposals()).hasSize(1);
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void pickAppointment_whenTicketDoesNotExist_throwsNotFoundException() {
        loggedIn(tenant);
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());
        PickAppointmentRequest request = new PickAppointmentRequest(11L);

        assertThatThrownBy(() -> ticketService.pickAppointment(tenant.getEmail(), 99L, request))
                .isInstanceOf(NotFoundException.class);
        verify(ticketRepository, never()).save(any());
    }

    private static UpdateTicketRequest updateRequest() {
        return new UpdateTicketRequest("Neuer Titel", "Neue Beschreibung", TicketCategory.OTHER, TicketLocation.GARAGE);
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

    private Ticket inProgressTicketAssignedTo(AppUser assignee) {
        Ticket ticket = ticketCreatedBy(1L, tenant);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignee(assignee);
        ticket.setAssignedAt(NOW.minus(Duration.ofDays(1)));
        return ticket;
    }

    private static AppointmentWindow window(Duration fromNow) {
        Instant start = NOW.plus(fromNow);
        return new AppointmentWindow(start, start.plus(Duration.ofHours(3)));
    }

    private static void addProposal(Ticket ticket, Instant start) {
        ticket.getProposals().add(new AppointmentProposal(ticket, start, start.plus(Duration.ofHours(3))));
    }

    private static AppointmentProposal addProposal(Ticket ticket, Long id, Instant start) {
        AppointmentProposal proposal = new AppointmentProposal(ticket, start, start.plus(Duration.ofHours(3)));
        ReflectionTestUtils.setField(proposal, "id", id);
        ticket.getProposals().add(proposal);
        return proposal;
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
