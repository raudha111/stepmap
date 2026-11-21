package com.finalyear.stepmap.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Floor;

import java.util.ArrayList;
import java.util.List;

/** Reads persisted buildings and adds presentation-only demo buildings. */
public final class BuildingRepository {

    // =====================================
    // FIELDS
    // =====================================

    private final DatabaseHelper databaseHelper;
    private final FloorRepository floorRepository;
    private final DemoContentRepository demoContent;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates the repository with its database and related data providers.
    public BuildingRepository(
            DatabaseHelper databaseHelper,
            FloorRepository floorRepository,
            DemoContentRepository demoContent
    ) {
        this.databaseHelper = databaseHelper;
        this.floorRepository = floorRepository;
        this.demoContent = demoContent;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Returns persisted buildings followed by the available demo buildings.
    public List<Building> getBuildings() {
        List<Building> buildings = new ArrayList<>();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                "TB_BUILDING",
                new String[]{
                        "BUILD_ID",
                        "FK_MAP_ID",
                        "BUILD_NAME",
                        "BUILD_CAPTION",
                        "BUILD_PIN"
                },
                null,
                null,
                null,
                null,
                "BUILD_NAME COLLATE NOCASE"
        )) {
            while (cursor.moveToNext()) {
                buildings.add(toBuilding(cursor));
            }
        }
        buildings.addAll(demoContent.getBuildings());
        return buildings;
    }

    // Returns buildings belonging to the requested map.
    public List<Building> getBuildingsForMap(String mapId) {
        List<Building> buildings = new ArrayList<>();
        if (mapId == null) {
            return buildings;
        }
        if (MapRepository.MAP_DEMO.equals(mapId)) {
            for (Building building : demoContent.getBuildings()) {
                if (mapId.equals(building.mapId)) {
                    buildings.add(building);
                }
            }
            return buildings;
        }
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                "TB_BUILDING",
                new String[]{
                        "BUILD_ID",
                        "FK_MAP_ID",
                        "BUILD_NAME",
                        "BUILD_CAPTION",
                        "BUILD_PIN"
                },
                "FK_MAP_ID = ?",
                new String[]{mapId},
                null,
                null,
                "BUILD_NAME COLLATE NOCASE"
        )) {
            while (cursor.moveToNext()) {
                buildings.add(toBuilding(cursor));
            }
        }
        return buildings;
    }

    // Finds a demo or persisted building by ID.
    public Building findBuilding(String id) {
        if (id == null) {
            return null;
        }
        Building demo = demoContent.findBuilding(id);
        if (demo != null) {
            return demo;
        }
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                "TB_BUILDING",
                new String[]{
                        "BUILD_ID",
                        "FK_MAP_ID",
                        "BUILD_NAME",
                        "BUILD_CAPTION",
                        "BUILD_PIN"
                },
                "BUILD_ID = ?",
                new String[]{id},
                null,
                null,
                null
        )) {
            return cursor.moveToFirst() ? toBuilding(cursor) : null;
        }
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Converts a building row and its floors into a Building model.
    private Building toBuilding(Cursor cursor) {
        String id = cursor.getString(0);
        List<Floor> floors = floorRepository.getFloorsForBuilding(id);
        List<String> floorNumbers = new ArrayList<>();
        for (Floor floor : floors) {
            floorNumbers.add(String.valueOf(floor.getFloorNumber()));
        }
        String caption = cursor.isNull(3) ? "" : cursor.getString(3);
        String pin = cursor.isNull(4) ? "" : cursor.getString(4);
        return new Building(
                id,
                cursor.getString(1),
                null,
                cursor.getString(2),
                caption,
                pin,
                floorNumbers.size(),
                floorNumbers,
                false,
                false
        );
    }
}
