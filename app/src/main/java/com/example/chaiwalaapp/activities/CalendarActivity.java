package com.example.chaiwalaapp.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.CalendarView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.adapters.EntryAdapter;
import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.DateUtils;

import java.util.List;
import java.util.Locale;

public class CalendarActivity extends AppCompatActivity {

    private CalendarView calendarView;
    private CardView cardDaySummary;
    private TextView tvSelectedDate, tvDayChai, tvDayCoffee, tvDayTotal, tvNoEntries;
    private RecyclerView rvDayEntries;

    private FirebaseRepository repo;
    private EntryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        repo = FirebaseRepository.getInstance(this);

        initViews();
        setupCalendar();
        setupRecyclerView();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Load today's data by default
        loadEntriesForDate(DateUtils.getTodayDate());
    }

    private void initViews() {
        calendarView = findViewById(R.id.calendarView);
        cardDaySummary = findViewById(R.id.cardDaySummary);
        tvSelectedDate = findViewById(R.id.tvSelectedDate);
        tvDayChai = findViewById(R.id.tvDayChai);
        tvDayCoffee = findViewById(R.id.tvDayCoffee);
        tvDayTotal = findViewById(R.id.tvDayTotal);
        tvNoEntries = findViewById(R.id.tvNoEntries);
        rvDayEntries = findViewById(R.id.rvDayEntries);
    }

    private void setupCalendar() {
        calendarView.setOnDateChangeListener((view, year, month, dayOfMonth) -> {
            String date = DateUtils.formatDate(year, month, dayOfMonth);
            loadEntriesForDate(date);
        });
    }

    private void setupRecyclerView() {
        adapter = new EntryAdapter();
        rvDayEntries.setLayoutManager(new LinearLayoutManager(this));
        rvDayEntries.setAdapter(adapter);
    }

    private void loadEntriesForDate(String date) {
        tvSelectedDate.setText("📅 " + DateUtils.formatForDisplay(date));

        repo.getEntriesForDate(date, new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(List<Entry> entries) {
                if (entries != null && !entries.isEmpty()) {
                    cardDaySummary.setVisibility(View.VISIBLE);
                    rvDayEntries.setVisibility(View.VISIBLE);
                    tvNoEntries.setVisibility(View.GONE);

                    adapter.setEntries(entries);

                    // Calculate summary
                    int totalChai = 0, totalCoffee = 0;
                    double totalAmount = 0;
                    for (Entry e : entries) {
                        totalChai += e.getChaiCount();
                        totalCoffee += e.getCoffeeCount();
                        totalAmount += e.getTotalAmount();
                    }

                    tvDayChai.setText("☕ Chai: " + totalChai);
                    tvDayCoffee.setText("☕ Coffee: " + totalCoffee);
                    tvDayTotal.setText(String.format(Locale.getDefault(), "💰 ₹%.0f", totalAmount));
                } else {
                    cardDaySummary.setVisibility(View.GONE);
                    rvDayEntries.setVisibility(View.GONE);
                    tvNoEntries.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(String error) {
                cardDaySummary.setVisibility(View.GONE);
                rvDayEntries.setVisibility(View.GONE);
                tvNoEntries.setVisibility(View.VISIBLE);
            }
        });
    }
}
