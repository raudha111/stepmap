package com.finalyear.stepmap;

import com.finalyear.stepmap.algorithm.Dijkstra;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.WalkablePath;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class GraphBuilderTest {

    // To see if it find the shortest path
    @Test
    public void testGraphBuilderShortestPath() {

        String floorKey = "TEST_FLOOR";

        NodeRepository nodeRepository = new NodeRepository();
        WalkPathRepository walkPathRepository = new WalkPathRepository();

        // Create dummy nodes.
        nodeRepository.addNode(floorKey, new Node(
                "A", "Node A",
                new MapCoordinate(0, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "B", "Node B",
                new MapCoordinate(4, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "C", "Node C",
                new MapCoordinate(4, 3),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "D", "Node D",
                new MapCoordinate(0, 2),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "E", "Node E",
                new MapCoordinate(2, 2),
                "INTERSECTION", floorKey
        ));

        // Create dummy saved paths.
        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_001", floorKey,
                Arrays.asList("A", "B", "C")
        ));

        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_002", floorKey,
                Arrays.asList("A", "D", "E", "C")
        ));

        // Build graph from repositories.
        Dijkstra dijkstra = GraphBuilder.buildGraph(
                floorKey,
                nodeRepository,
                walkPathRepository
        );

        // Find shortest route.
        List<String> result = dijkstra.findShortestPath("A", "C");

        // Expected route:
        // A -> D -> E -> C
        assertEquals(
                Arrays.asList("A", "D", "E", "C"),
                result
        );

        // Expected distance:
        // A-D = 2
        // D-E = 2
        // E-C = sqrt(13)
        double expectedDistance = 4 + Math.sqrt(5);

        assertEquals(
                expectedDistance,
                dijkstra.getPathDistance(result),
                0.001
        );
    }

    // Test to see will it return empty if it has no saved paths.
    @Test
    public void testGraphBuilderWithoutSavedPaths() {

        String floorKey = "TEST_FLOOR";

        NodeRepository nodeRepository = new NodeRepository();
        WalkPathRepository walkPathRepository = new WalkPathRepository();

        // Create two nodes without connecting them.
        nodeRepository.addNode(floorKey, new Node(
                "A", "Node A",
                new MapCoordinate(0, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "B", "Node B",
                new MapCoordinate(5, 0),
                "INTERSECTION", floorKey
        ));

        // Build graph without any saved paths.
        Dijkstra dijkstra = GraphBuilder.buildGraph(
                floorKey,
                nodeRepository,
                walkPathRepository
        );

        // An existing node should still be reachable from itself.
        assertEquals(
                Arrays.asList("A"),
                dijkstra.findShortestPath("A", "A")
        );

        // Two unconnected nodes should have no route between them.
        assertTrue(
                dijkstra.findShortestPath("A", "B").isEmpty()
        );
    }

    // To see will it return empty if there's deleted / invalid node in the path
    @Test
    public void testGraphBuilderWithMissingNode() {

        String floorKey = "TEST_FLOOR";

        NodeRepository nodeRepository = new NodeRepository();
        WalkPathRepository walkPathRepository = new WalkPathRepository();

        // Create only nodes A and C.
        nodeRepository.addNode(floorKey, new Node(
                "A", "Node A",
                new MapCoordinate(0, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "C", "Node C",
                new MapCoordinate(4, 0),
                "INTERSECTION", floorKey
        ));

        // Save a path containing a missing node B.
        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_001", floorKey,
                Arrays.asList("A", "B", "C")
        ));

        // Build graph.
        Dijkstra dijkstra = GraphBuilder.buildGraph(
                floorKey,
                nodeRepository,
                walkPathRepository
        );

        // A and C should not be connected.
        assertTrue(
                dijkstra.findShortestPath("A", "C").isEmpty()
        );
    }

    // To see if it will return empty if the path only have one node (means, if human error, no destination)
    @Test
    public void testGraphBuilderWithSingleNodePath() {

        String floorKey = "TEST_FLOOR";

        NodeRepository nodeRepository = new NodeRepository();
        WalkPathRepository walkPathRepository = new WalkPathRepository();

        nodeRepository.addNode(floorKey, new Node(
                "A", "Node A",
                new MapCoordinate(0, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "B", "Node B",
                new MapCoordinate(5, 0),
                "INTERSECTION", floorKey
        ));

        // Save a path containing only one node.
        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_001", floorKey,
                Arrays.asList("A")
        ));

        Dijkstra dijkstra = GraphBuilder.buildGraph(
                floorKey,
                nodeRepository,
                walkPathRepository
        );

        // A should exist, but A and B should remain disconnected.
        assertEquals(
                Arrays.asList("A"),
                dijkstra.findShortestPath("A", "A")
        );

        assertTrue(
                dijkstra.findShortestPath("A", "B").isEmpty()
        );
    }

    // Test Bidirectional connection to see if it work two ways
    @Test
    public void testGraphBuilderBidirectionalPath() {

        String floorKey = "TEST_FLOOR";

        NodeRepository nodeRepository = new NodeRepository();
        WalkPathRepository walkPathRepository = new WalkPathRepository();

        nodeRepository.addNode(floorKey, new Node(
                "A", "Node A",
                new MapCoordinate(0, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "B", "Node B",
                new MapCoordinate(5, 0),
                "INTERSECTION", floorKey
        ));

        // Save a path from A to B.
        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_001", floorKey,
                Arrays.asList("A", "B")
        ));

        Dijkstra dijkstra = GraphBuilder.buildGraph(
                floorKey,
                nodeRepository,
                walkPathRepository
        );

        // Test forward direction.
        assertEquals(
                Arrays.asList("A", "B"),
                dijkstra.findShortestPath("A", "B")
        );

        // Test reverse direction.
        assertEquals(
                Arrays.asList("B", "A"),
                dijkstra.findShortestPath("B", "A")
        );
    }

    // Test whether separate paths remain disconnected. Return empty if success
    @Test
    public void testGraphBuilderWithDisconnectedPaths() {

        String floorKey = "TEST_FLOOR";

        NodeRepository nodeRepository = new NodeRepository();
        WalkPathRepository walkPathRepository = new WalkPathRepository();

        // Create nodes for two separate corridors.
        nodeRepository.addNode(floorKey, new Node(
                "A", "Node A",
                new MapCoordinate(0, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "B", "Node B",
                new MapCoordinate(2, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "C", "Node C",
                new MapCoordinate(4, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "D", "Node D",
                new MapCoordinate(0, 5),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "E", "Node E",
                new MapCoordinate(2, 5),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "F", "Node F",
                new MapCoordinate(4, 5),
                "INTERSECTION", floorKey
        ));

        // Corridor 1: A - B - C
        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_001", floorKey,
                Arrays.asList("A", "B", "C")
        ));

        // Corridor 2: D - E - F
        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_002", floorKey,
                Arrays.asList("D", "E", "F")
        ));

        // Build graph.
        Dijkstra dijkstra = GraphBuilder.buildGraph(
                floorKey,
                nodeRepository,
                walkPathRepository
        );

        // Test routes within Corridor 1.
        assertEquals(
                Arrays.asList("A", "B", "C"),
                dijkstra.findShortestPath("A", "C")
        );

        // Test routes within Corridor 2.
        assertEquals(
                Arrays.asList("D", "E", "F"),
                dijkstra.findShortestPath("D", "F")
        );

        // Test that separate corridors have no connecting route.
        assertTrue(
                dijkstra.findShortestPath("A", "F").isEmpty()
        );
    }

    // Test multiple saved paths sharing a common node.
    @Test
    public void testGraphBuilderWithSharedNode() {

        String floorKey = "TEST_FLOOR";

        NodeRepository nodeRepository = new NodeRepository();
        WalkPathRepository walkPathRepository = new WalkPathRepository();

        // Create dummy nodes.
        nodeRepository.addNode(floorKey, new Node(
                "A", "Node A",
                new MapCoordinate(0, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "B", "Node B",
                new MapCoordinate(0, 3),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "C", "Node C",
                new MapCoordinate(4, 0),
                "INTERSECTION", floorKey
        ));

        nodeRepository.addNode(floorKey, new Node(
                "D", "Node D",
                new MapCoordinate(8, 0),
                "INTERSECTION", floorKey
        ));

        // First saved path: A -> B
        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_001", floorKey,
                Arrays.asList("A", "B")
        ));

        // Second saved path: A -> C -> D
        walkPathRepository.addPath(floorKey, new WalkablePath(
                "PATH_002", floorKey,
                Arrays.asList("A", "C", "D")
        ));

        // Build graph.
        Dijkstra dijkstra = GraphBuilder.buildGraph(
                floorKey,
                nodeRepository,
                walkPathRepository
        );

        // Test first path.
        assertEquals(
                Arrays.asList("A", "B"),
                dijkstra.findShortestPath("A", "B")
        );

        // Test second path.
        assertEquals(
                Arrays.asList("A", "C", "D"),
                dijkstra.findShortestPath("A", "D")
        );

        // Test combined route through the shared node.
        assertEquals(
                Arrays.asList("B", "A", "C", "D"),
                dijkstra.findShortestPath("B", "D")
        );
    }
}
