
package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import com.finalyear.stepmap.FloorPlanView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.WalkablePath;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashSet;
import java.util.Set;

public final class NodeAuthoringScreen {

    private final Activity activity;
    private final AppState state;
    private final NodeRepository nodeRepository;
    private final WalkPathRepository walkPathRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    private FloorPlanView floorPlanView;
    private MaterialButton placementButton;
    private MaterialButton saveButton;
    private MaterialButton deleteButton;

    private TextView coordinatePreview;
    private TextView savedNodeCount;
    private Spinner nodeTypeSpinner;
    private TextInputEditText nodeNameInput;

    private MapCoordinate pendingCoordinate;
    private boolean placementEnabled = false;

    private List<Node> existingNodes = new ArrayList<>();
    private Node selectedNode;
    private String currentFloorKey;

    private final String[] nodeTypes = {
            "INTERSECTION",
            "ROOM",
            "ENTRANCE"
    };

    public NodeAuthoringScreen(
            Activity activity,
            AppState state,
            NodeRepository nodeRepository, WalkPathRepository walkPathRepository,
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

        // Find the views.
        floorPlanView = activity.findViewById(R.id.authoring_floor_plan);
        placementButton = activity.findViewById(R.id.placement_mode_button);
        saveButton = activity.findViewById(R.id.save_node_button);
        deleteButton = activity.findViewById(R.id.delete_node_button);

        coordinatePreview = activity.findViewById(R.id.coordinate_preview);
        savedNodeCount = activity.findViewById(R.id.saved_node_count);
        nodeTypeSpinner = activity.findViewById(R.id.node_type_spinner);
        nodeNameInput = activity.findViewById(R.id.node_name_input);

        // Back button.
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> {
                    floorPlanView.setNodePlacementEnabled(false);
                    floorPlanView.setHighlightedNodeIds(null);
                    host.navigateBack();
                });

        // Show the selected building and floor.
        Building building = state.getSelectedBuilding();
        String floor = state.getSelectedFloor();

        TextView floorContext =
                activity.findViewById(R.id.authoring_floor_context);

        floorContext.setText(
                (building == null ? "Selected floor" : building.buildName)
                        + " · Floor " + floor
        );

        // Set up the node type selector.
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                activity,
                android.R.layout.simple_spinner_item,
                nodeTypes
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        nodeTypeSpinner.setAdapter(adapter);

        // Identify the current floor.
        currentFloorKey = getCurrentFloorKey();

        // Only allow authoring on FSKM CS1 Floor 2.
        boolean supportedFloor = building != null
                && !building.demo
                && MapRepository.MAP_FSKM.equals(building.mapId)
                && "2".equals(floor);

        if (!supportedFloor || currentFloorKey == null) {

            placementButton.setEnabled(false);
            saveButton.setEnabled(false);
            deleteButton.setEnabled(false);

            dialogs.showError(
                    "Floor unavailable",
                    "Node authoring is currently available only "
                            + "for FSKM CS1 Floor 2."
            );

            return;
        }

        // Load the saved nodes for this floor.
        existingNodes = nodeRepository.getNodes(currentFloorKey);

        pendingCoordinate = null;
        selectedNode = null;
        placementEnabled = false;

        floorPlanView.setNodes(existingNodes);
        floorPlanView.setHighlightedNodeIds(null);
        floorPlanView.setNodePlacementEnabled(false);

        updateNodeCount();

        coordinatePreview.setText("No position selected");

        saveButton.setEnabled(false);
        deleteButton.setEnabled(false);

        placementButton.setText("Enable placement mode");

        // Receive a new position when the map is tapped.
        floorPlanView.setOnNodePlacedListener(coordinate -> {

            pendingCoordinate = coordinate;
            selectedNode = null;

            nodeNameInput.setText("");

            deleteButton.setEnabled(false);
            saveButton.setEnabled(true);

            coordinatePreview.setText(String.format(
                    Locale.US,
                    "Selected position: X = %.2f, Y = %.2f",
                    coordinate.getXCoord(),
                    coordinate.getYCoord()
            ));

            refreshMapMarkers();
        });

        // Receive a saved node when its marker is tapped.
        floorPlanView.setOnNodeSelectedListener(node -> {

            selectedNode = node;
            pendingCoordinate = null;

            saveButton.setEnabled(true);
            deleteButton.setEnabled(true);

            coordinatePreview.setText(
                    "Selected node: " + node.getName()
                            + " (" + node.getNodeType() + ")"
            );
            nodeNameInput.setText(node.getName());
            int typePosition = adapter.getPosition(node.getNodeType());

            if (typePosition >= 0) {
                nodeTypeSpinner.setSelection(typePosition);
            }

            refreshMapMarkers();
        });

        // Enable or disable placement mode.
        placementButton.setOnClickListener(v -> {

            placementEnabled = !placementEnabled;

            floorPlanView.setNodePlacementEnabled(placementEnabled);

            // Remove an unsaved marker when placement mode is disabled.
            if (!placementEnabled) {

                pendingCoordinate = null;
                selectedNode = null;

                saveButton.setEnabled(false);
                deleteButton.setEnabled(false);

                coordinatePreview.setText("No position selected");

                refreshMapMarkers();
            }

            placementButton.setText(
                    placementEnabled
                            ? "Disable placement mode"
                            : "Enable placement mode"
            );
        });

