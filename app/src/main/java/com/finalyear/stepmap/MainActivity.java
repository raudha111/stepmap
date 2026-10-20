package com.finalyear.stepmap;

import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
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

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** UI controller for the StepMap prototype. Navigation and sensor engines are not implemented here. */
public class MainActivity extends AppCompatActivity {
    private static final String PREFS = "stepmap_profile";
    private static final String KEY_PROFILE_COMPLETE = "profile_setup_complete";
    private static final String MAP_FSKM = "fskm";
    private static final String MAP_DEMO = "demo-campus";

    private enum Screen { HOME, BUILDINGS, FLOORS, SEARCH, NAVIGATION, PROFILE, PROFILE_DETAILS, PROFILE_SETUP }

    private final ArrayDeque<Screen> backStack = new ArrayDeque<>();
    private final List<MapInfo> maps = Arrays.asList(
            new MapInfo(MAP_FSKM, "FSKM CS1 Building", false),
            new MapInfo(MAP_DEMO, "Campus collection", true)
    );
    private final List<Building> buildings = Arrays.asList(
            new Building("fskm-cs1", MAP_FSKM, "FSKM CS1 Building", "CS1 Building of the Faculty of Computer and Mathematical Sciences", Arrays.asList("2"), false, false),
            new Building("demo-fskm-cs2", MAP_DEMO, "FSKM CS2 Building", "CS2 Building of the Faculty of Computer and Mathematical Sciences", Arrays.asList("1", "2", "3", "4"), true, false),
            new Building("demo-engineering", MAP_DEMO, "Engineering Block A", "Floors 1–6 · Demo content", Arrays.asList("1", "2", "3", "4", "5", "6"), true, false),
            new Building("demo-research", MAP_DEMO, "Research Laboratory", "Restricted · Demo content", Arrays.asList("1", "2", "3", "4"), true, true),
            new Building("demo-admin", MAP_DEMO, "Administration Building", "Floors 1–4 · Demo content", Arrays.asList("1", "2", "3", "4"), true, false),
            new Building("demo-server", MAP_DEMO, "Server Room 2", "Restricted · Demo content", Arrays.asList("1"), true, true)
    );

    private Screen currentScreen = Screen.HOME;
    private String selectedMapId = MAP_FSKM;
    private Building selectedBuilding;
    private String selectedFloor = "2";
    private String selectedDestination = "";
    private String buildingQuery = "";
    private String mapQuery = "";
    private String destinationQuery = "";
    private int setupStep;
    private String setupName = "";
    private String setupGender = "";
    private String setupAge = "";
    private String setupHeight = "";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        boolean dark = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("dark_mode", false);
        AppCompatDelegate.setDefaultNightMode(dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null && savedInstanceState.containsKey("screen")) {
            try { currentScreen = Screen.valueOf(savedInstanceState.getString("screen", Screen.HOME.name())); }
            catch (IllegalArgumentException ignored) { currentScreen = Screen.HOME; }
            ArrayList<String> savedBackStack = savedInstanceState.getStringArrayList("back_stack");
            backStack.clear();
            if (savedBackStack != null) {
                for (int i = savedBackStack.size() - 1; i >= 0; i--) {
                    try { backStack.push(Screen.valueOf(savedBackStack.get(i))); }
                    catch (IllegalArgumentException ignored) { /* Skip stale screen state. */ }
                }
            }
            selectedMapId = savedInstanceState.getString("selected_map", MAP_FSKM);
            selectedBuilding = findBuilding(savedInstanceState.getString("selected_building", ""));
            selectedFloor = savedInstanceState.getString("selected_floor", "2");
            selectedDestination = savedInstanceState.getString("destination", "");
            buildingQuery = savedInstanceState.getString("building_query", "");
            mapQuery = savedInstanceState.getString("map_query", "");
            destinationQuery = savedInstanceState.getString("destination_query", "");
            setupStep = savedInstanceState.getInt("setup_step", 0);
            setupName = savedInstanceState.getString("setup_name", "");
            setupGender = savedInstanceState.getString("setup_gender", "");
            setupAge = savedInstanceState.getString("setup_age", "");
            setupHeight = savedInstanceState.getString("setup_height", "");
            showScreen(currentScreen, false);
        } else if (getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(KEY_PROFILE_COMPLETE, false)) {
            showScreen(Screen.HOME, false);
        } else {
            loadSetupDraft();
            showScreen(Screen.PROFILE_SETUP, false);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (currentScreen == Screen.PROFILE_SETUP) captureSetupFields();
        outState.putString("screen", currentScreen.name());
        ArrayList<String> stack = new ArrayList<>();
        for (Screen screen : backStack) stack.add(screen.name());
        outState.putStringArrayList("back_stack", stack);
        outState.putString("selected_map", selectedMapId);
        outState.putString("selected_building", selectedBuilding == null ? "" : selectedBuilding.id);
        outState.putString("selected_floor", selectedFloor);
        outState.putString("destination", selectedDestination);
        outState.putString("building_query", buildingQuery);
        outState.putString("map_query", mapQuery);
        outState.putString("destination_query", destinationQuery);
        outState.putInt("setup_step", setupStep);
        outState.putString("setup_name", setupName);
        outState.putString("setup_gender", setupGender);
        outState.putString("setup_age", setupAge);
        outState.putString("setup_height", setupHeight);
        super.onSaveInstanceState(outState);
    }

