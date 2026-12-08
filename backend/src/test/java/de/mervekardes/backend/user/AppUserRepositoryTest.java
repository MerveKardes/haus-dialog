package de.mervekardes.backend.user;

import de.mervekardes.backend.TestcontainersConfiguration;
import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.building.Building;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(TestcontainersConfiguration.class)
class AppUserRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private AppUserRepository appUserRepository;

    @Test
    void tenant_isSavedWithApartmentAndBuilding() {
        Building building = entityManager.persist(new Building("Haus 7", "Lindenhofstraße 7"));
        Apartment apartment = entityManager.persist(new Apartment(building, "3B", 2));
        entityManager.persist(AppUser.tenant("ayse@lindenhof.de", "hash", "Ayşe Demir", apartment));
        entityManager.flush();
        entityManager.clear();

        AppUser found = appUserRepository.findByEmail("ayse@lindenhof.de").orElseThrow();

        assertThat(found.getId()).isNotNull();
        assertThat(found.getRole()).isEqualTo(Role.TENANT);
        assertThat(found.getFullName()).isEqualTo("Ayşe Demir");
        assertThat(found.getApartment().getNumber()).isEqualTo("3B");
        assertThat(found.getApartment().getBuilding().getName()).isEqualTo("Haus 7");
        assertThat(found.getCompanyName()).isNull();
        assertThat(found.getTrade()).isNull();
    }

    @Test
    void craftsman_isSavedWithCompanyAndTrade() {
        entityManager.persist(AppUser.craftsman(
                "info@glaserei-schmidt.de", "hash", "Max Schmidt", "Glaserei Schmidt", Trade.GLAZIER));
        entityManager.flush();
        entityManager.clear();

        AppUser found = appUserRepository.findByEmail("info@glaserei-schmidt.de").orElseThrow();

        assertThat(found.getRole()).isEqualTo(Role.CRAFTSMAN);
        assertThat(found.getCompanyName()).isEqualTo("Glaserei Schmidt");
        assertThat(found.getTrade()).isEqualTo(Trade.GLAZIER);
        assertThat(found.getApartment()).isNull();
    }

    @Test
    void manager_hasNoApartmentAndNoCompany() {
        entityManager.persist(AppUser.manager("weber@lindenhof.de", "hash", "Sabine Weber"));
        entityManager.flush();
        entityManager.clear();

        AppUser found = appUserRepository.findByEmail("weber@lindenhof.de").orElseThrow();

        assertThat(found.getRole()).isEqualTo(Role.MANAGER);
        assertThat(found.getApartment()).isNull();
        assertThat(found.getCompanyName()).isNull();
        assertThat(found.getTrade()).isNull();
    }

    @Test
    void findByEmail_returnsEmptyForUnknownEmail() {
        assertThat(appUserRepository.findByEmail("nobody@lindenhof.de")).isEmpty();
    }

    @Test
    void duplicateEmail_isRejected() {
        appUserRepository.saveAndFlush(AppUser.manager("weber@lindenhof.de", "hash", "Sabine Weber"));
        AppUser sameEmail = AppUser.manager("weber@lindenhof.de", "hash", "Someone Else");

        assertThatThrownBy(() -> appUserRepository.saveAndFlush(sameEmail))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
