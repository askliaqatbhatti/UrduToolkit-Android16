package com.gravity.urdutoolkit;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public final class WidgetUpdater {

    public static final String ACTION_INTERNET = "com.gravity.urdutoolkit.ACTION_INTERNET";
    public static final String ACTION_WIFI = "com.gravity.urdutoolkit.ACTION_WIFI";
    public static final String ACTION_BLUETOOTH = "com.gravity.urdutoolkit.ACTION_BLUETOOTH";
    public static final String ACTION_HOTSPOT = "com.gravity.urdutoolkit.ACTION_HOTSPOT";
    public static final String ACTION_FLASHLIGHT = "com.gravity.urdutoolkit.ACTION_FLASHLIGHT";
    public static final String ACTION_LOCATION = "com.gravity.urdutoolkit.ACTION_LOCATION";
    public static final String ACTION_REFRESH = "com.gravity.urdutoolkit.ACTION_REFRESH";

    private WidgetUpdater() {}

    public static void updateAll(Context ctx) {
        try {
            AppWidgetManager awm = AppWidgetManager.getInstance(ctx);
            if (awm == null) return;

            int[] fullIds = awm.getAppWidgetIds(new ComponentName(ctx, ControlWidgetProvider.class));
            if (fullIds != null) {
                for (int id : fullIds) {
                    updateFullWidget(ctx, awm, id);
                }
            }

            int[] compactIds = awm.getAppWidgetIds(new ComponentName(ctx, CompactWidgetProvider.class));
            if (compactIds != null) {
                for (int id : compactIds) {
                    updateCompactWidget(ctx, awm, id);
                }
            }
        } catch (Throwable ignored) {}
    }

    public static void updateFullWidget(Context ctx, AppWidgetManager awm, int appWidgetId) {
        try {
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_control_full);

            boolean internet = SystemControlHelper.isInternetConnected(ctx);
            boolean mobile = SystemControlHelper.isMobileDataConnected(ctx);
            boolean wifi = SystemControlHelper.isWifiEnabled(ctx);
            boolean wifiConn = SystemControlHelper.isWifiConnected(ctx);
            boolean bt = SystemControlHelper.isBluetoothEnabled(ctx);
            boolean hotspot = SystemControlHelper.isHotspotEnabled(ctx);
            boolean torch = SystemControlHelper.isTorchOn(ctx);
            boolean loc = SystemControlHelper.isLocationEnabled(ctx);

            rv.setInt(R.id.tile_internet, "setBackgroundResource",
                    internet ? R.drawable.bg_widget_tile_emerald : R.drawable.bg_widget_tile_off);
            rv.setTextViewText(R.id.txt_internet,
                    mobile ? "Data ON" : (internet ? "Online" : "Internet"));

            rv.setInt(R.id.tile_wifi, "setBackgroundResource",
                    wifi ? R.drawable.bg_widget_tile_blue : R.drawable.bg_widget_tile_off);
            rv.setTextViewText(R.id.txt_wifi,
                    wifiConn ? "Connected" : (wifi ? "Wi-Fi ON" : "Wi-Fi"));

            rv.setInt(R.id.tile_bluetooth, "setBackgroundResource",
                    bt ? R.drawable.bg_widget_tile_cyan : R.drawable.bg_widget_tile_off);
            rv.setTextViewText(R.id.txt_bluetooth,
                    bt ? "BT ON" : "Bluetooth");

            rv.setInt(R.id.tile_hotspot, "setBackgroundResource",
                    hotspot ? R.drawable.bg_widget_tile_purple : R.drawable.bg_widget_tile_off);
            rv.setTextViewText(R.id.txt_hotspot,
                    hotspot ? "Hotspot ON" : "Hotspot");

            rv.setInt(R.id.tile_flashlight, "setBackgroundResource",
                    torch ? R.drawable.bg_widget_tile_amber : R.drawable.bg_widget_tile_off);
            rv.setTextViewText(R.id.txt_flashlight,
                    torch ? "Light ON" : "Flashlight");

            rv.setInt(R.id.tile_location, "setBackgroundResource",
                    loc ? R.drawable.bg_widget_tile_rose : R.drawable.bg_widget_tile_off);
            rv.setTextViewText(R.id.txt_location,
                    loc ? "GPS ON" : "Location");

            int onCount = (internet ? 1 : 0) + (wifi ? 1 : 0) + (bt ? 1 : 0)
                    + (hotspot ? 1 : 0) + (torch ? 1 : 0) + (loc ? 1 : 0);
            rv.setTextViewText(R.id.w_status_summary, onCount + " active");

            // Header opens app
            Intent openApp = new Intent(ctx, MainActivity.class);
            openApp.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            PendingIntent piApp = PendingIntent.getActivity(
                    ctx, 100, openApp, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            rv.setOnClickPendingIntent(R.id.w_title, piApp);

            // Refresh button
            rv.setOnClickPendingIntent(R.id.w_btn_refresh, makeActionIntent(ctx, ACTION_REFRESH, 101));

            // 6 Tile click intents
            rv.setOnClickPendingIntent(R.id.tile_internet, makeActionIntent(ctx, ACTION_INTERNET, 1));
            rv.setOnClickPendingIntent(R.id.tile_wifi, makeActionIntent(ctx, ACTION_WIFI, 2));
            rv.setOnClickPendingIntent(R.id.tile_bluetooth, makeActionIntent(ctx, ACTION_BLUETOOTH, 3));
            rv.setOnClickPendingIntent(R.id.tile_hotspot, makeActionIntent(ctx, ACTION_HOTSPOT, 4));
            rv.setOnClickPendingIntent(R.id.tile_flashlight, makeActionIntent(ctx, ACTION_FLASHLIGHT, 5));
            rv.setOnClickPendingIntent(R.id.tile_location, makeActionIntent(ctx, ACTION_LOCATION, 6));

            awm.updateAppWidget(appWidgetId, rv);
        } catch (Throwable ignored) {}
    }

    public static void updateCompactWidget(Context ctx, AppWidgetManager awm, int appWidgetId) {
        try {
            RemoteViews rv = new RemoteViews(ctx.getPackageName(), R.layout.widget_control_compact);

            boolean internet = SystemControlHelper.isInternetConnected(ctx);
            boolean wifi = SystemControlHelper.isWifiEnabled(ctx);
            boolean bt = SystemControlHelper.isBluetoothEnabled(ctx);
            boolean hotspot = SystemControlHelper.isHotspotEnabled(ctx);
            boolean torch = SystemControlHelper.isTorchOn(ctx);
            boolean loc = SystemControlHelper.isLocationEnabled(ctx);

            rv.setInt(R.id.tile_internet, "setBackgroundResource",
                    internet ? R.drawable.bg_widget_tile_emerald : R.drawable.bg_widget_tile_off);
            rv.setInt(R.id.tile_wifi, "setBackgroundResource",
                    wifi ? R.drawable.bg_widget_tile_blue : R.drawable.bg_widget_tile_off);
            rv.setInt(R.id.tile_bluetooth, "setBackgroundResource",
                    bt ? R.drawable.bg_widget_tile_cyan : R.drawable.bg_widget_tile_off);
            rv.setInt(R.id.tile_hotspot, "setBackgroundResource",
                    hotspot ? R.drawable.bg_widget_tile_purple : R.drawable.bg_widget_tile_off);
            rv.setInt(R.id.tile_flashlight, "setBackgroundResource",
                    torch ? R.drawable.bg_widget_tile_amber : R.drawable.bg_widget_tile_off);
            rv.setInt(R.id.tile_location, "setBackgroundResource",
                    loc ? R.drawable.bg_widget_tile_rose : R.drawable.bg_widget_tile_off);

            rv.setOnClickPendingIntent(R.id.tile_internet, makeActionIntent(ctx, ACTION_INTERNET, 11));
            rv.setOnClickPendingIntent(R.id.tile_wifi, makeActionIntent(ctx, ACTION_WIFI, 12));
            rv.setOnClickPendingIntent(R.id.tile_bluetooth, makeActionIntent(ctx, ACTION_BLUETOOTH, 13));
            rv.setOnClickPendingIntent(R.id.tile_hotspot, makeActionIntent(ctx, ACTION_HOTSPOT, 14));
            rv.setOnClickPendingIntent(R.id.tile_flashlight, makeActionIntent(ctx, ACTION_FLASHLIGHT, 15));
            rv.setOnClickPendingIntent(R.id.tile_location, makeActionIntent(ctx, ACTION_LOCATION, 16));

            awm.updateAppWidget(appWidgetId, rv);
        } catch (Throwable ignored) {}
    }

    private static PendingIntent makeActionIntent(Context ctx, String action, int reqCode) {
        Intent i = new Intent(ctx, WidgetActionReceiver.class);
        i.setAction(action);
        return PendingIntent.getBroadcast(
                ctx, reqCode, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
