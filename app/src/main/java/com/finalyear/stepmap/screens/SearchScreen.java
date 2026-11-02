package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.TextView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.utils.InputUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public final class SearchScreen {
    private final Activity activity;
    private final AppState state;
    private final DialogManager dialogs;
    private final ScreenHost host;

    public SearchScreen(Activity activity, AppState state, DialogManager dialogs, ScreenHost host) {
        this.activity = activity;
        this.state = state;
        this.dialogs = dialogs;
        this.host = host;
    }

    public void bind() {
        activity.findViewById(R.id.back_button).setOnClickListener(v -> host.navigateBack());
        Building building = state.getSelectedBuilding();
        String floor = state.getSelectedFloor();
        ((TextView) activity.findViewById(R.id.floor_context)).setText(
                (building == null ? "Selected floor" : building.buildName) + " · Floor " + floor);
        TextView mapStatus = activity.findViewById(R.id.floor_plan_status);
        boolean realTarget = building != null && !building.demo
                && MapRepository.MAP_FSKM.equals(building.mapId) && "2".equals(floor);
        if (realTarget) mapStatus.setText("Floor plan not available · No verified plan asset is included");
        else mapStatus.setText("Demo floor · Navigation unavailable");

        activity.findViewById(R.id.select_start_node).setOnClickListener(v -> dialogs.showError(
                "Starting nodes unavailable", "No verified walkable-node data is included for this floor. A starting node cannot be selected yet."));
        TextInputEditText destination = activity.findViewById(R.id.destination_input);
        destination.setText(state.getDestinationQuery());
        destination.addTextChangedListener(InputUtils.simpleWatcher(s -> state.setDestinationQuery(s.toString())));
        activity.findViewById(R.id.search_destination).setOnClickListener(v -> {
            InputUtils.hideKeyboard(activity, v);
            if (InputUtils.value(destination).isEmpty()) {
                dialogs.showError("Enter a destination", "Type a room name before searching.");
            } else {
                dialogs.showError("Room list unavailable", "There is no verified room list for this floor in the project, so the app cannot confirm whether this destination exists.");
            }
        });
        MaterialButton preview = activity.findViewById(R.id.navigation_preview_button);
        preview.setOnClickListener(v -> {
            state.setSelectedDestination(InputUtils.value(destination));
            host.showScreen(Screen.NAVIGATION, true);
        });
    }
}
