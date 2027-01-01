package de.mervekardes.backend.ticket;

import de.mervekardes.backend.ticket.dto.AssigneeJobCount;
import de.mervekardes.backend.user.AppUser;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long>, JpaSpecificationExecutor<Ticket> {

    @Override
    @EntityGraph(attributePaths = {"apartment.building", "assignee"})
    List<Ticket> findAll(Specification<Ticket> spec, Sort sort);

    boolean existsByAssigneeAndIdNotAndAppointmentFromBeforeAndAppointmentToAfter(
            AppUser assignee, Long ticketId, Instant to, Instant from);

    @Query("""
            select new de.mervekardes.backend.ticket.dto.AssigneeJobCount(t.assignee.id, count(t))
            from Ticket t
            where t.status = :status and t.assignee is not null
            group by t.assignee.id
            """)
    List<AssigneeJobCount> countPerAssignee(@Param("status") TicketStatus status);
}
