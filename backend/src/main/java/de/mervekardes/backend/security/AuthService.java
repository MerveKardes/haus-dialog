package de.mervekardes.backend.security;

import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.common.exception.NotFoundException;
import de.mervekardes.backend.security.dto.CurrentUserResponse;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AppUserRepository appUserRepository;

    @Transactional(readOnly = true)
    public CurrentUserResponse getCurrentUser(String email) {
        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("USER_NOT_FOUND", "User not found"));

        Apartment apartment = user.getApartment();
        return new CurrentUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                apartment == null ? null : apartment.getId(),
                apartment == null ? null : apartment.getNumber(),
                apartment == null ? null : apartment.getBuilding().getId(),
                apartment == null ? null : apartment.getBuilding().getName(),
                user.getCompanyName(),
                user.getTrade()
        );
    }
}
