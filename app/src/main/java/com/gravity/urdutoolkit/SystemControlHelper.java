package com.gravity.urdutoolkit;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.provider.Settings;
import android.widget.Toast;

import java.lang.reflect.Method;

public final class SystemControlHelper {

    public static final String PREFS_NAME = "urdu_toolkit_prefs";
    public static final String KEY_TORCH_ON = "torch_on";

    private SystemControlHelper() {}

    public static boolean isInternetConnected(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network net = cm.getActiveNetwork();
            if (net == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(net);
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isMobileDataConnected(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network net = cm.getActiveNetwork();
            if (net == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(net);
            return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isWifiEnabled(Context ctx) {
        try {
            WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            return wm != null && wm.isWifiEnabled();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isWifiConnected(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network net = cm.getActiveNetwork();
            if (net == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(net);
            return caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isBluetoothEnabled(Context ctx) {
        try {
            BluetoothManager bm = (BluetoothManager) ctx.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter adapter = (bm != null) ? bm.getAdapter() : BluetoothAdapter.getDefaultAdapter();
            return adapter != null && adapter.isEnabled();
        } catch (SecurityException ignored) {
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isHotspotEnabled(Context ctx) {
        try {
            WifiManager wm = (WifiManager) ctx.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wm == null) return false;
            Method m = wm.getClass().getDeclaredMethod("isWifiApEnabled");
            m.setAccessible(true);
            Object result = m.invoke(wm);
            if (result instanceof Boolean) {
                return (Boolean) result;
            }
        } catch (Throwable ignored) {
            // Restricted on some Android 16 devices
        }
        return false;
    }

    public static boolean isLocationEnabled(Context ctx) {
        try {
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return lm.isLocationEnabled();
            }
            return lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isTorchOn(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return sp.getBoolean(KEY_TORCH_ON, false);
    }

    public static void setTorchStateCache(Context ctx, boolean on) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_TORCH_ON, on)
                .apply();
    }

    public static String findFlashCameraId(CameraManager cm) {
        try {
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics chars = cm.getCameraCharacteristics(id);
                Boolean hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer lensFacing = chars.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash)
                        && lensFacing != null
                        && lensFacing == CameraCharacteristics.LENS_FACING_BACK) {
                    return id;
                }
            }
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics chars = cm.getCameraCharacteristics(id);
                Boolean hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(hasFlash)) {
                    return id;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public static boolean toggleFlashlight(Context ctx) {
        try {
            CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) {
                toast(ctx, "Flashlight unavailable on this device");
                return false;
            }
            String camId = findFlashCameraId(cm);
            if (camId == null) {
                toast(ctx, "No camera flash found");
                return false;
            }
            boolean next = !isTorchOn(ctx);
            cm.setTorchMode(camId, next);
            setTorchStateCache(ctx, next);
            WidgetUpdater.updateAll(ctx);
            return next;
        } catch (Throwable e) {
            toast(ctx, "Could not toggle flashlight: " + e.getMessage());
            return isTorchOn(ctx);
        }
    }

    public static void openInternetPanel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (tryStart(ctx, new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))) return;
        }
        if (tryStart(ctx, new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS))) return;
        if (tryStart(ctx, new Intent(Settings.ACTION_NETWORK_OPERATOR_SETTINGS))) return;
        tryStart(ctx, new Intent(Settings.ACTION_WIRELESS_SETTINGS));
    }

    public static void openWifiPanel(Context ctx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (tryStart(ctx, new Intent(Settings.Panel.ACTION_WIFI))) return;
        }
        tryStart(ctx, new Intent(Settings.ACTION_WIFI_SETTINGS));
    }

    public static void openBluetoothSettings(Context ctx) {
        tryStart(ctx, new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
    }

    public static void openHotspotSettings(Context ctx) {
        Intent tether = new Intent();
        tether.setComponent(new ComponentName("com.android.settings", "com.android.settings.TetherSettings"));
        if (tryStart(ctx, tether)) return;

        Intent tetherAlt = new Intent();
        tetherAlt.setComponent(new ComponentName("com.android.settings", "com.android.settings.Settings$TetherSettingsActivity"));
        if (tryStart(ctx, tetherAlt)) return;

        if (tryStart(ctx, new Intent(Settings.ACTION_WIRELESS_SETTINGS))) return;
        tryStart(ctx, new Intent(Settings.ACTION_SETTINGS));
    }

    public static void openLocationSettings(Context ctx) {
        tryStart(ctx, new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
    }

    private static boolean tryStart(Context ctx, Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            ctx.startActivity(intent);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void toast(Context ctx, String msg) {
        try {
            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }
}
