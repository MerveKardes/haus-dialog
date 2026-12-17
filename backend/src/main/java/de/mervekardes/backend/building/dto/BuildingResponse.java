package de.mervekardes.backend.building.dto;

import de.mervekardes.backend.building.Building;

public record BuildingResponse(
        Long id,
        String name
) {
    public static BuildingResponse from(Building building) {
        return new BuildingResponse(building.getId(), building.getName());
    }
}
