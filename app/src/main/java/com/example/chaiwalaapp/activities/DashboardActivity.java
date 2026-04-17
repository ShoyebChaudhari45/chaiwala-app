package com.example.chaiwalaapp.activities;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Animatable;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.airbnb.lottie.LottieAnimationView;
import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.adapters.EntryAdapter;
import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.repository.FirebaseRepository;
import com.example.chaiwalaapp.utils.Constants;
import com.example.chaiwalaapp.utils.DateUtils;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import androidx.lifecycle.MutableLiveData;

public class DashboardActivity extends AppCompatActivity {

    // ── Views ──
    private TextView tvWelcome, tvRole, tvStreak, tvChaiCount, tvCoffeeCount, tvTotalAmount;
    private TextView tvTodayDate, tvCurrentPrices, tvEntryCount;
    private TextView tvWeekRange, tvWeeklyChai, tvWeeklyCoffee, tvWeeklyTotal;
    private CardView cardAddEntry, cardCalendar, cardReports, cardHistory, cardSettings, cardWeekly;
    private LinearLayout weeklyBarsContainer;
    private RecyclerView rvTodayEntries;
    private LinearLayout layoutEmpty;
    private ImageView btnLogout, imgChaiAnim, imgCoffeeAnim;
    private ExtendedFloatingActionButton fabAddEntry;
    private SwipeRefreshLayout swipeRefresh;
    private LottieAnimationView lottieEmpty;

    // ── Data ──
    private FirebaseRepository repo;
    private EntryAdapter adapter;
    private ListenerRegistration entriesListener;
    private final MutableLiveData<List<Entry>> todayEntriesLive = new MutableLiveData<>();
    private double chaiPrice, coffeePrice;

    // ── Saved state for undo-delete ──
    private Entry deletedEntry;
    private int deletedPosition;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        repo = FirebaseRepository.getInstance(this);

        initViews();
        setupUserInfo();
        setupClickListeners();
        setupRecyclerView();
        setupSwipeToDelete();
        setupPullToRefresh();
        loadPrices();
        setupEntriesObserver();

