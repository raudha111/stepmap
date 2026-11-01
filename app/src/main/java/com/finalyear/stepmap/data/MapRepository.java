package com.finalyear.stepmap.data;

//This is the mock database for map repository

import com.finalyear.stepmap.model.ModelMap;
import java.util.Arrays;
import java.util.List;

public final class MapRepository {
    public static final String MAP_FSKM = "fskm";
    public static final String MAP_DEMO = "demo-campus";
    private final List<ModelMap> maps = Arrays.asList(
            new ModelMap(
                    MAP_FSKM,
                    "FSKM CS1 Building",
                    "2026-01-01 00:00:00",
                    null,
                    "admin-001",
                    false, // demo
                    false  // restricted
            ),
            new ModelMap(
                    MAP_DEMO,
                    "Campus collection",
                    "2026-01-01 00:00:00",
                    null,
                    "admin-001",
                    true,  // demo
                    false  // restricted
            )
    );
    public List<ModelMap> getMaps() { return maps; }
    public ModelMap findMap(String id) {
        for (ModelMap map : maps) if (map.mapId.equals(id)) return map;
        return null;
    }
}
