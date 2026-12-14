package de.mervekardes.backend.ticket.dto;

import jakarta.validation.constraints.NotNull;

public record AssignTicketRequest(
        @NotNull
        Long craftsmanId
) {
}
