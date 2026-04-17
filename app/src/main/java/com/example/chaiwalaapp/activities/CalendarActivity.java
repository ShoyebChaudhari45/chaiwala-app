package com.example.chaiwalaapp.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.CalendarView;
import android.widget.ProgressBar;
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
    private ProgressBar progressCalendar;
    private CardView cardDaySummary;
    private TextView tvSelectedDate, tvDayChai, tvDayCoffee, tvDayTotal;
    private TextView tvAddedByInfo, tvNoEntries, tvEntriesHeader;
    private View layoutNoEntries;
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
        calendarView     = findViewById(R.id.calendarView);
        progressCalendar = findViewById(R.id.progressCalendar);
        cardDaySummary   = findViewById(R.id.cardDaySummary);
        tvSelectedDate   = findViewById(R.id.tvSelectedDate);
        tvDayChai        = findViewById(R.id.tvDayChai);
        tvDayCoffee      = findViewById(R.id.tvDayCoffee);
        tvDayTotal       = findViewById(R.id.tvDayTotal);
        tvAddedByInfo    = findViewById(R.id.tvAddedByInfo);
        tvNoEntries      = findViewById(R.id.tvNoEntries);
        layoutNoEntries  = findViewById(R.id.layoutNoEntries);
        tvEntriesHeader  = findViewById(R.id.tvEntriesHeader);
        rvDayEntries     = findViewById(R.id.rvDayEntries);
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

        // Show loading
        progressCalendar.setVisibility(View.VISIBLE);
        cardDaySummary.setVisibility(View.GONE);
        layoutNoEntries.setVisibility(View.GONE);
        rvDayEntries.setVisibility(View.GONE);
        tvEntriesHeader.setVisibility(View.GONE);

        repo.getEntriesForDate(date, new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(List<Entry> entries) {
                progressCalendar.setVisibility(View.GONE);

                if (entries != null && !entries.isEmpty()) {
                    showDaySummary(date, entries);
                } else {
                    showEmptyState(date);
                }
            }

            @Override
            public void onFailure(String error) {
                progressCalendar.setVisibility(View.GONE);
                showEmptyState(date);
            }
        });
    }

    /** Show the full day details: stats + who added + entry list */
    private void showDaySummary(String date, List<Entry> entries) {
        // Calculate totals
        int totalChai = 0, totalCoffee = 0;
        double totalAmount = 0;
        for (Entry e : entries) {
            totalChai   += e.getChaiCount();
            totalCoffee += e.getCoffeeCount();
            totalAmount += e.getTotalAmount();
        }

        // Update stat boxes
        tvDayChai.setText(String.valueOf(totalChai));
        tvDayCoffee.setText(String.valueOf(totalCoffee));
        tvDayTotal.setText(String.format(Locale.getDefault(), "₹%.0f", totalAmount));

        // Build "added by" info string — one line per entry if multiple
        buildAddedByInfo(entries);

        // Show summary card
        cardDaySummary.setVisibility(View.VISIBLE);
        layoutNoEntries.setVisibility(View.GONE);

        // Show entries list
        adapter.setEntries(entries);
        tvEntriesHeader.setVisibility(View.VISIBLE);
        rvDayEntries.setVisibility(View.VISIBLE);
    }

    /** Compose a human-readable "added by" summary with notes */
    private void buildAddedByInfo(List<Entry> entries) {
        if (entries == null || entries.isEmpty()) {
            tvAddedByInfo.setText("—");
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);

            // Who added
            String name = (e.getCreatedByName() != null && !e.getCreatedByName().isEmpty())
                    ? e.getCreatedByName() : "Unknown";

            sb.append("👤 Added by: ").append(name);

            // Count detail
            sb.append("\n   🍵 Chai: ").append(e.getChaiCount())
              .append("  ☕ Coffee: ").append(e.getCoffeeCount())
              .append(String.format(Locale.getDefault(), "  💰 ₹%.0f", e.getTotalAmount()));

            // Notes if any
            if (e.getNotes() != null && !e.getNotes().isEmpty()) {
                sb.append("\n   📝 ").append(e.getNotes());
            }

            // Timestamp
            if (e.getTimestamp() != null) {
                java.util.Date d = e.getTimestamp().toDate();
                String timeStr = android.text.format.DateFormat.getTimeFormat(this).format(d);
                sb.append("\n   🕐 ").append(timeStr);
            }

            if (i < entries.size() - 1) {
                sb.append("\n\n");
            }
        }

        tvAddedByInfo.setText(sb.toString());
    }

    private void showEmptyState(String date) {
        cardDaySummary.setVisibility(View.GONE);
        rvDayEntries.setVisibility(View.GONE);
        tvEntriesHeader.setVisibility(View.GONE);
        layoutNoEntries.setVisibility(View.VISIBLE);
    }
}
