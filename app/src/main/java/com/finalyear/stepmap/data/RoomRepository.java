package com.finalyear.stepmap.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Room;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Persists room attributes and the room's one-to-one ROOM node association. */
public final class RoomRepository {

    // =====================================
    // FIELDS
    // =====================================

    private final DatabaseHelper databaseHelper;
    private final NodeRepository nodeRepository;
    private final WalkPathRepository walkPathRepository;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates the repository with database and related node/path repositories.
    public RoomRepository(
            DatabaseHelper databaseHelper,
            NodeRepository nodeRepository,
            WalkPathRepository walkPathRepository
    ) {
        if (databaseHelper == null || nodeRepository == null || walkPathRepository == null) {
            throw new IllegalArgumentException("Database-backed repositories are required");
        }
        this.databaseHelper = databaseHelper;
        this.nodeRepository = nodeRepository;
        this.walkPathRepository = walkPathRepository;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Creates the room and its manual ROOM node atomically; stores nodeName on TB_NODE.
    public Room createRoom(
            String floorId,
            String nodeName,
            String roomPin,
            MapCoordinate originalImageCoordinate
    ) {
        if (floorId == null || nodeName == null || nodeName.trim().isEmpty()
                || originalImageCoordinate == null) {
            throw new IllegalArgumentException(
                    "Floor, room node name, and original-image coordinates are required"
            );
        }
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            NodeRepository.ensureFloorExists(db, floorId);
            String nodeId = NodeRepository.nextNodeId(db, false);
            Node roomNode = new Node(
                    nodeId,
                    nodeName.trim(),
                    originalImageCoordinate,
                    "ROOM",
                    floorId,
                    false
            );
            nodeRepository.insertNode(db, roomNode);

            String roomId = nextRoomId(db);
            ContentValues values = new ContentValues();
            values.put("ROOM_ID", roomId);
            if (roomPin == null) {
                values.putNull("ROOM_PIN");
            } else {
                values.put("ROOM_PIN", roomPin);
            }
            values.put("FK_FLOOR_ID", floorId);
            values.put("FK_NODE_ID", nodeId);
            db.insertOrThrow("TB_ROOM", null, values);
            db.setTransactionSuccessful();
            return new Room(roomId, roomPin, floorId, nodeId);
        } finally {
            db.endTransaction();
        }
    }

    // Creates a room record for an existing ROOM node within the caller's transaction.
    Room createRoomForExistingNode(
            SQLiteDatabase db,
            String floorId,
            String nodeId
    ) {
        if (db == null || floorId == null || nodeId == null) {
            return null;
        }

        // Verify that the existing node belongs to this floor and is a ROOM.
        Cursor cursor = db.query(
                "TB_NODE",
                new String[]{"NODE_ID"},
                "NODE_ID = ? AND FK_FLOOR_ID = ? AND NODE_TYPE = ?",
                new String[]{nodeId, floorId, "ROOM"},
                null,
                null,
                null
        );

        boolean validNode = cursor.moveToFirst();
        cursor.close();

        if (!validNode) {
            return null;
        }

        // Prevent a second room record from being attached to the same node.
        Cursor roomCursor = db.query(
                "TB_ROOM",
                new String[]{"ROOM_ID"},
                "FK_NODE_ID = ?",
                new String[]{nodeId},
                null,
                null,
                null
        );

        boolean roomAlreadyExists = roomCursor.moveToFirst();
        roomCursor.close();

        if (roomAlreadyExists) {
            return null;
        }

        String roomId = nextRoomId(db);

        ContentValues values = new ContentValues();
        values.put("ROOM_ID", roomId);
        values.putNull("ROOM_PIN");
        values.put("FK_FLOOR_ID", floorId);
        values.put("FK_NODE_ID", nodeId);

        long result = db.insert("TB_ROOM", null, values);

        if (result == -1) {
            return null;
        }

        return new Room(roomId, null, floorId, nodeId);
    }

