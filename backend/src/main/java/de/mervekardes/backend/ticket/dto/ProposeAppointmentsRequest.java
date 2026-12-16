package de.mervekardes.backend.ticket.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProposeAppointmentsRequest(
        @NotNull @Size(min = 1, max = 3)
        List<@NotNull @Valid AppointmentWindow> proposals
) {
}
