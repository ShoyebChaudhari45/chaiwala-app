package com.example.chaiwalaapp.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class DateUtils {

    // SimpleDateFormat is NOT thread-safe; create per-call instances.
    private static SimpleDateFormat storageFormat() {
        return new SimpleDateFormat(Constants.DATE_FORMAT, Locale.getDefault());
    }

    private static SimpleDateFormat displayFormat() {
        return new SimpleDateFormat(Constants.DISPLAY_DATE_FORMAT, Locale.getDefault());
    }

    private static SimpleDateFormat monthFormat() {
        return new SimpleDateFormat(Constants.MONTH_FORMAT, Locale.getDefault());
    }

    public static String getTodayDate() {
        return storageFormat().format(new Date());
    }

    public static String getCurrentMonth() {
        return monthFormat().format(new Date());
    }

    public static String formatForDisplay(String storedDate) {
        try {
            Date date = storageFormat().parse(storedDate);
            return date != null ? displayFormat().format(date) : storedDate;
        } catch (ParseException e) {
            return storedDate;
        }
    }

    public static String formatDate(int year, int month, int day) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, month, day);
        return storageFormat().format(cal.getTime());
    }

    public static String formatMonth(int year, int month) {
        Calendar cal = Calendar.getInstance();
        cal.set(year, month, 1);
        return monthFormat().format(cal.getTime());
    }

    public static String getMonthDisplayName(String monthStr) {
        try {
            Date date = monthFormat().parse(monthStr);
            if (date != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
                return sdf.format(date);
            }
        } catch (ParseException e) {
            // ignore
        }
        return monthStr;
    }

    public static String getDayOfDate(String dateStr) {
        try {
            Date date = storageFormat().parse(dateStr);
            if (date != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd", Locale.getDefault());
                return sdf.format(date);
            }
        } catch (ParseException e) {
            // ignore
        }
        return "";
    }

    public static String getMonthShortOfDate(String dateStr) {
        try {
            Date date = storageFormat().parse(dateStr);
            if (date != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("MMM", Locale.getDefault());
                return sdf.format(date);
            }
        } catch (ParseException e) {
            // ignore
        }
        return "";
    }

    public static int[] parseDateComponents(String dateStr) {
        try {
            Date date = storageFormat().parse(dateStr);
            if (date != null) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(date);
                return new int[]{
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                };
            }
        } catch (ParseException e) {
            // ignore
        }
        Calendar cal = Calendar.getInstance();
        return new int[]{
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        };
    }
}
