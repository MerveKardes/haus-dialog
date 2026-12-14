package de.mervekardes.backend.user;

import de.mervekardes.backend.user.dto.CraftsmanResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CraftsmanService {

    private final AppUserRepository appUserRepository;

    public List<CraftsmanResponse> getCraftsmen(Trade trade) {
        List<AppUser> craftsmen = (trade == null)
                ? appUserRepository.findAllByRoleOrderByCompanyNameAsc(Role.CRAFTSMAN)
                : appUserRepository.findAllByRoleAndTradeOrderByCompanyNameAsc(Role.CRAFTSMAN, trade);

        return craftsmen.stream().map(this::toResponse).toList();
    }

    private CraftsmanResponse toResponse(AppUser craftsman) {
        return new CraftsmanResponse(
                craftsman.getId(),
                craftsman.getFullName(),
                craftsman.getCompanyName(),
                craftsman.getTrade()
        );
    }
}