        // Save the pending position as a node.
        // Save a new node or update an existing node.
        saveButton.setOnClickListener(v -> {

            String nodeName = nodeNameInput.getText()
                    .toString()
                    .trim();

            if (nodeName.isEmpty()) {
                nodeNameInput.setError("Please enter a node name");
                return;
            }

            String nodeType =
                    nodeTypeSpinner.getSelectedItem().toString();

            // UPDATE EXISTING NODE
            if (selectedNode != null) {

                Node updatedNode = new Node(
                        selectedNode.getNodeId(),
                        nodeName,
                        selectedNode.getCoordinate(),
                        nodeType,
                        selectedNode.getFloorId()
                );

                nodeRepository.updateNode(
                        currentFloorKey,
                        updatedNode
                );

                int index = existingNodes.indexOf(selectedNode);

                if (index >= 0) {
                    existingNodes.set(index, updatedNode);
                }

                selectedNode = null;

                coordinatePreview.setText("Node updated");

            }

            // CREATE NEW NODE
            else if (pendingCoordinate != null) {

                String nodeId = generateNodeId(existingNodes);

                Node node = new Node(
                        nodeId,
                        nodeName,
                        pendingCoordinate,
                        nodeType,
                        currentFloorKey
                );

                nodeRepository.addNode(currentFloorKey, node);
                existingNodes.add(node);

                pendingCoordinate = null;

                coordinatePreview.setText("Node saved");
            }

            else {
                dialogs.showError(
                        "No node selected",
                        "Select an existing node or choose a new position."
                );
                return;
            }

            nodeNameInput.setText("");

            saveButton.setEnabled(false);
            deleteButton.setEnabled(false);

            refreshMapMarkers();
            updateNodeCount();
        });

        // Delete the selected saved node.

// Delete the selected saved node.
        deleteButton.setOnClickListener(v -> {

            if (selectedNode == null) {
                return;
            }

            String deletedNodeId = selectedNode.getNodeId();

            // Remove the manually authored node.
            nodeRepository.removeNode(
                    currentFloorKey,
                    deletedNodeId
            );

            existingNodes.removeIf(node ->
                    node.getNodeId().equals(deletedNodeId)
            );

            // Remove connections affected by this node.
            walkPathRepository.removePathsContainingNode(
                    currentFloorKey,
                    deletedNodeId
            );

            // Collect IDs of nodes still used by saved paths.
            Set<String> referencedNodeIds = new HashSet<>();

            List<WalkablePath> savedPaths =
                    walkPathRepository.getPaths(currentFloorKey);

            for (WalkablePath path : savedPaths) {
                referencedNodeIds.addAll(path.getNodeIds());
            }

            // Remove generated nodes that are no longer used.
            for (Node node : new ArrayList<>(existingNodes)) {

                if (node.isAutoGenerated()
                        && !referencedNodeIds.contains(node.getNodeId())) {

                    nodeRepository.removeNode(
                            currentFloorKey,
                            node.getNodeId()
                    );

                    existingNodes.remove(node);
                }
            }

            selectedNode = null;
            pendingCoordinate = null;
            nodeNameInput.setText("");

            deleteButton.setEnabled(false);
            saveButton.setEnabled(false);

            coordinatePreview.setText("No position selected");

            refreshMapMarkers();
            updateNodeCount();
        });

        activity.findViewById(R.id.next_step_button)
                .setOnClickListener(v -> {
                    floorPlanView.setNodePlacementEnabled(false);
                    floorPlanView.setHighlightedNodeIds(null);
                    host.showScreen(Screen.WALK_AUTHORING, true);
                });
    }

    private void refreshMapMarkers() {

        List<Node> visibleNodes = new ArrayList<>(existingNodes);

        // Show the pending marker before the user saves it.
        if (pendingCoordinate != null) {

            Node pendingNode = new Node(
                    "__PENDING__",
                    pendingCoordinate,
                    "PENDING",
                    currentFloorKey
            );

            visibleNodes.add(pendingNode);
        }

        floorPlanView.setNodes(visibleNodes);
        List<String> highlightedNodeIds = new ArrayList<>();
        if (selectedNode != null) {
            highlightedNodeIds.add(selectedNode.getNodeId());
        }
        floorPlanView.setHighlightedNodeIds(highlightedNodeIds);

        // Reload saved paths.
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
    }

    private String getCurrentFloorKey() {

        Building building = state.getSelectedBuilding();

        if (building == null
                || state.getSelectedFloor() == null
                || state.getSelectedFloor().isEmpty()) {
            return null;
        }

        return building.getBuildId()
                + "-"
                + state.getSelectedFloor();
    }

    private String generateNodeId(List<Node> nodes) {

        int number = 1;

        while (true) {

            String candidate = String.format(
                    Locale.US,
                    "NODE_%03d",
                    number
            );

            boolean exists = false;

            for (Node node : nodes) {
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

    private void updateNodeCount() {
        savedNodeCount.setText("Saved nodes: " + existingNodes.size());
    }
}
