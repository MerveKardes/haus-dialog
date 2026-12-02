package de.mervekardes.backend.ticket.dto;

import de.mervekardes.backend.ticket.TicketCategory;
import de.mervekardes.backend.ticket.TicketLocation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank
        @Size(max = 255)
        String title,

        @NotBlank
        @Size(max = 500)
        String description,

        @NotNull
        TicketCategory category,

        @NotNull
        TicketLocation location
) {
}
