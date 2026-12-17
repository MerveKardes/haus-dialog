package de.mervekardes.backend.building;

import de.mervekardes.backend.building.dto.BuildingResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BuildingService {

    private final BuildingRepository buildingRepository;

    public List<BuildingResponse> getBuildings() {
        return buildingRepository.findAll(Sort.by("id")).stream()
                .map(BuildingResponse::from)
                .toList();
    }
}
