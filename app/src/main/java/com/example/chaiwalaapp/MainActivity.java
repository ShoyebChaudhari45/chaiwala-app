package com.example.chaiwalaapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chaiwalaapp.activities.DashboardActivity;
import com.example.chaiwalaapp.activities.LoginActivity;
import com.example.chaiwalaapp.activities.SetupActivity;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.Constants;

/**
 * Fallback activity - redirects to the proper screen.
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FirebaseRepository repo = FirebaseRepository.getInstance(this);
        Intent intent;

        if (!repo.isLoggedIn()) {
            intent = new Intent(this, LoginActivity.class);
        } else {
            SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
            boolean setupDone = prefs.getBoolean(Constants.PREF_SETUP_DONE, false);
            if (!setupDone) {
                intent = new Intent(this, SetupActivity.class);
            } else {
                intent = new Intent(this, DashboardActivity.class);
            }
        }

        startActivity(intent);
        finish();
    }
}