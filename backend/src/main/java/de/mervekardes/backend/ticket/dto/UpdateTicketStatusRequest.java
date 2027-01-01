package de.mervekardes.backend.ticket.dto;

import de.mervekardes.backend.ticket.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTicketStatusRequest(
        @NotNull
        TicketStatus status,

        @Size(max = 1000)
        String reason
) {
}
