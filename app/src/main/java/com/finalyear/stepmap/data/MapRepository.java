package com.finalyear.stepmap.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.ModelMap;

import java.util.ArrayList;
import java.util.List;

/** Reads persisted maps. */
public final class MapRepository {

    // =====================================
    // CLASS CONSTANTS
    // =====================================

    public static final String MAP_FSKM = "map001";

    // =====================================
    // FIELDS
    // =====================================

    private final DatabaseHelper databaseHelper;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates the repository with its database.
    public MapRepository(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Returns persisted maps.
    public List<ModelMap> getMaps() {
        List<ModelMap> maps = new ArrayList<>();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                "TB_MAP",
                new String[]{
                        "MAP_ID",
                        "MAP_NAME",
                        "MAP_CREATED_DATE",
                        "MAP_PIN",
                        "FK_ADMIN_ID"
                },
                null,
                null,
                null,
                null,
                "MAP_NAME COLLATE NOCASE"
        )) {
            while (cursor.moveToNext()) {
                maps.add(new ModelMap(
                        cursor.getString(0),
                        cursor.getString(1),
                        cursor.getString(2),
                        cursor.isNull(3) ? null : cursor.getString(3),
                        cursor.getString(4),
                        false
                ));
            }
        }
        return maps;
    }

    // Finds a persisted map by ID.
    public ModelMap findMap(String id) {
        if (id == null) {
            return null;
        }
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.query(
                "TB_MAP",
                new String[]{
                        "MAP_ID",
                        "MAP_NAME",
                        "MAP_CREATED_DATE",
                        "MAP_PIN",
                        "FK_ADMIN_ID"
                },
                "MAP_ID = ?",
                new String[]{id},
                null,
                null,
                null
        )) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            return new ModelMap(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.isNull(3) ? null : cursor.getString(3),
                    cursor.getString(4),
                    false
            );
        }
    }
}
