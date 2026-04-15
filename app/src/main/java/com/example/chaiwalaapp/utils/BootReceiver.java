package com.example.chaiwalaapp.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * Re-schedules daily reminder after device reboot.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            SharedPreferences prefs = context.getSharedPreferences(
                    Constants.PREFS_NAME, Context.MODE_PRIVATE);

            boolean notifEnabled = prefs.getBoolean(Constants.PREF_NOTIF_ENABLED, false);
            if (notifEnabled) {
                int hour = prefs.getInt(Constants.PREF_NOTIF_HOUR, 18);
                int minute = prefs.getInt(Constants.PREF_NOTIF_MINUTE, 0);

                NotificationHelper.createNotificationChannel(context);
                NotificationHelper.scheduleDailyReminder(context, hour, minute);
            }
        }
    }
}
