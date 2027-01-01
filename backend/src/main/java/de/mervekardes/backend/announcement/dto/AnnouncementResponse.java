package de.mervekardes.backend.announcement.dto;

import de.mervekardes.backend.announcement.Announcement;
import de.mervekardes.backend.announcement.AnnouncementCategory;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.user.AppUser;

import java.time.Instant;
import java.time.LocalDate;

public record AnnouncementResponse(
        Long id,
        String title,
        String body,
        AnnouncementCategory category,
        LocalDate eventDate,
        Long buildingId,
        String buildingName,
        String authorName,
        Instant createdAt
        ) {

    public static AnnouncementResponse from(Announcement announcement) {
        AppUser author = announcement.getAuthor();
        Building building = announcement.getBuilding();
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getTitle(),
                announcement.getBody(),
                announcement.getCategory(),
                announcement.getEventDate(),
                building == null ? null : building.getId(),
                building == null ? null : building.getName(),
                author.getFullName(),
                announcement.getCreatedAt()
        );
    }
}
