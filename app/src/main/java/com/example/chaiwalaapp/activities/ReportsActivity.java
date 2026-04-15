package com.example.chaiwalaapp.activities;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.adapters.EntryAdapter;
import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.DateUtils;
import com.example.chaiwalaapp.utils.ExportUtils;
import com.example.chaiwalaapp.utils.ShareUtils;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;

import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

public class ReportsActivity extends AppCompatActivity {

    private MaterialButtonToggleGroup toggleReportType;
    private MaterialButton btnDaily, btnMonthly, btnSelectPeriod;
    private MaterialButton btnExportPdf, btnExportCsv, btnShareWhatsApp;
    private CardView cardSummary, cardChart;
    private TextView tvReportPeriod, tvReportChai, tvReportCoffee, tvReportTotal;
    private BarChart barChart;
    private RecyclerView rvReportEntries;
    private LinearLayout layoutExport;
    private ProgressBar progressReport;

    private FirebaseRepository repo;
    private EntryAdapter adapter;
    private boolean isDaily = true;
    private String selectedDate;
    private String selectedMonth;
    private List<Entry> currentEntries = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reports);

        repo = FirebaseRepository.getInstance(this);

        initViews();
        setupToggle();
        setupRecyclerView();
        setupExportButtons();

        selectedDate = DateUtils.getTodayDate();
        selectedMonth = DateUtils.getCurrentMonth();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnSelectPeriod.setOnClickListener(v -> {
            if (isDaily) {
                showDatePicker();
            } else {
                showMonthPicker();
            }
        });

        // Default: load today
        toggleReportType.check(R.id.btnDaily);
    }

    private void initViews() {
        toggleReportType = findViewById(R.id.toggleReportType);
        btnDaily = findViewById(R.id.btnDaily);
        btnMonthly = findViewById(R.id.btnMonthly);
        btnSelectPeriod = findViewById(R.id.btnSelectPeriod);
        btnExportPdf = findViewById(R.id.btnExportPdf);
        btnExportCsv = findViewById(R.id.btnExportCsv);
        btnShareWhatsApp = findViewById(R.id.btnShareWhatsApp);
        cardSummary = findViewById(R.id.cardSummary);
        cardChart = findViewById(R.id.cardChart);
        tvReportPeriod = findViewById(R.id.tvReportPeriod);
        tvReportChai = findViewById(R.id.tvReportChai);
        tvReportCoffee = findViewById(R.id.tvReportCoffee);
        tvReportTotal = findViewById(R.id.tvReportTotal);
        barChart = findViewById(R.id.barChart);
        rvReportEntries = findViewById(R.id.rvReportEntries);
        layoutExport = findViewById(R.id.layoutExport);
        progressReport = findViewById(R.id.progressReport);
    }

    private void setupToggle() {
        toggleReportType.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                isDaily = checkedId == R.id.btnDaily;
                btnSelectPeriod.setText(isDaily ? "Select Date" : "Select Month");
                cardChart.setVisibility(isDaily ? View.GONE : View.VISIBLE);

                if (isDaily) {
                    loadDailyReport(selectedDate);
                } else {
                    loadMonthlyReport(selectedMonth);
                }
            }
        });
    }

    private void setupRecyclerView() {
        adapter = new EntryAdapter();
        rvReportEntries.setLayoutManager(new LinearLayoutManager(this));
        rvReportEntries.setAdapter(adapter);
    }

    private void setupExportButtons() {
        btnExportPdf.setOnClickListener(v -> {
            if (currentEntries.isEmpty()) {
                Toast.makeText(this, R.string.no_data, Toast.LENGTH_SHORT).show();
                return;
            }
            String title = isDaily ?
                    "Daily Report - " + DateUtils.formatForDisplay(selectedDate) :
                    "Monthly Report - " + DateUtils.getMonthDisplayName(selectedMonth);
            String fileName = isDaily ?
                    "daily_report_" + selectedDate :
                    "monthly_report_" + selectedMonth;
            File file = ExportUtils.exportToPdf(this, currentEntries, title, fileName);
            if (file != null) {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("PDF Exported!")
                        .setMessage("Share this report?")
                        .setPositiveButton("Share", (d, w) -> ShareUtils.sharePdfFile(this, file))
                        .setNegativeButton("Close", null)
                        .show();
            }
        });

        btnExportCsv.setOnClickListener(v -> {
            if (currentEntries.isEmpty()) {
                Toast.makeText(this, R.string.no_data, Toast.LENGTH_SHORT).show();
                return;
            }
            String fileName = isDaily ?
                    "daily_report_" + selectedDate :
                    "monthly_report_" + selectedMonth;
            File file = ExportUtils.exportToCsv(this, currentEntries, fileName);
            if (file != null) {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("CSV Exported!")
                        .setMessage("Share this report?")
                        .setPositiveButton("Share", (d, w) -> ShareUtils.shareCsvFile(this, file))
                        .setNegativeButton("Close", null)
                        .show();
            }
        });

        btnShareWhatsApp.setOnClickListener(v -> {
            if (currentEntries.isEmpty()) return;

            int totalChai = 0, totalCoffee = 0;
            double totalAmount = 0;
            for (Entry e : currentEntries) {
                totalChai += e.getChaiCount();
                totalCoffee += e.getCoffeeCount();
                totalAmount += e.getTotalAmount();
            }

            if (isDaily) {
                ShareUtils.shareDailyReport(this, selectedDate, currentEntries);
            } else {
                // Get unique days count
                Map<String, Boolean> days = new HashMap<>();
                for (Entry e : currentEntries) days.put(e.getDate(), true);
                ShareUtils.shareMonthlyReport(this, selectedMonth,
                        totalChai, totalCoffee, totalAmount, days.size());
            }
        });
    }

    private void showDatePicker() {
        int[] c = DateUtils.parseDateComponents(selectedDate);
        new DatePickerDialog(this, (view, year, month, day) -> {
            selectedDate = DateUtils.formatDate(year, month, day);
            loadDailyReport(selectedDate);
        }, c[0], c[1], c[2]).show();
    }

    private void showMonthPicker() {
        // Simple month picker using DatePickerDialog
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, day) -> {
            selectedMonth = DateUtils.formatMonth(year, month);
            loadMonthlyReport(selectedMonth);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 1).show();
    }

    private void loadDailyReport(String date) {
        progressReport.setVisibility(View.VISIBLE);
        btnSelectPeriod.setText("📅 " + DateUtils.formatForDisplay(date));

        repo.getEntriesForDate(date, new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(List<Entry> entries) {
                progressReport.setVisibility(View.GONE);
                currentEntries = entries;
                displayReport(entries, DateUtils.formatForDisplay(date));
            }

            @Override
            public void onFailure(String error) {
                progressReport.setVisibility(View.GONE);
                Toast.makeText(ReportsActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadMonthlyReport(String month) {
        progressReport.setVisibility(View.VISIBLE);
        btnSelectPeriod.setText("📅 " + DateUtils.getMonthDisplayName(month));

        repo.getEntriesForMonth(month, new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(List<Entry> entries) {
                progressReport.setVisibility(View.GONE);
                currentEntries = entries;
                displayReport(entries, DateUtils.getMonthDisplayName(month));
                if (!entries.isEmpty()) {
                    setupChart(entries);
                    cardChart.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(String error) {
                progressReport.setVisibility(View.GONE);
                Toast.makeText(ReportsActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void displayReport(List<Entry> entries, String period) {
        if (entries.isEmpty()) {
            cardSummary.setVisibility(View.GONE);
            layoutExport.setVisibility(View.GONE);
            btnShareWhatsApp.setVisibility(View.GONE);
            adapter.setEntries(null);
            return;
        }

        cardSummary.setVisibility(View.VISIBLE);
        layoutExport.setVisibility(View.VISIBLE);
        btnShareWhatsApp.setVisibility(View.VISIBLE);

        tvReportPeriod.setText(period);

        int totalChai = 0, totalCoffee = 0;
        double totalAmount = 0;
        for (Entry e : entries) {
            totalChai += e.getChaiCount();
            totalCoffee += e.getCoffeeCount();
            totalAmount += e.getTotalAmount();
        }

        tvReportChai.setText(String.valueOf(totalChai));
        tvReportCoffee.setText(String.valueOf(totalCoffee));
        tvReportTotal.setText(String.format(Locale.getDefault(), "₹%.0f", totalAmount));

        adapter.setEntries(entries);
    }

    private void setupChart(List<Entry> entries) {
        // Group by date
        TreeMap<String, double[]> dailyData = new TreeMap<>();
        for (Entry e : entries) {
            double[] counts = dailyData.getOrDefault(e.getDate(), new double[]{0, 0});
            counts[0] += e.getChaiCount();
            counts[1] += e.getCoffeeCount();
            dailyData.put(e.getDate(), counts);
        }

        List<BarEntry> chaiEntries = new ArrayList<>();
        List<BarEntry> coffeeEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        int i = 0;
        for (Map.Entry<String, double[]> mapEntry : dailyData.entrySet()) {
            labels.add(DateUtils.getDayOfDate(mapEntry.getKey()));
            chaiEntries.add(new BarEntry(i, (float) mapEntry.getValue()[0]));
            coffeeEntries.add(new BarEntry(i, (float) mapEntry.getValue()[1]));
            i++;
        }

        BarDataSet chaiSet = new BarDataSet(chaiEntries, "Chai");
        chaiSet.setColor(Color.parseColor("#E67E22"));

        BarDataSet coffeeSet = new BarDataSet(coffeeEntries, "Coffee");
        coffeeSet.setColor(Color.parseColor("#6F4E37"));

        float barWidth = 0.35f;
        float barSpace = 0.05f;
        float groupSpace = 0.2f;

        BarData barData = new BarData(chaiSet, coffeeSet);
        barData.setBarWidth(barWidth);

        barChart.setData(barData);
        barChart.getDescription().setEnabled(false);
        barChart.setFitBars(false);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setCenterAxisLabels(true);

        if (dailyData.size() > 1) {
            barChart.groupBars(0f, groupSpace, barSpace);
        }

        barChart.animateY(800);
        barChart.invalidate();
    }
}
