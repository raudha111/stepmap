package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.TextView;
import com.finalyear.stepmap.FloorPlanView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.model.Node;

import java.util.Collections;

public final class NavigationScreen {
    private final Activity activity;
    private final AppState state;
    private final DialogManager dialogs;
    private final ScreenHost host;

    public NavigationScreen(Activity activity, AppState state, DialogManager dialogs, ScreenHost host) {
        this.activity = activity;
        this.state = state;
        this.dialogs = dialogs;
        this.host = host;
    }

    public void bind() {
        FloorPlanView mapView = activity.findViewById(R.id.navigation_map);
        TextView destinationView = activity.findViewById(R.id.navigation_destination);
        TextView floorContextView = activity.findViewById(R.id.navigation_floor_context);
        TextView statusView = activity.findViewById(R.id.navigation_status);

        Node destination = state.getSelectedDestinationNode();
        Node userPosition = state.getUserPosition();
        Floor floor = state.getSelectedFloorRecord();
        Building building = state.getSelectedBuilding();

        String destinationName = destination == null ? null : destination.getName();
        destinationView.setText(destinationName == null || destinationName.trim().isEmpty()
                ? "Destination not selected" : destinationName);

        if (floor == null) {
            floorContextView.setText("Floor information unavailable");
        } else {
            String buildingName = building == null ? "Selected building" : building.getBuildName();
            floorContextView.setText(buildingName + " · Floor " + floor.getFloorNumber());
        }

        mapView.setNodePlacementEnabled(false);
        mapView.setUserPositionPlacementEnabled(false);
        mapView.setPathNodes(null);
        mapView.setSavedPathSegments(null);
        mapView.setHighlightedNodeIds(null);
        mapView.clearSearchResultHighlight();

        boolean matchingFloor = floor != null
                && floor.getFloorId().equals(state.getSelectedFloorId())
                && destination != null
                && state.getSelectedFloorId().equals(destination.getFloorId())
                && userPosition != null
                && state.getSelectedFloorId().equals(userPosition.getFloorId())
                && "USER_POSITION".equals(userPosition.getNodeType());
        if (matchingFloor) {
            // The map contains only the selected destination marker. The user marker
            // is drawn separately by FloorPlanRenderer; graph data and paths are not loaded.
            mapView.setNodes(Collections.singletonList(destination));
            mapView.setSearchResultNodeId(destination.getNodeId());
            mapView.setUserPosition(userPosition);
            statusView.setText("Green marker: visual user-position placeholder only. " +
                    "It is not a verified position or valid route start. No route is calculated.");
        } else {
            mapView.setNodes(null);
            mapView.setUserPosition(null);
            statusView.setText("Navigation display unavailable. Select a destination and a " +
                    "same-floor visual user-position placeholder. No route is calculated.");
        }

        activity.findViewById(R.id.navigation_back).setOnClickListener(v -> host.navigateBack());
        activity.findViewById(R.id.stop_navigation).setOnClickListener(v -> dialogs.showConfirmation(
                "Leave navigation display?", "No navigation session is active. Return to the floor search?",
                "Return", host::navigateBack));
    }
}
