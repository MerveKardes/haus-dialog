package de.mervekardes.backend.ticket;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

import static jakarta.persistence.FetchType.LAZY;
import static lombok.AccessLevel.PROTECTED;

@Entity
@Table(name = "appointment_proposals")
@Getter
@NoArgsConstructor(access = PROTECTED)
public class AppointmentProposal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @Column(nullable = false)
    private Instant appointmentFrom;

    @Column(nullable = false)
    private Instant appointmentTo;

    AppointmentProposal(Ticket ticket, Instant appointmentFrom, Instant appointmentTo) {
        this.ticket = ticket;
        this.appointmentFrom = appointmentFrom;
        this.appointmentTo = appointmentTo;
    }
}
