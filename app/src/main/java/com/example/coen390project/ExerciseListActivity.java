
package com.example.coen390project;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.LinkedHashSet;

public class ExerciseListActivity extends AppCompatActivity {

    private DatabaseReference customExercisesRef;

    private final ArrayList<String> customExercisesFromDatabase =
            new ArrayList<>();

    private LinearLayout exerciseContainer;
    private TextView tvCategoryTitle;

    private Button btnAddSelected;
    private Button btnAddCustomWorkout;

    private boolean routineSelectionMode = false;
    private boolean progressSelectionMode = false;

    private String currentCategory = "Abdomen";

    private final ArrayList<CheckBox> exerciseCheckBoxes =
            new ArrayList<>();

    private final ArrayList<String> displayedExerciseNames =
            new ArrayList<>();

    private final ArrayList<String> selectedExercisesBefore =
            new ArrayList<>();

    private static final String PREF_NAME =
            "CustomWorkoutPreferences";

    private static final String KEY_CATEGORY_PREFIX =
            "custom_";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_exercise_list);

        Toolbar toolbar = findViewById(R.id.exerciseToolbar);

        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeButtonEnabled(true);
            getSupportActionBar().setTitle("");
        }

        // Make the back arrow explicitly visible.
        toolbar.setNavigationIcon(
                androidx.appcompat.R.drawable.abc_ic_ab_back_material
        );

        toolbar.setNavigationOnClickListener(v -> finish());

        ViewCompat.setOnApplyWindowInsetsListener(
                toolbar,
                (view, windowInsets) -> {

                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.statusBars()
                    );

                    view.setPadding(
                            view.getPaddingLeft(),
                            insets.top,
                            view.getPaddingRight(),
                            view.getPaddingBottom()
                    );

                    return windowInsets;
                }
        );

        routineSelectionMode = getIntent().getBooleanExtra(
                "ROUTINE_SELECTION_MODE", false);

        progressSelectionMode = getIntent().getBooleanExtra(
                "PROGRESS_SELECTION_MODE", false);

        currentCategory = getIntent().getStringExtra("CATEGORY");

        if (currentCategory == null) {
            currentCategory = "Abdomen";
        }

        ArrayList<String> previousSelection =
                getIntent().getStringArrayListExtra("SELECTED_EXERCISES");

        if (previousSelection != null) {
            selectedExercisesBefore.addAll(previousSelection);
        }

        exerciseContainer = findViewById(R.id.exerciseContainer);
        tvCategoryTitle = findViewById(R.id.tvCategoryTitle);

        btnAddSelected = findViewById(R.id.btnAddSelected);
        btnAddCustomWorkout = findViewById(R.id.btnAddCustomWorkout);

        tvCategoryTitle.setText(currentCategory + " Exercises");

        btnAddCustomWorkout.setOnClickListener(v ->
                showAddWorkoutDialog());

        if (routineSelectionMode || progressSelectionMode) {

            btnAddSelected.setVisibility(View.VISIBLE);

            if (progressSelectionMode) {
                btnAddSelected.setText("Update Selection");
            } else {
                btnAddSelected.setText("Add Selected Exercises");
            }

            btnAddSelected.setOnClickListener(v ->
                    returnSelectedExercises());

        } else {
            btnAddSelected.setVisibility(View.GONE);
        }

        String userId = FirebaseAuth.getInstance().getUid();

        if (userId != null) {
            customExercisesRef = FirebaseDatabase.getInstance()
                    .getReference("users")
                    .child(userId)
                    .child("customExercises")
                    .child(currentCategory);

            loadCustomExercisesFromDatabase();

        } else {
            Toast.makeText(
                    this,
                    "Please sign in to load your custom exercises.",
                    Toast.LENGTH_LONG
            ).show();

            displayExercises();
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {

        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void displayExercises() {

        exerciseContainer.removeAllViews();
        exerciseCheckBoxes.clear();
        displayedExerciseNames.clear();

        String[] exercises;

        switch (currentCategory.toLowerCase()) {

            case "arms":
                exercises = new String[]{
                        "Bicep Curls",
                        "Tricep Extensions",
                        "Hammer Curls",
                        "Shoulder Press",
                        "Lateral Raises"
                };
                break;

            case "shoulders":
                exercises = new String[]{
                        "Shoulder Press",
                        "Dumbbell Lateral Raises",
                        "Front Raises",
                        "Reverse Flyes",
                        "Arnold Press",
                        "Upright Rows",
                        "Face Pulls"
                };
                break;

            case "forearms":
            case "forearm":
                exercises = new String[]{
                        "Wrist Curls",
                        "Reverse Wrist Curls",
                        "Hammer Curls",
                        "Reverse Curls",
                        "Farmer's Carries",
                        "Dead Hangs",
                        "Wrist Roller"
                };
                break;

            case "biceps":
                exercises = new String[]{
                        "Standard Bicep Curls",
                        "Hammer Curls",
                        "Concentration Curls",
                        "Preacher Curls",
                        "Incline Dumbbell Curls",
                        "Cable Curls",
                        "EZ Bar Curls"
                };
                break;

            case "triceps":
                exercises = new String[]{
                        "Tricep Pushdowns",
                        "Overhead Tricep Extensions",
                        "Tricep Dips",
                        "Skull Crushers",
                        "Close-Grip Bench Press",
                        "Diamond Push-Ups",
                        "Dumbbell Kickbacks"
                };
                break;

            case "legs":
                exercises = new String[]{
                        "Squats",
                        "Lunges",
                        "Leg Press",
                        "Calf Raises",
                        "Glute Bridges",
                        "Romanian Deadlifts",
                        "Leg Extensions",
                        "Leg Curls"
                };
                break;

            case "chest":
                exercises = new String[]{
                        "Push-Ups",
                        "Bench Press",
                        "Incline Dumbbell Press",
                        "Chest Flyes",
                        "Cable Crossovers",
                        "Decline Bench Press",
                        "Dumbbell Pullovers"
                };
                break;

            case "back":
                exercises = new String[]{
                        "Pull-Ups",
                        "Lat Pulldowns",
                        "Bent-Over Rows",
                        "Seated Cable Rows",
                        "Deadlifts",
                        "Single-Arm Dumbbell Rows",
                        "Straight-Arm Pulldowns",
                        "T-Bar Rows"
                };
                break;

            case "abdomen":
            case "abs":
            default:
                exercises = new String[]{
                        "Crunches",
                        "Plank",
                        "Leg Raises",
                        "Russian Twists",
                        "Mountain Climbers",
                        "Bicycle Crunches",
                        "Reverse Crunches",
                        "Flutter Kicks"
                };
                break;
        }

        for (String exercise : exercises) {
            addExerciseCard(exercise, false);
        }

        for (String customExercise : customExercisesFromDatabase) {
            addExerciseCard(customExercise, true);
        }
    }
    private void loadCustomExercisesFromDatabase() {

        customExercisesRef.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        customExercisesFromDatabase.clear();

                        // Load exercises already saved in Firebase.
                        for (DataSnapshot child : snapshot.getChildren()) {

                            String name = child.getValue(String.class);

                            if (name != null && !name.trim().isEmpty()
                                    && !containsIgnoreCase(
                                    customExercisesFromDatabase, name)) {

                                customExercisesFromDatabase.add(name);
                            }
                        }

                        // Migrate exercises previously saved locally.
                        JSONArray oldLocalExercises = getCustomExercises();

                        Map<String, Object> migrationUpdates = new HashMap<>();

                        for (int i = 0; i < oldLocalExercises.length(); i++) {

                            String name = oldLocalExercises.optString(i, "").trim();

                            if (name.isEmpty()
                                    || containsIgnoreCase(
                                    customExercisesFromDatabase, name)) {
                                continue;
                            }

                            DatabaseReference newExercise = customExercisesRef.push();

                            migrationUpdates.put(newExercise.getKey(), name);
                            customExercisesFromDatabase.add(name);
                        }

                        if (migrationUpdates.isEmpty()) {
                            displayExercises();
                            return;
                        }

                        customExercisesRef.updateChildren(migrationUpdates)
                                .addOnSuccessListener(unused -> {

                                    // Remove the old local copy after successful migration.
                                    getSharedPreferences(PREF_NAME, MODE_PRIVATE)
                                            .edit()
                                            .remove(KEY_CATEGORY_PREFIX + currentCategory)
                                            .apply();

                                    displayExercises();
                                })
                                .addOnFailureListener(error -> {

                                    displayExercises();

                                    Toast.makeText(
                                            ExerciseListActivity.this,
                                            "Could not sync existing exercises: "
                                                    + error.getMessage(),
                                            Toast.LENGTH_LONG
                                    ).show();
                                });
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {

                        Toast.makeText(
                                ExerciseListActivity.this,
                                "Could not load exercises: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();

                        displayExercises();
                    }
                });
    }

    private void addExerciseCard(String exerciseName, boolean isCustom) {

        displayedExerciseNames.add(exerciseName);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(12), dp(10), dp(12));

        GradientDrawable cardBackground = new GradientDrawable();
        cardBackground.setColor(Color.rgb(32, 35, 42));
        cardBackground.setCornerRadius(dp(14));
        card.setBackground(cardBackground);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        cardParams.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(cardParams);
        card.setMinimumHeight(dp(82));

        LinearLayout iconBackground = new LinearLayout(this);
        iconBackground.setGravity(Gravity.CENTER);

        GradientDrawable iconShape = new GradientDrawable();
        iconShape.setColor(Color.rgb(57, 63, 75));
        iconShape.setCornerRadius(dp(12));
        iconBackground.setBackground(iconShape);

        LinearLayout.LayoutParams iconParams =
                new LinearLayout.LayoutParams(dp(48), dp(48));

        iconParams.setMargins(0, 0, dp(12), 0);
        iconBackground.setLayoutParams(iconParams);

        ImageView dumbbell = new ImageView(this);
        dumbbell.setImageResource(R.drawable.ic_dumbbell);
        dumbbell.setScaleType(ImageView.ScaleType.FIT_CENTER);

        iconBackground.addView(
                dumbbell,
                new LinearLayout.LayoutParams(dp(29), dp(29))
        );

        card.addView(iconBackground);

        LinearLayout textLayout = new LinearLayout(this);
        textLayout.setOrientation(LinearLayout.VERTICAL);
        textLayout.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout.LayoutParams textParams =
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                );

        textLayout.setLayoutParams(textParams);

        TextView exerciseNameText = new TextView(this);
        exerciseNameText.setText(exerciseName);
        exerciseNameText.setTextColor(Color.WHITE);
        exerciseNameText.setTextSize(15);
        exerciseNameText.setTypeface(null, Typeface.BOLD);

        TextView description = new TextView(this);
        description.setText(
                isCustom ? "Your custom exercise" :
                        currentCategory + " exercise"
        );
        description.setTextColor(Color.rgb(143, 149, 161));
        description.setTextSize(12);

        textLayout.addView(exerciseNameText);
        textLayout.addView(description);

        card.addView(textLayout);

        // Info button appears on category exercise cards.
        // My Own Workouts is a separate screen and is unaffected.
        if (!isCustom) {

            TextView infoButton = new TextView(this);
            infoButton.setText("ⓘ");
            infoButton.setTextColor(Color.rgb(190, 198, 215));
            infoButton.setTextSize(23);
            infoButton.setGravity(Gravity.CENTER);
            infoButton.setFocusable(true);
            infoButton.setContentDescription(
                    "Exercise guide for " + exerciseName
            );

            LinearLayout.LayoutParams infoParams =
                    new LinearLayout.LayoutParams(dp(42), dp(48));

            infoParams.setMargins(dp(2), 0, dp(2), 0);
            infoButton.setLayoutParams(infoParams);

            infoButton.setOnClickListener(v ->
                    ExerciseGuide.show(this, exerciseName));

            card.addView(infoButton);
        }

        if (routineSelectionMode || progressSelectionMode) {

            CheckBox checkBox = new CheckBox(this);

            checkBox.setButtonTintList(
                    ColorStateList.valueOf(Color.WHITE)
            );

            LinearLayout.LayoutParams checkParams =
                    new LinearLayout.LayoutParams(dp(40), dp(48));

            checkBox.setLayoutParams(checkParams);
            checkBox.setTag(exerciseName);

            if (progressSelectionMode) {
                checkBox.setChecked(
                        containsIgnoreCase(
                                selectedExercisesBefore,
                                exerciseName
                        )
                );
            }

            card.addView(checkBox);
            exerciseCheckBoxes.add(checkBox);

            card.setOnClickListener(v ->
                    checkBox.setChecked(!checkBox.isChecked()));

        } else if (!isCustom) {

            card.setOnClickListener(v -> {
                Intent intent = new Intent(
                        ExerciseListActivity.this,
                        WorkoutSessionActivity.class
                );

                intent.putExtra("EXERCISE_NAME", exerciseName);
                startActivity(intent);
            });

        } else if (isCustom) {

            Button removeButton = new Button(this);
            removeButton.setText("×");
            removeButton.setTextColor(Color.rgb(180, 185, 195));
            removeButton.setTextSize(22);
            removeButton.setAllCaps(false);

            removeButton.setBackgroundTintList(
                    ColorStateList.valueOf(Color.TRANSPARENT)
            );

            card.addView(
                    removeButton,
                    new LinearLayout.LayoutParams(dp(42), dp(48))
            );

            removeButton.setOnClickListener(v ->
                    confirmRemoveWorkout(exerciseName));
        }

        exerciseContainer.addView(card);
    }

    private boolean containsIgnoreCase(
            ArrayList<String> list,
            String value) {

        for (String item : list) {
            if (item != null && item.equalsIgnoreCase(value)) {
                return true;
            }
        }

        return false;
    }

    private void returnSelectedExercises() {

        ArrayList<String> selectedExercises = new ArrayList<>();

        if (progressSelectionMode) {

            LinkedHashSet<String> updatedSelection =
                    new LinkedHashSet<>(selectedExercisesBefore);

            for (String displayedName : displayedExerciseNames) {
                removeIgnoreCase(updatedSelection, displayedName);
            }

            for (CheckBox checkBox : exerciseCheckBoxes) {
                if (checkBox.isChecked()) {

                    String name = checkBox.getTag().toString();

                    if (!containsIgnoreCase(
                            new ArrayList<>(updatedSelection), name)) {
                        updatedSelection.add(name);
                    }
                }
            }

            selectedExercises.addAll(updatedSelection);

            Intent resultIntent = new Intent();
            resultIntent.putStringArrayListExtra(
                    "SELECTED_EXERCISES", selectedExercises
            );

            setResult(RESULT_OK, resultIntent);
            finish();
            return;
        }

        for (CheckBox checkBox : exerciseCheckBoxes) {
            if (checkBox.isChecked()) {
                selectedExercises.add(checkBox.getTag().toString());
            }
        }

        if (selectedExercises.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please select an exercise.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        Intent resultIntent = new Intent();
        resultIntent.putStringArrayListExtra(
                "SELECTED_EXERCISES", selectedExercises
        );

        setResult(RESULT_OK, resultIntent);
        finish();
    }

    private void removeIgnoreCase(
            LinkedHashSet<String> set,
            String value) {

        String matchingItem = null;

        for (String item : set) {
            if (item.equalsIgnoreCase(value)) {
                matchingItem = item;
                break;
            }
        }

        if (matchingItem != null) {
            set.remove(matchingItem);
        }
    }

    private JSONArray getCustomExercises() {

        SharedPreferences preferences =
                getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        String savedExercises = preferences.getString(
                KEY_CATEGORY_PREFIX + currentCategory,
                "[]"
        );

        try {
            return new JSONArray(savedExercises);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void saveCustomExercises(JSONArray exercises) {

        SharedPreferences preferences =
                getSharedPreferences(PREF_NAME, MODE_PRIVATE);

        preferences.edit()
                .putString(
                        KEY_CATEGORY_PREFIX + currentCategory,
                        exercises.toString()
                )
                .apply();
    }

    private void showAddWorkoutDialog() {

        EditText input = new EditText(this);
        input.setHint("Enter exercise name");
        input.setSingleLine(true);
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.rgb(143, 149, 161));

        int padding = dp(16);
        input.setPadding(padding, padding, padding, padding);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Add Your Own Workout")
                .setMessage("Enter the name of your custom exercise.")
                .setView(input)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Add", (dialogInterface, which) -> {

                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        Toast.makeText(
                                this,
                                "Please enter an exercise name.",
                                Toast.LENGTH_SHORT
                        ).show();
                        return;
                    }

                    saveCustomWorkout(name);
                })
                .create();

        dialog.setOnShowListener(d -> {

            if (dialog.getWindow() != null) {
                GradientDrawable background = new GradientDrawable();
                background.setColor(Color.rgb(41, 45, 53));
                background.setCornerRadius(dp(16));
                dialog.getWindow().setBackgroundDrawable(background);
            }

            TextView title = dialog.findViewById(
                    androidx.appcompat.R.id.alertTitle);

            if (title != null) title.setTextColor(Color.WHITE);

            TextView message = dialog.findViewById(android.R.id.message);
            if (message != null) {
                message.setTextColor(Color.rgb(143, 149, 161));
            }

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(Color.WHITE);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(Color.WHITE);
        });

        dialog.show();
    }

    private void saveCustomWorkout(String name) {

        if (customExercisesRef == null) {
            Toast.makeText(
                    this,
                    "Unable to connect to your account.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        if (containsIgnoreCase(customExercisesFromDatabase, name)) {
            Toast.makeText(
                    this,
                    "This exercise already exists.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        DatabaseReference newExerciseRef = customExercisesRef.push();

        newExerciseRef.setValue(name)
                .addOnSuccessListener(unused -> {

                    customExercisesFromDatabase.add(name);

                    displayExercises();

                    Toast.makeText(
                            this,
                            "Custom exercise saved to database!",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(error -> {

                    Toast.makeText(
                            this,
                            "Could not save exercise: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void confirmRemoveWorkout(String name) {

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Remove Exercise")
                .setMessage("Are you sure you want to remove " + name + "?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Remove", (dialogInterface, which) ->
                        removeCustomWorkout(name))
                .create();

        dialog.setOnShowListener(d -> {

            if (dialog.getWindow() != null) {
                GradientDrawable background = new GradientDrawable();
                background.setColor(Color.rgb(41, 45, 53));
                background.setCornerRadius(dp(16));
                dialog.getWindow().setBackgroundDrawable(background);
            }

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                    .setTextColor(Color.WHITE);

            dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                    .setTextColor(Color.WHITE);

            TextView title = dialog.findViewById(
                    androidx.appcompat.R.id.alertTitle);

            if (title != null) title.setTextColor(Color.WHITE);

            TextView message = dialog.findViewById(android.R.id.message);
            if (message != null) {
                message.setTextColor(Color.rgb(143, 149, 161));
            }
        });

        dialog.show();
    }

    private void removeCustomWorkout(String name) {

        if (customExercisesRef == null) {
            Toast.makeText(
                    this,
                    "Unable to connect to your account.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        customExercisesRef.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        for (DataSnapshot child : snapshot.getChildren()) {

                            String savedName = child.getValue(String.class);

                            if (savedName != null
                                    && savedName.equalsIgnoreCase(name)) {

                                child.getRef().removeValue()
                                        .addOnSuccessListener(unused -> {

                                            for (int i =
                                                 customExercisesFromDatabase.size() - 1;
                                                 i >= 0; i--) {

                                                if (customExercisesFromDatabase
                                                        .get(i).equalsIgnoreCase(name)) {

                                                    customExercisesFromDatabase.remove(i);
                                                }
                                            }

                                            displayExercises();

                                            Toast.makeText(
                                                    ExerciseListActivity.this,
                                                    "Exercise removed.",
                                                    Toast.LENGTH_SHORT
                                            ).show();
                                        })
                                        .addOnFailureListener(error -> {

                                            Toast.makeText(
                                                    ExerciseListActivity.this,
                                                    "Could not remove exercise: "
                                                            + error.getMessage(),
                                                    Toast.LENGTH_LONG
                                            ).show();
                                        });

                                return;
                            }
                        }

                        Toast.makeText(
                                ExerciseListActivity.this,
                                "Exercise could not be found.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {

                        Toast.makeText(
                                ExerciseListActivity.this,
                                "Could not remove exercise: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }

    private int dp(int value) {
        return (int) (
                value * getResources().getDisplayMetrics().density + 0.5f
        );
    }
}
