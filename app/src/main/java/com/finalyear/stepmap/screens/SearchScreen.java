package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import com.finalyear.stepmap.FloorPlanView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.RoomRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Room;
import com.finalyear.stepmap.model.WalkablePath;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.utils.InputUtils;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

/** Coordinates floor search, visual position selection, and navigation handoff. */
public final class SearchScreen {

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final AppState state;
    private final NodeRepository nodeRepository;
    private final WalkPathRepository walkPathRepository;
    private final RoomRepository roomRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    private FloorPlanView floorPlanView;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates the screen controller with its UI, state, data, and navigation dependencies.
    public SearchScreen(
            Activity activity,
            AppState state,
            NodeRepository nodeRepository,
            WalkPathRepository walkPathRepository,
            RoomRepository roomRepository,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.state = state;
        this.nodeRepository = nodeRepository;
        this.walkPathRepository = walkPathRepository;
        this.roomRepository = roomRepository;
        this.dialogs = dialogs;
        this.host = host;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Binds screen views, restores state, and configures user interactions.
    public void bind() {
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());

        activity.findViewById(R.id.node_authoring_button)
                .setOnClickListener(v -> host.showScreen(Screen.NODE_AUTHORING, true));

        Building building = state.getSelectedBuilding();
        String floor = state.getSelectedFloor();

        TextView floorContext = activity.findViewById(R.id.floor_context);
        floorContext.setText(
                (building == null ? "Selected floor" : building.buildName)
                        + " · Floor " + floor
        );

        floorPlanView = activity.findViewById(R.id.floorPlanView);
        floorPlanView.clearSearchResultHighlight();

        loadFloorData(building, floor);

        TextView mapStatus = activity.findViewById(R.id.floor_plan_status);

        boolean realTarget = building != null
                && !building.demo
                && MapRepository.MAP_FSKM.equals(building.mapId)
                && "2".equals(floor);

        if (realTarget) {
            mapStatus.setText(
                    "Floor plan not available · No verified plan asset is included"
            );
        } else {
            mapStatus.setText("Demo floor · Navigation unavailable");
        }

        mapStatus.setVisibility(View.GONE);

        MaterialButton selectPosition = activity.findViewById(R.id.select_start_node);
        TextView startNodeState = activity.findViewById(R.id.start_node_state);

        final String currentFloorKey = state.getSelectedFloorId();
        Node savedUserPosition = state.getUserPosition();

        if (savedUserPosition != null
                && currentFloorKey != null
                && currentFloorKey.equals(savedUserPosition.getFloorId())) {
            floorPlanView.setUserPosition(savedUserPosition);
            startNodeState.setText("Your position has been selected.");
            selectPosition.setText("Change your position");
        } else {
            state.clearUserPosition();
            floorPlanView.setUserPosition(null);
            startNodeState.setText("No starting position selected");
        }

        floorPlanView.setOnUserPositionPlacedListener(coordinate -> {
            Node newUserPosition = new Node(
                    "USER_POSITION",
                    "Your Position",
                    coordinate,
                    "USER_POSITION",
                    currentFloorKey
            );

            state.setUserPosition(newUserPosition);
            floorPlanView.setUserPosition(newUserPosition);
            floorPlanView.setUserPositionPlacementEnabled(false);

            startNodeState.setText("Your position has been selected.");
            selectPosition.setText("Change your position");
        });

        selectPosition.setOnClickListener(v -> {
            if (currentFloorKey == null) {
                dialogs.showError(
                        "Floor unavailable",
                        "Select a building and floor first."
                );
                return;
            }

            floorPlanView.setUserPositionPlacementEnabled(true);

            startNodeState.setText(
                    "Tap anywhere on the floor plan to place your position."
            );

            selectPosition.setText("Tap map to place position");
        });

        TextInputEditText destination = activity.findViewById(R.id.destination_input);
        Node savedDestination = state.getSelectedDestinationNode();
        if (savedDestination != null
                && currentFloorKey != null
                && currentFloorKey.equals(savedDestination.getFloorId())) {
            Node restoredDestination = nodeRepository.findNode(savedDestination.getNodeId());
            if (restoredDestination != null
                    && currentFloorKey.equals(restoredDestination.getFloorId())
                    && "ROOM".equals(restoredDestination.getNodeType())) {
                state.setSelectedDestinationNode(restoredDestination);
                state.setSelectedDestination(restoredDestination.getName());
                state.setDestinationQuery(restoredDestination.getName());
                destination.setText(restoredDestination.getName());
                floorPlanView.setSearchResultNodeId(restoredDestination.getNodeId());
                floorPlanView.focusOnNode(restoredDestination);
            } else {
                clearSelectedDestination();
                destination.setText("");
            }
        } else {
            if (savedDestination != null) {
                clearSelectedDestination();
            }
            destination.setText(state.getDestinationQuery());
        }

        destination.addTextChangedListener(
                InputUtils.simpleWatcher(s -> {
                    state.setDestinationQuery(s.toString());
                    floorPlanView.clearSearchResultHighlight();
                    state.clearSelectedDestinationNode();
                    state.setSelectedDestination("");
                })
        );

        activity.findViewById(R.id.search_destination)
                .setOnClickListener(v -> {
                    InputUtils.hideKeyboard(activity, v);
                    floorPlanView.clearSearchResultHighlight();

                    String query = InputUtils.value(destination).trim();

                    if (query.isEmpty()) {
                        dialogs.showError(
                                "Enter a destination",
                                "Type a room name before searching."
                        );
                        return;
                    }

                    if (currentFloorKey == null) {
                        dialogs.showError(
                                "Floor unavailable",
                                "Select a building and floor first."
                        );
                        return;
                    }

                    List<Node> matchingRooms = new ArrayList<>();

                    for (Room room : roomRepository.searchRooms(currentFloorKey, query)) {
                        Node roomNode = nodeRepository.findNode(room.getNodeId());

                        if (roomNode != null) {
                            matchingRooms.add(roomNode);
                        }
                    }

                    if (matchingRooms.isEmpty()) {
                        dialogs.showError(
                                "No rooms found",
                                "No room matching \"" + query
                                        + "\" exists in the selected floor."
                        );
                        return;
                    }

                    String[] roomNames = new String[matchingRooms.size()];

                    for (int i = 0; i < matchingRooms.size(); i++) {
                        roomNames[i] = matchingRooms.get(i).getName();
                    }

                    new MaterialAlertDialogBuilder(activity)
                            .setTitle("Select a room")
                            .setItems(roomNames, (dialog, which) -> {
                                Node selectedRoom = matchingRooms.get(which);

                                destination.setText(selectedRoom.getName());
                                state.setSelectedDestinationNode(selectedRoom);
                                state.setSelectedDestination(selectedRoom.getName());

                                floorPlanView.setSearchResultNodeId(
                                        selectedRoom.getNodeId()
                                );
                                floorPlanView.focusOnNode(selectedRoom);
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                });

        MaterialButton preview = activity.findViewById(R.id.navigation_preview_button);

        preview.setOnClickListener(v -> {
            Node selectedRoom = state.getSelectedDestinationNode();

            if (selectedRoom == null) {
                dialogs.showError(
                        "No destination selected",
                        "Search for a room and select it first."
                );
                return;
            }

            if (currentFloorKey == null
                    || state.getSelectedFloorRecord() == null
                    || !currentFloorKey.equals(state.getSelectedFloorRecord().getFloorId())) {
                dialogs.showError(
                        "Floor unavailable",
                        "Select a database-backed floor before starting navigation."
                );
                return;
            }

            Node visualUserPosition = state.getUserPosition();

            if (visualUserPosition == null
                    || !currentFloorKey.equals(visualUserPosition.getFloorId())
                    || !"USER_POSITION".equals(visualUserPosition.getNodeType())) {
                dialogs.showError(
                        "Select a visual position",
                        "Select your visual user-position placeholder on this floor first. "
                                + "It is not verified and will not be treated as a route start."
                );
                return;
            }

            if (!currentFloorKey.equals(selectedRoom.getFloorId())
                    || !"ROOM".equals(selectedRoom.getNodeType())) {
                state.clearSelectedDestinationNode();
                state.setSelectedDestination("");

                dialogs.showError(
                        "Invalid destination",
                        "The selected room does not belong to this floor."
                );
                return;
            }

            host.showScreen(Screen.NAVIGATION, true);
        });
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Clears a destination that no longer belongs to the selected floor.
    private void clearSelectedDestination() {
        state.clearSelectedDestinationNode();
        state.setSelectedDestination("");
        state.setDestinationQuery("");
    }

    // Loads saved nodes and walking paths for the selected floor.
    private void loadFloorData(Building building, String floor) {
        if (building == null || floor == null || floor.isEmpty()) {
            floorPlanView.setNodes(null);
            floorPlanView.setSavedPathSegments(null);
            return;
        }

        String floorKey = state.getSelectedFloorId();
        List<Node> nodes = nodeRepository.getNodes(floorKey);
        floorPlanView.setNodes(nodes);

        List<WalkablePath> savedPaths = walkPathRepository.getPaths(floorKey);
        List<List<Node>> savedPathSegments = new ArrayList<>();

        for (WalkablePath savedPath : savedPaths) {
            List<Node> segment = new ArrayList<>();

            for (String nodeId : savedPath.getNodeIds()) {
                for (Node node : nodes) {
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
}
