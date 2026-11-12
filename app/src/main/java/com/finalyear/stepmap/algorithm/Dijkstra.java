
package com.finalyear.stepmap.algorithm;

import com.finalyear.stepmap.model.Edge;

import java.util.*;

public class Dijkstra {

    private final Map<String, List<Edge>> graph = new HashMap<>();

    // Add a node to the graph
    public void addNode(String nodeId) {
        graph.putIfAbsent(nodeId, new ArrayList<>());
    }

    // Add an undirected connection between two nodes
    public void addEdge(String edgeId, String start, String end, double weight) {

        addNode(start);
        addNode(end);

        // Forward connection
        graph.get(start).add(
                new Edge(edgeId, weight, start, end)
        );

        // Reverse connection
        graph.get(end).add(
                new Edge(edgeId, weight, end, start)
        );
    }

    // Find the shortest path
    public List<String> findShortestPath(String start, String destination) {

        if (!graph.containsKey(start) || !graph.containsKey(destination)) {
            return Collections.emptyList();
        }

        Map<String, Double> distances = new HashMap<>();
        Map<String, String> previousNodes = new HashMap<>();

        PriorityQueue<String> queue = new PriorityQueue<>(
                Comparator.comparingDouble(distances::get)
        );

        // Initialise all distances
        for (String node : graph.keySet()) {
            distances.put(node, Double.POSITIVE_INFINITY);
        }

        distances.put(start, 0.0);
        queue.add(start);

        while (!queue.isEmpty()) {

            String current = queue.poll();

            // Destination reached
            if (current.equals(destination)) {
                break;
            }

            for (Edge edge : graph.get(current)) {

                String neighbour = edge.getEdgeEnd();

                double newDistance =
                        distances.get(current) + edge.getEdgeWeight();

                if (newDistance < distances.get(neighbour)) {

                    distances.put(neighbour, newDistance);
                    previousNodes.put(neighbour, current);

                    // Add updated node to queue
                    queue.remove(neighbour);
                    queue.add(neighbour);
                }
            }
        }

        // No route found
        if (distances.get(destination) == Double.POSITIVE_INFINITY) {
            return Collections.emptyList();
        }

        // Reconstruct the path
        List<String> path = new ArrayList<>();

        String current = destination;

        while (current != null) {
            path.add(current);
            current = previousNodes.get(current);
        }

        Collections.reverse(path);

        return path;
    }

    // Get the total distance of the shortest route
    public double getPathDistance(List<String> path) {

        double totalDistance = 0;

        for (int i = 0; i < path.size() - 1; i++) {

            String current = path.get(i);
            String next = path.get(i + 1);

            for (Edge edge : graph.get(current)) {

                if (edge.getEdgeEnd().equals(next)) {
                    totalDistance += edge.getEdgeWeight();
                    break;
                }
            }
        }

        return totalDistance;
    }
}