        // Animate UI entrance
        animateEntrance();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPrices();
        attachEntriesListener();
        loadWeeklyStats();
        startDrinkAnimations();
        animateFab();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (entriesListener != null) entriesListener.remove();
    }

    // ─────────────────────────────────────────
    //   INIT
    // ─────────────────────────────────────────

    private void initViews() {
        tvWelcome          = findViewById(R.id.tvWelcome);
        tvRole             = findViewById(R.id.tvRole);
        tvStreak           = findViewById(R.id.tvStreak);
        tvChaiCount        = findViewById(R.id.tvChaiCount);
        tvCoffeeCount      = findViewById(R.id.tvCoffeeCount);
        tvTotalAmount      = findViewById(R.id.tvTotalAmount);
        tvTodayDate        = findViewById(R.id.tvTodayDate);
        tvCurrentPrices    = findViewById(R.id.tvCurrentPrices);
        tvEntryCount       = findViewById(R.id.tvEntryCount);
        tvWeekRange        = findViewById(R.id.tvWeekRange);
        tvWeeklyChai       = findViewById(R.id.tvWeeklyChai);
        tvWeeklyCoffee     = findViewById(R.id.tvWeeklyCoffee);
        tvWeeklyTotal      = findViewById(R.id.tvWeeklyTotal);
        weeklyBarsContainer= findViewById(R.id.weeklyBarsContainer);
        cardAddEntry       = findViewById(R.id.cardAddEntry);
        cardCalendar       = findViewById(R.id.cardCalendar);
        cardReports        = findViewById(R.id.cardReports);
        cardHistory        = findViewById(R.id.cardHistory);
        cardSettings       = findViewById(R.id.cardSettings);
        cardWeekly         = findViewById(R.id.cardWeekly);
        rvTodayEntries     = findViewById(R.id.rvTodayEntries);
        layoutEmpty        = findViewById(R.id.layoutEmpty);
        btnLogout          = findViewById(R.id.btnLogout);
        imgChaiAnim        = findViewById(R.id.imgChaiAnim);
        imgCoffeeAnim      = findViewById(R.id.imgCoffeeAnim);
        fabAddEntry        = findViewById(R.id.fabAddEntry);
        swipeRefresh       = findViewById(R.id.swipeRefresh);
        lottieEmpty        = findViewById(R.id.lottieEmpty);
    }

    private void setupUserInfo() {
        SharedPreferences prefs = getSharedPreferences(Constants.PREFS_NAME, MODE_PRIVATE);
        String name = prefs.getString(Constants.PREF_USER_NAME, "User");
        String role = prefs.getString(Constants.PREF_USER_ROLE, "");

        tvWelcome.setText(getString(R.string.welcome_user, name));
        tvTodayDate.setText("📅 " + DateUtils.formatForDisplay(DateUtils.getTodayDate()));

        String roleDisplay;
        switch (role) {
            case Constants.ROLE_ADMIN:      roleDisplay = "👑 Admin"; break;
            case Constants.ROLE_OFFICE_BOY: roleDisplay = "📋 Office Boy"; break;
            case Constants.ROLE_VENDOR:     roleDisplay = "🍵 Vendor"; break;
            default:                        roleDisplay = role;
        }
        tvRole.setText(roleDisplay);

        // Hide add entry for vendor
        if (Constants.ROLE_VENDOR.equals(role)) {
            cardAddEntry.setVisibility(View.GONE);
            fabAddEntry.setVisibility(View.GONE);
        }
    }

    // ─────────────────────────────────────────
    //   CLICK LISTENERS
    // ─────────────────────────────────────────

    private void setupClickListeners() {
        cardAddEntry.setOnClickListener(v -> openAddEntry());
        fabAddEntry.setOnClickListener(v -> openAddEntry());

        cardCalendar.setOnClickListener(v ->
                startActivity(new Intent(this, CalendarActivity.class)));
        cardReports.setOnClickListener(v ->
                startActivity(new Intent(this, ReportsActivity.class)));
        cardHistory.setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));
        cardSettings.setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));

        btnLogout.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.btn_logout)
                        .setMessage(R.string.logout_confirm)
                        .setPositiveButton(R.string.yes, (d, w) -> {
                            repo.logoutUser(this);
                            startActivity(new Intent(this, LoginActivity.class));
                            finish();
                        })
                        .setNegativeButton(R.string.no, null)
                        .show());
    }

    private void openAddEntry() {
        startActivity(new Intent(this, AddEntryActivity.class));
        overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.fade_out);
    }

    // ─────────────────────────────────────────
    //   RECYCLER + SWIPE-TO-DELETE
    // ─────────────────────────────────────────

    private void setupRecyclerView() {
        adapter = new EntryAdapter(entry -> {
            Intent intent = new Intent(this, AddEntryActivity.class);
            intent.putExtra(Constants.EXTRA_ENTRY_ID, entry.getId());
            intent.putExtra(Constants.EXTRA_DATE, entry.getDate());
            startActivity(intent);
        });
        rvTodayEntries.setLayoutManager(new LinearLayoutManager(this));
        rvTodayEntries.setAdapter(adapter);
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback swipeCallback =
                new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {

            @Override
            public boolean onMove(RecyclerView rv, RecyclerView.ViewHolder vh,
                                  RecyclerView.ViewHolder target) { return false; }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;

                deletedEntry    = adapter.getEntries().get(pos);
                deletedPosition = pos;

                // Remove from adapter
                List<Entry> mutable = new ArrayList<>(adapter.getEntries());
                mutable.remove(pos);
                adapter.setEntries(mutable);

                // Update counters immediately
                recalculateTotals(mutable);

                // Show undo snackbar
                View rootView = findViewById(android.R.id.content);
                Snackbar.make(rootView, "Entry deleted", Snackbar.LENGTH_LONG)
                        .setAction("UNDO", v -> {
                            // Restore
                            List<Entry> restored = new ArrayList<>(adapter.getEntries());
                            restored.add(deletedPosition, deletedEntry);
                            adapter.setEntries(restored);
                            recalculateTotals(restored);
                            deletedEntry = null;
                        })
                        .addCallback(new Snackbar.Callback() {
                            @Override
                            public void onDismissed(Snackbar sb, int event) {
                                if (event != DISMISS_EVENT_ACTION && deletedEntry != null) {
                                    // Permanently delete from Firestore
                                    repo.deleteEntry(deletedEntry.getId(), new FirebaseRepository.EntryCallback() {
                                        @Override public void onSuccess(String id) { deletedEntry = null; }
                                        @Override public void onFailure(String error) {
                                            Snackbar.make(rootView, "Delete failed: " + error, Snackbar.LENGTH_SHORT).show();
                                        }
                                    });
                                }
                            }
                        })
                        .setActionTextColor(getResources().getColor(R.color.primary, getTheme()))
                        .show();
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(rvTodayEntries);
    }

    // ─────────────────────────────────────────
    //   PULL-TO-REFRESH
    // ─────────────────────────────────────────

    private void setupPullToRefresh() {
        swipeRefresh.setColorSchemeResources(R.color.primary, R.color.secondary, R.color.accent);
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.bg_card);
        swipeRefresh.setOnRefreshListener(() -> {
            loadPrices();
            loadWeeklyStats();
            attachEntriesListener();
            // Stop spinner after a moment (real data comes from listener)
            swipeRefresh.postDelayed(() -> swipeRefresh.setRefreshing(false), 1500);
        });
    }

    // ─────────────────────────────────────────
    //   DATA LOADING
    // ─────────────────────────────────────────

    private void loadPrices() {
        chaiPrice   = repo.getCachedChaiPrice(this);
        coffeePrice = repo.getCachedCoffeePrice(this);
        tvCurrentPrices.setText(String.format(Locale.getDefault(),
                "🍵 ₹%.0f  ☕ ₹%.0f", chaiPrice, coffeePrice));
    }

    private void setupEntriesObserver() {
        todayEntriesLive.observe(this, entries -> {
            if (entries != null && !entries.isEmpty()) {
                adapter.setEntries(entries);
                rvTodayEntries.setVisibility(View.VISIBLE);
                layoutEmpty.setVisibility(View.GONE);
                recalculateTotals(entries);

                // Entry count badge
                tvEntryCount.setText(entries.size() + " entries");
                tvEntryCount.setVisibility(View.VISIBLE);
            } else {
                adapter.setEntries(null);
                rvTodayEntries.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.VISIBLE);
                if (lottieEmpty != null) lottieEmpty.playAnimation();
                tvEntryCount.setVisibility(View.GONE);
                animateCounterTo(tvChaiCount, 0);
                animateCounterTo(tvCoffeeCount, 0);
                tvTotalAmount.setText("₹0");
            }
        });
    }

    private void attachEntriesListener() {
        if (entriesListener != null) entriesListener.remove();
        String today = DateUtils.getTodayDate();
        entriesListener = repo.listenTodayEntries(today, todayEntriesLive);
    }

    private void recalculateTotals(List<Entry> entries) {
        int totalChai = 0, totalCoffee = 0;
        double totalAmount = 0;
        for (Entry e : entries) {
            totalChai    += e.getChaiCount();
            totalCoffee  += e.getCoffeeCount();
            totalAmount  += e.getTotalAmount();
        }
        final int fc = totalChai, fco = totalCoffee;
        final double fa = totalAmount;
        animateCounterTo(tvChaiCount, fc);
        animateCounterTo(tvCoffeeCount, fco);
        animateAmountTo(tvTotalAmount, fa);
    }

    // ─────────────────────────────────────────
    //   WEEKLY STATS
    // ─────────────────────────────────────────

    private void loadWeeklyStats() {
        String month = DateUtils.getCurrentMonth();
        repo.getEntriesForMonth(month, new FirebaseRepository.EntriesCallback() {
            @Override
            public void onSuccess(List<Entry> entries) {
                buildWeeklyView(entries);
            }
            @Override
            public void onFailure(String error) { /* silent */ }
        });
    }

    private void buildWeeklyView(List<Entry> allEntries) {
        // Build last 7 days
        Calendar cal = Calendar.getInstance();
        String[] last7Dates = new String[7];
        String[] dayLabels  = new String[]{"Su","Mo","Tu","We","Th","Fr","Sa"};
        Calendar dayCal = (Calendar) cal.clone();

        for (int i = 6; i >= 0; i--) {
            last7Dates[i] = DateUtils.formatDate(
                    dayCal.get(Calendar.YEAR),
                    dayCal.get(Calendar.MONTH),
                    dayCal.get(Calendar.DAY_OF_MONTH));
            if (i > 0) dayCal.add(Calendar.DAY_OF_MONTH, -1);
        }

        // Map date -> chai+coffee
        int[] dailyChai   = new int[7];
        int[] dailyCoffee = new int[7];
        for (Entry e : allEntries) {
            for (int i = 0; i < 7; i++) {
                if (last7Dates[i].equals(e.getDate())) {
                    dailyChai[i]   += e.getChaiCount();
                    dailyCoffee[i] += e.getCoffeeCount();
                }
            }
        }

        int weekChai = 0, weekCoffee = 0;
        double weekAmount = 0;
        int streak = 0;
        for (int i = 0; i < 7; i++) {
            weekChai   += dailyChai[i];
            weekCoffee += dailyCoffee[i];
        }
        weekAmount = weekChai * chaiPrice + weekCoffee * coffeePrice;

        // Streak: count consecutive days from today backwards that have entries
        for (int i = 6; i >= 0; i--) {
            if (dailyChai[i] > 0 || dailyCoffee[i] > 0) streak++;
            else break;
        }

        // Build mini bar chart
        weeklyBarsContainer.removeAllViews();
        int maxVal = 1;
        for (int i = 0; i < 7; i++) {
            int total = dailyChai[i] + dailyCoffee[i];
            if (total > maxVal) maxVal = total;
        }

        final String today = DateUtils.getTodayDate();
        final int maxBarHeight = dpToPx(52);
        final int minBarHeight = dpToPx(6);

        for (int i = 0; i < 7; i++) {
            final int idx = i;
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.CENTER_HORIZONTAL);
            LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(
                    0, android.view.ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            colParams.setMargins(4, 0, 4, 0);
            col.setLayoutParams(colParams);

            boolean isToday = last7Dates[i].equals(today);
            boolean hasData = dailyChai[i] + dailyCoffee[i] > 0;

            // Rounded bar background drawable
            android.graphics.drawable.GradientDrawable barBg = new android.graphics.drawable.GradientDrawable();
            barBg.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            barBg.setCornerRadius(dpToPx(6));
            if (isToday) {
                barBg.setColors(new int[]{
                        getResources().getColor(R.color.accent, getTheme()),
                        getResources().getColor(R.color.primary, getTheme())});
                barBg.setOrientation(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM);
            } else if (hasData) {
                barBg.setColors(new int[]{
                        getResources().getColor(R.color.secondary_light, getTheme()),
                        getResources().getColor(R.color.secondary, getTheme())});
                barBg.setOrientation(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM);
            } else {
                barBg.setColor(getResources().getColor(R.color.divider, getTheme()));
            }

            // Bar view — animate height from 0 to target
            View bar = new View(this);
            final int targetHeight = (dailyChai[i] + dailyCoffee[i]) > 0
                    ? (int) (((float)(dailyChai[i] + dailyCoffee[i]) / maxVal) * maxBarHeight)
                    : minBarHeight;
            LinearLayout.LayoutParams barParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, minBarHeight);
            barParams.setMargins(0, 0, 0, dpToPx(4));
            bar.setLayoutParams(barParams);
            bar.setBackground(barBg);

            // Animate bar height on visibility
            bar.post(() -> {
                ValueAnimator anim = ValueAnimator.ofInt(minBarHeight, targetHeight);
                anim.setDuration(500);
                anim.setStartDelay(idx * 60L);
                anim.setInterpolator(new DecelerateInterpolator(1.5f));
                anim.addUpdateListener(va -> {
                    LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) bar.getLayoutParams();
                    lp.height = (int) va.getAnimatedValue();
                    bar.setLayoutParams(lp);
                });
                anim.start();
            });

            // Day label
            TextView label = new TextView(this);
            Calendar dc2 = Calendar.getInstance();
            dc2.setTime(new java.util.Date());
            dc2.add(Calendar.DAY_OF_MONTH, -(6 - i));
            label.setText(dayLabels[dc2.get(Calendar.DAY_OF_WEEK) - 1]);
            label.setTextSize(9);
            label.setGravity(android.view.Gravity.CENTER);
            label.setTextColor(getResources().getColor(
                    isToday ? R.color.primary : R.color.text_hint, getTheme()));
            label.setTypeface(null, isToday
                    ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            label.setLayoutParams(labelParams);

            col.addView(bar);
            col.addView(label);
            weeklyBarsContainer.addView(col);
        }

        // Update weekly summary texts
        final int fwc = weekChai, fwco = weekCoffee;
        final double fwa = weekAmount;
        final int fStreak = streak;
        runOnUiThread(() -> {
            tvWeeklyChai.setText(fwc + " chai");
            tvWeeklyCoffee.setText(fwco + " coffee");
            tvWeeklyTotal.setText(String.format(Locale.getDefault(), "₹%.0f", fwa));
            tvWeekRange.setText("7 days");
            cardWeekly.setVisibility(View.VISIBLE);

            // Streak badge
            if (fStreak >= 2) {
                tvStreak.setText("🔥 " + fStreak + " day streak");
                tvStreak.setVisibility(View.VISIBLE);
            } else {
                tvStreak.setVisibility(View.GONE);
            }
        });
    }

    private int dpToPx(int dp) {
        return (int)(dp * getResources().getDisplayMetrics().density);
    }

    // ─────────────────────────────────────────
    //   ANIMATIONS
    // ─────────────────────────────────────────

    private void startDrinkAnimations() {
        try {
            if (imgChaiAnim != null && imgChaiAnim.getDrawable() instanceof Animatable) {
                ((Animatable) imgChaiAnim.getDrawable()).start();
            }
        } catch (Exception e) {
            android.util.Log.w("DashboardActivity", "Chai animation error: " + e.getMessage());
        }
        try {
            if (imgCoffeeAnim != null && imgCoffeeAnim.getDrawable() instanceof Animatable) {
                ((Animatable) imgCoffeeAnim.getDrawable()).start();
            }
        } catch (Exception e) {
            android.util.Log.w("DashboardActivity", "Coffee animation error: " + e.getMessage());
        }
    }

    private void animateFab() {
        if (fabAddEntry == null || fabAddEntry.getVisibility() != View.VISIBLE) return;
        fabAddEntry.setScaleX(0f);
        fabAddEntry.setScaleY(0f);
        fabAddEntry.setAlpha(0f);
        fabAddEntry.animate()
                .scaleX(1f).scaleY(1f).alpha(1f)
                .setDuration(400)
                .setStartDelay(300)
                .setInterpolator(new OvershootInterpolator(1.5f))
                .start();
    }

    /** Modern staggered entrance: stat cards scale in, action cards slide up */
    private void animateEntrance() {
        // Stat cards: scale+fade in with stagger
        int[] statCards = {R.id.cardChai, R.id.cardCoffee, R.id.cardTotal};
        for (int i = 0; i < statCards.length; i++) {
            View v = findViewById(statCards[i]);
            if (v == null) continue;
            v.setScaleX(0.6f); v.setScaleY(0.6f); v.setAlpha(0f);
            final int delay = 80 + i * 80;
            v.postDelayed(() -> v.animate()
                    .scaleX(1f).scaleY(1f).alpha(1f)
                    .setDuration(380)
                    .setInterpolator(new OvershootInterpolator(1.2f))
                    .start(), delay);
        }

        // Action cards: slide up with stagger
        int[] actionCards = {R.id.cardAddEntry, R.id.cardCalendar, R.id.cardReports,
                             R.id.cardHistory, R.id.cardSettings};
        for (int i = 0; i < actionCards.length; i++) {
            View v = findViewById(actionCards[i]);
            if (v == null) continue;
            v.setTranslationY(60f); v.setAlpha(0f);
            final int delay = 200 + i * 60;
            v.postDelayed(() -> v.animate()
                    .translationY(0f).alpha(1f)
                    .setDuration(350)
                    .setInterpolator(new DecelerateInterpolator(1.5f))
                    .start(), delay);
        }
    }

    /** Animate an integer counter from current value to target */
    private void animateCounterTo(TextView tv, int target) {
        int start = 0;
        try { start = Integer.parseInt(tv.getText().toString()); } catch (NumberFormatException ignored) {}
        final int from = start;
        ValueAnimator animator = ValueAnimator.ofInt(from, target);
        animator.setDuration(600);
        animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        animator.addUpdateListener(a -> tv.setText(String.valueOf(a.getAnimatedValue())));
        animator.start();
    }

    /** Animate amount from current to target */
    private void animateAmountTo(TextView tv, double target) {
        double start = 0;
        try {
            String cur = tv.getText().toString().replace("₹","").replace(",","").trim();
            start = Double.parseDouble(cur);
        } catch (NumberFormatException ignored) {}
        final double from = start;
        ValueAnimator animator = ValueAnimator.ofFloat((float)from, (float)target);
        animator.setDuration(600);
        animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        animator.addUpdateListener(a ->
                tv.setText(String.format(Locale.getDefault(), "₹%.0f",
                        ((Number)a.getAnimatedValue()).floatValue())));
        animator.start();
    }
}
