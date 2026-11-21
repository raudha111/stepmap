package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.util.Log;
import android.widget.TextView;

import com.finalyear.stepmap.FloorPlanView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.algorithm.ProductionFloorGraph;
import com.finalyear.stepmap.algorithm.ProductionGraphBuilder;
import com.finalyear.stepmap.data.NodeRepository;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.data.RoomRepository;
import com.finalyear.stepmap.data.WalkPathRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.model.Room;
import com.finalyear.stepmap.pdr.PDRMovement;
import com.finalyear.stepmap.state.AppState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Displays the selected floor and calculates one initial route when the screen opens.
public final class NavigationScreen {

    private static final String TAG = "PDRMovement";

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final AppState state;
    private final NodeRepository nodeRepository;
    private final WalkPathRepository walkPathRepository;
    private final RoomRepository roomRepository;
    private ProfileRepository profileRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;
    private final ProductionGraphBuilder graphBuilder = new ProductionGraphBuilder();

    private Views views;
    private ProductionFloorGraph floorGraph;
    private List<Node> calculatedRouteNodes = Collections.emptyList();
    private Node movementPosition;
    private String movementFloorId;
    private double pixelsPerStep;
    private boolean movementReady;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Stores the dependencies required to bind and operate the navigation screen.
    public NavigationScreen(
            Activity activity,
            AppState state,
            NodeRepository nodeRepository,
            WalkPathRepository walkPathRepository,
            RoomRepository roomRepository,
            DialogManager dialogs,
            ScreenHost host) {
        this.activity = activity;
        this.state = state;
        this.nodeRepository = nodeRepository;
        this.walkPathRepository = walkPathRepository;
        this.roomRepository = roomRepository;
        this.dialogs = dialogs;
        this.host = host;
    }

