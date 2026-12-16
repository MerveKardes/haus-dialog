package de.mervekardes.backend.ticket.dto;

import jakarta.validation.constraints.NotNull;

public record PickAppointmentRequest(
        @NotNull
        Long proposalId
) {
}
