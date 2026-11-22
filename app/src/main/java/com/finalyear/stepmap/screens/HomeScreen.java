package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.view.inputmethod.EditorInfo;

import com.finalyear.stepmap.R;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.utils.InputUtils;
import com.google.android.material.textfield.TextInputEditText;

/** Binds the home screen actions for profile and building search. */
public final class HomeScreen {

    // =====================================
    // FIELDS
    // =====================================

    private final Activity activity;
    private final BuildingScreen buildingScreen;
    private final ScreenHost host;

    // =====================================
    // CONSTRUCTOR
    // =====================================

    // Creates the home controller with its activity and screen collaborators.
    public HomeScreen(Activity activity, BuildingScreen buildingScreen, ScreenHost host) {
        this.activity = activity;
        this.buildingScreen = buildingScreen;
        this.host = host;
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Binds home navigation actions and search submission listeners.
    public void bind() {
        activity.findViewById(R.id.profile_button)
                .setOnClickListener(v -> host.showScreen(Screen.PROFILE, true));
        activity.findViewById(R.id.buildings_button)
                .setOnClickListener(v -> buildingScreen.openBuildings(""));
        activity.findViewById(R.id.browse_maps)
                .setOnClickListener(v -> buildingScreen.openBuildings(""));
        TextInputEditText input = activity.findViewById(R.id.home_search);
        //activity.findViewById(R.id.home_search_go)
        //        .setOnClickListener(v -> buildingScreen.openBuildings(InputUtils.value(input)));
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE) {
                buildingScreen.openBuildings(InputUtils.value(input));
                return true;
            }
            return false;
        });
    }
}
