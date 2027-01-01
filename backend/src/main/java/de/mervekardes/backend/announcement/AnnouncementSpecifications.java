package de.mervekardes.backend.announcement;

import de.mervekardes.backend.building.Building;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

final class AnnouncementSpecifications {

    private AnnouncementSpecifications() {
    }

    static Specification<Announcement> hasCategory(AnnouncementCategory category) {
        return (root, query, cb) -> cb.equal(root.get("category"), category);
    }

    static Specification<Announcement> visibleTo(Building building) {
        return (root, query, cb) -> cb.or(
                cb.isNull(root.get("building")),
                cb.equal(root.get("building"), building)
        );
    }

    static Specification<Announcement> isUpcoming(LocalDate today) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("eventDate"), today);
    }
}
