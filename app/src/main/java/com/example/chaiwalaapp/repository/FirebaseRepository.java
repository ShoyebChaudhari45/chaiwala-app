package com.example.chaiwalaapp.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.chaiwalaapp.models.Entry;
import com.example.chaiwalaapp.models.Prices;
import com.example.chaiwalaapp.models.User;
import com.example.chaiwalaapp.utils.Constants;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FirebaseRepository {

    private static final String TAG = "FirebaseRepository";
    private static FirebaseRepository instance;

    private final FirebaseFirestore db;
    private final FirebaseAuth auth;
    private final SharedPreferences prefs;
    private ListenerRegistration entriesListener;

    private FirebaseRepository(Context context) {
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        prefs = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE);

        // Enable offline persistence
        db.enableNetwork(); // already default, but ensure
    }

    public static synchronized FirebaseRepository getInstance(Context context) {
        if (instance == null) {
            instance = new FirebaseRepository(context.getApplicationContext());
        }
        return instance;
    }

    // ─────────────── AUTH ───────────────

    public interface AuthCallback {
        void onSuccess(User user);
        void onFailure(String error);
    }

    public void loginUser(String email, String password, Context context, AuthCallback callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    String uid = authResult.getUser().getUid();
                    fetchUserFromFirestore(uid, context, callback);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void registerUser(String email, String password, String name, String role,
                             Context context, AuthCallback callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> {
                    String uid = authResult.getUser().getUid();
                    User user = new User(uid, email, name, role);
                    db.collection(Constants.COLLECTION_USERS).document(uid)
                            .set(user)
                            .addOnSuccessListener(v -> {
                                saveUserToPrefs(user, context);
                                callback.onSuccess(user);
                            })
                            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    private void fetchUserFromFirestore(String uid, Context context, AuthCallback callback) {
        db.collection(Constants.COLLECTION_USERS).document(uid)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        User user = doc.toObject(User.class);
                        if (user != null) {
                            user.setUid(uid);
                            saveUserToPrefs(user, context);
                            callback.onSuccess(user);
                        } else {
                            callback.onFailure("User data corrupted");
                        }
                    } else {
                        callback.onFailure("User not found in database");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void logoutUser(Context context) {
        auth.signOut();
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                .edit().clear().apply();
    }

    public boolean isLoggedIn() {
        return auth.getCurrentUser() != null;
    }

    public String getCurrentUid() {
        return auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
    }

    private void saveUserToPrefs(User user, Context context) {
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(Constants.PREF_USER_UID, user.getUid())
                .putString(Constants.PREF_USER_NAME, user.getName())
                .putString(Constants.PREF_USER_ROLE, user.getRole())
                .apply();
    }

    // ─────────────── PRICES ───────────────

    public interface PricesCallback {
        void onSuccess(Prices prices);
        void onFailure(String error);
    }

    public void savePrices(double chaiPrice, double coffeePrice, String uid,
                           Context context, PricesCallback callback) {
        Prices prices = new Prices(chaiPrice, coffeePrice, uid);
        db.collection(Constants.COLLECTION_PRICES)
                .document(Constants.DOC_PRICES)
                .set(prices)
                .addOnSuccessListener(v -> {
                    context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                            .edit()
                            .putFloat(Constants.PREF_CHAI_PRICE, (float) chaiPrice)
                            .putFloat(Constants.PREF_COFFEE_PRICE, (float) coffeePrice)
                            .putBoolean(Constants.PREF_SETUP_DONE, true)
                            .apply();
                    callback.onSuccess(prices);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void fetchPrices(Context context, PricesCallback callback) {
        db.collection(Constants.COLLECTION_PRICES)
                .document(Constants.DOC_PRICES)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Prices prices = doc.toObject(Prices.class);
                        if (prices != null) {
                            context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                                    .edit()
                                    .putFloat(Constants.PREF_CHAI_PRICE, (float) prices.getChaiPrice())
                                    .putFloat(Constants.PREF_COFFEE_PRICE, (float) prices.getCoffeePrice())
                                    .putBoolean(Constants.PREF_SETUP_DONE, true)
                                    .apply();
                            callback.onSuccess(prices);
                        }
                    } else {
                        // No prices set yet
                        callback.onFailure("NO_PRICES");
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public double getCachedChaiPrice(Context context) {
        return context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                .getFloat(Constants.PREF_CHAI_PRICE, (float) Constants.DEFAULT_CHAI_PRICE);
    }

    public double getCachedCoffeePrice(Context context) {
        return context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
                .getFloat(Constants.PREF_COFFEE_PRICE, (float) Constants.DEFAULT_COFFEE_PRICE);
    }

    // ─────────────── ENTRIES ───────────────

    public interface EntriesCallback {
        void onSuccess(List<Entry> entries);
        void onFailure(String error);
    }

    public interface EntryCallback {
        void onSuccess(String entryId);
        void onFailure(String error);
    }

    public interface CheckCallback {
        void onResult(boolean exists, String existingId);
    }

    public void checkEntryExists(String date, CheckCallback callback) {
        db.collection(Constants.COLLECTION_ENTRIES)
                .whereEqualTo("date", date)
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (!snapshots.isEmpty()) {
                        String id = snapshots.getDocuments().get(0).getId();
                        callback.onResult(true, id);
                    } else {
                        callback.onResult(false, null);
                    }
                })
                .addOnFailureListener(e -> callback.onResult(false, null));
    }

    public void addEntry(Entry entry, EntryCallback callback) {
        db.collection(Constants.COLLECTION_ENTRIES)
                .add(entry)
                .addOnSuccessListener(ref -> callback.onSuccess(ref.getId()))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void updateEntry(String entryId, Entry entry, EntryCallback callback) {
        db.collection(Constants.COLLECTION_ENTRIES)
                .document(entryId)
                .set(entry)
                .addOnSuccessListener(v -> callback.onSuccess(entryId))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void deleteEntry(String entryId, EntryCallback callback) {
        db.collection(Constants.COLLECTION_ENTRIES)
                .document(entryId)
                .delete()
                .addOnSuccessListener(v -> callback.onSuccess(entryId))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getEntriesForDate(String date, EntriesCallback callback) {
        // NOTE: Do NOT add orderBy(timestamp) here — it would require a composite Firestore index.
        // We sort client-side instead, which is free and works offline too.
        db.collection(Constants.COLLECTION_ENTRIES)
                .whereEqualTo("date", date)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<Entry> entries = parseEntries(snapshots);
                    // Sort by timestamp descending on the client (most recent first)
                    entries.sort((a, b) -> {
                        if (a.getTimestamp() == null && b.getTimestamp() == null) return 0;
                        if (a.getTimestamp() == null) return 1;
                        if (b.getTimestamp() == null) return -1;
                        return b.getTimestamp().compareTo(a.getTimestamp());
                    });
                    callback.onSuccess(entries);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getEntriesForMonth(String month, EntriesCallback callback) {
        // month format: "2026-04"
        String start = month + "-01";
        // Dynamically compute last day of month to avoid missing entries in short months
        String end;
        try {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            String[] parts = month.split("-");
            cal.set(java.util.Calendar.YEAR, Integer.parseInt(parts[0]));
            cal.set(java.util.Calendar.MONTH, Integer.parseInt(parts[1]) - 1);
            cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
            int lastDay = cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
            end = String.format(java.util.Locale.US, "%s-%02d", month, lastDay);
        } catch (Exception e) {
            end = month + "-31"; // fallback
        }
        db.collection(Constants.COLLECTION_ENTRIES)
                .whereGreaterThanOrEqualTo("date", start)
                .whereLessThanOrEqualTo("date", end)
                .orderBy("date", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<Entry> entries = parseEntries(snapshots);
                    callback.onSuccess(entries);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getAllEntries(EntriesCallback callback) {
        db.collection(Constants.COLLECTION_ENTRIES)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<Entry> entries = parseEntries(snapshots);
                    callback.onSuccess(entries);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // Real-time listener for today's entries (dashboard)
    public ListenerRegistration listenTodayEntries(String today,
                                                   MutableLiveData<List<Entry>> liveData) {
        return db.collection(Constants.COLLECTION_ENTRIES)
                .whereEqualTo("date", today)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e(TAG, "Listen failed", e);
                        return;
                    }
                    if (snapshots != null) {
                        liveData.postValue(parseEntries(snapshots));
                    }
                });
    }

    public void getDatesWithEntries(String month, EntriesCallback callback) {
        getEntriesForMonth(month, callback);
    }

    // ─────────────── RESET DATA ───────────────

    public interface SimpleCallback {
        void onSuccess();
        void onFailure(String error);
    }

    public void resetAllEntries(SimpleCallback callback) {
        db.collection(Constants.COLLECTION_ENTRIES)
                .get()
                .addOnSuccessListener(snapshots -> {
                    if (snapshots.isEmpty()) {
                        callback.onSuccess();
                        return;
                    }
                    // Batch delete
                    com.google.firebase.firestore.WriteBatch batch = db.batch();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        batch.delete(doc.getReference());
                    }
                    batch.commit()
                            .addOnSuccessListener(v -> callback.onSuccess())
                            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ─────────────── HELPERS ───────────────

    private List<Entry> parseEntries(QuerySnapshot snapshots) {
        List<Entry> entries = new ArrayList<>();
        for (DocumentSnapshot doc : snapshots.getDocuments()) {
            Entry entry = doc.toObject(Entry.class);
            if (entry != null) {
                entry.setId(doc.getId());
                entries.add(entry);
            }
        }
        return entries;
    }
}