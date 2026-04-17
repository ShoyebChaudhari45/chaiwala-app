package com.example.chaiwalaapp.activities;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.Constants;
import com.example.chaiwalaapp.utils.DateUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Calendar;
import java.util.Locale;

public class AddEntryActivity extends AppCompatActivity {

    private TextInputEditText etDate, etChaiCount, etCoffeeCount, etNotes;
    private TextView tvTotalAmount, tvTitle;
    private MaterialButton btnSaveEntry;
    private ProgressBar progressSave;

    private FirebaseRepository repo;
    private double chaiPrice, coffeePrice;
    private String selectedDate;
    private String editEntryId = null; // null = add new, non-null = editing
    private boolean isEditing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_entry);

        repo = FirebaseRepository.getInstance(this);

        initViews();
        loadPrices();
        setupDatePicker();
        setupCalculation();

        // Check if editing
        editEntryId = getIntent().getStringExtra(Constants.EXTRA_ENTRY_ID);
        String dateFromIntent = getIntent().getStringExtra(Constants.EXTRA_DATE);

        if (editEntryId != null) {
            isEditing = true;
            tvTitle.setText(R.string.edit_entry_title);
            btnSaveEntry.setText(R.string.btn_update_entry);
            if (dateFromIntent != null) {
                selectedDate = dateFromIntent;
                etDate.setText(DateUtils.formatForDisplay(selectedDate));
            }
            loadExistingEntry();
        } else {
            selectedDate = DateUtils.getTodayDate();
            etDate.setText(DateUtils.formatForDisplay(selectedDate));
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSaveEntry.setOnClickListener(v -> saveEntry());
    }

    private void initViews() {
        tvTitle = findViewById(R.id.tvTitle);
        etDate = findViewById(R.id.etDate);
        etChaiCount = findViewById(R.id.etChaiCount);
        etCoffeeCount = findViewById(R.id.etCoffeeCount);
        etNotes = findViewById(R.id.etNotes);
        tvTotalAmount = findViewById(R.id.tvTotalAmount);
        btnSaveEntry = findViewById(R.id.btnSaveEntry);
        progressSave = findViewById(R.id.progressSave);
    }

    private void loadPrices() {
        chaiPrice = repo.getCachedChaiPrice(this);
        coffeePrice = repo.getCachedCoffeePrice(this);
    }

    private void setupDatePicker() {
        etDate.setOnClickListener(v -> {
            int[] components = DateUtils.parseDateComponents(selectedDate);
            DatePickerDialog picker = new DatePickerDialog(this,
                    (view, year, month, dayOfMonth) -> {
                        selectedDate = DateUtils.formatDate(year, month, dayOfMonth);
                        etDate.setText(DateUtils.formatForDisplay(selectedDate));
                    },
                    components[0], components[1], components[2]);
            picker.show();
        });
    }

    private void setupCalculation() {
        TextWatcher calcWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                calculateTotal();
            }
        };

        etChaiCount.addTextChangedListener(calcWatcher);
        etCoffeeCount.addTextChangedListener(calcWatcher);
    }

    private void calculateTotal() {
        int chai = parseCount(etChaiCount);
        int coffee = parseCount(etCoffeeCount);
        double total = (chai * chaiPrice) + (coffee * coffeePrice);
        tvTotalAmount.setText(String.format(Locale.getDefault(), "Total: ₹%.2f", total));
    }

    private int parseCount(TextInputEditText et) {
        try {
            String text = et.getText() != null ? et.getText().toString().trim() : "0";
            return text.isEmpty() ? 0 : Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void loadExistingEntry() {
        repo.getEntriesForDate(selectedDate, new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(java.util.List<Entry> entries) {
                for (Entry e : entries) {
                    if (e.getId().equals(editEntryId)) {
                        etChaiCount.setText(String.valueOf(e.getChaiCount()));
                        etCoffeeCount.setText(String.valueOf(e.getCoffeeCount()));
                        if (e.getNotes() != null) etNotes.setText(e.getNotes());
                        calculateTotal();
                        break;
                    }
                }
            }

            @Override
            public void onFailure(String error) {
                // ignore, let user enter data
            }
        });
    }

    private void saveEntry() {
        int chaiCount = parseCount(etChaiCount);
        int coffeeCount = parseCount(etCoffeeCount);

        if (chaiCount == 0 && coffeeCount == 0) {
            // Shake both input fields to signal error
            Animation shake = AnimationUtils.loadAnimation(this, R.anim.shake);
            etChaiCount.startAnimation(shake);
            etCoffeeCount.startAnimation(shake);
            Toast.makeText(this, "Please enter at least one chai or coffee count",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        double totalAmount = (chaiCount * chaiPrice) + (coffeeCount * coffeePrice);
        String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";

        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        String uid = prefs.getString(Constants.PREF_USER_UID, "");
        String userName = prefs.getString(Constants.PREF_USER_NAME, "");

        Entry entry = new Entry(selectedDate, chaiCount, coffeeCount, totalAmount,
                notes, uid, userName);

        setLoading(true);

        if (isEditing && editEntryId != null) {
            repo.updateEntry(editEntryId, entry, new FirebaseRepository.EntryCallback() {
                @Override
                public void onSuccess(String entryId) {
                    setLoading(false);
                    Toast.makeText(AddEntryActivity.this, R.string.entry_updated, Toast.LENGTH_SHORT).show();
                    // Smooth exit
                    finish();
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.slide_out_right);
                }

                @Override
                public void onFailure(String error) {
                    setLoading(false);
                    Toast.makeText(AddEntryActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                }
            });
        } else {
            // Check for duplicate
            repo.checkEntryExists(selectedDate, (exists, existingId) -> {
                if (exists) {
                    new AlertDialog.Builder(AddEntryActivity.this)
                            .setTitle("Entry Exists")
                            .setMessage(R.string.duplicate_warning)
                            .setPositiveButton(R.string.yes, (d, w) -> {
                                repo.updateEntry(existingId, entry, new FirebaseRepository.EntryCallback() {
                                    @Override
                                    public void onSuccess(String id) {
                                        setLoading(false);
                                        Toast.makeText(AddEntryActivity.this, R.string.entry_updated, Toast.LENGTH_SHORT).show();
                                        finish();
                                    }

                                    @Override
                                    public void onFailure(String error) {
                                        setLoading(false);
                                        Toast.makeText(AddEntryActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
                                    }
                                });
                            })
                            .setNegativeButton("Add Anyway", (d, w) -> {
                                addNewEntry(entry);
                            })
                            .setNeutralButton(R.string.cancel, (d, w) -> setLoading(false))
                            .setOnCancelListener(d -> setLoading(false))  // handles back-press dismiss
                            .show();
                } else {
                    addNewEntry(entry);
                }
            });
        }
    }

    private void addNewEntry(Entry entry) {
        repo.addEntry(entry, new FirebaseRepository.EntryCallback() {
            @Override
            public void onSuccess(String entryId) {
                setLoading(false);
                Toast.makeText(AddEntryActivity.this, R.string.entry_saved, Toast.LENGTH_SHORT).show();
                // Smooth exit back to dashboard
                finish();
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.slide_out_right);
            }

            @Override
            public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(AddEntryActivity.this, "Error: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean loading) {
        progressSave.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSaveEntry.setEnabled(!loading);
    }
}
