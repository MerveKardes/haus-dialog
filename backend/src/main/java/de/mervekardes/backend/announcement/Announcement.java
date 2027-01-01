package de.mervekardes.backend.announcement;

import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.user.AppUser;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDate;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "announcements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Announcement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    @Column(nullable = false)
    private String title;

    @Setter
    @Column(nullable = false, length = 2000)
    private String body;

    @Setter
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private AnnouncementCategory category;

    @Setter
    private LocalDate eventDate;

    @Setter
    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "building_id")
    private Building building;

    @ManyToOne(fetch = LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private AppUser author;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Announcement(String title, String body, AnnouncementCategory category, LocalDate eventDate, Building building, AppUser author) {
        this.title = title;
        this.body = body;
        this.category = category;
        this.eventDate = eventDate;
        this.building = building;
        this.author = author;
    }
}
