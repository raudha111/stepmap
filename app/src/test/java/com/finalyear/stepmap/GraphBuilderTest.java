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
}
