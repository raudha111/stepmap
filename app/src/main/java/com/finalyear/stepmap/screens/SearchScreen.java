
package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import com.finalyear.stepmap.FloorPlanView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.RoomRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.model.Room;
import com.finalyear.stepmap.model.WalkablePath;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.utils.InputUtils;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates floor search, visual position selection, and navigation handoff.
 */
public final class SearchScreen {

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

    // =====================================
    // CONSTRUCTOR
    // =====================================

    public SearchScreen(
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
    // PUBLIC METHODS
    // =====================================

    /**
     * Initializes the Search screen and connects its components.
     */
    public void bind() {
        bindNavigation();
        setupNodeAuthoringButton();

        Building building = state.getSelectedBuilding();
        String floor = state.getSelectedFloor();
        String currentFloorKey = state.getSelectedFloorId();

        bindFloorContext(building, floor);
        setupFloorPlan(building, floor);
        setupUserPosition(currentFloorKey);
        setupDestinationSearch(currentFloorKey);
        bindNavigationPreview(currentFloorKey);
    }

    // =====================================
    // SCREEN SETUP
    // =====================================

    /**
     * Enable node authoring if Admin mode is active
     */
    private void setupNodeAuthoringButton() {
        View nodeAuthoringContainer =
                activity.findViewById(R.id.node_authoring_container);

        View nodeAuthoringButton =
                activity.findViewById(R.id.node_authoring_button);

        String adminPedestrianId = state.getActiveAdminPedestrianId();

        boolean isAdmin = state.isAdminSessionActive()
                && adminPedestrianId != null
                && adminPedestrianId.equals(getCurrentPedestrianId());

        nodeAuthoringContainer.setVisibility(
                isAdmin ? View.VISIBLE : View.GONE
        );

        nodeAuthoringButton.setOnClickListener(v -> {
            String currentPedestrianId = getCurrentPedestrianId();

            boolean validSession = state.isAdminSessionActive()
                    && state.getActiveAdminId() != null
                    && state.getActiveAdminPedestrianId() != null
                    && state.getActiveAdminPedestrianId()
                    .equals(currentPedestrianId);

            if (!validSession) {
                nodeAuthoringContainer.setVisibility(View.GONE);
                return;
            }

            host.showScreen(Screen.NODE_AUTHORING, true);
        });
    }

    /**
     * Connects the screen navigation buttons.
     */
    private void bindNavigation() {
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());
    }

    /**
     * Displays the selected building and floor information.
     */
    private void bindFloorContext(Building building, String floor) {
        TextView floorContext =
                activity.findViewById(R.id.floor_context);

        floorContext.setText(
                (building == null ? "Selected floor" : building.buildName)
                        + " · Floor " + floor
        );

        TextView mapStatus =
                activity.findViewById(R.id.floor_plan_status);

        boolean realTarget = building != null
                && MapRepository.MAP_FSKM.equals(building.mapId)
                && "2".equals(floor);

        if (realTarget) {
            mapStatus.setText(
                    "Floor plan not available · No verified plan asset is included"
            );
        } else {
            mapStatus.setText("Floor map unavailable · Navigation unavailable");
        }

        mapStatus.setVisibility(View.GONE);
    }

    private String getCurrentPedestrianId() {
        Pedestrian profile = profileRepository.getLocalProfile();

        return profile == null ? null : profile.getPedId();
    }

    /**
     * Initializes the floor plan and loads its saved data.
     */
    private void setupFloorPlan(Building building, String floor) {
        floorPlanView = activity.findViewById(R.id.floorPlanView);

        floorPlanView.clearSearchResultHighlight();

        loadFloorData(building, floor);
    }

