package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.RadioGroup;
import android.widget.Toast;

import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.utils.InputUtils;
import com.finalyear.stepmap.utils.ProfileInputUtils;
import com.finalyear.stepmap.utils.ValidationUtils;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

// Handles displaying, validating, and saving the user's existing profile details.
public class ProfileDetailsScreen {

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final ProfileRepository profileRepository;
    private final ScreenHost host;
    private final DialogManager dialogs;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Initializes the screen with its required dependencies.
    public ProfileDetailsScreen(
            Activity activity,
            ProfileRepository profileRepository,
            DialogManager dialogs,
            ScreenHost host
    ) {
        this.activity = activity;
        this.profileRepository = profileRepository;
        this.dialogs = dialogs;
        this.host = host;
    }

    // =====================================
    // PROFILE DETAILS
    // =====================================

    // Loads the existing profile, populates the fields, and binds the save action.
    public void bindProfileDetails() {

        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());

        Pedestrian profile;

        try {
            profile = profileRepository.getLocalProfile();
        } catch (RuntimeException error) {
            dialogs.showError(
                    "Profile unavailable",
                    "The saved profile could not be read from this device."
            );
            return;
        }

        if (profile == null) {
            host.showScreen(Screen.PROFILE_SETUP, false);
            return;
        }

        // =====================================
        // INPUT FIELDS
        // =====================================

        TextInputEditText name = activity.findViewById(R.id.name_input);
        TextInputEditText age = activity.findViewById(R.id.age_input);
        TextInputEditText height = activity.findViewById(R.id.height_input);

        name.setText(profile.getPedName());
        age.setText(String.valueOf(profile.getPedAge()));
        height.setText(String.valueOf(profile.getPedHeightCm()));

        RadioGroup genderGroup = activity.findViewById(R.id.gender_group);

        ProfileInputUtils.setGenderSelection(
                genderGroup,
                profile.getPedGender()
        );

        // =====================================
        // SAVE PROFILE
        // =====================================

        activity.findViewById(R.id.save_profile)
                .setOnClickListener(v -> {

                    TextInputLayout nameLayout =
                            activity.findViewById(R.id.name_layout);

                    String enteredName = InputUtils.value(name);
                    String enteredAge = InputUtils.value(age);
                    String enteredHeight = InputUtils.value(height);

                    // Validate name.
                    if (enteredName.isEmpty()) {
                        nameLayout.setError("Enter your name");
                        name.requestFocus();
                        return;
                    }

                    nameLayout.setError(null);

                    // Validate age and height.
                    if (!ValidationUtils.validAge(enteredAge)
                            || !ValidationUtils.validHeight(enteredHeight)) {

                        dialogs.showError(
                                "Check your details",
                                "Enter age as a whole number and height as a positive number in centimetres."
                        );
                        return;
                    }

                    // Validate gender.
                    String gender = ProfileInputUtils.getSelectedGender(genderGroup);

                    if (gender.isEmpty()) {
                        dialogs.showError(
                                "Select a gender",
                                "Choose an option before saving your profile."
                        );
                        return;
                    }

                    // Update the existing profile.
                    if (!profileRepository.updateProfile(
                            profile.getPedId(),
                            enteredName,
                            gender,
                            enteredAge,
                            enteredHeight
                    )) {
                        dialogs.showError(
                                "Profile not saved",
                                "Your profile could not be updated. Check the details and try again."
                        );
                        return;
                    }

                    Toast.makeText(
                            activity,
                            "Profile details saved",
                            Toast.LENGTH_SHORT
                    ).show();

                    host.navigateBack();
                });
    }
}