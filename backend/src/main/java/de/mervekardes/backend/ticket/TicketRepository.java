package de.mervekardes.backend.ticket;

import de.mervekardes.backend.user.AppUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findAllByOrderByCreatedAtDesc();

    List<Ticket> findAllByStatusOrderByCreatedAtDesc(TicketStatus status);

    List<Ticket> findAllByCreatedByOrderByCreatedAtDesc(AppUser createdBy);

    List<Ticket> findAllByAssigneeOrderByCreatedAtDesc(AppUser assignee);

    List<Ticket> findAllByCreatedByAndStatusOrderByCreatedAtDesc(
            AppUser createdBy, TicketStatus status
    );

    List<Ticket> findAllByAssigneeAndStatusOrderByCreatedAtDesc(
            AppUser assignee, TicketStatus status
    );

    boolean existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
            AppUser assignee, Long ticketId, Instant to, Instant from);
}