    /**
     * Restores the user's visual position and configures position placement.
     */
    private void setupUserPosition(String currentFloorKey) {
        TextView startNodeState =
                activity.findViewById(R.id.start_node_state);

        Node savedUserPosition = state.getUserPosition();

        if (savedUserPosition != null
                && currentFloorKey != null
                && currentFloorKey.equals(savedUserPosition.getFloorId())) {

            floorPlanView.setUserPosition(savedUserPosition);

            startNodeState.setText("Your position has been selected.");

        } else {
            state.clearUserPosition();
            floorPlanView.setUserPosition(null);

            startNodeState.setText("Tap the floor plan to select your position.");
        }

        // Allow the user to place or change their position at any time.
        floorPlanView.setUserPositionPlacementEnabled(true);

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

            startNodeState.setText("Your position has been selected.");
        });
    }

    /**
     * Restores the destination and configures the search input.
     */
    private void setupDestinationSearch(String currentFloorKey) {
        TextInputEditText destination =
                activity.findViewById(R.id.destination_input);

        TextInputLayout destinationLayout =
                activity.findViewById(R.id.destination_layout);

        restoreDestination(destination, currentFloorKey);

        // Search icon click
        destinationLayout.setEndIconOnClickListener(v -> {
            InputUtils.hideKeyboard(activity, destination);
            searchDestination(destination, currentFloorKey);
        });

        destination.addTextChangedListener(
                InputUtils.simpleWatcher(s -> {
                    state.setDestinationQuery(s.toString());

                    floorPlanView.clearSearchResultHighlight();
                    state.clearSelectedDestinationNode();
                    state.setSelectedDestination("");
                    floorPlanView.setNodes(null);
                })
        );

        destination.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE
                    || actionId == EditorInfo.IME_ACTION_GO) {

                InputUtils.hideKeyboard(activity, v);
                searchDestination(destination, currentFloorKey);

                return true;
            }

            return false;
        });
    }

    /**
     * Connects the navigation preview button.
     */
    private void bindNavigationPreview(String currentFloorKey) {
        MaterialButton preview =
                activity.findViewById(R.id.navigation_preview_button);

        preview.setOnClickListener(v ->
                validateNavigation(currentFloorKey));
    }

    // =====================================
    // DESTINATION
    // =====================================

    /**
     * Restores a previously selected destination when it belongs to this floor.
     */
    private void restoreDestination(
            TextInputEditText destination,
            String currentFloorKey
    ) {
        Node savedDestination = state.getSelectedDestinationNode();

        if (savedDestination != null
                && currentFloorKey != null
                && currentFloorKey.equals(savedDestination.getFloorId())) {

            Node restoredDestination =
                    nodeRepository.findNode(savedDestination.getNodeId());

            if (restoredDestination != null
                    && currentFloorKey.equals(restoredDestination.getFloorId())
                    && "ROOM".equals(restoredDestination.getNodeType())) {

                state.setSelectedDestinationNode(restoredDestination);
                state.setSelectedDestination(restoredDestination.getName());
                state.setDestinationQuery(restoredDestination.getName());

                destination.setText(restoredDestination.getName());

                floorPlanView.setSearchResultNodeId(
                        restoredDestination.getNodeId()
                );
                floorPlanView.setNodes(java.util.Collections.singletonList(restoredDestination));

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
    }

    /**
     * Searches rooms on the selected floor and displays matching destinations.
     */
    private void searchDestination(
            TextInputEditText destination,
            String currentFloorKey
    ) {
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

        showRoomSelectionDialog(matchingRooms, destination);
    }

    /**
     * Displays matching rooms and handles destination selection.
     */
    private void showRoomSelectionDialog(
            List<Node> matchingRooms,
            TextInputEditText destination
    ) {
        String[] roomNames = new String[matchingRooms.size()];

        for (int i = 0; i < matchingRooms.size(); i++) {
            roomNames[i] = matchingRooms.get(i).getName();
        }

        View dialogContent = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_room_selection, null, false);

        ListView roomList = dialogContent.findViewById(
                R.id.room_selection_list
        );

        ArrayAdapter<String> roomAdapter = new ArrayAdapter<String>(
                activity, 0, roomNames
        ) {
            @Override
            public View getView(
                    int position,
                    View convertView,
                    ViewGroup parent
            ) {
                TextView roomItem = convertView == null
                        ? (TextView) LayoutInflater.from(activity).inflate(
                        R.layout.item_room_selection,
                        parent,
                        false
                )
                        : (TextView) convertView;

                roomItem.setText(getItem(position));

                return roomItem;
            }
        };

        roomList.setAdapter(roomAdapter);

        androidx.appcompat.app.AlertDialog dialog =
                new MaterialAlertDialogBuilder(activity)
                        .setView(dialogContent)
                        .setNegativeButton("Cancel", null)
                        .create();

        roomList.setOnItemClickListener((parent, view, position, id) -> {
            Node selectedRoom = matchingRooms.get(position);

            destination.setText(selectedRoom.getName());

            state.setSelectedDestinationNode(selectedRoom);
            state.setSelectedDestination(selectedRoom.getName());

            floorPlanView.setSearchResultNodeId(selectedRoom.getNodeId());
            floorPlanView.focusOnNode(selectedRoom);
            floorPlanView.setNodes(java.util.Collections.singletonList(selectedRoom));

            dialog.dismiss();
        });

        dialog.show();
    }

    /**
     * Clears a destination that no longer belongs to the selected floor.
     */
    private void clearSelectedDestination() {
        state.clearSelectedDestinationNode();
        state.setSelectedDestination("");
        state.setDestinationQuery("");
    }

    // =====================================
    // NAVIGATION
    // =====================================

    /**
     * Validates the selected destination and visual starting position.
     */
    private void validateNavigation(String currentFloorKey) {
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
                || !currentFloorKey.equals(
                state.getSelectedFloorRecord().getFloorId())) {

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
    }

    // =====================================
    // FLOOR DATA
    // =====================================

    /**
     * Loads saved nodes and walking paths for the selected floor.
     */
    private void loadFloorData(Building building, String floor) {
        if (building == null || floor == null || floor.isEmpty()) {
            floorPlanView.setNodes(null);
            floorPlanView.setSavedPathSegments(null);
            return;
        }

        String floorKey = state.getSelectedFloorId();

        List<Node> nodes = nodeRepository.getNodes(floorKey);

        floorPlanView.setNodes(null);
        floorPlanView.setSavedPathSegments(null);

        List<WalkablePath> savedPaths =
                walkPathRepository.getPaths(floorKey);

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

    }
}
