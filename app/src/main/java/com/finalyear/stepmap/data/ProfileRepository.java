package com.finalyear.stepmap.data;

//This handles the shared preferences

import android.content.Context;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.state.AppState;

import java.util.UUID;

public final class ProfileRepository {
    public static final String PREFS = "stepmap_profile";
    private final SharedPreferences preferences;
    private DatabaseHelper databaseHelper;

    public ProfileRepository(Context context) {
        preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void setDatabaseHelper(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    public boolean isProfileComplete() { return getLocalPedestrian() != null; }
    public boolean isDarkModeEnabled() { return preferences.getBoolean("dark_mode", false); }

    public String getFirstName() {
        Pedestrian pedestrian = getLocalPedestrian();
        return pedestrian == null ? preferences.getString("first_name", "") : pedestrian.pedName;
    }
    public String getGender() {
        Pedestrian pedestrian = getLocalPedestrian();
        return pedestrian == null ? preferences.getString("gender", "") : pedestrian.pedGender;
    }
    public String getAge() {
        Pedestrian pedestrian = getLocalPedestrian();
        return pedestrian == null ? preferences.getString("age", "")
                : String.valueOf(pedestrian.pedAge);
    }
    public String getHeight() {
        Pedestrian pedestrian = getLocalPedestrian();
        return pedestrian == null ? preferences.getString("height", "")
                : String.valueOf(pedestrian.pedHeightCm);
    }
    public String getGenderForSummary() {
        String gender = getGender();
        return gender.isEmpty() ? "Not provided" : gender;
    }
    public String getAgeForSummary() {
        String age = getAge();
        return age.isEmpty() ? "Not provided" : age;
    }
    public String getHeightForSummary() {
        String height = getHeight();
        return height.isEmpty() ? "Not provided" : height;
    }

    public void loadSetupDraft(AppState state) {
        state.setSetupName(getFirstName());
        state.setSetupGender(getGender());
        state.setSetupAge(getAge());
        state.setSetupHeight(getHeight());
    }

    public void saveSetupProfile(AppState state) {
        persistPedestrian(state.getSetupName(), state.getSetupGender(),
                state.getSetupAge(), state.getSetupHeight());
        preferences.edit()
                .putString("first_name", state.getSetupName())
                .putString("gender", state.getSetupGender())
                .putString("age", state.getSetupAge())
                .putString("height", state.getSetupHeight())
                .apply();
    }

    public void saveProfile(String name, String gender, String age, String height) {
        persistPedestrian(name, gender, age, height);
        preferences.edit().putString("first_name", name).putString("gender", gender)
                .putString("age", age).putString("height", height).apply();
    }

    private Pedestrian getLocalPedestrian() {
        if (databaseHelper == null) return null;
        SQLiteDatabase db = databaseHelper.getReadableDatabase();
        try (Cursor cursor = db.query("TB_PEDESTRIAN",
                new String[]{"PED_ID", "PED_NAME", "PED_AGE", "PED_HEIGHT_CM", "PED_GENDER"},
                null, null, null, null, "rowid", "1")) {
            if (!cursor.moveToFirst()) return null;
            return new Pedestrian(cursor.getString(0), cursor.getString(1),
                    cursor.isNull(2) ? 0 : cursor.getInt(2),
                    cursor.isNull(3) ? 0 : cursor.getDouble(3),
                    cursor.getString(4), null);
        }
    }

    private void persistPedestrian(String name, String gender, String age, String height) {
        if (databaseHelper == null) {
            throw new IllegalStateException("DatabaseHelper must be set before saving a profile");
        }
        int parsedAge = Integer.parseInt(age);
        double parsedHeight = Double.parseDouble(height);
        Pedestrian existing = getLocalPedestrian();
        Pedestrian pedestrian = new Pedestrian(
                existing == null ? UUID.randomUUID().toString() : existing.pedId,
                name, parsedAge, parsedHeight, gender, null);

        ContentValues values = new ContentValues();
        values.put("PED_ID", pedestrian.pedId);
        values.put("PED_NAME", pedestrian.pedName);
        values.put("PED_AGE", pedestrian.pedAge);
        values.put("PED_HEIGHT_CM", pedestrian.pedHeightCm);
        values.put("PED_GENDER", pedestrian.pedGender);

        SQLiteDatabase db = databaseHelper.getWritableDatabase();
        if (existing == null) {
            db.insertOrThrow("TB_PEDESTRIAN", null, values);
        } else {
            db.update("TB_PEDESTRIAN", values, "PED_ID = ?",
                    new String[]{pedestrian.pedId});
        }
    }

    public void setDarkModeEnabled(boolean enabled) {
        preferences.edit().putBoolean("dark_mode", enabled).apply();
    }
}
