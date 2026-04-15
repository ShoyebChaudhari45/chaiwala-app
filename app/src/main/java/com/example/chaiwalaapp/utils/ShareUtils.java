package com.example.chaiwalaapp.utils;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.core.content.FileProvider;

import com.example.chaiwalaapp.R;
import com.example.chaiwalaapp.models.Entry;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class ShareUtils {

    public static void shareDailyReport(Context context, String date, List<Entry> entries) {
        int totalChai = 0, totalCoffee = 0;
        double totalAmount = 0;
        for (Entry e : entries) {
            totalChai += e.getChaiCount();
            totalCoffee += e.getCoffeeCount();
            totalAmount += e.getTotalAmount();
        }

        String displayDate = DateUtils.formatForDisplay(date);
        String amountStr = String.format(Locale.getDefault(), "%.2f", totalAmount);
        String message = context.getString(R.string.share_daily_report,
                displayDate, totalChai, totalCoffee, amountStr);

        shareViaWhatsApp(context, message);
    }

    public static void shareMonthlyReport(Context context, String month,
                                           int totalChai, int totalCoffee,
                                           double totalAmount, int days) {
        String displayMonth = DateUtils.getMonthDisplayName(month);
        String amountStr = String.format(Locale.getDefault(), "%.2f", totalAmount);
        String message = context.getString(R.string.share_monthly_report,
                displayMonth, totalChai, totalCoffee, amountStr, days);

        shareViaWhatsApp(context, message);
    }

    public static void shareViaWhatsApp(Context context, String message) {
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("text/plain");
            intent.setPackage("com.whatsapp");
            intent.putExtra(Intent.EXTRA_TEXT, message);
            context.startActivity(intent);
        } catch (Exception e) {
            // WhatsApp not installed, use generic share
            shareText(context, message);
        }
    }

    public static void shareText(Context context, String text) {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, text);
        context.startActivity(Intent.createChooser(intent, "Share Report"));
    }

    public static void shareFile(Context context, File file, String mimeType) {
        try {
            Uri uri = FileProvider.getUriForFile(context,
                    context.getPackageName() + ".fileprovider", file);
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType(mimeType);
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            context.startActivity(Intent.createChooser(intent, "Share Report"));
        } catch (Exception e) {
            // Fallback - just show file path
            shareText(context, "Report saved at: " + file.getAbsolutePath());
        }
    }

    public static void sharePdfFile(Context context, File file) {
        shareFile(context, file, "application/pdf");
    }

    public static void shareCsvFile(Context context, File file) {
        shareFile(context, file, "text/csv");
    }
}