    private void showScreen(Screen screen, boolean addToBackStack) {
        if (addToBackStack && currentScreen != screen) backStack.push(currentScreen);
        currentScreen = screen;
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
                bindProfileSetup();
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

    private void openBuildings(String query) {
        buildingQuery = query == null ? "" : query;
        String needle = buildingQuery.trim().toLowerCase(Locale.ROOT);
        for (MapInfo map : maps) {
            if (!needle.isEmpty() && map.name.toLowerCase(Locale.ROOT).contains(needle)) {
                selectedMapId = map.id;
                buildingQuery = "";
                break;
            }
        }
        if (!buildingQuery.isEmpty()) {
            for (Building building : buildings) {
                if (building.name.toLowerCase(Locale.ROOT).equals(needle)) {
                    selectedMapId = building.mapId;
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
        mapSearch.setText(mapQuery);
        buildingSearch.setText(buildingQuery);
        mapSearch.addTextChangedListener(simpleWatcher(s -> {
            mapQuery = s.toString();
            renderMapChoices(mapQuery);
        }));
        buildingSearch.addTextChangedListener(simpleWatcher(s -> {
            buildingQuery = s.toString();
            renderBuildingList();
        }));
        renderMapChoices(mapQuery);
        renderBuildingList();
    }

    private void renderMapChoices(String query) {
        LinearLayout choices = findViewById(R.id.map_selector);
        TextView empty = findViewById(R.id.map_search_empty);
        if (choices == null) return;
        choices.removeAllViews();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (MapInfo map : maps) {
            if (!map.name.toLowerCase(Locale.ROOT).contains(needle)) continue;
            count++;
            MaterialButton chip = new MaterialButton(this);
            chip.setText(map.name + (map.demo ? " · DEMO" : ""));
            chip.setAllCaps(false);
            chip.setMinHeight(dp(44));
            chip.setInsetTop(0);
            chip.setInsetBottom(0);
            chip.setCornerRadius(dp(22));
            chip.setStrokeWidth(dp(1));
            boolean selected = map.id.equals(selectedMapId);
            chip.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, selected ? R.color.primary : R.color.surface)));
            chip.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(this, selected ? R.color.primary : R.color.outline)));
            chip.setTextColor(ContextCompat.getColor(this, selected ? R.color.on_primary : R.color.text_primary));
            chip.setContentDescription(map.name + (map.demo ? ", demo map" : ", selected map"));
            chip.setOnClickListener(v -> {
                selectedMapId = map.id;
                buildingQuery = "";
                TextInputEditText buildingSearch = findViewById(R.id.building_search);
                if (buildingSearch != null) buildingSearch.setText("");
                renderMapChoices(mapQuery);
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
        MapInfo map = findMap(selectedMapId);
        selectedMap.setText(map == null ? "Selected map" : map.name + (map.demo ? " · DEMO CONTENT" : ""));
        list.removeAllViews();
        String needle = buildingQuery.trim().toLowerCase(Locale.ROOT);
        int count = 0;
        for (Building building : buildings) {
            if (!building.mapId.equals(selectedMapId)) continue;
            if (!building.name.toLowerCase(Locale.ROOT).contains(needle)
                    && !building.subtitle.toLowerCase(Locale.ROOT).contains(needle)) continue;
            count++;
            View row = LayoutInflater.from(this).inflate(R.layout.item_building, list, false);
            ((TextView) row.findViewById(R.id.building_name)).setText(building.name);
            ((TextView) row.findViewById(R.id.building_subtitle)).setText(building.subtitle);
            TextView badge = row.findViewById(R.id.building_demo_badge);
            badge.setVisibility(building.demo ? View.VISIBLE : View.GONE);
            row.setContentDescription(building.name + (building.demo ? ", demo content" : "") + ", open floors");
            row.setOnClickListener(v -> {
                selectedBuilding = building;
                selectedFloor = building.floorNumbers.contains("2") ? "2" : building.floorNumbers.isEmpty() ? "" : building.floorNumbers.get(0);
                if (building.restricted) showRestrictedAccessDialog(building.name);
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
        if (selectedBuilding == null) {
            showError("Building unavailable", "Return to the map list and select a building.");
            return;
        }
        ((TextView) findViewById(R.id.floor_building_name)).setText(selectedBuilding.name);
        TextView demoBadge = findViewById(R.id.floor_demo_badge);
        demoBadge.setVisibility(selectedBuilding.demo ? View.VISIBLE : View.GONE);
        TextView note = findViewById(R.id.floor_data_note);
        note.setText(selectedBuilding.demo
                ? "Demo floor list. No floor plan or navigation data is provided."
                : "Floor 2 is the only verified navigation floor. Floor-plan data is not available yet.");

        IsometricBuildingView illustration = findViewById(R.id.isometric_building);
        LinearLayout buttons = findViewById(R.id.floor_button_list);
        int count = selectedBuilding.floorNumbers.size();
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
        for (int floorIndex = selectedBuilding.floorNumbers.size() - 1; floorIndex >= 0; floorIndex--) {
            String floor = selectedBuilding.floorNumbers.get(floorIndex);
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
            button.setContentDescription("Select floor " + floor + (selectedBuilding.demo ? ", demo floor" : ""));
            FrameLayout.LayoutParams buttonParams = new FrameLayout.LayoutParams(dp(50), dp(50), Gravity.CENTER);
            row.addView(button, buttonParams);
            applyFloorButtonState(button, floor.equals(selectedFloor));
            button.setOnClickListener(v -> {
                selectedFloor = floor;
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
        destinationQuery = "";
        showScreen(Screen.SEARCH, true);
    }

    private void bindSearch() {
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());
        TextView context = findViewById(R.id.floor_context);
        context.setText((selectedBuilding == null ? "Selected floor" : selectedBuilding.name) + " · Floor " + selectedFloor);
        TextView mapStatus = findViewById(R.id.floor_plan_status);
        MapPreviewView floorPlan = findViewById(R.id.search_map);
        boolean realTarget = selectedBuilding != null && !selectedBuilding.demo && MAP_FSKM.equals(selectedBuilding.mapId) && "2".equals(selectedFloor);
        if (realTarget) {
            mapStatus.setText("Floor plan not available · No verified plan asset is included");
            floorPlan.setMessage("Verified floor plan\nnot available");
        } else {
            mapStatus.setText("Demo floor · Navigation unavailable");
            floorPlan.setMessage("Demo content\nNo floor plan or route data");
        }
        findViewById(R.id.select_start_node).setOnClickListener(v -> showError(
                "Starting nodes unavailable", "No verified walkable-node data is included for this floor. A starting node cannot be selected yet."));
        TextInputEditText destination = findViewById(R.id.destination_input);
        destination.setText(destinationQuery);
        destination.addTextChangedListener(simpleWatcher(s -> destinationQuery = s.toString()));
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
            selectedDestination = value(destination);
            showScreen(Screen.NAVIGATION, true);
        });
    }

    private void bindNavigation() {
        ((MapPreviewView) findViewById(R.id.navigation_map)).setMessage("Route unavailable\nNo verified route data");
        ((TextView) findViewById(R.id.navigation_destination)).setText(selectedDestination.isEmpty() ? "Destination not selected" : selectedDestination);
        findViewById(R.id.navigation_back).setOnClickListener(v -> navigateBack());
        findViewById(R.id.stop_navigation).setOnClickListener(v -> showConfirmation(
                "Leave navigation preview?", "No navigation session is active. Return to the floor search?", "Return", this::navigateBack));
    }

    private void bindProfile() {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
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
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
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
            if (!validAge(value(age)) || !validHeight(value(height))) {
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

    private void bindProfileSetup() {
        TextView title = findViewById(R.id.setup_title);
        TextView subtitle = findViewById(R.id.setup_subtitle);
        TextView stepLabel = findViewById(R.id.setup_step_label);
        android.widget.ProgressBar progress = findViewById(R.id.setup_progress);
        View namePanel = findViewById(R.id.setup_name_panel);
        View genderPanel = findViewById(R.id.setup_gender_panel);
        View heightPanel = findViewById(R.id.setup_height_panel);
        MaterialButton previous = findViewById(R.id.setup_previous);
        MaterialButton next = findViewById(R.id.setup_next);
        progress.setMax(3);
        progress.setProgress(setupStep + 1);
        stepLabel.setText("STEP " + (setupStep + 1) + " OF 3");
        namePanel.setVisibility(setupStep == 0 ? View.VISIBLE : View.GONE);
        genderPanel.setVisibility(setupStep == 1 ? View.VISIBLE : View.GONE);
        heightPanel.setVisibility(setupStep == 2 ? View.VISIBLE : View.GONE);
        previous.setVisibility(setupStep == 0 ? View.INVISIBLE : View.VISIBLE);
        if (setupStep == 0) {
            title.setText("What should we call you?");
            subtitle.setText("Set up your profile to continue. No account is needed.");
            ((TextInputEditText) findViewById(R.id.setup_name)).setText(setupName);
        } else if (setupStep == 1) {
            title.setText("A little about you");
            subtitle.setText("Add the details requested for your navigation profile.");
            ((TextInputEditText) findViewById(R.id.setup_age)).setText(setupAge);
            setGenderSelection((RadioGroup) findViewById(R.id.setup_gender_group), setupGender);
        } else {
            title.setText("Your height");
            subtitle.setText("Enter height in centimetres. You can update it later.");
            ((TextInputEditText) findViewById(R.id.setup_height)).setText(setupHeight);
        }
        next.setText(setupStep == 2 ? "Finish setup" : "Continue");
        EditText activeInput = setupStep == 0 ? findViewById(R.id.setup_name)
                : setupStep == 1 ? findViewById(R.id.setup_age) : findViewById(R.id.setup_height);
        activeInput.setOnEditorActionListener((textView, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT || actionId == EditorInfo.IME_ACTION_DONE) {
                hideKeyboard(textView);
                next.performClick();
                return true;
            }
            return false;
        });
        previous.setOnClickListener(v -> {
            captureSetupFields();
            setupStep = Math.max(0, setupStep - 1);
            showScreen(Screen.PROFILE_SETUP, false);
        });
        next.setOnClickListener(v -> {
            if (!captureAndValidateSetupStep()) return;
            if (setupStep < 2) {
                setupStep++;
                showScreen(Screen.PROFILE_SETUP, false);
            } else {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putString("first_name", setupName)
                        .putString("gender", setupGender).putString("age", setupAge)
                        .putString("height", setupHeight).putBoolean(KEY_PROFILE_COMPLETE, true).apply();
                backStack.clear();
                showScreen(Screen.HOME, false);
            }
        });
    }

    private void loadSetupDraft() {
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        setupName = prefs.getString("first_name", "");
        setupGender = prefs.getString("gender", "");
        setupAge = prefs.getString("age", "");
        setupHeight = prefs.getString("height", "");
    }

    private void captureSetupFields() {
        if (setupStep == 0) {
            TextInputEditText name = findViewById(R.id.setup_name);
            if (name != null) setupName = value(name);
        } else if (setupStep == 1) {
            TextInputEditText age = findViewById(R.id.setup_age);
            if (age != null) setupAge = value(age);
            RadioGroup gender = findViewById(R.id.setup_gender_group);
            if (gender != null && gender.getCheckedRadioButtonId() != -1) setupGender = getSelectedGender(gender);
        } else {
            TextInputEditText height = findViewById(R.id.setup_height);
            if (height != null) setupHeight = value(height);
        }
    }

    private boolean captureAndValidateSetupStep() {
        captureSetupFields();
        if (setupStep == 0 && setupName.isEmpty()) {
            ((TextInputLayout) findViewById(R.id.setup_name_layout)).setError("Enter your name");
            return false;
        }
        if (setupStep == 1) {
            if (setupGender.isEmpty()) {
                showError("Select a gender", "Choose an option to continue.");
                return false;
            }
            if (!validAge(setupAge)) {
                ((TextInputLayout) findViewById(R.id.setup_age_layout)).setError("Enter age as a whole number");
                return false;
            }
        }
        if (setupStep == 2 && !validHeight(setupHeight)) {
            ((TextInputLayout) findViewById(R.id.setup_height_layout)).setError("Enter height in centimetres");
            return false;
        }
        return true;
    }

    private boolean validAge(String age) {
        try { return Integer.parseInt(age) > 0; }
        catch (Exception ignored) { return false; }
    }

    private boolean validHeight(String height) {
        try { return Float.parseFloat(height) > 0f; }
        catch (Exception ignored) { return false; }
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
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_restricted_access, null, false);
        TextInputLayout pinLayout = content.findViewById(R.id.restricted_pin_layout);
        TextInputEditText pin = content.findViewById(R.id.restricted_pin);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Restricted access")
                .setMessage(resourceName + " requires a PIN. Access remains locked until secure PIN verification is available.")
                .setView(content)
                .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                .setPositiveButton("Continue", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (value(pin).isEmpty()) pinLayout.setError("Enter the PIN");
            else pinLayout.setError("PIN verification is not configured. This content remains locked.");
            pin.requestFocus();
        }));
        dialog.show();
    }

    private void showConfirmation(String title, String message, String confirm, Runnable onConfirm) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_confirmation, null, false);
        ((TextView) content.findViewById(R.id.confirmation_title)).setText(title);
        ((TextView) content.findViewById(R.id.confirmation_message)).setText(message);
        new MaterialAlertDialogBuilder(this).setView(content)
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton(confirm, (dialog, which) -> onConfirm.run()).show();
    }

    private void showError(String title, String message) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_error, null, false);
        ((TextView) content.findViewById(R.id.error_title)).setText(title);
        ((TextView) content.findViewById(R.id.error_message)).setText(message);
        new MaterialAlertDialogBuilder(this).setView(content)
                .setPositiveButton("Got it", (dialog, which) -> dialog.dismiss()).show();
    }

    private TextWatcher simpleWatcher(java.util.function.Consumer<CharSequence> action) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { action.accept(s); }
            @Override public void afterTextChanged(Editable s) { }
        };
    }

    private MapInfo findMap(String id) {
        for (MapInfo map : maps) if (map.id.equals(id)) return map;
        return null;
    }

    private Building findBuilding(String id) {
        for (Building building : buildings) if (building.id.equals(id)) return building;
        return null;
    }

    private String value(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private void hideKeyboard(View view) {
        InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null) manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private void navigateBack() {
        if (currentScreen == Screen.PROFILE_SETUP) {
            if (setupStep > 0) {
                captureSetupFields();
                setupStep--;
                showScreen(Screen.PROFILE_SETUP, false);
            }
            return;
        }
        if (backStack.isEmpty()) {
            if (currentScreen != Screen.HOME) showScreen(Screen.HOME, false);
            else finish();
        } else {
            showScreen(backStack.pop(), false);
        }
    }

    @Override public void onBackPressed() { navigateBack(); }

    private static final class MapInfo {
        final String id, name;
        final boolean demo;
        MapInfo(String id, String name, boolean demo) { this.id = id; this.name = name; this.demo = demo; }
    }

    private static final class Building {
        final String id, mapId, name, subtitle;
        final List<String> floorNumbers;
        final boolean demo, restricted;
        Building(String id, String mapId, String name, String subtitle, List<String> floorNumbers, boolean demo, boolean restricted) {
            this.id = id; this.mapId = mapId; this.name = name; this.subtitle = subtitle;
            this.floorNumbers = floorNumbers; this.demo = demo; this.restricted = restricted;
        }
    }
}
