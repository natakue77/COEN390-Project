
package com.example.coen390project;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.view.MenuItem;

import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class Option5Activity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private EditText nameEditText, emailEditText, ageEditText;
    private EditText weightEditText, heightEditText;
    private EditText heightFeetEditText, heightInchesEditText;

    private LinearLayout imperialHeightLayout;

    private RadioGroup weightUnitRadioGroup;
    private RadioButton kgRadioButton, lbRadioButton;

    private Button saveSettingsButton;

    private SharedPreferences preferences;

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;

    private DatabaseReference settingsReference;

    private static final double KG_TO_LB = 2.2046226218;
    private static final double CM_TO_INCH = 1.0 / 2.54;

    private String currentUnit = "KG";

    private Double weightKg = null;
    private Double heightCm = null;

    private boolean suppressUnitListener = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_option5);

        View mainContent = findViewById(R.id.mainContent);
        int originalTopPadding = mainContent.getPaddingTop();

        ViewCompat.setOnApplyWindowInsetsListener(mainContent, (view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(
                    WindowInsetsCompat.Type.statusBars()
                            | WindowInsetsCompat.Type.displayCutout()
            );

            view.setPadding(
                    view.getPaddingLeft(),
                    originalTopPadding + insets.top,
                    view.getPaddingRight(),
                    view.getPaddingBottom()
            );

            return windowInsets;
        });

        ViewCompat.requestApplyInsets(mainContent);

        preferences = getSharedPreferences("UserSettings", MODE_PRIVATE);

        nameEditText = findViewById(R.id.nameEditText);
        emailEditText = findViewById(R.id.emailEditText);
        ageEditText = findViewById(R.id.ageEditText);
        weightEditText = findViewById(R.id.weightEditText);

        heightEditText = findViewById(R.id.heightEditText);
        heightFeetEditText = findViewById(R.id.heightFeetEditText);
        heightInchesEditText = findViewById(R.id.heightInchesEditText);
        imperialHeightLayout = findViewById(R.id.imperialHeightLayout);

        weightUnitRadioGroup = findViewById(R.id.weightUnitRadioGroup);
        kgRadioButton = findViewById(R.id.kgRadioButton);
        lbRadioButton = findViewById(R.id.lbRadioButton);

        saveSettingsButton = findViewById(R.id.saveSettingsButton);

        setupToolbar();
        setupNavigation();

        setupFirebase();
        loadSettings();

        weightUnitRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {

            if (suppressUnitListener) return;

            String newUnit = checkedId == R.id.lbRadioButton ? "LB" : "KG";

            if (newUnit.equals(currentUnit)) return;

            if (!captureMeasurements()) {
                suppressUnitListener = true;
                if (currentUnit.equals("LB")) {
                    lbRadioButton.setChecked(true);
                } else {
                    kgRadioButton.setChecked(true);
                }
                suppressUnitListener = false;
                return;
            }

            currentUnit = newUnit;
            renderMeasurements();
        });

        saveSettingsButton.setOnClickListener(v -> saveSettings());

        setupLogout();
    }

    // =================================================
    // FIREBASE
    // =================================================

    private void setupFirebase() {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            settingsReference = null;
            return;
        }

        settingsReference = FirebaseDatabase.getInstance()
                .getReference("users")
                .child(user.getUid())
                .child("settings");
    }

    // =================================================
    // TOOLBAR
    // =================================================

    private void setupToolbar() {

        Toolbar toolbar = findViewById(R.id.optionToolbar);

        setSupportActionBar(toolbar);

        TextView toolbarTitle = null;

        for (int i = 0; i < toolbar.getChildCount(); i++) {
            View child = toolbar.getChildAt(i);

            if (child instanceof TextView) {
                toolbarTitle = (TextView) child;
                break;
            }
        }

        if (toolbarTitle != null) {
            toolbarTitle.setTranslationY(
                    -3 * getResources().getDisplayMetrics().density
            );
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Settings");
        }

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this,
                drawerLayout,
                toolbar,
                R.string.drawer_open,
                R.string.drawer_close
        );

        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
    }

    // =================================================
    // NAVIGATION
    // =================================================

    private void setupNavigation() {
        navigationView.setNavigationItemSelectedListener(this);
        navigationView.setCheckedItem(R.id.nav_settings);
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {

        int id = item.getItemId();

        if (id == R.id.nav_home) {
            startActivity(new Intent(this, MainActivity.class));

        } else if (id == R.id.nav_workouts) {
            startActivity(new Intent(this, Option1Activity.class));

        } else if (id == R.id.nav_progress) {
            startActivity(new Intent(this, Option2Activity.class));

        } else if (id == R.id.nav_routine) {
            startActivity(new Intent(this, Option3Activity.class));

        } else if (id == R.id.nav_tips) {
            startActivity(new Intent(this, Option4Activity.class));

        } else if (id == R.id.nav_settings) {
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    // =================================================
    // LOGOUT
    // =================================================

    private void setupLogout() {

        Button btnLogout = findViewById(R.id.btnLogout);

        btnLogout.setOnClickListener(v -> {

            FirebaseAuth.getInstance().signOut();

            Toast.makeText(
                    Option5Activity.this,
                    "You have been logged out",
                    Toast.LENGTH_SHORT
            ).show();

            Intent intent = new Intent(
                    Option5Activity.this,
                    LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });
    }

    // =================================================
    // LOAD SETTINGS
    // =================================================

    private void loadSettings() {

        // Load local values first, so the fields are not initially empty.

        nameEditText.setText(preferences.getString("name", ""));
        emailEditText.setText(preferences.getString("email", ""));
        ageEditText.setText(preferences.getString("age", ""));

        String localUnit = preferences.getString("weightUnit", "KG");

        currentUnit = localUnit.equalsIgnoreCase("LB") ? "LB" : "KG";

        try {
            String localWeight = preferences.getString("weight", "");

            if (!localWeight.isEmpty()) {
                double value = Double.parseDouble(localWeight);

                weightKg = currentUnit.equals("LB")
                        ? value / KG_TO_LB
                        : value;
            }

            String localHeight = preferences.getString("height", "");

            if (!localHeight.isEmpty()) {
                double value = Double.parseDouble(localHeight);

                heightCm = currentUnit.equals("LB")
                        ? value * 2.54
                        : value;
            }

        } catch (NumberFormatException ignored) {
            weightKg = null;
            heightCm = null;
        }

        updateUnitSelection();
        renderMeasurements();

        // Load the cloud version if the user is signed in.

        if (settingsReference == null) {
            Toast.makeText(
                    this,
                    "Not signed in. Settings are stored locally.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        settingsReference.addListenerForSingleValueEvent(
                new ValueEventListener() {

                    @Override
                    public void onDataChange(DataSnapshot snapshot) {

                        if (!snapshot.exists()) return;

                        nameEditText.setText(
                                snapshot.child("name").getValue(String.class)
                                        == null ? "" :
                                        snapshot.child("name").getValue(String.class)
                        );

                        emailEditText.setText(
                                snapshot.child("email").getValue(String.class)
                                        == null ? "" :
                                        snapshot.child("email").getValue(String.class)
                        );

                        ageEditText.setText(
                                snapshot.child("age").getValue(String.class)
                                        == null ? "" :
                                        snapshot.child("age").getValue(String.class)
                        );

                        weightKg = readDouble(snapshot.child("weightKg"));
                        heightCm = readDouble(snapshot.child("heightCm"));

                        String savedUnit =
                                snapshot.child("unitPreference").getValue(String.class);

                        if (savedUnit != null) {
                            currentUnit = savedUnit.equalsIgnoreCase("LB")
                                    ? "LB" : "KG";
                        }

                        updateUnitSelection();
                        renderMeasurements();
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {

                        Toast.makeText(
                                Option5Activity.this,
                                "Could not load cloud settings: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                }
        );
    }

    private Double readDouble(DataSnapshot snapshot) {

        Object value = snapshot.getValue();

        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }

        return null;
    }

    // =================================================
    // UNIT DISPLAY
    // =================================================

    private void updateUnitSelection() {

        suppressUnitListener = true;

        if (currentUnit.equals("LB")) {
            lbRadioButton.setChecked(true);
        } else {
            kgRadioButton.setChecked(true);
        }

        suppressUnitListener = false;
    }

    private void renderMeasurements() {

        if (currentUnit.equals("LB")) {

            weightEditText.setHint("Weight (lb)");

            weightEditText.setText(
                    weightKg == null ? "" :
                            formatNumber(weightKg * KG_TO_LB)
            );

            heightEditText.setVisibility(View.GONE);
            imperialHeightLayout.setVisibility(View.VISIBLE);

            if (heightCm != null) {

                double totalInches = heightCm * CM_TO_INCH;

                int feet = (int) (totalInches / 12);
                double inches = totalInches - feet * 12;

                heightFeetEditText.setText(String.valueOf(feet));
                heightInchesEditText.setText(formatNumber(inches));

            } else {
                heightFeetEditText.setText("");
                heightInchesEditText.setText("");
            }

        } else {

            weightEditText.setHint("Weight (kg)");

            weightEditText.setText(
                    weightKg == null ? "" : formatNumber(weightKg)
            );

            heightEditText.setVisibility(View.VISIBLE);
            imperialHeightLayout.setVisibility(View.GONE);

            heightEditText.setHint("Height (cm)");

            heightEditText.setText(
                    heightCm == null ? "" : formatNumber(heightCm)
            );
        }
    }

    // =================================================
    // CAPTURE MEASUREMENTS BEFORE UNIT CHANGE
    // =================================================

    private boolean captureMeasurements() {

        try {

            String weightText = weightEditText.getText().toString().trim();

            if (weightText.isEmpty()) {
                weightKg = null;
            } else {

                double value = Double.parseDouble(weightText);

                if (value <= 0) {
                    weightEditText.setError("Enter a valid weight");
                    return false;
                }

                weightKg = currentUnit.equals("LB")
                        ? value / KG_TO_LB
                        : value;
            }

            if (currentUnit.equals("KG")) {

                String heightText =
                        heightEditText.getText().toString().trim();

                if (heightText.isEmpty()) {
                    heightCm = null;
                } else {

                    double value = Double.parseDouble(heightText);

                    if (value <= 0) {
                        heightEditText.setError("Enter a valid height");
                        return false;
                    }

                    heightCm = value;
                }

            } else {

                String feetText =
                        heightFeetEditText.getText().toString().trim();

                String inchesText =
                        heightInchesEditText.getText().toString().trim();

                if (feetText.isEmpty() && inchesText.isEmpty()) {
                    heightCm = null;
                } else {

                    int feet = feetText.isEmpty()
                            ? 0 : Integer.parseInt(feetText);

                    double inches = inchesText.isEmpty()
                            ? 0 : Double.parseDouble(inchesText);

                    if (feet < 0 || inches < 0 || inches >= 12
                            || (feet == 0 && inches == 0)) {

                        heightInchesEditText.setError(
                                "Enter valid feet and inches"
                        );
                        return false;
                    }

                    heightCm = (feet * 12 + inches) * 2.54;
                }
            }

            return true;

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "Please enter valid measurements.",
                    Toast.LENGTH_SHORT
            ).show();

            return false;
        }
    }

    // =================================================
    // SAVE SETTINGS
    // =================================================

    private void saveSettings() {

        if (!captureMeasurements()) return;

        String name = nameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();
        String age = ageEditText.getText().toString().trim();

        if (!age.isEmpty()) {
            try {
                if (Integer.parseInt(age) <= 0) {
                    ageEditText.setError("Enter a valid age");
                    return;
                }
            } catch (NumberFormatException e) {
                ageEditText.setError("Enter a valid age");
                return;
            }
        }

        if (!email.isEmpty()
                && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

            emailEditText.setError("Enter a valid email address");
            return;
        }

        String selectedUnit = currentUnit;

        // Save a local copy as well.

        SharedPreferences.Editor editor = preferences.edit();

        editor.putString("name", name);
        editor.putString("email", email);
        editor.putString("age", age);
        editor.putString("weightUnit", selectedUnit);

        editor.putString(
                "weight",
                weightKg == null ? "" :
                        formatNumber(selectedUnit.equals("LB")
                                ? weightKg * KG_TO_LB : weightKg)
        );

        editor.putString(
                "height",
                heightCm == null ? "" :
                        formatNumber(selectedUnit.equals("LB")
                                ? heightCm * CM_TO_INCH
                                : heightCm)
        );

        editor.apply();

        // Save canonical measurements to Firebase.

        if (settingsReference == null) {

            Toast.makeText(
                    this,
                    "Saved locally. Sign in to sync with Firebase.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        Map<String, Object> settings = new HashMap<>();

        settings.put("name", name);
        settings.put("email", email);
        settings.put("age", age);
        settings.put("weightKg", weightKg);
        settings.put("heightCm", heightCm);
        settings.put("unitPreference", selectedUnit);

        settingsReference.updateChildren(settings)
                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            Option5Activity.this,
                            "Settings saved successfully!",
                            Toast.LENGTH_SHORT
                    ).show();
                })
                .addOnFailureListener(error -> {

                    Toast.makeText(
                            Option5Activity.this,
                            "Firebase save failed: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // =================================================
    // NUMBER FORMATTING
    // =================================================

    private String formatNumber(double value) {

        return String.format(Locale.US, "%.2f", value)
                .replaceAll("0+$", "")
                .replaceAll("\\.$", "");
    }

    // =================================================
    // BACK BUTTON
    // =================================================

    @Override
    public void onBackPressed() {

        if (drawerLayout != null
                && drawerLayout.isDrawerOpen(GravityCompat.START)) {

            drawerLayout.closeDrawer(GravityCompat.START);

        } else {
            super.onBackPressed();
        }
    }

    @Override
    public boolean onSupportNavigateUp() {

        if (drawerLayout != null) {
            drawerLayout.openDrawer(GravityCompat.START);
        }

        return true;
    }
}
