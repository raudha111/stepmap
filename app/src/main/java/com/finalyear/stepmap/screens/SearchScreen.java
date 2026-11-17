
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
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public final class SearchScreen {

    private final Activity activity;
    private final AppState state;
    private final NodeRepository nodeRepository;
    private final WalkPathRepository walkPathRepository;
    private final RoomRepository roomRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    private FloorPlanView floorPlanView;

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

    public void bind() {

        // Back button
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());

        // Open node authoring screen
        activity.findViewById(R.id.node_authoring_button)
                .setOnClickListener(v ->
                        host.showScreen(Screen.NODE_AUTHORING, true));

        // Selected building and floor
        Building building = state.getSelectedBuilding();
        String floor = state.getSelectedFloor();

        TextView floorContext =
                activity.findViewById(R.id.floor_context);

        floorContext.setText(
                (building == null ? "Selected floor" : building.buildName)
                        + " · Floor " + floor
        );

        // Floor plan view
        floorPlanView = activity.findViewById(R.id.floorPlanView);
        floorPlanView.clearSearchResultHighlight();

        // Load saved nodes and paths for the selected floor.
        loadFloorData(building, floor);

        // Floor plan status
        TextView mapStatus =
                activity.findViewById(R.id.floor_plan_status);

        boolean realTarget = building != null
                && !building.demo
                && MapRepository.MAP_FSKM.equals(building.mapId)
                && "2".equals(floor);

        if (realTarget) {
            mapStatus.setText(
                    "Floor plan not available · No verified plan asset is included"
            );
        } else {
            mapStatus.setText(
                    "Demo floor · Navigation unavailable"
            );
        }

        mapStatus.setVisibility(View.GONE);

        // Starting node
        // User position
        MaterialButton selectPosition =
                activity.findViewById(R.id.select_start_node);

        TextView startNodeState =
                activity.findViewById(R.id.start_node_state);

        // Generate the current floor key.
        final String currentFloorKey =
                state.getSelectedFloorId();

        // Restore the previously selected user position.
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

        // Listen for a user-position placement.
        floorPlanView.setOnUserPositionPlacedListener(coordinate -> {

            Node newUserPosition = new Node(
                    "USER_POSITION",
                    "Your Position",
                    coordinate,
                    "USER_POSITION",
                    currentFloorKey
            );

            // Store the position separately from admin nodes.
            state.setUserPosition(newUserPosition);

            // Display the new marker.
            floorPlanView.setUserPosition(newUserPosition);

            // Finish placement mode.
            floorPlanView.setUserPositionPlacementEnabled(false);

            startNodeState.setText("Your position has been selected.");
            selectPosition.setText("Change your position");
        });

        // Enable placement when the button is clicked.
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

        // Destination input
        TextInputEditText destination =
                activity.findViewById(R.id.destination_input);

        destination.setText(state.getDestinationQuery());

        destination.addTextChangedListener(
                InputUtils.simpleWatcher(s -> {

                    state.setDestinationQuery(s.toString());
                    floorPlanView.clearSearchResultHighlight();

                    // The previously selected room is no longer valid
                    // when the search text changes.
                    state.clearSelectedDestinationNode();
                    state.setSelectedDestination("");
                })
        );

        // Search destination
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

                    // Search persisted room records by the label on their linked node.
                    List<Node> matchingRooms = new ArrayList<>();
                    for (Room room : roomRepository.searchRooms(currentFloorKey, query)) {
                        Node roomNode = nodeRepository.findNode(room.getNodeId());
                        if (roomNode != null) matchingRooms.add(roomNode);
                    }

                    // No matching rooms.
                    if (matchingRooms.isEmpty()) {
                        dialogs.showError(
                                "No rooms found",
                                "No room matching \"" + query
                                        + "\" exists in the selected floor."
                        );
                        return;
                    }

                    // Convert matching room names into dialog items.
                    String[] roomNames = new String[matchingRooms.size()];

                    for (int i = 0; i < matchingRooms.size(); i++) {
                        roomNames[i] = matchingRooms.get(i).getName();
                    }

                    // Display matching rooms.
                    new MaterialAlertDialogBuilder(activity)
                            .setTitle("Select a room")
                            .setItems(roomNames, (dialog, which) -> {

                                Node selectedRoom = matchingRooms.get(which);

                                // Display the selected room name.
                                destination.setText(selectedRoom.getName());

                                // Store the actual destination node.
                                state.setSelectedDestinationNode(selectedRoom);

                                // Store its display name.
                                state.setSelectedDestination(
                                        selectedRoom.getName()
                                );
                                floorPlanView.setSearchResultNodeId(
                                        selectedRoom.getNodeId());
                                floorPlanView.focusOnNode(selectedRoom);
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                });

        // Start the display-only navigation screen.
        MaterialButton preview =
                activity.findViewById(R.id.navigation_preview_button);

        preview.setOnClickListener(v -> {

            Node selectedRoom = state.getSelectedDestinationNode();

            if (selectedRoom == null) {
                dialogs.showError(
                        "No destination selected",
                        "Search for a room and select it first."
                );
                return;
            }

            if (currentFloorKey == null || state.getSelectedFloorRecord() == null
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
                        "Select your visual user-position placeholder on this floor first. " +
                                "It is not verified and will not be treated as a route start."
                );
                return;
            }

            // Confirm that the selected persisted room node belongs to this floor.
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

    private void loadFloorData(Building building, String floor) {

        // Clear the map if no building or floor is selected.
        if (building == null || floor == null || floor.isEmpty()) {
            floorPlanView.setNodes(null);
            floorPlanView.setSavedPathSegments(null);
            return;
        }

        // Use the same floor key as both authoring screens.
        String floorKey = state.getSelectedFloorId();

        // Retrieve saved nodes.
        List<Node> nodes =
                nodeRepository.getNodes(floorKey);

        // Display saved node markers.
        floorPlanView.setNodes(nodes);

        // Retrieve saved paths.
        List<WalkablePath> savedPaths =
                walkPathRepository.getPaths(floorKey);

        // Convert path node IDs into actual Node objects.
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

        // Display saved walking paths.
        floorPlanView.setSavedPathSegments(savedPathSegments);
    }
}
