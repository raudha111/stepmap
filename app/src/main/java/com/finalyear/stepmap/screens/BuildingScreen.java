package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.BuildingRepository;
import com.finalyear.stepmap.data.FloorRepository;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.Floor;
import com.finalyear.stepmap.model.ModelMap;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.utils.InputUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

/** Coordinates map and building selection for the floor-selection flow. */
public final class BuildingScreen {

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final AppState state;
    private final MapRepository mapRepository;
    private final BuildingRepository buildingRepository;
    private final FloorRepository floorRepository;
    private final DialogManager dialogs;
    private final ScreenHost host;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Creates the screen controller with its UI, state, data, and navigation dependencies.
    public BuildingScreen(
            Activity activity,
            AppState state,
            MapRepository mapRepository,
            BuildingRepository buildingRepository,
            FloorRepository floorRepository,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.state = state;
        this.mapRepository = mapRepository;
        this.buildingRepository = buildingRepository;
        this.floorRepository = floorRepository;
        this.dialogs = dialogs;
        this.host = host;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Opens the map and building browser with its current map selection.
    public void openBuildings() {
        host.showScreen(Screen.BUILDINGS, true);
    }

    // Opens Browse with the selected map and no stale building or floor context.
    public void openMap(ModelMap map) {
        if (map == null) {
            dialogs.showError("Map unavailable", "Select an available map and try again.");
            return;
        }
        state.setSelectedMapId(map.mapId);
        state.setMapQuery("");
        clearSelectedContext();
        host.showScreen(Screen.BUILDINGS, true);
    }

    // Selects a building and opens its available floors.
    public void openBuilding(Building building) {
        if (building == null) {
            dialogs.showError(
                    "Building unavailable",
                    "Return to the map list and select a building."
            );
            return;
        }
        state.setSelectedMapId(building.mapId);
        state.setSelectedBuilding(building);
        String initialFloor = building.floorNumbers.contains("2")
                ? "2"
                : building.floorNumbers.isEmpty()
                ? ""
                : building.floorNumbers.get(0);
        state.setSelectedFloor(initialFloor);
        state.setSelectedFloorRecord(findSelectedFloor(building, initialFloor));
        if (building.restricted) {
            dialogs.showRestrictedAccessDialog(building.buildName);
        } else {
            host.showScreen(Screen.FLOORS, true);
        }
    }

    // Clears previous search context before opening a building result directly.
    public void openBuildingFromGlobalSearch(Building building) {
        clearSelectedContext();
        openBuilding(building);
    }

    // Binds the search fields, screen controls, and initial result lists.
    public void bind() {
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());
        TextInputEditText mapSearch = activity.findViewById(R.id.map_search);
        mapSearch.setText(state.getMapQuery());
        mapSearch.addTextChangedListener(InputUtils.simpleWatcher(s -> {
            state.setMapQuery(s.toString());
            renderMapChoices(state.getMapQuery());
        }));
        renderMapChoices(state.getMapQuery());
        renderBuildingList();
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Renders matching map choices and their current selection state.
    private void renderMapChoices(String query) {
        LinearLayout choices = activity.findViewById(R.id.map_selector);
        TextView empty = activity.findViewById(R.id.map_search_empty);
        if (choices == null) {
            return;
        }
        choices.removeAllViews();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (ModelMap map : mapRepository.getMaps()) {
            if (!map.mapName.toLowerCase(Locale.ROOT).contains(needle)) {
                continue;
            }
            count++;
            MaterialButton chip = new MaterialButton(activity);
            chip.setText(map.mapName + (map.demo ? " · DEMO" : ""));
            chip.setAllCaps(false);
            chip.setMinHeight(dp(44));
            chip.setInsetTop(0);
            chip.setInsetBottom(0);
            chip.setCornerRadius(dp(22));
            chip.setStrokeWidth(dp(1));
            boolean selected = map.mapId.equals(state.getSelectedMapId());
            chip.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                    activity,
                    selected ? R.color.primary : R.color.surface
            )));
            chip.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(
                    activity,
                    selected ? R.color.primary : R.color.outline
            )));
            chip.setTextColor(ContextCompat.getColor(
                    activity,
                    selected ? R.color.on_primary : R.color.text_primary
            ));
            chip.setContentDescription(
                    map.mapName + (map.demo ? ", demo map" : ", selected map")
            );
            chip.setOnClickListener(v -> {
                state.setSelectedMapId(map.mapId);
                renderMapChoices(state.getMapQuery());
                renderBuildingList();
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, dp(48));
            params.setMarginEnd(dp(8));
            choices.addView(chip, params);
        }
        empty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    // Renders buildings matching the selected map and building query.
    private void renderBuildingList() {
        LinearLayout list = activity.findViewById(R.id.building_list);
        TextView empty = activity.findViewById(R.id.building_empty);
        TextView countLabel = activity.findViewById(R.id.building_count);
        if (list == null) {
            return;
        }
        list.removeAllViews();
        int count = 0;
        for (Building building : buildingRepository.getBuildings()) {
            if (!building.mapId.equals(state.getSelectedMapId())) {
                continue;
            }
            count++;
            View row = LayoutInflater.from(activity)
                    .inflate(R.layout.item_building, list, false);
            ((TextView) row.findViewById(R.id.building_name)).setText(building.buildName);
            ((TextView) row.findViewById(R.id.building_subtitle))
                    .setText(building.buildCaption);
            TextView badge = row.findViewById(R.id.building_demo_badge);
            badge.setVisibility(building.demo ? View.VISIBLE : View.GONE);
            row.setContentDescription(
                    building.buildName
                            + (building.demo ? ", demo content" : "")
                            + ", open floors"
            );
            row.setOnClickListener(v -> openBuilding(building));
            list.addView(row);
        }
        countLabel.setText(
                count == 0
                        ? "No buildings in this map"
                        : count + (count == 1 ? " building" : " buildings")
        );
        empty.setText("No building entries are available for this map yet.");
        empty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    // Clears selections that are no longer valid after changing the map or building.
    private void clearSelectedContext() {
        state.setSelectedBuilding(null);
        state.setSelectedFloor("");
        state.setSelectedFloorRecord(null);
        state.setDestinationQuery("");
        state.setSelectedDestination("");
        state.clearSelectedDestinationNode();
        state.clearUserPosition();
    }

    // Finds the selected database floor for a non-demo building.
    private Floor findSelectedFloor(Building building, String floorNumber) {
        if (building == null || building.demo || floorNumber == null) {
            return null;
        }
        for (Floor floor : floorRepository.getFloorsForBuilding(building.buildId)) {
            if (String.valueOf(floor.getFloorNumber()).equals(floorNumber)) {
                return floor;
            }
        }
        return null;
    }

    // Converts density-independent dimensions to pixels.
    private int dp(float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
