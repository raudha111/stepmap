package com.finalyear.stepmap.screens;

import com.finalyear.stepmap.navigation.Screen;

/** Navigation callbacks shared by the screen controllers and MainActivity. */
public interface ScreenHost {
    void showScreen(Screen screen, boolean addToBackStack);
    void navigateBack();
}
