package com.finalyear.stepmap.screens;

import android.app.Activity;
import android.widget.TextView;
import com.finalyear.stepmap.MapPreviewView;
import com.finalyear.stepmap.R;
import com.finalyear.stepmap.dialogs.DialogManager;
import com.finalyear.stepmap.state.AppState;

public final class NavigationScreen {
    private final Activity activity;
    private final AppState state;
    private final DialogManager dialogs;
    private final ScreenHost host;

    public NavigationScreen(Activity activity, AppState state, DialogManager dialogs, ScreenHost host) {
        this.activity = activity;
        this.state = state;
        this.dialogs = dialogs;
        this.host = host;
    }

    public void bind() {
        ((MapPreviewView) activity.findViewById(R.id.navigation_map)).setMessage("Route unavailable\nNo verified route data");
        String destination = state.getSelectedDestination();
        ((TextView) activity.findViewById(R.id.navigation_destination)).setText(
                destination.isEmpty() ? "Destination not selected" : destination);
        activity.findViewById(R.id.navigation_back).setOnClickListener(v -> host.navigateBack());
        activity.findViewById(R.id.stop_navigation).setOnClickListener(v -> dialogs.showConfirmation(
                "Leave navigation preview?", "No navigation session is active. Return to the floor search?",
                "Return", host::navigateBack));
    }
}
