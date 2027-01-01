package de.mervekardes.backend.ticket;

import de.mervekardes.backend.common.exception.BadRequestException;
import de.mervekardes.backend.common.exception.ForbiddenException;
import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.ticket.dto.*;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import de.mervekardes.backend.user.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static de.mervekardes.backend.ticket.TicketSpecifications.*;

@Service
@RequiredArgsConstructor
public class TicketService {

    private static final String TICKET_NOT_FOUND = "TICKET_NOT_FOUND";
    private static final String TICKET_ACCESS_DENIED = "TICKET_ACCESS_DENIED";
    private static final String USER_NOT_FOUND = "USER_NOT_FOUND";
    private static final String PAYMENT_TICKET_NOT_ASSIGNABLE = "PAYMENT_TICKET_NOT_ASSIGNABLE";
    private static final String INVALID_STATUS_TRANSITION = "INVALID_STATUS_TRANSITION";
    private static final String INVALID_ASSIGNEE = "INVALID_ASSIGNEE";
    private static final String TICKET_NOT_IN_PROGRESS = "TICKET_NOT_IN_PROGRESS";
    private static final String INVALID_APPOINTMENT_WINDOW = "INVALID_APPOINTMENT_WINDOW";
    private static final String APPOINTMENT_IN_PAST = "APPOINTMENT_IN_PAST";
    private static final String APPOINTMENT_SLOT_TAKEN = "APPOINTMENT_SLOT_TAKEN";
    private static final String PROPOSAL_NOT_FOUND = "PROPOSAL_NOT_FOUND";
    private static final String TICKET_NOT_EDITABLE = "TICKET_NOT_EDITABLE";
    private static final String CLOSE_REASON_REQUIRED = "CLOSE_REASON_REQUIRED";

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt");

    private final TicketRepository ticketRepository;
    private final TicketCommentRepository ticketCommentRepository;
    private final AppUserRepository appUserRepository;
    private final TicketMapper ticketMapper;
    private final Clock clock;

    public List<TicketResponse> getAllTickets(String email, TicketFilter filter) {
        AppUser currentUser = findUser(email);

        List<Specification<Ticket>> conditions = new ArrayList<>();

        switch (currentUser.getRole()) {
            case TENANT -> conditions.add(createdBy(currentUser));
            case CRAFTSMAN -> conditions.add(assignedTo(currentUser));
            case MANAGER -> conditions.add(Specification.unrestricted());
        }

        if (filter.status() != null) {
            conditions.add(hasStatus(filter.status()));
        }
        if (filter.category() != null) {
            conditions.add(hasCategory(filter.category()));
        }
        if (filter.location() != null) {
            conditions.add(hasLocation(filter.location()));
        }
        if (filter.buildingId() != null) {
            conditions.add(inBuilding(filter.buildingId()));
        }

        return ticketRepository.findAll(Specification.allOf(conditions), NEWEST_FIRST).stream()
                .map(ticketMapper::toResponse)
                .toList();
    }

