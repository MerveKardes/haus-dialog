package de.mervekardes.backend.ticket;

import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.ticket.dto.CreateTicketRequest;
import de.mervekardes.backend.ticket.dto.TicketResponse;
import de.mervekardes.backend.ticket.dto.UpdateTicketStatusRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

    @Mock
    private TicketRepository ticketRepository;

    private TicketService ticketService;

    @BeforeEach
    void setUp() {
        ticketService = new TicketService(ticketRepository, new TicketMapper());
    }

    @Test
    void getAllTickets_withoutStatus_returnsAllTickets() {
        Ticket ticket = ticket(1L, "Fenster kaputt");
        when(ticketRepository.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(ticket));

        List<TicketResponse> result = ticketService.getAllTickets(null);

        assertThat(result)
                .extracting(TicketResponse::title)
                .containsExactly("Fenster kaputt");
        verify(ticketRepository, never()).findAllByStatusOrderByCreatedAtDesc(any());
    }

    @Test
    void getAllTickets_withStatus_returnsOnlyTicketsWithThatStatus() {
        Ticket ticket = ticket(1L, "Fenster kaputt");
        when(ticketRepository.findAllByStatusOrderByCreatedAtDesc(TicketStatus.OPEN)).thenReturn(List.of(ticket));

        List<TicketResponse> result = ticketService.getAllTickets(TicketStatus.OPEN);

        assertThat(result).hasSize(1);
        verify(ticketRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void getTicketById_whenTicketExists_returnsTicket() {
        Ticket ticket = ticket(1L, "Fenster kaputt");
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));

        TicketResponse result = ticketService.getTicketById(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.title()).isEqualTo("Fenster kaputt");
        assertThat(result.description()).isEqualTo("Glas hat einen Riss");
        assertThat(result.category()).isEqualTo(TicketCategory.WINDOWS_DOORS);
        assertThat(result.location()).isEqualTo(TicketLocation.APARTMENT);
        assertThat(result.status()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void getTicketById_whenTicketDoesNotExist_throwsNotFoundException() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.getTicketById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Ticket 99 not found")
                .extracting("code")
                .isEqualTo("TICKET_NOT_FOUND");
    }

    @Test
    void createTicket_savesNewTicketWithStatusOpen() {
        CreateTicketRequest request = new CreateTicketRequest(
                "Tor klemmt", "Garagentor geht nicht auf", TicketCategory.OTHER, TicketLocation.GARAGE);
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TicketResponse result = ticketService.createTicket(request);

        ArgumentCaptor<Ticket> captor = ArgumentCaptor.forClass(Ticket.class);
        verify(ticketRepository).save(captor.capture());
        Ticket saved = captor.getValue();
        assertThat(saved.getTitle()).isEqualTo("Tor klemmt");
        assertThat(saved.getDescription()).isEqualTo("Garagentor geht nicht auf");
        assertThat(saved.getCategory()).isEqualTo(TicketCategory.OTHER);
        assertThat(saved.getLocation()).isEqualTo(TicketLocation.GARAGE);
        assertThat(saved.getStatus()).isEqualTo(TicketStatus.OPEN);
        assertThat(result.status()).isEqualTo(TicketStatus.OPEN);
    }

    @Test
    void updateStatus_whenTicketExists_changesStatus() {
        Ticket ticket = ticket(1L, "Fenster kaputt");
        when(ticketRepository.findById(1L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse result = ticketService.updateStatus(1L, new UpdateTicketStatusRequest(TicketStatus.IN_PROGRESS));

        assertThat(result.status()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void updateStatus_whenTicketDoesNotExist_throwsNotFoundException() {
        when(ticketRepository.findById(99L)).thenReturn(Optional.empty());
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(TicketStatus.DONE);

        assertThatThrownBy(() -> ticketService.updateStatus(99L, request))
                .isInstanceOf(NotFoundException.class);
        verify(ticketRepository, never()).save(any());
    }

    private static Ticket ticket(Long id, String title) {
        Ticket ticket = new Ticket(title, "Glas hat einen Riss", TicketCategory.WINDOWS_DOORS, TicketLocation.APARTMENT);
        ticket.setId(id);
        return ticket;
    }
}
