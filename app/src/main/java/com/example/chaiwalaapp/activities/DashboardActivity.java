package com.example.chaiwalaapp.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.adapters.EntryAdapter;
import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.Constants;
import com.example.chaiwalaapp.utils.DateUtils;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;
import java.util.Locale;

import androidx.lifecycle.MutableLiveData;

public class DashboardActivity extends AppCompatActivity {

    private TextView tvWelcome, tvRole, tvChaiCount, tvCoffeeCount, tvTotalAmount;
    private TextView tvTodayDate, tvCurrentPrices;
    private CardView cardAddEntry, cardCalendar, cardReports, cardHistory, cardSettings;
    private RecyclerView rvTodayEntries;
    private LinearLayout layoutEmpty;
    private ImageView btnLogout;

    private FirebaseRepository repo;
    private EntryAdapter adapter;
    private ListenerRegistration entriesListener;
    private final MutableLiveData<List<Entry>> todayEntriesLive = new MutableLiveData<>();

    private double chaiPrice, coffeePrice;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        repo = FirebaseRepository.getInstance(this);

        initViews();
        setupUserInfo();
        setupClickListeners();
        setupRecyclerView();
        loadPrices();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPrices();
        listenTodayEntries();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (entriesListener != null) {
            entriesListener.remove();
        }
    }

    private void initViews() {
        tvWelcome = findViewById(R.id.tvWelcome);
        tvRole = findViewById(R.id.tvRole);
        tvChaiCount = findViewById(R.id.tvChaiCount);
        tvCoffeeCount = findViewById(R.id.tvCoffeeCount);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        tvTodayDate = findViewById(R.id.tvTodayDate);
        tvCurrentPrices = findViewById(R.id.tvCurrentPrices);
        cardAddEntry = findViewById(R.id.cardAddEntry);
        cardCalendar = findViewById(R.id.cardCalendar);
        cardReports = findViewById(R.id.cardReports);
        cardHistory = findViewById(R.id.cardHistory);
        cardSettings = findViewById(R.id.cardSettings);
        rvTodayEntries = findViewById(R.id.rvTodayEntries);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        btnLogout = findViewById(R.id.btnLogout);
    }

    private void setupUserInfo() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        String name = prefs.getString(Constants.PREF_USER_NAME, "User");
        String role = prefs.getString(Constants.PREF_USER_ROLE, "");

        tvWelcome.setText(getString(R.string.welcome_user, name));
        tvTodayDate.setText("📅 " + DateUtils.formatForDisplay(DateUtils.getTodayDate()));

        // Format role for display
        String roleDisplay;
        switch (role) {
            case Constants.ROLE_ADMIN: roleDisplay = "👑 Admin"; break;
            case Constants.ROLE_OFFICE_BOY: roleDisplay = "📋 Office Boy"; break;
            case Constants.ROLE_VENDOR: roleDisplay = "🍵 Vendor"; break;
            default: roleDisplay = role;
        }
        tvRole.setText(roleDisplay);

        // Hide add entry for vendor
        if (Constants.ROLE_VENDOR.equals(role)) {
            cardAddEntry.setVisibility(View.GONE);
        }
    }

    private void setupClickListeners() {
        cardAddEntry.setOnClickListener(v -> {
            startActivity(new Intent(this, AddEntryActivity.class));
        });

        cardCalendar.setOnClickListener(v -> {
            startActivity(new Intent(this, CalendarActivity.class));
        });

        cardReports.setOnClickListener(v -> {
            startActivity(new Intent(this, ReportsActivity.class));
        });

        cardHistory.setOnClickListener(v -> {
            startActivity(new Intent(this, HistoryActivity.class));
        });

        cardSettings.setOnClickListener(v -> {
            startActivity(new Intent(this, SettingsActivity.class));
        });

        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.btn_logout)
                    .setMessage(R.string.logout_confirm)
                    .setPositiveButton(R.string.yes, (d, w) -> {
                        repo.logoutUser(this);
                        startActivity(new Intent(this, LoginActivity.class));
                        finish();
                    })
                    .setNegativeButton(R.string.no, null)
                    .show();
        });
    }

    private void setupRecyclerView() {
        adapter = new EntryAdapter(entry -> {
            // Click on entry - open AddEntry for editing
            Intent intent = new Intent(this, AddEntryActivity.class);
            intent.putExtra(Constants.EXTRA_ENTRY_ID, entry.getId());
            intent.putExtra(Constants.EXTRA_DATE, entry.getDate());
            startActivity(intent);
        });
        rvTodayEntries.setLayoutManager(new LinearLayoutManager(this));
        rvTodayEntries.setAdapter(adapter);
    }

    private void loadPrices() {
        chaiPrice = repo.getCachedChaiPrice(this);
        coffeePrice = repo.getCachedCoffeePrice(this);
        tvCurrentPrices.setText(String.format(Locale.getDefault(),
                "Chai: ₹%.0f | Coffee: ₹%.0f", chaiPrice, coffeePrice));
    }

    private void listenTodayEntries() {
        String today = DateUtils.getTodayDate();

        todayEntriesLive.observe(this, entries -> {
            if (entries != null && !entries.isEmpty()) {
                adapter.setEntries(entries);
                rvTodayEntries.setVisibility(View.VISIBLE);
                layoutEmpty.setVisibility(View.GONE);

                // Calculate totals
                int totalChai = 0, totalCoffee = 0;
                double totalAmount = 0;
                for (Entry e : entries) {
                    totalChai += e.getChaiCount();
                    totalCoffee += e.getCoffeeCount();
                    totalAmount += e.getTotalAmount();
                }

                animateCounter(tvChaiCount, totalChai);
                animateCounter(tvCoffeeCount, totalCoffee);
                tvTotalAmount.setText(String.format(Locale.getDefault(), "₹%.0f", totalAmount));
            } else {
                adapter.setEntries(null);
                rvTodayEntries.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.VISIBLE);
                tvChaiCount.setText("0");
                tvCoffeeCount.setText("0");
                tvTotalAmount.setText("₹0");
            }
        });

        entriesListener = repo.listenTodayEntries(today, todayEntriesLive);
    }

    private void animateCounter(TextView tv, int target) {
        tv.setText(String.valueOf(target));
        tv.startAnimation(AnimationUtils.loadAnimation(this, android.R.anim.fade_in));
    }
}
