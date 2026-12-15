package de.mervekardes.backend.ticket;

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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketService {

    private static final String TICKET_NOT_FOUND = "TICKET_NOT_FOUND";
    private static final String TICKET_ACCESS_DENIED = "TICKET_ACCESS_DENIED";
    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";
    private static final String PAYMENT_TICKET_NOT_ASSIGNABLE = "PAYMENT_TICKET_NOT_ASSIGNABLE";
    private static final String INVALID_STATUS_TRANSITION = "INVALID_STATUS_TRANSITION";
    private static final String INVALID_ASSIGNEE = "INVALID_ASSIGNEE";

    private final TicketRepository ticketRepository;
    private final AppUserRepository appUserRepository;
    private final TicketMapper ticketMapper;
    private final Clock clock;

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

        TicketStatus targetStatus = request.status();

        if (!isAllowedTransition(ticket, targetStatus, currentUser.getRole())) {
            throw new BadRequestException(INVALID_STATUS_TRANSITION,
                    "Ticket " + id + " cannot change from " + ticket.getStatus() + " to " + targetStatus);
        }

        if (targetStatus == TicketStatus.DONE) {
            markDone(ticket);
        } else {
            reopen(ticket);
        }

        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    public TicketResponse assignCraftsman(Long id, AssignTicketRequest request) {
        Ticket ticket = findTicket(id);

        if (ticket.getCategory() == TicketCategory.PAYMENT) {
            throw new BadRequestException(PAYMENT_TICKET_NOT_ASSIGNABLE,
                    "Payment tickets cannot be assigned to a craftsman");
        }

        if (ticket.getStatus() == TicketStatus.DONE) {
            throw new BadRequestException(INVALID_STATUS_TRANSITION,
                    "Ticket " + id + " is done and cannot be assigned");
        }

        AppUser craftsman = findCraftsman(request.craftsmanId());

        ticket.setAssignee(craftsman);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setAssignedAt(Instant.now(clock));
        ticket.setAppointmentFrom(null);
        ticket.setAppointmentTo(null);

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

    private AppUser findCraftsman(Long id) {
        return appUserRepository.findById(id)
                .filter(user -> user.getRole() == Role.CRAFTSMAN)
                .orElseThrow(() -> new BadRequestException(INVALID_ASSIGNEE,
                        "User " + id + " is not a craftsman"));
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

    private static boolean isAllowedTransition(Ticket ticket, TicketStatus to, Role role) {
        TicketStatus from = ticket.getStatus();
        return switch (to) {
            case DONE -> (from == TicketStatus.IN_PROGRESS && (role == Role.MANAGER || role == Role.CRAFTSMAN))
                    || (from == TicketStatus.OPEN && ticket.getCategory() == TicketCategory.PAYMENT
                    && role == Role.MANAGER);
            case OPEN -> from == TicketStatus.DONE && role == Role.MANAGER;
            case IN_PROGRESS -> false;
        };
    }

    private void markDone(Ticket ticket) {
        ticket.setStatus(TicketStatus.DONE);
        ticket.setDoneAt(Instant.now(clock));
    }

    private void reopen(Ticket ticket) {
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setAssignee(null);
        ticket.setAssignedAt(null);
        ticket.setDoneAt(null);
        ticket.setAppointmentFrom(null);
        ticket.setAppointmentTo(null);
    }
}
