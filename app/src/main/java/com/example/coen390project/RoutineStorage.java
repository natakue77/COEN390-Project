
package com.example.coen390project;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RoutineStorage {

    private static final String TAG = "RoutineStorage";

    // Previous local storage. Used to migrate existing routines.
    private static final String OLD_PREF_NAME =
            "WorkoutRoutinePreferences";

    private static final String KEY_SESSIONS =
            "scheduledSessions";

    // Local cache for each signed-in user.
    private static final String CACHE_PREF_PREFIX =
            "WorkoutRoutineCache_";

    private static final String MIGRATION_PREFIX =
            "routinesMigrated_";

    private static DatabaseReference routinesRef;
    private static ValueEventListener routinesListener;

    private static String currentUid = "";
    private static Context appContext;

    private static boolean initialized = false;

    // =================================================
    // INITIALIZATION
    // =================================================

    private static synchronized void initialize(Context context) {

        appContext = context.getApplicationContext();

        FirebaseUser user =
                FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            currentUid = "";
            routinesRef = null;
            initialized = false;
            return;
        }

        String uid = user.getUid();

        // Already connected to this user's routines.
        if (initialized && uid.equals(currentUid)) {
            return;
        }

        // Detach the previous user's listener if necessary.
        if (routinesRef != null && routinesListener != null) {
            routinesRef.removeEventListener(routinesListener);
        }

        currentUid = uid;

        routinesRef = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(uid)
                .child("routines");

        initialized = true;

        startFirebaseListener();
    }

    // =================================================
    // FIREBASE LISTENER
    // =================================================

    private static void startFirebaseListener() {

        routinesListener = new ValueEventListener() {

            @Override
            public void onDataChange(DataSnapshot snapshot) {

                if (snapshot.exists()) {

                    JSONArray sessions = new JSONArray();

                    for (DataSnapshot child : snapshot.getChildren()) {

                        JSONObject session = new JSONObject();

                        try {
                            String id = child.child("id")
                                    .getValue(String.class);

                            String date = child.child("date")
                                    .getValue(String.class);

                            String time = child.child("time")
                                    .getValue(String.class);

                            Boolean repeatWeekly = child
                                    .child("repeatWeekly")
                                    .getValue(Boolean.class);

                            session.put(
                                    "id",
                                    id == null ? child.getKey() : id
                            );

                            session.put("date", date == null ? "" : date);
                            session.put("time", time == null ? "" : time);

                            session.put(
                                    "repeatWeekly",
                                    repeatWeekly != null && repeatWeekly
                            );

                            JSONArray exercises = new JSONArray();

                            for (DataSnapshot exercise
                                    : child.child("exercises").getChildren()) {

                                String exerciseName =
                                        exercise.getValue(String.class);

                                if (exerciseName != null) {
                                    exercises.put(exerciseName);
                                }
                            }

                            session.put("exercises", exercises);

                            sessions.put(session);

                        } catch (Exception e) {
                            Log.e(TAG,
                                    "Could not read routine",
                                    e
                            );
                        }
                    }

                    saveToLocalCache(sessions);

                    markMigrationComplete();

                } else {

                    // Firebase is empty. Check whether old local
                    // routines need to be migrated.
                    migrateOldLocalRoutines();
                }
            }

            @Override
            public void onCancelled(DatabaseError error) {
                Log.e(TAG,
                        "Could not load routines: "
                                + error.getMessage()
                );
            }
        };

        routinesRef.addValueEventListener(routinesListener);
    }

    // =================================================
    // LOCAL CACHE
    // =================================================

    private static SharedPreferences getCachePreferences() {

        return appContext.getSharedPreferences(
                CACHE_PREF_PREFIX + currentUid,
                Context.MODE_PRIVATE
        );
    }

    private static JSONArray getAllSessions(Context context) {

        initialize(context);

        // If there is no signed-in user, use the previous local storage.
        if (currentUid.isEmpty()) {
            return getOldLocalSessions(context);
        }

        String saved = getCachePreferences().getString(
                KEY_SESSIONS,
                null
        );

        if (saved == null) {
            return getOldLocalSessions(context);
        }

        try {
            return new JSONArray(saved);
        } catch (Exception e) {
            Log.e(TAG, "Could not read routine cache", e);
            return new JSONArray();
        }
    }

    private static JSONArray getOldLocalSessions(Context context) {

        SharedPreferences preferences =
                context.getSharedPreferences(
                        OLD_PREF_NAME,
                        Context.MODE_PRIVATE
                );

        String saved = preferences.getString(KEY_SESSIONS, "[]");

        try {
            return new JSONArray(saved);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static void saveToLocalCache(JSONArray sessions) {

        if (currentUid.isEmpty() || appContext == null) {
            return;
        }

        getCachePreferences().edit()
                .putString(KEY_SESSIONS, sessions.toString())
                .apply();
    }

    // =================================================
    // MIGRATE OLD LOCAL ROUTINES TO FIREBASE
    // =================================================

    private static void migrateOldLocalRoutines() {

        if (currentUid.isEmpty() || routinesRef == null) {
            return;
        }

        SharedPreferences migrationPreferences =
                appContext.getSharedPreferences(
                        "RoutineMigration",
                        Context.MODE_PRIVATE
                );

        String migrationKey = MIGRATION_PREFIX + currentUid;

        if (migrationPreferences.getBoolean(migrationKey, false)) {
            saveToLocalCache(new JSONArray());
            return;
        }

        JSONArray oldSessions = getOldLocalSessions(appContext);

        if (oldSessions.length() == 0) {

            saveToLocalCache(new JSONArray());

            migrationPreferences.edit()
                    .putBoolean(migrationKey, true)
                    .apply();

            return;
        }

        Map<String, Object> updates = new HashMap<>();

        for (int i = 0; i < oldSessions.length(); i++) {

            JSONObject session = oldSessions.optJSONObject(i);

            if (session == null) continue;

            String id = session.optString("id", "");

            if (id.isEmpty()) {
                id = UUID.randomUUID().toString();
            }

            updates.put(id, convertSessionToFirebase(session, id));
        }

        routinesRef.updateChildren(updates)
                .addOnSuccessListener(unused -> {

                    migrationPreferences.edit()
                            .putBoolean(migrationKey, true)
                            .apply();

                    Log.d(TAG, "Old routines migrated to Firebase.");

                })
                .addOnFailureListener(error ->

                        Log.e(TAG,
                                "Routine migration failed",
                                error
                        )
                );
    }

    private static void markMigrationComplete() {

        if (appContext == null || currentUid.isEmpty()) {
            return;
        }

        appContext.getSharedPreferences(
                        "RoutineMigration",
                        Context.MODE_PRIVATE
                ).edit()
                .putBoolean(
                        MIGRATION_PREFIX + currentUid,
                        true
                )
                .apply();
    }

    // =================================================
    // CONVERT ROUTINE TO FIREBASE FORMAT
    // =================================================

    private static Map<String, Object> convertSessionToFirebase(
            JSONObject session,
            String id) {

        Map<String, Object> data = new HashMap<>();

        data.put("id", id);
        data.put("date", session.optString("date", ""));
        data.put("time", session.optString("time", ""));
        data.put(
                "repeatWeekly",
                session.optBoolean("repeatWeekly", false)
        );

        JSONArray jsonExercises =
                session.optJSONArray("exercises");

        ArrayList<String> exercises = new ArrayList<>();

        if (jsonExercises != null) {

            for (int i = 0; i < jsonExercises.length(); i++) {

                String name = jsonExercises.optString(i, "");

                if (!name.trim().isEmpty()) {
                    exercises.add(name);
                }
            }
        }

        data.put("exercises", exercises);

        return data;
    }

    // =================================================
    // ADD SESSION
    // =================================================

    public static void addSession(
            Context context,
            String date,
            String time,
            JSONArray exercises,
            boolean repeatWeekly) {

        initialize(context);

        try {

            String id = UUID.randomUUID().toString();

            JSONObject session = new JSONObject();

            session.put("id", id);
            session.put("date", date);
            session.put("time", time);
            session.put("exercises", exercises);
            session.put("repeatWeekly", repeatWeekly);

            // Update the local cache immediately.
            JSONArray sessions = getAllSessions(context);
            sessions.put(session);

            if (!currentUid.isEmpty()) {
                saveToLocalCache(sessions);

                // Save under users/{uid}/routines/{id}.
                Map<String, Object> firebaseData =
                        convertSessionToFirebase(session, id);

                routinesRef.child(id)
                        .setValue(firebaseData)
                        .addOnFailureListener(error ->
                                Log.e(TAG,
                                        "Could not save routine",
                                        error
                                )
                        );

            } else {

                context.getSharedPreferences(
                                OLD_PREF_NAME,
                                Context.MODE_PRIVATE
                        ).edit()
                        .putString(KEY_SESSIONS, sessions.toString())
                        .apply();
            }

        } catch (Exception e) {
            Log.e(TAG, "Could not add routine", e);
        }
    }

    // =================================================
    // GET SESSIONS FOR A DATE
    // =================================================

    public static JSONArray getSessionsForDate(
            Context context,
            String selectedDate) {

        JSONArray allSessions = getAllSessions(context);

        JSONArray matchingSessions = new JSONArray();

        for (int i = 0; i < allSessions.length(); i++) {

            JSONObject session = allSessions.optJSONObject(i);

            if (session == null) {
                continue;
            }

            String savedDate = session.optString("date", "");

            boolean repeatWeekly =
                    session.optBoolean("repeatWeekly", false);

            if (savedDate.equals(selectedDate)) {

                matchingSessions.put(session);

            } else if (repeatWeekly
                    && isSameWeeklyDay(savedDate, selectedDate)) {

                matchingSessions.put(session);
            }
        }

        return matchingSessions;
    }

    // =================================================
    // WEEKLY REPEAT CHECK
    // =================================================

    private static boolean isSameWeeklyDay(
            String savedDate,
            String selectedDate) {

        try {

            java.text.SimpleDateFormat format =
                    new java.text.SimpleDateFormat(
                            "yyyy-MM-dd",
                            java.util.Locale.US
                    );

            format.setLenient(false);

            java.util.Date startDate = format.parse(savedDate);
            java.util.Date currentDate = format.parse(selectedDate);

            if (startDate == null
                    || currentDate == null
                    || currentDate.before(startDate)) {

                return false;
            }

            java.util.Calendar start =
                    java.util.Calendar.getInstance();

            java.util.Calendar current =
                    java.util.Calendar.getInstance();

            start.setTime(startDate);
            current.setTime(currentDate);

            return start.get(
                    java.util.Calendar.DAY_OF_WEEK
            ) == current.get(
                    java.util.Calendar.DAY_OF_WEEK
            );

        } catch (Exception e) {
            return false;
        }
    }

    // =================================================
    // REMOVE SESSION
    // =================================================

    public static void removeSession(
            Context context,
            String sessionId) {

        initialize(context);

        JSONArray allSessions = getAllSessions(context);

        JSONArray updatedSessions = new JSONArray();

        for (int i = 0; i < allSessions.length(); i++) {

            JSONObject session = allSessions.optJSONObject(i);

            if (session != null
                    && !session.optString("id").equals(sessionId)) {

                updatedSessions.put(session);
            }
        }

        if (!currentUid.isEmpty()) {

            saveToLocalCache(updatedSessions);

            // Remove from Firebase.
            routinesRef.child(sessionId)
                    .removeValue()
                    .addOnFailureListener(error ->
                            Log.e(TAG,
                                    "Could not remove routine",
                                    error
                            )
                    );

        } else {

            context.getSharedPreferences(
                            OLD_PREF_NAME,
                            Context.MODE_PRIVATE
                    ).edit()
                    .putString(KEY_SESSIONS, updatedSessions.toString())
                    .apply();
        }
    }
}
