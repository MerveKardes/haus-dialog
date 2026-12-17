package de.mervekardes.backend.building;

import de.mervekardes.backend.building.dto.BuildingResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BuildingServiceTest {

    @Mock
    private BuildingRepository buildingRepository;

    @InjectMocks
    private BuildingService buildingService;

    @Test
    void getBuildings_returnsIdAndNameSortedById() {
        when(buildingRepository.findAll(Sort.by("id"))).thenReturn(List.of(
                building(1L, "Haus 1"),
                building(2L, "Haus 2")));

        List<BuildingResponse> result = buildingService.getBuildings();

        assertThat(result)
                .extracting(BuildingResponse::id, BuildingResponse::name)
                .containsExactly(tuple(1L, "Haus 1"), tuple(2L, "Haus 2"));
    }

    private static Building building(Long id, String name) {
        Building building = new Building(name, "Lindenhofstraße " + id);
        ReflectionTestUtils.setField(building, "id", id);
        return building;
    }
}