    public TicketResponse getTicketById(String email, Long id) {
        AppUser currentUser = findUser(email);
        Ticket ticket = findAccessibleTicket(currentUser, id);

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

    public TicketResponse updateTicket(String email, Long id, UpdateTicketRequest request) {
        AppUser currentUser = findUser(email);
        Ticket ticket = findAccessibleTicket(currentUser, id);

        if (ticket.getStatus() != TicketStatus.OPEN) {
            throw new BadRequestException(TICKET_NOT_EDITABLE, "Ticket " + id + " can only be edited while open");
        }

        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setCategory(request.category());
        ticket.setLocation(request.location());

        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    @Transactional
    public TicketResponse updateStatus(String email, Long id, UpdateTicketStatusRequest request) {
        AppUser currentUser = findUser(email);
        Ticket ticket = findAccessibleTicket(currentUser, id);

        TicketStatus targetStatus = request.status();

        if (!isAllowedTransition(ticket, targetStatus, currentUser.getRole())) {
            throw new BadRequestException(INVALID_STATUS_TRANSITION,
                    "Ticket " + id + " cannot change from " + ticket.getStatus() + " to " + targetStatus);
        }

        String reason = request.reason() == null ? "" : request.reason().strip();

        if (ticket.getStatus() == TicketStatus.OPEN && targetStatus == TicketStatus.DONE && reason.isEmpty()) {
            throw new BadRequestException(CLOSE_REASON_REQUIRED,
                    "Closing ticket " + id + " without a craftsman needs a reason");
        }

        if (targetStatus == TicketStatus.DONE) {
            markDone(ticket);
        } else {
            reopen(ticket);
        }

        Ticket saved = ticketRepository.save(ticket);

        if (!reason.isEmpty()) {
            ticketCommentRepository.save(new TicketComment(saved, currentUser, reason));
        }

        return ticketMapper.toResponse(saved);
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
        clearAppointment(ticket);

        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    public TicketResponse proposeAppointments(String email, Long id, ProposeAppointmentsRequest request) {
        AppUser currentUser = findUser(email);
        Ticket ticket = findAccessibleTicket(currentUser, id);

        if (ticket.getStatus() != TicketStatus.IN_PROGRESS) {
            throw new BadRequestException(TICKET_NOT_IN_PROGRESS, "Ticket " + id + " is not in progress");
        }

        for (AppointmentWindow window : request.proposals()) {
            validateWindow(ticket, window.appointmentFrom(), window.appointmentTo());
        }

        clearAppointment(ticket);
        for (AppointmentWindow window : request.proposals()) {
            ticket.getProposals().add(
                    new AppointmentProposal(ticket, window.appointmentFrom(), window.appointmentTo()));
        }

        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }

    public TicketResponse pickAppointment(String email, Long id, PickAppointmentRequest request) {
        AppUser currentUser = findUser(email);
        Ticket ticket = findAccessibleTicket(currentUser, id);

        if (ticket.getStatus() != TicketStatus.IN_PROGRESS) {
            throw new BadRequestException(TICKET_NOT_IN_PROGRESS, "Ticket " + id + " is not in progress");
        }

        AppointmentProposal proposal = ticket.getProposals().stream()
                .filter(p -> Objects.equals(p.getId(), request.proposalId()))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(PROPOSAL_NOT_FOUND,
                        "Proposal " + request.proposalId() + " does not belong to ticket " + id));

        validateWindow(ticket, proposal.getAppointmentFrom(), proposal.getAppointmentTo());

        ticket.setAppointmentFrom(proposal.getAppointmentFrom());
        ticket.setAppointmentTo(proposal.getAppointmentTo());
        ticket.getProposals().clear();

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

    Ticket findAccessibleTicket(AppUser user, Long id) {
        Ticket ticket = findTicket(id);
        checkTicketAccess(ticket, user);

        return ticket;
    }

    private static boolean isSameUser(AppUser ticketUser, AppUser currentUser) {
        return ticketUser != null && ticketUser.getId().equals(currentUser.getId());
    }

    private static boolean isAllowedTransition(Ticket ticket, TicketStatus to, Role role) {
        TicketStatus from = ticket.getStatus();
        return switch (to) {
            case DONE -> (from == TicketStatus.IN_PROGRESS && (role == Role.MANAGER || role == Role.CRAFTSMAN))
                    || (from == TicketStatus.OPEN && role == Role.MANAGER);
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
        clearAppointment(ticket);
    }

    private void validateWindow(Ticket ticket, Instant from, Instant to) {
        if (!to.isAfter(from)) {
            throw new BadRequestException(INVALID_APPOINTMENT_WINDOW,
                    "Appointment end must be after its start");
        }

        if (from.isBefore(Instant.now(clock))) {
            throw new BadRequestException(APPOINTMENT_IN_PAST,
                    "Appointment must not be in the past");
        }

        if (ticketRepository.existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
                ticket.getAssignee(), ticket.getId(), to, from)) {
            throw new BadRequestException(APPOINTMENT_SLOT_TAKEN,
                    "The craftsman already has an appointment in this window");
        }
    }

    private void clearAppointment(Ticket ticket) {
        ticket.setAppointmentFrom(null);
        ticket.setAppointmentTo(null);
        ticket.getProposals().clear();
    }
}
