package de.mervekardes.backend.user.dto;

import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.Trade;

public record CraftsmanResponse(
        Long id,
        String fullName,
        String companyName,
        Trade trade
) {
    public static CraftsmanResponse from(AppUser craftsman) {
        return new CraftsmanResponse(
                craftsman.getId(),
                craftsman.getFullName(),
                craftsman.getCompanyName(),
                craftsman.getTrade()
        );
    }
}
