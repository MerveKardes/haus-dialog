package de.mervekardes.backend.user.dto;

import de.mervekardes.backend.user.Trade;

public record CraftsmanResponse(
        Long id,
        String fullName,
        String companyName,
        Trade trade
) {
}
