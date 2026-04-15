package com.example.chaiwalaapp.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.adapters.EntryAdapter;
import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.DateUtils;
import com.google.android.material.button.MaterialButton;

import java.util.Calendar;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private MaterialButton btnFilterAll, btnFilterDate, btnFilterMonth;
    private RecyclerView rvHistory;
    private LinearLayout layoutEmpty;
    private ProgressBar progressHistory;

    private FirebaseRepository repo;
    private EntryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        repo = FirebaseRepository.getInstance(this);

        initViews();
        setupRecyclerView();
        setupFilters();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Default: load all
        loadAllEntries();
    }

    private void initViews() {
        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterDate = findViewById(R.id.btnFilterDate);
        btnFilterMonth = findViewById(R.id.btnFilterMonth);
        rvHistory = findViewById(R.id.rvHistory);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        progressHistory = findViewById(R.id.progressHistory);
    }

    private void setupRecyclerView() {
        adapter = new EntryAdapter();
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(adapter);
    }

    private void setupFilters() {
        btnFilterAll.setOnClickListener(v -> loadAllEntries());

        btnFilterDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, day) -> {
                String date = DateUtils.formatDate(year, month, day);
                loadEntriesByDate(date);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        btnFilterMonth.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, day) -> {
                String monthStr = DateUtils.formatMonth(year, month);
                loadEntriesByMonth(monthStr);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 1).show();
        });
    }

    private void loadAllEntries() {
        setLoading(true);
        repo.getAllEntries(new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(List<Entry> entries) {
                setLoading(false);
                showEntries(entries);
            }

            @Override
            public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(HistoryActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadEntriesByDate(String date) {
        setLoading(true);
        repo.getEntriesForDate(date, new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(List<Entry> entries) {
                setLoading(false);
                showEntries(entries);
            }

            @Override
            public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(HistoryActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadEntriesByMonth(String month) {
        setLoading(true);
        repo.getEntriesForMonth(month, new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(List<Entry> entries) {
                setLoading(false);
                showEntries(entries);
            }

            @Override
            public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(HistoryActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showEntries(List<Entry> entries) {
        if (entries != null && !entries.isEmpty()) {
            adapter.setEntries(entries);
            rvHistory.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        } else {
            adapter.setEntries(null);
            rvHistory.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        }
    }

    private void setLoading(boolean loading) {
        progressHistory.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
