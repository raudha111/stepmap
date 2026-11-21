package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.finalyear.stepmap.R;
import com.finalyear.stepmap.data.ProfileRepository;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.navigation.ScreenNavigator;
import com.finalyear.stepmap.state.AppState;
import com.finalyear.stepmap.utils.InputUtils;
import com.finalyear.stepmap.utils.ProfileInputUtils;
import com.finalyear.stepmap.utils.ValidationUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ProfileSetupScreen {

    private final Activity activity;
    private final AppState appState;
    private final ProfileRepository profileRepository;
    private final ScreenNavigator screenNavigator;
    private final ScreenHost host;
    private final DialogManager dialogs;

    public ProfileSetupScreen(
            Activity activity,
            AppState appState,
            ProfileRepository profileRepository,
            ScreenNavigator screenNavigator,
            DialogManager dialogs,
            ScreenHost host) {

        this.activity = activity;
        this.appState = appState;
        this.profileRepository = profileRepository;
        this.screenNavigator = screenNavigator;
        this.dialogs = dialogs;
        this.host = host;
    }

    public void bindProfileSetup() {
        TextView title = activity.findViewById(R.id.setup_title);
        TextView subtitle = activity.findViewById(R.id.setup_subtitle);
        TextView stepLabel = activity.findViewById(R.id.setup_step_label);
        ProgressBar progress = activity.findViewById(R.id.setup_progress);

        View namePanel = activity.findViewById(R.id.setup_name_panel);
        View genderPanel = activity.findViewById(R.id.setup_gender_panel);
        View heightPanel = activity.findViewById(R.id.setup_height_panel);

        MaterialButton previous = activity.findViewById(R.id.setup_previous);
        MaterialButton next = activity.findViewById(R.id.setup_next);

        int step = appState.getSetupStep();

        progress.setMax(3);
        progress.setProgress(step + 1);

        stepLabel.setText("STEP " + (step + 1) + " OF 3");

        namePanel.setVisibility(step == 0 ? View.VISIBLE : View.GONE);
        genderPanel.setVisibility(step == 1 ? View.VISIBLE : View.GONE);
        heightPanel.setVisibility(step == 2 ? View.VISIBLE : View.GONE);

        previous.setVisibility(step == 0 ? View.INVISIBLE : View.VISIBLE);

        if (step == 0) {
            title.setText("What should we call you?");
            subtitle.setText("Set up your profile to continue. No account is needed.");

            ((TextInputEditText) activity.findViewById(R.id.setup_name))
                    .setText(appState.getSetupName());

        } else if (step == 1) {
            title.setText("A little about you");
            subtitle.setText("Add the details requested for your navigation profile.");

            ((TextInputEditText) activity.findViewById(R.id.setup_age))
                    .setText(appState.getSetupAge());

            ProfileInputUtils.setGenderSelection(
                    activity.findViewById(R.id.setup_gender_group), appState.getSetupGender());

        } else {
            title.setText("Your height");
            subtitle.setText("Enter height in centimetres. You can update it later.");

            ((TextInputEditText) activity.findViewById(R.id.setup_height))
                    .setText(appState.getSetupHeight());
        }

        next.setText(step == 2 ? "Finish setup" : "Continue");

        EditText activeInput = step == 0
                ? activity.findViewById(R.id.setup_name)
                : step == 1
                ? activity.findViewById(R.id.setup_age)
                : activity.findViewById(R.id.setup_height);

        activeInput.setOnEditorActionListener((textView, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_NEXT
                    || actionId == EditorInfo.IME_ACTION_DONE) {

                InputUtils.hideKeyboard(activity, textView);
                next.performClick();
                return true;
            }

            return false;
        });

        previous.setOnClickListener(v -> {
            captureFields();

            appState.setSetupStep(
                    Math.max(0, appState.getSetupStep() - 1));

            host.showScreen(Screen.PROFILE_SETUP, false);
        });

        next.setOnClickListener(v -> {
            if (!captureAndValidateSetupStep()) return;

            if (appState.getSetupStep() < 2) {
                appState.setSetupStep(appState.getSetupStep() + 1);

                host.showScreen(Screen.PROFILE_SETUP, false);

            } else {
                if (!profileRepository.saveSetupProfile(appState.getSetupName(),
                        appState.getSetupGender(), appState.getSetupAge(),
                        appState.getSetupHeight())) {
                    dialogs.showError("Profile not saved",
                            "Your profile could not be saved. Check the details and try again.");
                    return;
                }

                appState.clearSetupDraft();
                screenNavigator.clearBackStack();
                host.showScreen(Screen.HOME, false);
            }
        });
    }

    public void captureFields() {
        if (appState.getSetupStep() == 0) {
            TextInputEditText name = activity.findViewById(R.id.setup_name);

            if (name != null) {
                appState.setSetupName(InputUtils.value(name));
            }

        } else if (appState.getSetupStep() == 1) {
            TextInputEditText age = activity.findViewById(R.id.setup_age);

            if (age != null) {
                appState.setSetupAge(InputUtils.value(age));
            }

            RadioGroup gender = activity.findViewById(R.id.setup_gender_group);

            if (gender != null && gender.getCheckedRadioButtonId() != -1) {
                appState.setSetupGender(ProfileInputUtils.getSelectedGender(gender));
            }

        } else {
            TextInputEditText height = activity.findViewById(R.id.setup_height);

            if (height != null) {
                appState.setSetupHeight(InputUtils.value(height));
            }
        }
    }

    private boolean captureAndValidateSetupStep() {
        captureFields();

        if (appState.getSetupStep() == 0
                && appState.getSetupName().isEmpty()) {

            ((TextInputLayout) activity.findViewById(R.id.setup_name_layout))
                    .setError("Enter your name");

            return false;
        }

        if (appState.getSetupStep() == 1) {
            if (appState.getSetupGender().isEmpty()) {
                dialogs.showError("Select a gender", "Choose an option to continue.");
                return false;
            }

            if (!ValidationUtils.validAge(appState.getSetupAge())) {
                ((TextInputLayout) activity.findViewById(R.id.setup_age_layout))
                        .setError("Enter age as a whole number");

                return false;
            }
        }

        if (appState.getSetupStep() == 2
                && !ValidationUtils.validHeight(appState.getSetupHeight())) {

            ((TextInputLayout) activity.findViewById(R.id.setup_height_layout))
                    .setError("Enter height in centimetres");

            return false;
        }

        return true;
    }

    public boolean handleBack() {
        if (appState.getSetupStep() <= 0) return false;
        captureFields();
        appState.setSetupStep(appState.getSetupStep() - 1);
        host.showScreen(Screen.PROFILE_SETUP, false);
        return true;
    }
}
