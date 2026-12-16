package de.mervekardes.backend.ticket.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record AppointmentWindow(
        @NotNull
        Instant appointmentFrom,

        @NotNull
        Instant appointmentTo
) {
}
