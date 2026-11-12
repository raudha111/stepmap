package com.finalyear.stepmap;

import org.junit.Test;
import static org.junit.Assert.*;

import com.finalyear.stepmap.algorithm.Dijkstra;

import java.util.List;

public class DijkstraTest {

    @Test
    public void testDirectRoute() {

        Dijkstra dijkstra = new Dijkstra();

        dijkstra.addEdge("E1", "A", "B", 5);
        dijkstra.addEdge("E2", "B", "C", 5);
        dijkstra.addEdge("E3", "A", "C", 3);

        List<String> path = dijkstra.findShortestPath("A", "C");

        assertEquals(
                List.of("A", "C"),
                path
        );

        assertEquals(
                3.0,
                dijkstra.getPathDistance(path),
                0.001
        );
    }
}
