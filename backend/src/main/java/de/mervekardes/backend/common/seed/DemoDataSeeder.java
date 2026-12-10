package de.mervekardes.backend.common.seed;

import de.mervekardes.backend.building.Apartment;
import de.mervekardes.backend.building.ApartmentRepository;
import de.mervekardes.backend.building.Building;
import de.mervekardes.backend.building.BuildingRepository;
import de.mervekardes.backend.user.AppUser;
import de.mervekardes.backend.user.AppUserRepository;
import de.mervekardes.backend.user.Trade;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Fills an empty local database with the demo complex "Wohnanlage Lindenhof":
 * 22 buildings with 12 apartments each, tenants, managers and craftsmen.
 * Runs only if {@code app.seed.enabled} is true (always in {@code dev}, in {@code prod} with
 * {@code SEED_DEMO_DATA=true}) and only while there are no users, so a restart adds nothing.
 */
@Slf4j
@Component
@ConditionalOnBooleanProperty("app.seed.enabled")
public class DemoDataSeeder implements ApplicationRunner {

    static final int BUILDING_COUNT = 22;
    static final int FLOORS = 4;
    static final List<String> UNITS = List.of("A", "B", "C");

    private static final String DOMAIN = "lindenhof.example";

    /** Named demo tenants for trying the app, keyed by "building number/apartment number". */
    private static final Map<String, DemoTenant> DEMO_TENANTS = Map.of(
            "7/3B", new DemoTenant("Ayşe Demir", "ayse.demir@" + DOMAIN),
            "12/2A", new DemoTenant("Jonas Becker", "jonas.becker@" + DOMAIN));

    private static final List<String> FIRST_NAMES = List.of(
            "Anna", "Mehmet", "Sophie", "Lukas", "Fatma", "Paul", "Marie", "Ali", "Lea", "Felix",
            "Elif", "Jan", "Katarzyna", "Tim", "Olena", "Max", "Hannah", "Can", "Laura", "Piotr",
            "Emma", "David", "Zeynep", "Noah");

    private static final List<String> LAST_NAMES = List.of(
            "Müller", "Yıldız", "Schneider", "Fischer", "Kaya", "Weber", "Nowak", "Meyer", "Wagner",
            "Öztürk", "Becker", "Schulz", "Hoffmann", "Koch", "Richter", "Klein", "Wolf", "Popescu",
            "Neumann", "Schwarz", "Zimmermann", "Braun", "Kovalenko", "Hartmann");

    private final BuildingRepository buildingRepository;
    private final ApartmentRepository apartmentRepository;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoDataSeeder(BuildingRepository buildingRepository,
                          ApartmentRepository apartmentRepository,
                          AppUserRepository appUserRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${app.seed.demo-password}") String demoPassword) {
        this.buildingRepository = buildingRepository;
        this.apartmentRepository = apartmentRepository;
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (appUserRepository.count() > 0) {
            log.info("Demo data: users already exist, nothing seeded");
            return;
        }

        // Hash once: BCrypt is slow on purpose, and all demo accounts share one password.
        String passwordHash = passwordEncoder.encode(demoPassword);

        List<Building> buildings = new ArrayList<>();
        List<Apartment> apartments = new ArrayList<>();
        List<AppUser> users = new ArrayList<>();

        int apartmentIndex = 0;
        for (int houseNumber = 1; houseNumber <= BUILDING_COUNT; houseNumber++) {
            Building building = new Building("Haus " + houseNumber, "Lindenhofstraße " + houseNumber);
            buildings.add(building);

            for (int floor = 1; floor <= FLOORS; floor++) {
                for (String unit : UNITS) {
                    Apartment apartment = new Apartment(building, floor + unit, floor);
                    apartments.add(apartment);

                    AppUser tenant = tenantFor(houseNumber, apartment, apartmentIndex, passwordHash);
                    if (tenant != null) {
                        users.add(tenant);
                    }
                    apartmentIndex++;
                }
            }
        }

        users.addAll(managers(passwordHash));
        users.addAll(craftsmen(passwordHash));

        buildingRepository.saveAll(buildings);
        apartmentRepository.saveAll(apartments);
        appUserRepository.saveAll(users);

        log.info("Demo data seeded: {} buildings, {} apartments, {} users",
                buildings.size(), apartments.size(), users.size());
    }

    /** Every tenth apartment stays empty, like in a real complex; the named demo apartments are always rented. */
    private AppUser tenantFor(int houseNumber, Apartment apartment, int index, String passwordHash) {
        DemoTenant demo = DEMO_TENANTS.get(houseNumber + "/" + apartment.getNumber());
        if (demo != null) {
            return AppUser.tenant(demo.email(), passwordHash, demo.fullName(), apartment);
        }
        if (index % 10 == 9) {
            return null;
        }

        String fullName = FIRST_NAMES.get(index % FIRST_NAMES.size()) + " "
                + LAST_NAMES.get((index * 7 + index / LAST_NAMES.size()) % LAST_NAMES.size());
        String email = "mieter.h" + houseNumber + "." + apartment.getNumber().toLowerCase(Locale.ROOT) + "@" + DOMAIN;
        return AppUser.tenant(email, passwordHash, fullName, apartment);
    }

    private static List<AppUser> managers(String passwordHash) {
        return List.of(
                AppUser.manager("sabine.weber@" + DOMAIN, passwordHash, "Sabine Weber"),
                AppUser.manager("thomas.krueger@" + DOMAIN, passwordHash, "Thomas Krüger"));
    }

    private static List<AppUser> craftsmen(String passwordHash) {
        return List.of(
                AppUser.craftsman("max.schmidt@glaserei-schmidt.example", passwordHash,
                        "Max Schmidt", "Glaserei Schmidt", Trade.GLAZIER),
                AppUser.craftsman("emre.yilmaz@sanitaer-yilmaz.example", passwordHash,
                        "Emre Yılmaz", "Sanitär Yılmaz", Trade.PLUMBER),
                AppUser.craftsman("lena.wagner@elektro-wagner.example", passwordHash,
                        "Lena Wagner", "Elektro Wagner", Trade.ELECTRICIAN),
                AppUser.craftsman("pavel.novak@heizung-novak.example", passwordHash,
                        "Pavel Novák", "Heizungsbau Novák", Trade.HEATING),
                AppUser.craftsman("juergen.berger@hausmeister-berger.example", passwordHash,
                        "Jürgen Berger", "Hausmeisterservice Berger", Trade.CARETAKER));
    }

    private record DemoTenant(String fullName, String email) {
    }
}
