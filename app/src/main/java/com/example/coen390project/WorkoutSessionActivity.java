package com.example.coen390project;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;
import java.util.Date;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.ArrayList;

public class WorkoutSessionActivity extends AppCompatActivity {

    private static final String TAG = "WorkoutSave";

    private Handler repHandler;
    private Runnable repUpdater;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        setContentView(R.layout.activity_workout_session);

        // Toolbar
        Toolbar toolbar = findViewById(R.id.exerciseToolbar);

        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeButtonEnabled(true);
            getSupportActionBar().setTitle("Learn Movement");
        }

        toolbar.setNavigationIcon(
                androidx.appcompat.R.drawable.abc_ic_ab_back_material
        );

        toolbar.setNavigationOnClickListener(v -> {
            SensorProcess.getInstance().stopWorkout();
            SensorProcess.getInstance().cancelLearning();
            finish();
        });

        // Status bar spacing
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

        // Bottom navigation bar spacing
        View content = findViewById(R.id.sessionContent);

        ViewCompat.setOnApplyWindowInsetsListener(
                content,
                (view, windowInsets) -> {

                    Insets insets = windowInsets.getInsets(
                            WindowInsetsCompat.Type.navigationBars()
                    );

                    view.setPadding(
                            dp(24),
                            dp(24),
                            dp(24),
                            dp(24) + insets.bottom
                    );

                    return windowInsets;
                }
        );

        // Exercise name
        TextView exerciseNameText =
                findViewById(R.id.exerciseNameText);

        String exerciseName =
                getIntent().getStringExtra("EXERCISE_NAME");

        if (exerciseName == null || exerciseName.isEmpty()) {
            exerciseName = "Exercise";
        }

        exerciseNameText.setText(exerciseName);

        // Opened from the Home routine card ("Track with Sensor"): the counted reps
        // are sent back to Home and recorded on the routine exercise instead of
        // being saved as a separate workout (avoids duplicates in Progress).
        final boolean routineMode =
                getIntent().getBooleanExtra("ROUTINE_MODE", false);

        SensorProcess sensorProcess = SensorProcess.getInstance();

        boolean alreadyLearned =
                sensorProcess.loadExercise(this, exerciseName);

        // Buttons
        Button learnButton =
                findViewById(R.id.learnMovementButton);

        Button finishLearningButton =
                findViewById(R.id.finishLearningButton);

        Button startButton =
                findViewById(R.id.startWorkoutButton);

        Button finishButton =
                findViewById(R.id.finishWorkoutButton);

        styleButton(learnButton);
        styleButton(finishLearningButton);
        styleButton(startButton);
        styleButton(finishButton);

        TextView statusText =
                findViewById(R.id.workoutStatusText);

        TextView repCountText =
                findViewById(R.id.repCountText);

        // Initial state
        if (alreadyLearned) {

            statusText.setText("Movement already learned");

            learnButton.setVisibility(View.GONE);
            finishLearningButton.setVisibility(View.GONE);
            startButton.setVisibility(View.VISIBLE);

        } else {

            statusText.setText("Learn this movement first");

            learnButton.setVisibility(View.VISIBLE);
            finishLearningButton.setVisibility(View.GONE);
            startButton.setVisibility(View.GONE);
        }

        finishButton.setVisibility(View.GONE);

        // Start learning
        learnButton.setOnClickListener(v -> {

            sensorProcess.startLearning();

            statusText.setText(
                    "Learning... Perform one repetition"
            );

            learnButton.setVisibility(View.GONE);
            finishLearningButton.setVisibility(View.VISIBLE);
        });

        // Finish learning
        finishLearningButton.setOnClickListener(v -> {

            sensorProcess.stopLearning();

            boolean saved = sensorProcess.saveExercise(
                    this,
                    exerciseNameText.getText().toString()
            );

            if (saved) {

                statusText.setText(
                        "Movement learned successfully!"
                );

                finishLearningButton.setVisibility(View.GONE);
                startButton.setVisibility(View.VISIBLE);

            } else {

                statusText.setText(
                        "Learning failed. Please try again."
                );

                finishLearningButton.setVisibility(View.GONE);
                learnButton.setVisibility(View.VISIBLE);
            }
        });

        // Start workout
        startButton.setOnClickListener(v -> {

            sensorProcess.startWorkout();

            repCountText.setText("0 Reps");

            statusText.setText("Workout in progress...");

            startButton.setVisibility(View.GONE);
            learnButton.setVisibility(View.GONE);
            finishLearningButton.setVisibility(View.GONE);
            finishButton.setVisibility(View.VISIBLE);
        });

        // Finish workout
        finishButton.setOnClickListener(v -> {

            sensorProcess.stopWorkout();

            int totalReps = sensorProcess.getRepCount();

            if (totalReps == 0) {

                statusText.setText(
                        "No repetitions recorded. Workout not saved."
                );

                finishButton.setVisibility(View.GONE);
                startButton.setVisibility(View.VISIBLE);

                return;
            }

            if (routineMode) {
                Intent result = new Intent();
                result.putExtra("TRACKED_REPS", totalReps);
                setResult(RESULT_OK, result);
                finish();
                return;
            }

            String completedExercise =
                    exerciseNameText.getText().toString();

            // Save locally
            boolean localSaved = WorkoutHistoryStorage.saveWorkout(
                    this,
                    completedExercise,
                    totalReps
            );

            if (localSaved) {
                statusText.setText("Workout completed and saved!");
            } else {
                statusText.setText(
                        "Workout completed. Saving to your account..."
                );
            }

            // Get signed-in Firebase user
            FirebaseUser firebaseUser =
                    FirebaseAuth.getInstance().getCurrentUser();

            if (firebaseUser == null) {

                statusText.setText(
                        "Workout saved locally. Please sign in to save online."
                );

                Log.w(TAG, "No signed-in Firebase user.");

            } else {

                String uid = firebaseUser.getUid();

                // Unique workout session ID
                String sessionId =
                        "auto_" + System.currentTimeMillis();

                // Workout information
                Map<String, Object> workoutData =
                        new HashMap<>();

                workoutData.put("sessionId", sessionId);
                workoutData.put("userId", uid);

                workoutData.put(
                        "date",
                        new SimpleDateFormat(
                                "yyyy-MM-dd",
                                Locale.US
                        ).format(new Date())
                );

                workoutData.put(
                        "completionTime",
                        System.currentTimeMillis()
                );

                workoutData.put("completed", true);

                // Exercise information
                Map<String, Object> exerciseData =
                        new HashMap<>();

                exerciseData.put("name", completedExercise);
                exerciseData.put("reps", totalReps);
                exerciseData.put("sets", 1);
                exerciseData.put("completed", true);

                ArrayList<Map<String, Object>> exercises =
                        new ArrayList<>();

                exercises.add(exerciseData);

                workoutData.put("exercises", exercises);

                // Correct Firebase location:
                // users / UID / completedWorkouts / sessionId
                DatabaseReference workoutRef =
                        FirebaseDatabase.getInstance()
                                .getReference("users")
                                .child(uid)
                                .child("completedWorkouts")
                                .child(sessionId);

                Log.d(TAG, "Firebase UID: " + uid);
                Log.d(TAG, "Firebase path: " + workoutRef);

                // Upload workout
                workoutRef.setValue(workoutData)
                        .addOnSuccessListener(unused -> {

                            statusText.setText(
                                    "Workout saved to your account!"
                            );

                            Log.d(
                                    TAG,
                                    "Workout successfully saved: " + sessionId
                            );
                        })
                        .addOnFailureListener(error -> {

                            statusText.setText(
                                    "Workout saved locally, but cloud saving failed."
                            );

                            Log.e(
                                    TAG,
                                    "Firebase workout save failed",
                                    error
                            );
                        });
            }

            repCountText.setText(totalReps + " Reps");

            finishButton.setVisibility(View.GONE);
            startButton.setVisibility(View.VISIBLE);
        });

        // Live repetition counter
        repHandler = new Handler(Looper.getMainLooper());

        repUpdater = new Runnable() {

            @Override
            public void run() {

                repCountText.setText(
                        sensorProcess.getRepCount() + " Reps"
                );

                repHandler.postDelayed(this, 200);
            }
        };

        repHandler.post(repUpdater);
    }

    private void styleButton(Button button) {

        GradientDrawable background = new GradientDrawable();

        background.setColor(Color.rgb(57, 63, 75));
        background.setCornerRadius(dp(14));

        button.setBackground(background);
        button.setTextColor(Color.WHITE);
        button.setTextSize(15);
        button.setAllCaps(false);
        button.setTypeface(null, android.graphics.Typeface.BOLD);
        button.setElevation(0);

        button.setPadding(
                dp(16),
                dp(10),
                dp(16),
                dp(10)
        );
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density + 0.5f
        );
    }

    @Override
    protected void onDestroy() {

        if (repHandler != null && repUpdater != null) {
            repHandler.removeCallbacks(repUpdater);
        }

        SensorProcess.getInstance().stopWorkout();
        SensorProcess.getInstance().cancelLearning();

        super.onDestroy();
    }
}