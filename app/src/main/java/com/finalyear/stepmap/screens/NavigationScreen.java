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
import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.model.MapCoordinate;
import com.finalyear.stepmap.model.Node;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.model.Room;
import com.finalyear.stepmap.pdr.PDRMovement;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.data.TrackRepository;
import com.finalyear.stepmap.model.Track;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Displays the selected floor and calculates one initial route when the screen opens.
public final class NavigationScreen {

    private static final String TAG = "PDRMovement";
    private static final double CORRECTION_RADIUS_METRES = 2.0;
    private static final double AMBIGUOUS_ANCHOR_MARGIN_METRES = 0.25;
    private static final double MAX_ROUTE_CROSS_TRACK_DISTANCE_METRES = 2.0;
    private static final double ROUTE_SEGMENT_SWITCH_MARGIN_METRES = 0.25;
    private static final double PROJECTION_ROUTE_SEPARATION_METRES = 2.0;
    private static final double ARRIVAL_THRESHOLD_METRES = 2.5;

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
    private final TrackRepository trackRepository;

    private Views views;
    private ProductionFloorGraph floorGraph;
    private List<Node> calculatedRouteNodes = Collections.emptyList();
    private Node movementPosition;
    private String movementFloorId;
    private double pixelsPerStep;
    private double metresPerPixel;
    private double correctionRadiusPixels;
    private boolean movementReady;
    private List<Node> correctionAnchors = Collections.emptyList();
    private List<Node> activeRouteNodes = Collections.emptyList();
    private final Set<String> suppressedAnchorIds = new HashSet<>();
    private String arrivalDestinationId;
    private int consecutiveArrivalUpdates;
    private boolean arrivalDialogShown;

    private String trackStartTimestamp;
    private String trackPedId;
    private String trackRoomId;
    private String trackFloorId;
    private String trackStartNodeId;
    private boolean trackSaveAttempted;

    private MapCoordinate rawPdrPosition;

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
        this.trackRepository = new TrackRepository(activity);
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

        views.destination.setText("Destination");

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

        // EVALUATION METRIC
        // Accumulate raw PDR coordinates independently of map-matching corrections.
        if (rawPdrPosition == null) {
            Log.e(TAG, "Step ignored because raw PDR position is unavailable");
            return;
        }

        double rawNextX = rawPdrPosition.getXCoord() + displacement.getXCoord();
        double rawNextY = rawPdrPosition.getYCoord() + displacement.getYCoord();

        if (!isFinite(rawNextX) || !isFinite(rawNextY)) {
            Log.e(TAG, "Step ignored because raw PDR coordinates are invalid");
            return;
        }

        rawPdrPosition = new MapCoordinate(rawNextX, rawNextY);
        // STOP

        double nextX = currentPosition.getCoordinate().getXCoord() + displacement.getXCoord();
        double nextY = currentPosition.getCoordinate().getYCoord() + displacement.getYCoord();
        if (!isFinite(nextX) || !isFinite(nextY)) {
            Log.e(TAG, "Step ignored because the accumulated map coordinate is invalid");
            return;
        }

        MapCoordinate predictedPosition = new MapCoordinate(nextX, nextY);
        Node correctionAnchor = findCorrectionAnchor(predictedPosition);
        if (correctionAnchor != null) {
            MapCoordinate beforeCorrection = predictedPosition;
            predictedPosition = correctionAnchor.getCoordinate();
            Log.i(TAG, "Position corrected to anchor=" + correctionAnchor.getNodeId()
                    + " distanceMetres=" + distancePixels(
                            beforeCorrection, correctionAnchor.getCoordinate()) * metresPerPixel
                    + " before=(" + beforeCorrection.getXCoord() + ","
                    + beforeCorrection.getYCoord() + ")"
                    + " after=(" + predictedPosition.getXCoord() + ","
                    + predictedPosition.getYCoord() + ")");
        }

