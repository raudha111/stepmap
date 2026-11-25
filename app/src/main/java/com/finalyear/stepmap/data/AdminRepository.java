
package com.finalyear.stepmap.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.utils.PasswordUtils;

public class AdminRepository {

    private final DatabaseHelper databaseHelper;

    public AdminRepository(DatabaseHelper databaseHelper) {
        this.databaseHelper = databaseHelper;
    }

    // Authenticate admin and associate with pedestrian profile
    public String authenticateAndAssociate(
            String username,
            String password,
            String pedestrianId
    ) {
        if (username == null || password == null || pedestrianId == null
                || username.trim().isEmpty()
                || password.isEmpty()
                || pedestrianId.trim().isEmpty()) {
            return null;
        }

        SQLiteDatabase db = databaseHelper.getWritableDatabase();

        String adminId;
        String storedHash;
        String associatedPedId;

        // Retrieve admin account
        try (Cursor cursor = db.query(
                "TB_ADMIN",
                new String[]{"ADMIN_ID", "ADMIN_PASSWORD", "PED_ID"},
                "ADMIN_USERNAME = ?",
                new String[]{username.trim()},
                null,
                null,
                null
        )) {
            if (!cursor.moveToFirst()) {
                return null;
            }

            adminId = cursor.getString(
                    cursor.getColumnIndexOrThrow("ADMIN_ID")
            );

            storedHash = cursor.getString(
                    cursor.getColumnIndexOrThrow("ADMIN_PASSWORD")
            );

            associatedPedId = cursor.getString(
                    cursor.getColumnIndexOrThrow("PED_ID")
            );
        }

        // Verify password
        if (!PasswordUtils.verifyPassword(password, storedHash)) {
            return null;
        }

        // Check or create profile association
        db.beginTransaction();

        try {
            if (associatedPedId == null) {

                ContentValues values = new ContentValues();
                values.put("PED_ID", pedestrianId);

                int updated = db.update(
                        "TB_ADMIN",
                        values,
                        "ADMIN_ID = ? AND PED_ID IS NULL",
                        new String[]{adminId}
                );

                if (updated != 1) {
                    return null;
                }

            } else if (!associatedPedId.equals(pedestrianId)) {
                return null;
            }

            db.setTransactionSuccessful();
            return adminId;

        } finally {
            db.endTransaction();
        }
    }
}
