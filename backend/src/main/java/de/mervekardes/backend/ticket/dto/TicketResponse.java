package de.mervekardes.backend.ticket.dto;

import de.mervekardes.backend.ticket.TicketCategory;
import de.mervekardes.backend.ticket.TicketLocation;
import de.mervekardes.backend.ticket.TicketStatus;
import de.mervekardes.backend.user.dto.CraftsmanResponse;

import java.time.Instant;
import java.util.List;

public record TicketResponse(
        Long id,
        String title,
        String description,
        TicketCategory category,
        TicketLocation location,
        TicketStatus status,
        String buildingName,
        String apartmentNumber,
        Instant createdAt,
        Instant updatedAt,
        CraftsmanResponse assignee,
        Instant assignedAt,
        Instant doneAt,
        Instant appointmentFrom,
        Instant appointmentTo,
        List<AppointmentProposalResponse> proposals
) {
}
