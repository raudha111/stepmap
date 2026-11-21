package com.finalyear.stepmap.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.utils.ValidationUtils;

import java.util.UUID;

/** Reads and writes the single local pedestrian profile. */
public final class ProfileRepository {

    // =====================================
    // CLASS CONSTANTS
    // =====================================

    public static final String PREFS = "stepmap_profile";
    private static final String TAG = "ProfileRepository";
    private static final String TABLE = "TB_PEDESTRIAN";

    // =====================================
    // FIELDS
    // =====================================

    private final SharedPreferences preferences;
    private DatabaseHelper databaseHelper;

    // =====================================
    // CONSTRUCTORS
    // =====================================

    // Creates the repository and removes obsolete profile preference values.
    public ProfileRepository(Context context) {
        preferences = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        removeLegacyProfilePreferences();
    }

    // =====================================
    // PUBLIC METHODS
    // =====================================

    // Attaches the database helper used for profile operations.
    public void setDatabaseHelper(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    // Checks profile presence without selecting a profile row.
    public boolean hasProfile() {
        SQLiteDatabase db = getDatabase().getReadableDatabase();
        try (Cursor cursor = db.query(
                TABLE,
                new String[]{"PED_ID"},
                null,
                null,
                null,
                null,
                null,
                "1"
        )) {
            return cursor.moveToFirst();
        }
    }

    // Returns the sole local profile, null when empty, and fails if duplicate rows exist.
    public Pedestrian getLocalProfile() {
        SQLiteDatabase db = getDatabase().getReadableDatabase();
        return readLocalProfile(db);
    }

    // Returns the saved dark-mode setting.
    public boolean isDarkModeEnabled() {
        return preferences.getBoolean("dark_mode", false);
    }

    // Creates the first profile or updates the existing sole profile.
    public boolean saveSetupProfile(String name, String gender, String age, String height) {
        if (!validProfile(name, gender, age, height)) {
            return false;
        }

        SQLiteDatabase db;
        try {
            db = getDatabase().getWritableDatabase();
            db.beginTransaction();
            try {
                Pedestrian existing = readLocalProfile(db);
                if (existing == null) {
                    Pedestrian created = pedestrian(
                            UUID.randomUUID().toString(),
                            name,
                            gender,
                            age,
                            height
                    );
                    ContentValues values = profileValues(created);
                    values.put("PED_ID", created.getPedId());
                    db.insertOrThrow(TABLE, null, values);
                } else if (db.update(
                        TABLE,
                        profileValues(pedestrian(
                                existing.getPedId(),
                                name,
                                gender,
                                age,
                                height
                        )),
                        "PED_ID = ?",
                        new String[]{existing.getPedId()}
                ) != 1) {
                    return false;
                }
                db.setTransactionSuccessful();
                return true;
            } finally {
                db.endTransaction();
            }
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to save setup profile", error);
            return false;
        }
    }

    // Updates the supplied profile ID without inserting a row.
    public boolean updateProfile(String pedestrianId, String name, String gender,
                                 String age, String height) {
        if (pedestrianId == null || pedestrianId.trim().isEmpty()
                || !validProfile(name, gender, age, height)) {
            return false;
        }
        try {
            SQLiteDatabase db = getDatabase().getWritableDatabase();
            ContentValues values = profileValues(pedestrian(
                    pedestrianId,
                    name,
                    gender,
                    age,
                    height
            ));
            return db.update(
                    TABLE,
                    values,
                    "PED_ID = ?",
                    new String[]{pedestrianId}
            ) == 1;
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to update profile", error);
            return false;
        }
    }

    // Deletes only the local pedestrian row.
    public boolean deleteProfile() {
        try {
            SQLiteDatabase db = getDatabase().getWritableDatabase();
            db.beginTransaction();
            try {
                Pedestrian existing = readLocalProfile(db);
                if (existing == null
                        || db.delete(
                                TABLE,
                                "PED_ID = ?",
                                new String[]{existing.getPedId()}
                        ) != 1) {
                    return false;
                }
                db.setTransactionSuccessful();
                return true;
            } finally {
                db.endTransaction();
            }
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to delete profile", error);
            return false;
        }
    }

    // Saves the dark-mode setting without changing profile data.
    public void setDarkModeEnabled(boolean enabled) {
        preferences.edit().putBoolean("dark_mode", enabled).apply();
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Reads the only local profile row and rejects duplicate profile records.
    private Pedestrian readLocalProfile(SQLiteDatabase db) {
        try (Cursor cursor = db.query(
                TABLE,
                new String[]{
                        "PED_ID",
                        "PED_NAME",
                        "PED_AGE",
                        "PED_HEIGHT_CM",
                        "PED_GENDER"
                },
                null,
                null,
                null,
                null,
                null
        )) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            Pedestrian profile = new Pedestrian(
                    cursor.getString(0),
                    cursor.getString(1),
                    cursor.isNull(2) ? 0 : cursor.getInt(2),
                    cursor.isNull(3) ? 0d : cursor.getDouble(3),
                    cursor.getString(4),
                    null
            );
            if (cursor.moveToNext()) {
                throw new IllegalStateException(
                        "TB_PEDESTRIAN contains more than one local profile");
            }
            return profile;
        }
    }

    // Creates a profile model from validated form values.
    private Pedestrian pedestrian(String id, String name, String gender,
                                  String age, String height) {
        return new Pedestrian(
                id,
                name.trim(),
                Integer.parseInt(age),
                Double.parseDouble(height),
                gender,
                null
        );
    }

    // Maps profile fields to their database columns.
    private ContentValues profileValues(Pedestrian pedestrian) {
        ContentValues values = new ContentValues();
        values.put("PED_NAME", pedestrian.getPedName());
        values.put("PED_AGE", pedestrian.getPedAge());
        values.put("PED_HEIGHT_CM", pedestrian.getPedHeightCm());
        values.put("PED_GENDER", pedestrian.getPedGender());
        return values;
    }

    // Validates the required profile fields before database writes.
    private boolean validProfile(String name, String gender, String age, String height) {
        return name != null && !name.trim().isEmpty()
                && ("Male".equals(gender) || "Female".equals(gender) || "Other".equals(gender))
                && ValidationUtils.validAge(age) && ValidationUtils.validHeight(height);
    }

    // Returns the configured database helper or reports missing initialization.
    private DatabaseHelper getDatabase() {
        if (databaseHelper == null) {
            throw new IllegalStateException("DatabaseHelper has not been set");
        }
        return databaseHelper;
    }

    // Removes profile fields left by the previous preference-based storage flow.
    private void removeLegacyProfilePreferences() {
        String[] obsoleteKeys = {
                "profile_setup_complete", "first_name", "gender", "age", "height"
        };
        SharedPreferences.Editor editor = preferences.edit();
        boolean changed = false;
        for (String key : obsoleteKeys) {
            if (preferences.contains(key)) {
                editor.remove(key);
                changed = true;
            }
        }
        if (changed) {
            editor.apply();
        }
    }
}