        Node updatedPosition = new Node(
                currentPosition.getNodeId(),
                currentPosition.getName(),
                predictedPosition,
                currentPosition.getNodeType(),
                currentPosition.getFloorId()
        );
        state.setUserPosition(updatedPosition);
        movementPosition = updatedPosition;
        views.map.setUserPosition(updatedPosition);
        updateDisplayedRouteForPosition(updatedPosition);
        updateArrivalStatus(updatedPosition);
    }

    // =====================================
    // VIEW BINDING
    // =====================================

    // Retrieves the navigation screen views from the activity layout.
    private Views bindViews() {
        return new Views(
                activity.findViewById(R.id.navigation_map),
                activity.findViewById(R.id.navigation_destination),
                activity.findViewById(R.id.arrival_banner)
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
        //Node selectedPosition = state.getUserPosition();
        //Floor floor = state.getSelectedFloorRecord();
        //String floorId = state.getSelectedFloorId();
        //if (movementReady
        //        && selectedPosition == movementPosition
        //        && floorId != null
        //        && floorId.equals(movementFloorId)) {
        //    return;
        //}

        Floor floor = state.getSelectedFloorRecord();
        String floorId = state.getSelectedFloorId();

        if (movementReady
                && movementPosition == state.getUserPosition()
                && floorId != null
                && floorId.equals(movementFloorId)) {
            return;
        }

        // TEMPORARY: Use AUTO_016 as the fixed starting position.
        if (floor == null || floorId == null) {
            Log.e(TAG, "Movement unavailable: selected floor is invalid");
            return;
        }

        Node autoStartNode = nodeRepository.findNode("AUTO_016");

        if (autoStartNode == null
                || !autoStartNode.isAutoGenerated()
                || !floorId.equals(autoStartNode.getFloorId())
                || autoStartNode.getCoordinate() == null) {
            Log.e(TAG, "Movement unavailable: AUTO_016 is missing or invalid");
            return;
        }

        Node selectedPosition = new Node(
                "USER_POSITION",
                "User Position",
                new MapCoordinate(
                        autoStartNode.getCoordinate().getXCoord(),
                        autoStartNode.getCoordinate().getYCoord()
                ),
                "USER_POSITION",
                floorId
        );

        state.setUserPosition(selectedPosition);

        movementReady = false;
        movementPosition = null;

        correctionAnchors = Collections.emptyList();
        activeRouteNodes = Collections.emptyList();
        suppressedAnchorIds.clear();
        resetArrivalTracking();
        trackSaveAttempted = false;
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

        trackStartTimestamp = getCurrentTimestamp();
        trackPedId = profile.getPedId();
        trackFloorId = floorId;

        // These are populated during route calculation.
        trackRoomId = null;
        trackStartNodeId = null;

        final double storedStepLength;
        try {
            storedStepLength = profileRepository.getStepLengthMetres(profile.getPedId());
            pixelsPerStep = PDRMovement.calculatePixelsPerStep(storedStepLength, floor);
            metresPerPixel = floor.getMetresPerPixel();
            correctionRadiusPixels = CORRECTION_RADIUS_METRES / metresPerPixel;
        } catch (IllegalArgumentException | IllegalStateException error) {
            Log.e(TAG, "Movement unavailable: stride or floor calibration is invalid", error);
            return;
        }
        if (!isFinite(correctionRadiusPixels) || correctionRadiusPixels <= 0.0) {
            Log.e(TAG, "Movement unavailable: correction radius in map pixels is invalid");
            return;
        }

        movementPosition = selectedPosition;
        movementFloorId = floorId;

        // EVALUATION METRIC
        rawPdrPosition = new MapCoordinate(
                selectedPosition.getCoordinate().getXCoord(),
                selectedPosition.getCoordinate().getYCoord()
        );

        movementReady = true;
        Log.i(TAG, "Movement initialized for floor " + floorId
                + " with pixelsPerStep=" + pixelsPerStep);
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
                        "Leave navigation?",
                        "Return to the floor search?",
                        "Return",
                        this::stopNavigation
                ));

        activity.findViewById(R.id.confirm_arrival_button)
                .setOnClickListener(v -> confirmManualArrival());

    }

    // Ends the navigation session and clears the selected destination and starting position.
    private void stopNavigation() {
        state.setSelectedDestinationNode(null);
        state.setUserPosition(null);

        resetArrivalTracking();
        movementReady = false;
        movementPosition = null;
        movementFloorId = null;

        // EVALUATION METRIC
        rawPdrPosition = null;

        host.navigateBack();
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
        updateArrivalDestination(destination.getNodeId());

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

        if (nearestNode == null || nearestNode.getCoordinate() == null) {
            fail("No coordinate-bearing graph node is available. No route is calculated.");
            movementReady = false;
            return;
        }

        // =====================================
        // STARTING POSITION VALIDATION
        // =====================================

        double startingDistanceMetres = distancePixels(
                userCoordinate,
                nearestNode.getCoordinate()
        ) * floor.getMetresPerPixel();

        Log.i(TAG, "Nearest starting node=" + nearestNode.getNodeId()
                + " distanceMetres=" + startingDistanceMetres);

        if (!isFinite(startingDistanceMetres)
                || startingDistanceMetres > CORRECTION_RADIUS_METRES) {

            fail("Starting position is too far from the mapped path. No route is calculated.");
            dialogs.showTooFar(() -> {
                state.setUserPosition(null);
                host.navigateBack();
            });
            movementReady = false;
            trackStartNodeId = null;
            trackRoomId = null;
            return;
        }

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

        // Capture Track session after a valid route is displayed.
        trackStartNodeId = nearestNode.getNodeId();
        trackRoomId = null;

        for (Room room : roomRepository.getRoomsForFloor(floorId)) {
            if (destination.getNodeId().equals(room.getNodeId())) {
                trackRoomId = room.getRoomId();
                break;
            }
        }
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
        if (!sameRoute(activeRouteNodes, calculatedRouteNodes)) {
            suppressedAnchorIds.clear();
        }
        activeRouteNodes = new ArrayList<>(calculatedRouteNodes);
        List<Node> routeAnchors = new ArrayList<>();
        for (Node node : calculatedRouteNodes) {
            if (node.isAutoGenerated()) {
                routeAnchors.add(node);
            }
        }
        correctionAnchors = routeAnchors;
        views.map.setCalculatedRoute(calculatedRouteNodes);
        updateDisplayedRouteForPosition(state.getUserPosition());
        return true;
    }

    // Rebuilds the visible route tail from the current position without changing the full route.
    private void updateDisplayedRouteForPosition(Node position) {
        if (calculatedRouteNodes.size() < 2
                || position == null
                || position.getCoordinate() == null) {
            views.map.setCalculatedRoute(calculatedRouteNodes);
            return;
        }

        Floor floor = state.getSelectedFloorRecord();
        if (floor == null) {
            views.map.setCalculatedRoute(calculatedRouteNodes);
            return;
        }
        double metresPerPixel = floor.getMetresPerPixel();
        if (!isFinite(metresPerPixel) || metresPerPixel <= 0.0) {
            views.map.setCalculatedRoute(calculatedRouteNodes);
            return;
        }

        List<Node> remainingRoute = buildRemainingRoute(
                position.getCoordinate(),
                metresPerPixel
        );
        views.map.setCalculatedRoute(remainingRoute == null
                ? calculatedRouteNodes
                : remainingRoute);
    }

    // Confirms arrival after two consecutive position updates inside the destination radius.
    private void updateArrivalStatus(Node position) {
        Node selectedDestination = state.getSelectedDestinationNode();
        if (selectedDestination == null || selectedDestination.getNodeId() == null) {
            consecutiveArrivalUpdates = 0;
            return;
        }
        updateArrivalDestination(selectedDestination.getNodeId());

        Node routeEndpoint = calculatedRouteNodes.isEmpty()
                ? null : calculatedRouteNodes.get(calculatedRouteNodes.size() - 1);
        if (position == null
                || position.getCoordinate() == null
                || routeEndpoint == null
                || !selectedDestination.getNodeId().equals(
                        routeEndpoint.getNodeId())
                || !movementFloorId.equals(position.getFloorId())) {
            consecutiveArrivalUpdates = 0;
            return;
        }

        Floor floor = state.getSelectedFloorRecord();
        if (floor == null
                || !movementFloorId.equals(floor.getFloorId())
                || !movementFloorId.equals(routeEndpoint.getFloorId())
                || routeEndpoint.getCoordinate() == null) {
            consecutiveArrivalUpdates = 0;
            return;
        }

        double scale = floor.getMetresPerPixel();
        double deltaX = position.getCoordinate().getXCoord()
                - routeEndpoint.getCoordinate().getXCoord();
        double deltaY = position.getCoordinate().getYCoord()
                - routeEndpoint.getCoordinate().getYCoord();
        double distanceMetres = Math.hypot(deltaX, deltaY) * scale;
        if (!isFinite(scale) || scale <= 0.0 || !isFinite(distanceMetres)) {
            consecutiveArrivalUpdates = 0;
            return;
        }

        if (distanceMetres <= ARRIVAL_THRESHOLD_METRES) {
            consecutiveArrivalUpdates++;
        } else {
            consecutiveArrivalUpdates = 0;
        }

        if (consecutiveArrivalUpdates >= 2 && !arrivalDialogShown) {
            arrivalDialogShown = true;
            disableConfirmArrivalButton();
            views.arrivalBanner.setVisibility(View.VISIBLE);
            Log.i(TAG, "Arrival confirmed at destination: " + arrivalDestinationId);
            saveCompletedTrack();
        }
    }

    // Saves the completed navigation session to TB_TRACK.
    private void saveCompletedTrack() {

        if (trackSaveAttempted) {
            Log.w(TAG, "Track save skipped: save already attempted");
            return;
        }

        trackSaveAttempted = true;

        if (trackStartTimestamp == null
                || trackPedId == null
                || trackRoomId == null
                || trackFloorId == null
                || trackStartNodeId == null) {

            Log.e(TAG, "Track save failed: session metadata is incomplete");
            return;
        }

        String trackEndTimestamp = getCurrentTimestamp();

        Track track = new Track(
                null,
                trackStartTimestamp,
                trackEndTimestamp,
                trackEndTimestamp,
                trackPedId,
                trackRoomId,
                trackFloorId,
                trackStartNodeId
        );

        try {
            String insertedId = trackRepository.insertTrack(track);

            if (insertedId != null) {
                Log.i(TAG, "Track saved successfully: " + insertedId);
            } else {
                Log.e(TAG, "Track save failed: database insert returned false");
            }

        } catch (RuntimeException error) {
            Log.e(TAG, "Track save failed due to a database error", error);
        }
    }

    // Resets arrival confirmation when a new movement session starts.
    private void resetArrivalTracking() {
        arrivalDestinationId = null;
        consecutiveArrivalUpdates = 0;
        arrivalDialogShown = false;

        if (views != null && views.arrivalBanner != null) {
            views.arrivalBanner.setVisibility(View.GONE);
        }
    }

    // Starts fresh arrival confirmation when the selected destination changes.
    private void updateArrivalDestination(String destinationId) {
        if (!destinationId.equals(arrivalDestinationId)) {
            arrivalDestinationId = destinationId;
            consecutiveArrivalUpdates = 0;
            arrivalDialogShown = false;

            if (views != null && views.arrivalBanner != null) {
                views.arrivalBanner.setVisibility(View.GONE);
            }
        }
    }

    // Projects the position onto the nearest unambiguous route segment and returns its remaining tail.
    // Returns the part of the route the user has not passed yet, or null to show the full route.
    // calculatedRouteNodes is only read here, so walking back restores the hidden trail.
    private List<Node> buildRemainingRoute(MapCoordinate position, double metresPerPixel) {
        double switchMarginPixels = ROUTE_SEGMENT_SWITCH_MARGIN_METRES / metresPerPixel;
        double maxOffRoutePixels = MAX_ROUTE_CROSS_TRACK_DISTANCE_METRES / metresPerPixel;

        int bestIndex = -1;
        double bestDistance = Double.POSITIVE_INFINITY;
        double bestFraction = 0.0;
        double bestX = 0.0;
        double bestY = 0.0;

        for (int i = 0; i < calculatedRouteNodes.size() - 1; i++) {
            MapCoordinate start = calculatedRouteNodes.get(i).getCoordinate();
            MapCoordinate end = calculatedRouteNodes.get(i + 1).getCoordinate();
            if (start == null || end == null) {
                continue;
            }

            double segmentX = end.getXCoord() - start.getXCoord();
            double segmentY = end.getYCoord() - start.getYCoord();
            double lengthSquared = segmentX * segmentX + segmentY * segmentY;
            if (!isFinite(lengthSquared) || lengthSquared <= 0.0) {
                continue;
            }

            // Project the position onto this segment (0 = segment start, 1 = segment end).
            double fraction = ((position.getXCoord() - start.getXCoord()) * segmentX
                    + (position.getYCoord() - start.getYCoord()) * segmentY) / lengthSquared;
            fraction = Math.max(0.0, Math.min(1.0, fraction));
            double projectionX = start.getXCoord() + fraction * segmentX;
            double projectionY = start.getYCoord() + fraction * segmentY;
            double distance = Math.hypot(
                    position.getXCoord() - projectionX,
                    position.getYCoord() - projectionY
            );

            // Segments are visited in route order, so on a near-tie the earlier one is kept.
            // That is the safe side: at worst a little extra trail stays visible.
            if (distance < bestDistance - switchMarginPixels) {
                bestIndex = i;
                bestDistance = distance;
                bestFraction = fraction;
                bestX = projectionX;
                bestY = projectionY;
            }
        }

        // No usable segment, or the user is too far from the route: show the full route.
        if (bestIndex < 0 || bestDistance > maxOffRoutePixels) {
            return null;
        }

        List<Node> remainingRoute = new ArrayList<>();
        if (bestFraction < 1.0) {
            // Start the visible trail exactly at the user's projected point on the route.
            Node segmentStart = calculatedRouteNodes.get(bestIndex);
            remainingRoute.add(new Node(
                    "__ROUTE_TAIL_START__",
                    "Route tail start",
                    new MapCoordinate(bestX, bestY),
                    segmentStart.getNodeType(),
                    segmentStart.getFloorId()
            ));
        }
        remainingRoute.addAll(calculatedRouteNodes.subList(
                bestIndex + 1,
                calculatedRouteNodes.size()
        ));
        return remainingRoute;
    }

    // =====================================
    // VALIDATION
    // =====================================

    // Checks whether a numeric coordinate is finite.
    private boolean isFinite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }

    // Selects the nearest unambiguous eligible route anchor within the correction radius.
    private Node findCorrectionAnchor(MapCoordinate position) {
        Node nearestAnchor = null;
        double nearestDistance = Double.POSITIVE_INFINITY;
        double secondNearestDistance = Double.POSITIVE_INFINITY;

        for (Node anchor : correctionAnchors) {
            if (anchor == null || anchor.getCoordinate() == null) {
                continue;
            }
            double distance = distancePixels(position, anchor.getCoordinate());
            if (!isFinite(distance)) {
                continue;
            }

            if (suppressedAnchorIds.contains(anchor.getNodeId())
                    && distance > correctionRadiusPixels) {
                suppressedAnchorIds.remove(anchor.getNodeId());
            }

            if (distance > correctionRadiusPixels) {
                continue;
            }
            if (distance < nearestDistance) {
                secondNearestDistance = nearestDistance;
                nearestDistance = distance;
                nearestAnchor = anchor;
            } else if (distance < secondNearestDistance) {
                secondNearestDistance = distance;
            }
        }

        if (nearestAnchor == null
                || suppressedAnchorIds.contains(nearestAnchor.getNodeId())) {
            return null;
        }
        if (secondNearestDistance < Double.POSITIVE_INFINITY
                && (secondNearestDistance - nearestDistance) * metresPerPixel
                <= AMBIGUOUS_ANCHOR_MARGIN_METRES) {
            return null;
        }

        suppressedAnchorIds.add(nearestAnchor.getNodeId());
        return nearestAnchor;
    }

    // Measures distance between two original-image coordinates in map pixels.
    private double distancePixels(MapCoordinate first, MapCoordinate second) {
        return Math.hypot(
                first.getXCoord() - second.getXCoord(),
                first.getYCoord() - second.getYCoord()
        );
    }

    // Compares ordered route nodes so a rebind preserves correction latches only for the same route.
    private boolean sameRoute(List<Node> first, List<Node> second) {
        if (first.size() != second.size()) {
            return false;
        }
        for (int i = 0; i < first.size(); i++) {
            Node firstNode = first.get(i);
            Node secondNode = second.get(i);
            if (!firstNode.getNodeId().equals(secondNode.getNodeId())
                    || !firstNode.getFloorId().equals(secondNode.getFloorId())
                    || firstNode.isAutoGenerated() != secondNode.isAutoGenerated()
                    || Double.compare(firstNode.getCoordinate().getXCoord(),
                            secondNode.getCoordinate().getXCoord()) != 0
                    || Double.compare(firstNode.getCoordinate().getYCoord(),
                            secondNode.getCoordinate().getYCoord()) != 0) {
                return false;
            }
        }
        return true;
    }

    // Saves the navigation track when the user manually confirms arrival.
    private void confirmManualArrival() {
        if (arrivalDialogShown || trackSaveAttempted) {
            return;
        }

        arrivalDialogShown = true;
        consecutiveArrivalUpdates = 2;

        disableConfirmArrivalButton();

        if (views != null && views.arrivalBanner != null) {
            views.arrivalBanner.setVisibility(View.VISIBLE);
        }

        Log.i(TAG, "Arrival manually confirmed by user");

        saveCompletedTrack();
    }

    // =====================================
    // FAILURE HANDLING
    // =====================================

    // Clears the calculated route and displays the reason it could not be produced.
    private void fail(String message) {
        calculatedRouteNodes = Collections.emptyList();
        activeRouteNodes = Collections.emptyList();
        correctionAnchors = Collections.emptyList();
        suppressedAnchorIds.clear();
        views.map.setCalculatedRoute(null);
        Log.e(TAG, message);
    }

    // =====================================
    // VIEW REFERENCES
    // =====================================

    // Stores the screen references required by navigation setup and route processing.
    private static final class Views {
        final FloorPlanView map;
        final TextView destination;
        final View arrivalBanner;

        Views(FloorPlanView map, TextView destination, View arrivalBanner) {
            this.map = map;
            this.destination = destination;
            this.arrivalBanner = arrivalBanner;
        }
    }

    // =====================================
    // HELPER METHODS
    // =====================================

    private String getCurrentTimestamp() {
        return new SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss",
                Locale.US
        ).format(new Date());
    }

    private void disableConfirmArrivalButton() {
        View confirmButton = activity.findViewById(R.id.confirm_arrival_button);

        if (confirmButton != null) {
            confirmButton.setEnabled(false);
            confirmButton.setAlpha(0.5f);
        }
    }

    // EVALUATION METRIC
    // Returns a copy of the current uncorrected PDR coordinates.
    public MapCoordinate getRawPdrPosition() {
        if (rawPdrPosition == null) {
            return null;
        }

        return new MapCoordinate(
                rawPdrPosition.getXCoord(),
                rawPdrPosition.getYCoord()
        );
    }

    // EVALUATION METRIC
    // Returns a copy of the current map-matched PDR coordinates.
    public MapCoordinate getCorrectedPdrPosition() {
        Node currentPosition = state.getUserPosition();

        if (currentPosition == null || currentPosition.getCoordinate() == null) {
            return null;
        }

        return new MapCoordinate(
                currentPosition.getCoordinate().getXCoord(),
                currentPosition.getCoordinate().getYCoord()
        );
    }
}
