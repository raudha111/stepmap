package com.finalyear.stepmap.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "stepmap.db";
    private static final int DATABASE_VERSION = 3;

    public DatabaseHelper(Context context) {
        this(context, DATABASE_NAME);
    }

    /** Allows instrumentation tests to use an isolated database file. */
    public DatabaseHelper(Context context, String databaseName) {
        super(context, databaseName, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // =====================================
        // 1. TB_ADMIN
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_ADMIN (" +
                        "ADMIN_ID TEXT PRIMARY KEY, " +
                        "ADMIN_USERNAME TEXT NOT NULL UNIQUE, " +
                        "ADMIN_PASSWORD TEXT NOT NULL" +
                        ")"
        );

        // =====================================
        // 2. TB_MAP
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_MAP (" +
                        "MAP_ID TEXT PRIMARY KEY, " +
                        "MAP_NAME TEXT NOT NULL, " +
                        "MAP_CREATED_DATE TEXT NOT NULL, " +
                        "MAP_PIN TEXT, " +
                        "FK_ADMIN_ID TEXT NOT NULL, " +
                        "FOREIGN KEY (FK_ADMIN_ID) REFERENCES TB_ADMIN(ADMIN_ID)" +
                        ")"
        );

        // =====================================
        // 3. TB_BUILDING
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_BUILDING (" +
                        "BUILD_ID TEXT PRIMARY KEY, " +
                        "BUILD_NAME TEXT NOT NULL, " +
                        "BUILD_CAPTION TEXT, " +
                        "BUILD_PIN TEXT, " +
                        "FK_MAP_ID TEXT NOT NULL, " +
                        "FOREIGN KEY (FK_MAP_ID) REFERENCES TB_MAP(MAP_ID)" +
                        ")"
        );

        // =====================================
        // 4. TB_FLOOR
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_FLOOR (" +
                        "FLOOR_ID TEXT PRIMARY KEY, " +
                        "FLOOR_NUMBER INTEGER NOT NULL, " +
                        "FLOOR_MAP_IMAGE TEXT NOT NULL, " +
                        "FLOOR_PIN TEXT, " +
                        "FLOOR_MAP_WIDTH_PX INTEGER NOT NULL CHECK (FLOOR_MAP_WIDTH_PX > 0), " +
                        "FLOOR_MAP_HEIGHT_PX INTEGER NOT NULL CHECK (FLOOR_MAP_HEIGHT_PX > 0), " +
                        "FLOOR_METRES_PER_PIXEL REAL NOT NULL CHECK (FLOOR_METRES_PER_PIXEL > 0), " +
                        "FK_BUILD_ID TEXT NOT NULL, " +
                        "FK_ADMIN_ID TEXT NOT NULL, " +
                        "FOREIGN KEY (FK_BUILD_ID) REFERENCES TB_BUILDING(BUILD_ID), " +
                        "FOREIGN KEY (FK_ADMIN_ID) REFERENCES TB_ADMIN(ADMIN_ID)" +
                        ")"
        );

        // =====================================
        // 5. TB_PEDESTRIAN
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_PEDESTRIAN (" +
                        "PED_ID TEXT PRIMARY KEY, " +
                        "PED_NAME TEXT NOT NULL, " +
                        "PED_AGE INTEGER, " +
                        "PED_HEIGHT_CM REAL, " +
                        "PED_GENDER TEXT NOT NULL" +
                        ")"
        );

        // =====================================
        // 6. TB_NODE
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_NODE (" +
                        "NODE_ID TEXT PRIMARY KEY, " +
                        "NODE_NAME TEXT, " +
                        "NODE_TYPE TEXT NOT NULL CHECK (" +
                        "NODE_TYPE IN ('INTERSECTION', 'ROOM', 'ENTRANCE')), " +
                        "NODE_X REAL NOT NULL, " +
                        "NODE_Y REAL NOT NULL, " +
                        "IS_AUTO_GENERATED INTEGER NOT NULL DEFAULT 0 " +
                        "CHECK (IS_AUTO_GENERATED IN (0, 1)), " +
                        "FK_FLOOR_ID TEXT NOT NULL, " +
                        "FOREIGN KEY (FK_FLOOR_ID) REFERENCES TB_FLOOR(FLOOR_ID)" +
                        ")"
        );

        // =====================================
        // 7. TB_EDGE
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_EDGE (" +
                        "EDGE_ID TEXT PRIMARY KEY, " +
                        "CONNECTION_ID TEXT NOT NULL, " +
                        "EDGE_WEIGHT REAL NOT NULL CHECK (EDGE_WEIGHT > 0), " +
                        "FK_EDGE_START TEXT NOT NULL, " +
                        "FK_EDGE_END TEXT NOT NULL, " +
                        "CHECK (FK_EDGE_START <> FK_EDGE_END), " +
                        "FOREIGN KEY (FK_EDGE_START) REFERENCES TB_NODE(NODE_ID), " +
                        "FOREIGN KEY (FK_EDGE_END) REFERENCES TB_NODE(NODE_ID)" +
                        ")"
        );

        // =====================================
        // 8. TB_ROOM
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_ROOM (" +
                        "ROOM_ID TEXT PRIMARY KEY, " +
                        "ROOM_NAME TEXT NOT NULL, " +
                        "ROOM_NUMBER TEXT NOT NULL, " +
                        "ROOM_PIN TEXT, " +
                        "FK_FLOOR_ID TEXT NOT NULL, " +
                        "FOREIGN KEY (FK_FLOOR_ID) REFERENCES TB_FLOOR(FLOOR_ID)" +
                        ")"
        );

        // =====================================
        // 9. TB_TRACK
        // =====================================

        db.execSQL(
                "CREATE TABLE TB_TRACK (" +
                        "TRACK_ID TEXT PRIMARY KEY, " +
                        "TRACK_START_TIMESTAMP TEXT NOT NULL, " +
                        "TRACK_END_TIMESTAMP TEXT NOT NULL, " +
                        "TRACK_TIMESTAMP TEXT NOT NULL, " +
                        "FK_PED_ID TEXT NOT NULL, " +
                        "FK_TRACK_ROOM_ID TEXT NOT NULL, " +
                        "FK_CURR_FLOOR_ID TEXT NOT NULL, " +
                        "FK_START_NODE_ID TEXT NOT NULL, " +
                        "FOREIGN KEY (FK_PED_ID) REFERENCES TB_PEDESTRIAN(PED_ID), " +
                        "FOREIGN KEY (FK_TRACK_ROOM_ID) REFERENCES TB_ROOM(ROOM_ID), " +
                        "FOREIGN KEY (FK_CURR_FLOOR_ID) REFERENCES TB_FLOOR(FLOOR_ID), " +
                        "FOREIGN KEY (FK_START_NODE_ID) REFERENCES TB_NODE(NODE_ID)" +
                        ")"
        );

        // =====================================
        // INDEXES
        // =====================================

        db.execSQL(
                "CREATE UNIQUE INDEX idx_edge_unique_pair " +
                        "ON TB_EDGE (" +
                        "MIN(FK_EDGE_START, FK_EDGE_END), " +
                        "MAX(FK_EDGE_START, FK_EDGE_END))"
        );

        db.execSQL(
                "CREATE INDEX idx_edge_connection " +
                        "ON TB_EDGE(CONNECTION_ID)"
        );

        db.execSQL("CREATE INDEX idx_edge_start ON TB_EDGE(FK_EDGE_START)");
        db.execSQL("CREATE INDEX idx_edge_end ON TB_EDGE(FK_EDGE_END)");

        db.execSQL(
                "CREATE INDEX idx_node_floor " +
                        "ON TB_NODE(FK_FLOOR_ID)"
        );

        db.execSQL(
                "CREATE INDEX idx_room_floor " +
                        "ON TB_ROOM(FK_FLOOR_ID)"
        );

        db.execSQL(
                "CREATE INDEX idx_track_pedestrian " +
                        "ON TB_TRACK(FK_PED_ID)"
        );

        db.execSQL(
                "CREATE INDEX idx_track_room " +
                        "ON TB_TRACK(FK_TRACK_ROOM_ID)"
        );

        db.execSQL(
                "CREATE INDEX idx_track_floor " +
                        "ON TB_TRACK(FK_CURR_FLOOR_ID)"
        );

        // =====================================
        // INSERT DUMMY DATA
        // =====================================

        insertDummyData(db);
    }

    private void insertDummyData(SQLiteDatabase db) {

        // Dummy admin
        ContentValues admin = new ContentValues();
        admin.put("ADMIN_ID", "adm001");
        admin.put("ADMIN_USERNAME", "Admin 1");

        // PBKDF2-HMAC-SHA-256, 600,000 iterations.
        // Password: ADMIN001
        admin.put(
                "ADMIN_PASSWORD",
                "pbkdf2-sha256$600000$a3WAP/ZTAQTBvBz7f1PToA==$1uf9GtaZ7heVTPdrYUHauhMxHXTN8Y3johqmGaztVtg="
        );

        db.insertOrThrow("TB_ADMIN", null, admin);

        // Dummy map
        ContentValues map = new ContentValues();
        map.put("MAP_ID", "map001");
        map.put("MAP_NAME", "FSKM");
        map.put("MAP_CREATED_DATE", "2026-11-15");
        map.putNull("MAP_PIN");
        map.put("FK_ADMIN_ID", "adm001");

        db.insertOrThrow("TB_MAP", null, map);

        // Dummy building
        ContentValues building = new ContentValues();
        building.put("BUILD_ID", "build001");
        building.put("BUILD_NAME", "FSKM CS1 Building");
        building.put("BUILD_CAPTION", "CS1 Building of Faculty of Computer and Mathematical Sciences");
        building.putNull("BUILD_PIN");
        building.put("FK_MAP_ID", "map001");

        db.insertOrThrow("TB_BUILDING", null, building);

        // Dummy floor
        ContentValues floor = new ContentValues();
        floor.put("FLOOR_ID", "floor001");
        floor.put("FLOOR_NUMBER", 2);
        floor.put("FLOOR_MAP_IMAGE", "floor_plan_redraw");
        floor.putNull("FLOOR_PIN");
        floor.put("FLOOR_MAP_WIDTH_PX", 6069);
        floor.put("FLOOR_MAP_HEIGHT_PX", 4233);
        floor.put("FLOOR_METRES_PER_PIXEL", 0.054834);
        floor.put("FK_BUILD_ID", "build001");
        floor.put("FK_ADMIN_ID", "adm001");

        db.insertOrThrow("TB_FLOOR", null, floor);
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion
    ) {
        if (oldVersion < 2) {
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_edge_start ON TB_EDGE(FK_EDGE_START)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_edge_end ON TB_EDGE(FK_EDGE_END)");
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE TB_BUILDING ADD COLUMN BUILD_CAPTION TEXT");
            db.execSQL("UPDATE TB_MAP SET MAP_NAME = 'FSKM' " +
                    "WHERE MAP_ID = 'map001' AND MAP_NAME = 'MAP_FSKM'");
            db.execSQL("UPDATE TB_BUILDING SET " +
                    "BUILD_NAME = 'FSKM CS1 Building', " +
                    "BUILD_CAPTION = 'CS1 Building of Faculty of Computer and Mathematical Sciences' " +
                    "WHERE BUILD_ID = 'build001' AND BUILD_NAME = 'CS 1'");
        }
    }
}