    // Supplies the profile repository used to initialize stride for navigation movement.
    public void setProfileRepository(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    // =====================================
    // INITIALIZATION
    // =====================================

    // Binds the display and performs the one route calculation for this screen opening.
    public void bind() {
        views = bindViews();
        clearMapOverlays();
        views.destination.setText("Destination not selected");
        views.status.setText("Blue directional marker: visual user-position placeholder only. "
                + "It is not a verified position or valid route start. No route is calculated.");
        bindFloorContext();
        bindListeners();
        initializeMovement();
        calculateInitialRoute();
    }

    // Applies one detected step using the latest valid compass heading.
    public void onDetectedStep(float headingDegrees) {
        if (!movementReady || views == null) {
            return;
        }
        if (Float.isNaN(headingDegrees) || Float.isInfinite(headingDegrees)) {
            Log.w(TAG, "Step ignored because the current heading is invalid");
            return;
        }

        Node currentPosition = state.getUserPosition();
        if (currentPosition == null
                || currentPosition != movementPosition
                || currentPosition.getCoordinate() == null
                || !movementFloorId.equals(currentPosition.getFloorId())) {
            Log.e(TAG, "Step ignored because the active Navigation position is unavailable");
            movementReady = false;
            return;
        }

        MapCoordinate displacement = PDRMovement.calculateDisplacementPixels(
                pixelsPerStep,
                headingDegrees
        );
        double nextX = currentPosition.getCoordinate().getXCoord() + displacement.getXCoord();
        double nextY = currentPosition.getCoordinate().getYCoord() + displacement.getYCoord();
        if (!isFinite(nextX) || !isFinite(nextY)) {
            Log.e(TAG, "Step ignored because the accumulated map coordinate is invalid");
            return;
        }

        Node updatedPosition = new Node(
                currentPosition.getNodeId(),
                currentPosition.getName(),
                new MapCoordinate(nextX, nextY),
                currentPosition.getNodeType(),
                currentPosition.getFloorId()
        );
        state.setUserPosition(updatedPosition);
        movementPosition = updatedPosition;
        views.map.setUserPosition(updatedPosition);
    }

    // =====================================
    // VIEW BINDING
    // =====================================

    // Retrieves the navigation screen views from the activity layout.
    private Views bindViews() {
        return new Views(
                activity.findViewById(R.id.navigation_map),
                activity.findViewById(R.id.navigation_destination),
                activity.findViewById(R.id.navigation_floor_context),
                activity.findViewById(R.id.navigation_status)
        );
    }

    // =====================================
    // MAP SETUP
    // =====================================

    // Clears existing map overlays and resets the route state.
    private void clearMapOverlays() {
        views.map.setDirectionalUserPositionMarkerEnabled(true);
        views.map.setUserPositionHeadingDegrees(Float.NaN);
        views.map.setNodePlacementEnabled(false);
        views.map.setUserPositionPlacementEnabled(false);
        views.map.setNodes(null);
        views.map.setPathNodes(null);
        views.map.setSavedPathSegments(null);
        views.map.setCalculatedRoute(null);
        views.map.setHighlightedNodeIds(null);
        views.map.clearSearchResultHighlight();
        views.map.setUserPosition(null);
        floorGraph = null;
        calculatedRouteNodes = Collections.emptyList();
    }

    // Loads the profile stride and floor scale once for the active movement session.
    private void initializeMovement() {
        if (profileRepository == null) {
            Log.e(TAG, "Movement unavailable: profile repository is not initialized");
            return;
        }
        Node selectedPosition = state.getUserPosition();
        Floor floor = state.getSelectedFloorRecord();
        String floorId = state.getSelectedFloorId();
        if (movementReady
                && selectedPosition == movementPosition
                && floorId != null
                && floorId.equals(movementFloorId)) {
            return;
        }

        movementReady = false;
        movementPosition = null;
        if (selectedPosition == null
                || selectedPosition.getCoordinate() == null
                || floor == null
                || floorId == null
                || !floorId.equals(floor.getFloorId())
                || !floorId.equals(selectedPosition.getFloorId())
                || !"USER_POSITION".equals(selectedPosition.getNodeType())
                || !isFinite(selectedPosition.getCoordinate().getXCoord())
                || !isFinite(selectedPosition.getCoordinate().getYCoord())) {
            Log.e(TAG, "Movement unavailable: a valid starting position and selected floor are required");
            return;
        }

        Pedestrian profile = profileRepository.getLocalProfile();
        if (profile == null) {
            Log.e(TAG, "Movement unavailable: no local pedestrian profile exists");
            return;
        }

        final double storedStepLength;
        try {
            storedStepLength = profileRepository.getStepLengthMetres(profile.getPedId());
            pixelsPerStep = PDRMovement.calculatePixelsPerStep(storedStepLength, floor);
        } catch (IllegalArgumentException | IllegalStateException error) {
            Log.e(TAG, "Movement unavailable: stride or floor calibration is invalid", error);
            return;
        }

        movementPosition = selectedPosition;
        movementFloorId = floorId;
        movementReady = true;
        Log.i(TAG, "Movement initialized for floor " + floorId
                + " with pixelsPerStep=" + pixelsPerStep);
    }

    // =====================================
    // FLOOR CONTEXT
    // =====================================

    // Displays the selected building and floor information.
    private void bindFloorContext() {
        Floor floor = state.getSelectedFloorRecord();
        Building building = state.getSelectedBuilding();

        if (floor == null) {
            views.floorContext.setText("Floor information unavailable");
            return;
        }

        String buildingName = building == null
                ? "Selected building"
                : building.getBuildName();

        views.floorContext.setText(buildingName + " · Floor " + floor.getFloorNumber());
    }

    // =====================================
    // EVENT LISTENERS
    // =====================================

    // Connects the navigation controls to their corresponding actions.
    private void bindListeners() {
        activity.findViewById(R.id.navigation_back)
                .setOnClickListener(v -> host.navigateBack());

        activity.findViewById(R.id.stop_navigation)
                .setOnClickListener(v -> dialogs.showConfirmation(
                        "Leave navigation display?",
                        "No navigation session is active. Return to the floor search?",
                        "Return",
                        host::navigateBack));
    }

    // =====================================
    // ROUTE CALCULATION
    // =====================================

    // Loads persisted graph data, resolves the room destination, and calculates one route.
    private void calculateInitialRoute() {
        String floorId = state.getSelectedFloorId();
        Floor floor = state.getSelectedFloorRecord();

        if (floorId == null || floor == null || !floorId.equals(floor.getFloorId())) {
            fail("Selected floor is unavailable. No route is calculated.");
            return;
        }

        try {
            floorGraph = graphBuilder.buildForFloor(
                    floorId,
                    nodeRepository,
                    walkPathRepository);
        } catch (RuntimeException error) {
            fail("Floor graph could not be loaded. No route is calculated.");
            return;
        }

        if (floorGraph.getNodes().isEmpty()) {
            fail("The selected floor has no graph nodes. No route is calculated.");
            return;
        }

        Node destination = resolvePersistedDestination(floorId);

        if (destination == null) {
            fail("Selected destination is not a persisted room node on this floor.");
            return;
        }

        views.destination.setText(
                destination.getName() == null || destination.getName().trim().isEmpty()
                        ? "Destination not selected"
                        : destination.getName());

        views.map.setNodes(Collections.singletonList(destination));

        Node userPosition = state.getUserPosition();

        if (userPosition == null
                || userPosition.getCoordinate() == null
                || !floorId.equals(userPosition.getFloorId())
                || !"USER_POSITION".equals(userPosition.getNodeType())
                || !isFinite(userPosition.getCoordinate().getXCoord())
                || !isFinite(userPosition.getCoordinate().getYCoord())) {
            fail("No valid user position is available. No route is calculated.");
            return;
        }

        // Render the existing AppState node and route from its exact original-image coordinate.
        // The nearest graph node is used only as Dijkstra's start; the marker is never moved.
        views.map.setUserPosition(userPosition);

        MapCoordinate userCoordinate = userPosition.getCoordinate();
        Node nearestNode = floorGraph.findNearestNode(userCoordinate);

        if (nearestNode == null) {
            fail("No coordinate-bearing graph node is available. No route is calculated.");
            return;
        }

        if (!floorGraph.hasIncidentEdges(destination.getNodeId())) {
            fail("The selected room node has no persisted connection. No route is calculated.");
            return;
        }

        ProductionFloorGraph.Route route;

        try {
            route = floorGraph.findRoute(
                    nearestNode.getNodeId(),
                    destination.getNodeId());
        } catch (RuntimeException error) {
            fail("Route calculation failed. No route is displayed.");
            return;
        }

        if (!route.isReachable()) {
            fail("The destination is unreachable from the nearest graph node. No route is calculated.");
            return;
        }

        if (!displayCalculatedRoute(route, destination)) {
            fail("The calculated route contains invalid floor data. No route is displayed.");
            return;
        }

        views.status.setText("Calculated route displayed. The blue marker shows estimated position; "
                + "routing starts at the nearest graph node.");
    }

    // =====================================
    // DESTINATION VALIDATION
    // =====================================

    // Confirms that the selected destination is a persisted room node on the selected floor.
    private Node resolvePersistedDestination(String floorId) {
        Node selected = state.getSelectedDestinationNode();

        if (selected == null
                || !floorId.equals(selected.getFloorId())
                || !"ROOM".equals(selected.getNodeType())) {
            return null;
        }

        boolean linkedRoomExists = false;

        for (Room room : roomRepository.getRoomsForFloor(floorId)) {
            if (selected.getNodeId().equals(room.getNodeId())) {
                linkedRoomExists = true;
                break;
            }
        }

        if (!linkedRoomExists) {
            return null;
        }

        Node persisted = floorGraph.findNode(selected.getNodeId());

        if (persisted == null
                || persisted.getCoordinate() == null
                || !floorId.equals(persisted.getFloorId())
                || !"ROOM".equals(persisted.getNodeType())) {
            return null;
        }

        return persisted;
    }

    // =====================================
    // ROUTE DISPLAY
    // =====================================

    // Validates the calculated route against persisted floor nodes before displaying it.
    private boolean displayCalculatedRoute(
            ProductionFloorGraph.Route route,
            Node destination) {
        if (route == null || !route.isReachable()) {
            return false;
        }

        List<Node> routeNodes = route.getNodes();

        if (routeNodes.isEmpty()
                || !destination.getNodeId().equals(
                routeNodes.get(routeNodes.size() - 1).getNodeId())) {
            return false;
        }

        List<Node> persistedRouteNodes = new ArrayList<>();

        for (Node node : routeNodes) {
            if (node == null || !floorGraph.getFloorId().equals(node.getFloorId())) {
                return false;
            }

            Node persisted = floorGraph.findNode(node.getNodeId());

            if (persisted == null || persisted.getCoordinate() == null) {
                return false;
            }

            persistedRouteNodes.add(persisted);
        }

        calculatedRouteNodes = new ArrayList<>(persistedRouteNodes);
        views.map.setCalculatedRoute(calculatedRouteNodes);
        return true;
    }

    // =====================================
    // VALIDATION
    // =====================================

    // Checks whether a numeric coordinate is finite.
    private boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    // =====================================
    // FAILURE HANDLING
    // =====================================

    // Clears the calculated route and displays the reason it could not be produced.
    private void fail(String message) {
        calculatedRouteNodes = Collections.emptyList();
        views.map.setCalculatedRoute(null);
        views.status.setText(message);
    }

    // =====================================
    // VIEW REFERENCES
    // =====================================

    // Stores the screen references required by navigation setup and route processing.
    private static final class Views {
        final FloorPlanView map;
        final TextView destination;
        final TextView floorContext;
        final TextView status;

        // Stores the bound screen references.
        Views(
                FloorPlanView map,
                TextView destination,
                TextView floorContext,
                TextView status) {
            this.map = map;
            this.destination = destination;
            this.floorContext = floorContext;
            this.status = status;
        }
    }
}
