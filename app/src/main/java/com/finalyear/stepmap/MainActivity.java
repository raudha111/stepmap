package com.finalyear.stepmap;

// APP LIFECYCLE AND COORDINATING ONLY

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.finalyear.stepmap.screens.ProfileSetupScreen;
import com.finalyear.stepmap.state.AppState;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Locale;

import com.finalyear.stepmap.data.BuildingRepository;
import com.finalyear.stepmap.data.MapRepository;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Building;
import com.finalyear.stepmap.model.ModelMap;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.navigation.ScreenNavigator;
import com.finalyear.stepmap.utils.InputUtils;
import com.finalyear.stepmap.utils.ValidationUtils;

public class MainActivity extends AppCompatActivity {
    private static final String MAP_FSKM = MapRepository.MAP_FSKM;
    private AppState appState = new AppState();
    private ProfileSetupScreen profileSetup;

    private final ScreenNavigator screenNavigator = new ScreenNavigator();
    private final MapRepository mapRepository = new MapRepository();
    private final BuildingRepository buildingRepository = new BuildingRepository();
    private ProfileRepository profileRepository;
    private DialogManager dialogManager;

    // Create method
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        profileRepository = new ProfileRepository(this);
        dialogManager = new DialogManager(this);
        boolean dark = profileRepository.isDarkModeEnabled();
        AppCompatDelegate.setDefaultNightMode(dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null && savedInstanceState.containsKey("screen")) {
            screenNavigator.restoreState(savedInstanceState);

            appState.setSelectedMapId(savedInstanceState.getString("selected_map", MAP_FSKM));
            appState.setSelectedBuilding(findBuilding(savedInstanceState.getString("selected_building", ""))); // if error please check this one
            appState.setSelectedFloor(savedInstanceState.getString("selected_floor", "2"));
            appState.setSelectedDestination(savedInstanceState.getString("destination", ""));
            appState.setBuildingQuery(savedInstanceState.getString("building_query", ""));
            appState.setMapQuery(savedInstanceState.getString("map_query", ""));
            appState.setDestinationQuery(savedInstanceState.getString("destination_query", ""));
            appState.setSetupStep(savedInstanceState.getInt("setup_step", 0));
            appState.setSetupName(savedInstanceState.getString("setup_name", ""));
            appState.setSetupGender(savedInstanceState.getString("setup_gender", ""));
            appState.setSetupAge(savedInstanceState.getString("setup_age", ""));
            appState.setSetupHeight(savedInstanceState.getString("setup_height", ""));
            showScreen(screenNavigator.getCurrentScreen(), false);

        } else if (profileRepository.isProfileComplete()) {
            showScreen(Screen.HOME, false);
        } else {
            loadSetupDraft();
            showScreen(Screen.PROFILE_SETUP, false);
        }
    }

    // Save method
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (screenNavigator.getCurrentScreen() == Screen.PROFILE_SETUP) captureSetupFields();
        screenNavigator.saveState(outState);

        Building building = appState.getSelectedBuilding();

        outState.putString("selected_map", appState.getSelectedMapId());
        outState.putString(
                "selected_building",
                building == null ? "" : building.buildId
        );
        outState.putString("selected_floor", appState.getSelectedFloor());
        outState.putString("destination", appState.getSelectedDestination());
        outState.putString("building_query", appState.getBuildingQuery());
        outState.putString("map_query", appState.getMapQuery());
        outState.putString("destination_query", appState.getDestinationQuery());
        outState.putInt("setup_step", appState.getSetupStep());
        outState.putString("setup_name", appState.getSetupName());
        outState.putString("setup_gender", appState.getSetupGender());
        outState.putString("setup_age", appState.getSetupAge());
        outState.putString("setup_height", appState.getSetupHeight());
        super.onSaveInstanceState(outState);
    }

    private void showScreen(Screen screen, boolean addToBackStack) {
        screenNavigator.display(screen, addToBackStack);
        switch (screen) {
            case HOME:
                setContentView(R.layout.activity_main);
                bindHome();
                break;
            case BUILDINGS:
                setContentView(R.layout.activity_buildings);
                bindBuildings();
                break;
            case FLOORS:
                setContentView(R.layout.activity_floors);
                bindFloors();
                break;
            case SEARCH:
                setContentView(R.layout.activity_search);
                bindSearch();
                break;
            case NAVIGATION:
                setContentView(R.layout.activity_navigation);
                bindNavigation();
                break;
            case PROFILE:
                setContentView(R.layout.activity_profile);
                bindProfile();
                break;
            case PROFILE_DETAILS:
                setContentView(R.layout.activity_profile_details);
                bindProfileDetails();
                break;
            case PROFILE_SETUP:
                setContentView(R.layout.activity_profile_setup);
                profileSetup.bindProfileSetup();
                break;
        }
        applySystemInsets();
    }

    private void applySystemInsets() {
        View content = findViewById(android.R.id.content);
        if (content == null) return;
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(insets.left, insets.top, insets.right, Math.max(insets.bottom, imeInsets.bottom));
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(content);
    }

    private void bindHome() {
        findViewById(R.id.profile_button).setOnClickListener(v -> showScreen(Screen.PROFILE, true));
        findViewById(R.id.buildings_button).setOnClickListener(v -> openBuildings(""));
        findViewById(R.id.browse_maps).setOnClickListener(v -> openBuildings(""));
        findViewById(R.id.home_search_go).setOnClickListener(v -> {
            TextInputEditText input = findViewById(R.id.home_search);
            openBuildings(value(input));
        });
        TextInputEditText input = findViewById(R.id.home_search);
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                openBuildings(value(input));
                return true;
            }
            return false;
        });
    }

    // Search buildings by the name and open them
    private void openBuildings(String query) {
        appState.setBuildingQuery(query == null ? "" : query);
        String needle = appState.getBuildingQuery().trim().toLowerCase(Locale.ROOT); //Prepare the query

        // If found, set

        // From map repository
        for (ModelMap map : mapRepository.getMaps()) {
            if (!needle.isEmpty() && map.mapName.toLowerCase(Locale.ROOT).contains(needle)) {
                appState.setSelectedMapId(map.mapId);
                appState.setBuildingQuery("");
                break;
            }
        }

        // From search building
        if (!appState.getBuildingQuery().isEmpty()) {
            for (Building building : buildingRepository.getBuildings()) {
                if (building.buildName.toLowerCase(Locale.ROOT).equals(needle)) {
                    appState.setSelectedMapId(building.mapId);
                    break;
                }
            }
        }
        showScreen(Screen.BUILDINGS, true);
    }


    private void bindBuildings() {
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());
        TextInputEditText mapSearch = findViewById(R.id.map_search);
        TextInputEditText buildingSearch = findViewById(R.id.building_search);
        mapSearch.setText(appState.getMapQuery());
        buildingSearch.setText(appState.getBuildingQuery());
        mapSearch.addTextChangedListener(InputUtils.simpleWatcher(s -> {
            appState.setMapQuery(s.toString());
            renderMapChoices(appState.getMapQuery());
        }));
        buildingSearch.addTextChangedListener(InputUtils.simpleWatcher(s -> {
            appState.setBuildingQuery(s.toString());
            renderBuildingList();
        }));
        renderMapChoices(appState.getMapQuery());
        renderBuildingList();
    }

    private void renderMapChoices(String query) {
        LinearLayout choices = findViewById(R.id.map_selector);
        TextView empty = findViewById(R.id.map_search_empty);
        if (choices == null) return;
        choices.removeAllViews();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (ModelMap map : mapRepository.getMaps()) {
            if (!map.mapName.toLowerCase(Locale.ROOT).contains(needle)) continue;
            count++;
            MaterialButton chip = new MaterialButton(this);
            chip.setText(map.mapName + (map.demo ? " · DEMO" : ""));
            chip.setAllCaps(false);
            chip.setMinHeight(dp(44));
            chip.setInsetTop(0);
            chip.setInsetBottom(0);
            chip.setCornerRadius(dp(22));
            chip.setStrokeWidth(dp(1));
            boolean selected = map.mapId.equals(appState.getSelectedMapId());
            chip.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, selected ? R.color.primary : R.color.surface)));
            chip.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(this, selected ? R.color.primary : R.color.outline)));
            chip.setTextColor(ContextCompat.getColor(this, selected ? R.color.on_primary : R.color.text_primary));
            chip.setContentDescription(map.mapName + (map.demo ? ", demo map" : ", selected map"));
            chip.setOnClickListener(v -> {
                appState.setSelectedMapId(map.mapId);
                appState.setBuildingQuery("");
                TextInputEditText buildingSearch = findViewById(R.id.building_search);
                if (buildingSearch != null) buildingSearch.setText("");
                renderMapChoices(appState.getMapQuery());
                renderBuildingList();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(48));
            lp.setMarginEnd(dp(8));
            choices.addView(chip, lp);
        }
        empty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    private void renderBuildingList() {
        LinearLayout list = findViewById(R.id.building_list);
        TextView empty = findViewById(R.id.building_empty);
        TextView countLabel = findViewById(R.id.building_count);
        TextView selectedMap = findViewById(R.id.selected_map_label);
        if (list == null) return;
        ModelMap map = mapRepository.findMap(appState.getSelectedMapId());
        selectedMap.setText(map == null ? "Selected map" : map.mapName + (map.demo ? " · DEMO CONTENT" : ""));
        list.removeAllViews();
        String needle = appState.getBuildingQuery()
                .trim()
                .toLowerCase(Locale.ROOT);
        int count = 0;
        for (Building building : buildingRepository.getBuildings()) {
            if (!building.mapId.equals(appState.getSelectedMapId())) continue;
            if (!building.buildName.toLowerCase(Locale.ROOT).contains(needle)
                    && !building.buildSubtitle.toLowerCase(Locale.ROOT).contains(needle)) continue;
            count++;
            View row = LayoutInflater.from(this).inflate(R.layout.item_building, list, false);
            ((TextView) row.findViewById(R.id.building_name)).setText(building.buildName);
            ((TextView) row.findViewById(R.id.building_subtitle)).setText(building.buildSubtitle);
            TextView badge = row.findViewById(R.id.building_demo_badge);
            badge.setVisibility(building.demo ? View.VISIBLE : View.GONE);
            row.setContentDescription(building.buildName + (building.demo ? ", demo content" : "") + ", open floors");
            row.setOnClickListener(v -> {
                appState.setSelectedBuilding(building);
                appState.setSelectedFloor(
                        building.floorNumbers.contains("2")
                                ? "2"
                                : building.floorNumbers.isEmpty()
                                ? ""
                                : building.floorNumbers.get(0));
                if (building.restricted) showRestrictedAccessDialog(building.buildName);
                else showScreen(Screen.FLOORS, true);
            });
            list.addView(row);
        }
        countLabel.setText(count == 0 ? "No buildings in this map match your search" : count + (count == 1 ? " building" : " buildings"));
        empty.setText(needle.isEmpty() ? "No building entries are available for this map yet." : "No matching buildings. Try another search.");
        empty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    private void bindFloors() {
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());
        Building building = appState.getSelectedBuilding();
        if (building == null) {
            showError("Building unavailable",
                    "Return to the map list and select a building.");
            return;
        }
        ((TextView) findViewById(R.id.floor_building_name))
                .setText(building.buildName);
        TextView demoBadge = findViewById(R.id.floor_demo_badge);
        demoBadge.setVisibility(building.demo ? View.VISIBLE : View.GONE);
        TextView note = findViewById(R.id.floor_data_note);
        note.setText(building.demo
                ? "Demo floor list. No floor plan or navigation data is provided."
                : "Floor 2 is the only verified navigation floor. Floor-plan data is not available yet.");
        IsometricBuildingView illustration = findViewById(R.id.isometric_building);
        LinearLayout buttons = findViewById(R.id.floor_button_list);
        int count = building.floorNumbers.size();
        illustration.setFloorCount(count);
        LinearLayout.LayoutParams illustrationParams = (LinearLayout.LayoutParams) illustration.getLayoutParams();
        illustrationParams.height = dp(64) * Math.max(1, count);
        illustration.setLayoutParams(illustrationParams);
        buttons.removeAllViews();
        if (count == 0) {
            ((TextView) findViewById(R.id.floor_empty)).setVisibility(View.VISIBLE);
            illustration.setVisibility(View.GONE);
            return;
        }
        illustration.setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.floor_empty)).setVisibility(View.GONE);
        for (int floorIndex = building.floorNumbers.size() - 1; floorIndex >= 0; floorIndex--) {
            String floor = building.floorNumbers.get(floorIndex);
            FrameLayout row = new FrameLayout(this);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(dp(64), dp(64));
            buttons.addView(row, rowParams);
            MaterialButton button = new MaterialButton(this);
            button.setText(floor);
            button.setAllCaps(false);
            button.setInsetTop(0);
            button.setInsetBottom(0);
            button.setMinWidth(0);
            button.setMinHeight(0);
            button.setPadding(0, 0, 0, 0);
            button.setCornerRadius(dp(25));
            button.setStrokeWidth(dp(1));
            button.setContentDescription("Select floor " + floor + (building.demo ? ", demo floor" : ""));
            FrameLayout.LayoutParams buttonParams = new FrameLayout.LayoutParams(dp(50), dp(50), Gravity.CENTER);
            row.addView(button, buttonParams);
            applyFloorButtonState(button, floor.equals(building));
            button.setOnClickListener(v -> {
                appState.setSelectedFloor(floor);
                openSelectedFloor();
            });
        }
    }

    private void applyFloorButtonState(MaterialButton button, boolean selected) {
        int fill = selected ? R.color.primary : R.color.surface;
        button.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, fill)));
        button.setTextColor(ContextCompat.getColor(this, selected ? R.color.on_primary : R.color.text_primary));
        button.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(this, selected ? R.color.primary : R.color.outline)));
    }

    private void openSelectedFloor() {
        appState.setDestinationQuery("");
        showScreen(Screen.SEARCH, true);
    }

    private void bindSearch() {
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());

        Building building = appState.getSelectedBuilding();
        String floor = appState.getSelectedFloor();

        TextView context = findViewById(R.id.floor_context);

        context.setText(
                (building == null ? "Selected floor" : building.buildName)
                        + " · Floor " + floor);
        TextView mapStatus = findViewById(R.id.floor_plan_status);
        FloorPlanView floorPlan = findViewById(R.id.floorPlanView);
        boolean realTarget = building != null
                && !building.demo
                && MAP_FSKM.equals(building.mapId)
                && "2".equals(floor);
        if (realTarget) {
            mapStatus.setText("Floor plan not available · No verified plan asset is included");
            //floorPlan.setMessage("Verified floor plan\nnot available");
        } else {
            mapStatus.setText("Demo floor · Navigation unavailable");
            //floorPlan.setMessage("Demo content\nNo floor plan or route data");
        }
        findViewById(R.id.select_start_node).setOnClickListener(v -> showError(
                "Starting nodes unavailable", "No verified walkable-node data is included for this floor. A starting node cannot be selected yet."));
        TextInputEditText destination = findViewById(R.id.destination_input);
        destination.setText(appState.getDestinationQuery());
        destination.addTextChangedListener(
                InputUtils.simpleWatcher(s ->
                        appState.setDestinationQuery(s.toString())));
        findViewById(R.id.search_destination).setOnClickListener(v -> {
            hideKeyboard(v);
            if (value(destination).isEmpty()) {
                showError("Enter a destination", "Type a room name before searching.");
            } else {
                showError("Room list unavailable", "There is no verified room list for this floor in the project, so the app cannot confirm whether this destination exists.");
            }
        });
        MaterialButton preview = findViewById(R.id.navigation_preview_button);
        preview.setOnClickListener(v -> {
            appState.setSelectedDestination(value(destination));
            showScreen(Screen.NAVIGATION, true);
        });
    }

    private void bindNavigation() {
        ((MapPreviewView) findViewById(R.id.navigation_map))
                .setMessage("Route unavailable\nNo verified route data");

        String destination = appState.getSelectedDestination();

        ((TextView) findViewById(R.id.navigation_destination))
                .setText(destination.isEmpty()
                        ? "Destination not selected"
                        : destination);

        findViewById(R.id.navigation_back)
                .setOnClickListener(v -> navigateBack());

        findViewById(R.id.stop_navigation)
                .setOnClickListener(v ->
                        showConfirmation(
                                "Leave navigation preview?",
                                "No navigation session is active. Return to the floor search?",
                                "Return",
                                this::navigateBack));
    }
    private void bindProfile() {
        android.content.SharedPreferences prefs = profileRepository.preferences();
        String name = prefs.getString("first_name", "");
        ((TextView) findViewById(R.id.profile_name)).setText(name.isEmpty() ? "Profile" : name);
        String gender = prefs.getString("gender", "Not provided");
        String age = prefs.getString("age", "Not provided");
        String height = prefs.getString("height", "Not provided");
        ((TextView) findViewById(R.id.profile_summary)).setText("Gender  " + gender + "\nAge  " + age + "\nHeight  " + height + " cm");
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());
        findViewById(R.id.profile_details_row).setOnClickListener(v -> showScreen(Screen.PROFILE_DETAILS, true));
        MaterialSwitch darkMode = findViewById(R.id.dark_mode_switch);
        darkMode.setChecked(prefs.getBoolean("dark_mode", false));
        darkMode.setOnCheckedChangeListener((button, checked) -> {
            prefs.edit().putBoolean("dark_mode", checked).apply();
            AppCompatDelegate.setDefaultNightMode(checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    private void bindProfileDetails() {
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());
        TextInputEditText name = findViewById(R.id.name_input);
        TextInputEditText age = findViewById(R.id.age_input);
        TextInputEditText height = findViewById(R.id.height_input);
        android.content.SharedPreferences prefs = profileRepository.preferences();
        name.setText(prefs.getString("first_name", ""));
        age.setText(prefs.getString("age", ""));
        height.setText(prefs.getString("height", ""));
        setGenderSelection((RadioGroup) findViewById(R.id.gender_group), prefs.getString("gender", ""));
        findViewById(R.id.save_profile).setOnClickListener(v -> {
            TextInputLayout nameLayout = findViewById(R.id.name_layout);
            if (value(name).isEmpty()) {
                nameLayout.setError("Enter your name");
                name.requestFocus();
                return;
            }
            nameLayout.setError(null);
            if (!ValidationUtils.validAge(value(age)) || !ValidationUtils.validHeight(value(height))) {
                showError("Check your details", "Enter age as a whole number and height as a positive number in centimetres.");
                return;
            }
            String gender = getSelectedGender((RadioGroup) findViewById(R.id.gender_group));
            if (gender.isEmpty()) {
                showError("Select a gender", "Choose an option before saving your profile.");
                return;
            }
            prefs.edit().putString("first_name", value(name))
                    .putString("age", value(age)).putString("height", value(height)).putString("gender", gender).apply();
            android.widget.Toast.makeText(this, "Profile details saved", android.widget.Toast.LENGTH_SHORT).show();
            navigateBack();
        });
    }

    private void loadSetupDraft() {
        android.content.SharedPreferences prefs = profileRepository.preferences();
        appState.setSetupName(prefs.getString("first_name", ""));
        appState.setSetupGender(prefs.getString("gender", ""));
        appState.setSetupAge(prefs.getString("age", ""));
        appState.setSetupHeight(prefs.getString("height", ""));
    }

    private void captureSetupFields() {
        if (appState.getSetupStep() == 0) {
            TextInputEditText name = findViewById(R.id.setup_name);

            if (name != null) {
                appState.setSetupName(value(name));
            }

        } else if (appState.getSetupStep() == 1) {
            TextInputEditText age = findViewById(R.id.setup_age);
            if (age != null) {
                appState.setSetupAge(value(age));
            }
            RadioGroup gender = findViewById(R.id.setup_gender_group);
            if (gender != null && gender.getCheckedRadioButtonId() != -1) {
                appState.setSetupGender(getSelectedGender(gender));
            }
        } else {
            TextInputEditText height = findViewById(R.id.setup_height);
            if (height != null) {
                appState.setSetupHeight(value(height));
            }
        }
    }
    private boolean captureAndValidateSetupStep() {
        captureSetupFields();
        if (appState.getSetupStep() == 0
                && appState.getSetupName().isEmpty()) {
            ((TextInputLayout) findViewById(R.id.setup_name_layout))
                    .setError("Enter your name");
            return false;
        }
        if (appState.getSetupStep() == 1) {
            if (appState.getSetupGender().isEmpty()) {
                showError("Select a gender", "Choose an option to continue.");
                return false;
            }
            if (!ValidationUtils.validAge(appState.getSetupAge())) {
                ((TextInputLayout) findViewById(R.id.setup_age_layout))
                        .setError("Enter age as a whole number");
                return false;
            }
        }
        if (appState.getSetupStep() == 2
                && !ValidationUtils.validHeight(appState.getSetupHeight())) {
            ((TextInputLayout) findViewById(R.id.setup_height_layout))
                    .setError("Enter height in centimetres");
            return false;
        }
        return true;
    }
    private void setGenderSelection(RadioGroup group, String gender) {
        if (group == null) return;
        int id = "Male".equals(gender) ? R.id.gender_male : "Female".equals(gender) ? R.id.gender_female : "Other".equals(gender) ? R.id.gender_other : -1;
        if (group.getId() == R.id.setup_gender_group) {
            id = "Male".equals(gender) ? R.id.setup_gender_male : "Female".equals(gender) ? R.id.setup_gender_female : "Other".equals(gender) ? R.id.setup_gender_other : -1;
        }
        group.check(id);
    }

    private String getSelectedGender(RadioGroup group) {
        int id = group.getCheckedRadioButtonId();
        if (id == R.id.gender_male || id == R.id.setup_gender_male) return "Male";
        if (id == R.id.gender_female || id == R.id.setup_gender_female) return "Female";
        if (id == R.id.gender_other || id == R.id.setup_gender_other) return "Other";
        return "";
    }

    private void showRestrictedAccessDialog(String resourceName) {
        dialogManager.showRestrictedAccessDialog(resourceName);
    }

    private void showConfirmation(String title, String message, String confirm, Runnable onConfirm) {
        dialogManager.showConfirmation(title, message, confirm, onConfirm);
    }

    private void showError(String title, String message) {
        dialogManager.showError(title, message);
    }

    private Building findBuilding(String id) {
        return buildingRepository.findBuilding(id);
    }

    private String value(EditText field) {
        return InputUtils.value(field);
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private void hideKeyboard(View view) {
        InputUtils.hideKeyboard(this, view);
    }

    private void navigateBack() {
        if (screenNavigator.getCurrentScreen() == Screen.PROFILE_SETUP) {
            if (appState.getSetupStep() > 0) {
                captureSetupFields();
                appState.setSetupStep(appState.getSetupStep() - 1);
                showScreen(Screen.PROFILE_SETUP, false);
            }
            return;
        }
        if (!screenNavigator.hasBackStack()) {
            if (screenNavigator.getCurrentScreen() != Screen.HOME) {
                showScreen(Screen.HOME, false);
            } else {
                finish();
            }
        } else {
            showScreen(screenNavigator.pop(), false);
        }
    }

    @Override public void onBackPressed() { navigateBack(); }

}
