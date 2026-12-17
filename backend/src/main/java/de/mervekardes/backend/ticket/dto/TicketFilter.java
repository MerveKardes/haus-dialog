package de.mervekardes.backend.ticket.dto;

import de.mervekardes.backend.ticket.TicketCategory;
import de.mervekardes.backend.ticket.TicketLocation;
import de.mervekardes.backend.ticket.TicketStatus;

public record TicketFilter(
        TicketStatus status,
        TicketCategory category,
        TicketLocation location,
        Long buildingId
) {
}
