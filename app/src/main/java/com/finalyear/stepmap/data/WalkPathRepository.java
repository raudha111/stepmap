
package com.finalyear.stepmap.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Edge;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.WalkablePath;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class WalkPathRepository {

    private final DatabaseHelper databaseHelper;
    private final NodeRepository nodeRepository;

    private final Map<String, List<WalkablePath>> pathsByFloor =
            new HashMap<>();

    /** In-memory adapter retained for existing JVM path-splitting tests. */
    public WalkPathRepository() {
        databaseHelper = null;
        nodeRepository = null;
    }

    public WalkPathRepository(DatabaseHelper databaseHelper, NodeRepository nodeRepository) {
        if (databaseHelper == null || nodeRepository == null) {
            throw new IllegalArgumentException("Database helper and node repository are required");
        }
        this.databaseHelper = databaseHelper;
        this.nodeRepository = nodeRepository;
    }

    public List<WalkablePath> getPaths(String floorKey) {
        if (databaseHelper != null) return loadDatabasePaths(floorKey);
        List<WalkablePath> paths = pathsByFloor.get(floorKey);

        if (paths == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(paths);
    }

    public void addPath(String floorKey, WalkablePath path) {
        if (databaseHelper != null) {
            throw new IllegalStateException("Use saveConnection for database-backed paths");
        }
        pathsByFloor
                .computeIfAbsent(floorKey, key -> new ArrayList<>())
                .add(path);
    }

    public void removePath(String floorKey, String pathId) {
        if (databaseHelper != null) {
            throw new IllegalStateException("Database paths are removed by segment");
        }
        List<WalkablePath> paths = pathsByFloor.get(floorKey);

        if (paths == null) {
            return;
        }

        paths.removeIf(path -> path.getPathId().equals(pathId));

        if (paths.isEmpty()) {
            pathsByFloor.remove(floorKey);
        }
    }

    public boolean hasPaths(String floorKey) {
        if (databaseHelper != null) {
            SQLiteDatabase db = databaseHelper.getReadableDatabase();
            try (Cursor cursor = db.rawQuery("SELECT 1 FROM TB_EDGE e " +
                    "JOIN TB_NODE n ON n.NODE_ID = e.FK_EDGE_START " +
                    "WHERE n.FK_FLOOR_ID = ? LIMIT 1", new String[]{floorKey})) {
                return cursor.moveToFirst();
            }
        }
        List<WalkablePath> paths = pathsByFloor.get(floorKey);

        return paths != null && !paths.isEmpty();
    }

    /** Returns persisted physical edge records whose two endpoints belong to the requested floor. */
    public List<Edge> getEdges(String floorId) {
        if (databaseHelper == null) {
            throw new IllegalStateException("Database-backed repository required");
        }
        List<Edge> edges = new ArrayList<>();
        if (floorId == null) return edges;
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.rawQuery("SELECT e.EDGE_ID, e.CONNECTION_ID, e.EDGE_WEIGHT, " +
                "e.FK_EDGE_START, e.FK_EDGE_END FROM TB_EDGE e " +
                "JOIN TB_NODE s ON s.NODE_ID = e.FK_EDGE_START " +
                "JOIN TB_NODE t ON t.NODE_ID = e.FK_EDGE_END " +
                "WHERE s.FK_FLOOR_ID = ? AND t.FK_FLOOR_ID = ? " +
                "ORDER BY e.EDGE_ID", new String[]{floorId, floorId})) {
            while (cursor.moveToNext()) {
                edges.add(new Edge(cursor.getString(0), cursor.getString(1), cursor.getDouble(2),
                        cursor.getString(3), cursor.getString(4)));
            }
        }
        return edges;
    }

    /**
     * Removes a connection between two consecutive nodes.
     *
     * The connection is removed from every saved path containing
     * that consecutive node pair, regardless of direction.
     *
     * Remaining valid segments are preserved as independent paths.
     *
     * @return true if at least one connection was removed.
     */

    public boolean removeConnection(
            String floorKey,
            String firstNodeId,
            String secondNodeId
    ) {
        if (databaseHelper != null) return removeDatabaseSegment(floorKey, firstNodeId, secondNodeId);
        List<WalkablePath> paths = pathsByFloor.get(floorKey);

        if (paths == null
                || firstNodeId == null
                || secondNodeId == null
                || firstNodeId.equals(secondNodeId)) {
            return false;
        }

        boolean connectionFound = false;

        List<WalkablePath> updatedPaths = new ArrayList<>();
        Set<String> usedPathIds = new HashSet<>();

        for (WalkablePath path : paths) {
            usedPathIds.add(path.getPathId());
        }

        for (WalkablePath path : paths) {
            List<String> nodeIds = path.getNodeIds();

            // Find the positions of the two selected nodes,
            // ignoring autogenerated nodes when checking adjacency.
            int firstIndex = -1;
            int secondIndex = -1;

            for (int i = 0; i < nodeIds.size(); i++) {
                String id = nodeIds.get(i);

                if (isAutoGeneratedNodeId(id)) {
                    continue;
                }

                if (id.equals(firstNodeId)) {
                    firstIndex = i;
                } else if (id.equals(secondNodeId)) {
                    secondIndex = i;
                }
            }

            // Both nodes must exist in this path and be adjacent
            // in the sequence of manually authored nodes.
            if (firstIndex == -1 || secondIndex == -1) {
                updatedPaths.add(path);
                continue;
            }

            boolean adjacent = true;

            int start = Math.min(firstIndex, secondIndex);
            int end = Math.max(firstIndex, secondIndex);

            for (int i = start + 1; i < end; i++) {
                if (!isAutoGeneratedNodeId(nodeIds.get(i))) {
                    adjacent = false;
                    break;
                }
            }

            if (!adjacent) {
                updatedPaths.add(path);
                continue;
            }

            connectionFound = true;

            // Remove the selected connection and its intermediate nodes.
            List<String> firstSegment = new ArrayList<>(
                    nodeIds.subList(0, start + 1)
            );

            List<String> secondSegment = new ArrayList<>(
                    nodeIds.subList(end, nodeIds.size())
            );

            if (firstSegment.size() >= 2) {
                updatedPaths.add(new WalkablePath(
                        path.getPathId(),
                        floorKey,
                        firstSegment
                ));
            }

            if (secondSegment.size() >= 2) {
                String newPathId = firstSegment.size() >= 2
                        ? generateUniquePathId(usedPathIds)
                        : path.getPathId();

                usedPathIds.add(newPathId);

                updatedPaths.add(new WalkablePath(
                        newPathId,
                        floorKey,
                        secondSegment
                ));
            }
        }

        if (!connectionFound) {
            return false;
        }

        if (updatedPaths.isEmpty()) {
            pathsByFloor.remove(floorKey);
        } else {
            pathsByFloor.put(floorKey, updatedPaths);
        }

        return true;
    }

    private boolean isAutoGeneratedNodeId(String nodeId) {
        return nodeId != null && nodeId.startsWith("AUTO_");
    }

    // Remove paths affected by deletion of a manually authored node.
    public void removePathsContainingNode(String floorKey, String nodeId) {

        if (databaseHelper != null) {
            deleteNodeAndConnectedPaths(floorKey, nodeId);
            return;
        }

        List<WalkablePath> paths = pathsByFloor.get(floorKey);

        if (paths == null) {
            return;
        }

        List<WalkablePath> updatedPaths = new ArrayList<>();
        Set<String> usedPathIds = new HashSet<>();

        for (WalkablePath path : paths) {
            usedPathIds.add(path.getPathId());
        }

        for (WalkablePath path : paths) {

            List<String> nodeIds = path.getNodeIds();

            if (!nodeIds.contains(nodeId)) {
                updatedPaths.add(path);
                continue;
            }

            List<List<String>> remainingSegments = new ArrayList<>();

            List<String> currentSegment = null;
            List<String> pendingConnection = null;
            String previousManualNode = null;

            for (String id : nodeIds) {

                // Collect intermediate nodes belonging to the current connection.
                if (isAutoGeneratedNodeId(id)) {

                    if (pendingConnection != null) {
                        pendingConnection.add(id);
                    }

                    continue;
                }

                // First manually authored node.
                if (previousManualNode == null) {

                    previousManualNode = id;
                    pendingConnection = new ArrayList<>();
                    pendingConnection.add(id);

                    continue;
                }

                // Complete the connection when another manual node is reached.
                pendingConnection.add(id);

                boolean connectionAffected =
                        previousManualNode.equals(nodeId)
                                || id.equals(nodeId);

                if (connectionAffected) {

                    // Save the previous unaffected connections.
                    if (currentSegment != null
                            && currentSegment.size() >= 2) {

                        remainingSegments.add(currentSegment);
                    }

                    currentSegment = null;
                } else {

                    // Keep this complete connection.
                    if (currentSegment == null) {

                        currentSegment = new ArrayList<>(pendingConnection);

                    } else {

                        // Avoid duplicating the shared endpoint.
                        currentSegment.addAll(
                                pendingConnection.subList(
                                        1,
                                        pendingConnection.size()
                                )
                        );
                    }
                }

                // Prepare for the next connection.
                previousManualNode = id;
                pendingConnection = new ArrayList<>();
                pendingConnection.add(id);
            }

            // Save the final unaffected segment.
            if (currentSegment != null
                    && currentSegment.size() >= 2) {

                remainingSegments.add(currentSegment);
            }

            // Rebuild the remaining paths.
            for (int i = 0; i < remainingSegments.size(); i++) {

                String pathId;

                if (i == 0) {
                    pathId = path.getPathId();
                } else {
                    pathId = generateUniquePathId(usedPathIds);
                    usedPathIds.add(pathId);
                }

                updatedPaths.add(new WalkablePath(
                        pathId,
                        floorKey,
                        remainingSegments.get(i)
                ));
            }
        }

        if (updatedPaths.isEmpty()) {
            pathsByFloor.remove(floorKey);
        } else {
            pathsByFloor.put(floorKey, updatedPaths);
        }
    }

    public static final class SaveResult {
        private final WalkablePath path;
        private final List<Node> generatedNodes;

        SaveResult(WalkablePath path, List<Node> generatedNodes) {
            this.path = path;
            this.generatedNodes = generatedNodes;
        }

        public WalkablePath getPath() { return path; }
        public List<Node> getGeneratedNodes() { return new ArrayList<>(generatedNodes); }
    }

    /** Saves provisional generated nodes and all path edges atomically. */
    public SaveResult saveConnection(String floorId, List<Node> orderedNodes) {
        if (databaseHelper == null) throw new IllegalStateException("Database-backed repository required");
        if (floorId == null || orderedNodes == null || orderedNodes.size() < 2) {
            throw new IllegalArgumentException("A floor and at least two nodes are required");
        }
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            NodeRepository.ensureFloorExists(db, floorId);
            double metresPerPixel = floorScale(db, floorId);
            List<Node> finalNodes = new ArrayList<>();
            List<Node> generatedNodes = new ArrayList<>();
            for (Node node : orderedNodes) {
                if (node == null || node.getCoordinate() == null) {
                    throw new IllegalArgumentException("Every path node must have coordinates");
                }
                if (node.isAutoGenerated()) {
                    String id = NodeRepository.nextNodeId(db, true);
                    Node persisted = new Node(id, id, node.getCoordinate(), node.getNodeType(), floorId, true);
                    nodeRepository.insertNode(db, persisted);
                    finalNodes.add(persisted);
                    generatedNodes.add(persisted);
                } else {
                    requirePersistedManualNode(db, node.getNodeId(), floorId);
                    finalNodes.add(node);
                }
            }

            String connectionId = nextSequenceId(db, "TB_EDGE", "CONNECTION_ID", "CONN");
            Set<String> physicalPairs = new HashSet<>();
            for (int i = 0; i < finalNodes.size() - 1; i++) {
                Node start = finalNodes.get(i);
                Node end = finalNodes.get(i + 1);
                if (start.getNodeId().equals(end.getNodeId())) {
                    throw new IllegalArgumentException("A node cannot connect to itself");
                }
                requirePersistedNodeOnFloor(db, start.getNodeId(), floorId);
                requirePersistedNodeOnFloor(db, end.getNodeId(), floorId);
                String pairKey = unorderedPair(start.getNodeId(), end.getNodeId());
                if (!physicalPairs.add(pairKey) || pairExists(db, start.getNodeId(), end.getNodeId())) {
                    throw new IllegalArgumentException("These nodes already have a physical connection");
                }
                double dx = end.getCoordinate().getXCoord() - start.getCoordinate().getXCoord();
                double dy = end.getCoordinate().getYCoord() - start.getCoordinate().getYCoord();
                double weight = Math.sqrt(dx * dx + dy * dy) * metresPerPixel;
                if (!(weight > 0)) throw new IllegalArgumentException("Edge weight must be positive");
                ContentValues values = new ContentValues();
                values.put("EDGE_ID", nextSequenceId(db, "TB_EDGE", "EDGE_ID", "edge"));
                values.put("CONNECTION_ID", connectionId);
                values.put("EDGE_WEIGHT", weight);
                values.put("FK_EDGE_START", start.getNodeId());
                values.put("FK_EDGE_END", end.getNodeId());
                db.insertOrThrow("TB_EDGE", null, values);
            }
            List<String> nodeIds = new ArrayList<>();
            for (Node node : finalNodes) nodeIds.add(node.getNodeId());
            WalkablePath path = new WalkablePath(connectionId, floorId, nodeIds);
            db.setTransactionSuccessful();
            return new SaveResult(path, generatedNodes);
        } finally {
            db.endTransaction();
        }
    }

    /** Removes one selected manual-to-manual leg while retaining other path portions. */
    private boolean removeDatabaseSegment(String floorId, String firstNodeId, String secondNodeId) {
        if (floorId == null || firstNodeId == null || secondNodeId == null
                || firstNodeId.equals(secondNodeId)) return false;
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            List<WalkablePath> paths = loadDatabasePaths(db, floorId);
            List<EdgeRef> toDelete = new ArrayList<>();
            int matchingLegs = 0;
            for (WalkablePath path : paths) {
                List<String> ids = path.getNodeIds();
                for (int i = 0; i < ids.size(); i++) {
                    if (isAutoId(ids.get(i))) continue;
                    int j = i + 1;
                    while (j < ids.size() && isAutoId(ids.get(j))) j++;
                    if (j < ids.size() && sameUnorderedPair(ids.get(i), ids.get(j), firstNodeId, secondNodeId)) {
                        matchingLegs++;
                        for (int edgeIndex = i; edgeIndex < j; edgeIndex++) {
                            toDelete.add(new EdgeRef(null, path.getPathId(), ids.get(edgeIndex), ids.get(edgeIndex + 1)));
                        }
                    }
                    i = j - 1;
                }
            }
            if (toDelete.isEmpty() || matchingLegs != 1) return false;
            Set<String> connectionIds = deleteEdgesForPairs(db, floorId, toDelete);
            cleanupOrphanedAutoNodes(db, floorId);
            for (String connectionId : connectionIds) regroupConnection(db, connectionId);
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    /** Removes the deleted manual node's adjacent legs and repairs surviving connection IDs atomically. */
    public boolean deleteNodeAndConnectedPaths(String floorId, String nodeId) {
        if (databaseHelper == null) throw new IllegalStateException("Database-backed repository required");
        if (floorId == null || nodeId == null) return false;
        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            boolean deleted = deleteNodeAndConnectedPathsInTransaction(db, floorId, nodeId);
            if (deleted) db.setTransactionSuccessful();
            return deleted;
        } finally {
            db.endTransaction();
        }
    }

    /** Performs path/node deletion inside a caller-owned transaction. */
    boolean deleteNodeAndConnectedPathsInTransaction(SQLiteDatabase db, String floorId, String nodeId) {
        if (db == null || !db.inTransaction()) {
            throw new IllegalStateException("An active database transaction is required");
        }
        if (floorId == null || nodeId == null) return false;
        Node target = findNode(db, nodeId);
        if (target == null || !floorId.equals(target.getFloorId()) || target.isAutoGenerated()) return false;
        List<EdgeRef> toDelete = new ArrayList<>();
        for (WalkablePath path : loadDatabasePaths(db, floorId)) {
            List<String> ids = path.getNodeIds();
            for (int i = 0; i < ids.size(); i++) {
                if (isAutoId(ids.get(i))) continue;
                int j = i + 1;
                while (j < ids.size() && isAutoId(ids.get(j))) j++;
                if (j < ids.size() && (nodeId.equals(ids.get(i)) || nodeId.equals(ids.get(j)))) {
                    for (int edgeIndex = i; edgeIndex < j; edgeIndex++) {
                        toDelete.add(new EdgeRef(null, path.getPathId(), ids.get(edgeIndex), ids.get(edgeIndex + 1)));
                    }
                }
                i = j - 1;
            }
        }
        Set<String> connectionIds = deleteEdgesForPairs(db, floorId, toDelete);
        cleanupOrphanedAutoNodes(db, floorId);
        for (String connectionId : connectionIds) regroupConnection(db, connectionId);
        int rows = db.delete("TB_NODE", "NODE_ID = ? AND FK_FLOOR_ID = ? AND IS_AUTO_GENERATED = 0",
                new String[]{nodeId, floorId});
        if (rows != 1) throw new IllegalStateException("Manual node could not be deleted");
        return true;
    }

    private List<WalkablePath> loadDatabasePaths(String floorId) {
        if (databaseHelper == null) return getPaths(floorId);
        return loadDatabasePaths(databaseHelper.getReadableDatabase(), floorId);
    }

    private List<WalkablePath> loadDatabasePaths(SQLiteDatabase db, String floorId) {
        List<EdgeRef> edges = new ArrayList<>();
        try (Cursor cursor = db.rawQuery("SELECT e.EDGE_ID, e.CONNECTION_ID, e.FK_EDGE_START, e.FK_EDGE_END " +
                "FROM TB_EDGE e JOIN TB_NODE s ON s.NODE_ID = e.FK_EDGE_START " +
                "JOIN TB_NODE t ON t.NODE_ID = e.FK_EDGE_END " +
                "WHERE s.FK_FLOOR_ID = ? AND t.FK_FLOOR_ID = ? " +
                "ORDER BY e.CONNECTION_ID, e.EDGE_ID", new String[]{floorId, floorId})) {
            while (cursor.moveToNext()) edges.add(new EdgeRef(cursor.getString(0), cursor.getString(1),
                    cursor.getString(2), cursor.getString(3)));
        }
        Map<String, List<EdgeRef>> byConnection = new LinkedHashMap<>();
        for (EdgeRef edge : edges) byConnection.computeIfAbsent(edge.connectionId, k -> new ArrayList<>()).add(edge);
        List<WalkablePath> paths = new ArrayList<>();
        for (Map.Entry<String, List<EdgeRef>> entry : byConnection.entrySet()) {
            for (List<EdgeRef> component : edgeComponents(entry.getValue())) {
                for (List<String> trail : trails(component)) {
                    if (trail.size() >= 2) paths.add(new WalkablePath(entry.getKey(), floorId, trail));
                }
            }
        }
        return paths;
    }

    private List<List<String>> trails(List<EdgeRef> component) {
        Map<String, List<EdgeRef>> adjacency = adjacency(component);
        Set<EdgeRef> unused = new LinkedHashSet<>(component);
        List<String> vertices = new ArrayList<>(adjacency.keySet());
        Collections.sort(vertices);
        List<List<String>> result = new ArrayList<>();
        for (String vertex : vertices) {
            if (adjacency.get(vertex).size() == 2) continue;
            for (EdgeRef edge : sortedEdges(adjacency.get(vertex))) {
                if (unused.contains(edge)) result.add(walkTrail(vertex, edge, adjacency, unused));
            }
        }
        while (!unused.isEmpty()) {
            EdgeRef first = Collections.min(unused, Comparator.comparing(e -> e.edgeId));
            String start = first.start.compareTo(first.end) <= 0 ? first.start : first.end;
            result.add(walkTrail(start, first, adjacency, unused));
        }
        return result;
    }

    private List<String> walkTrail(String start, EdgeRef first, Map<String, List<EdgeRef>> adjacency,
                                   Set<EdgeRef> unused) {
        List<String> ids = new ArrayList<>();
        String current = start;
        EdgeRef edge = first;
        ids.add(current);
        while (edge != null && unused.remove(edge)) {
            current = edge.other(current);
            ids.add(current);
            List<EdgeRef> incidentEdges = adjacency.get(current);
            // The selected first edge is always traversed, including when start is a
            // junction. Once an edge reaches a node, only degree-2 nodes may be
            // traversed through; other unused edges at endpoints/junctions remain
            // available to their own trails.
            if (incidentEdges == null || incidentEdges.size() != 2) break;
            List<EdgeRef> candidates = sortedEdges(adjacency.get(current));
            edge = null;
            if (candidates != null) {
                for (EdgeRef candidate : candidates) if (unused.contains(candidate)) { edge = candidate; break; }
            }
        }
        return ids;
    }

    private List<EdgeRef> sortedEdges(List<EdgeRef> edges) {
        if (edges == null) return null;
        List<EdgeRef> sorted = new ArrayList<>(edges);
        sorted.sort(Comparator.comparing(e -> e.edgeId));
        return sorted;
    }

    private List<List<EdgeRef>> edgeComponents(List<EdgeRef> edges) {
        List<List<EdgeRef>> result = new ArrayList<>();
        Set<EdgeRef> unseen = new LinkedHashSet<>(edges);
        Map<String, List<EdgeRef>> adjacency = adjacency(edges);
        while (!unseen.isEmpty()) {
            EdgeRef seed = unseen.iterator().next();
            List<EdgeRef> component = new ArrayList<>();
            List<String> queue = new ArrayList<>();
            Set<String> visitedNodes = new HashSet<>();
            queue.add(seed.start);
            for (int i = 0; i < queue.size(); i++) {
                String node = queue.get(i);
                if (!visitedNodes.add(node)) continue;
                for (EdgeRef edge : adjacency.getOrDefault(node, Collections.emptyList())) {
                    if (unseen.remove(edge)) component.add(edge);
                    queue.add(edge.other(node));
                }
            }
            result.add(component);
        }
        result.sort(Comparator.comparing(c -> c.stream().map(e -> e.edgeId).min(String::compareTo).orElse("")));
        return result;
    }

    private Map<String, List<EdgeRef>> adjacency(List<EdgeRef> edges) {
        Map<String, List<EdgeRef>> adjacency = new HashMap<>();
        for (EdgeRef edge : edges) {
            adjacency.computeIfAbsent(edge.start, k -> new ArrayList<>()).add(edge);
            adjacency.computeIfAbsent(edge.end, k -> new ArrayList<>()).add(edge);
        }
        return adjacency;
    }

    private Set<String> deleteEdgesForPairs(SQLiteDatabase db, String floorId, List<EdgeRef> pairs) {
        Set<String> connections = new HashSet<>();
        Set<String> edgeIds = new HashSet<>();
        for (EdgeRef pair : pairs) {
            try (Cursor cursor = db.rawQuery("SELECT e.EDGE_ID, e.CONNECTION_ID FROM TB_EDGE e " +
                    "JOIN TB_NODE s ON s.NODE_ID = e.FK_EDGE_START " +
                    "JOIN TB_NODE t ON t.NODE_ID = e.FK_EDGE_END " +
                    "WHERE s.FK_FLOOR_ID = ? AND t.FK_FLOOR_ID = ? AND " +
                    "((e.FK_EDGE_START = ? AND e.FK_EDGE_END = ?) OR " +
                    "(e.FK_EDGE_START = ? AND e.FK_EDGE_END = ?))",
                    new String[]{floorId, floorId, pair.start, pair.end, pair.end, pair.start})) {
                while (cursor.moveToNext()) {
                    edgeIds.add(cursor.getString(0));
                    connections.add(cursor.getString(1));
                }
            }
        }
        for (String edgeId : edgeIds) db.delete("TB_EDGE", "EDGE_ID = ?", new String[]{edgeId});
        return connections;
    }

    private void cleanupOrphanedAutoNodes(SQLiteDatabase db, String floorId) {
        List<String> autoIds = new ArrayList<>();
        try (Cursor cursor = db.query("TB_NODE", new String[]{"NODE_ID"},
                "FK_FLOOR_ID = ? AND IS_AUTO_GENERATED = 1", new String[]{floorId}, null, null, null)) {
            while (cursor.moveToNext()) autoIds.add(cursor.getString(0));
        }
        for (String id : autoIds) {
            try (Cursor cursor = db.rawQuery("SELECT 1 FROM TB_EDGE WHERE FK_EDGE_START = ? OR FK_EDGE_END = ? LIMIT 1",
                    new String[]{id, id})) {
                if (!cursor.moveToFirst()) db.delete("TB_NODE", "NODE_ID = ?", new String[]{id});
            }
        }
    }

    private void regroupConnection(SQLiteDatabase db, String connectionId) {
        List<EdgeRef> edges = new ArrayList<>();
        try (Cursor cursor = db.query("TB_EDGE", new String[]{"EDGE_ID", "CONNECTION_ID", "FK_EDGE_START", "FK_EDGE_END"},
                "CONNECTION_ID = ?", new String[]{connectionId}, null, null, "EDGE_ID")) {
            while (cursor.moveToNext()) edges.add(new EdgeRef(cursor.getString(0), cursor.getString(1),
                    cursor.getString(2), cursor.getString(3)));
        }
        List<List<EdgeRef>> components = edgeComponents(edges);
        for (int i = 1; i < components.size(); i++) {
            String newId = nextSequenceId(db, "TB_EDGE", "CONNECTION_ID", "CONN");
            for (EdgeRef edge : components.get(i)) {
                ContentValues values = new ContentValues();
                values.put("CONNECTION_ID", newId);
                db.update("TB_EDGE", values, "EDGE_ID = ?", new String[]{edge.edgeId});
            }
        }
    }

    private Node findNode(SQLiteDatabase db, String nodeId) {
        try (Cursor cursor = db.query("TB_NODE", new String[]{"NODE_ID", "NODE_NAME", "NODE_TYPE", "NODE_X", "NODE_Y", "IS_AUTO_GENERATED", "FK_FLOOR_ID"},
                "NODE_ID = ?", new String[]{nodeId}, null, null, null)) {
            if (!cursor.moveToFirst()) return null;
            return new Node(cursor.getString(0), cursor.isNull(1) ? null : cursor.getString(1),
                    new MapCoordinate(cursor.getDouble(3), cursor.getDouble(4)), cursor.getString(2),
                    cursor.getString(6), cursor.getInt(5) != 0);
        }
    }

    private void requirePersistedManualNode(SQLiteDatabase db, String nodeId, String floorId) {
        try (Cursor cursor = db.rawQuery("SELECT 1 FROM TB_NODE WHERE NODE_ID = ? AND FK_FLOOR_ID = ? AND IS_AUTO_GENERATED = 0",
                new String[]{nodeId, floorId})) {
            if (!cursor.moveToFirst()) throw new IllegalArgumentException("Selected manual node is not saved on this floor");
        }
    }

    private void requirePersistedNodeOnFloor(SQLiteDatabase db, String nodeId, String floorId) {
        try (Cursor cursor = db.rawQuery("SELECT 1 FROM TB_NODE WHERE NODE_ID = ? AND FK_FLOOR_ID = ?",
                new String[]{nodeId, floorId})) {
            if (!cursor.moveToFirst()) throw new IllegalArgumentException("Edge endpoints must belong to the selected floor");
        }
    }

    private double floorScale(SQLiteDatabase db, String floorId) {
        try (Cursor cursor = db.rawQuery("SELECT FLOOR_METRES_PER_PIXEL FROM TB_FLOOR WHERE FLOOR_ID = ?",
                new String[]{floorId})) {
            if (!cursor.moveToFirst()) throw new IllegalArgumentException("Unknown floor ID: " + floorId);
            return cursor.getDouble(0);
        }
    }

    private boolean pairExists(SQLiteDatabase db, String first, String second) {
        try (Cursor cursor = db.rawQuery("SELECT 1 FROM TB_EDGE WHERE " +
                "MIN(FK_EDGE_START, FK_EDGE_END) = MIN(?, ?) AND " +
                "MAX(FK_EDGE_START, FK_EDGE_END) = MAX(?, ?) LIMIT 1",
                new String[]{first, second, first, second})) {
            return cursor.moveToFirst();
        }
    }

    private String nextSequenceId(SQLiteDatabase db, String table, String column, String prefix) {
        Set<String> ids = new HashSet<>();
        try (Cursor cursor = db.query(table, new String[]{column}, null, null, null, null, null)) {
            while (cursor.moveToNext()) ids.add(cursor.getString(0));
        }
        int number = 1;
        while (true) {
            String candidate = "edge".equals(prefix)
                    ? String.format(Locale.US, "edge%03d", number++)
                    : String.format(Locale.US, "%s_%03d", prefix, number++);
            if (!ids.contains(candidate)) return candidate;
        }
    }

    private boolean isAutoId(String id) { return id != null && id.startsWith("AUTO_"); }

    private boolean sameUnorderedPair(String a, String b, String x, String y) {
        return (a.equals(x) && b.equals(y)) || (a.equals(y) && b.equals(x));
    }

    private String unorderedPair(String first, String second) {
        return first.compareTo(second) <= 0 ? first + "\u0000" + second : second + "\u0000" + first;
    }

    private static final class EdgeRef {
        final String edgeId;
        final String connectionId;
        final String start;
        final String end;
        EdgeRef(String edgeId, String connectionId, String start, String end) {
            this.edgeId = edgeId;
            this.connectionId = connectionId;
            this.start = start;
            this.end = end;
        }
        String other(String node) { return start.equals(node) ? end : start; }
        @Override public boolean equals(Object other) {
            return other instanceof EdgeRef && edgeId != null && edgeId.equals(((EdgeRef) other).edgeId);
        }
        @Override public int hashCode() { return edgeId == null ? System.identityHashCode(this) : edgeId.hashCode(); }
    }

    private String generateUniquePathId(Set<String> usedPathIds) {

        int number = 1;

        while (true) {

            String candidate = String.format(
                    Locale.US,
                    "PATH_%03d",
                    number
            );

            if (!usedPathIds.contains(candidate)) {
                return candidate;
            }

            number++;
        }
    }
}
