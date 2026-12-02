package de.mervekardes.backend.ticket;

import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.ticket.dto.CreateTicketRequest;
import de.mervekardes.backend.ticket.dto.TicketResponse;
import de.mervekardes.backend.ticket.dto.UpdateTicketStatusRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {

    private static final String TICKET_NOT_FOUND = "TICKET_NOT_FOUND";

    private final TicketRepository ticketRepository;
    private final TicketMapper ticketMapper;

    public List<TicketResponse> getAllTickets(TicketStatus status) {
        List<Ticket> tickets = (status == null)
                ? ticketRepository.findAllByOrderByCreatedAtDesc()
                : ticketRepository.findAllByStatusOrderByCreatedAtDesc(status);

        return tickets.stream().map(ticketMapper::toResponse).toList();
    }

    public TicketResponse getTicketById(Long id) {
        return ticketMapper.toResponse(findTicket(id));
    }

    public TicketResponse createTicket(CreateTicketRequest request) {
        Ticket ticket = ticketMapper.toEntity(request);
        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    public TicketResponse updateStatus(Long id, UpdateTicketStatusRequest request) {
        Ticket ticket = findTicket(id);
        ticket.setStatus(request.status());
        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    private Ticket findTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(TICKET_NOT_FOUND, "Ticket " + id + " not found"));
    }
}
