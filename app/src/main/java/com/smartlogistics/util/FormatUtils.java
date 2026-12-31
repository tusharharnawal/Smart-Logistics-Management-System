package com.smartlogistics.util;

import android.content.Context;
import android.graphics.Color;

import com.smartlogistics.model.Driver;
import com.smartlogistics.model.Shipment;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FormatUtils {

    private static final SimpleDateFormat DATE_TIME = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault());
    private static final SimpleDateFormat DATE_ONLY = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

    public static String formatDateTime(long millis) {
        return DATE_TIME.format(new Date(millis));
    }

    public static String formatDate(long millis) {
        return DATE_ONLY.format(new Date(millis));
    }

    public static String formatDistance(double km) {
        return String.format(Locale.getDefault(), "%,.0f km", km);
    }

    public static String formatHours(double hours) {
        if (hours < 1) return Math.round(hours * 60) + " min";
        return String.format(Locale.getDefault(), "%.1f hrs", hours);
    }

    public static int statusColor(String status) {
        if (status == null) return Color.parseColor("#64748B");
        switch (status) {
            case Shipment.STATUS_DELIVERED: return Color.parseColor("#059669");
            case Shipment.STATUS_IN_TRANSIT: return Color.parseColor("#2563EB");
            case Shipment.STATUS_OUT_FOR_DELIVERY: return Color.parseColor("#7C3AED");
            case Shipment.STATUS_SCHEDULED: return Color.parseColor("#D97706");
            case Shipment.STATUS_PENDING: return Color.parseColor("#DC2626");
            default: return Color.parseColor("#64748B");
        }
    }

    public static int statusBgColor(String status) {
        if (status == null) return Color.parseColor("#F1F5F9");
        switch (status) {
            case Shipment.STATUS_DELIVERED: return Color.parseColor("#ECFDF5");
            case Shipment.STATUS_IN_TRANSIT: return Color.parseColor("#EFF6FF");
            case Shipment.STATUS_OUT_FOR_DELIVERY: return Color.parseColor("#F5F3FF");
            case Shipment.STATUS_SCHEDULED: return Color.parseColor("#FFFBEB");
            case Shipment.STATUS_PENDING: return Color.parseColor("#FEF2F2");
            default: return Color.parseColor("#F1F5F9");
        }
    }

    public static int priorityColor(int priority) {
        switch (priority) {
            case Shipment.PRIORITY_CRITICAL: return Color.parseColor("#DC2626");
            case Shipment.PRIORITY_HIGH: return Color.parseColor("#EA580C");
            case Shipment.PRIORITY_MEDIUM: return Color.parseColor("#2563EB");
            default: return Color.parseColor("#059669");
        }
    }

    public static int priorityBgColor(int priority) {
        switch (priority) {
            case Shipment.PRIORITY_CRITICAL: return Color.parseColor("#FEE2E2");
            case Shipment.PRIORITY_HIGH: return Color.parseColor("#FFEDD5");
            case Shipment.PRIORITY_MEDIUM: return Color.parseColor("#DBEAFE");
            default: return Color.parseColor("#D1FAE5");
        }
    }

    public static int driverStatusColor(String status) {
        if (Driver.STATUS_AVAILABLE.equals(status)) return Color.parseColor("#059669");
        if (Driver.STATUS_ON_DELIVERY.equals(status)) return Color.parseColor("#2563EB");
        return Color.parseColor("#64748B");
    }

    public static int driverStatusBgColor(String status) {
        if (Driver.STATUS_AVAILABLE.equals(status)) return Color.parseColor("#ECFDF5");
        if (Driver.STATUS_ON_DELIVERY.equals(status)) return Color.parseColor("#EFF6FF");
        return Color.parseColor("#F1F5F9");
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }
}
