package de.mervekardes.backend.user.dto;

import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.Trade;

public record CraftsmanSummaryResponse(
        Long id,
        String fullName,
        String companyName,
        Trade trade,
        long openJobs
) {
    public static CraftsmanSummaryResponse from(AppUser craftsman, long openJobs) {
        return new CraftsmanSummaryResponse(
                craftsman.getId(),
                craftsman.getFullName(),
                craftsman.getCompanyName(),
                craftsman.getTrade(),
                openJobs
        );
    }
}
