package de.mervekardes.backend.ticket.dto;

import de.mervekardes.backend.ticket.TicketStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateTicketStatusRequest(
        @NotNull
        TicketStatus status
) {
}
