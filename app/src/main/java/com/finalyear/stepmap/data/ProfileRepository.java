package com.finalyear.stepmap.data;

//This handles the shared preferences

import android.content.Context;
import android.content.SharedPreferences;
import com.finalyear.stepmap.state.AppState;

public final class ProfileRepository {
    public static final String PREFS = "stepmap_profile";
    public static final String KEY_PROFILE_COMPLETE = "profile_setup_complete";
    private final SharedPreferences preferences;

    public ProfileRepository(Context context) {
        preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public boolean isProfileComplete() { return preferences.getBoolean(KEY_PROFILE_COMPLETE, false); }
    public boolean isDarkModeEnabled() { return preferences.getBoolean("dark_mode", false); }

    public String getFirstName() { return preferences.getString("first_name", ""); }
    public String getGender() { return preferences.getString("gender", ""); }
    public String getAge() { return preferences.getString("age", ""); }
    public String getHeight() { return preferences.getString("height", ""); }
    public String getGenderForSummary() { return preferences.getString("gender", "Not provided"); }
    public String getAgeForSummary() { return preferences.getString("age", "Not provided"); }
    public String getHeightForSummary() { return preferences.getString("height", "Not provided"); }

    public void loadSetupDraft(AppState state) {
        state.setSetupName(getFirstName());
        state.setSetupGender(getGender());
        state.setSetupAge(getAge());
        state.setSetupHeight(getHeight());
    }

    public void saveSetupProfile(AppState state) {
        preferences.edit()
                .putString("first_name", state.getSetupName())
                .putString("gender", state.getSetupGender())
                .putString("age", state.getSetupAge())
                .putString("height", state.getSetupHeight())
                .putBoolean(KEY_PROFILE_COMPLETE, true)
                .apply();
    }

    public void saveProfile(String name, String gender, String age, String height) {
        preferences.edit().putString("first_name", name).putString("gender", gender)
                .putString("age", age).putString("height", height).apply();
    }

    public void setDarkModeEnabled(boolean enabled) {
        preferences.edit().putBoolean("dark_mode", enabled).apply();
    }
}
