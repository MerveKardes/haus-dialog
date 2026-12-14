package de.mervekardes.backend.user;

import de.mervekardes.backend.user.dto.CraftsmanResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CraftsmanServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    private CraftsmanService craftsmanService;

    private AppUser glazier;
    private AppUser plumber;

    @BeforeEach
    void setUp() {
        craftsmanService = new CraftsmanService(appUserRepository);

        glazier = withId(3L, AppUser.craftsman("max@glaserei.example", "hash", "Max Schmidt",
                "Glaserei Schmidt", Trade.GLAZIER));
        plumber = withId(4L, AppUser.craftsman("emre@sanitaer.example", "hash", "Emre Yılmaz",
                "Sanitär Yılmaz", Trade.PLUMBER));
    }

    @Test
    void getCraftsmen_withoutTrade_returnsAllCraftsmen() {
        when(appUserRepository.findAllByRoleOrderByCompanyNameAsc(Role.CRAFTSMAN))
                .thenReturn(List.of(glazier, plumber));

        List<CraftsmanResponse> result = craftsmanService.getCraftsmen(null);

        assertThat(result).containsExactly(
                new CraftsmanResponse(3L, "Max Schmidt", "Glaserei Schmidt", Trade.GLAZIER),
                new CraftsmanResponse(4L, "Emre Yılmaz", "Sanitär Yılmaz", Trade.PLUMBER));
        verify(appUserRepository, never()).findAllByRoleAndTradeOrderByCompanyNameAsc(any(), any());
    }

    @Test
    void getCraftsmen_withTrade_returnsOnlyThatTrade() {
        when(appUserRepository.findAllByRoleAndTradeOrderByCompanyNameAsc(Role.CRAFTSMAN, Trade.GLAZIER))
                .thenReturn(List.of(glazier));

        List<CraftsmanResponse> result = craftsmanService.getCraftsmen(Trade.GLAZIER);

        assertThat(result).containsExactly(
                new CraftsmanResponse(3L, "Max Schmidt", "Glaserei Schmidt", Trade.GLAZIER));
        verify(appUserRepository, never()).findAllByRoleOrderByCompanyNameAsc(any());
    }

    @Test
    void getCraftsmen_withTradeWithoutCraftsmen_returnsEmptyList() {
        when(appUserRepository.findAllByRoleAndTradeOrderByCompanyNameAsc(Role.CRAFTSMAN, Trade.OTHER))
                .thenReturn(List.of());

        assertThat(craftsmanService.getCraftsmen(Trade.OTHER)).isEmpty();
    }

    private static AppUser withId(Long id, AppUser user) {
        user.setId(id);
        return user;
    }
}
