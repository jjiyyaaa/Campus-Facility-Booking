package com.example.campusfacilitybooking;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    private static final String USERNAME_PATTERN = "^[a-zA-Z0-9._]{3,20}$";
    private static final String PASSWORD_PATTERN = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$";

    private EditText etFullName, etRegUsername, etRegPassword;
    private ImageView ivToggleRegPassword;
    private Button btnSubmitRegister;
    private View btnBackToLogin;
    private TextView btnGoToLogin;
    private FirestoreHelper firestoreHelper;
    private boolean isPasswordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        firestoreHelper = new FirestoreHelper();

        etFullName = findViewById(R.id.etFullName);
        etRegUsername = findViewById(R.id.etRegUsername);
        etRegPassword = findViewById(R.id.etRegPassword);
        ivToggleRegPassword = findViewById(R.id.ivToggleRegPassword);
        btnSubmitRegister = findViewById(R.id.btnSubmitRegister);
        btnBackToLogin = findViewById(R.id.btnBackToLogin);
        btnGoToLogin = findViewById(R.id.btnGoToLogin);

        applyPasswordVisibility(etRegPassword, ivToggleRegPassword, isPasswordVisible);

        if (ivToggleRegPassword != null) {
            ivToggleRegPassword.setOnClickListener(v -> {
                isPasswordVisible = !isPasswordVisible;
                applyPasswordVisibility(etRegPassword, ivToggleRegPassword, isPasswordVisible);
            });
        }

        btnSubmitRegister.setOnClickListener(v -> submitRegister());

        View.OnClickListener backToLogin = v -> finish();
        if (btnBackToLogin != null) {
            btnBackToLogin.setOnClickListener(backToLogin);
        }
        if (btnGoToLogin != null) {
            btnGoToLogin.setOnClickListener(backToLogin);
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

    private void submitRegister() {
        String fullName = etFullName.getText().toString().trim();
        String username = etRegUsername.getText().toString().trim();
        String password = etRegPassword.getText().toString().trim();

        if (TextUtils.isEmpty(fullName) || TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Full name, username, and password are required!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!username.matches(USERNAME_PATTERN)) {
            etRegUsername.setError("Only letters, numbers, dot (.), and underscore (_) allowed (3-20 chars).");
            Toast.makeText(this, "Username can only contain letters, numbers, '.', and '_'.", Toast.LENGTH_LONG).show();
            return;
        }

        if (!password.matches(PASSWORD_PATTERN)) {
            etRegPassword.setError("At least 8 chars including at least 1 letter and 1 number.");
            Toast.makeText(this, "Password must be at least 8 chars and include letters and numbers.", Toast.LENGTH_LONG).show();
            return;
        }

        btnSubmitRegister.setEnabled(false);
        btnSubmitRegister.setText("Registering...");

        firestoreHelper.registerUser(fullName, username, password, new FirestoreHelper.AuthCallback() {
            @Override
            public void onSuccess(String registeredName) {
                SharedPreferences prefs = getSharedPreferences(MainActivity.PREFS_NAME, MODE_PRIVATE);
                prefs.edit()
                        .putString(MainActivity.KEY_FULL_NAME, registeredName)
                        .putString(MainActivity.KEY_USERNAME, username)
                        .apply();

                btnSubmitRegister.setEnabled(true);
                btnSubmitRegister.setText("Create Account  →");
                Toast.makeText(RegisterActivity.this,
                        "Registration successful! Welcome, " + registeredName,
                        Toast.LENGTH_SHORT).show();

                Intent intent = new Intent(RegisterActivity.this, BookingActivity.class);
                intent.putExtra(MainActivity.KEY_FULL_NAME, registeredName);
                startActivity(intent);
                finish();
            }

            @Override
            public void onFailure(Exception e) {
                btnSubmitRegister.setEnabled(true);
                btnSubmitRegister.setText("Create Account  →");
                Toast.makeText(RegisterActivity.this, e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}