
package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.TextView;

import com.finalyear.stepmap.FloorPlanView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.WalkablePath;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class WalkPathAuthoringScreen {

    private final Activity activity;
    private final AppState state;
    private final NodeRepository nodeRepository;
    private final WalkPathRepository walkPathRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    private FloorPlanView floorPlanView;

    private TextView selectedPathCount;
    private TextView selectedPathPreview;
    private TextView savedPathCount;

    private MaterialButton undoButton;
    private MaterialButton clearButton;
    private MaterialButton saveButton;

    private List<Node> existingNodes = new ArrayList<>();
    private final List<Node> selectedPathNodes = new ArrayList<>();

    private String currentFloorKey;

    public WalkPathAuthoringScreen(
            Activity activity,
            AppState state,
            NodeRepository nodeRepository,
            WalkPathRepository walkPathRepository,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.state = state;
        this.nodeRepository = nodeRepository;
        this.walkPathRepository = walkPathRepository;
        this.dialogs = dialogs;
        this.host = host;
    }

    public void bind() {

        floorPlanView = activity.findViewById(R.id.walkpath_floor_plan);

        selectedPathCount = activity.findViewById(R.id.selected_path_count);
        selectedPathPreview = activity.findViewById(R.id.selected_path_preview);
        savedPathCount = activity.findViewById(R.id.saved_path_count);

        undoButton = activity.findViewById(R.id.undo_path_button);
        clearButton = activity.findViewById(R.id.clear_path_button);
        saveButton = activity.findViewById(R.id.save_path_button);

        TextView floorContext = activity.findViewById(R.id.authoring_floor_context);

        activity.findViewById(R.id.back_button).setOnClickListener(v -> {
            floorPlanView.setPathNodes(null);
            host.navigateBack();
        });

        Building building = state.getSelectedBuilding();

        if (building == null) {
            disableAuthoring();
            dialogs.showError("Floor unavailable", "No building is currently selected.");
            return;
        }

        floorContext.setText(
                building.getBuildName() + " - Floor " + state.getSelectedFloor()
        );

        currentFloorKey = getCurrentFloorKey();

        if (!isSupportedFloor(building)) {
            disableAuthoring();
            dialogs.showError(
                    "Floor unavailable",
                    "Path authoring is currently available only for FSKM CS1 Floor 2."
            );
            return;
        }

        existingNodes = nodeRepository.getNodes(currentFloorKey);

        if (existingNodes.size() < 2) {
            disableAuthoring();
            dialogs.showError(
                    "Not enough nodes",
                    "Place at least two nodes in Step 1 before defining a walking path."
            );
            return;
        }

        selectedPathNodes.clear();

        floorPlanView.setNodes(existingNodes);
        floorPlanView.setPathNodes(selectedPathNodes);
        floorPlanView.setNodePlacementEnabled(false);

        floorPlanView.setOnNodeSelectedListener(this::selectNode);
        refreshPath();

        List<List<Node>> savedPathSegments = new ArrayList<>();

        List<WalkablePath> savedPaths =
                walkPathRepository.getPaths(currentFloorKey);

        for (WalkablePath savedPath : savedPaths) {

            List<Node> segment = new ArrayList<>();

            for (String nodeId : savedPath.getNodeIds()) {

                for (Node node : existingNodes) {

                    if (node.getNodeId().equals(nodeId)) {
                        segment.add(node);
                        break;
                    }
                }
            }

            if (segment.size() >= 2) {
                savedPathSegments.add(segment);
            }
        }

        floorPlanView.setSavedPathSegments(savedPathSegments);

        undoButton.setOnClickListener(v -> undoLastNode());
        clearButton.setOnClickListener(v -> clearPath());
        saveButton.setOnClickListener(v -> savePath());

        updatePathPreview();
        updateSavedPathCount();
    }

    private void selectNode(Node node) {

        if (node == null) return;

        // Prevent selecting the same node more than once.
        for (Node selected : selectedPathNodes) {
            if (selected.getNodeId().equals(node.getNodeId())) {
                return;
            }
        }

        selectedPathNodes.add(node);

        refreshPath();
        updatePathPreview();
    }

    private void updatePathPreview() {

        int count = selectedPathNodes.size();

        selectedPathCount.setText("Selected nodes: " + count);

        if (count == 0) {
            selectedPathPreview.setText("Tap a saved node to begin defining the path.");
        } else {
            StringBuilder preview = new StringBuilder();

            for (int i = 0; i < count; i++) {

                if (i > 0) {
                    preview.append(" → ");
                }

                preview.append(selectedPathNodes.get(i).getName());
            }

            selectedPathPreview.setText(preview.toString());
        }

        undoButton.setEnabled(count > 0);
        clearButton.setEnabled(count > 0);
        saveButton.setEnabled(count >= 2);
    }

    private void undoLastNode() {

        if (selectedPathNodes.isEmpty()) return;

        selectedPathNodes.remove(selectedPathNodes.size() - 1);

        refreshPath();
        updatePathPreview();
    }

    private void clearPath() {

        selectedPathNodes.clear();

        refreshPath();
        updatePathPreview();
    }

    private void savePath() {

        if (selectedPathNodes.size() < 2) {
            dialogs.showError(
                    "Incomplete path",
                    "Select at least two nodes before saving."
            );
            return;
        }

        String pathId = generatePathId();

        List<String> nodeIds = new ArrayList<>();

        for (Node node : selectedPathNodes) {
            nodeIds.add(node.getNodeId());
        }

        WalkablePath path = new WalkablePath(
                pathId,
                currentFloorKey,
                nodeIds
        );

        walkPathRepository.addPath(currentFloorKey, path);

        selectedPathNodes.clear();

        refreshPath();
        updatePathPreview();
        updateSavedPathCount();
    }

    private void refreshPath() {

        List<List<Node>> savedPathSegments = new ArrayList<>();

        List<WalkablePath> savedPaths =
                walkPathRepository.getPaths(currentFloorKey);

        for (WalkablePath savedPath : savedPaths) {

            List<Node> segment = new ArrayList<>();

            for (String nodeId : savedPath.getNodeIds()) {

                for (Node node : existingNodes) {

                    if (node.getNodeId().equals(nodeId)) {
                        segment.add(node);
                        break;
                    }
                }
            }

            if (segment.size() >= 2) {
                savedPathSegments.add(segment);
            }
        }

        floorPlanView.setSavedPathSegments(savedPathSegments);
        floorPlanView.setPathNodes(selectedPathNodes);
    }

    private void updateSavedPathCount() {

        if (savedPathCount != null) {
            int count = walkPathRepository.getPaths(currentFloorKey).size();

            savedPathCount.setText("Saved paths: " + count);
        }
    }

    private String generatePathId() {

        List<WalkablePath> savedPaths =
                walkPathRepository.getPaths(currentFloorKey);

        int number = 1;

        while (true) {

            String candidate = String.format("PATH_%03d", number);

            boolean exists = false;

            for (WalkablePath path : savedPaths) {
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

    private String getCurrentFloorKey() {

        Building building = state.getSelectedBuilding();

        if (building == null) return null;

        return building.getBuildId() + "-" + state.getSelectedFloor();
    }

    private boolean isSupportedFloor(Building building) {

        return !building.isDemo()
                && MapRepository.MAP_FSKM.equals(building.getMapId())
                && "2".equals(state.getSelectedFloor());
    }

    private void disableAuthoring() {

        if (undoButton != null) undoButton.setEnabled(false);
        if (clearButton != null) clearButton.setEnabled(false);
        if (saveButton != null) saveButton.setEnabled(false);
    }
}
