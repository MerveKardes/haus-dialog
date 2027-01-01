package de.mervekardes.backend.ticket;

import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.common.exception.ForbiddenException;
import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.ticket.dto.CommentResponse;
import de.mervekardes.backend.ticket.dto.CreateCommentRequest;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import de.mervekardes.backend.user.Role;
import de.mervekardes.backend.user.Trade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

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
class TicketCommentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-17T09:00:00Z");

    @Mock
    private TicketCommentRepository ticketCommentRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private AppUserRepository appUserRepository;

    private TicketCommentService ticketCommentService;

    private AppUser tenant;
    private AppUser otherTenant;
    private AppUser craftsman;
    private AppUser otherCraftsman;
    private AppUser manager;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        TicketService ticketService = new TicketService(ticketRepository, ticketCommentRepository, appUserRepository, new TicketMapper(),
                Clock.fixed(NOW, ZoneOffset.UTC));
        ticketCommentService = new TicketCommentService(ticketCommentRepository, appUserRepository, ticketService);

        Apartment apartment = new Apartment(new Building("Haus 7", "Lindenhofstraße 7"), "3B", 3);
        tenant = withId(1L, AppUser.tenant("ayse@lindenhof.example", "hash", "Ayşe Demir", apartment));
        otherTenant = withId(2L, AppUser.tenant("jonas@lindenhof.example", "hash", "Jonas Becker", apartment));
        craftsman = withId(3L, AppUser.craftsman("max@glaserei.example", "hash", "Max Schmidt",
                "Glaserei Schmidt", Trade.GLAZIER));
        otherCraftsman = withId(4L, AppUser.craftsman("emre@sanitaer.example", "hash", "Emre Yılmaz",
                "Sanitär Yılmaz", Trade.PLUMBER));
        manager = withId(5L, AppUser.manager("sabine@lindenhof.example", "hash", "Sabine Weber"));

        ticket = new Ticket("Fenster kaputt", "Glas hat einen Riss", TicketCategory.WINDOWS_DOORS,
                TicketLocation.APARTMENT);
        ticket.setId(10L);
        ticket.setCreatedBy(tenant);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignee(craftsman);
    }

    // addComment

    @Test
    void addComment_asTicketOwner_savesCommentWithTicketAndAuthor() {
        loggedIn(tenant);
        ticketExists();
        when(ticketCommentRepository.save(any(TicketComment.class))).thenAnswer(inv -> inv.getArgument(0));

        CommentResponse result = ticketCommentService.addComment(tenant.getEmail(), 10L,
                new CreateCommentRequest("Ich bin ab 9 Uhr zu Hause"));

        ArgumentCaptor<TicketComment> captor = ArgumentCaptor.forClass(TicketComment.class);
        verify(ticketCommentRepository).save(captor.capture());
        TicketComment saved = captor.getValue();
        assertThat(saved.getTicket()).isSameAs(ticket);
        assertThat(saved.getAuthor()).isSameAs(tenant);
        assertThat(saved.getBody()).isEqualTo("Ich bin ab 9 Uhr zu Hause");

        assertThat(result.body()).isEqualTo("Ich bin ab 9 Uhr zu Hause");
        assertThat(result.authorId()).isEqualTo(1L);
        assertThat(result.authorName()).isEqualTo("Ayşe Demir");
        assertThat(result.authorRole()).isEqualTo(Role.TENANT);
    }

    @Test
    void addComment_asAssignedCraftsman_showsCompanyName() {
        loggedIn(craftsman);
        ticketExists();
        when(ticketCommentRepository.save(any(TicketComment.class))).thenAnswer(inv -> inv.getArgument(0));

        CommentResponse result = ticketCommentService.addComment(craftsman.getEmail(), 10L,
                new CreateCommentRequest("Komme Donnerstag"));

        assertThat(result.authorName()).isEqualTo("Glaserei Schmidt");
        assertThat(result.authorRole()).isEqualTo(Role.CRAFTSMAN);
    }

    @Test
    void addComment_asManager_showsFullName() {
        loggedIn(manager);
        ticketExists();
        when(ticketCommentRepository.save(any(TicketComment.class))).thenAnswer(inv -> inv.getArgument(0));

        CommentResponse result = ticketCommentService.addComment(manager.getEmail(), 10L,
                new CreateCommentRequest("Glaserei ist beauftragt"));

        assertThat(result.authorName()).isEqualTo("Sabine Weber");
        assertThat(result.authorRole()).isEqualTo(Role.MANAGER);
    }

    @Test
    void addComment_asOtherTenant_throwsForbiddenAndSavesNothing() {
        loggedIn(otherTenant);
        ticketExists();

        assertThatThrownBy(() -> ticketCommentService.addComment(otherTenant.getEmail(), 10L,
                new CreateCommentRequest("Hallo")))
                .isInstanceOf(ForbiddenException.class)
                .extracting("code")
                .isEqualTo("TICKET_ACCESS_DENIED");

        verify(ticketCommentRepository, never()).save(any());
    }

    @Test
    void addComment_asUnassignedCraftsman_throwsForbidden() {
        loggedIn(otherCraftsman);
        ticketExists();

        assertThatThrownBy(() -> ticketCommentService.addComment(otherCraftsman.getEmail(), 10L,
                new CreateCommentRequest("Hallo")))
                .isInstanceOf(ForbiddenException.class);

        verify(ticketCommentRepository, never()).save(any());
    }

    @Test
    void addComment_onUnknownTicket_throwsNotFound() {
        loggedIn(tenant);
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketCommentService.addComment(tenant.getEmail(), 99L,
                new CreateCommentRequest("Hallo")))
                .isInstanceOf(NotFoundException.class)
                .extracting("code")
                .isEqualTo("TICKET_NOT_FOUND");
    }

    @Test
    void addComment_withUnknownUser_throwsNotFound() {
        when(appUserRepository.findByEmail("deleted@lindenhof.example")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketCommentService.addComment("deleted@lindenhof.example", 10L,
                new CreateCommentRequest("Hallo")))
                .isInstanceOf(NotFoundException.class)
                .extracting("code")
                .isEqualTo("USER_NOT_FOUND");
    }

    // getComments

    @Test
    void getComments_asTicketOwner_returnsCommentsInRepositoryOrder() {
        loggedIn(tenant);
        ticketExists();
        when(ticketCommentRepository.findAllByTicketOrderByCreatedAtAscIdAsc(ticket)).thenReturn(List.of(
                comment(1L, tenant, "Fenster ist kaputt"),
                comment(2L, craftsman, "Komme Donnerstag")));

        List<CommentResponse> result = ticketCommentService.getComments(tenant.getEmail(), 10L);

        assertThat(result).extracting(CommentResponse::id).containsExactly(1L, 2L);
        assertThat(result).extracting(CommentResponse::authorName)
                .containsExactly("Ayşe Demir", "Glaserei Schmidt");
    }

    @Test
    void getComments_asOtherTenant_throwsForbidden() {
        loggedIn(otherTenant);
        ticketExists();

        assertThatThrownBy(() -> ticketCommentService.getComments(otherTenant.getEmail(), 10L))
                .isInstanceOf(ForbiddenException.class);

        verify(ticketCommentRepository, never()).findAllByTicketOrderByCreatedAtAscIdAsc(any());
    }

    private void loggedIn(AppUser user) {
        when(appUserRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
    }

    private void ticketExists() {
        when(ticketRepository.findById(10L)).thenReturn(Optional.of(ticket));
    }

    private TicketComment comment(Long id, AppUser author, String body) {
        TicketComment comment = new TicketComment(ticket, author, body);
        ReflectionTestUtils.setField(comment, "id", id);
        return comment;
    }

    private static AppUser withId(Long id, AppUser user) {
        user.setId(id);
        return user;
    }
}
