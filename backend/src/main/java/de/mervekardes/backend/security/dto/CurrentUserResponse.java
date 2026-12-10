package de.mervekardes.backend.security.dto;

import de.mervekardes.backend.user.Role;
import de.mervekardes.backend.user.Trade;

/**
 * The logged-in user. Tenants have the apartment and building fields, craftsmen the company
 * and trade fields; the other group is null (managers have neither).
 */
public record CurrentUserResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        Long apartmentId,
        String apartmentNumber,
        Long buildingId,
        String buildingName,
        String companyName,
        Trade trade
) {
}
