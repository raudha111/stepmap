package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;

import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.navigation.ScreenNavigator;
import com.finalyear.stepmap.state.AppState;
import com.google.android.material.materialswitch.MaterialSwitch;

public final class ProfileScreen {
    private final Activity activity;
    private final ProfileRepository profileRepository;
    private final AppState appState;
    private final ScreenNavigator screenNavigator;
    private final DialogManager dialogs;
    private final ScreenHost host;

    public ProfileScreen(Activity activity, ProfileRepository profileRepository,
                         AppState appState, ScreenNavigator screenNavigator,
                         DialogManager dialogs, ScreenHost host) {
        this.activity = activity;
        this.profileRepository = profileRepository;
        this.appState = appState;
        this.screenNavigator = screenNavigator;
        this.dialogs = dialogs;
        this.host = host;
    }

    public void bind() {
        activity.findViewById(R.id.back_button).setOnClickListener(v -> host.navigateBack());

        Pedestrian profile;
        try {
            profile = profileRepository.getLocalProfile();
        } catch (RuntimeException error) {
            showUnavailableProfile();
            dialogs.showError("Profile unavailable",
                    "The saved profile could not be read from this device.");
            return;
        }
        if (profile == null) {
            appState.clearSetupDraft();
            screenNavigator.clearBackStack();
            host.showScreen(Screen.PROFILE_SETUP, false);
            return;
        }

        ((TextView) activity.findViewById(R.id.profile_name)).setText(profile.getPedName());
        ((TextView) activity.findViewById(R.id.profile_summary)).setText(
                "Gender  " + profile.getPedGender() + "\nAge  " + profile.getPedAge()
                        + "\nHeight  " + profile.getPedHeightCm() + " cm");
        activity.findViewById(R.id.profile_details_row).setOnClickListener(
                v -> host.showScreen(Screen.PROFILE_DETAILS, true));
        activity.findViewById(R.id.delete_profile).setOnClickListener(v ->
                dialogs.showConfirmation("Delete profile?",
                        "Delete the saved profile from this device? Map and navigation data will remain.",
                        "Delete", this::deleteProfile));

        MaterialSwitch darkMode = activity.findViewById(R.id.dark_mode_switch);
        darkMode.setChecked(profileRepository.isDarkModeEnabled());
        darkMode.setOnCheckedChangeListener((button, checked) -> {
            profileRepository.setDarkModeEnabled(checked);
            AppCompatDelegate.setDefaultNightMode(
                    checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    private void deleteProfile() {
        if (!profileRepository.deleteProfile()) {
            dialogs.showError("Profile not deleted",
                    "The saved profile could not be deleted. Other records were left unchanged.");
            return;
        }
        appState.clearSetupDraft();
        screenNavigator.clearBackStack();
        host.showScreen(Screen.PROFILE_SETUP, false);
    }

    private void showUnavailableProfile() {
        ((TextView) activity.findViewById(R.id.profile_name)).setText("Profile unavailable");
        ((TextView) activity.findViewById(R.id.profile_summary))
                .setText("Saved profile details could not be loaded.");
    }
}
