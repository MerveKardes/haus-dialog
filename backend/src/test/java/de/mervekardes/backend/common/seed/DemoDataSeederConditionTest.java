package de.mervekardes.backend.common.seed;

import de.mervekardes.backend.building.ApartmentRepository;
import de.mervekardes.backend.building.BuildingRepository;
import de.mervekardes.backend.user.AppUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DemoDataSeederConditionTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(DemoDataSeeder.class)
            .withBean(BuildingRepository.class, () -> mock(BuildingRepository.class))
            .withBean(ApartmentRepository.class, () -> mock(ApartmentRepository.class))
            .withBean(AppUserRepository.class, () -> mock(AppUserRepository.class))
            .withBean(PasswordEncoder.class, () -> mock(PasswordEncoder.class))
            .withPropertyValues("app.seed.demo-password=secret");

    @Test
    void seederIsActive_whenEnabled() {
        contextRunner.withPropertyValues("app.seed.enabled=true")
                .run(context -> assertThat(context).hasSingleBean(DemoDataSeeder.class));
    }

    @Test
    void seederIsOff_whenDisabled() {
        contextRunner.withPropertyValues("app.seed.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(DemoDataSeeder.class));
    }

    @Test
    void seederIsOff_whenNotConfigured() {
        contextRunner.run(context -> assertThat(context).doesNotHaveBean(DemoDataSeeder.class));
    }
}
