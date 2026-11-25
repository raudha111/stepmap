package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.TextView;
import android.view.MotionEvent;

import androidx.appcompat.app.AppCompatDelegate;

import android.os.SystemClock;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.navigation.ScreenNavigator;
import com.finalyear.stepmap.state.AppState;
import com.google.android.material.materialswitch.MaterialSwitch;


/** Loads and displays the local profile and its settings. */
public final class ProfileScreen {

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final ProfileRepository profileRepository;
    private final AppState appState;
    private final ScreenNavigator screenNavigator;
    private final DialogManager dialogs;
    private final ScreenHost host;

    // Admin access gesture
    private static final int REQUIRED_ADMIN_TAPS = 7;
    private static final long ADMIN_TAP_TIMEOUT = 3000;

    private int adminTapCount = 0;
    private long lastAdminTapTime = 0;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Creates the profile controller with its data, navigation, and dialog dependencies.
    public ProfileScreen(
            Activity activity,
            ProfileRepository profileRepository,
            AppState appState,
            ScreenNavigator screenNavigator,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.profileRepository = profileRepository;
        this.appState = appState;
        this.screenNavigator = screenNavigator;
        this.dialogs = dialogs;
        this.host = host;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Loads the saved profile and binds profile actions and settings.
    public void bind() {
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());

        Pedestrian profile;
        try {
            profile = profileRepository.getLocalProfile();
        } catch (RuntimeException error) {
            showUnavailableProfile();
            dialogs.showError(
                    "Profile unavailable",
                    "The saved profile could not be read from this device."
            );
            return;
        }
        if (profile == null) {
            appState.clearSetupDraft();
            screenNavigator.clearBackStack();
            host.showScreen(Screen.PROFILE_SETUP, false);
            return;
        }
        setupAdminAccess(profile.getPedId());

        ((TextView) activity.findViewById(R.id.profile_name))
                .setText(profile.getPedName());
        ((TextView) activity.findViewById(R.id.profile_gender_value))
                .setText(profile.getPedGender());

        ((TextView) activity.findViewById(R.id.profile_age_value))
                .setText(String.valueOf(profile.getPedAge()));

        ((TextView) activity.findViewById(R.id.profile_height_value))
                .setText(profile.getPedHeightCm() + " cm");
        activity.findViewById(R.id.profile_details_row)
                .setOnClickListener(v -> host.showScreen(Screen.PROFILE_DETAILS, true));
        activity.findViewById(R.id.delete_profile).setOnClickListener(v ->
                dialogs.showConfirmation(
                        "Delete profile?",
                        "Delete the saved profile from this device? Map and navigation data will remain.",
                        "Delete",
                        this::deleteProfile
                ));

        MaterialSwitch darkMode = activity.findViewById(R.id.dark_mode_switch);
        darkMode.setChecked(profileRepository.isDarkModeEnabled());
        darkMode.setOnCheckedChangeListener((button, checked) -> {
            profileRepository.setDarkModeEnabled(checked);
            AppCompatDelegate.setDefaultNightMode(
                    checked
                            ? AppCompatDelegate.MODE_NIGHT_YES
                            : AppCompatDelegate.MODE_NIGHT_NO
            );
        });
        setupAdminModeSwitch(profile.getPedId());
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Deletes the profile and returns to setup after a successful deletion.
    private void deleteProfile() {
        if (!profileRepository.deleteProfile()) {
            dialogs.showError(
                    "Profile not deleted",
                    "The saved profile could not be deleted. Other records were left unchanged."
            );
            return;
        }
        appState.endAdminSession();
        appState.clearSetupDraft();
        screenNavigator.clearBackStack();
        host.showScreen(Screen.PROFILE_SETUP, false);
    }

    // Displays the unavailable state after profile loading fails.
    private void showUnavailableProfile() {
        ((TextView) activity.findViewById(R.id.profile_name))
                .setText("Profile unavailable");
        ((TextView) activity.findViewById(R.id.profile_gender_value))
                .setText("Unavailable");

        ((TextView) activity.findViewById(R.id.profile_age_value))
                .setText("Unavailable");

        ((TextView) activity.findViewById(R.id.profile_height_value))
                .setText("Unavailable");
    }

    // Registers the hidden seven-tap gesture for admin access.
    private void setupAdminAccess(String pedestrianId) {

        TextView profileTitle =
                activity.findViewById(R.id.profile_title);

        setupAdminTitleAnimation(profileTitle);

        profileTitle.setOnClickListener(v -> {

            long currentTime = SystemClock.elapsedRealtime();

            if (currentTime - lastAdminTapTime > ADMIN_TAP_TIMEOUT) {
                adminTapCount = 0;
            }

            lastAdminTapTime = currentTime;
            adminTapCount++;

            if (adminTapCount >= REQUIRED_ADMIN_TAPS) {
                adminTapCount = 0;
                lastAdminTapTime = 0;

                dialogs.showAdminLoginDialog(pedestrianId);
            }
        });
    }

    // Displays the Admin Mode switch and handles session termination.
    private void setupAdminModeSwitch(String pedestrianId) {

        MaterialSwitch adminMode = activity.findViewById(R.id.admin_mode_switch);
        android.view.View adminDivider = activity.findViewById(R.id.admin_mode_divider);

        boolean isActive = appState.isAdminSessionActive()
                && pedestrianId.equals(appState.getActiveAdminPedestrianId());

        if (!isActive) {
            adminMode.setVisibility(android.view.View.GONE);
            adminDivider.setVisibility(android.view.View.GONE);
            return;
        }

        adminMode.setVisibility(android.view.View.VISIBLE);
        adminDivider.setVisibility(android.view.View.VISIBLE);

        adminMode.setOnCheckedChangeListener(null);
        adminMode.setChecked(true);

        adminMode.setOnCheckedChangeListener((button, checked) -> {

            if (checked) {
                return;
            }

            // Restore the switch while awaiting confirmation.
            adminMode.setChecked(true);

            dialogs.showConfirmation(
                    "Exit Admin Mode?",
                    "Are you sure you want to end your Admin Mode session?",
                    "Exit",
                    () -> {
                        appState.endAdminSession();

                        adminMode.setVisibility(android.view.View.GONE);
                        adminDivider.setVisibility(android.view.View.GONE);
                    }
            );
        });
    }

    private void setupAdminTitleAnimation(TextView title) {
        title.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.animate()
                            .scaleX(0.92f)
                            .scaleY(0.92f)
                            .setDuration(80)
                            .start();
                    break;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(180)
                            .setInterpolator(
                                    new android.view.animation.OvershootInterpolator(3f)
                            )
                            .start();
                    break;
            }

            return false;
        });
    }

    public void refreshAdminModeSwitch() {
        Pedestrian profile = profileRepository.getLocalProfile();

        if (profile != null) {
            setupAdminModeSwitch(profile.getPedId());
        }
    }
}
