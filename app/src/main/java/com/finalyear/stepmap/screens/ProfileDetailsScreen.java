package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.RadioGroup;
import android.widget.Toast;

import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.utils.InputUtils;
import com.finalyear.stepmap.utils.ValidationUtils;
import com.finalyear.stepmap.utils.ProfileInputUtils;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ProfileDetailsScreen {

    // Dependencies
    private final Activity activity;
    private final ProfileRepository profileRepository;
    private final ScreenHost host;
    private final DialogManager dialogs;

    // Callbacks to MainActivity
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

    public void bindProfileDetails() {

        // Back button
        activity.findViewById(R.id.back_button)
                .setOnClickListener(v -> host.navigateBack());

        // Get input fields
        TextInputEditText name = activity.findViewById(R.id.name_input);
        TextInputEditText age = activity.findViewById(R.id.age_input);
        TextInputEditText height = activity.findViewById(R.id.height_input);

        // Load existing profile data
        name.setText(profileRepository.getFirstName());
        age.setText(profileRepository.getAge());
        height.setText(profileRepository.getHeight());

        RadioGroup genderGroup =
                activity.findViewById(R.id.gender_group);

        ProfileInputUtils.setGenderSelection(genderGroup, profileRepository.getGender());

        // Save button
        activity.findViewById(R.id.save_profile)
                .setOnClickListener(v -> {

                    TextInputLayout nameLayout =
                            activity.findViewById(R.id.name_layout);

                    String enteredName = InputUtils.value(name);
                    String enteredAge = InputUtils.value(age);
                    String enteredHeight = InputUtils.value(height);

                    // Validate name
                    if (enteredName.isEmpty()) {
                        nameLayout.setError("Enter your name");
                        name.requestFocus();
                        return;
                    }

                    nameLayout.setError(null);

                    // Validate age and height
                    if (!ValidationUtils.validAge(enteredAge)
                            || !ValidationUtils.validHeight(enteredHeight)) {

                        dialogs.showError(
                                "Check your details",
                                "Enter age as a whole number and height as a positive number in centimetres."
                        );
                        return;
                    }

                    // Validate gender
                    String gender = ProfileInputUtils.getSelectedGender(genderGroup);

                    if (gender.isEmpty()) {
                        dialogs.showError(
                                "Select a gender",
                                "Choose an option before saving your profile."
                        );
                        return;
                    }

                    // Save profile
                    profileRepository.saveProfile(enteredName, gender, enteredAge, enteredHeight);

                    Toast.makeText(
                            activity,
                            "Profile details saved",
                            Toast.LENGTH_SHORT
                    ).show();

                    host.navigateBack();
                });
    }

}
