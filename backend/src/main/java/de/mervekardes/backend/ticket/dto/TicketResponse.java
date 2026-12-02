package de.mervekardes.backend.ticket.dto;

import de.mervekardes.backend.ticket.TicketCategory;
import de.mervekardes.backend.ticket.TicketLocation;
import de.mervekardes.backend.ticket.TicketStatus;

import java.time.Instant;

public record TicketResponse(
        Long id,
        String title,
        String description,
        TicketCategory category,
        TicketLocation location,
        TicketStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
