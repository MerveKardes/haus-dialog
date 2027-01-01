package de.mervekardes.backend.announcement.dto;

import de.mervekardes.backend.announcement.AnnouncementCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AnnouncementRequest(
        @NotBlank
        @Size(max = 255)
        String title,

        @NotBlank
        @Size(max = 2000)
        String body,

        @NotNull
        AnnouncementCategory category,

        LocalDate eventDate,

        Long buildingId
) {
}
