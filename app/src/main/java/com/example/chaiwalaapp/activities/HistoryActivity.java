package com.example.chaiwalaapp.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.adapters.EntryAdapter;
import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.DateUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private MaterialButton btnFilterAll, btnFilterDate, btnFilterMonth;
    private RecyclerView rvHistory;
    private LinearLayout layoutEmpty;
    private ProgressBar progressHistory;
    private EditText etSearch;
    private TextView tvResultCount;

    private FirebaseRepository repo;
    private EntryAdapter adapter;

    // Full list from Firestore — search filters from this
    private List<Entry> allEntries = new ArrayList<>();

    // For undo-delete
    private Entry deletedEntry;
    private int deletedPosition;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        repo = FirebaseRepository.getInstance(this);

        initViews();
        setupRecyclerView();
        setupSwipeToDelete();
        setupFilters();
        setupSearch();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Default: load all
        loadAllEntries();
    }

    private void initViews() {
        btnFilterAll   = findViewById(R.id.btnFilterAll);
        btnFilterDate  = findViewById(R.id.btnFilterDate);
        btnFilterMonth = findViewById(R.id.btnFilterMonth);
        rvHistory      = findViewById(R.id.rvHistory);
        layoutEmpty    = findViewById(R.id.layoutEmpty);
        progressHistory= findViewById(R.id.progressHistory);
        etSearch       = findViewById(R.id.etSearch);
        tvResultCount  = findViewById(R.id.tvResultCount);
    }

    private void setupRecyclerView() {
        adapter = new EntryAdapter(entry -> {
            // Click to view/edit
        });
        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        rvHistory.setAdapter(adapter);
        rvHistory.setLayoutAnimation(
                AnimationUtils.loadLayoutAnimation(this, R.anim.layout_stagger));
    }

    // ─── Swipe to delete with Undo ───

    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback swipe =
                new ItemTouchHelper.SimpleCallback(0,
                        ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {

            @Override
            public boolean onMove(RecyclerView rv, RecyclerView.ViewHolder vh,
                                  RecyclerView.ViewHolder target) { return false; }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;

                deletedEntry    = adapter.getEntries().get(pos);
                deletedPosition = pos;

                List<Entry> mutable = new ArrayList<>(adapter.getEntries());
                mutable.remove(pos);
                adapter.setEntries(mutable);
                updateResultCount(mutable.size());

                Snackbar.make(rvHistory, "Entry deleted", Snackbar.LENGTH_LONG)
                        .setAction("UNDO", v -> {
                            List<Entry> restored = new ArrayList<>(adapter.getEntries());
                            restored.add(deletedPosition, deletedEntry);
                            adapter.setEntries(restored);
                            updateResultCount(restored.size());
                            deletedEntry = null;
                        })
                        .addCallback(new Snackbar.Callback() {
                            @Override public void onDismissed(Snackbar sb, int event) {
                                if (event != DISMISS_EVENT_ACTION && deletedEntry != null) {
                                    repo.deleteEntry(deletedEntry.getId(),
                                            new FirebaseRepository.EntryCallback() {
                                        @Override public void onSuccess(String id) {
                                            // Also remove from master list
                                            allEntries.removeIf(e -> e.getId().equals(id));
                                            deletedEntry = null;
                                        }
                                        @Override public void onFailure(String error) {
                                            Toast.makeText(HistoryActivity.this,
                                                    "Delete failed", Toast.LENGTH_SHORT).show();
                                        }
                                    });
                                }
                            }
                        })
                        .setActionTextColor(getResources().getColor(R.color.primary, getTheme()))
                        .show();
            }
        };
        new ItemTouchHelper(swipe).attachToRecyclerView(rvHistory);
    }

    // ─── Search ───

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                filterEntries(s.toString().trim());
            }
        });
    }

    private void filterEntries(String query) {
        if (query.isEmpty()) {
            showEntries(allEntries);
            return;
        }
        String lower = query.toLowerCase(Locale.getDefault());
        List<Entry> filtered = new ArrayList<>();
        for (Entry e : allEntries) {
            boolean matchName  = e.getCreatedByName() != null
                    && e.getCreatedByName().toLowerCase(Locale.getDefault()).contains(lower);
            boolean matchDate  = e.getDate() != null && e.getDate().contains(lower);
            boolean matchNotes = e.getNotes() != null
                    && e.getNotes().toLowerCase(Locale.getDefault()).contains(lower);
            boolean matchChai  = String.valueOf(e.getChaiCount()).contains(lower);
            boolean matchCoffee= String.valueOf(e.getCoffeeCount()).contains(lower);
            if (matchName || matchDate || matchNotes || matchChai || matchCoffee) {
                filtered.add(e);
            }
        }
        showEntries(filtered);
    }

    // ─── Filters ───

    private void setupFilters() {
        btnFilterAll.setOnClickListener(v -> {
            etSearch.setText("");
            loadAllEntries();
        });

        btnFilterDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, day) -> {
                String date = DateUtils.formatDate(year, month, day);
                loadEntriesByDate(date);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        btnFilterMonth.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(this, (view, year, month, day) -> {
                String monthStr = DateUtils.formatMonth(year, month);
                loadEntriesByMonth(monthStr);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 1).show();
        });
    }

    // ─── Data Loading ───

    private void loadAllEntries() {
        setLoading(true);
        repo.getAllEntries(new FirebaseRepository.EntriesCallback() {
            @Override public void onSuccess(List<Entry> entries) {
                setLoading(false);
                allEntries = entries != null ? entries : new ArrayList<>();
                filterEntries(etSearch.getText().toString().trim());
            }
            @Override public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(HistoryActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadEntriesByDate(String date) {
        setLoading(true);
        repo.getEntriesForDate(date, new FirebaseRepository.EntriesCallback() {
            @Override public void onSuccess(List<Entry> entries) {
                setLoading(false);
                allEntries = entries != null ? entries : new ArrayList<>();
                filterEntries(etSearch.getText().toString().trim());
            }
            @Override public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(HistoryActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void loadEntriesByMonth(String month) {
        setLoading(true);
        repo.getEntriesForMonth(month, new FirebaseRepository.EntriesCallback() {
            @Override public void onSuccess(List<Entry> entries) {
                setLoading(false);
                allEntries = entries != null ? entries : new ArrayList<>();
                filterEntries(etSearch.getText().toString().trim());
            }
            @Override public void onFailure(String error) {
                setLoading(false);
                Toast.makeText(HistoryActivity.this, error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ─── UI Helpers ───

    private void showEntries(List<Entry> entries) {
        if (entries != null && !entries.isEmpty()) {
            adapter.setEntries(entries);
            rvHistory.scheduleLayoutAnimation();
            rvHistory.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        } else {
            adapter.setEntries(null);
            rvHistory.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        }
        updateResultCount(entries != null ? entries.size() : 0);
    }

    private void updateResultCount(int count) {
        if (count > 0) {
            tvResultCount.setText(count + " " + (count == 1 ? "entry" : "entries"));
            tvResultCount.setVisibility(View.VISIBLE);
        } else {
            tvResultCount.setVisibility(View.GONE);
        }
    }

    private void setLoading(boolean loading) {
        progressHistory.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}
