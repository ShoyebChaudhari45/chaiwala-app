package com.example.chaiwalaapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.models.User;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private MaterialButton btnLogin, btnGotoRegister;
    private ProgressBar progressLogin;
    private FirebaseRepository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        repo = FirebaseRepository.getInstance(this);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGotoRegister = findViewById(R.id.btnGotoRegister);
        progressLogin = findViewById(R.id.progressLogin);

        btnLogin.setOnClickListener(v -> doLogin());
        btnGotoRegister.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            finish();
        });
    }

    private void doLogin() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String password = etPassword.getText() != null ? etPassword.getText().toString().trim() : "";

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.error_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, R.string.error_invalid_email, Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        repo.loginUser(email, password, this, new FirebaseRepository.AuthCallback() {
            @Override
            public void onSuccess(User user) {
                setLoading(false);
                // Check if prices are set up
                repo.fetchPrices(LoginActivity.this, new FirebaseRepository.PricesCallback() {
                    @Override
                    public void onSuccess(com.example.chaiwalaapp.models.Prices prices) {
                        startActivity(new Intent(LoginActivity.this, DashboardActivity.class));
                        finish();
                    }

                    @Override
                    public void onFailure(String error) {
                        if ("NO_PRICES".equals(error)) {
                            startActivity(new Intent(LoginActivity.this, SetupActivity.class));
                        } else {
                            startActivity(new Intent(LoginActivity.this, DashboardActivity.class));
                        }
                        finish();
                    }
                });
            }

            @Override
            public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(LoginActivity.this, "Login failed: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
    }
}
