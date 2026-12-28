package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.content.res.ColorStateList;
import android.graphics.Color;

import com.finalyear.stepmap.FloorPlanView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.RoomRepository;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Room;
import com.finalyear.stepmap.model.WalkablePath;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Manages node placement, selection, editing, deletion, and saved node display for floor authoring.
public final class NodeAuthoringScreen {

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final AppState state;
    private final NodeRepository nodeRepository;
    private final WalkPathRepository walkPathRepository;
    private final RoomRepository roomRepository;
    private final ProfileRepository profileRepository;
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

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Stores the dependencies required for node authoring operations.
    public NodeAuthoringScreen(
            Activity activity,
            AppState state,
            NodeRepository nodeRepository,
            WalkPathRepository walkPathRepository,
            RoomRepository roomRepository,
            ProfileRepository profileRepository,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.state = state;
        this.nodeRepository = nodeRepository;
        this.walkPathRepository = walkPathRepository;
        this.roomRepository = roomRepository;
        this.profileRepository = profileRepository;
        this.dialogs = dialogs;
        this.host = host;
    }

    // =====================================
    // INITIALIZATION AND VIEW BINDING
    // =====================================

    // Binds the views, initializes the selected floor, and registers authoring listeners.
    public void bind() {
        if (!requireAdminSession()) {
            return;
        }

        floorPlanView = activity.findViewById(R.id.authoring_floor_plan);
        placementButton = activity.findViewById(R.id.placement_mode_button);
        saveButton = activity.findViewById(R.id.save_node_button);
        deleteButton = activity.findViewById(R.id.delete_node_button);

        coordinatePreview = activity.findViewById(R.id.coordinate_preview);
        savedNodeCount = activity.findViewById(R.id.saved_node_count);
        nodeTypeSpinner = activity.findViewById(R.id.node_type_spinner);
        nodeNameInput = activity.findViewById(R.id.node_name_input);

        // Bind the back button.
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> {
                    floorPlanView.setNodePlacementEnabled(false);
                    floorPlanView.setHighlightedNodeIds(null);
                    host.navigateBack();
                });

        // Display the selected building and floor.
        Building building = state.getSelectedBuilding();
        String floor = state.getSelectedFloor();

        TextView floorContext =
                activity.findViewById(R.id.authoring_floor_context);

        floorContext.setText(
                (building == null ? "Selected floor" : building.buildName)
                        + " · Floor " + floor
        );

        // Configure the node type selector.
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

        // Restrict authoring to FSKM CS1 Floor 2.
        boolean supportedFloor = building != null
                && "map001".equals(building.getMapId())
                && "build001".equals(building.getBuildId())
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

        updatePlacementButton();

        // Handle new map positions.
        floorPlanView.setOnNodePlacedListener(coordinate -> {
            pendingCoordinate = coordinate;
            selectedNode = null;

            nodeNameInput.setText("");

            deleteButton.setEnabled(false);
            saveButton.setEnabled(true);

            coordinatePreview.setText(String.format(
                    Locale.US,
                    "X = %.2f  Y = %.2f",
                    coordinate.getXCoord(),
                    coordinate.getYCoord()
            ));

            refreshMapMarkers();
        });

        // Handle selection of saved nodes.
        floorPlanView.setOnNodeSelectedListener(node -> {
            selectedNode = node;
            pendingCoordinate = null;

            MapCoordinate coordinate = node.getCoordinate();

            saveButton.setEnabled(true);
            deleteButton.setEnabled(true);

            coordinatePreview.setText(String.format(
                    Locale.US,
                    "X = %.2f  Y = %.2f",
                    coordinate.getXCoord(),
                    coordinate.getYCoord()
            ));

            nodeNameInput.setText(node.getName());

            int typePosition = adapter.getPosition(node.getNodeType());

            if (typePosition >= 0) {
                nodeTypeSpinner.setSelection(typePosition);
            }

            refreshMapMarkers();
        });

        // Toggle node placement mode.
        placementButton.setOnClickListener(v -> {
            placementEnabled = !placementEnabled;

            floorPlanView.setNodePlacementEnabled(placementEnabled);

            // Clear an unsaved selection when placement mode is disabled.
            if (!placementEnabled) {
                pendingCoordinate = null;
                selectedNode = null;

                saveButton.setEnabled(false);
                deleteButton.setEnabled(false);

                coordinatePreview.setText("No position selected");

                refreshMapMarkers();
            }

            updatePlacementButton();
        });

        // Save a new node or update the selected node.
        saveButton.setOnClickListener(v -> {
            if (!requireAdminSession()) {
                return;
            }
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
                        selectedNode.getFloorId(),
                        selectedNode.isAutoGenerated()
                );

                if (!roomRepository.updateNodeWithRoomTransition(
                        currentFloorKey,
                        updatedNode
                )) {
                    dialogs.showError(
                            "Node update failed",
                            "The saved node could not be updated."
                    );
                    return;
                }

                int index = existingNodes.indexOf(selectedNode);

                if (index >= 0) {
                    existingNodes.set(index, updatedNode);
                }

                selectedNode = null;

                coordinatePreview.setText("Node updated");

            }

