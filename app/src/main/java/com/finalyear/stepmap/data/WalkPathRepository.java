package com.finalyear.stepmap.data;

import com.finalyear.stepmap.model.WalkablePath;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WalkPathRepository {

    private final Map<String, List<WalkablePath>> pathsByFloor = new HashMap<>();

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

    // Remove neighboring connected path once node is deleted
    public void removePathsContainingNode(String floorKey, String nodeId) {

        List<WalkablePath> paths = pathsByFloor.get(floorKey);

        if (paths == null) {
            return;
        }

        List<WalkablePath> updatedPaths = new ArrayList<>();

        for (WalkablePath path : paths) {

            List<String> nodeIds = path.getNodeIds();

            // Keep paths that don't contain the deleted node.
            if (!nodeIds.contains(nodeId)) {
                updatedPaths.add(path);
                continue;
            }

            // Split the path around the deleted node.
            List<String> segment = new ArrayList<>();

            for (String id : nodeIds) {

                if (id.equals(nodeId)) {

                    // Save the segment before the deleted node.
                    if (segment.size() >= 2) {
                        updatedPaths.add(new WalkablePath(
                                generatePathId(updatedPaths),
                                floorKey,
                                segment
                        ));
                    }

                    // Start a new independent segment.
                    segment = new ArrayList<>();

                } else {
                    segment.add(id);
                }
            }

            // Save the segment after the deleted node.
            if (segment.size() >= 2) {
                updatedPaths.add(new WalkablePath(
                        generatePathId(updatedPaths),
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

    private String generatePathId(List<WalkablePath> paths) {

        int number = 1;

        while (true) {

            String candidate = String.format(
                    java.util.Locale.US,
                    "PATH_%03d",
                    number
            );

            boolean exists = false;

            for (WalkablePath path : paths) {
                if (path.getPathId().equals(candidate)) {
                    exists = true;
                    break;
                }
            }

            if (!exists) {
                return candidate;
            }

            number++;
        }
    }

}
