package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.view.inputmethod.EditorInfo;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.navigation.Screen;
import com.finalyear.stepmap.utils.InputUtils;
import com.google.android.material.textfield.TextInputEditText;

public final class HomeScreen {
    private final Activity activity;
    private final BuildingScreen buildingScreen;
    private final ScreenHost host;

    public HomeScreen(Activity activity, BuildingScreen buildingScreen, ScreenHost host) {
        this.activity = activity;
        this.buildingScreen = buildingScreen;
        this.host = host;
    }

    public void bind() {
        activity.findViewById(R.id.profile_button).setOnClickListener(v -> host.showScreen(Screen.PROFILE, true));
        activity.findViewById(R.id.buildings_button).setOnClickListener(v -> buildingScreen.openBuildings(""));
        activity.findViewById(R.id.browse_maps).setOnClickListener(v -> buildingScreen.openBuildings(""));
        TextInputEditText input = activity.findViewById(R.id.home_search);
        activity.findViewById(R.id.home_search_go).setOnClickListener(v -> buildingScreen.openBuildings(InputUtils.value(input)));
        input.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE) {
                buildingScreen.openBuildings(InputUtils.value(input));
                return true;
            }
            return false;
        });
    }
}
