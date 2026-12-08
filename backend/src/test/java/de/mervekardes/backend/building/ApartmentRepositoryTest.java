package de.mervekardes.backend.building;

import de.mervekardes.backend.TestcontainersConfiguration;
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
class ApartmentRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Test
    void apartment_isSavedWithItsBuilding() {
        Building building = entityManager.persist(new Building("Haus 7", "Lindenhofstraße 7"));
        Apartment saved = apartmentRepository.saveAndFlush(new Apartment(building, "3B", 2));
        entityManager.clear();

        Apartment found = apartmentRepository.findById(saved.getId()).orElseThrow();

        assertThat(found.getNumber()).isEqualTo("3B");
        assertThat(found.getFloor()).isEqualTo(2);
        assertThat(found.getBuilding().getName()).isEqualTo("Haus 7");
        assertThat(found.getBuilding().getAddress()).isEqualTo("Lindenhofstraße 7");
    }

    @Test
    void sameNumberInDifferentBuildings_isAllowed() {
        Building house1 = entityManager.persist(new Building("Haus 1", "Lindenhofstraße 1"));
        Building house7 = entityManager.persist(new Building("Haus 7", "Lindenhofstraße 7"));

        apartmentRepository.saveAndFlush(new Apartment(house1, "3B", 2));
        apartmentRepository.saveAndFlush(new Apartment(house7, "3B", 2));

        assertThat(apartmentRepository.count()).isEqualTo(2);
    }

    @Test
    void sameNumberInSameBuilding_isRejected() {
        Building building = entityManager.persist(new Building("Haus 7", "Lindenhofstraße 7"));
        apartmentRepository.saveAndFlush(new Apartment(building, "3B", 2));
        Apartment duplicate = new Apartment(building, "3B", 3);

        assertThatThrownBy(() -> apartmentRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
