package com.example.chaiwalaapp.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.models.Prices;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class SetupActivity extends AppCompatActivity {

    private TextInputEditText etChaiPrice, etCoffeePrice;
    private MaterialButton btnSavePrices;
    private ProgressBar progressSetup;
    private FirebaseRepository repo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        repo = FirebaseRepository.getInstance(this);

        etChaiPrice = findViewById(R.id.etChaiPrice);
        etCoffeePrice = findViewById(R.id.etCoffeePrice);
        btnSavePrices = findViewById(R.id.btnSavePrices);
        progressSetup = findViewById(R.id.progressSetup);

        // Pre-fill with defaults
        etChaiPrice.setText(String.valueOf((int) com.example.chaiwalaapp.utils.Constants.DEFAULT_CHAI_PRICE));
        etCoffeePrice.setText(String.valueOf((int) com.example.chaiwalaapp.utils.Constants.DEFAULT_COFFEE_PRICE));

        btnSavePrices.setOnClickListener(v -> savePrices());
    }

    private void savePrices() {
        String chaiStr = etChaiPrice.getText() != null ? etChaiPrice.getText().toString().trim() : "";
        String coffeeStr = etCoffeePrice.getText() != null ? etCoffeePrice.getText().toString().trim() : "";

        if (chaiStr.isEmpty() || coffeeStr.isEmpty()) {
            Toast.makeText(this, R.string.error_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }

        double chaiPrice, coffeePrice;
        try {
            chaiPrice = Double.parseDouble(chaiStr);
            coffeePrice = Double.parseDouble(coffeeStr);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Please enter valid prices", Toast.LENGTH_SHORT).show();
            return;
        }

        if (chaiPrice <= 0 || coffeePrice <= 0) {
            Toast.makeText(this, "Prices must be greater than 0", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        String uid = repo.getCurrentUid();
        repo.savePrices(chaiPrice, coffeePrice, uid, this, new FirebaseRepository.PricesCallback() {
            @Override
            public void onSuccess(Prices prices) {
                setLoading(false);
                Toast.makeText(SetupActivity.this, "Prices saved!", Toast.LENGTH_SHORT).show();
                startActivity(new Intent(SetupActivity.this, DashboardActivity.class));
                finish();
            }

            @Override
            public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(SetupActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        progressSetup.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSavePrices.setEnabled(!loading);
    }
}
