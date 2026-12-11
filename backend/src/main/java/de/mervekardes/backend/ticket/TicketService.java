package de.mervekardes.backend.ticket;

import de.mervekardes.backend.common.exception.ForbiddenException;
import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.ticket.dto.CreateTicketRequest;
import de.mervekardes.backend.ticket.dto.TicketResponse;
import de.mervekardes.backend.ticket.dto.UpdateTicketStatusRequest;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {

    private static final String TICKET_NOT_FOUND = "TICKET_NOT_FOUND";
    private static final String TICKET_ACCESS_DENIED = "TICKET_ACCESS_DENIED";
    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";

    private final TicketRepository ticketRepository;
    private final AppUserRepository appUserRepository;
    private final TicketMapper ticketMapper;

    public List<TicketResponse> getAllTickets(String email, TicketStatus status) {
        AppUser currentUser = findUser(email);

        List<Ticket> tickets = switch (currentUser.getRole()) {
            case TENANT -> status == null
                    ? ticketRepository.findAllByCreatedByOrderByCreatedAtDesc(currentUser)
                    : ticketRepository.findAllByCreatedByAndStatusOrderByCreatedAtDesc(currentUser, status);
            case CRAFTSMAN -> status == null
                    ? ticketRepository.findAllByAssigneeOrderByCreatedAtDesc(currentUser)
                    : ticketRepository.findAllByAssigneeAndStatusOrderByCreatedAtDesc(currentUser, status);
            case MANAGER -> status == null
                    ? ticketRepository.findAllByOrderByCreatedAtDesc()
                    : ticketRepository.findAllByStatusOrderByCreatedAtDesc(status);
        };

        return tickets.stream()
                .map(ticketMapper::toResponse)
                .toList();
    }

    public TicketResponse getTicketById(String email, Long id) {
        AppUser currentUser = findUser(email);
        Ticket ticket = findTicket(id);

        checkTicketAccess(ticket, currentUser);

        return ticketMapper.toResponse(ticket);
    }

    public TicketResponse createTicket(String email, CreateTicketRequest request) {
        AppUser tenant = findUser(email);

        if (tenant.getApartment() == null) {
            throw new IllegalStateException("Tenant " + tenant.getId() + " has no apartment");
        }

        Ticket ticket = ticketMapper.toEntity(request);
        ticket.setCreatedBy(tenant);
        ticket.setApartment(tenant.getApartment());

        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    public TicketResponse updateStatus(String email, Long id, UpdateTicketStatusRequest request) {
        AppUser currentUser = findUser(email);
        Ticket ticket = findTicket(id);

        checkTicketAccess(ticket, currentUser);

        ticket.setStatus(request.status());
        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    private Ticket findTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(TICKET_NOT_FOUND, "Ticket " + id + " not found"));
    }

    private AppUser findUser(String email) {
        return appUserRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException(USER_NOT_FOUND, "User not found"));
    }

    private void checkTicketAccess(Ticket ticket, AppUser currentUser) {
        boolean allowed = switch (currentUser.getRole()) {
            case MANAGER -> true;
            case TENANT -> isSameUser(ticket.getCreatedBy(), currentUser);
            case CRAFTSMAN -> isSameUser(ticket.getAssignee(), currentUser);
        };

        if (!allowed) {
            throw new ForbiddenException(TICKET_ACCESS_DENIED, "No access to ticket " + ticket.getId());
        }
    }

    private static boolean isSameUser(AppUser ticketUser, AppUser currentUser) {
        return ticketUser != null && ticketUser.getId().equals(currentUser.getId());
    }
}
