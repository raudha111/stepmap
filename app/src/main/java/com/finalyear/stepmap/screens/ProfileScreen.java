package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatDelegate;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.navigation.Screen;
import com.google.android.material.materialswitch.MaterialSwitch;

public final class ProfileScreen {
    private final Activity activity;
    private final ProfileRepository profileRepository;
    private final ScreenHost host;

    public ProfileScreen(Activity activity, ProfileRepository profileRepository, ScreenHost host) {
        this.activity = activity;
        this.profileRepository = profileRepository;
        this.host = host;
    }

    public void bind() {
        String name = profileRepository.getFirstName();
        ((TextView) activity.findViewById(R.id.profile_name)).setText(name.isEmpty() ? "Profile" : name);
        String gender = profileRepository.getGenderForSummary();
        String age = profileRepository.getAgeForSummary();
        String height = profileRepository.getHeightForSummary();
        ((TextView) activity.findViewById(R.id.profile_summary)).setText("Gender  " + gender + "\nAge  " + age + "\nHeight  " + height + " cm");
        activity.findViewById(R.id.back_button).setOnClickListener(v -> host.navigateBack());
        activity.findViewById(R.id.profile_details_row).setOnClickListener(v -> host.showScreen(Screen.PROFILE_DETAILS, true));
        MaterialSwitch darkMode = activity.findViewById(R.id.dark_mode_switch);
        darkMode.setChecked(profileRepository.isDarkModeEnabled());
        darkMode.setOnCheckedChangeListener((button, checked) -> {
            profileRepository.setDarkModeEnabled(checked);
            AppCompatDelegate.setDefaultNightMode(checked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }
}