    // Returns the valid rooms belonging to the requested floor.
    public List<Room> getRoomsForFloor(String floorId) {
        List<Room> rooms = new ArrayList<>();
        if (floorId == null) {
            return rooms;
        }
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT r.ROOM_ID, r.ROOM_PIN, r.FK_FLOOR_ID, r.FK_NODE_ID " +
                        "FROM TB_ROOM r JOIN TB_NODE n ON n.NODE_ID = r.FK_NODE_ID " +
                        "WHERE r.FK_FLOOR_ID = ? AND n.FK_FLOOR_ID = r.FK_FLOOR_ID AND n.NODE_TYPE = 'ROOM' " +
                        "ORDER BY CAST(SUBSTR(n.NODE_NAME, 3) AS INTEGER), r.ROOM_ID",
                new String[]{floorId}
        )) {
            while (cursor.moveToNext()) {
                rooms.add(fromCursor(cursor));
            }
        }
        return rooms;
    }

    // Searches the room label stored on its linked node.
    public List<Room> searchRooms(String floorId, String query) {
        if (floorId == null) {
            return new ArrayList<>();
        }
        String value = query == null ? "" : query.trim();
        if (value.isEmpty()) {
            return getRoomsForFloor(floorId);
        }
        List<Room> rooms = new ArrayList<>();
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery(
                "SELECT r.ROOM_ID, r.ROOM_PIN, r.FK_FLOOR_ID, r.FK_NODE_ID " +
                        "FROM TB_ROOM r JOIN TB_NODE n ON n.NODE_ID = r.FK_NODE_ID " +
                        "WHERE r.FK_FLOOR_ID = ? AND n.FK_FLOOR_ID = r.FK_FLOOR_ID " +
                        "AND n.NODE_TYPE = 'ROOM' AND n.NODE_NAME LIKE ? COLLATE NOCASE " +
                        "ORDER BY CAST(SUBSTR(n.NODE_NAME, 3) AS INTEGER), r.ROOM_ID",
                new String[]{floorId, "%" + value + "%"}
        )) {
            while (cursor.moveToNext()) {
                rooms.add(fromCursor(cursor));
            }
        }
        return rooms;
    }

    // Finds a valid room by ID.
    public Room findRoom(String roomId) {
        if (roomId == null) {
            return null;
        }
        return findRoom(databaseHelper.getReadableDatabase(), roomId);
    }

    // Updates the room access PIN without changing its linked node label.
    public boolean updateRoomPin(String roomId, String roomPin) {
        if (roomId == null || findRoom(roomId) == null) {
            return false;
        }
        ContentValues values = new ContentValues();
        if (roomPin == null) {
            values.putNull("ROOM_PIN");
        } else {
            values.put("ROOM_PIN", roomPin);
        }
        return databaseHelper.getWritableDatabase().update(
                "TB_ROOM",
                values,
                "ROOM_ID = ?",
                new String[]{roomId}
        ) == 1;
    }

    // Deletes the linked node and room in the same path-cleanup transaction.
    public boolean deleteRoom(String roomId) {
        if (roomId == null) {
            return false;
        }
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            Room room = findRoom(db, roomId);
            if (room == null) {
                return false;
            }
            if (!walkPathRepository.deleteNodeAndConnectedPathsInTransaction(
                    db, room.getFloorId(), room.getNodeId())) {
                return false;
            }
            if (roomExists(db, roomId)) {
                throw new IllegalStateException(
                        "The linked room record was not removed by node cascade"
                );
            }
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    // Removes a room record for an existing node within the caller's transaction.
    boolean removeRoomForNode(SQLiteDatabase db, String nodeId) {
        if (db == null || nodeId == null) {
            return false;
        }

        // Find the room record associated with this node.
        Cursor cursor = db.query(
                "TB_ROOM",
                new String[]{"ROOM_ID"},
                "FK_NODE_ID = ?",
                new String[]{nodeId},
                null,
                null,
                null
        );

        if (!cursor.moveToFirst()) {
            cursor.close();
            return false;
        }

        String roomId = cursor.getString(
                cursor.getColumnIndexOrThrow("ROOM_ID")
        );

        cursor.close();

        // Preserve room records referenced by existing tracking records.
        Cursor trackCursor = db.query(
                "TB_TRACK",
                new String[]{"FK_TRACK_ROOM_ID"},
                "FK_TRACK_ROOM_ID = ?",
                new String[]{roomId},
                null,
                null,
                null
        );

        boolean hasTrackHistory = trackCursor.moveToFirst();
        trackCursor.close();

        if (hasTrackHistory) {
            return false;
        }

        // Delete only the room record. The node itself remains untouched.
        int rows = db.delete(
                "TB_ROOM",
                "ROOM_ID = ? AND FK_NODE_ID = ?",
                new String[]{roomId, nodeId}
        );

        return rows == 1;
    }

    // Updates a node and synchronizes its room record within one transaction.
    public boolean updateNodeWithRoomTransition(
            String floorId,
            Node updatedNode
    ) {
        if (floorId == null || updatedNode == null) {
            return false;
        }

        SQLiteDatabase db = databaseHelper.getWritableDatabase();

        db.beginTransaction();

        try {
            // Retrieve the node's current type from the database.
            Cursor cursor = db.query(
                    "TB_NODE",
                    new String[]{"NODE_TYPE"},
                    "NODE_ID = ? AND FK_FLOOR_ID = ? AND IS_AUTO_GENERATED = 0",
                    new String[]{updatedNode.getNodeId(), floorId},
                    null,
                    null,
                    null
            );

            if (!cursor.moveToFirst()) {
                cursor.close();
                return false;
            }

            String currentType = cursor.getString(
                    cursor.getColumnIndexOrThrow("NODE_TYPE")
            );

            cursor.close();

            String updatedType = updatedNode.getNodeType();

            // Handle conversion from a non-room node to a room.
            if (!"ROOM".equals(currentType) && "ROOM".equals(updatedType)) {

                if (!nodeRepository.updateNodeInTransaction(db, floorId, updatedNode)) {
                    return false;
                }

                if (createRoomForExistingNode(
                        db,
                        floorId,
                        updatedNode.getNodeId()
                ) == null) {
                    return false;
                }
            }

            // Handle conversion from a room to a non-room node.
            else if ("ROOM".equals(currentType) && !"ROOM".equals(updatedType)) {

                if (!removeRoomForNode(db, updatedNode.getNodeId())) {
                    return false;
                }

                if (!nodeRepository.updateNodeInTransaction(db, floorId, updatedNode)) {
                    return false;
                }
            }

            // Handle edits that do not change the node's room status.
            else {
                if (!nodeRepository.updateNodeInTransaction(db, floorId, updatedNode)) {
                    return false;
                }
            }

            db.setTransactionSuccessful();
            return true;

        } finally {
            db.endTransaction();
        }
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Finds a valid room using the supplied database connection.
    private Room findRoom(SQLiteDatabase db, String roomId) {
        try (Cursor cursor = db.rawQuery(
                "SELECT r.ROOM_ID, r.ROOM_PIN, r.FK_FLOOR_ID, r.FK_NODE_ID " +
                        "FROM TB_ROOM r JOIN TB_NODE n ON n.NODE_ID = r.FK_NODE_ID " +
                        "WHERE r.ROOM_ID = ? AND n.NODE_TYPE = 'ROOM' " +
                        "AND n.FK_FLOOR_ID = r.FK_FLOOR_ID",
                new String[]{roomId}
        )) {
            return cursor.moveToFirst() ? fromCursor(cursor) : null;
        }
    }

    // Checks whether the room row still exists after linked-node deletion.
    private boolean roomExists(SQLiteDatabase db, String roomId) {
        try (Cursor cursor = db.rawQuery(
                "SELECT 1 FROM TB_ROOM WHERE ROOM_ID = ?",
                new String[]{roomId}
        )) {
            return cursor.moveToFirst();
        }
    }

    // Finds the next available room ID.
    private String nextRoomId(SQLiteDatabase db) {
        Set<String> ids = new HashSet<>();
        try (Cursor cursor = db.query(
                "TB_ROOM",
                new String[]{"ROOM_ID"},
                null,
                null,
                null,
                null,
                null
        )) {
            while (cursor.moveToNext()) {
                ids.add(cursor.getString(0));
            }
        }
        int number = 1;
        while (true) {
            String candidate = String.format(Locale.US, "room%03d", number++);
            if (!ids.contains(candidate)) {
                return candidate;
            }
        }
    }

    // Converts the current database row into a Room model.
    private Room fromCursor(Cursor cursor) {
        return new Room(
                cursor.getString(0),
                cursor.isNull(1) ? null : cursor.getString(1),
                cursor.getString(2),
                cursor.getString(3)
        );
    }
}
