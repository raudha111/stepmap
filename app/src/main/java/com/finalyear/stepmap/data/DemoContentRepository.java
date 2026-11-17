package com.finalyear.stepmap.data;

import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.ModelMap;

import java.util.Arrays;
import java.util.List;

/** Presentation-only sample content; none of these rows are written to SQLite. */
public final class DemoContentRepository {
    private static final String DEMO_MAP_ID = "demo-campus";

    private final List<ModelMap> maps = Arrays.asList(
            new ModelMap(DEMO_MAP_ID, "Campus collection", "2026-01-01 00:00:00",
                    null, "admin-001", true, false));

    private final List<Building> buildings = Arrays.asList(
            building("demo-fskm-cs2", "FSKM CS2 Building", "CS2 Building of the Faculty of Computer and Mathematical Sciences", 4, Arrays.asList("1", "2", "3", "4"), false),
            building("demo-engineering", "Engineering Block A", "Floors 1–6 · Demo content", 6, Arrays.asList("1", "2", "3", "4", "5", "6"), false),
            building("demo-research", "Research Laboratory", "Restricted · Demo content", 4, Arrays.asList("1", "2", "3", "4"), true),
            building("demo-admin", "Administration Building", "Floors 1–4 · Demo content", 4, Arrays.asList("1", "2", "3", "4"), false),
            building("demo-server", "Server Room 2", "Restricted · Demo content", 1, Arrays.asList("1"), true));

    private Building building(String id, String name, String subtitle, int count,
                              List<String> floors, boolean restricted) {
        return new Building(id, DEMO_MAP_ID, "admin-001", name, subtitle,
                restricted ? "1234" : "", count, floors, true, restricted);
    }

    public List<ModelMap> getMaps() { return maps; }
    public List<Building> getBuildings() { return buildings; }

    public ModelMap findMap(String id) {
        for (ModelMap map : maps) if (map.mapId.equals(id)) return map;
        return null;
    }

    public Building findBuilding(String id) {
        for (Building building : buildings) if (building.buildId.equals(id)) return building;
        return null;
    }
}
