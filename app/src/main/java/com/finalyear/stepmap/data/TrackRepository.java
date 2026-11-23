package com.finalyear.stepmap.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.finalyear.stepmap.database.DatabaseHelper;
import com.finalyear.stepmap.model.Track;

import java.util.Locale;

public class TrackRepository {

    // =====================================
    // Fields
    // =====================================

    private final DatabaseHelper databaseHelper;

    // =====================================
    // Constructor
    // =====================================

    public TrackRepository(Context context) {
        databaseHelper = new DatabaseHelper(context);
    }

    // =====================================
    // Generate Track ID
    // =====================================

    private String generateTrackId(SQLiteDatabase db) {

        Cursor cursor = db.rawQuery(
                "SELECT TRACK_ID FROM TB_TRACK " +
                        "WHERE TRACK_ID LIKE 'TRACK_%' " +
                        "ORDER BY CAST(SUBSTR(TRACK_ID, 7) AS INTEGER) DESC " +
                        "LIMIT 1",
                null
        );

        int nextNumber = 1;

        try {
            if (cursor.moveToFirst()) {
                String lastTrackId = cursor.getString(0);

                String numberPart = lastTrackId.substring(6);
                nextNumber = Integer.parseInt(numberPart) + 1;
            }
        } finally {
            cursor.close();
        }

        return String.format(Locale.US, "TRACK_%03d", nextNumber);
    }

    // =====================================
    // Insert Track
    // =====================================

    public String insertTrack(Track track) {

        if (track == null) {
            return null;
        }

        SQLiteDatabase db = databaseHelper.getWritableDatabase();

        String trackId = generateTrackId(db);

        ContentValues values = new ContentValues();

        values.put("TRACK_ID", trackId);
        values.put("TRACK_START_TIMESTAMP", track.getTrackStartTimestamp());
        values.put("TRACK_END_TIMESTAMP", track.getTrackEndTimestamp());
        values.put("TRACK_TIMESTAMP", track.getTrackTimestamp());

        values.put("FK_PED_ID", track.getPedId());
        values.put("FK_TRACK_ROOM_ID", track.getTrackRoomId());
        values.put("FK_CURR_FLOOR_ID", track.getCurrFloorId());
        values.put("FK_START_NODE_ID", track.getStartNodeId());

        long result = db.insert("TB_TRACK", null, values);

        return result != -1 ? trackId : null;
    }

    // =====================================
    // Close Database
    // =====================================

    public void close() {
        databaseHelper.close();
    }
}