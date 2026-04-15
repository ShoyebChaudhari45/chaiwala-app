package com.example.chaiwalaapp.activities;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.models.Prices;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.Constants;
import com.example.chaiwalaapp.utils.NotificationHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private TextInputEditText etChaiPrice, etCoffeePrice;
    private MaterialButton btnUpdatePrices, btnResetData, btnLogout, btnNotifTime;
    private MaterialSwitch switchNotification;
    private LinearLayout layoutNotifTime;
    private TextView tvCurrentPrices;
    private ProgressBar progressSettings;
    private View cardDataManagement;

    private FirebaseRepository repo;
    private int notifHour = 18, notifMinute = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        repo = FirebaseRepository.getInstance(this);

        initViews();
        loadCurrentPrices();
        setupNotifications();
        setupRoleBasedAccess();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnUpdatePrices.setOnClickListener(v -> updatePrices());
        btnResetData.setOnClickListener(v -> confirmReset());
        btnLogout.setOnClickListener(v -> confirmLogout());
    }

    private void initViews() {
        etChaiPrice = findViewById(R.id.etChaiPrice);
        etCoffeePrice = findViewById(R.id.etCoffeePrice);
        btnUpdatePrices = findViewById(R.id.btnUpdatePrices);
        btnResetData = findViewById(R.id.btnResetData);
        btnLogout = findViewById(R.id.btnLogout);
        btnNotifTime = findViewById(R.id.btnNotifTime);
        switchNotification = findViewById(R.id.switchNotification);
        layoutNotifTime = findViewById(R.id.layoutNotifTime);
        tvCurrentPrices = findViewById(R.id.tvCurrentPrices);
        progressSettings = findViewById(R.id.progressSettings);
        cardDataManagement = findViewById(R.id.cardDataManagement);
    }

    private void loadCurrentPrices() {
        double chaiPrice = repo.getCachedChaiPrice(this);
        double coffeePrice = repo.getCachedCoffeePrice(this);

        etChaiPrice.setText(String.format(Locale.getDefault(), "%.0f", chaiPrice));
        etCoffeePrice.setText(String.format(Locale.getDefault(), "%.0f", coffeePrice));
        tvCurrentPrices.setText(String.format(Locale.getDefault(),
                "Chai: ₹%.0f | Coffee: ₹%.0f", chaiPrice, coffeePrice));
    }

    private void setupNotifications() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        boolean notifEnabled = prefs.getBoolean(Constants.PREF_NOTIF_ENABLED, false);
        notifHour = prefs.getInt(Constants.PREF_NOTIF_HOUR, 18);
        notifMinute = prefs.getInt(Constants.PREF_NOTIF_MINUTE, 0);

        switchNotification.setChecked(notifEnabled);
        layoutNotifTime.setVisibility(notifEnabled ? View.VISIBLE : View.GONE);
        btnNotifTime.setText(String.format(Locale.getDefault(), "%02d:%02d", notifHour, notifMinute));

        switchNotification.setOnCheckedChangeListener((button, isChecked) -> {
            layoutNotifTime.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            if (isChecked) {
                NotificationHelper.scheduleDailyReminder(this, notifHour, notifMinute);
                Toast.makeText(this, "Reminder enabled!", Toast.LENGTH_SHORT).show();
            } else {
                NotificationHelper.cancelDailyReminder(this);
                Toast.makeText(this, "Reminder disabled", Toast.LENGTH_SHORT).show();
            }
        });

        btnNotifTime.setOnClickListener(v -> {
            new TimePickerDialog(this, (view, hourOfDay, minute) -> {
                notifHour = hourOfDay;
                notifMinute = minute;
                btnNotifTime.setText(String.format(Locale.getDefault(), "%02d:%02d", notifHour, notifMinute));
                if (switchNotification.isChecked()) {
                    NotificationHelper.scheduleDailyReminder(this, notifHour, notifMinute);
                }
            }, notifHour, notifMinute, true).show();
        });
    }

    private void setupRoleBasedAccess() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        String role = prefs.getString(Constants.PREF_USER_ROLE, "");

        // Only admin can reset data
        if (Constants.ROLE_ADMIN.equals(role)) {
            cardDataManagement.setVisibility(View.VISIBLE);
        } else {
            cardDataManagement.setVisibility(View.GONE);
        }
    }

    private void updatePrices() {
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

        progressSettings.setVisibility(View.VISIBLE);
        btnUpdatePrices.setEnabled(false);

        String uid = repo.getCurrentUid();
        repo.savePrices(chaiPrice, coffeePrice, uid, this, new FirebaseRepository.PricesCallback() {
            @Override
            public void onSuccess(Prices prices) {
                progressSettings.setVisibility(View.GONE);
                btnUpdatePrices.setEnabled(true);
                Toast.makeText(SettingsActivity.this, R.string.prices_updated, Toast.LENGTH_SHORT).show();
                loadCurrentPrices();
            }

            @Override
            public void onFailure(String error) {
                progressSettings.setVisibility(View.GONE);
                btnUpdatePrices.setEnabled(true);
                Toast.makeText(SettingsActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_data)
                .setMessage(R.string.reset_confirm)
                .setPositiveButton(R.string.yes, (d, w) -> resetData())
                .setNegativeButton(R.string.no, null)
                .show();
    }

    private void resetData() {
        progressSettings.setVisibility(View.VISIBLE);
        repo.resetAllEntries(new FirebaseRepository.SimpleCallback() {
            @Override
            public void onSuccess() {
                progressSettings.setVisibility(View.GONE);
                Toast.makeText(SettingsActivity.this, R.string.data_reset, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onFailure(String error) {
                progressSettings.setVisibility(View.GONE);
                Toast.makeText(SettingsActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmLogout() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.btn_logout)
                .setMessage(R.string.logout_confirm)
                .setPositiveButton(R.string.yes, (d, w) -> {
                    repo.logoutUser(this);
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                })
                .setNegativeButton(R.string.no, null)
                .show();
    }
}
