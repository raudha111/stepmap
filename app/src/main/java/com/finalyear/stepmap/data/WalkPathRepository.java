
package com.finalyear.stepmap.data;

import com.finalyear.stepmap.model.WalkablePath;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class WalkPathRepository {

    private final Map<String, List<WalkablePath>> pathsByFloor =
            new HashMap<>();

    public List<WalkablePath> getPaths(String floorKey) {
        List<WalkablePath> paths = pathsByFloor.get(floorKey);

        if (paths == null) {
            return new ArrayList<>();
        }

        return new ArrayList<>(paths);
    }

    public void addPath(String floorKey, WalkablePath path) {
        pathsByFloor
                .computeIfAbsent(floorKey, key -> new ArrayList<>())
                .add(path);
    }

    public void removePath(String floorKey, String pathId) {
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
        List<WalkablePath> paths = pathsByFloor.get(floorKey);

        return paths != null && !paths.isEmpty();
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

            List<Integer> matchingConnections = new ArrayList<>();

            for (int i = 0; i < nodeIds.size() - 1; i++) {

                String current = nodeIds.get(i);
                String next = nodeIds.get(i + 1);

                boolean matches =
                        (current.equals(firstNodeId)
                                && next.equals(secondNodeId))
                                ||
                                (current.equals(secondNodeId)
                                        && next.equals(firstNodeId));

                if (matches) {
                    matchingConnections.add(i);
                }
            }

            if (matchingConnections.isEmpty()) {
                updatedPaths.add(path);
                continue;
            }

            connectionFound = true;

            List<List<String>> segments = new ArrayList<>();
            List<String> currentSegment = new ArrayList<>();

            for (int i = 0; i < nodeIds.size(); i++) {

                currentSegment.add(nodeIds.get(i));

                if (matchingConnections.contains(i)) {

                    if (currentSegment.size() >= 2) {
                        segments.add(currentSegment);
                    }

                    currentSegment = new ArrayList<>();
                }
            }

            if (currentSegment.size() >= 2) {
                segments.add(currentSegment);
            }

            // Preserve the original ID for the first valid segment.
            boolean originalIdUsed = false;

            for (List<String> segment : segments) {

                String pathId;

                if (!originalIdUsed) {
                    pathId = path.getPathId();
                    originalIdUsed = true;
                } else {
                    pathId = generateUniquePathId(usedPathIds);
                    usedPathIds.add(pathId);
                }

                updatedPaths.add(new WalkablePath(
                        pathId,
                        floorKey,
                        segment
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

    // Remove paths affected by deletion of a manually authored node.
    public void removePathsContainingNode(String floorKey, String nodeId) {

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

            List<String> segment = new ArrayList<>();
            boolean originalIdUsed = false;

            for (String id : nodeIds) {

                if (id.equals(nodeId)) {

                    if (segment.size() >= 2) {

                        String pathId;

                        if (!originalIdUsed) {
                            pathId = path.getPathId();
                            originalIdUsed = true;
                        } else {
                            pathId = generateUniquePathId(usedPathIds);
                            usedPathIds.add(pathId);
                        }

                        updatedPaths.add(new WalkablePath(
                                pathId,
                                floorKey,
                                segment
                        ));
                    }

                    segment = new ArrayList<>();

                } else {
                    segment.add(id);
                }
            }

            if (segment.size() >= 2) {

                String pathId;

                if (!originalIdUsed) {
                    pathId = path.getPathId();
                } else {
                    pathId = generateUniquePathId(usedPathIds);
                    usedPathIds.add(pathId);
                }

                updatedPaths.add(new WalkablePath(
                        pathId,
                        floorKey,
                        segment
                ));
            }
        }

        if (updatedPaths.isEmpty()) {
            pathsByFloor.remove(floorKey);
        } else {
            pathsByFloor.put(floorKey, updatedPaths);
        }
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
