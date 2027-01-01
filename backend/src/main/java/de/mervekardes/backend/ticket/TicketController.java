package de.mervekardes.backend.ticket;

import de.mervekardes.backend.ticket.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @GetMapping
    public List<TicketResponse> getAllTickets(@RequestParam(required = false) TicketStatus status,
                                              @RequestParam(required = false) TicketCategory category,
                                              @RequestParam(required = false) TicketLocation location,
                                              @RequestParam(required = false) Long buildingId,
                                              Authentication authentication) {
        TicketFilter filter = new TicketFilter(status, category, location, buildingId);
        return ticketService.getAllTickets(authentication.getName(), filter);
    }

    @GetMapping("/{id}")
    public TicketResponse getTicket(@PathVariable Long id, Authentication authentication) {
        return ticketService.getTicketById(authentication.getName(), id);
    }

    @PostMapping
    public ResponseEntity<TicketResponse> createTicket(@Valid @RequestBody CreateTicketRequest request,
                                                       Authentication authentication) {
        TicketResponse response = ticketService.createTicket(authentication.getName(), request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{id}")
    public TicketResponse updateTicket(@PathVariable Long id, @Valid @RequestBody UpdateTicketRequest request,
                                       Authentication authentication) {
        return ticketService.updateTicket(authentication.getName(), id, request);
    }

    @PatchMapping("/{id}/status")
    public TicketResponse updateStatus(@PathVariable Long id, @Valid @RequestBody UpdateTicketStatusRequest request,
                                       Authentication authentication) {
        return ticketService.updateStatus(authentication.getName(), id, request);
    }

    @PatchMapping("/{id}/assignee")
    public TicketResponse assignCraftsman(@PathVariable Long id, @Valid @RequestBody AssignTicketRequest request) {
        return ticketService.assignCraftsman(id, request);
    }

    @PutMapping("/{id}/appointment-proposals")
    public TicketResponse proposeAppointments(@PathVariable Long id,
                                              @Valid @RequestBody ProposeAppointmentsRequest request,
                                              Authentication authentication) {
        return ticketService.proposeAppointments(authentication.getName(), id, request);
    }

    @PatchMapping("/{id}/appointment")
    public TicketResponse pickAppointment(@PathVariable Long id,
                                          @Valid @RequestBody PickAppointmentRequest request,
                                          Authentication authentication) {
        return ticketService.pickAppointment(authentication.getName(), id, request);
    }
}
