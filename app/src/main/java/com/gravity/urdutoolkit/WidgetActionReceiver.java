package com.gravity.urdutoolkit;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class WidgetActionReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null) return;
        String action = intent.getAction();
        switch (action) {
            case WidgetUpdater.ACTION_INTERNET:
                SystemControlHelper.openInternetPanel(context);
                break;
            case WidgetUpdater.ACTION_WIFI:
                SystemControlHelper.openWifiPanel(context);
                break;
            case WidgetUpdater.ACTION_BLUETOOTH:
                SystemControlHelper.openBluetoothSettings(context);
                break;
            case WidgetUpdater.ACTION_HOTSPOT:
                SystemControlHelper.openHotspotSettings(context);
                break;
            case WidgetUpdater.ACTION_FLASHLIGHT:
                SystemControlHelper.toggleFlashlight(context);
                break;
            case WidgetUpdater.ACTION_LOCATION:
                SystemControlHelper.openLocationSettings(context);
                break;
            case WidgetUpdater.ACTION_REFRESH:
                break;
        }
        WidgetUpdater.updateAll(context);
    }
}
