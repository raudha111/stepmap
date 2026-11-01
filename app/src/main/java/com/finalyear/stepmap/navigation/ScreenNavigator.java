package com.finalyear.stepmap.navigation;

import android.os.Bundle;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Holds the single-activity screen identity and its back stack. */
public final class ScreenNavigator {
    private static final String KEY_SCREEN = "screen";
    private static final String KEY_BACK_STACK = "back_stack";
    private final ArrayDeque<Screen> backStack = new ArrayDeque<>();
    private Screen currentScreen = Screen.HOME;

    public Screen getCurrentScreen() { return currentScreen; }
    public boolean hasBackStack() { return !backStack.isEmpty(); }
    public Screen pop() { return backStack.isEmpty() ? null : backStack.pop(); }

    public void display(Screen screen, boolean addToBackStack) {
        if (addToBackStack && currentScreen != screen) backStack.push(currentScreen);
        currentScreen = screen;
    }

    public void clearBackStack() { backStack.clear(); }

    public void saveState(Bundle outState) {
        outState.putString(KEY_SCREEN, currentScreen.name());
        ArrayList<String> stack = new ArrayList<>();
        for (Screen screen : backStack) stack.add(screen.name());
        outState.putStringArrayList(KEY_BACK_STACK, stack);
    }

    public void restoreState(Bundle state) {
        try { currentScreen = Screen.valueOf(state.getString(KEY_SCREEN, Screen.HOME.name())); }
        catch (IllegalArgumentException ignored) { currentScreen = Screen.HOME; }
        backStack.clear();
        List<String> savedBackStack = state.getStringArrayList(KEY_BACK_STACK);
        if (savedBackStack != null) {
            for (int i = savedBackStack.size() - 1; i >= 0; i--) {
                try { backStack.push(Screen.valueOf(savedBackStack.get(i))); }
                catch (IllegalArgumentException ignored) { /* Skip stale screen state. */ }
            }
        }
    }
}
