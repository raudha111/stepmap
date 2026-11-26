package com.finalyear.stepmap.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.Pedestrian;
import com.finalyear.stepmap.pdr.PDRMovement;
import com.finalyear.stepmap.utils.ValidationUtils;

import java.util.UUID;

/** Reads and writes the single local pedestrian profile. */
public final class ProfileRepository {

    // =====================================
    // CLASS CONSTANTS
    // =====================================

    public static final String PREFS = "stepmap_profile";
    private static final String TAG = "ProfileRepository";
    private static final String STRIDE_TAG = "PDR_STRIDE";
    private static final String TABLE = "TB_PEDESTRIAN";
    private static final String PREF_STEP_LENGTH_METRES = "step_length_metres";
    private static final String PREF_STEP_LENGTH_PED_ID = "step_length_ped_id";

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

    // Saves the estimated step length for the specified persisted profile.
    public void saveStepLengthMetres(String pedestrianId, double stepLengthMetres) {
        if (pedestrianId == null || pedestrianId.trim().isEmpty()) {
            Log.e(STRIDE_TAG, "Cannot save stride without a profile ID");
            throw new IllegalArgumentException("A profile ID is required to save stride");
        }
        if (!Double.isFinite(stepLengthMetres) || stepLengthMetres <= 0.0) {
            Log.e(STRIDE_TAG, "Cannot save invalid stride: " + stepLengthMetres);
            throw new IllegalArgumentException("Step length must be finite and positive");
        }

        boolean saved = preferences.edit()
                .putString(PREF_STEP_LENGTH_METRES, Double.toString(stepLengthMetres))
                .putString(PREF_STEP_LENGTH_PED_ID, pedestrianId)
                .commit();
        if (!saved) {
            Log.e(STRIDE_TAG, "SharedPreferences could not save the estimated stride");
            throw new IllegalStateException("Estimated stride could not be persisted");
        }
        Log.d(STRIDE_TAG, "Stored stepLengthMetres=" + stepLengthMetres);
    }

    // Returns the stored stride for the supplied current profile without querying SQLite.
    public double getStepLengthMetres(String pedestrianId) {
        if (pedestrianId == null || pedestrianId.trim().isEmpty()) {
            Log.e(STRIDE_TAG, "Cannot retrieve stride without a current profile ID");
            throw new IllegalStateException("A current profile ID is required to retrieve stride");
        }

        String storedProfileId = preferences.getString(PREF_STEP_LENGTH_PED_ID, null);
        if (!pedestrianId.equals(storedProfileId)) {
            Log.e(STRIDE_TAG, "Stored stride is missing or belongs to another profile");
            throw new IllegalStateException("No stride is stored for the current profile");
        }

        String storedStepLength = preferences.getString(PREF_STEP_LENGTH_METRES, null);
        if (storedStepLength == null) {
            Log.e(STRIDE_TAG, "Stored stride preference is missing");
            throw new IllegalStateException("No stride is stored for the current profile");
        }

        final double stepLengthMetres;
        try {
            stepLengthMetres = Double.parseDouble(storedStepLength);
        } catch (NumberFormatException error) {
            Log.e(STRIDE_TAG, "Stored stride preference is not a number", error);
            throw new IllegalStateException("Stored stride preference is invalid", error);
        }
        if (!Double.isFinite(stepLengthMetres) || stepLengthMetres <= 0.0) {
            Log.e(STRIDE_TAG, "Stored stride preference is invalid: " + storedStepLength);
            throw new IllegalStateException("Stored stride must be finite and positive");
        }

        Log.d(STRIDE_TAG, "Retrieved stepLengthMetres=" + stepLengthMetres);
        return stepLengthMetres;
    }

    // Creates the first profile or updates the existing sole profile.
    public boolean saveSetupProfile(String name, String gender, String age, String height) {
        if (!validProfile(name, gender, age, height)) {
            Log.e(STRIDE_TAG, "Profile setup data is invalid; stride was not updated");
            return false;
        }

        final double stepLengthMetres;
        try {
            stepLengthMetres = PDRMovement.estimateStepLengthMetres(
                    Double.parseDouble(height)
            );
        } catch (RuntimeException error) {
            Log.e(STRIDE_TAG, "Unable to estimate stride from setup profile height", error);
            return false;
        }

        SQLiteDatabase db;
        String pedestrianId;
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
                    pedestrianId = created.getPedId();
                    ContentValues values = profileValues(created);
                    values.put("PED_ID", created.getPedId());
                    db.insertOrThrow(TABLE, null, values);
                } else {
                    pedestrianId = existing.getPedId();
                    if (db.update(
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
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
            saveStepLengthMetres(pedestrianId, stepLengthMetres);
            return true;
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
            Log.e(STRIDE_TAG, "Profile update data is invalid; stride was not updated");
            return false;
        }
        final double stepLengthMetres;
        try {
            stepLengthMetres = PDRMovement.estimateStepLengthMetres(
                    Double.parseDouble(height)
            );
            SQLiteDatabase db = getDatabase().getWritableDatabase();
            ContentValues values = profileValues(pedestrian(
                    pedestrianId,
                    name,
                    gender,
                    age,
                    height
            ));
            boolean updated = db.update(
                    TABLE,
                    values,
                    "PED_ID = ?",
                    new String[]{pedestrianId}
            ) == 1;
            if (!updated) {
                return false;
            }
            saveStepLengthMetres(pedestrianId, stepLengthMetres);
            return true;
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to update profile", error);
            return false;
        }
    }

    // Deletes only the local pedestrian row.
    public boolean deleteProfile() {
        String deletedPedestrianId;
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
                deletedPedestrianId = existing.getPedId();
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (RuntimeException error) {
            Log.e(TAG, "Unable to delete profile", error);
            return false;
        }
        invalidateStepLength(deletedPedestrianId);
        return true;
    }

    // Saves the dark-mode setting without changing profile data.
    public void setDarkModeEnabled(boolean enabled) {
        preferences.edit().putBoolean("dark_mode", enabled).apply();
    }

    // Returns whether live PDR tracking is enabled.
    public boolean isLivePdrTrackingEnabled() {
        return preferences.getBoolean("live_pdr_tracking", false);
    }
    // Saves the live PDR tracking preference.
    public void setLivePdrTrackingEnabled(boolean enabled) {
        preferences.edit()
                .putBoolean("live_pdr_tracking", enabled)
                .apply();
    }

    // =====================================
    // PRIVATE HELPERS
    // =====================================

    // Removes the stride associated with a profile after that profile is deleted.
    private void invalidateStepLength(String pedestrianId) {
        boolean removed = preferences.edit()
                .remove(PREF_STEP_LENGTH_METRES)
                .remove(PREF_STEP_LENGTH_PED_ID)
                .commit();
        if (!removed) {
            Log.e(STRIDE_TAG, "Could not clear stride after deleting profile " + pedestrianId);
            return;
        }
        Log.d(STRIDE_TAG, "Cleared stride after deleting profile " + pedestrianId);
    }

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
