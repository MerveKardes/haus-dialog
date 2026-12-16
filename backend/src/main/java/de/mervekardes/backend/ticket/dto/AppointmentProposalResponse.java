package de.mervekardes.backend.ticket.dto;

import de.mervekardes.backend.ticket.AppointmentProposal;

import java.time.Instant;

public record AppointmentProposalResponse(
        Long id,
        Instant appointmentFrom,
        Instant appointmentTo
) {
    public static AppointmentProposalResponse from(AppointmentProposal proposal) {
        return new AppointmentProposalResponse(
                proposal.getId(),
                proposal.getAppointmentFrom(),
                proposal.getAppointmentTo()
        );
    }
}
