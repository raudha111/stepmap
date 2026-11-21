package com.finalyear.stepmap.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.Floor;

import java.util.ArrayList;
import java.util.List;

/** Reads floor identity and original-image calibration from TB_FLOOR. */
public final class FloorRepository {

    // =====================================
    // CLASS CONSTANTS
    // =====================================

    private static final String[] COLUMNS = {
            "FLOOR_ID",
            "FLOOR_NUMBER",
            "FLOOR_MAP_IMAGE",
            "FLOOR_PIN",
            "FLOOR_MAP_WIDTH_PX",
            "FLOOR_MAP_HEIGHT_PX",
            "FLOOR_METRES_PER_PIXEL",
            "FK_BUILD_ID",
            "FK_ADMIN_ID"
    };

    // =====================================
    // FIELDS
    // =====================================

    private final DatabaseHelper databaseHelper;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates the repository with its database helper.
    public FloorRepository(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Retrieves all floors belonging to the specified building, ordered by floor number.
    public List<Floor> getFloorsForBuilding(String buildingId) {
        List<Floor> floors = new ArrayList<>();

        if (buildingId == null) {
            return floors;
        }

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        try (Cursor cursor = db.query(
                "TB_FLOOR",
                COLUMNS,
                "FK_BUILD_ID = ?",
                new String[]{buildingId},
                null,
                null,
                "FLOOR_NUMBER"
        )) {
            while (cursor.moveToNext()) {
                floors.add(fromCursor(cursor));
            }
        }

        return floors;
    }

    // Retrieves a floor by its ID, or returns null if it does not exist.
    public Floor findFloor(String floorId) {
        if (floorId == null) {
            return null;
        }

        SQLiteDatabase db = databaseHelper.getReadableDatabase();

        try (Cursor cursor = db.query(
                "TB_FLOOR",
                COLUMNS,
                "FLOOR_ID = ?",
                new String[]{floorId},
                null,
                null,
                null
        )) {
            return cursor.moveToFirst() ? fromCursor(cursor) : null;
        }
    }

    // Converts the current database row into a Floor object.
    private Floor fromCursor(Cursor cursor) {
        return new Floor(
                cursor.getString(0),
                cursor.getInt(1),
                cursor.getString(2),
                cursor.isNull(3) ? null : cursor.getString(3),
                cursor.getInt(4),
                cursor.getInt(5),
                cursor.getDouble(6),
                cursor.getString(7),
                cursor.getString(8)
        );
    }
}
