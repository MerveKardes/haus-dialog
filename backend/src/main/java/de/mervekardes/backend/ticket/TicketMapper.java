package de.mervekardes.backend.ticket;

import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.ticket.dto.AppointmentProposalResponse;
import de.mervekardes.backend.ticket.dto.CreateTicketRequest;
import de.mervekardes.backend.ticket.dto.TicketResponse;
import de.mervekardes.backend.user.dto.CraftsmanResponse;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {

    public TicketResponse toResponse(Ticket ticket) {
        Apartment apartment = ticket.getApartment();
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory(),
                ticket.getLocation(),
                ticket.getStatus(),
                apartment == null ? null : apartment.getBuilding().getName(),
                apartment == null ? null : apartment.getNumber(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getAssignee() == null ? null : CraftsmanResponse.from(ticket.getAssignee()),
                ticket.getAssignedAt(),
                ticket.getDoneAt(),
                ticket.getAppointmentFrom(),
                ticket.getAppointmentTo(),
                ticket.getProposals().stream().map(AppointmentProposalResponse::from).toList()
        );
    }

    public Ticket toEntity(CreateTicketRequest request) {
        return new Ticket(
                request.title(),
                request.description(),
                request.category(),
                request.location()
        );
    }
}
