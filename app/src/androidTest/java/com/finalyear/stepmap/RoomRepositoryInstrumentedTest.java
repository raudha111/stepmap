package com.finalyear.stepmap;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.RoomRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Room;
import com.finalyear.stepmap.model.WalkablePath;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class RoomRepositoryInstrumentedTest {
    private static final String DATABASE = "stepmap_room_repository_test.db";
    private static final String MIGRATION_DATABASE = "stepmap_room_v3_migration_test.db";

    private Context context;
    private DatabaseHelper helper;
    private NodeRepository nodes;
    private WalkPathRepository paths;
    private RoomRepository rooms;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(DATABASE);
        openRepositories();
    }

    @After
    public void tearDown() {
        if (helper != null) helper.close();
        context.deleteDatabase(DATABASE);
        context.deleteDatabase(MIGRATION_DATABASE);
    }

    @Test
    public void roomCrudUsesLinkedNodeNameAndEnforcesOneToOne() {
        Room room = rooms.createRoom("floor001", "Lab 201", "pin-hash", coordinate(123, 456));
        assertEquals("room001", room.getRoomId());
        assertEquals("NODE_001", room.getNodeId());
        assertEquals("floor001", room.getFloorId());
        assertEquals("pin-hash", room.getRoomPin());

        Node roomNode = nodes.findNode(room.getNodeId());
        assertNotNull(roomNode);
        assertEquals("ROOM", roomNode.getNodeType());
        assertEquals("Lab 201", roomNode.getName());
        assertEquals(123, roomNode.getCoordinate().getXCoord(), 0.001);
        assertEquals(456, roomNode.getCoordinate().getYCoord(), 0.001);
        assertEquals(room.getNodeId(), rooms.findRoom(room.getRoomId()).getNodeId());
        assertEquals(1, rooms.getRoomsForFloor("floor001").size());
        assertEquals(1, rooms.searchRooms("floor001", "lab 20").size());
        assertTrue(rooms.searchRooms("floor001", "missing").isEmpty());
        assertTrue(rooms.updateRoomPin(room.getRoomId(), "new-pin-hash"));
        assertEquals("new-pin-hash", rooms.findRoom(room.getRoomId()).getRoomPin());

        try {
            nodes.createNode("floor001", "Unlinked room", coordinate(1, 2), "ROOM", false);
            fail("Generic node creation must not create an unpaired ROOM node");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("RoomRepository"));
        }
        try {
            ContentValues duplicate = roomValues("room999", "floor001", room.getNodeId());
            helper.getWritableDatabase().insertOrThrow("TB_ROOM", null, duplicate);
            fail("A node cannot be associated with two room records");
        } catch (RuntimeException expected) {
            // The unique FK_NODE_ID constraint rejects the second association.
        }
        assertEquals(1, count("TB_ROOM", null));
    }

    @Test
    public void deletingRoomCleansOnlyItsPathAndOrphanedGeneratedNodes() {
        Node a = manual("A", 0);
        Room room = rooms.createRoom("floor001", "Room B", null, coordinate(200, 0));
        Node roomNode = nodes.findNode(room.getNodeId());
        Node c = manual("C", 400);
        Node unrelatedStart = manual("Unrelated start", 500);
        Node unrelatedEnd = manual("Unrelated end", 520);
        paths.saveConnection("floor001", Arrays.asList(a, preview("path-preview-1", 100), roomNode,
                preview("path-preview-2", 300), c));
        WalkPathRepository.SaveResult unrelated = paths.saveConnection("floor001",
                Arrays.asList(unrelatedStart, unrelatedEnd));
        assertEquals(2, count("TB_NODE", "IS_AUTO_GENERATED = 1"));

        assertTrue(rooms.deleteRoom(room.getRoomId()));

        assertNull(rooms.findRoom(room.getRoomId()));
        assertNull(nodes.findNode(room.getNodeId()));
        assertNotNull(nodes.findNode(a.getNodeId()));
        assertNotNull(nodes.findNode(c.getNodeId()));
        assertEquals(0, count("TB_NODE", "IS_AUTO_GENERATED = 1"));
        assertEquals(1, count("TB_EDGE", null));
        List<WalkablePath> remaining = paths.getPaths("floor001");
        assertEquals(1, remaining.size());
        assertEquals(unrelated.getPath().getPathId(), remaining.get(0).getPathId());
    }

    @Test
    public void deletingRoomNodeCascadesRoomAndCleansItsPath() {
        Node start = manual("Start", 0);
        Room room = rooms.createRoom("floor001", "Room destination", null, coordinate(20, 0));
        Node roomNode = nodes.findNode(room.getNodeId());
        paths.saveConnection("floor001", Arrays.asList(start, roomNode));

        assertTrue(paths.deleteNodeAndConnectedPaths("floor001", roomNode.getNodeId()));

        assertNull(nodes.findNode(roomNode.getNodeId()));
        assertNull(rooms.findRoom(room.getRoomId()));
        assertEquals(0, count("TB_EDGE", null));
        assertNotNull(nodes.findNode(start.getNodeId()));
    }

    @Test
    public void failedRoomDeleteRollsBackRoomNodeEdgesAndAutoNodes() {
        Node start = manual("Start", 0);
        Room room = rooms.createRoom("floor001", "Room with history", null, coordinate(200, 0));
        Node roomNode = nodes.findNode(room.getNodeId());
        Node end = manual("End", 400);
        paths.saveConnection("floor001", Arrays.asList(start, roomNode, end));
        int autoCountBefore = count("TB_NODE", "IS_AUTO_GENERATED = 1");
        int edgeCountBefore = count("TB_EDGE", null);
        insertTrack("track002", room.getRoomId(), roomNode.getNodeId());

        try {
            rooms.deleteRoom(room.getRoomId());
            fail("Track foreign keys must prevent deleting referenced room/node history");
        } catch (RuntimeException expected) {
            // The room, node, edges, and generated nodes remain in the rolled-back transaction.
        }
        assertNotNull(rooms.findRoom(room.getRoomId()));
        assertNotNull(nodes.findNode(roomNode.getNodeId()));
        assertEquals(edgeCountBefore, count("TB_EDGE", null));
        assertEquals(autoCountBefore, count("TB_NODE", "IS_AUTO_GENERATED = 1"));
        assertEquals(1, paths.getPaths("floor001").size());
    }

    @Test
    public void v3MigrationPreservesRoomsTracksAndForeignKeys() {
        createVersion3Database(MIGRATION_DATABASE, "valid");
        DatabaseHelper upgrade = new DatabaseHelper(context, MIGRATION_DATABASE);
        try {
            SQLiteDatabase db = upgrade.getWritableDatabase();
            assertEquals(4, db.getVersion());
            assertEquals(1, scalar(db, "PRAGMA foreign_keys"));
            assertEquals(1, scalar(db, "SELECT COUNT(*) FROM TB_ROOM WHERE ROOM_ID='room101' " +
                    "AND FK_NODE_ID='NODE_101' AND FK_FLOOR_ID='floor001' AND ROOM_PIN='pin-hash'"));
            assertEquals(1, scalar(db, "SELECT COUNT(*) FROM TB_TRACK WHERE TRACK_ID='track101' " +
                    "AND FK_TRACK_ROOM_ID='room101' AND FK_START_NODE_ID='NODE_102'"));
            assertForeignKeyCheckPasses(db);
            assertEquals(Arrays.asList("ROOM_ID", "ROOM_PIN", "FK_FLOOR_ID", "FK_NODE_ID"), roomColumns(db));
            assertTrue(foreignKeyTargets(db, "TB_TRACK"));
            assertEquals(1, scalar(db, "SELECT COUNT(*) FROM TB_EDGE WHERE EDGE_ID='edge101'"));
        } finally {
            upgrade.close();
        }
    }

    @Test
    public void v3MigrationConflictsAreActionableAndRollBackWithoutDataLoss() {
        assertMigrationConflict("missing", "room101", "NODE_101", "no same-floor");
        assertMigrationConflict("ambiguous", "room101", "NODE_101", "NODE_103");
        assertMigrationConflict("orphan", "NODE_ORPHAN", "no unique matching room");
        assertMigrationConflict("duplicate-room", "room102", "both map to node NODE_101");
        assertMigrationConflict("label-mismatch", "ROOM_NAME", "NODE_NAME");
    }

    private void assertMigrationConflict(String scenario, String... expectedText) {
        createVersion3Database(MIGRATION_DATABASE, scenario);
        DatabaseHelper upgrade = new DatabaseHelper(context, MIGRATION_DATABASE);
        String exceptionText = "";
        try {
            upgrade.getWritableDatabase();
            fail("Expected v3→v4 migration conflict: " + scenario);
        } catch (RuntimeException expected) {
            exceptionText = exceptionMessages(expected);
        } finally {
            upgrade.close();
        }
        for (String fragment : expectedText) {
            assertTrue("Missing actionable detail '" + fragment + "' in: " + exceptionText,
                    exceptionText.contains(fragment));
        }

        SQLiteDatabase oldDb = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(MIGRATION_DATABASE), null);
        try {
            assertEquals(3, oldDb.getVersion());
            assertEquals(1, scalar(oldDb, "SELECT COUNT(*) FROM TB_ROOM WHERE ROOM_ID='room101'"));
            assertTrue(roomColumns(oldDb).contains("ROOM_NUMBER"));
            assertFalse(roomColumns(oldDb).contains("FK_NODE_ID"));
            assertEquals(1, scalar(oldDb, "SELECT COUNT(*) FROM TB_TRACK WHERE TRACK_ID='track101'"));
            assertEquals(0, scalar(oldDb, "SELECT COUNT(*) FROM sqlite_master WHERE name='TB_ROOM_V4'"));
        } finally {
            oldDb.close();
            context.deleteDatabase(MIGRATION_DATABASE);
        }
    }

    private void createVersion3Database(String databaseName, String scenario) {
        context.deleteDatabase(databaseName);
        File file = context.getDatabasePath(databaseName);
        SQLiteDatabase db = SQLiteDatabase.openOrCreateDatabase(file, null);
        db.setForeignKeyConstraintsEnabled(true);
        try {
            db.execSQL("CREATE TABLE TB_ADMIN (ADMIN_ID TEXT PRIMARY KEY, ADMIN_USERNAME TEXT NOT NULL UNIQUE, ADMIN_PASSWORD TEXT NOT NULL, PED_ID TEXT REFERENCES TB_PEDESTRIAN(PED_ID) ON DELETE SET NULL)");db.execSQL("CREATE TABLE TB_MAP (MAP_ID TEXT PRIMARY KEY, MAP_NAME TEXT NOT NULL, MAP_CREATED_DATE TEXT NOT NULL, MAP_PIN TEXT, FK_ADMIN_ID TEXT NOT NULL REFERENCES TB_ADMIN(ADMIN_ID))");
            db.execSQL("CREATE TABLE TB_BUILDING (BUILD_ID TEXT PRIMARY KEY, BUILD_NAME TEXT NOT NULL, BUILD_CAPTION TEXT, BUILD_PIN TEXT, FK_MAP_ID TEXT NOT NULL REFERENCES TB_MAP(MAP_ID))");
            db.execSQL("CREATE TABLE TB_FLOOR (FLOOR_ID TEXT PRIMARY KEY, FLOOR_NUMBER INTEGER NOT NULL, FLOOR_MAP_IMAGE TEXT NOT NULL, FLOOR_PIN TEXT, FLOOR_MAP_WIDTH_PX INTEGER NOT NULL, FLOOR_MAP_HEIGHT_PX INTEGER NOT NULL, FLOOR_METRES_PER_PIXEL REAL NOT NULL, FK_BUILD_ID TEXT NOT NULL REFERENCES TB_BUILDING(BUILD_ID), FK_ADMIN_ID TEXT NOT NULL REFERENCES TB_ADMIN(ADMIN_ID))");
            db.execSQL("CREATE TABLE TB_PEDESTRIAN (PED_ID TEXT PRIMARY KEY, PED_NAME TEXT NOT NULL, PED_AGE INTEGER, PED_HEIGHT_CM REAL, PED_GENDER TEXT NOT NULL)");
            db.execSQL("CREATE TABLE TB_NODE (NODE_ID TEXT PRIMARY KEY, NODE_NAME TEXT, NODE_TYPE TEXT NOT NULL CHECK(NODE_TYPE IN ('INTERSECTION','ROOM','ENTRANCE')), NODE_X REAL NOT NULL, NODE_Y REAL NOT NULL, IS_AUTO_GENERATED INTEGER NOT NULL DEFAULT 0 CHECK(IS_AUTO_GENERATED IN (0,1)), FK_FLOOR_ID TEXT NOT NULL REFERENCES TB_FLOOR(FLOOR_ID))");
            db.execSQL("CREATE TABLE TB_EDGE (EDGE_ID TEXT PRIMARY KEY, CONNECTION_ID TEXT NOT NULL, EDGE_WEIGHT REAL NOT NULL CHECK(EDGE_WEIGHT > 0), FK_EDGE_START TEXT NOT NULL, FK_EDGE_END TEXT NOT NULL, CHECK(FK_EDGE_START <> FK_EDGE_END), FOREIGN KEY(FK_EDGE_START) REFERENCES TB_NODE(NODE_ID), FOREIGN KEY(FK_EDGE_END) REFERENCES TB_NODE(NODE_ID))");
            db.execSQL("CREATE TABLE TB_ROOM (ROOM_ID TEXT PRIMARY KEY, ROOM_NAME TEXT NOT NULL, ROOM_NUMBER TEXT NOT NULL, ROOM_PIN TEXT, FK_FLOOR_ID TEXT NOT NULL REFERENCES TB_FLOOR(FLOOR_ID))");
            db.execSQL("CREATE TABLE TB_TRACK (TRACK_ID TEXT PRIMARY KEY, TRACK_START_TIMESTAMP TEXT NOT NULL, TRACK_END_TIMESTAMP TEXT NOT NULL, TRACK_TIMESTAMP TEXT NOT NULL, FK_PED_ID TEXT NOT NULL REFERENCES TB_PEDESTRIAN(PED_ID), FK_TRACK_ROOM_ID TEXT NOT NULL REFERENCES TB_ROOM(ROOM_ID), FK_CURR_FLOOR_ID TEXT NOT NULL REFERENCES TB_FLOOR(FLOOR_ID), FK_START_NODE_ID TEXT NOT NULL REFERENCES TB_NODE(NODE_ID))");
            db.execSQL("CREATE UNIQUE INDEX idx_edge_unique_pair ON TB_EDGE(MIN(FK_EDGE_START,FK_EDGE_END),MAX(FK_EDGE_START,FK_EDGE_END))");
            db.execSQL("CREATE INDEX idx_edge_connection ON TB_EDGE(CONNECTION_ID)");
            db.execSQL("CREATE UNIQUE INDEX idx_admin_pedestrian ON TB_ADMIN(PED_ID)");
            db.execSQL("CREATE INDEX idx_edge_start ON TB_EDGE(FK_EDGE_START)");
            db.execSQL("CREATE INDEX idx_edge_end ON TB_EDGE(FK_EDGE_END)");
            db.execSQL("CREATE INDEX idx_node_floor ON TB_NODE(FK_FLOOR_ID)");
            db.execSQL("CREATE INDEX idx_room_floor ON TB_ROOM(FK_FLOOR_ID)");
            db.execSQL("CREATE INDEX idx_track_pedestrian ON TB_TRACK(FK_PED_ID)");
            db.execSQL("CREATE INDEX idx_track_room ON TB_TRACK(FK_TRACK_ROOM_ID)");
            db.execSQL("CREATE INDEX idx_track_floor ON TB_TRACK(FK_CURR_FLOOR_ID)");
            db.execSQL("INSERT INTO TB_ADMIN VALUES('adm001','Admin','hash')");
            db.execSQL("INSERT INTO TB_MAP VALUES('map001','FSKM','2026-01-01',NULL,'adm001')");
            db.execSQL("INSERT INTO TB_BUILDING VALUES('build001','FSKM',NULL,NULL,'map001')");
            db.execSQL("INSERT INTO TB_FLOOR VALUES('floor001',2,'floor_plan_redraw',NULL,6069,4233,0.054834,'build001','adm001')");
            db.execSQL("INSERT INTO TB_PEDESTRIAN VALUES('ped101','Test',NULL,NULL,'unspecified')");
            db.execSQL("INSERT INTO TB_NODE VALUES('NODE_101','R-101','ROOM',100,100,0,'floor001')");
            db.execSQL("INSERT INTO TB_NODE VALUES('NODE_102','Start','INTERSECTION',50,50,0,'floor001')");
            ContentValues room = new ContentValues();
            room.put("ROOM_ID", "room101");
            room.put("ROOM_NAME", "R-101");
            room.put("ROOM_NUMBER", "R-101");
            room.put("ROOM_PIN", "pin-hash");
            room.put("FK_FLOOR_ID", "floor001");
            if ("missing".equals(scenario)) room.put("ROOM_NUMBER", "R-999");
            if ("label-mismatch".equals(scenario)) room.put("ROOM_NAME", "Room 101 label");
            db.insertOrThrow("TB_ROOM", null, room);
            if ("ambiguous".equals(scenario)) {
                db.execSQL("INSERT INTO TB_NODE VALUES('NODE_103','R-101','ROOM',101,100,0,'floor001')");
            }
            if ("orphan".equals(scenario)) {
                db.execSQL("INSERT INTO TB_NODE VALUES('NODE_ORPHAN','R-202','ROOM',202,100,0,'floor001')");
            }
            if ("duplicate-room".equals(scenario)) {
                db.execSQL("INSERT INTO TB_ROOM VALUES('room102','R-101','R-101',NULL,'floor001')");
            }
            db.execSQL("INSERT INTO TB_EDGE VALUES('edge101','CONN_101',1,'NODE_102','NODE_101')");
            db.execSQL("INSERT INTO TB_TRACK VALUES('track101','2026-01-01T00:00:00Z','2026-01-01T00:01:00Z','2026-01-01T00:01:01Z','ped101','room101','floor001','NODE_102')");
            db.setVersion(3);
        } finally {
            db.close();
        }
    }

    private void insertTrack(String trackId, String roomId, String startNodeId) {
        ContentValues pedestrian = new ContentValues();
        pedestrian.put("PED_ID", "ped003");
        pedestrian.put("PED_NAME", "History test");
        pedestrian.put("PED_GENDER", "unspecified");
        helper.getWritableDatabase().insertOrThrow("TB_PEDESTRIAN", null, pedestrian);
        ContentValues track = new ContentValues();
        track.put("TRACK_ID", trackId);
        track.put("TRACK_START_TIMESTAMP", "2026-01-01T00:00:00Z");
        track.put("TRACK_END_TIMESTAMP", "2026-01-01T00:01:00Z");
        track.put("TRACK_TIMESTAMP", "2026-01-01T00:01:01Z");
        track.put("FK_PED_ID", "ped003");
        track.put("FK_TRACK_ROOM_ID", roomId);
        track.put("FK_CURR_FLOOR_ID", "floor001");
        track.put("FK_START_NODE_ID", startNodeId);
        helper.getWritableDatabase().insertOrThrow("TB_TRACK", null, track);
    }

    private void openRepositories() {
        helper = new DatabaseHelper(context, DATABASE);
        nodes = new NodeRepository(helper);
        paths = new WalkPathRepository(helper, nodes);
        rooms = new RoomRepository(helper, nodes, paths);
        helper.getWritableDatabase();
    }

    private Node manual(String name, double x) {
        return nodes.createNode("floor001", name, coordinate(x, 0), "INTERSECTION", false);
    }

    private Node preview(String id, double x) {
        return new Node("__AUTO_PREVIEW_" + id + "__", "preview", coordinate(x, 0),
                "INTERSECTION", "floor001", true);
    }

    private MapCoordinate coordinate(double x, double y) { return new MapCoordinate(x, y); }

    private ContentValues roomValues(String roomId, String floorId, String nodeId) {
        ContentValues values = new ContentValues();
        values.put("ROOM_ID", roomId);
        values.putNull("ROOM_PIN");
        values.put("FK_FLOOR_ID", floorId);
        values.put("FK_NODE_ID", nodeId);
        return values;
    }

    private int count(String table, String where) {
        String sql = "SELECT COUNT(*) FROM " + table + (where == null ? "" : " WHERE " + where);
        return scalar(helper.getReadableDatabase(), sql);
    }

    private int scalar(SQLiteDatabase db, String sql) {
        try (Cursor cursor = db.rawQuery(sql, null)) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }

    private void assertForeignKeyCheckPasses(SQLiteDatabase db) {
        try (Cursor cursor = db.rawQuery("PRAGMA foreign_key_check", null)) {
            assertFalse("PRAGMA foreign_key_check reported a violation", cursor.moveToFirst());
        }
    }

    private List<String> roomColumns(SQLiteDatabase db) {
        List<String> columns = new java.util.ArrayList<>();
        try (Cursor cursor = db.rawQuery("PRAGMA table_info(TB_ROOM)", null)) {
            while (cursor.moveToNext()) columns.add(cursor.getString(1));
        }
        return columns;
    }

    private boolean foreignKeyTargets(SQLiteDatabase db, String table) {
        try (Cursor cursor = db.rawQuery("PRAGMA foreign_key_list(" + table + ")", null)) {
            while (cursor.moveToNext()) if ("TB_ROOM".equals(cursor.getString(2))) return true;
        }
        return false;
    }

    private String exceptionMessages(Throwable error) {
        StringBuilder messages = new StringBuilder();
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current.getMessage() != null) messages.append(current.getMessage()).append('\n');
        }
        return messages.toString();
    }
}
