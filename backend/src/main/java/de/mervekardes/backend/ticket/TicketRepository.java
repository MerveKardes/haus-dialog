package de.mervekardes.backend.ticket;

import de.mervekardes.backend.user.AppUser;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    @Override
    @EntityGraph(attributePaths = {"apartment.building", "assignee"})
    List<Ticket> findAll(Specification<Ticket> spec, Sort sort);

    boolean existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
            AppUser assignee, Long ticketId, Instant to, Instant from);
}
