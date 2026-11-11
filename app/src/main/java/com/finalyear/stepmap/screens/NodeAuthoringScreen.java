
package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import com.finalyear.stepmap.FloorPlanView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.state.AppState;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class NodeAuthoringScreen {

    private final Activity activity;
    private final AppState state;
    private final NodeRepository nodeRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    private FloorPlanView floorPlanView;
    private MaterialButton placementButton;
    private MaterialButton saveButton;
    private MaterialButton deleteButton;

    private TextView coordinatePreview;
    private TextView savedNodeCount;
    private Spinner nodeTypeSpinner;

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
            NodeRepository nodeRepository,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.state = state;
        this.nodeRepository = nodeRepository;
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

        // Back button.
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> {
                    floorPlanView.setNodePlacementEnabled(false);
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

            saveButton.setEnabled(false);
            deleteButton.setEnabled(true);

            coordinatePreview.setText(
                    "Selected node: " + node.getNodeId()
                            + " (" + node.getNodeType() + ")"
            );

            refreshMapMarkers();
        });

        // Enable or disable placement mode.
        placementButton.setOnClickListener(v -> {

            placementEnabled = !placementEnabled;

            floorPlanView.setNodePlacementEnabled(placementEnabled);

            placementButton.setText(
                    placementEnabled
                            ? "Disable placement mode"
                            : "Enable placement mode"
            );
        });

        // Save the pending position as a node.
        saveButton.setOnClickListener(v -> {

            if (pendingCoordinate == null) {
                dialogs.showError(
                        "No position selected",
                        "Tap a position on the floor plan first."
                );
                return;
            }

            String nodeId = generateNodeId(existingNodes);

            String nodeType =
                    nodeTypeSpinner.getSelectedItem().toString();

            Node node = new Node(
                    nodeId,
                    pendingCoordinate,
                    nodeType,
                    currentFloorKey
            );

            nodeRepository.addNode(currentFloorKey, node);
            existingNodes.add(node);

            pendingCoordinate = null;
            selectedNode = null;

            saveButton.setEnabled(false);
            deleteButton.setEnabled(false);

            coordinatePreview.setText("No position selected");

            refreshMapMarkers();
            updateNodeCount();
        });

        // Delete the selected saved node.
        deleteButton.setOnClickListener(v -> {

            if (selectedNode == null) {
                return;
            }

            nodeRepository.removeNode(
                    currentFloorKey,
                    selectedNode.getNodeId()
            );

            existingNodes.remove(selectedNode);

            selectedNode = null;
            pendingCoordinate = null;

            deleteButton.setEnabled(false);
            saveButton.setEnabled(false);

            coordinatePreview.setText("No position selected");

            refreshMapMarkers();
            updateNodeCount();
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
