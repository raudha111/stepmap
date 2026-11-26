package com.finalyear.stepmap.screens;

import com.finalyear.stepmap.navigation.Screen;

/** Navigation callbacks shared by the screen controllers and MainActivity. */
public interface ScreenHost {

    // Requests display of the selected screen.
    void showScreen(Screen screen, boolean addToBackStack);

    // Requests return to the previous screen.
    void navigateBack();

    // Requests a change to live PDR tracking.
    void setLivePdrTrackingEnabled(boolean enabled);
}
