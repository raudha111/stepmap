
package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.view.View;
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
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.MapMetadata;
import com.finalyear.stepmap.utils.IntermediateNodeGenerator;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;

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
    private TextView selectedConnectionPreview;

    private MaterialButton undoButton;
    private MaterialButton clearButton;
    private MaterialButton saveButton;

    private MaterialButton editConnectionsButton;
    private MaterialButton removeConnectionButton;
    private MaterialButton cancelConnectionButton;

    private View connectionEditPanel;

    private List<Node> existingNodes = new ArrayList<>();
    private final List<Node> selectedPathNodes = new ArrayList<>();
    private final List<Node> selectedConnectionNodes = new ArrayList<>();
    private final List<List<Node>> generatedNodesBySegment = new ArrayList<>();

    private String currentFloorKey;

    private boolean connectionEditMode = false;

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

        editConnectionsButton =
                activity.findViewById(R.id.edit_connections_button);

        connectionEditPanel =
                activity.findViewById(R.id.connection_edit_panel);

        selectedConnectionPreview =
                activity.findViewById(R.id.selected_connection_preview);

        removeConnectionButton =
                activity.findViewById(R.id.remove_connection_button);

        cancelConnectionButton =
                activity.findViewById(R.id.cancel_connection_button);

        TextView floorContext =
                activity.findViewById(R.id.authoring_floor_context);

        activity.findViewById(R.id.back_button).setOnClickListener(v -> {
            floorPlanView.setPathNodes(null);
            floorPlanView.setHighlightedNodeIds(null);
            host.navigateBack();
        });

        Building building = state.getSelectedBuilding();

        if (building == null) {
            disableAuthoring();
            dialogs.showError(
                    "Floor unavailable",
                    "No building is currently selected."
            );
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
        selectedConnectionNodes.clear();

        floorPlanView.setNodes(existingNodes);
        floorPlanView.setPathNodes(selectedPathNodes);
        floorPlanView.setHighlightedNodeIds(null);
        floorPlanView.setNodePlacementEnabled(false);
        floorPlanView.setOnNodeSelectedListener(this::selectNode);

        undoButton.setOnClickListener(v -> undoLastNode());
        clearButton.setOnClickListener(v -> clearPath());
        saveButton.setOnClickListener(v -> savePath());

        editConnectionsButton.setOnClickListener(v -> enterConnectionEditMode());
        removeConnectionButton.setOnClickListener(v -> confirmRemoveConnection());
        cancelConnectionButton.setOnClickListener(v -> exitConnectionEditMode());

        connectionEditPanel.setVisibility(View.GONE);

        refreshPath();
        updatePathPreview();
        updateSavedPathCount();
        updateConnectionEditButton();
    }

    // ---------------------------------------------------------
    // Normal path authoring
    // ---------------------------------------------------------

    private void selectNode(Node node) {

        if (node == null) return;

        if (connectionEditMode) {
            selectConnectionNode(node);
            return;
        }

        // Prevent selecting the same node consecutively.
        if (!selectedPathNodes.isEmpty()) {

            Node lastNode = selectedPathNodes.get(
                    selectedPathNodes.size() - 1
            );

            if (lastNode.getNodeId().equals(node.getNodeId())) {
                return;
            }
        }

        // The first selected node becomes the starting endpoint.
        if (selectedPathNodes.isEmpty()) {
            selectedPathNodes.add(node);

            refreshPath();
            updatePathPreview();
            return;
        }

        // The last selected node is the previous endpoint.
        Node previousNode =
                selectedPathNodes.get(selectedPathNodes.size() - 1);

        // Prevent duplicate connections in saved and unsaved paths.
        if (connectionAlreadyExists(
                previousNode.getNodeId(),
                node.getNodeId()
        )) {
            dialogs.showError(
                    "Connection already exists",
                    "These two nodes are already connected in a saved or current path."
            );
            return;
        }

        // Generate intermediate nodes between the two endpoints.
        List<Node> generatedNodes =
                generateIntermediateNodes(previousNode, node);

        // Insert generated nodes before the new endpoint.
        selectedPathNodes.addAll(generatedNodes);

        // Keep track of which generated nodes belong to this segment.
        generatedNodesBySegment.add(generatedNodes);

        // Add the new endpoint last.
        selectedPathNodes.add(node);

        // Update the map's node list so the renderer can draw them.
        floorPlanView.setNodes(existingNodes);

        refreshPath();
        updatePathPreview();
    }

    private boolean connectionAlreadyExists(
            String firstNodeId,
            String secondNodeId
    ) {

        // Check connections in saved paths.
        if (hasSavedConnection(firstNodeId, secondNodeId)) {
            return true;
        }

        // Check connections in the currently selected path.
        String previousManualNodeId = null;

        for (Node node : selectedPathNodes) {

            String nodeId = node.getNodeId();

            // Ignore generated intermediate nodes.
            if (node.isAutoGenerated()) {
                continue;
            }

            if (previousManualNodeId != null) {

                boolean matches =
                        (previousManualNodeId.equals(firstNodeId)
                                && nodeId.equals(secondNodeId))
                                ||
                                (previousManualNodeId.equals(secondNodeId)
                                        && nodeId.equals(firstNodeId));

                if (matches) {
                    return true;
                }
            }

            previousManualNodeId = nodeId;
        }

        return false;
    }

    private List<Node> generateIntermediateNodes(
            Node startNode,
            Node endNode
    ) {

        List<Node> generatedNodes = new ArrayList<>();

        if (startNode.getCoordinate() == null
                || endNode.getCoordinate() == null) {
            return generatedNodes;
        }

        MapMetadata metadata = floorPlanView.getMapMetadata();

        if (metadata == null || metadata.getMetrePerPixel() <= 0) {
            return generatedNodes;
        }

        IntermediateNodeGenerator generator =
                new IntermediateNodeGenerator(metadata.getMetrePerPixel());

        List<MapCoordinate> coordinates = generator.generate(
                startNode.getCoordinate(),
                endNode.getCoordinate()
        );

        for (MapCoordinate coordinate : coordinates) {

            String nodeId = generateAutoNodeId();

            Node generatedNode = new Node(
                    nodeId,
                    nodeId,
                    coordinate,
                    "INTERSECTION",
                    currentFloorKey,
                    true
            );

            generatedNodes.add(generatedNode);
            existingNodes.add(generatedNode);
        }

        return generatedNodes;
    }

    private String generateAutoNodeId() {

        int number = 1;

        while (true) {

            String candidate = String.format(
                    Locale.US,
                    "AUTO_%03d",
                    number
            );

            boolean exists = false;

            for (Node node : existingNodes) {
                if (node.getNodeId().equals(candidate)) {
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

    private void updatePathPreview() {

        int count = selectedPathNodes.size();

        selectedPathCount.setText("Selected nodes: " + count);

        if (count == 0) {

            selectedPathPreview.setText(
                    "Tap a saved node to begin defining the path."
            );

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

        boolean enabled = !connectionEditMode;

        undoButton.setEnabled(enabled && count > 0);
        clearButton.setEnabled(enabled && count > 0);
        saveButton.setEnabled(enabled && count >= 2);
    }

    private void undoLastNode() {

        if (selectedPathNodes.isEmpty()) return;

        // Remove the generated nodes belonging to the last segment.
        if (!generatedNodesBySegment.isEmpty()) {

            List<Node> lastGeneratedNodes =
                    generatedNodesBySegment.remove(
                            generatedNodesBySegment.size() - 1
                    );

            for (Node generatedNode : lastGeneratedNodes) {

                selectedPathNodes.remove(generatedNode);
                existingNodes.remove(generatedNode);
            }

        }

        // Remove the last selected endpoint.
        selectedPathNodes.remove(selectedPathNodes.size() - 1);

        floorPlanView.setNodes(existingNodes);

        refreshPath();
        updatePathPreview();
    }

    private void clearPath() {

        // Remove temporary generated nodes from the map's node list.
        for (List<Node> segment : generatedNodesBySegment) {
            existingNodes.removeAll(segment);
        }

        generatedNodesBySegment.clear();
        selectedPathNodes.clear();

        floorPlanView.setNodes(existingNodes);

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

        // Save generated nodes permanently before saving the path.
        // Existing manually placed nodes are already in NodeRepository.
        for (List<Node> segment : generatedNodesBySegment) {

            for (Node generatedNode : segment) {
                nodeRepository.addNode(currentFloorKey, generatedNode);
            }
        }

        walkPathRepository.addPath(currentFloorKey, path);

        // The generated nodes are now permanent, so stop treating them as temporary.
        generatedNodesBySegment.clear();
        selectedPathNodes.clear();

        floorPlanView.setNodes(existingNodes);

        refreshPath();
        updatePathPreview();
        updateSavedPathCount();
        updateConnectionEditButton();
    }

    // ---------------------------------------------------------
    // Connection editing
    // ---------------------------------------------------------

    private void enterConnectionEditMode() {

        if (!selectedPathNodes.isEmpty()) {
            dialogs.showError(
                    "Unsaved path",
                    "Save or clear your current path before editing saved connections."
            );
            return;
        }

        if (!walkPathRepository.hasPaths(currentFloorKey)) {
            dialogs.showError(
                    "No saved paths",
                    "There are no saved connections to edit."
            );
            return;
        }

        connectionEditMode = true;
        selectedConnectionNodes.clear();

        connectionEditPanel.setVisibility(View.VISIBLE);
        editConnectionsButton.setVisibility(View.GONE);

        updateConnectionPreview();
        updatePathPreview();

        // Hide the normal path preview while selecting a saved connection.
        floorPlanView.setPathNodes(null);
        updateNodeHighlights();
    }

    private void exitConnectionEditMode() {

        connectionEditMode = false;
        selectedConnectionNodes.clear();

        updateNodeHighlights();
        updateConnectionPreview();

        connectionEditPanel.setVisibility(View.GONE);
        editConnectionsButton.setVisibility(View.VISIBLE);

        floorPlanView.setPathNodes(selectedPathNodes);

        updatePathPreview();
        updateConnectionEditButton();
        refreshPath();
    }

    private void selectConnectionNode(Node node) {

        if (node == null) return;

        if (selectedConnectionNodes.size() >= 2) {
            selectedConnectionNodes.clear();
        }

        for (Node selected : selectedConnectionNodes) {
            if (selected.getNodeId().equals(node.getNodeId())) {
                return;
            }
        }

        selectedConnectionNodes.add(node);

        updateNodeHighlights();
        updateConnectionPreview();
    }

    private void updateConnectionPreview() {

        if (selectedConnectionNodes.isEmpty()) {
            selectedConnectionPreview.setText(
                    "Tap the first node of the connection."
            );

            removeConnectionButton.setEnabled(false);
            return;
        }

        if (selectedConnectionNodes.size() == 1) {

            selectedConnectionPreview.setText(
                    selectedConnectionNodes.get(0).getName()
                            + " → Tap the second node."
            );

            removeConnectionButton.setEnabled(false);
            return;
        }

        Node first = selectedConnectionNodes.get(0);
        Node second = selectedConnectionNodes.get(1);

        boolean exists = hasSavedConnection(
                first.getNodeId(),
                second.getNodeId()
        );

        selectedConnectionPreview.setText(
                first.getName()
                        + " → "
                        + second.getName()
                        + (exists
                        ? "\nSaved connection found."
                        : "\nThese nodes are not directly connected in a saved path.")
        );

        removeConnectionButton.setEnabled(exists);
    }


    private boolean hasSavedConnection(
            String firstNodeId,
            String secondNodeId
    ) {
        List<WalkablePath> paths =
                walkPathRepository.getPaths(currentFloorKey);

        for (WalkablePath path : paths) {

            List<String> nodeIds = path.getNodeIds();

            String previousManualNodeId = null;

            for (String nodeId : nodeIds) {

                // Ignore autogenerated intermediate nodes.
                if (nodeId != null && nodeId.startsWith("AUTO_")) {
                    continue;
                }

                if (previousManualNodeId != null) {

                    boolean matches =
                            (previousManualNodeId.equals(firstNodeId)
                                    && nodeId.equals(secondNodeId))
                                    ||
                                    (previousManualNodeId.equals(secondNodeId)
                                            && nodeId.equals(firstNodeId));

                    if (matches) {
                        return true;
                    }
                }

                previousManualNodeId = nodeId;
            }
        }

        return false;
    }

    private void confirmRemoveConnection() {

        if (selectedConnectionNodes.size() != 2) return;

        Node first = selectedConnectionNodes.get(0);
        Node second = selectedConnectionNodes.get(1);

        if (!hasSavedConnection(
                first.getNodeId(),
                second.getNodeId()
        )) {
            updateConnectionPreview();
            return;
        }

        String connectionName =
                first.getName() + " → " + second.getName();

        dialogs.showConfirmation(
                "Remove connection",
                "Remove the saved connection between "
                        + connectionName
                        + "? The nodes themselves will remain on the floor plan.",
                "Remove",
                () -> {

                    boolean removed = walkPathRepository.removeConnection(
                            currentFloorKey,
                            first.getNodeId(),
                            second.getNodeId()
                    );

                    if (removed) {
                        selectedConnectionNodes.clear();

                        cleanupOrphanedGeneratedNodes();

                        refreshPath();
                        updateSavedPathCount();
                        updateConnectionPreview();
                        updateConnectionEditButton();
                    } else {
                        dialogs.showError(
                                "Connection not found",
                                "The selected connection could not be found in the saved paths."
                        );
                    }
                }
        );
    }

    private void updateConnectionEditButton() {

        if (editConnectionsButton != null) {
            editConnectionsButton.setEnabled(
                    walkPathRepository.hasPaths(currentFloorKey)
            );
        }
    }

    // ---------------------------------------------------------
    // Refresh and utility methods
    // ---------------------------------------------------------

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

        floorPlanView.setPathNodes(
                connectionEditMode ? null : selectedPathNodes
        );
        updateNodeHighlights();
    }

    private void updateNodeHighlights() {
        List<Node> selectedNodes = connectionEditMode
                ? selectedConnectionNodes
                : selectedPathNodes;
        List<String> selectedNodeIds = new ArrayList<>();
        for (Node node : selectedNodes) {
            selectedNodeIds.add(node.getNodeId());
        }
        floorPlanView.setHighlightedNodeIds(selectedNodeIds);
    }

    private void updateSavedPathCount() {

        if (savedPathCount != null) {

            int count =
                    walkPathRepository.getPaths(currentFloorKey).size();

            savedPathCount.setText("Saved paths: " + count);
        }
    }

    private String generatePathId() {

        List<WalkablePath> savedPaths =
                walkPathRepository.getPaths(currentFloorKey);

        int number = 1;

        while (true) {

            String candidate = String.format(
                    Locale.US,
                    "PATH_%03d",
                    number
            );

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

    private void cleanupOrphanedGeneratedNodes() {

        // Collect every node ID still referenced by saved paths.
        Set<String> referencedNodeIds = new HashSet<>();

        List<WalkablePath> savedPaths =
                walkPathRepository.getPaths(currentFloorKey);

        for (WalkablePath path : savedPaths) {
            referencedNodeIds.addAll(path.getNodeIds());
        }

        // Find autogenerated nodes that are no longer referenced.
        List<Node> allNodes =
                nodeRepository.getNodes(currentFloorKey);

        for (Node node : allNodes) {

            if (node.isAutoGenerated()
                    && !referencedNodeIds.contains(node.getNodeId())) {

                // Remove from the repository.
                nodeRepository.removeNode(
                        currentFloorKey,
                        node.getNodeId()
                );

                // Remove from the screen's local node list.
                existingNodes.removeIf(
                        existingNode -> existingNode.getNodeId()
                                .equals(node.getNodeId())
                );
            }
        }

        // Update the floor plan.
        floorPlanView.setNodes(existingNodes);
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

        if (editConnectionsButton != null) {
            editConnectionsButton.setEnabled(false);
        }
    }
}
