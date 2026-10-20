package com.finalyear.stepmap;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Main screen controller for the StepMap prototype. */
public class MainActivity extends AppCompatActivity {
    private static final String PREFS = "stepmap_profile";
    // Prototype-only credential. Replace with an authenticated server-side authorization flow.
    private static final String DEMO_RESTRICTED_PASSWORD = "NAVI2026";

    private enum Screen { HOME, SEARCH, NAVIGATION, PROFILE, PROFILE_DETAILS, BUILDINGS }

    private final ArrayDeque<Screen> backStack = new ArrayDeque<>();
    private Screen currentScreen = Screen.HOME;
    private String pendingFrom = "";
    private String pendingTo = "";
    private String selectedDestination = "Main Library";
    private boolean loadingDialogVisible;

    private final List<Building> buildings = Arrays.asList(
            new Building("FSKM Building CS 1", "Computer Science · Floors 1–5", false),
            new Building("Main Library", "Central campus · Floors 1–4", false),
            new Building("Student Centre", "Campus services · Floors 1–3", false),
            new Building("Engineering Block A", "Engineering · Floors 1–6", false),
            new Building("Research Laboratory", "Research wing · Restricted floors", true),
            new Building("Administration Building", "Campus administration · Floors 1–4", false),
            new Building("Server Room 2", "Information technology · Restricted room", true)
    );

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        boolean dark = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("dark_mode", false);
        AppCompatDelegate.setDefaultNightMode(dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        super.onCreate(savedInstanceState);
        showScreen(Screen.HOME, false);
    }

    private void showScreen(Screen screen, boolean addToBackStack) {
        if (addToBackStack) backStack.push(currentScreen);
        currentScreen = screen;
        switch (screen) {
            case HOME:
                setContentView(R.layout.activity_main);
                bindHome();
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
            case BUILDINGS:
                setContentView(R.layout.activity_buildings);
                bindBuildings();
                break;
        }
    }

