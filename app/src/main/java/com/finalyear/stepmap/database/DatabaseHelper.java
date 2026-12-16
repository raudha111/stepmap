package com.finalyear.stepmap.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "stepmap.db";
    private static final int DATABASE_VERSION = 10;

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
                        "ADMIN_PASSWORD TEXT NOT NULL, " +
                        "PED_ID TEXT REFERENCES TB_PEDESTRIAN(PED_ID) ON DELETE SET NULL" +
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
                        "ROOM_PIN TEXT, " +
                        "FK_FLOOR_ID TEXT NOT NULL, " +
                        "FK_NODE_ID TEXT NOT NULL UNIQUE, " +
                        "FOREIGN KEY (FK_FLOOR_ID) REFERENCES TB_FLOOR(FLOOR_ID), " +
                        "FOREIGN KEY (FK_NODE_ID) REFERENCES TB_NODE(NODE_ID) ON DELETE CASCADE" +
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
                        "FK_PED_ID TEXT, " +
                        "FK_TRACK_ROOM_ID TEXT NOT NULL, " +
                        "FK_CURR_FLOOR_ID TEXT NOT NULL, " +
                        "FK_START_NODE_ID TEXT NOT NULL, " +
                        "FOREIGN KEY (FK_PED_ID) REFERENCES TB_PEDESTRIAN(PED_ID) ON DELETE SET NULL, " +
                        "FOREIGN KEY (FK_TRACK_ROOM_ID) REFERENCES TB_ROOM(ROOM_ID) ON DELETE CASCADE, " +
                        "FOREIGN KEY (FK_CURR_FLOOR_ID) REFERENCES TB_FLOOR(FLOOR_ID), " +
                        "FOREIGN KEY (FK_START_NODE_ID) REFERENCES TB_NODE(NODE_ID) ON DELETE CASCADE" +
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

        db.execSQL("CREATE UNIQUE INDEX idx_admin_pedestrian ON TB_ADMIN(PED_ID)");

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

        // =====================================
        // SEED PRE-AUTHORED MAP DATA
        // =====================================

                MapSeeder.seedCS1Floor(db);
    }


    private void insertDummyData(SQLiteDatabase db) {

        // =====================================
        // 1. ADMIN
        // =====================================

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


        // =====================================
        // 2. MAPS
        // =====================================

        insertMap(db, "map001", "FSKM");
        insertMap(db, "map002", "FSPU");
        insertMap(db, "map003", "FSG");
        insertMap(db, "map004", "FSSR");
        insertMap(db, "map005", "FKA");


        // =====================================
        // 3. BUILDINGS
        // =====================================

        // FSKM
        insertBuilding(
                db, "build001", "FSKM CS1 Building",
                "Kompleks Al-Khawarizmi | CS1",
                "map001", null
        );

        insertBuilding(
                db, "build002", "FSKM CS2 Building",
                "Kompleks Al-Khawarizmi | CS2",
                "map001", null
        );


        // FSPU - Kompleks Alam Bina
        insertBuilding(
                db, "build003", "FSPU Block A",
                "Kompleks Alam Bina | Block A",
                "map002", null
        );

        insertBuilding(
                db, "build004", "FSPU Block B",
                "Kompleks Alam Bina | Block B",
                "map002", null
        );

        insertBuilding(
                db, "build005", "FSPU Block C",
                "Kompleks Alam Bina | Block C",
                "map002", null
        );

        insertBuilding(
                db, "build006", "FSPU Block D",
                "Kompleks Alam Bina | Block D",
                "map002", null
        );


        // FSG - Kompleks Sains & Teknologi
        insertBuilding(
                db, "build007", "FSG Block A",
                "Kompleks Sains & Teknologi | Block A",
                "map003", null
        );

        insertBuilding(
                db, "build008", "FSG Block B",
                "Kompleks Sains & Teknologi | Block B",
                "map003", null
        );

        insertBuilding(
                db, "build009", "FSG Block C",
                "Kompleks Sains & Teknologi | Block C",
                "map003", null
        );

        insertBuilding(
                db, "build010", "FSG Block D",
                "Kompleks Sains & Teknologi | Block D",
                "map003", null
        );

        insertBuilding(
                db, "build011", "FSG HEA Building",
                "Kompleks Sains & Teknologi | HEA",
                "map003", null
        );


        // FSSR - Kompleks Ilham
        insertBuilding(
                db, "build012", "FSSR Main Complex",
                "Kompleks Ilham | Main Complex",
                "map004", null
        );

        insertBuilding(
                db, "build013", "FSSR Workshops",
                "Kompleks Ilham | Workshops",
                "map004", null
        );


        // FKA - Kompleks Kejuruteraan
        insertBuilding(
                db, "build014", "Engineering Tower 1",
                "Kompleks Kejuruteraan Tuanku Abdul Halim Mu'adzam Shah | Tower 1",
                "map005", null
        );

        insertBuilding(
                db, "build015", "Engineering Tower 2",
                "Kompleks Kejuruteraan Tuanku Abdul Halim Mu'adzam Shah | Tower 2",
                "map005", null
        );

        insertBuilding(
                db, "build016", "Engineering Podium",
                "Kompleks Kejuruteraan Tuanku Abdul Halim Mu'adzam Shah | Laboratories",
                "map005", null
        );


        // =====================================
        // 4. FLOORS
        // =====================================

        // FSKM CS1
        // Preserve the existing real Floor 2 data.
        insertRealCS1Floor(db);


        // FSKM CS2 - 4 floors
        insertDummyFloors(db, "build002", 1, 4);


        // FSPU - Blocks A, B, C, D - 4 floors each
        insertDummyFloors(db, "build003", 1, 4);
        insertDummyFloors(db, "build004", 1, 4);
        insertDummyFloors(db, "build005", 1, 4);
        insertDummyFloors(db, "build006", 1, 4);


        // FSG - Blocks A, B, C, D, HEA - 5 floors each
        insertDummyFloors(db, "build007", 1, 5);
        insertDummyFloors(db, "build008", 1, 5);
        insertDummyFloors(db, "build009", 1, 5);
        insertDummyFloors(db, "build010", 1, 5);
        insertDummyFloors(db, "build011", 1, 5);


        // FSSR
        insertDummyFloors(db, "build012", 1, 4); // Main Complex
        insertDummyFloors(db, "build013", 1, 2); // Workshops


        // FKA
        insertDummyFloors(db, "build014", 1, 20); // Tower 1
        insertDummyFloors(db, "build015", 1, 20); // Tower 2

        // Engineering Podium - PIN-protected floors 2 and 4
        insertDummyFloors(db, "build016", 1, 4);
    }


    private void insertMap(
            SQLiteDatabase db,
            String mapId,
            String mapName
    ) {
        ContentValues map = new ContentValues();
        map.put("MAP_ID", mapId);
        map.put("MAP_NAME", mapName);
        map.put("MAP_CREATED_DATE", "2026-11-24");
        map.putNull("MAP_PIN");
        map.put("FK_ADMIN_ID", "adm001");

        db.insertOrThrow("TB_MAP", null, map);
    }


    private void insertBuilding(
            SQLiteDatabase db,
            String buildingId,
            String buildingName,
            String caption,
            String mapId,
            String pin
    ) {
        ContentValues building = new ContentValues();
        building.put("BUILD_ID", buildingId);
        building.put("BUILD_NAME", buildingName);
        building.put("BUILD_CAPTION", caption);

        if (pin == null) {
            building.putNull("BUILD_PIN");
        } else {
            building.put("BUILD_PIN", pin);
        }

        building.put("FK_MAP_ID", mapId);

        db.insertOrThrow("TB_BUILDING", null, building);
    }


    private void insertDummyFloors(
            SQLiteDatabase db,
            String buildingId,
            int firstFloor,
            int lastFloor
    ) {
        for (int floorNumber = firstFloor;
             floorNumber <= lastFloor;
             floorNumber++) {

            ContentValues floor = new ContentValues();

            String floorId = "floor_" + buildingId + "_" + floorNumber;

            floor.put("FLOOR_ID", floorId);
            floor.put("FLOOR_NUMBER", floorNumber);
            floor.put("FLOOR_MAP_IMAGE", "dummy_map");
            floor.putNull("FLOOR_PIN");

            floor.put("FLOOR_MAP_WIDTH_PX", 1239);
            floor.put("FLOOR_MAP_HEIGHT_PX", 864);
            floor.put("FLOOR_METRES_PER_PIXEL", 0.05);

            floor.put("FK_BUILD_ID", buildingId);
            floor.put("FK_ADMIN_ID", "adm001");

            // Engineering Podium PINs
            if ("build016".equals(buildingId)) {
                if (floorNumber == 2) {
                    floor.put("FLOOR_PIN", "1234");
                } else if (floorNumber == 4) {
                    floor.put("FLOOR_PIN", "5678");
                }
            }

            db.insertOrThrow("TB_FLOOR", null, floor);
        }
    }

    private void insertRealCS1Floor(SQLiteDatabase db) {
        ContentValues floor = new ContentValues();

        floor.put("FLOOR_ID", "floor001");
        floor.put("FLOOR_NUMBER", 2);
        floor.put("FLOOR_MAP_IMAGE", "floor_plan_redraw_ii");
        floor.putNull("FLOOR_PIN");

        floor.put("FLOOR_MAP_WIDTH_PX", 6069);
        floor.put("FLOOR_MAP_HEIGHT_PX", 4233);
        floor.put("FLOOR_METRES_PER_PIXEL", 0.01828554);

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
        if (oldVersion < 4) {
            migrateRoomNodeRelationship(db);
        }
        if (oldVersion < 5) {
            ContentValues floorScale = new ContentValues();
            floorScale.put("FLOOR_METRES_PER_PIXEL", 0.050525);
            db.update("TB_FLOOR", floorScale, "FLOOR_ID = ?",
                    new String[]{"floor001"});
        }
        if (oldVersion < 6) {
            db.execSQL(
                    "ALTER TABLE TB_ADMIN ADD COLUMN " +
                            "PED_ID TEXT REFERENCES TB_PEDESTRIAN(PED_ID) ON DELETE SET NULL"
            );

            db.execSQL(
                    "CREATE UNIQUE INDEX idx_admin_pedestrian ON TB_ADMIN(PED_ID)"
            );
        }

        if (oldVersion < 7) {
            migrateTrackDeletionRules(db);
        }

        if (oldVersion < 8) {
            ContentValues floorScale = new ContentValues();
            floorScale.put("FLOOR_METRES_PER_PIXEL", 0.01828554);

            db.update(
                    "TB_FLOOR",
                    floorScale,
                    "FLOOR_ID = ?",
                    new String[]{"floor001"}
            );
        }

        if (oldVersion < 9) {
            migrateTrackDeletionRules(db);
        }

        if (oldVersion < 10) {
            migrateTrackDeletionRules(db);
        }
    }

    private void migrateRoomNodeRelationship(SQLiteDatabase db) {
        Map<String, LegacyRoom> rooms = new HashMap<>();
        try (android.database.Cursor cursor = db.rawQuery(
                "SELECT ROOM_ID, ROOM_NAME, ROOM_NUMBER, ROOM_PIN, FK_FLOOR_ID FROM TB_ROOM", null)) {
            while (cursor.moveToNext()) {
                LegacyRoom room = new LegacyRoom(cursor.getString(0), cursor.getString(1),
                        cursor.getString(2), cursor.isNull(3) ? null : cursor.getString(3), cursor.getString(4));
                rooms.put(room.roomId, room);
            }
        }

        Map<String, List<LegacyNode>> roomNodesByName = new HashMap<>();
        List<LegacyNode> allRoomNodes = new ArrayList<>();
        try (android.database.Cursor cursor = db.rawQuery(
                "SELECT NODE_ID, NODE_NAME, NODE_TYPE, IS_AUTO_GENERATED, FK_FLOOR_ID " +
                        "FROM TB_NODE WHERE NODE_TYPE = 'ROOM'", null)) {
            while (cursor.moveToNext()) {
                LegacyNode node = new LegacyNode(cursor.getString(0),
                        cursor.isNull(1) ? null : cursor.getString(1), cursor.getInt(3) != 0,
                        cursor.getString(4));
                allRoomNodes.add(node);
                if (node.name != null) {
                    roomNodesByName.computeIfAbsent(node.name, ignored -> new ArrayList<>()).add(node);
                }
            }
        }

        List<String> conflicts = new ArrayList<>();
        Map<String, String> roomToNode = new HashMap<>();
        Map<String, String> nodeToRoom = new HashMap<>();
        for (LegacyRoom room : rooms.values()) {
            List<LegacyNode> namedNodes = roomNodesByName.getOrDefault(room.roomNumber, new ArrayList<>());
            List<LegacyNode> candidates = new ArrayList<>();
            for (LegacyNode node : namedNodes) {
                if (room.floorId.equals(node.floorId)) candidates.add(node);
            }
            if (candidates.isEmpty()) {
                conflicts.add("Room " + room.roomId + " (ROOM_NUMBER='" + room.roomNumber +
                        "', FK_FLOOR_ID='" + room.floorId + "') has no same-floor NODE_TYPE='ROOM' " +
                        "record with matching NODE_NAME. Same-name nodes on other floors: " +
                        nodeSummaries(namedNodes) + ". Create or select the correct room node before retrying.");
                continue;
            }
            if (candidates.size() > 1) {
                conflicts.add("Room " + room.roomId + " (ROOM_NUMBER='" + room.roomNumber +
                        "', FK_FLOOR_ID='" + room.floorId + "') matches multiple room nodes: " +
                        nodeSummaries(candidates) + ". Resolve the duplicate nodes so exactly one remains.");
                continue;
            }
            LegacyNode node = candidates.get(0);
            if (node.autoGenerated) {
                conflicts.add("Room " + room.roomId + " maps to generated node " + node.nodeId +
                        ". Associate it with a manual ROOM node before retrying.");
                continue;
            }
            String priorRoom = nodeToRoom.putIfAbsent(node.nodeId, room.roomId);
            if (priorRoom != null) {
                conflicts.add("Rooms " + priorRoom + " and " + room.roomId +
                        " both map to node " + node.nodeId + ". Give each room a distinct ROOM node.");
                continue;
            }
            if (!room.roomName.equals(node.name)) {
                conflicts.add("Room " + room.roomId + " has ROOM_NAME='" + room.roomName +
                        "' but matched node " + node.nodeId + " has NODE_NAME='" + node.name +
                        "'. The v4 schema keeps NODE_NAME as the only room label; reconcile these values before retrying.");
                continue;
            }
            roomToNode.put(room.roomId, node.nodeId);
        }

        for (LegacyNode node : allRoomNodes) {
            if (!nodeToRoom.containsKey(node.nodeId)) {
                conflicts.add("ROOM node " + node.nodeId + " (NODE_NAME='" + node.name +
                        "', FK_FLOOR_ID='" + node.floorId + "') has no unique matching room record. " +
                        "Create or associate its room record before retrying.");
            }
        }
        if (!conflicts.isEmpty()) {
            throw new IllegalStateException("Database upgrade to version 4 was not applied. " +
                    "Resolve these room/node conflicts without deleting unrelated data, then reopen the app: " +
                    joinConflicts(conflicts));
        }

        db.execSQL("CREATE TABLE TB_ROOM_V4 (" +
                "ROOM_ID TEXT PRIMARY KEY, " +
                "ROOM_PIN TEXT, " +
                "FK_FLOOR_ID TEXT NOT NULL, " +
                "FK_NODE_ID TEXT NOT NULL UNIQUE, " +
                "FOREIGN KEY (FK_FLOOR_ID) REFERENCES TB_FLOOR(FLOOR_ID), " +
                "FOREIGN KEY (FK_NODE_ID) REFERENCES TB_NODE(NODE_ID) ON DELETE CASCADE" +
                ")");
        for (LegacyRoom room : rooms.values()) {
            ContentValues values = new ContentValues();
            values.put("ROOM_ID", room.roomId);
            if (room.pin == null) values.putNull("ROOM_PIN"); else values.put("ROOM_PIN", room.pin);
            values.put("FK_FLOOR_ID", room.floorId);
            values.put("FK_NODE_ID", roomToNode.get(room.roomId));
            db.insertOrThrow("TB_ROOM_V4", null, values);
        }

        // TB_TRACK references TB_ROOM. Rebuild both tables so its FK points to
        // the replacement room table while preserving every track record.
        db.execSQL("ALTER TABLE TB_ROOM RENAME TO TB_ROOM_V3");
        db.execSQL("ALTER TABLE TB_ROOM_V4 RENAME TO TB_ROOM");
        db.execSQL("CREATE TABLE TB_TRACK_V4 (" +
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
                ")");
        db.execSQL("INSERT INTO TB_TRACK_V4 (TRACK_ID, TRACK_START_TIMESTAMP, TRACK_END_TIMESTAMP, " +
                "TRACK_TIMESTAMP, FK_PED_ID, FK_TRACK_ROOM_ID, FK_CURR_FLOOR_ID, FK_START_NODE_ID) " +
                "SELECT TRACK_ID, TRACK_START_TIMESTAMP, TRACK_END_TIMESTAMP, TRACK_TIMESTAMP, " +
                "FK_PED_ID, FK_TRACK_ROOM_ID, FK_CURR_FLOOR_ID, FK_START_NODE_ID FROM TB_TRACK");
        db.execSQL("DROP TABLE TB_TRACK");
        db.execSQL("DROP TABLE TB_ROOM_V3");
        db.execSQL("ALTER TABLE TB_TRACK_V4 RENAME TO TB_TRACK");

        db.execSQL("CREATE INDEX idx_room_floor ON TB_ROOM(FK_FLOOR_ID)");
        db.execSQL("CREATE INDEX idx_track_pedestrian ON TB_TRACK(FK_PED_ID)");
        db.execSQL("CREATE INDEX idx_track_room ON TB_TRACK(FK_TRACK_ROOM_ID)");
        db.execSQL("CREATE INDEX idx_track_floor ON TB_TRACK(FK_CURR_FLOOR_ID)");
        verifyForeignKeys(db);
    }

    private void migrateTrackDeletionRules(SQLiteDatabase db) {

        // Create replacement table with the updated foreign-key rules.
        db.execSQL(
                "CREATE TABLE TB_TRACK_V7 (" +
                        "TRACK_ID TEXT PRIMARY KEY, " +
                        "TRACK_START_TIMESTAMP TEXT NOT NULL, " +
                        "TRACK_END_TIMESTAMP TEXT NOT NULL, " +
                        "TRACK_TIMESTAMP TEXT NOT NULL, " +
                        "FK_PED_ID TEXT, " +
                        "FK_TRACK_ROOM_ID TEXT NOT NULL, " +
                        "FK_CURR_FLOOR_ID TEXT NOT NULL, " +
                        "FK_START_NODE_ID TEXT NOT NULL, " +
                        "FOREIGN KEY (FK_PED_ID) REFERENCES TB_PEDESTRIAN(PED_ID) ON DELETE SET NULL, " +
                        "FOREIGN KEY (FK_TRACK_ROOM_ID) REFERENCES TB_ROOM(ROOM_ID) ON DELETE CASCADE, " +
                        "FOREIGN KEY (FK_CURR_FLOOR_ID) REFERENCES TB_FLOOR(FLOOR_ID), " +
                        "FOREIGN KEY (FK_START_NODE_ID) REFERENCES TB_NODE(NODE_ID) ON DELETE CASCADE" +
                        ")"
        );

        // Preserve existing track records.
        db.execSQL(
                "INSERT INTO TB_TRACK_V7 (" +
                        "TRACK_ID, TRACK_START_TIMESTAMP, TRACK_END_TIMESTAMP, " +
                        "TRACK_TIMESTAMP, FK_PED_ID, FK_TRACK_ROOM_ID, " +
                        "FK_CURR_FLOOR_ID, FK_START_NODE_ID" +
                        ") " +
                        "SELECT " +
                        "TRACK_ID, TRACK_START_TIMESTAMP, TRACK_END_TIMESTAMP, " +
                        "TRACK_TIMESTAMP, FK_PED_ID, FK_TRACK_ROOM_ID, " +
                        "FK_CURR_FLOOR_ID, FK_START_NODE_ID " +
                        "FROM TB_TRACK"
        );

        // Replace the old table.
        db.execSQL("DROP TABLE TB_TRACK");
        db.execSQL("ALTER TABLE TB_TRACK_V7 RENAME TO TB_TRACK");

        // Restore indexes.
        db.execSQL(
                "CREATE INDEX idx_track_pedestrian ON TB_TRACK(FK_PED_ID)"
        );

        db.execSQL(
                "CREATE INDEX idx_track_room ON TB_TRACK(FK_TRACK_ROOM_ID)"
        );

        db.execSQL(
                "CREATE INDEX idx_track_floor ON TB_TRACK(FK_CURR_FLOOR_ID)"
        );

        verifyForeignKeys(db);
    }

    private void verifyForeignKeys(SQLiteDatabase db) {
        List<String> failures = new ArrayList<>();
        try (android.database.Cursor cursor = db.rawQuery("PRAGMA foreign_key_check", null)) {
            while (cursor.moveToNext()) {
                failures.add("table=" + cursor.getString(0) + ", rowid=" + cursor.getString(1) +
                        ", parent=" + cursor.getString(2) + ", fk=" + cursor.getString(3));
            }
        }
        if (!failures.isEmpty()) {
            throw new IllegalStateException("Database upgrade to version 4 failed foreign_key_check: " +
                    joinConflicts(failures));
        }
    }

    private String nodeSummaries(List<LegacyNode> nodes) {
        if (nodes.isEmpty()) return "none";
        StringBuilder summary = new StringBuilder();
        for (LegacyNode node : nodes) {
            if (summary.length() > 0) summary.append(", ");
            summary.append(node.nodeId).append(" (floor=").append(node.floorId).append(')');
        }
        return summary.toString();
    }

    private String joinConflicts(List<String> conflicts) {
        StringBuilder message = new StringBuilder();
        for (String conflict : conflicts) {
            if (message.length() > 0) message.append("; ");
            message.append(conflict);
        }
        return message.toString();
    }

    private static final class LegacyRoom {
        final String roomId;
        final String roomName;
        final String roomNumber;
        final String pin;
        final String floorId;
        LegacyRoom(String roomId, String roomName, String roomNumber, String pin, String floorId) {
            this.roomId = roomId;
            this.roomName = roomName;
            this.roomNumber = roomNumber;
            this.pin = pin;
            this.floorId = floorId;
        }
    }

    private static final class LegacyNode {
        final String nodeId;
        final String name;
        final boolean autoGenerated;
        final String floorId;
        LegacyNode(String nodeId, String name, boolean autoGenerated, String floorId) {
            this.nodeId = nodeId;
            this.name = name;
            this.autoGenerated = autoGenerated;
            this.floorId = floorId;
        }
    }
}
