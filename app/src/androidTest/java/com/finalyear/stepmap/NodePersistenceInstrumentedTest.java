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

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class NodePersistenceInstrumentedTest {
    private static final String TEST_DATABASE = "stepmap_node_persistence_test.db";

    private Context context;
    private DatabaseHelper helper;
    private NodeRepository nodes;
    private WalkPathRepository paths;
    private RoomRepository rooms;

    @Before
    public void setUp() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.deleteDatabase(TEST_DATABASE);
        openRepositories();
    }

    @After
    public void tearDown() {
        if (helper != null) helper.close();
        context.deleteDatabase(TEST_DATABASE);
    }

    @Test
    public void manualNodeCrudAndGlobalIdsSurviveRepositoryReopen() {
        Node first = nodes.createNode("floor001", "First", coordinate(10, 20), "INTERSECTION", false);
        assertEquals("NODE_001", first.getNodeId());
        assertEquals(1, nodes.getNodes("floor001").size());
        assertEquals(first.getNodeId(), nodes.findNode(first.getNodeId()).getNodeId());

        Node updated = new Node(first.getNodeId(), "Updated", coordinate(30, 40),
                "INTERSECTION", "floor001", false);
        assertTrue(nodes.updateNode("floor001", updated));
        assertEquals("Updated", nodes.findNode(first.getNodeId()).getName());
        assertEquals(30, nodes.findNode(first.getNodeId()).getCoordinate().getXCoord(), 0.001);
        assertEquals(1, count("TB_NODE", null));

        Node pathEnd = nodes.createNode("floor001", "Path end", coordinate(40, 50), "INTERSECTION", false);
        WalkPathRepository.SaveResult savedPath = paths.saveConnection("floor001", Arrays.asList(first, pathEnd));
        addSecondFloor();
        Node secondFloorNode = nodes.createNode("floor002", "Second floor", coordinate(1, 2), "INTERSECTION", false);
        assertEquals("NODE_003", secondFloorNode.getNodeId());

        helper.close();
        helper = null;
        openRepositories();
        assertEquals("Updated", nodes.findNode(first.getNodeId()).getName());
        Node afterRestart = nodes.createNode("floor002", "After restart", coordinate(5, 6), "INTERSECTION", false);
        assertEquals("NODE_004", afterRestart.getNodeId());
        assertEquals(2, nodes.getNodes("floor001").size());
        assertEquals(2, nodes.getNodes("floor002").size());
        assertEquals(1, paths.getPaths("floor001").size());
        assertEquals(savedPath.getPath().getPathId(), paths.getPaths("floor001").get(0).getPathId());

        assertTrue(paths.deleteNodeAndConnectedPaths("floor001", first.getNodeId()));
        assertNull(nodes.findNode(first.getNodeId()));
    }

    @Test
    public void concurrentNodeCreationAllocatesDistinctGlobalIds() throws Exception {
        int taskCount = 8;
        ExecutorService executor = Executors.newFixedThreadPool(taskCount);
        CountDownLatch ready = new CountDownLatch(taskCount);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> futures = new java.util.ArrayList<>();
            for (int i = 0; i < taskCount; i++) {
                final int index = i;
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return nodes.createNode("floor001", "Concurrent " + index,
                            coordinate(index + 1, index + 2), "INTERSECTION", false).getNodeId();
                }));
            }
            ready.await();
            start.countDown();
            Set<String> ids = new HashSet<>();
            for (Future<String> future : futures) ids.add(future.get());
            assertEquals(taskCount, ids.size());
            assertEquals(taskCount, nodes.getNodes("floor001").size());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void generatedNodesAndEdgesSaveAtomicallyAndPreviewsStayTemporary() {
        Node start = nodes.createNode("floor001", "A", coordinate(0, 0), "INTERSECTION", false);
        Node end = nodes.createNode("floor001", "B", coordinate(250, 0), "INTERSECTION", false);
        Node preview = new Node("__AUTO_PREVIEW_1__", "preview", coordinate(125, 0),
                "INTERSECTION", "floor001", true);
        Node pending = new Node("__PENDING__", coordinate(3, 3), "PENDING", "floor001");
        assertNull(nodes.findNode(preview.getNodeId()));
        assertNull(nodes.findNode(pending.getNodeId()));

        WalkPathRepository.SaveResult result = paths.saveConnection("floor001", Arrays.asList(start, preview, end));
        assertEquals("AUTO_001", result.getGeneratedNodes().get(0).getNodeId());
        assertNotNull(nodes.findNode("AUTO_001"));
        assertEquals(3, nodes.getNodes("floor001").size());
        List<WalkablePath> loaded = paths.getPaths("floor001");
        assertEquals(1, loaded.size());
        assertTrue(loaded.get(0).getPathId().startsWith("CONN_"));
        assertEquals(Arrays.asList(start.getNodeId(), "AUTO_001", end.getNodeId()), loaded.get(0).getNodeIds());
        assertEquals(2, count("TB_EDGE", null));

        Node duplicatePreview = new Node("__AUTO_PREVIEW_2__", "preview", coordinate(80, 0),
                "INTERSECTION", "floor001", true);
        try {
            paths.saveConnection("floor001", Arrays.asList(start, duplicatePreview, start, end));
            fail("Expected a duplicate/self physical edge to reject the transaction");
        } catch (RuntimeException expected) {
            // The generated node and first edge from the failed save must be rolled back.
        }
        assertEquals(1, countAutoNodes());
        assertEquals(2, count("TB_EDGE", null));
    }

    @Test
    public void deletingManualNodePreservesUnrelatedConnectionAndCleansAdjacentAutos() {
        Node a = manual("A", 0);
        Node b = manual("B", 100);
        Node c = manual("C", 200);
        Node d = manual("D", 300);
        Node e = manual("E", 400);
        Node f = manual("F", 500);
        Node unrelated = manual("Unrelated", 600);

        WalkPathRepository.SaveResult mainPath = paths.saveConnection("floor001", Arrays.asList(
                a,
                preview("p1", 50), b,
                preview("p2", 150), c,
                preview("p3", 250), d));
        WalkPathRepository.SaveResult unrelatedPath = paths.saveConnection("floor001", Arrays.asList(e, f));

        assertEquals(Arrays.asList("AUTO_001", "AUTO_002", "AUTO_003"), ids(mainPath.getGeneratedNodes()));
        assertTrue(paths.deleteNodeAndConnectedPaths("floor001", b.getNodeId()));

        assertNull(nodes.findNode(b.getNodeId()));
        assertNull(nodes.findNode("AUTO_001"));
        assertNull(nodes.findNode("AUTO_002"));
        assertNotNull(nodes.findNode("AUTO_003"));
        assertNotNull(nodes.findNode(a.getNodeId()));
        assertNotNull(nodes.findNode(c.getNodeId()));
        assertNotNull(nodes.findNode(d.getNodeId()));
        assertNotNull(nodes.findNode(e.getNodeId()));
        assertNotNull(nodes.findNode(f.getNodeId()));
        assertNotNull(nodes.findNode(unrelated.getNodeId()));

        List<WalkablePath> remaining = paths.getPaths("floor001");
        assertEquals(2, remaining.size());
        assertTrue(containsPath(remaining, Arrays.asList(c.getNodeId(), "AUTO_003", d.getNodeId()), mainPath.getPath().getPathId()));
        assertTrue(containsPath(remaining, Arrays.asList(e.getNodeId(), f.getNodeId()), unrelatedPath.getPath().getPathId()));
        assertEquals(3, count("TB_EDGE", null));
    }

    @Test
    public void branchingJunctionReconstructsAndDeletesOnlySelectedBranch() {
        Node junction = manual("Junction", 100);
        Node branchA = manual("Branch A", 0);
        Node branchB = manual("Branch B", 200);
        Node branchC = manual("Branch C", 300);
        Node unrelatedStart = manual("Unrelated start", 400);
        Node unrelatedEnd = manual("Unrelated end", 500);
        WalkPathRepository.SaveResult unrelated = paths.saveConnection("floor001",
                Arrays.asList(unrelatedStart, unrelatedEnd));

        insertBranchEdge("edge_branch_001", "CONN_BRANCH", junction.getNodeId(), branchA.getNodeId());
        insertBranchEdge("edge_branch_002", "CONN_BRANCH", junction.getNodeId(), branchB.getNodeId());
        insertBranchEdge("edge_branch_003", "CONN_BRANCH", junction.getNodeId(), branchC.getNodeId());

        List<WalkablePath> reconstructed = paths.getPaths("floor001");
        assertEquals(4, reconstructed.size());
        assertTrue(containsBranch(reconstructed, junction.getNodeId(), branchA.getNodeId()));
        assertTrue(containsBranch(reconstructed, junction.getNodeId(), branchB.getNodeId()));
        assertTrue(containsBranch(reconstructed, junction.getNodeId(), branchC.getNodeId()));

        assertTrue(paths.removeConnection("floor001", junction.getNodeId(), branchA.getNodeId()));

        assertEquals(3, count("TB_EDGE", null));
        assertEquals(1, countConnection(unrelated.getPath().getPathId()));
        assertNotNull(nodes.findNode(branchA.getNodeId()));
        assertNotNull(nodes.findNode(branchB.getNodeId()));
        assertNotNull(nodes.findNode(branchC.getNodeId()));
        assertNotNull(nodes.findNode(unrelatedStart.getNodeId()));
        assertNotNull(nodes.findNode(unrelatedEnd.getNodeId()));

        List<WalkablePath> remaining = paths.getPaths("floor001");
        assertEquals(2, remaining.size());
        assertTrue(remaining.stream().anyMatch(path -> path.getNodeIds().containsAll(
                Arrays.asList(branchB.getNodeId(), junction.getNodeId(), branchC.getNodeId()))));
        assertTrue(remaining.stream().anyMatch(path -> path.getPathId().equals(unrelated.getPath().getPathId())));
        assertEquals(2, countConnection("CONN_BRANCH"));
    }

    private void insertBranchEdge(String edgeId, String connectionId, String start, String end) {
        ContentValues values = new ContentValues();
        values.put("EDGE_ID", edgeId);
        values.put("CONNECTION_ID", connectionId);
        values.put("EDGE_WEIGHT", 1.0);
        values.put("FK_EDGE_START", start);
        values.put("FK_EDGE_END", end);
        helper.getWritableDatabase().insertOrThrow("TB_EDGE", null, values);
    }

    private boolean containsBranch(List<WalkablePath> paths, String junction, String endpoint) {
        for (WalkablePath path : paths) {
            if ("CONN_BRANCH".equals(path.getPathId())
                    && path.getNodeIds().size() == 2
                    && path.getNodeIds().contains(junction)
                    && path.getNodeIds().contains(endpoint)) return true;
        }
        return false;
    }

    @Test
    public void deletingMiddleNodeSplitsSurvivingComponentsIntoDistinctConnectionIds() {
        Node a = manual("A", 0);
        Node b = manual("B", 100);
        Node c = manual("C", 200);
        Node d = manual("D", 300);
        Node e = manual("E", 400);
        WalkPathRepository.SaveResult original = paths.saveConnection("floor001", Arrays.asList(a, b, c, d, e));

        assertTrue(paths.deleteNodeAndConnectedPaths("floor001", c.getNodeId()));
        List<WalkablePath> remaining = paths.getPaths("floor001");
        assertEquals(2, remaining.size());
        assertNotEquals(remaining.get(0).getPathId(), remaining.get(1).getPathId());
        assertTrue(remaining.stream().allMatch(path -> path.getPathId().startsWith("CONN_")));
        assertTrue(countConnection(original.getPath().getPathId()) > 0);
        assertTrue(count("TB_EDGE", null) == 2);
        assertNotNull(nodes.findNode(a.getNodeId()));
        assertNotNull(nodes.findNode(e.getNodeId()));
    }

    @Test
    public void removingOneSegmentPreservesBothSidesAndRegroupsThem() {
        Node a = manual("A", 0);
        Node b = manual("B", 100);
        Node c = manual("C", 200);
        Node d = manual("D", 300);
        WalkPathRepository.SaveResult original = paths.saveConnection("floor001", Arrays.asList(a, b, c, d));

        assertTrue(paths.removeConnection("floor001", b.getNodeId(), c.getNodeId()));
        List<WalkablePath> remaining = paths.getPaths("floor001");
        assertEquals(2, remaining.size());
        assertNotEquals(remaining.get(0).getPathId(), remaining.get(1).getPathId());
        assertTrue(remaining.stream().anyMatch(path -> path.getNodeIds().equals(Arrays.asList(a.getNodeId(), b.getNodeId()))));
        assertTrue(remaining.stream().anyMatch(path -> path.getNodeIds().equals(Arrays.asList(c.getNodeId(), d.getNodeId()))));
        assertEquals(1, countConnection(original.getPath().getPathId()));
        assertEquals(2, count("TB_EDGE", null));
    }

    @Test
    public void failedManualNodeDeleteRollsBackEdgesAndNode() {
        Node a = manual("A", 0);
        Room room = rooms.createRoom("floor001", "B", null, coordinate(100, 0));
        Node b = nodes.findNode(room.getNodeId());
        Node c = manual("C", 200);
        WalkPathRepository.SaveResult path = paths.saveConnection("floor001", Arrays.asList(a, b, c));

        ContentValues pedestrian = new ContentValues();
        pedestrian.put("PED_ID", "ped002");
        pedestrian.put("PED_NAME", "Test pedestrian");
        pedestrian.put("PED_GENDER", "unspecified");
        helper.getWritableDatabase().insertOrThrow("TB_PEDESTRIAN", null, pedestrian);
        ContentValues track = new ContentValues();
        track.put("TRACK_ID", "track002");
        track.put("TRACK_START_TIMESTAMP", "2026-01-01T00:00:00Z");
        track.put("TRACK_END_TIMESTAMP", "2026-01-01T00:01:00Z");
        track.put("TRACK_TIMESTAMP", "2026-01-01T00:01:01Z");
        track.put("FK_PED_ID", "ped002");
        track.put("FK_TRACK_ROOM_ID", room.getRoomId());
        track.put("FK_CURR_FLOOR_ID", "floor001");
        track.put("FK_START_NODE_ID", b.getNodeId());
        helper.getWritableDatabase().insertOrThrow("TB_TRACK", null, track);

        try {
            paths.deleteNodeAndConnectedPaths("floor001", b.getNodeId());
            fail("Expected the track foreign key to reject manual-node deletion");
        } catch (RuntimeException expected) {
            // Node, edge removals, and any regrouping must all roll back.
        }
        assertNotNull(nodes.findNode(b.getNodeId()));
        assertNotNull(rooms.findRoom(room.getRoomId()));
        assertEquals(2, count("TB_EDGE", null));
        assertEquals(2, countConnection(path.getPath().getPathId()));
        assertEquals(1, paths.getPaths("floor001").size());
    }

    private void openRepositories() {
        helper = new DatabaseHelper(context, TEST_DATABASE);
        nodes = new NodeRepository(helper);
        paths = new WalkPathRepository(helper, nodes);
        rooms = new RoomRepository(helper, nodes, paths);
        helper.getWritableDatabase();
    }

    private void addSecondFloor() {
        ContentValues values = new ContentValues();
        values.put("FLOOR_ID", "floor002");
        values.put("FLOOR_NUMBER", 3);
        values.put("FLOOR_MAP_IMAGE", "floor_plan_redraw");
        values.putNull("FLOOR_PIN");
        values.put("FLOOR_MAP_WIDTH_PX", 6069);
        values.put("FLOOR_MAP_HEIGHT_PX", 4233);
        values.put("FLOOR_METRES_PER_PIXEL", 0.054834);
        values.put("FK_BUILD_ID", "build001");
        values.put("FK_ADMIN_ID", "adm001");
        helper.getWritableDatabase().insertOrThrow("TB_FLOOR", null, values);
    }

    private Node manual(String name, double x) {
        return nodes.createNode("floor001", name, coordinate(x, 0), "INTERSECTION", false);
    }

    private Node preview(String id, double x) {
        return new Node("__AUTO_PREVIEW_" + id + "__", "preview", coordinate(x, 0),
                "INTERSECTION", "floor001", true);
    }

    private MapCoordinate coordinate(double x, double y) { return new MapCoordinate(x, y); }

    private List<String> ids(List<Node> nodes) {
        java.util.ArrayList<String> result = new java.util.ArrayList<>();
        for (Node node : nodes) result.add(node.getNodeId());
        return result;
    }

    private boolean containsPath(List<WalkablePath> paths, List<String> ids, String connectionId) {
        for (WalkablePath path : paths) {
            if (connectionId.equals(path.getPathId()) && ids.equals(path.getNodeIds())) return true;
        }
        return false;
    }

    private int count(String table, String where) {
        String sql = "SELECT COUNT(*) FROM " + table + (where == null ? "" : " WHERE " + where);
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(sql, null)) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }

    private int countAutoNodes() {
        return count("TB_NODE", "IS_AUTO_GENERATED = 1");
    }

    private int countConnection(String connectionId) {
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM TB_EDGE WHERE CONNECTION_ID = ?", new String[]{connectionId})) {
            cursor.moveToFirst();
            return cursor.getInt(0);
        }
    }
}
