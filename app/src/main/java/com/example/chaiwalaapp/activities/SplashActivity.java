package com.example.chaiwalaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;
import android.view.animation.TranslateAnimation;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.Constants;
import com.example.chaiwalaapp.utils.NotificationHelper;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Create notification channel
        NotificationHelper.createNotificationChannel(this);

        // Animate logo
        ImageView imgLogo = findViewById(R.id.imgLogo);
        TextView tvAppName = findViewById(R.id.tvAppName);
        TextView tvTagline = findViewById(R.id.tvTagline);

        // Scale animation for logo
        ScaleAnimation scaleAnim = new ScaleAnimation(
                0.5f, 1.0f, 0.5f, 1.0f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        scaleAnim.setDuration(800);

        AlphaAnimation fadeIn = new AlphaAnimation(0f, 1f);
        fadeIn.setDuration(800);

        AnimationSet animSet = new AnimationSet(true);
        animSet.addAnimation(scaleAnim);
        animSet.addAnimation(fadeIn);
        imgLogo.startAnimation(animSet);

        // Slide up animation for text
        TranslateAnimation slideUp = new TranslateAnimation(0, 0, 100, 0);
        slideUp.setDuration(600);
        slideUp.setStartOffset(400);
        AlphaAnimation fadeInText = new AlphaAnimation(0f, 1f);
        fadeInText.setDuration(600);
        fadeInText.setStartOffset(400);

        AnimationSet textAnim = new AnimationSet(true);
        textAnim.addAnimation(slideUp);
        textAnim.addAnimation(fadeInText);
        tvAppName.startAnimation(textAnim);

        TranslateAnimation slideUp2 = new TranslateAnimation(0, 0, 100, 0);
        slideUp2.setDuration(600);
        slideUp2.setStartOffset(600);
        AlphaAnimation fadeInText2 = new AlphaAnimation(0f, 1f);
        fadeInText2.setDuration(600);
        fadeInText2.setStartOffset(600);

        AnimationSet textAnim2 = new AnimationSet(true);
        textAnim2.addAnimation(slideUp2);
        textAnim2.addAnimation(fadeInText2);
        tvTagline.startAnimation(textAnim2);

        // Navigate after delay
        new Handler(Looper.getMainLooper()).postDelayed(this::navigateNext, 2500);
    }

    private void navigateNext() {
        FirebaseRepository repo = FirebaseRepository.getInstance(this);

        Intent intent;
        if (!repo.isLoggedIn()) {
            // Not logged in → go to login
            intent = new Intent(this, LoginActivity.class);
        } else {
            // Check if setup is done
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
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
}
