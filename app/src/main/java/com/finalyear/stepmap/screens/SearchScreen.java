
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
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.utils.InputUtils;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public final class SearchScreen {

    private final Activity activity;
    private final AppState state;
    private final NodeRepository nodeRepository;
    private final WalkPathRepository walkPathRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    private FloorPlanView floorPlanView;

    public SearchScreen(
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
        activity.findViewById(R.id.select_start_node)
                .setOnClickListener(v -> dialogs.showError(
                        "Starting nodes unavailable",
                        "Starting node selection has not been implemented yet."
                ));

        // Destination input
        TextInputEditText destination =
                activity.findViewById(R.id.destination_input);

        destination.setText(state.getDestinationQuery());

        destination.addTextChangedListener(
                InputUtils.simpleWatcher(
                        s -> state.setDestinationQuery(s.toString())
                )
        );

        // Search destination
        activity.findViewById(R.id.search_destination)
                .setOnClickListener(v -> {

                    InputUtils.hideKeyboard(activity, v);

                    if (InputUtils.value(destination).isEmpty()) {
                        dialogs.showError(
                                "Enter a destination",
                                "Type a room name before searching."
                        );
                    } else {
                        dialogs.showError(
                                "Room list unavailable",
                                "There is no verified room list for this floor "
                                        + "in the project, so the app cannot "
                                        + "confirm whether this destination exists."
                        );
                    }
                });

        // Navigation preview
        MaterialButton preview =
                activity.findViewById(R.id.navigation_preview_button);

        preview.setOnClickListener(v -> {
            state.setSelectedDestination(
                    InputUtils.value(destination)
            );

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
        String floorKey = building.getBuildId() + "-" + floor;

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
