package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.finalyear.stepmap.IsometricBuildingView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.FloorRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;
import com.google.android.material.button.MaterialButton;

import java.util.List;

/** Coordinates floor selection for the selected building. */
public final class FloorScreen {

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final AppState state;
    private final FloorRepository floorRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Creates the screen controller with its UI, state, floor data, and navigation dependencies.
    public FloorScreen(
            Activity activity,
            AppState state,
            FloorRepository floorRepository,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.state = state;
        this.floorRepository = floorRepository;
        this.dialogs = dialogs;
        this.host = host;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Binds the selected building, available floors, and floor-selection listeners.
    public void bind() {
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());
        Building building = state.getSelectedBuilding();
        if (building == null) {
            dialogs.showError(
                    "Building unavailable",
                    "Return to the map list and select a building."
            );
            return;
        }
        ((TextView) activity.findViewById(R.id.floor_building_name))
                .setText(building.buildName);
        TextView demoBadge = activity.findViewById(R.id.floor_demo_badge);
        demoBadge.setVisibility(building.demo ? View.VISIBLE : View.GONE);
        IsometricBuildingView illustration = activity.findViewById(R.id.isometric_building);
        LinearLayout buttons = activity.findViewById(R.id.floor_button_list);
        List<Floor> databaseFloors =
                floorRepository.getFloorsForBuilding(building.buildId);
        int count = building.floorNumbers.size();
        illustration.setFloorCount(count);
        LinearLayout.LayoutParams illustrationParams =
                (LinearLayout.LayoutParams) illustration.getLayoutParams();
        illustrationParams.height = dp(64) * Math.max(1, count);
        illustration.setLayoutParams(illustrationParams);
        buttons.removeAllViews();
        if (count == 0) {
            ((TextView) activity.findViewById(R.id.floor_empty))
                    .setVisibility(View.VISIBLE);
            illustration.setVisibility(View.GONE);
            return;
        }
        illustration.setVisibility(View.VISIBLE);
        ((TextView) activity.findViewById(R.id.floor_empty))
                .setVisibility(View.GONE);
        for (int index = building.floorNumbers.size() - 1; index >= 0; index--) {
            String floor = building.floorNumbers.get(index);
            FrameLayout row = new FrameLayout(activity);
            buttons.addView(row, new LinearLayout.LayoutParams(dp(64), dp(64)));
            MaterialButton button = new MaterialButton(activity);
            button.setText(floor);
            button.setAllCaps(false);
            button.setInsetTop(0);
            button.setInsetBottom(0);
            button.setMinWidth(0);
            button.setMinHeight(0);
            button.setPadding(0, 0, 0, 0);
            button.setCornerRadius(dp(25));
            button.setStrokeWidth(dp(1));
            button.setContentDescription(
                    "Select floor " + floor + (building.demo ? ", demo floor" : "")
            );
            row.addView(
                    button,
                    new FrameLayout.LayoutParams(dp(50), dp(50), Gravity.CENTER)
            );
            applyFloorButtonState(button, floor.equals(state.getSelectedFloor()));

            button.setOnClickListener(v -> {

                Floor selectedFloor = findDatabaseFloor(databaseFloors, floor);

                boolean hasPin = selectedFloor != null
                        && selectedFloor.getPinHash() != null
                        && !selectedFloor.getPinHash().isEmpty();

                if (hasPin) {

                    dialogs.showFloorPinDialog(
                            building.buildName + " - Floor " + floor,
                            selectedFloor.getPinHash(),
                            () -> openSelectedFloor(floor, selectedFloor)
                    );

                    return;
                }

                openSelectedFloor(floor, selectedFloor);
            });
        }
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Finds the database floor matching the displayed floor number.
    private Floor findDatabaseFloor(List<Floor> floors, String floorNumber) {
        for (Floor floor : floors) {
            if (String.valueOf(floor.getFloorNumber()).equals(floorNumber)) {
                return floor;
            }
        }
        return null;
    }

    private void openSelectedFloor(String floor, Floor selectedFloor) {

        state.setSelectedFloor(floor);
        state.setSelectedFloorRecord(selectedFloor);
        state.setDestinationQuery("");

        host.showScreen(Screen.SEARCH, true);
    }

    // Applies selected or unselected styling to a floor button.
    private void applyFloorButtonState(MaterialButton button, boolean selected) {
        int fill = selected ? R.color.primary : R.color.surface;
        button.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(activity, fill)
        ));
        button.setTextColor(ContextCompat.getColor(
                activity,
                selected ? R.color.on_primary : R.color.text_primary
        ));
        button.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(
                activity,
                selected ? R.color.primary : R.color.outline
        )));
    }

    // Converts density-independent dimensions to pixels.
    private int dp(float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