    private void bindHome() {
        findViewById(R.id.profile_button).setOnClickListener(v -> showScreen(Screen.PROFILE, true));
        findViewById(R.id.buildings_button).setOnClickListener(v -> openBuildings());
        findViewById(R.id.help_go).setOnClickListener(v -> openSearch("", ""));
        findViewById(R.id.nearby_card_1).setOnClickListener(v -> openSearch("My location", "FSKM Building CS 1"));
        findViewById(R.id.nearby_card_2).setOnClickListener(v -> openSearch("My location", "Main Library"));

        TextInputEditText search = findViewById(R.id.home_search);
        search.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                String query = value(search);
                if (!query.isEmpty()) openSearch("My location", query);
                return true;
            }
            return false;
        });
    }

    private void openSearch(String from, String to) {
        pendingFrom = from;
        pendingTo = to;
        showScreen(Screen.SEARCH, true);
    }

    private void bindSearch() {
        ImageButton back = findViewById(R.id.back_button);
        back.setOnClickListener(v -> navigateBack());
        TextInputEditText from = findViewById(R.id.from_input);
        TextInputEditText to = findViewById(R.id.to_input);
        MaterialButton go = findViewById(R.id.search_go);
        from.setText(pendingFrom);
        to.setText(pendingTo);
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                pendingFrom = value(from);
                pendingTo = value(to);
                go.setEnabled(!pendingFrom.isEmpty() && !pendingTo.isEmpty());
            }
            @Override public void afterTextChanged(Editable s) { }
        };
        from.addTextChangedListener(watcher);
        to.addTextChangedListener(watcher);
        go.setEnabled(!pendingFrom.trim().isEmpty() && !pendingTo.trim().isEmpty());
        go.setOnClickListener(v -> {
            pendingFrom = value(from);
            pendingTo = value(to);
            hideKeyboard(v);
            if (pendingFrom.isEmpty() || pendingTo.isEmpty()) {
                showError("Add both locations", "Enter a starting point and destination to plan a route.");
            } else if (isRestricted(pendingTo)) {
                showRestrictedAccessDialog(pendingTo);
            } else if (pendingTo.toLowerCase(Locale.ROOT).contains("not found")) {
                showError("Location not found", "Check the destination name and try again.");
            } else {
                startNavigation(pendingTo);
            }
        });
    }

    private void bindNavigation() {
        ((MapPreviewView) findViewById(R.id.navigation_map)).setShowRoute(true);
        TextView destination = findViewById(R.id.navigation_destination);
        destination.setText(selectedDestination);
        findViewById(R.id.navigation_back).setOnClickListener(v -> navigateBack());
        findViewById(R.id.stop_navigation).setOnClickListener(v -> showConfirmation(
                "Stop navigation?", "Your current route will be ended.", "Stop", () -> navigateBack()));
    }

    private void bindProfile() {
        TextView name = findViewById(R.id.profile_name);
        String savedName = getSharedPreferences(PREFS, MODE_PRIVATE).getString("first_name", "");
        name.setText(savedName.isEmpty() ? "User 1" : savedName);
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());
        findViewById(R.id.profile_details_row).setOnClickListener(v -> showScreen(Screen.PROFILE_DETAILS, true));
        findViewById(R.id.logout_row).setOnClickListener(v -> showConfirmation(
                "Log out?", "Are you sure you want to log out?", "Log out", () -> {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove("logged_in").apply();
                    backStack.clear();
                    showScreen(Screen.HOME, false);
                }));

        MaterialSwitch darkMode = findViewById(R.id.dark_mode_switch);
        boolean enabled = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("dark_mode", false);
        darkMode.setChecked(enabled);
        darkMode.setOnCheckedChangeListener((button, checked) -> {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("dark_mode", checked).apply();
            AppCompatDelegate.setDefaultNightMode(checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    private void bindProfileDetails() {
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());
        TextInputEditText first = findViewById(R.id.first_name_input);
        TextInputEditText last = findViewById(R.id.last_name_input);
        TextInputEditText age = findViewById(R.id.age_input);
        TextInputEditText height = findViewById(R.id.height_input);
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        first.setText(prefs.getString("first_name", ""));
        last.setText(prefs.getString("last_name", ""));
        age.setText(prefs.getString("age", ""));
        height.setText(prefs.getString("height", ""));
        String gender = prefs.getString("gender", "");
        if ("Male".equals(gender)) ((android.widget.RadioButton) findViewById(R.id.gender_male)).setChecked(true);
        else if ("Female".equals(gender)) ((android.widget.RadioButton) findViewById(R.id.gender_female)).setChecked(true);
        else if ("Other".equals(gender)) ((android.widget.RadioButton) findViewById(R.id.gender_other)).setChecked(true);

        findViewById(R.id.save_profile).setOnClickListener(v -> {
            TextInputLayout firstLayout = findViewById(R.id.first_name_layout);
            if (value(first).isEmpty()) {
                firstLayout.setError("Enter your first name");
                first.requestFocus();
                return;
            }
            firstLayout.setError(null);
            int checkedId = ((android.widget.RadioGroup) findViewById(R.id.gender_group)).getCheckedRadioButtonId();
            String selectedGender = checkedId == R.id.gender_male ? "Male" : checkedId == R.id.gender_female ? "Female" : checkedId == R.id.gender_other ? "Other" : "";
            prefs.edit().putString("first_name", value(first)).putString("last_name", value(last))
                    .putString("age", value(age)).putString("height", value(height)).putString("gender", selectedGender).apply();
            android.widget.Toast.makeText(this, "Profile details saved", android.widget.Toast.LENGTH_SHORT).show();
            navigateBack();
        });
    }

    private void openBuildings() {
        showScreen(Screen.BUILDINGS, true);
        showLoadingDialog();
    }

    private void bindBuildings() {
        findViewById(R.id.back_button).setOnClickListener(v -> navigateBack());
        TextInputEditText search = findViewById(R.id.building_search);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { renderBuildingList(s.toString()); }
            @Override public void afterTextChanged(Editable s) { }
        });
        renderBuildingList("");
    }

    private void renderBuildingList(String query) {
        LinearLayout list = findViewById(R.id.building_list);
        TextView empty = findViewById(R.id.building_empty);
        TextView count = findViewById(R.id.building_count);
        if (list == null) return;
        list.removeAllViews();
        int matches = 0;
        String needle = query.trim().toLowerCase(Locale.ROOT);
        for (Building building : buildings) {
            if (!building.name.toLowerCase(Locale.ROOT).contains(needle)) continue;
            matches++;
            View row = LayoutInflater.from(this).inflate(R.layout.item_building, list, false);
            ((TextView) row.findViewById(R.id.building_name)).setText(building.name);
            ((TextView) row.findViewById(R.id.building_subtitle)).setText(building.subtitle);
            row.setOnClickListener(v -> {
                if (building.restricted) {
                    showRestrictedAccessDialog(building.name);
                } else {
                    openSearch("My location", building.name);
                }
            });
            list.addView(row);
        }
        empty.setVisibility(matches == 0 ? View.VISIBLE : View.GONE);
        count.setText(needle.isEmpty() ? "All campus buildings" : matches + (matches == 1 ? " result" : " results"));
    }

    private void startNavigation(String destination) {
        selectedDestination = destination;
        showScreen(Screen.NAVIGATION, true);
    }

    private void showRestrictedAccessDialog(String destination) {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_restricted_access, null, false);
        TextInputLayout passwordLayout = content.findViewById(R.id.restricted_password_layout);
        TextInputEditText password = content.findViewById(R.id.restricted_password);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(content)
                .setNegativeButton("Cancel", (d, which) -> d.dismiss())
                .setPositiveButton("Unlock", null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (DEMO_RESTRICTED_PASSWORD.equals(value(password))) {
                dialog.dismiss();
                if (currentScreen == Screen.BUILDINGS) openSearch("My location", destination);
                else startNavigation(destination);
            } else {
                passwordLayout.setError("Password not recognized. Try again.");
                password.requestFocus();
            }
        }));
        dialog.show();
    }

    private void showLoadingDialog() {
        if (loadingDialogVisible || isFinishing()) return;
        loadingDialogVisible = true;
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_loading, null, false);
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(content).setCancelable(false).create();
        dialog.setOnDismissListener(d -> loadingDialogVisible = false);
        dialog.show();
        new android.os.Handler(getMainLooper()).postDelayed(() -> {
            if (!isFinishing() && dialog.isShowing()) dialog.dismiss();
        }, 650);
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
        new MaterialAlertDialogBuilder(this).setView(content).setPositiveButton("Dismiss", (dialog, which) -> dialog.dismiss()).show();
    }

    private boolean isRestricted(String destination) {
        String lower = destination.toLowerCase(Locale.ROOT);
        return lower.contains("restricted") || lower.contains("server room") || lower.contains("staff only");
    }

    private String value(EditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private void hideKeyboard(View view) {
        InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null) manager.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    private void navigateBack() {
        if (backStack.isEmpty()) {
            if (currentScreen != Screen.HOME) showScreen(Screen.HOME, false);
            else finish();
        } else {
            showScreen(backStack.pop(), false);
        }
    }

    @Override
    public void onBackPressed() {
        navigateBack();
    }

    private static final class Building {
        final String name;
        final String subtitle;
        final boolean restricted;
        Building(String name, String subtitle, boolean restricted) {
            this.name = name;
            this.subtitle = subtitle;
            this.restricted = restricted;
        }
    }
}
