package de.mervekardes.backend.ticket;

import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.user.AppUser;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "tickets")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ticket {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TicketCategory category;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TicketLocation location;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private TicketStatus status;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("appointmentFrom")
    private List<AppointmentProposal> proposals = new ArrayList<>();

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;

    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "assignee_id")
    private AppUser assignee;

    private Instant appointmentFrom;

    private Instant appointmentTo;

    private Instant assignedAt;

    private Instant doneAt;

    public Ticket(String title, String description, TicketCategory category, TicketLocation location) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.location = location;
        this.status = TicketStatus.OPEN;
    }
}