            // CREATE NEW NODE
            else if (pendingCoordinate != null) {
                Node node;

                try {
                    if ("ROOM".equals(nodeType)) {
                        Room room = roomRepository.createRoom(
                                currentFloorKey,
                                nodeName,
                                null,
                                pendingCoordinate
                        );

                        node = nodeRepository.findNode(room.getNodeId());

                        if (node == null) {
                            throw new IllegalStateException(
                                    "The room node could not be reloaded"
                            );
                        }

                    } else {
                        node = nodeRepository.createNode(
                                currentFloorKey,
                                nodeName,
                                pendingCoordinate,
                                nodeType,
                                false
                        );
                    }

                } catch (RuntimeException error) {
                    dialogs.showError(
                            "Node save failed",
                            "The node could not be saved. " + error.getMessage()
                    );
                    return;
                }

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

        // Delete the selected node and its connected paths.
        deleteButton.setOnClickListener(v -> {
            if (!requireAdminSession()) {
                return;
            }
            if (selectedNode == null) {
                return;
            }

            Node nodeToDelete = selectedNode;

            dialogs.showConfirmation(
                    "Delete node",
                    "Delete " + nodeToDelete.getName() + "?",
                    "Delete",
                    () -> {
                        if (!requireAdminSession()) {
                            return;
                        }
                        try {
                            if (!walkPathRepository.deleteNodeAndConnectedPaths(
                                    currentFloorKey,
                                    nodeToDelete.getNodeId())) {
                                dialogs.showError(
                                        "Node delete failed",
                                        "The selected saved manual node was not found."
                                );
                                return;
                            }

                            existingNodes = nodeRepository.getNodes(currentFloorKey);
                            selectedNode = null;
                            pendingCoordinate = null;

                            nodeNameInput.setText("");

                            deleteButton.setEnabled(false);
                            saveButton.setEnabled(false);

                            coordinatePreview.setText("No position selected");

                            refreshMapMarkers();
                            updateNodeCount();

                        } catch (RuntimeException error) {
                            dialogs.showError(
                                    "Node delete failed",
                                    "No changes were kept. " + error.getMessage()
                            );
                        }
                    }
            );
        });

        // Proceed to walk-path authoring.
        activity.findViewById(R.id.next_step_button)
                .setOnClickListener(v -> {
                    floorPlanView.setNodePlacementEnabled(false);
                    floorPlanView.setHighlightedNodeIds(null);
                    host.showScreen(Screen.WALK_AUTHORING, true);
                });
    }

    // =====================================
    // MAP DISPLAY
    // =====================================

    // Refreshes saved nodes, the pending placement marker, selection highlights, and path overlays.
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

    // =====================================
    // FLOOR IDENTIFICATION
    // =====================================

    // Resolves the selected floor's database key when the building and floor are valid.
    private String getCurrentFloorKey() {
        Building building = state.getSelectedBuilding();

        if (building == null
                || state.getSelectedFloor() == null
                || state.getSelectedFloor().isEmpty()) {
            return null;
        }

        return state.getSelectedFloorId();
    }

    // =====================================
    // HELPERS
    // =====================================

    // Updates the displayed count of saved nodes.
    private void updateNodeCount() {
        savedNodeCount.setText("Saved nodes: " + existingNodes.size());
    }

    private boolean hasValidAdminSession() {
        Pedestrian profile = profileRepository.getLocalProfile();

        String currentPedestrianId =
                profile == null ? null : profile.getPedId();

        return state.isAdminSessionActive()
                && state.getActiveAdminId() != null
                && state.getActiveAdminPedestrianId() != null
                && currentPedestrianId != null
                && state.getActiveAdminPedestrianId()
                .equals(currentPedestrianId);
    }

    private boolean requireAdminSession() {
        if (hasValidAdminSession()) {
            return true;
        }

        dialogs.showError(
                "Admin access required",
                "Your Admin session is no longer valid."
        );

        host.showScreen(Screen.SEARCH, false);

        return false;
    }

    private void updatePlacementButton() {
        placementButton.setSelected(placementEnabled);

        placementButton.setContentDescription(
                placementEnabled
                        ? "Disable node placement mode"
                        : "Enable node placement mode"
        );

        if (placementEnabled) {
            placementButton.setIconTintResource(R.color.white);
            placementButton.setBackgroundTintList(
                    ColorStateList.valueOf(
                            activity.getColor(R.color.accent)
                    )
            );
            placementButton.setElevation(8f);
        } else {
            placementButton.setIconTintResource(R.color.text_primary);
            placementButton.setBackgroundTintList(
                    ColorStateList.valueOf(Color.TRANSPARENT)
            );
            placementButton.setElevation(0f);
        }
    }
}
