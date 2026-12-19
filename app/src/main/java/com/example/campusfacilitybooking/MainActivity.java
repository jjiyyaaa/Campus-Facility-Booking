package com.example.campusfacilitybooking;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "CampusBookingPrefs";
    public static final String KEY_FULL_NAME = "fullName";
    public static final String KEY_USERNAME = "username";
    public static final String KEY_STAY_LOGGED_IN = "stayLoggedIn";
    public static final String KEY_LOGIN_TIMESTAMP = "loginTimestamp";

    private static final long STAY_LOGGED_IN_DURATION_MS = 24L * 60L * 60L * 1000L;
    private static final String STUDENT_ID_PATTERN = "^\\d{12}$";
    private static final String EMAIL_PATTERN = "^[a-zA-Z0-9._%+-]+@student\\.president\\.ac\\.id$";
    private static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$";

    private EditText etIdentifier, etPassword;
    private ImageView ivTogglePassword;
    private CheckBox cbStayLoggedIn;
    private TextView tvLoginNotice, btnRegister;
    private Button btnLogin;
    private FirestoreHelper firestoreHelper;
    private boolean isPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean stayLoggedIn = prefs.getBoolean(KEY_STAY_LOGGED_IN, false);
        long loginTimestamp = prefs.getLong(KEY_LOGIN_TIMESTAMP, 0L);
        String savedUsername = prefs.getString(KEY_USERNAME, "");
        String savedFullName = prefs.getString(KEY_FULL_NAME, "");

        boolean isWithin24Hours = stayLoggedIn
                && loginTimestamp > 0L
                && (System.currentTimeMillis() - loginTimestamp) < STAY_LOGGED_IN_DURATION_MS;

        if (stayLoggedIn && !isWithin24Hours) {
            prefs.edit()
                    .remove(KEY_STAY_LOGGED_IN)
                    .remove(KEY_LOGIN_TIMESTAMP)
                    .apply();
            stayLoggedIn = false;
        }

        if (isWithin24Hours && !TextUtils.isEmpty(savedUsername) && !TextUtils.isEmpty(savedFullName)) {
            goToBooking(savedFullName, savedUsername);
            finish();
            return;
        }

        setContentView(R.layout.activity_main);

        firestoreHelper = new FirestoreHelper();

        etIdentifier = findViewById(R.id.etIdentifier);
        etPassword = findViewById(R.id.etPassword);
        ivTogglePassword = findViewById(R.id.ivTogglePassword);
        cbStayLoggedIn = findViewById(R.id.cbStayLoggedIn);
        tvLoginNotice = findViewById(R.id.tvLoginNotice);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);

        if (cbStayLoggedIn != null) {
            cbStayLoggedIn.setChecked(stayLoggedIn);
        }

        applyPasswordVisibility(etPassword, ivTogglePassword, isPasswordVisible);

        if (ivTogglePassword != null) {
            ivTogglePassword.setOnClickListener(v -> {
                isPasswordVisible = !isPasswordVisible;
                applyPasswordVisibility(etPassword, ivTogglePassword, isPasswordVisible);
            });
        }

        btnLogin.setOnClickListener(v -> handleLogin());

        View.OnClickListener openRegister = v -> {
            Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
            startActivity(intent);
        };

        if (btnRegister != null) {
            btnRegister.setOnClickListener(openRegister);
        }
    }

    private void applyPasswordVisibility(EditText editText, ImageView toggleIcon, boolean visible) {
        if (editText == null) return;
        if (visible) {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            if (toggleIcon != null) toggleIcon.setImageResource(R.drawable.ic_eye_off);
        } else {
            editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            if (toggleIcon != null) toggleIcon.setImageResource(R.drawable.ic_eye_open);
        }
        editText.setSelection(editText.getText().length());
    }

    private void showNotice(String message) {
        if (tvLoginNotice != null) {
            tvLoginNotice.setText(message);
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private void handleLogin() {
        String identifier = etIdentifier.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(identifier) || TextUtils.isEmpty(password)) {
            showNotice("Student ID/email and password are required!");
            return;
        }

        boolean isStudentId = identifier.matches(STUDENT_ID_PATTERN);
        boolean isEmail = identifier.toLowerCase(Locale.ROOT).matches(EMAIL_PATTERN);
        boolean isAdmin = "admin".equalsIgnoreCase(identifier)
                || "admin@president.ac.id".equalsIgnoreCase(identifier);

        if (!isStudentId && !isEmail && !isAdmin) {
            etIdentifier.setError("Enter a 12-digit Student ID or @student.president.ac.id email.");
            showNotice("Use a 12-digit Student ID or @student.president.ac.id email.");
            return;
        }

        if (!password.matches(PASSWORD_PATTERN)) {
            etPassword.setError("Password must be at least 8 chars with letters and numbers.");
            showNotice("Password must be at least 8 chars and include letters and numbers.");
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");

        firestoreHelper.loginAdmin(identifier, password, new FirestoreHelper.AuthCallback() {
            @Override
            public void onSuccess(String adminFullName) {
                btnLogin.setEnabled(true);
                btnLogin.setText("Log In  →");
                goToAdmin(adminFullName);
            }

            @Override
            public void onFailure(Exception adminErr) {
                if (isAdmin) {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("Log In  →");
                    String msg = adminErr.getMessage() != null ? adminErr.getMessage() : "Admin login failed.";
                    showNotice(msg);
                    return;
                }

                firestoreHelper.loginUser(identifier, password, new FirestoreHelper.AuthCallback() {
                    @Override
                    public void onSuccess(String fullName) {
                        String sessionKey = isEmail ? identifier.toLowerCase(Locale.ROOT) : identifier;
                        boolean stay = cbStayLoggedIn != null && cbStayLoggedIn.isChecked();
                        saveSession(fullName, sessionKey, stay);
                        btnLogin.setEnabled(true);
                        btnLogin.setText("Log In  →");
                        goToBooking(fullName, sessionKey);
                    }

                    @Override
                    public void onFailure(Exception userErr) {
                        btnLogin.setEnabled(true);
                        btnLogin.setText("Log In  →");
                        String msg = userErr.getMessage() != null ? userErr.getMessage() : "Login failed.";
                        showNotice(msg);
                    }
                });
            }
        });
    }

    private void saveSession(String fullName, String username, boolean stayLoggedIn) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_FULL_NAME, fullName)
                .putString(KEY_USERNAME, username)
                .putBoolean(KEY_STAY_LOGGED_IN, stayLoggedIn)
                .putLong(KEY_LOGIN_TIMESTAMP, stayLoggedIn ? System.currentTimeMillis() : 0L)
                .apply();
    }

    private void goToBooking(String fullName, String username) {
        Intent intent = new Intent(MainActivity.this, BookingActivity.class);
        intent.putExtra(KEY_FULL_NAME, fullName);
        intent.putExtra(KEY_USERNAME, username);
        startActivity(intent);
    }

    private void goToAdmin(String adminFullName) {
        Intent intent = new Intent(MainActivity.this, AdminBookingActivity.class);
        intent.putExtra(AdminBookingActivity.EXTRA_ADMIN_NAME, adminFullName);
        startActivity(intent);
    }
}