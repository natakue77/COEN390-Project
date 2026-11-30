
package com.example.coen390project;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.json.JSONArray;
import org.json.JSONObject;

public class WorkoutHistoryStorage {

    private static final String PREFS_NAME = "WorkoutHistory";
    private static final String HISTORY_KEY = "sessions";

    private static String getUserHistoryKey() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            return HISTORY_KEY + "_guest";
        }

        return HISTORY_KEY + "_" + user.getUid();
    }

    public static boolean saveWorkout(
            Context context,
            String exercise,
            int reps
    ) {
        try {
            if (context == null ||
                    exercise == null ||
                    exercise.trim().isEmpty() ||
                    reps < 0) {
                return false;
            }

            SharedPreferences preferences =
                    context.getSharedPreferences(
                            PREFS_NAME,
                            Context.MODE_PRIVATE
                    );

            String key = getUserHistoryKey();

            String existingData =
                    preferences.getString(key, "[]");

            JSONArray sessions =
                    new JSONArray(existingData);

            JSONObject workout = new JSONObject();

            workout.put("exercise", exercise.trim());
            workout.put("reps", reps);
            workout.put("date", System.currentTimeMillis());

            sessions.put(workout);

            return preferences.edit()
                    .putString(key, sessions.toString())
                    .commit();

        } catch (Exception e) {
            android.util.Log.e(
                    "WorkoutHistoryStorage",
                    "Failed to save workout locally",
                    e
            );

            return false;
        }
    }

    public static JSONArray getHistory(Context context) {

        try {
            if (context == null) {
                return new JSONArray();
            }

            SharedPreferences preferences =
                    context.getSharedPreferences(
                            PREFS_NAME,
                            Context.MODE_PRIVATE
                    );

            String key = getUserHistoryKey();

            String existingData =
                    preferences.getString(key, "[]");

            return new JSONArray(existingData);

        } catch (Exception e) {
            android.util.Log.e(
                    "WorkoutHistoryStorage",
                    "Failed to load workout history",
                    e
            );

            return new JSONArray();
        }
    }

    public static void clearHistory(Context context) {

        if (context == null) {
            return;
        }

        SharedPreferences preferences =
                context.getSharedPreferences(
                        PREFS_NAME,
                        Context.MODE_PRIVATE
                );

        preferences.edit()
                .remove(getUserHistoryKey())
                .apply();
    }
}
