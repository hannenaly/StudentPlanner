package com.example.studentplanner;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Source;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Stores the local data in Cloud Firestore (users/{uid}) and brings it back. */
public class CloudSync {

    public interface Callback {
        void onDone(boolean success, String error);
    }

    private static final String[] TABLES = {
            "Subjects", "Tasks", "Exams", "GPA", "StudyStats"
    };

    /** True only after this user's data was restored on this phone. */
    public static boolean isReady(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && user.getUid().equals(
                syncPrefs(context).getString("synced_uid", ""));
    }

    /** Saves a copy of the local data online. */
    public static void upload(Context context, Callback callback) {
        if (!isReady(context)) {
            return;
        }

        Map<String, Object> data = new HashMap<>();
        SQLiteDatabase db = new DatabaseHelper(context).getReadableDatabase();

        for (String table : TABLES) {
            data.put(table, readTable(db, table));
        }

        data.put("planner", new HashMap<String, Object>(plannerPrefs(context).getAll()));
        data.put("updatedAt", System.currentTimeMillis());

        userDocument().set(data)
                .addOnSuccessListener(unused -> {
                    if (callback != null) callback.onDone(true, null);
                })
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onDone(false, e.getMessage());
                });
    }

    /** Called once after login: online data wins, a new account keeps the local data. */
    public static void restore(Context context, Callback callback) {
        // Source.SERVER: fail when offline instead of treating the account as empty.
        userDocument().get(Source.SERVER)
                .addOnSuccessListener(document -> {
                    try {
                        boolean exists = document.exists();

                        if (exists) {
                            replaceLocalData(context, document.getData());
                        }

                        syncPrefs(context).edit()
                                .putString("synced_uid",
                                        FirebaseAuth.getInstance().getCurrentUser().getUid())
                                .apply();

                        if (!exists) {
                            upload(context, null);
                        }

                        callback.onDone(true, null);

                    } catch (Exception e) {
                        callback.onDone(false, e.getMessage());
                    }
                })
                .addOnFailureListener(e -> callback.onDone(false, e.getMessage()));
    }

    /** Removes this user's data from the phone and signs out. */
    public static void signOut(Context context) {
        SQLiteDatabase db = new DatabaseHelper(context).getWritableDatabase();

        for (String table : TABLES) {
            db.delete(table, null, null);
        }

        plannerPrefs(context).edit().clear().apply();
        context.getSharedPreferences("SubjectFiles", Context.MODE_PRIVATE)
                .edit().clear().apply();
        syncPrefs(context).edit().clear().apply();

        FirebaseAuth.getInstance().signOut();
    }

    private static DocumentReference userDocument() {
        String uid = FirebaseAuth.getInstance().getCurrentUser().getUid();
        return FirebaseFirestore.getInstance().collection("users").document(uid);
    }

    private static SharedPreferences syncPrefs(Context context) {
        return context.getSharedPreferences("CloudSync", Context.MODE_PRIVATE);
    }

    private static SharedPreferences plannerPrefs(Context context) {
        return context.getSharedPreferences("SmartPlanner", Context.MODE_PRIVATE);
    }

    private static List<Map<String, Object>> readTable(SQLiteDatabase db, String table) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Cursor cursor = db.query(table, null, null, null, null, null, null);

        while (cursor.moveToNext()) {
            Map<String, Object> row = new HashMap<>();

            for (int i = 0; i < cursor.getColumnCount(); i++) {
                String column = cursor.getColumnName(i);

                switch (cursor.getType(i)) {
                    case Cursor.FIELD_TYPE_INTEGER:
                        row.put(column, cursor.getLong(i));
                        break;
                    case Cursor.FIELD_TYPE_FLOAT:
                        row.put(column, cursor.getDouble(i));
                        break;
                    case Cursor.FIELD_TYPE_NULL:
                        row.put(column, null);
                        break;
                    default:
                        row.put(column, cursor.getString(i));
                }
            }

            rows.add(row);
        }

        cursor.close();
        return rows;
    }

    private static void replaceLocalData(Context context, Map<String, Object> data) {
        SQLiteDatabase db = new DatabaseHelper(context).getWritableDatabase();
        db.beginTransaction();

        try {
            for (String table : TABLES) {
                db.delete(table, null, null);

                Object rows = data.get(table);
                if (!(rows instanceof List)) continue;

                for (Object row : (List<?>) rows) {
                    ContentValues values = new ContentValues();

                    for (Map.Entry<?, ?> entry : ((Map<?, ?>) row).entrySet()) {
                        String column = (String) entry.getKey();
                        Object value = entry.getValue();

                        if (value instanceof Long) values.put(column, (Long) value);
                        else if (value instanceof Double) values.put(column, (Double) value);
                        else if (value == null) values.putNull(column);
                        else values.put(column, value.toString());
                    }

                    db.insertOrThrow(table, null, values);
                }
            }

            db.setTransactionSuccessful();

        } finally {
            db.endTransaction();
        }

        SharedPreferences.Editor editor = plannerPrefs(context).edit().clear();
        Object planner = data.get("planner");

        if (planner instanceof Map) {
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) planner).entrySet()) {
                String key = (String) entry.getKey();
                Object value = entry.getValue();

                if (value instanceof Long) editor.putInt(key, ((Long) value).intValue());
                else if (value instanceof Boolean) editor.putBoolean(key, (Boolean) value);
                else if (value instanceof String) editor.putString(key, (String) value);
            }
        }

        editor.apply();
    }
}
