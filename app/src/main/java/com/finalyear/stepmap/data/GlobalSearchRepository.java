package com.finalyear.stepmap.data;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.model.ModelMap;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Room;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Searches maps, buildings, and rooms and resolves their navigation context. */
public final class GlobalSearchRepository {

    // =====================================
    // FIELDS
    // =====================================

    private final DatabaseHelper databaseHelper;
    private final DemoContentRepository demoContent;
    private final MapRepository mapRepository;
    private final BuildingRepository buildingRepository;
    private final FloorRepository floorRepository;
    private final RoomRepository roomRepository;
    private final NodeRepository nodeRepository;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Creates the search repository with the existing database and entity repositories.
    public GlobalSearchRepository(
            DatabaseHelper databaseHelper,
            DemoContentRepository demoContent,
            MapRepository mapRepository,
            BuildingRepository buildingRepository,
            FloorRepository floorRepository,
            RoomRepository roomRepository,
            NodeRepository nodeRepository
    ) {
        this.databaseHelper = databaseHelper;
        this.demoContent = demoContent;
        this.mapRepository = mapRepository;
        this.buildingRepository = buildingRepository;
        this.floorRepository = floorRepository;
        this.roomRepository = roomRepository;
        this.nodeRepository = nodeRepository;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Returns matching persisted and demo maps, buildings, and persisted rooms.
    public List<Result> search(String query) {
        List<Result> results = new ArrayList<>();
        String value = query == null ? "" : query.trim();
        if (value.isEmpty()) {
            return results;
        }

        String needle = value.toLowerCase(Locale.ROOT);
        Map<String, ModelMap> mapsById = new HashMap<>();
        for (ModelMap map : mapRepository.getMaps()) {
            mapsById.put(map.mapId, map);
            if (contains(map.mapName, needle)) {
                String name = map.mapName + (map.demo ? " · DEMO" : "");
                results.add(new Result(
                        Type.MAP,
                        map.mapId,
                        name,
                        "",
                        map.mapId,
                        null,
                        null,
                        null
                ));
            }
        }

        addMatchingBuildings(value, needle, mapsById, results);
        addMatchingRooms(value, results);
        return results;
    }

    // Resolves a selected result to the existing models required by its destination screen.
    public Selection resolve(Result result) {
        if (result == null) {
            return null;
        }

        ModelMap map = mapRepository.findMap(result.mapId);
        if (map == null) {
            return null;
        }
        if (result.type == Type.MAP) {
            return new Selection(map, null, null, null, null);
        }

        Building building = buildingRepository.findBuilding(result.buildingId);
        if (building == null || !building.mapId.equals(map.mapId)) {
            return null;
        }
        if (result.type == Type.BUILDING) {
            return new Selection(map, building, null, null, null);
        }

        Room room = roomRepository.findRoom(result.id);
        if (room == null) {
            return null;
        }
        if (!room.getFloorId().equals(result.floorId)
                || !room.getNodeId().equals(result.nodeId)) {
            return null;
        }
        Floor floor = floorRepository.findFloor(room.getFloorId());
        Node node = nodeRepository.findNode(room.getNodeId());
        if (floor == null || node == null
                || !floor.getBuildingId().equals(building.buildId)
                || !floor.getFloorId().equals(node.getFloorId())) {
            return null;
        }
        return new Selection(map, building, floor, room, node);
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Adds building matches with their map names without loading unrelated floor lists.
    private void addMatchingBuildings(
            String query,
            String needle,
            Map<String, ModelMap> mapsById,
            List<Result> results
    ) {
        SQLiteDatabase database = databaseHelper.getReadableDatabase();
        String pattern = "%" + query + "%";
        try (Cursor cursor = database.rawQuery(
                "SELECT b.BUILD_ID, b.BUILD_NAME, b.FK_MAP_ID, m.MAP_NAME " +
                        "FROM TB_BUILDING b " +
                        "JOIN TB_MAP m ON m.MAP_ID = b.FK_MAP_ID " +
                        "WHERE b.BUILD_NAME LIKE ? COLLATE NOCASE " +
                        "OR COALESCE(b.BUILD_CAPTION, '') LIKE ? COLLATE NOCASE " +
                        "ORDER BY b.BUILD_NAME COLLATE NOCASE",
                new String[]{pattern, pattern}
        )) {
            while (cursor.moveToNext()) {
                String buildingId = cursor.getString(0);
                String buildingName = cursor.getString(1);
                String mapId = cursor.getString(2);
                String mapName = cursor.getString(3);
                results.add(new Result(
                        Type.BUILDING,
                        buildingId,
                        buildingName,
                        buildingName + " | " + mapName,
                        mapId,
                        buildingId,
                        null,
                        null
                ));
            }
        }

        for (Building building : demoContent.getBuildings()) {
            if (!contains(building.buildName, needle)
                    && !contains(building.buildCaption, needle)) {
                continue;
            }
            ModelMap map = mapsById.get(building.mapId);
            if (map == null) {
                continue;
            }
            results.add(new Result(
                    Type.BUILDING,
                    building.buildId,
                    building.buildName,
                    building.buildName + " | " + map.mapName + " · DEMO",
                    map.mapId,
                    building.buildId,
                    null,
                    null
            ));
        }
    }

    // Adds room matches with their building and map context from the relational data.
    private void addMatchingRooms(String query, List<Result> results) {
        SQLiteDatabase database = databaseHelper.getReadableDatabase();
        String pattern = "%" + query + "%";
        try (Cursor cursor = database.rawQuery(
                "SELECT r.ROOM_ID, n.NODE_ID, n.NODE_NAME, f.FLOOR_ID, " +
                        "b.BUILD_ID, b.BUILD_NAME, m.MAP_ID, m.MAP_NAME " +
                        "FROM TB_ROOM r " +
                        "JOIN TB_NODE n ON n.NODE_ID = r.FK_NODE_ID " +
                        "JOIN TB_FLOOR f ON f.FLOOR_ID = r.FK_FLOOR_ID " +
                        "JOIN TB_BUILDING b ON b.BUILD_ID = f.FK_BUILD_ID " +
                        "JOIN TB_MAP m ON m.MAP_ID = b.FK_MAP_ID " +
                        "WHERE n.NODE_TYPE = 'ROOM' " +
                        "AND n.FK_FLOOR_ID = r.FK_FLOOR_ID " +
                        "AND n.NODE_NAME LIKE ? COLLATE NOCASE " +
                        "ORDER BY n.NODE_NAME COLLATE NOCASE, " +
                        "b.BUILD_NAME COLLATE NOCASE, m.MAP_NAME COLLATE NOCASE",
                new String[]{pattern}
        )) {
            while (cursor.moveToNext()) {
                results.add(new Result(
                        Type.ROOM,
                        cursor.getString(0),
                        cursor.getString(2),
                        cursor.getString(5) + " | " + cursor.getString(7),
                        cursor.getString(6),
                        cursor.getString(4),
                        cursor.getString(3),
                        cursor.getString(1)
                ));
            }
        }
    }

    // Checks a display value for a case-insensitive query match.
    private boolean contains(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    // =====================================
    // RESULT TYPES
    // =====================================

    /** Identifies the type of a global search result. */
    public enum Type {
        MAP,
        BUILDING,
        ROOM
    }

    /** Stores display text and stable entity IDs for a search result. */
    public static final class Result {
        public final Type type;
        public final String id;
        public final String name;
        public final String context;
        public final String mapId;
        public final String buildingId;
        public final String floorId;
        public final String nodeId;

        // Creates a result row and retains the IDs required to resolve it later.
        private Result(
                Type type,
                String id,
                String name,
                String context,
                String mapId,
                String buildingId,
                String floorId,
                String nodeId
        ) {
            this.type = type;
            this.id = id;
            this.name = name;
            this.context = context;
            this.mapId = mapId;
            this.buildingId = buildingId;
            this.floorId = floorId;
            this.nodeId = nodeId;
        }
    }

    /** Bundles the current models required to open the selected result. */
    public static final class Selection {
        public final ModelMap map;
        public final Building building;
        public final Floor floor;
        public final Room room;
        public final Node node;

        // Creates a resolved selection without replacing the existing entity models.
        private Selection(
                ModelMap map,
                Building building,
                Floor floor,
                Room room,
                Node node
        ) {
            this.map = map;
            this.building = building;
            this.floor = floor;
            this.room = room;
            this.node = node;
        }
    }
}
