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

    // Updates the selection from a search query and opens building choices.
    public void openBuildings(String query) {
        state.setBuildingQuery(query == null ? "" : query);
        String needle = state.getBuildingQuery().trim().toLowerCase(Locale.ROOT);
        for (ModelMap map : mapRepository.getMaps()) {
            if (!needle.isEmpty()
                    && map.mapName.toLowerCase(Locale.ROOT).contains(needle)) {
                state.setSelectedMapId(map.mapId);
                state.setBuildingQuery("");
                break;
            }
        }
        if (!state.getBuildingQuery().isEmpty()) {
            for (Building building : buildingRepository.getBuildings()) {
                if (building.buildName.toLowerCase(Locale.ROOT).equals(needle)) {
                    state.setSelectedMapId(building.mapId);
                    break;
                }
            }
        }
        host.showScreen(Screen.BUILDINGS, true);
    }

    // Binds the search fields, screen controls, and initial result lists.
    public void bind() {
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());
        TextInputEditText mapSearch = activity.findViewById(R.id.map_search);
        TextInputEditText buildingSearch = activity.findViewById(R.id.building_search);
        mapSearch.setText(state.getMapQuery());
        buildingSearch.setText(state.getBuildingQuery());
        mapSearch.addTextChangedListener(InputUtils.simpleWatcher(s -> {
            state.setMapQuery(s.toString());
            renderMapChoices(state.getMapQuery());
        }));
        buildingSearch.addTextChangedListener(InputUtils.simpleWatcher(s -> {
            state.setBuildingQuery(s.toString());
            renderBuildingList();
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
                state.setBuildingQuery("");
                TextInputEditText search = activity.findViewById(R.id.building_search);
                if (search != null) {
                    search.setText("");
                }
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
        TextView selectedMap = activity.findViewById(R.id.selected_map_label);
        if (list == null) {
            return;
        }
        ModelMap map = mapRepository.findMap(state.getSelectedMapId());
        selectedMap.setText(
                map == null ? "Selected map" : map.mapName + (map.demo ? " · DEMO CONTENT" : "")
        );
        list.removeAllViews();
        String needle = state.getBuildingQuery().trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (Building building : buildingRepository.getBuildings()) {
            if (!building.mapId.equals(state.getSelectedMapId())) {
                continue;
            }
            if (!building.buildName.toLowerCase(Locale.ROOT).contains(needle)
                    && !building.buildCaption.toLowerCase(Locale.ROOT).contains(needle)) {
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
            row.setOnClickListener(v -> {
                state.setSelectedBuilding(building);
                state.setSelectedFloor(
                        building.floorNumbers.contains("2")
                                ? "2"
                                : building.floorNumbers.isEmpty()
                                ? ""
                                : building.floorNumbers.get(0)
                );
                state.setSelectedFloorRecord(
                        findSelectedFloor(building, state.getSelectedFloor())
                );
                if (building.restricted) {
                    dialogs.showRestrictedAccessDialog(building.buildName);
                } else {
                    host.showScreen(Screen.FLOORS, true);
                }
            });
            list.addView(row);
        }
        countLabel.setText(
                count == 0
                        ? "No buildings in this map match your search"
                        : count + (count == 1 ? " building" : " buildings")
        );
        empty.setText(
                needle.isEmpty()
                        ? "No building entries are available for this map yet."
                        : "No matching buildings. Try another search."
        );
        empty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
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
