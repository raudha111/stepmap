package com.finalyear.stepmap.data;

//This is the mock database for building repository

import com.finalyear.stepmap.model.Building;
import java.util.Arrays;
import java.util.List;

public final class BuildingRepository {
    private final List<Building> buildings = Arrays.asList(
            new Building(
                    "fskm-cs1",
                    MapRepository.MAP_FSKM,
                    "admin-001",
                    "FSKM CS1 Building",
                    "CS1 Building of the Faculty of Computer and Mathematical Sciences",
                    "",
                    4,
                    Arrays.asList("2"),
                    false,
                    false),
            new Building(
                    "demo-fskm-cs2",
                    MapRepository.MAP_DEMO,
                    "admin-001",
                    "FSKM CS2 Building",
                    "CS2 Building of the Faculty of Computer and Mathematical Sciences",
                    "",
                    4,
                    Arrays.asList("1", "2", "3", "4"),
                    true,
                    false),
            new Building(
                    "demo-engineering",
                    MapRepository.MAP_DEMO,
                    "admin-001",
                    "Engineering Block A",
                    "Floors 1–6 · Demo content",
                    "",
                    6,
                    Arrays.asList("1", "2", "3", "4", "5", "6"),
                    true,
                    false),
            new Building(
                    "demo-research",
                    MapRepository.MAP_DEMO,
                    "admin-001",
                    "Research Laboratory",
                    "Restricted · Demo content",
                    "1234",
                    4,
                    Arrays.asList("1", "2", "3", "4"),
                    true,
                    true),
            new Building(
                    "demo-admin",
                    MapRepository.MAP_DEMO,
                    "admin-001",
                    "Administration Building",
                    "Floors 1–4 · Demo content",
                    "",
                    4,
                    Arrays.asList("1", "2", "3", "4"),
                    true,
                    false),
            new Building(
                    "demo-server",
                    MapRepository.MAP_DEMO,
                    "admin-001",
                    "Server Room 2",
                    "Restricted · Demo content",
                    "1234",
                    1,
                    Arrays.asList("1"),
                    true,
                    true)
    );

    public List<Building> getBuildings() { return buildings; }
    public Building findBuilding(String id) {
        for (Building building : buildings) if (building.buildId.equals(id)) return building;
        return null;
    }
}
