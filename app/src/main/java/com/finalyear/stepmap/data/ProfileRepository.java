package com.finalyear.stepmap.data;

//This handles the shared preferences

import android.content.Context;
import android.content.SharedPreferences;

public final class ProfileRepository {
    public static final String PREFS = "stepmap_profile";
    public static final String KEY_PROFILE_COMPLETE = "profile_setup_complete";
    private final SharedPreferences preferences;

    public ProfileRepository(Context context) {
        preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public SharedPreferences preferences() { return preferences; }
    public boolean isProfileComplete() { return preferences.getBoolean(KEY_PROFILE_COMPLETE, false); }
    public boolean isDarkModeEnabled() { return preferences.getBoolean("dark_mode", false); }
}
