package de.mervekardes.backend.common.seed;

import de.mervekardes.backend.TestcontainersConfiguration;
import de.mervekardes.backend.building.ApartmentRepository;
import de.mervekardes.backend.building.BuildingRepository;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import de.mervekardes.backend.user.Role;
import de.mervekardes.backend.user.Trade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static de.mervekardes.backend.common.seed.DemoDataSeeder.BUILDING_COUNT;
import static de.mervekardes.backend.common.seed.DemoDataSeeder.FLOORS;
import static de.mervekardes.backend.common.seed.DemoDataSeeder.UNITS;
import static org.assertj.core.api.Assertions.assertThat;

// Tests run with the default "dev" profile, so the seeder already ran when the context started.
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class DemoDataSeederTest {

    @Autowired
    private DemoDataSeeder seeder;

    @Autowired
    private BuildingRepository buildingRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.seed.demo-password}")
    private String demoPassword;

    @Test
    void seedsBuildingsAndApartments() {
        assertThat(buildingRepository.count()).isEqualTo(BUILDING_COUNT);
        assertThat(apartmentRepository.count()).isEqualTo((long) BUILDING_COUNT * FLOORS * UNITS.size());
    }

    @Test
    void seedsTenantsInApartmentsWithSomeVacancies() {
        List<AppUser> tenants = appUserRepository.findAllByRole(Role.TENANT);

        assertThat(tenants).isNotEmpty().allSatisfy(tenant -> assertThat(tenant.getApartment()).isNotNull());
        assertThat((long) tenants.size()).isLessThan(apartmentRepository.count());
    }

    @Test
    void seedsManagersWithoutApartment() {
        assertThat(appUserRepository.findAllByRole(Role.MANAGER))
                .hasSize(2)
                .allSatisfy(manager -> assertThat(manager.getApartment()).isNull());
    }

    @Test
    void seedsOneCraftsmanPerMainTrade() {
        assertThat(appUserRepository.findAllByRole(Role.CRAFTSMAN))
                .extracting(AppUser::getTrade)
                .containsExactlyInAnyOrder(Trade.GLAZIER, Trade.PLUMBER, Trade.ELECTRICIAN,
                        Trade.HEATING, Trade.CARETAKER);
    }

    @Test
    void demoTenantLivesInHaus7Apartment3B() {
        AppUser ayse = appUserRepository.findByEmail("ayse.demir@lindenhof.example").orElseThrow();

        assertThat(ayse.getRole()).isEqualTo(Role.TENANT);
        assertThat(ayse.getApartment().getNumber()).isEqualTo("3B");
        assertThat(ayse.getApartment().getBuilding().getName()).isEqualTo("Haus 7");
    }

    @Test
    void passwordsAreStoredAsBcryptHashes() {
        AppUser manager = appUserRepository.findByEmail("sabine.weber@lindenhof.example").orElseThrow();

        assertThat(manager.getPasswordHash())
                .isNotEqualTo(demoPassword)
                .startsWith("$2a$");
        assertThat(passwordEncoder.matches(demoPassword, manager.getPasswordHash())).isTrue();
    }

    @Test
    void runningAgain_addsNothing() {
        long buildings = buildingRepository.count();
        long apartments = apartmentRepository.count();
        long users = appUserRepository.count();

        seeder.run(null);

        assertThat(buildingRepository.count()).isEqualTo(buildings);
        assertThat(apartmentRepository.count()).isEqualTo(apartments);
        assertThat(appUserRepository.count()).isEqualTo(users);
    }
}
