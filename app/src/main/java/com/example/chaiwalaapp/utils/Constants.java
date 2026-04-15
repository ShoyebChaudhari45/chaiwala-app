package com.example.chaiwalaapp.utils;

public class Constants {
    // Firestore collections
    public static final String COLLECTION_USERS    = "users";
    public static final String COLLECTION_ENTRIES  = "entries";
    public static final String COLLECTION_PRICES   = "prices";

    // Firestore document IDs
    public static final String DOC_PRICES          = "current_prices";

    // SharedPreferences
    public static final String PREFS_NAME          = "ChaiCoffeePrefs";
    public static final String PREF_USER_ROLE      = "user_role";
    public static final String PREF_USER_NAME      = "user_name";
    public static final String PREF_USER_UID       = "user_uid";
    public static final String PREF_CHAI_PRICE     = "chai_price";
    public static final String PREF_COFFEE_PRICE   = "coffee_price";
    public static final String PREF_SETUP_DONE     = "setup_done";
    public static final String PREF_NOTIF_HOUR     = "notif_hour";
    public static final String PREF_NOTIF_MINUTE   = "notif_minute";
    public static final String PREF_NOTIF_ENABLED  = "notif_enabled";

    // User roles
    public static final String ROLE_ADMIN          = "admin";
    public static final String ROLE_OFFICE_BOY     = "office_boy";
    public static final String ROLE_VENDOR         = "vendor";

    // Intent extras
    public static final String EXTRA_DATE          = "extra_date";
    public static final String EXTRA_ENTRY_ID      = "extra_entry_id";
    public static final String EXTRA_MONTH         = "extra_month";

    // Notification
    public static final int    NOTIF_ID            = 1001;
    public static final String NOTIF_ACTION        = "com.example.chaiwalaapp.DAILY_REMINDER";

    // Default prices
    public static final double DEFAULT_CHAI_PRICE   = 10.0;
    public static final double DEFAULT_COFFEE_PRICE = 15.0;

    // Date format
    public static final String DATE_FORMAT         = "yyyy-MM-dd";
    public static final String DISPLAY_DATE_FORMAT = "dd MMM yyyy";
    public static final String MONTH_FORMAT        = "yyyy-MM";
}