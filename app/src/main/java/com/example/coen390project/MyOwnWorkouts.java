
package com.example.coen390project;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class MyOwnWorkouts extends AppCompatActivity {

    private static final int REQUEST_EXERCISES = 301;

    private static final int BACKGROUND = Color.rgb(17, 18, 20);
    private static final int CARD = Color.rgb(41, 45, 53);
    private static final int WHITE = Color.WHITE;
    private static final int MUTED = Color.rgb(143, 149, 161);

    private static final String PREFS_NAME = "CustomWorkoutPreferences";
    private static final String PREFS_KEY = "customWorkoutLists";

    private LinearLayout mainLayout;
    private LinearLayout workoutContainer;

    private DatabaseReference workoutsReference;
    private String userId;

    private boolean routineSelectionMode = false;

    private String pendingWorkoutName = "";
    private final ArrayList<String> pendingExercises = new ArrayList<>();

    private JSONArray cachedWorkouts = new JSONArray();

    private final String[] categories = {
            "Abdomen",
            "Back",
            "Chest",
            "Shoulders",
            "Legs",
            "Forearms",
            "Biceps",
            "Triceps"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        routineSelectionMode =
                getIntent().getBooleanExtra("ROUTINE_SELECTION_MODE", false);

        userId = FirebaseAuth.getInstance().getUid();

        if (userId == null) {
            Toast.makeText(this, "Please log in first.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        workoutsReference = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(userId)
                .child("customWorkouts");

        buildScreen();
        loadWorkoutsFromFirebase();
    }

    // ---------------------------------------------------------
    // SCREEN AND TOOLBAR
    // ---------------------------------------------------------

    private void buildScreen() {

        // ROOT LAYOUT
        mainLayout = new LinearLayout(this);
        mainLayout.setOrientation(LinearLayout.VERTICAL);
        mainLayout.setBackgroundColor(BACKGROUND);

        // TOOLBAR
        Toolbar toolbar = new Toolbar(this);
        toolbar.setBackgroundColor(BACKGROUND);
        toolbar.setTitleTextColor(WHITE);

        toolbar.setLayoutParams(
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(56)
                )
        );

        mainLayout.addView(toolbar);

        // -----------------------------------------------------
        // SCROLLABLE PAGE CONTENT
        // -----------------------------------------------------

        ScrollView pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(true);

        mainLayout.addView(
                pageScroll,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), dp(20));

        pageScroll.addView(content);

        // CREATE WORKOUT CARD
        LinearLayout createCard = new LinearLayout(this);
        createCard.setOrientation(LinearLayout.VERTICAL);
        createCard.setGravity(Gravity.CENTER_VERTICAL);
        createCard.setPadding(dp(18), dp(17), dp(18), dp(17));
        createCard.setBackground(makeBackground(CARD, 16));

        content.addView(
                createCard,
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                )
        );

        LinearLayout createRow = new LinearLayout(this);
        createRow.setOrientation(LinearLayout.HORIZONTAL);
        createRow.setGravity(Gravity.CENTER_VERTICAL);

        createCard.addView(createRow);

        TextView plus = new TextView(this);
        plus.setText("+");
        plus.setTextColor(WHITE);
        plus.setTextSize(30);
        plus.setTypeface(null, Typeface.BOLD);
        plus.setGravity(Gravity.CENTER);

        createRow.addView(
                plus,
                new LinearLayout.LayoutParams(dp(42), dp(42))
        );

        LinearLayout createText = new LinearLayout(this);
        createText.setOrientation(LinearLayout.VERTICAL);
        createText.setPadding(dp(12), 0, 0, 0);

        createRow.addView(createText);

        TextView createTitle = new TextView(this);
        createTitle.setText("Create a workout");
        createTitle.setTextColor(WHITE);
        createTitle.setTextSize(17);
        createTitle.setTypeface(null, Typeface.BOLD);

        createText.addView(createTitle);

        TextView createSubtitle = new TextView(this);
        createSubtitle.setText("Build your own exercise list");
        createSubtitle.setTextColor(MUTED);
        createSubtitle.setTextSize(13);
        createSubtitle.setPadding(0, dp(4), 0, 0);

        createText.addView(createSubtitle);

        createCard.setOnClickListener(v -> showCreateWorkoutDialog());

        // SAVED WORKOUTS HEADING
        TextView savedTitle = new TextView(this);
        savedTitle.setText("My Workouts");
        savedTitle.setTextColor(WHITE);
        savedTitle.setTextSize(19);
        savedTitle.setTypeface(null, Typeface.BOLD);
        savedTitle.setPadding(0, dp(25), 0, dp(12));

        content.addView(savedTitle);

        workoutContainer = new LinearLayout(this);
        workoutContainer.setOrientation(LinearLayout.VERTICAL);

        content.addView(workoutContainer);

        // SET CONTENT VIEW
        setContentView(mainLayout);

        // SET UP TOOLBAR
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeButtonEnabled(true);
            getSupportActionBar().setTitle("");
        }

        toolbar.setNavigationIcon(
                androidx.appcompat.R.drawable.abc_ic_ab_back_material
        );

        toolbar.setNavigationOnClickListener(v -> finish());

        toolbar.setTitle("My Own Workouts");

        // -----------------------------------------------------
        // MOVE THE ENTIRE SCREEN BELOW THE PHONE STATUS BAR
        // -----------------------------------------------------

        ViewCompat.setOnApplyWindowInsetsListener(
                mainLayout,
                (view, windowInsets) -> {

                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.statusBars()
                                    | WindowInsetsCompat.Type.displayCutout()
                    );

                    // Move the entire layout down.
                    view.setPadding(
                            0,
                            insets.top,
                            0,
                            0
                    );

                    return windowInsets;
                }
        );

        ViewCompat.requestApplyInsets(mainLayout);
    }

    // ---------------------------------------------------------
    // CREATE WORKOUT
    // ---------------------------------------------------------

    private void showCreateWorkoutDialog() {

        EditText nameInput = new EditText(this);
        nameInput.setHint("Workout name");
        nameInput.setSingleLine(true);
        nameInput.setTextColor(WHITE);
        nameInput.setHintTextColor(MUTED);
        nameInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        nameInput.setBackground(makeBackground(BACKGROUND, 10));

        LinearLayout dialogContent = new LinearLayout(this);
        dialogContent.setOrientation(LinearLayout.VERTICAL);
        dialogContent.setPadding(dp(20), dp(8), dp(20), dp(8));
        dialogContent.addView(nameInput);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Name your workout")
                .setView(dialogContent)
                .setPositiveButton("Continue", null)
                .setNegativeButton("Cancel", null)
                .create();

        showDarkDialog(dialog);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String name =
                            nameInput.getText().toString().trim();

                    if (name.isEmpty()) {
                        nameInput.setError("Enter a workout name");
                        return;
                    }

                    pendingWorkoutName = name;
                    pendingExercises.clear();

                    dialog.dismiss();
                    showCategoryPicker();
                });
    }

    // ---------------------------------------------------------
    // CATEGORY PICKER
    // ---------------------------------------------------------

    private void showCategoryPicker() {

        ArrayAdapter<String> adapter =
                new ArrayAdapter<String>(
                        this,
                        android.R.layout.simple_list_item_1,
                        categories) {

                    @NonNull
                    @Override
                    public View getView(
                            int position,
                            View convertView,
                            @NonNull ViewGroup parent) {

                        TextView row = (TextView) super.getView(
                                position, convertView, parent);

                        row.setTextColor(WHITE);
                        row.setTextSize(16);
                        row.setPadding(
                                dp(20), dp(13), dp(20), dp(13));
                        row.setBackgroundColor(CARD);

                        return row;
                    }
                };

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Choose an exercise category")
                .setAdapter(adapter, (d, which) -> {
                    openExerciseCategory(categories[which]);
                })
                .setNegativeButton("Cancel", null)
                .create();

        showDarkDialog(dialog);
    }

    private void openExerciseCategory(String category) {

        Intent intent = new Intent(
                MyOwnWorkouts.this,
                ExerciseListActivity.class
        );

        intent.putExtra("CATEGORY", category);
        intent.putExtra("ROUTINE_SELECTION_MODE", true);
        intent.putExtra("PROGRESS_SELECTION_MODE", false);

        // Preserve selections from previous categories.
        intent.putStringArrayListExtra(
                "SELECTED_EXERCISES",
                new ArrayList<>(pendingExercises)
        );

        startActivityForResult(intent, REQUEST_EXERCISES);
    }

    // ---------------------------------------------------------
    // RECEIVE SELECTED EXERCISES
    // ---------------------------------------------------------

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != REQUEST_EXERCISES ||
                resultCode != RESULT_OK ||
                data == null) {
            return;
        }

        ArrayList<String> selected =
                data.getStringArrayListExtra("SELECTED_EXERCISES");

        if (selected == null || selected.isEmpty()) {
            String single =
                    data.getStringExtra("SELECTED_EXERCISE");

            if (single != null && !single.trim().isEmpty()) {
                selected = new ArrayList<>();
                selected.add(single);
            }
        }

        if (selected != null) {
            for (String exercise : selected) {
                if (exercise != null &&
                        !exercise.trim().isEmpty() &&
                        !pendingExercises.contains(exercise)) {
                    pendingExercises.add(exercise);
                }
            }
        }

        if (pendingExercises.isEmpty()) {
            Toast.makeText(this,
                    "No exercises selected.",
                    Toast.LENGTH_SHORT).show();

            showCategoryPicker();
            return;
        }

        showExercisesAddedDialog();
    }

    // ---------------------------------------------------------
    // ADD MORE / SAVE / CANCEL POPUP
    // ---------------------------------------------------------

    private void showExercisesAddedDialog() {

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Exercises added")
                .setMessage(
                        pendingExercises.size() +
                                " exercise(s) selected.\n\n" +
                                "Would you like to add exercises from another category?")
                .setPositiveButton("Add More", null)
                .setNegativeButton("Save Workout", null)
                .setNeutralButton("Cancel", null)
                .create();

        showDarkDialog(dialog);

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    showCategoryPicker();
                });

        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    savePendingWorkout();
                });

        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                .setOnClickListener(v -> {
                    dialog.dismiss();
                    pendingExercises.clear();
                    pendingWorkoutName = "";
                });
    }

    // ---------------------------------------------------------
    // SAVE WORKOUT TO FIREBASE
    // ---------------------------------------------------------

    private void savePendingWorkout() {

        if (pendingExercises.isEmpty()) {
            Toast.makeText(this,
                    "Add at least one exercise.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String key = workoutsReference.push().getKey();

        if (key == null) {
            Toast.makeText(this,
                    "Could not create workout.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> workout = new HashMap<>();
        workout.put("name", pendingWorkoutName);
        workout.put("exercises", new ArrayList<>(pendingExercises));

        workoutsReference.child(key).setValue(workout)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(this,
                            "Workout saved!",
                            Toast.LENGTH_SHORT).show();

                    pendingExercises.clear();
                    pendingWorkoutName = "";

                    loadWorkoutsFromFirebase();
                })
                .addOnFailureListener(error -> {

                    Toast.makeText(this,
                            "Could not save workout: " +
                                    error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // ---------------------------------------------------------
    // LOAD WORKOUTS
    // ---------------------------------------------------------

    private void loadWorkoutsFromFirebase() {

        workoutsReference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(
                            @NonNull DataSnapshot snapshot) {

                        cachedWorkouts = new JSONArray();

                        for (DataSnapshot child :
                                snapshot.getChildren()) {

                            String name = child.child("name")
                                    .getValue(String.class);

                            if (name == null) {
                                continue;
                            }

                            JSONArray exercises = new JSONArray();

                            for (DataSnapshot exercise :
                                    child.child("exercises").getChildren()) {

                                String exerciseName =
                                        exercise.getValue(String.class);

                                if (exerciseName != null) {
                                    exercises.put(exerciseName);
                                }
                            }

                            JSONObject workout = new JSONObject();

                            try {
                                workout.put("name", name);
                                workout.put("exercises", exercises);
                                workout.put("firebaseKey", child.getKey());

                                cachedWorkouts.put(workout);

                            } catch (JSONException e) {
                                e.printStackTrace();
                            }
                        }

                        saveLocalCache();
                        displayWorkouts();
                    }

                    @Override
                    public void onCancelled(
                            @NonNull DatabaseError error) {

                        Toast.makeText(MyOwnWorkouts.this,
                                "Could not load workouts: " +
                                        error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void saveLocalCache() {

        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(PREFS_KEY, cachedWorkouts.toString())
                .apply();
    }

    // ---------------------------------------------------------
    // DISPLAY SAVED WORKOUTS
    // ---------------------------------------------------------

    private void displayWorkouts() {

        workoutContainer.removeAllViews();

        if (cachedWorkouts.length() == 0) {

            TextView empty = new TextView(this);
            empty.setText("You haven't created any workouts yet.");
            empty.setTextColor(MUTED);
            empty.setTextSize(14);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(25), 0, dp(25));

            workoutContainer.addView(empty);
            return;
        }

        for (int i = 0; i < cachedWorkouts.length(); i++) {

            JSONObject workout =
                    cachedWorkouts.optJSONObject(i);

            if (workout == null) {
                continue;
            }

            addWorkoutCard(
                    workout.optString("name", "My Workout"),
                    workout.optJSONArray("exercises"),
                    workout.optString("firebaseKey", ""));
        }
    }

    private void addWorkoutCard(
            String name,
            JSONArray exercises,
            String firebaseKey) {

        // MAIN CARD
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(makeBackground(CARD, 16));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);

        params.bottomMargin = dp(13);
        workoutContainer.addView(card, params);

        // TOP ROW
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(topRow);

        // WORKOUT NAME
        TextView workoutName = new TextView(this);
        workoutName.setText(name);
        workoutName.setTextColor(WHITE);
        workoutName.setTextSize(17);
        workoutName.setTypeface(null, Typeface.BOLD);

        topRow.addView(workoutName,
                new LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1));

        // TOP RIGHT BUTTONS
        LinearLayout rightButtons = new LinearLayout(this);
        rightButtons.setOrientation(LinearLayout.HORIZONTAL);
        rightButtons.setGravity(Gravity.CENTER_VERTICAL);
        topRow.addView(rightButtons);

        // INFO BUTTON
        TextView info = new TextView(this);
        info.setText("ⓘ");
        info.setTextColor(WHITE);
        info.setTextSize(22);
        info.setGravity(Gravity.CENTER);
        info.setPadding(dp(8), 0, dp(8), 0);

        rightButtons.addView(info);

        info.setOnClickListener(v ->
                showWorkoutDetails(name, exercises));

        // RED DELETE BUTTON
        TextView deleteButton = new TextView(this);
        deleteButton.setText("✕");
        deleteButton.setTextColor(Color.RED);
        deleteButton.setTextSize(21);
        deleteButton.setTypeface(null, Typeface.BOLD);
        deleteButton.setGravity(Gravity.CENTER);
        deleteButton.setPadding(dp(8), 0, dp(4), 0);

        rightButtons.addView(deleteButton);

        deleteButton.setOnClickListener(v ->
                showDeleteDialog(name, firebaseKey));

        // EXERCISE COUNT
        int count = exercises == null ? 0 : exercises.length();

        TextView exerciseCount = new TextView(this);
        exerciseCount.setText(count + " exercises");
        exerciseCount.setTextColor(MUTED);
        exerciseCount.setTextSize(13);
        exerciseCount.setPadding(0, dp(7), 0, dp(10));

        card.addView(exerciseCount);

        // EXERCISE PREVIEW
        TextView preview = new TextView(this);
        preview.setTextColor(MUTED);
        preview.setTextSize(14);

        StringBuilder previewText = new StringBuilder();

        if (exercises != null) {

            int limit = Math.min(3, exercises.length());

            for (int i = 0; i < limit; i++) {

                if (i > 0) {
                    previewText.append("\n");
                }

                previewText.append("• ")
                        .append(exercises.optString(i));
            }

            if (exercises.length() > 3) {
                previewText.append("\n• ...");
            }
        }

        preview.setText(previewText.toString());
        card.addView(preview);

        // START WORKOUT BUTTON
        Button startButton = new Button(this);
        startButton.setText("Start Workout");
        startButton.setTextColor(WHITE);
        startButton.setTextSize(14);
        startButton.setAllCaps(false);
        startButton.setTypeface(null, Typeface.BOLD);
        startButton.setBackground(makeBackground(CARD, 12));

        LinearLayout.LayoutParams startParams =
                new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(46));

        startParams.topMargin = dp(14);
        card.addView(startButton, startParams);

        // GO TO HOME AND PASS SELECTED WORKOUT
        startButton.setOnClickListener(v -> {

            Intent intent = new Intent(
                    MyOwnWorkouts.this,
                    MainActivity.class
            );

            intent.putExtra("START_CUSTOM_WORKOUT", true);
            intent.putExtra("CUSTOM_WORKOUT_NAME", name);

            ArrayList<String> selectedExercises = new ArrayList<>();

            if (exercises != null) {
                for (int i = 0; i < exercises.length(); i++) {
                    selectedExercises.add(exercises.optString(i));
                }
            }

            intent.putStringArrayListExtra(
                    "CUSTOM_WORKOUT_EXERCISES",
                    selectedExercises
            );

            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        });

        // CARD CLICK
        card.setOnClickListener(v -> {

            if (routineSelectionMode) {
                returnSelectedWorkout(exercises);
            } else {
                showWorkoutDetails(name, exercises);
            }
        });

        // LONG PRESS TO DELETE
        card.setOnLongClickListener(v -> {
            showDeleteDialog(name, firebaseKey);
            return true;
        });
    }

    // ---------------------------------------------------------
    // WORKOUT DETAILS
    // ---------------------------------------------------------

    private void showWorkoutDetails(
            String name,
            JSONArray exercises) {

        StringBuilder details = new StringBuilder();

        if (exercises != null) {
            for (int i = 0; i < exercises.length(); i++) {
                details.append("• ")
                        .append(exercises.optString(i))
                        .append("\n\n");
            }
        }

        if (details.length() == 0) {
            details.append("No exercises added.");
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(name)
                .setMessage(details.toString())
                .setPositiveButton("Close", null)
                .create();

        showDarkDialog(dialog);
    }

    // ---------------------------------------------------------
    // DELETE WORKOUT
    // ---------------------------------------------------------

    private void showDeleteDialog(
            String name,
            String firebaseKey) {

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Delete Workout")
                .setMessage("Are you sure you want to delete \"" +
                        name + "\"?")
                .setPositiveButton("Delete", (d, which) ->
                        deleteWorkout(firebaseKey))
                .setNegativeButton("Cancel", null)
                .create();

        showDarkDialog(dialog);
    }

    private void deleteWorkout(String firebaseKey) {

        if (firebaseKey == null || firebaseKey.isEmpty()) {
            Toast.makeText(this,
                    "Could not identify this workout.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        workoutsReference.child(firebaseKey).removeValue()
                .addOnSuccessListener(unused -> {

                    Toast.makeText(this,
                            "Workout deleted.",
                            Toast.LENGTH_SHORT).show();

                    loadWorkoutsFromFirebase();
                })
                .addOnFailureListener(error -> {

                    Toast.makeText(this,
                            "Could not delete workout: " +
                                    error.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    // ---------------------------------------------------------
    // RETURN SELECTED WORKOUT TO MY ROUTINE
    // ---------------------------------------------------------

    private void returnSelectedWorkout(JSONArray exercises) {

        ArrayList<String> selected = new ArrayList<>();

        if (exercises != null) {
            for (int i = 0; i < exercises.length(); i++) {
                selected.add(exercises.optString(i));
            }
        }

        Intent result = new Intent();
        result.putStringArrayListExtra(
                "SELECTED_EXERCISES", selected);

        setResult(RESULT_OK, result);
        finish();
    }

    // ---------------------------------------------------------
    // DARK POPUPS
    // ---------------------------------------------------------

    private void showDarkDialog(AlertDialog dialog) {

        dialog.setOnShowListener(d -> {

            if (dialog.getWindow() != null) {
                dialog.getWindow().setBackgroundDrawable(
                        makeBackground(CARD, 18));
            }

            int titleId = getResources().getIdentifier(
                    "alertTitle", "id", "android");

            TextView title = dialog.findViewById(titleId);

            if (title != null) {
                title.setTextColor(WHITE);
            }

            TextView message =
                    dialog.findViewById(android.R.id.message);

            if (message != null) {
                message.setTextColor(WHITE);
            }

            Button positive =
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE);

            Button negative =
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE);

            Button neutral =
                    dialog.getButton(AlertDialog.BUTTON_NEUTRAL);

            if (positive != null) {
                positive.setTextColor(WHITE);
            }

            if (negative != null) {
                negative.setTextColor(WHITE);
            }

            if (neutral != null) {
                neutral.setTextColor(WHITE);
            }

            if (dialog.getListView() != null) {
                dialog.getListView().setBackgroundColor(CARD);
                dialog.getListView().setDivider(
                        new ColorDrawable(MUTED));
                dialog.getListView().setDividerHeight(dp(1));
            }
        });

        dialog.show();
    }

    // ---------------------------------------------------------
    // HELPERS
    // ---------------------------------------------------------

    private GradientDrawable makeBackground(
            int color,
            int radius) {

        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));

        return drawable;
    }

    private int dp(float value) {
        return (int) (value *
                getResources().getDisplayMetrics().density + 0.5f);
    }
}
