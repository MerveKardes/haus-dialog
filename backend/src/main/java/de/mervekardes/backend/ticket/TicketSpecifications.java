package de.mervekardes.backend.ticket;

import de.mervekardes.backend.user.AppUser;
import org.springframework.data.jpa.domain.Specification;

final class TicketSpecifications {

    private TicketSpecifications() {
    }

    static Specification<Ticket> createdBy(AppUser user) {
        return (root, query, cb) -> cb.equal(root.get("createdBy"), user);
    }

    static Specification<Ticket> assignedTo(AppUser user) {
        return (root, query, cb) -> cb.equal(root.get("assignee"), user);
    }

    static Specification<Ticket> hasStatus(TicketStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Ticket> hasCategory(TicketCategory category) {
        return (root, query, cb) -> cb.equal(root.get("category"), category);
    }

    static Specification<Ticket> hasLocation(TicketLocation location) {
        return (root, query, cb) -> cb.equal(root.get("location"), location);
    }

    static Specification<Ticket> inBuilding(Long buildingId) {
        return (root, query, cb) -> cb.equal(root.get("apartment").get("building").get("id"), buildingId);
    }
}
