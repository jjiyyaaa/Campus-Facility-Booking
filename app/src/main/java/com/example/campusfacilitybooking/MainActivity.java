package com.example.campusfacilitybooking;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    public static final String PREFS_NAME = "CampusBookingPrefs";
    public static final String KEY_FULL_NAME = "fullName";
    public static final String KEY_USERNAME = "username";

    private static final String USERNAME_PATTERN = "^[a-zA-Z0-9._]{3,20}$";
    private static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d).{6,}$";

    private EditText etUsername, etPassword;
    private Button btnLogin, btnRegister;
    private FirestoreHelper firestoreHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        firestoreHelper = new FirestoreHelper();

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnRegister = findViewById(R.id.btnRegister);

        btnLogin.setOnClickListener(v -> handleLogin());

        if (btnRegister != null) {
            btnRegister.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, RegisterActivity.class);
                startActivity(intent);
            });
        }
    }

    private void handleLogin() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Username and password are required!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!username.matches(USERNAME_PATTERN)) {
            etUsername.setError("Use 3-20 chars: letters, numbers, dot (.), or underscore (_).");
            Toast.makeText(this, "Invalid username format.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!password.matches(PASSWORD_PATTERN)) {
            etPassword.setError("Password must be at least 6 chars with letters and numbers.");
            Toast.makeText(this, "Password must contain letters and numbers (min. 6 chars).", Toast.LENGTH_LONG).show();
            return;
        }

        btnLogin.setEnabled(false);
        btnLogin.setText("Logging in...");

        firestoreHelper.loginUser(username, password, new FirestoreHelper.AuthCallback() {
            @Override
            public void onSuccess(String fullName) {
                saveSession(fullName, username);
                btnLogin.setEnabled(true);
                btnLogin.setText("Login");
                goToBooking(fullName);
            }

            @Override
            public void onFailure(Exception e) {
                btnLogin.setEnabled(true);
                btnLogin.setText("Login");
                Toast.makeText(MainActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveSession(String fullName, String username) {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit()
                .putString(KEY_FULL_NAME, fullName)
                .putString(KEY_USERNAME, username)
                .apply();
    }

    private void goToBooking(String fullName) {
        Intent intent = new Intent(MainActivity.this, BookingActivity.class);
        intent.putExtra(KEY_FULL_NAME, fullName);
        startActivity(intent);
    }
}