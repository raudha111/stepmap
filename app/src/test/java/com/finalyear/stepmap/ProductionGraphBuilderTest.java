package com.finalyear.stepmap;

import com.finalyear.stepmap.algorithm.ProductionFloorGraph;
import com.finalyear.stepmap.algorithm.ProductionGraphBuilder;
import com.finalyear.stepmap.model.Edge;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ProductionGraphBuilderTest {
    private final ProductionGraphBuilder builder = new ProductionGraphBuilder();

    @Test
    public void retainsManualAndAutoNodesAndUsesStoredWeightsBidirectionally() {
        Node a = node("A", "floor001", false, 0);
        Node auto = node("AUTO_001", "floor001", true, 40);
        Node b = node("B", "floor001", false, 100);
        ProductionFloorGraph graph = builder.build("floor001", Arrays.asList(a, auto, b), Arrays.asList(
                edge("edge001", "A", "AUTO_001", 1.25),
                edge("edge002", "AUTO_001", "B", 2.5)));

        ProductionFloorGraph.Route forward = graph.findRoute("A", "B");
        assertTrue(forward.isReachable());
        assertEquals(Arrays.asList("A", "AUTO_001", "B"), ids(forward));
        assertEquals(3.75, forward.getDistanceMetres(), 0.0001);
        assertEquals(Arrays.asList("B", "AUTO_001", "A"), ids(graph.findRoute("B", "A")));
        assertEquals(3, graph.getNodes().size());
    }

    @Test
    public void sharedIntersectionAndDisconnectedComponentAreHandled() {
        ProductionFloorGraph graph = builder.build("floor001", Arrays.asList(
                node("A", "floor001", false, 0), node("J", "floor001", false, 1),
                node("B", "floor001", false, 2), node("C", "floor001", false, 3),
                node("ISOLATED", "floor001", false, 4)), Arrays.asList(
                edge("e1", "A", "J", 2), edge("e2", "J", "B", 3), edge("e3", "J", "C", 4)));
        assertEquals(Arrays.asList("A", "J", "C"), ids(graph.findRoute("A", "C")));
        assertFalse(graph.findRoute("A", "ISOLATED").isReachable());
        assertFalse(graph.findRoute("MISSING", "C").isReachable());
    }

    @Test
    public void rejectsEdgesWhoseEndpointsAreOutsideFloorGraph() {
        try {
            builder.build("floor001", Collections.singletonList(node("A", "floor001", false, 0)),
                    Collections.singletonList(edge("bad", "A", "OTHER_FLOOR_NODE", 1)));
            fail("Expected invalid edge endpoint to be rejected");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("outside the selected floor graph"));
        }
    }

    @Test
    public void nearestLookupSelectsManualAndAutoNodesInOriginalImageCoordinates() {
        ProductionFloorGraph graph = builder.build("floor001", Arrays.asList(
                node("NODE_001", "floor001", false, 100),
                node("AUTO_001", "floor001", true, 1000)), Collections.emptyList());

        assertEquals("NODE_001", graph.findNearestNode(new MapCoordinate(110, 4)).getNodeId());
        assertEquals("AUTO_001", graph.findNearestNode(new MapCoordinate(990, 4)).getNodeId());
        assertEquals("AUTO_001", graph.findNearestNode(new MapCoordinate(950, 0)).getNodeId());
    }

    @Test
    public void nearestLookupIncludesIsolatedNodesAndTheirRoutesCanBeUnreachable() {
        Node isolated = node("ISOLATED", "floor001", false, 10);
        Node connected = node("CONNECTED", "floor001", false, 100);
        Node destination = node("DEST", "floor001", false, 200);
        ProductionFloorGraph graph = builder.build("floor001", Arrays.asList(isolated, connected, destination),
                Collections.singletonList(edge("e1", "CONNECTED", "DEST", 1)));

        assertEquals("ISOLATED", graph.findNearestNode(new MapCoordinate(11, 0)).getNodeId());
        assertFalse(graph.findRoute("ISOLATED", "DEST").isReachable());
    }

    @Test
    public void nearestLookupBreaksEqualDistanceTiesByLexicographicNodeId() {
        ProductionFloorGraph graph = builder.build("floor001", Arrays.asList(
                node("NODE_020", "floor001", false, 0),
                node("NODE_010", "floor001", false, 2)), Collections.emptyList());

        assertEquals("NODE_010", graph.findNearestNode(new MapCoordinate(1, 0)).getNodeId());
    }

    @Test
    public void nearestLookupHandlesEmptyAndInvalidCoordinates() {
        ProductionFloorGraph empty = builder.build("floor001", Collections.emptyList(), Collections.emptyList());
        assertEquals(null, empty.findNearestNode(new MapCoordinate(1, 1)));

        ProductionFloorGraph graph = builder.build("floor001",
                Collections.singletonList(node("A", "floor001", false, 0)), Collections.emptyList());
        assertEquals(null, graph.findNearestNode(null));
        assertEquals(null, graph.findNearestNode(new MapCoordinate(Double.NaN, 0)));
        assertEquals("A", graph.findNearestNode(new MapCoordinate(1_000_000, 0)).getNodeId());
    }

    @Test
    public void unconnectedDestinationIsUnreachableEvenWhenStartIsThatNode() {
        ProductionFloorGraph unconnected = builder.build("floor001",
                Collections.singletonList(node("ROOM", "floor001", false, 0)), Collections.emptyList());
        assertFalse(unconnected.findRoute("ROOM", "ROOM").isReachable());

        ProductionFloorGraph connected = builder.build("floor001", Arrays.asList(
                node("ROOM", "floor001", false, 0), node("A", "floor001", false, 1)),
                Collections.singletonList(edge("e1", "ROOM", "A", 2)));
        ProductionFloorGraph.Route zeroLength = connected.findRoute("ROOM", "ROOM");
        assertTrue(zeroLength.isReachable());
        assertEquals(Collections.singletonList("ROOM"), ids(zeroLength));
        assertEquals(0, zeroLength.getDistanceMetres(), 0.0001);
    }

    private Node node(String id, String floorId, boolean auto, double x) {
        return new Node(id, id, new MapCoordinate(x, 0), "INTERSECTION", floorId, auto);
    }

    private Edge edge(String id, String start, String end, double weight) {
        return new Edge(id, "CONN_001", weight, start, end);
    }

    private java.util.List<String> ids(ProductionFloorGraph.Route route) {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (Node node : route.getNodes()) ids.add(node.getNodeId());
        return ids;
    }
}
