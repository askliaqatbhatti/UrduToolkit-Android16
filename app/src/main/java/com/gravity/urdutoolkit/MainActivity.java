package com.gravity.urdutoolkit;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.camera2.CameraManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final String KEY_CALC_HISTORY = "calc_history_v1";
    private static final String KEY_NOTE_PREFIX = "cal_note_";

    // Tab views
    private View tabWidgets, tabCalendar, tabCalculator, tabConverter, tabRuler;
    private View[] navContainers;
    private ImageView[] navIcons;
    private TextView[] navTexts;

    // Dashboard / Controls views
    private LinearLayout cardInternet, cardWifi, cardBluetooth, cardHotspot, cardFlashlight, cardLocation;
    private TextView statusInternet, statusWifi, statusBluetooth, statusHotspot, statusFlashlight, statusLocation;
    private TextView homeDateGreg, homeDateHijri, homeStatusLive;

    // Calendar state & views
    private int calYear, calMonth0;
    private int selYear, selMonth0, selDay;
    private TextView calMonthTitle, calHijriTitle, calHijriOffsetLabel;
    private TextView calSelectedGreg, calSelectedHijri, calSelectedEvent;
    private EditText calNoteInput;
    private LinearLayout calWeekdayRow, calGridContainer;

    // Calculator state & views
    private final StringBuilder calcExpr = new StringBuilder();
    private boolean calcJustEvaluated = false;
    private TextView tvCalcExpr, tvCalcPreview, tvCalcLastExpr;
    private LinearLayout calcSciPanel;

    // Converter views
    private Spinner convCategorySpinner, convFromSpinner, convToSpinner;
    private EditText convInput;
    private TextView convResult;
    private LinearLayout convAllResults;
    private int currentConvCat = 0;

    // Ruler views
    private RulerView rulerView;
    private TextView rulerMeasureCm, rulerMeasureIn;

    // Live torch callback & system state receiver
    private CameraManager cameraManager;
    private final CameraManager.TorchCallback torchCallback = new CameraManager.TorchCallback() {
        @Override
        public void onTorchModeChanged(String cameraId, boolean enabled) {
            if (isFinishing() || isDestroyed()) return;
            try {
                SystemControlHelper.setTorchStateCache(MainActivity.this, enabled);
                refreshControlCards();
                WidgetUpdater.updateAll(MainActivity.this);
            } catch (Throwable ignored) {}
        }
    };

    private final BroadcastReceiver stateReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (isFinishing() || isDestroyed()) return;
            try {
                refreshControlCards();
                WidgetUpdater.updateAll(context);
            } catch (Throwable ignored) {}
        }
    };

    private boolean receiverRegistered = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            Window w = getWindow();
            if (w != null) {
                w.setStatusBarColor(Color.TRANSPARENT);
                w.setNavigationBarColor(Color.TRANSPARENT);
            }
        } catch (Throwable ignored) {}

        setContentView(R.layout.activity_main);
        applyEdgeToEdgeInsets();

        // Initialize all tab views FIRST before selecting the initial tab
        // (Previously initTabs() called selectTab(0) before homeDateGreg was initialized -> NPE crash!)
        initWidgetsDashboard();
        initCalendar();
        initCalculator();
        initConverter();
        initRuler();
        initTabs();

        // Register torch callback
        try {
            cameraManager = (CameraManager) getSystemService(Context.CAMERA_SERVICE);
            if (cameraManager != null) {
                cameraManager.registerTorchCallback(torchCallback, new Handler(Looper.getMainLooper()));
            }
        } catch (Throwable ignored) {}
    }

    private void applyEdgeToEdgeInsets() {
        final View header = findViewById(R.id.header_bar);
        final View bottomNav = findViewById(R.id.bottom_nav);
        final View root = findViewById(R.id.root_container);
        if (header == null || bottomNav == null || root == null) return;

        final int baseHeaderTop = dp(12);
        final int baseBottomPad = dp(8);

        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int topInset = 0;
            int bottomInset = 0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets sys = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                topInset = sys.top;
                bottomInset = sys.bottom;
            } else {
                topInset = insets.getSystemWindowInsetTop();
                bottomInset = insets.getSystemWindowInsetBottom();
            }
            header.setPadding(header.getPaddingLeft(), baseHeaderTop + topInset,
                    header.getPaddingRight(), header.getPaddingBottom());
            bottomNav.setPadding(bottomNav.getPaddingLeft(), bottomNav.getPaddingTop(),
                    bottomNav.getPaddingRight(), baseBottomPad + bottomInset);
            return insets;
        });
        root.requestApplyInsets();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshControlCards();
        updateHomeDates();
        WidgetUpdater.updateAll(this);

        if (!receiverRegistered) {
            try {
                IntentFilter f = new IntentFilter();
                f.addAction("android.net.conn.CONNECTIVITY_CHANGE");
                f.addAction("android.net.wifi.WIFI_STATE_CHANGED");
                f.addAction("android.bluetooth.adapter.action.STATE_CHANGED");
                f.addAction("android.location.PROVIDERS_CHANGED");
                f.addAction("android.location.MODE_CHANGED");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(stateReceiver, f, Context.RECEIVER_EXPORTED);
                } else {
                    registerReceiver(stateReceiver, f);
                }
                receiverRegistered = true;
            } catch (Throwable ignored) {}
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (receiverRegistered) {
            try {
                unregisterReceiver(stateReceiver);
            } catch (Throwable ignored) {}
            receiverRegistered = false;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (cameraManager != null) {
            try {
                cameraManager.unregisterTorchCallback(torchCallback);
            } catch (Throwable ignored) {}
        }
    }

    // ==================== NAVIGATION ====================

    private void initTabs() {
        tabWidgets = findViewById(R.id.tab_widgets);
        tabCalendar = findViewById(R.id.tab_calendar);
        tabCalculator = findViewById(R.id.tab_calculator);
        tabConverter = findViewById(R.id.tab_converter);
        tabRuler = findViewById(R.id.tab_ruler);

        navContainers = new View[]{
                findViewById(R.id.nav_widgets),
                findViewById(R.id.nav_calendar),
                findViewById(R.id.nav_calculator),
                findViewById(R.id.nav_converter),
                findViewById(R.id.nav_ruler)
        };
        navIcons = new ImageView[]{
                findViewById(R.id.nav_icon_widgets),
                findViewById(R.id.nav_icon_calendar),
                findViewById(R.id.nav_icon_calculator),
                findViewById(R.id.nav_icon_converter),
                findViewById(R.id.nav_icon_ruler)
        };
        navTexts = new TextView[]{
                findViewById(R.id.nav_txt_widgets),
                findViewById(R.id.nav_txt_calendar),
                findViewById(R.id.nav_txt_calculator),
                findViewById(R.id.nav_txt_converter),
                findViewById(R.id.nav_txt_ruler)
        };

        for (int i = 0; i < navContainers.length; i++) {
            final int idx = i;
            navContainers[i].setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                selectTab(idx);
            });
        }
        selectTab(0);
    }

    private void selectTab(int index) {
        View[] tabs = {tabWidgets, tabCalendar, tabCalculator, tabConverter, tabRuler};
        int activeColor = getColor(R.color.accent_emerald);
        int inactiveColor = getColor(R.color.text_secondary);

        for (int i = 0; i < tabs.length; i++) {
            boolean active = (i == index);
            if (tabs[i] != null) tabs[i].setVisibility(active ? View.VISIBLE : View.GONE);
            if (navContainers[i] != null) navContainers[i].setBackgroundResource(active ? R.drawable.bg_nav_pill : 0);
            if (navTexts[i] != null) {
                navTexts[i].setTextColor(active ? activeColor : inactiveColor);
                navTexts[i].setTypeface(null, active ? Typeface.BOLD : Typeface.NORMAL);
            }
            if (navIcons[i] != null) navIcons[i].setColorFilter(active ? activeColor : inactiveColor);
        }

        if (index == 0) {
            refreshControlCards();
            updateHomeDates();
        } else if (index == 4 && rulerView != null) {
            rulerView.invalidate();
        }
    }

    // ==================== TAB 1: WIDGETS / DASHBOARD ====================

    private void initWidgetsDashboard() {
        homeDateGreg = findViewById(R.id.home_date_greg);
        homeDateHijri = findViewById(R.id.home_date_hijri);
        homeStatusLive = findViewById(R.id.home_status_live);

        cardInternet = findViewById(R.id.card_internet);
        cardWifi = findViewById(R.id.card_wifi);
        cardBluetooth = findViewById(R.id.card_bluetooth);
        cardHotspot = findViewById(R.id.card_hotspot);
        cardFlashlight = findViewById(R.id.card_flashlight);
        cardLocation = findViewById(R.id.card_location);

        statusInternet = findViewById(R.id.status_internet);
        statusWifi = findViewById(R.id.status_wifi);
        statusBluetooth = findViewById(R.id.status_bluetooth);
        statusHotspot = findViewById(R.id.status_hotspot);
        statusFlashlight = findViewById(R.id.status_flashlight);
        statusLocation = findViewById(R.id.status_location);

        cardInternet.setOnClickListener(v -> SystemControlHelper.openInternetPanel(this));
        cardWifi.setOnClickListener(v -> SystemControlHelper.openWifiPanel(this));
        cardBluetooth.setOnClickListener(v -> SystemControlHelper.openBluetoothSettings(this));
        cardHotspot.setOnClickListener(v -> SystemControlHelper.openHotspotSettings(this));
        cardFlashlight.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            SystemControlHelper.toggleFlashlight(this);
            refreshControlCards();
        });
        cardLocation.setOnClickListener(v -> SystemControlHelper.openLocationSettings(this));

        findViewById(R.id.btn_refresh_controls).setOnClickListener(v -> {
            refreshControlCards();
            WidgetUpdater.updateAll(this);
            toast("Status refreshed");
        });

        findViewById(R.id.btn_pin_full_widget).setOnClickListener(v ->
                pinWidget(ControlWidgetProvider.class));
        findViewById(R.id.btn_pin_compact_widget).setOnClickListener(v ->
                pinWidget(CompactWidgetProvider.class));

        updateHomeDates();
        refreshControlCards();
    }

    private void pinWidget(Class<?> providerClass) {
        try {
            AppWidgetManager awm = AppWidgetManager.getInstance(this);
            if (awm != null && awm.isRequestPinAppWidgetSupported()) {
                ComponentName cn = new ComponentName(this, providerClass);
                boolean ok = awm.requestPinAppWidget(cn, null, null);
                if (ok) {
                    toast("Confirm to add widget to your home screen");
                    return;
                }
            }
        } catch (Throwable ignored) {}
        toast("Long-press home screen > Widgets > Smart Toolkit to add");
    }

    private void updateHomeDates() {
        if (homeDateGreg == null || homeDateHijri == null) return;
        Calendar now = Calendar.getInstance();
        int y = now.get(Calendar.YEAR);
        int m = now.get(Calendar.MONTH);
        int d = now.get(Calendar.DAY_OF_MONTH);
        String dayName = HijriHelper.DAYS_FULL[now.get(Calendar.DAY_OF_WEEK) - 1];
        homeDateGreg.setText(dayName + ", " + d + " " + HijriHelper.GREG_MONTHS[m] + " " + y);

        int[] h = HijriHelper.toHijri(y, m, d, HijriHelper.getOffset(this));
        homeDateHijri.setText(HijriHelper.formatHijri(h));
    }

    private void refreshControlCards() {
        if (cardInternet == null) return;
        boolean internet = SystemControlHelper.isInternetConnected(this);
        boolean mobile = SystemControlHelper.isMobileDataConnected(this);
        boolean wifi = SystemControlHelper.isWifiEnabled(this);
        boolean wifiConn = SystemControlHelper.isWifiConnected(this);
        boolean bt = SystemControlHelper.isBluetoothEnabled(this);
        boolean hotspot = SystemControlHelper.isHotspotEnabled(this);
        boolean torch = SystemControlHelper.isTorchOn(this);
        boolean loc = SystemControlHelper.isLocationEnabled(this);

        cardInternet.setBackgroundResource(internet ? R.drawable.bg_widget_tile_emerald : R.drawable.bg_widget_tile_off);
        statusInternet.setText(mobile ? "Mobile Data ON" : (internet ? "Online" : "Offline — Open panel"));

        cardWifi.setBackgroundResource(wifi ? R.drawable.bg_widget_tile_blue : R.drawable.bg_widget_tile_off);
        statusWifi.setText(wifiConn ? "Connected" : (wifi ? "ON" : "OFF — Open panel"));

        cardBluetooth.setBackgroundResource(bt ? R.drawable.bg_widget_tile_cyan : R.drawable.bg_widget_tile_off);
        statusBluetooth.setText(bt ? "ON" : "OFF — Open settings");

        cardHotspot.setBackgroundResource(hotspot ? R.drawable.bg_widget_tile_purple : R.drawable.bg_widget_tile_off);
        statusHotspot.setText(hotspot ? "ON" : "Open settings");

        cardFlashlight.setBackgroundResource(torch ? R.drawable.bg_widget_tile_amber : R.drawable.bg_widget_tile_off);
        statusFlashlight.setText(torch ? "ON (Tap to turn off)" : "OFF (Instant toggle)");

        cardLocation.setBackgroundResource(loc ? R.drawable.bg_widget_tile_rose : R.drawable.bg_widget_tile_off);
        statusLocation.setText(loc ? "ON" : "OFF — Open settings");

        int onCount = (internet ? 1 : 0) + (wifi ? 1 : 0) + (bt ? 1 : 0)
                + (hotspot ? 1 : 0) + (torch ? 1 : 0) + (loc ? 1 : 0);
        homeStatusLive.setText(onCount + " active • Flashlight toggles instantly");
    }

    // ==================== TAB 2: CALENDAR ====================

    private void initCalendar() {
        calMonthTitle = findViewById(R.id.cal_month_title);
        calHijriTitle = findViewById(R.id.cal_hijri_title);
        calHijriOffsetLabel = findViewById(R.id.cal_hijri_offset_label);
        calSelectedGreg = findViewById(R.id.cal_selected_greg);
        calSelectedHijri = findViewById(R.id.cal_selected_hijri);
        calSelectedEvent = findViewById(R.id.cal_selected_event);
        calNoteInput = findViewById(R.id.cal_note_input);
        calWeekdayRow = findViewById(R.id.cal_weekday_row);
        calGridContainer = findViewById(R.id.cal_grid_container);

        Calendar today = Calendar.getInstance();
        calYear = selYear = today.get(Calendar.YEAR);
        calMonth0 = selMonth0 = today.get(Calendar.MONTH);
        selDay = today.get(Calendar.DAY_OF_MONTH);

        // Weekday headers
        calWeekdayRow.removeAllViews();
        for (int i = 0; i < 7; i++) {
            TextView tv = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            tv.setLayoutParams(lp);
            tv.setText(HijriHelper.DAYS_SHORT[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setTextSize(11f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setPadding(0, dp(6), 0, dp(6));
            tv.setTextColor(i == 5 ? getColor(R.color.accent_emerald)
                    : (i == 0 ? getColor(R.color.accent_rose) : getColor(R.color.text_secondary)));
            calWeekdayRow.addView(tv);
        }

        findViewById(R.id.cal_prev_month).setOnClickListener(v -> {
            calMonth0--;
            if (calMonth0 < 0) {
                calMonth0 = 11;
                calYear--;
            }
            renderCalendar();
        });

        findViewById(R.id.cal_next_month).setOnClickListener(v -> {
            calMonth0++;
            if (calMonth0 > 11) {
                calMonth0 = 0;
                calYear++;
            }
            renderCalendar();
        });

        findViewById(R.id.cal_btn_today).setOnClickListener(v -> {
            Calendar t = Calendar.getInstance();
            calYear = selYear = t.get(Calendar.YEAR);
            calMonth0 = selMonth0 = t.get(Calendar.MONTH);
            selDay = t.get(Calendar.DAY_OF_MONTH);
            renderCalendar();
        });

        findViewById(R.id.cal_hijri_minus).setOnClickListener(v -> {
            HijriHelper.setOffset(this, HijriHelper.getOffset(this) - 1);
            renderCalendar();
            updateHomeDates();
        });

        findViewById(R.id.cal_hijri_plus).setOnClickListener(v -> {
            HijriHelper.setOffset(this, HijriHelper.getOffset(this) + 1);
            renderCalendar();
            updateHomeDates();
        });

        findViewById(R.id.cal_btn_save_note).setOnClickListener(v -> {
            String note = calNoteInput.getText().toString().trim();
            String key = noteKey(selYear, selMonth0, selDay);
            SharedPreferences sp = getSharedPreferences(SystemControlHelper.PREFS_NAME, MODE_PRIVATE);
            if (note.isEmpty()) {
                sp.edit().remove(key).apply();
                toast("Note deleted");
            } else {
                sp.edit().putString(key, note).apply();
                toast("Note saved");
            }
            renderCalendar();
        });

        findViewById(R.id.cal_btn_delete_note).setOnClickListener(v -> {
            String key = noteKey(selYear, selMonth0, selDay);
            getSharedPreferences(SystemControlHelper.PREFS_NAME, MODE_PRIVATE).edit().remove(key).apply();
            calNoteInput.setText("");
            toast("Note deleted");
            renderCalendar();
        });

        renderCalendar();
    }

    private String noteKey(int y, int m0, int d) {
        return KEY_NOTE_PREFIX + y + "_" + (m0 + 1) + "_" + d;
    }

    private void renderCalendar() {
        int offset = HijriHelper.getOffset(this);
        calHijriOffsetLabel.setText("Hijri: " + (offset > 0 ? "+" + offset : offset));
        calMonthTitle.setText(HijriHelper.GREG_MONTHS[calMonth0] + " " + calYear);

        Calendar first = Calendar.getInstance();
        first.clear();
        first.set(calYear, calMonth0, 1);
        int daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH);
        int startDow = first.get(Calendar.DAY_OF_WEEK) - 1; // 0=Sunday

        int[] hStart = HijriHelper.toHijri(calYear, calMonth0, 1, offset);
        int[] hEnd = HijriHelper.toHijri(calYear, calMonth0, daysInMonth, offset);
        if (hStart[1] == hEnd[1]) {
            calHijriTitle.setText(HijriHelper.HIJRI_MONTHS[hStart[1]] + " " + hStart[0] + " AH");
        } else {
            calHijriTitle.setText(HijriHelper.HIJRI_MONTHS[hStart[1]] + " / "
                    + HijriHelper.HIJRI_MONTHS[hEnd[1]] + " " + hEnd[0] + " AH");
        }

        Calendar today = Calendar.getInstance();
        int ty = today.get(Calendar.YEAR);
        int tm = today.get(Calendar.MONTH);
        int td = today.get(Calendar.DAY_OF_MONTH);
        SharedPreferences sp = getSharedPreferences(SystemControlHelper.PREFS_NAME, MODE_PRIVATE);

        calGridContainer.removeAllViews();
        int totalCells = ((startDow + daysInMonth + 6) / 7) * 7;
        LinearLayout row = null;
        for (int i = 0; i < totalCells; i++) {
            if (i % 7 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                calGridContainer.addView(row);
            }
            LinearLayout cell = new LinearLayout(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(52), 1f);
            lp.setMargins(dp(2), dp(2), dp(2), dp(2));
            cell.setLayoutParams(lp);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);

            int dayNum = i - startDow + 1;
            if (dayNum >= 1 && dayNum <= daysInMonth) {
                final int clickedDay = dayNum;
                boolean isToday = (calYear == ty && calMonth0 == tm && dayNum == td);
                boolean isSelected = (calYear == selYear && calMonth0 == selMonth0 && dayNum == selDay);
                boolean hasNote = sp.contains(noteKey(calYear, calMonth0, dayNum));
                int[] hd = HijriHelper.toHijri(calYear, calMonth0, dayNum, offset);
                boolean hasEvent = HijriHelper.getIslamicEvent(hd[1], hd[2]) != null;

                if (isSelected) {
                    cell.setBackgroundResource(R.drawable.bg_widget_tile_emerald);
                } else if (isToday) {
                    cell.setBackgroundResource(R.drawable.bg_nav_pill);
                } else {
                    cell.setBackgroundResource(R.drawable.bg_input);
                }

                TextView tvGreg = new TextView(this);
                tvGreg.setText(String.valueOf(dayNum));
                tvGreg.setTextSize(15f);
                tvGreg.setTypeface(null, Typeface.BOLD);
                tvGreg.setGravity(Gravity.CENTER);
                if (isSelected) {
                    tvGreg.setTextColor(Color.WHITE);
                } else if (i % 7 == 5) {
                    tvGreg.setTextColor(getColor(R.color.accent_emerald));
                } else if (i % 7 == 0) {
                    tvGreg.setTextColor(getColor(R.color.accent_rose));
                } else {
                    tvGreg.setTextColor(getColor(R.color.text_primary));
                }
                cell.addView(tvGreg);

                TextView tvH = new TextView(this);
                String hTag = String.valueOf(hd[2]) + (hasNote ? "•" : "") + (hasEvent ? "★" : "");
                tvH.setText(hTag);
                tvH.setTextSize(9f);
                tvH.setGravity(Gravity.CENTER);
                tvH.setTextColor(isSelected ? 0xFFE2E8F0
                        : (hasEvent ? getColor(R.color.accent_amber) : getColor(R.color.text_muted)));
                cell.addView(tvH);

                cell.setOnClickListener(v -> {
                    selYear = calYear;
                    selMonth0 = calMonth0;
                    selDay = clickedDay;
                    renderCalendar();
                });
            }
            if (row != null) row.addView(cell);
        }

        // Update selected date card
        Calendar sc = Calendar.getInstance();
        sc.clear();
        sc.set(selYear, selMonth0, selDay);
        String dName = HijriHelper.DAYS_FULL[sc.get(Calendar.DAY_OF_WEEK) - 1];
        calSelectedGreg.setText(dName + ", " + selDay + " " + HijriHelper.GREG_MONTHS[selMonth0] + " " + selYear);
        int[] sh = HijriHelper.toHijri(selYear, selMonth0, selDay, offset);
        calSelectedHijri.setText(HijriHelper.formatHijri(sh));
        String event = HijriHelper.getIslamicEvent(sh[1], sh[2]);
        if (event != null) {
            calSelectedEvent.setText("★ " + event);
            calSelectedEvent.setVisibility(View.VISIBLE);
        } else {
            calSelectedEvent.setVisibility(View.GONE);
        }
        String savedNote = sp.getString(noteKey(selYear, selMonth0, selDay), "");
        calNoteInput.setText(savedNote);
    }

    // ==================== TAB 3: CALCULATOR ====================

    private void initCalculator() {
        tvCalcExpr = findViewById(R.id.calc_expr);
        tvCalcPreview = findViewById(R.id.calc_preview);
        tvCalcLastExpr = findViewById(R.id.calc_last_expr);
        calcSciPanel = findViewById(R.id.calc_sci_panel);

        findViewById(R.id.calc_btn_sci_toggle).setOnClickListener(v -> {
            boolean show = calcSciPanel.getVisibility() != View.VISIBLE;
            calcSciPanel.setVisibility(show ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.calc_btn_history).setOnClickListener(v -> showCalcHistory());

        int[] tokenIds = {
                R.id.calc_0, R.id.calc_00, R.id.calc_1, R.id.calc_2, R.id.calc_3,
                R.id.calc_4, R.id.calc_5, R.id.calc_6, R.id.calc_7, R.id.calc_8, R.id.calc_9,
                R.id.calc_dot, R.id.calc_add, R.id.calc_sub, R.id.calc_mul, R.id.calc_div,
                R.id.calc_pct, R.id.calc_sin, R.id.calc_cos, R.id.calc_tan, R.id.calc_sqrt,
                R.id.calc_pow, R.id.calc_log, R.id.calc_ln, R.id.calc_pi,
                R.id.calc_lparen, R.id.calc_rparen
        };

        for (int id : tokenIds) {
            Button b = findViewById(id);
            final String token = b.getText().toString();
            b.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                appendCalcToken(token);
            });
        }

        findViewById(R.id.calc_c).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            calcExpr.setLength(0);
            calcJustEvaluated = false;
            tvCalcExpr.setText("0");
            tvCalcPreview.setText("");
            tvCalcLastExpr.setText("");
        });

        findViewById(R.id.calc_back).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (calcExpr.length() > 0) {
                calcExpr.deleteCharAt(calcExpr.length() - 1);
            }
            calcJustEvaluated = false;
            updateCalcDisplay();
        });

        findViewById(R.id.calc_eq).setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            if (calcExpr.length() == 0) return;
            String raw = calcExpr.toString();
            try {
                double res = ExpressionEvaluator.evaluate(raw);
                String formatted = ExpressionEvaluator.formatNumber(res);
                tvCalcLastExpr.setText(raw + " =");
                saveCalcHistory(raw + " = " + formatted);
                calcExpr.setLength(0);
                calcExpr.append(formatted);
                calcJustEvaluated = true;
                tvCalcExpr.setText(formatted);
                tvCalcPreview.setText("");
            } catch (Throwable e) {
                tvCalcPreview.setText("Invalid expression");
            }
        });
    }

    private void appendCalcToken(String token) {
        boolean isDigitOrDot = token.matches("[0-9.]+") || token.equals("π");
        if (calcJustEvaluated && isDigitOrDot) {
            calcExpr.setLength(0);
        }
        calcJustEvaluated = false;
        calcExpr.append(token);
        updateCalcDisplay();
    }

    private void updateCalcDisplay() {
        if (calcExpr.length() == 0) {
            tvCalcExpr.setText("0");
            tvCalcPreview.setText("");
            return;
        }
        String raw = calcExpr.toString();
        tvCalcExpr.setText(raw);
        try {
            double res = ExpressionEvaluator.evaluate(raw);
            tvCalcPreview.setText("= " + ExpressionEvaluator.formatNumber(res));
        } catch (Throwable ignored) {
            tvCalcPreview.setText("");
        }
    }

    private void saveCalcHistory(String entry) {
        SharedPreferences sp = getSharedPreferences(SystemControlHelper.PREFS_NAME, MODE_PRIVATE);
        String old = sp.getString(KEY_CALC_HISTORY, "");
        String[] lines = old.isEmpty() ? new String[0] : old.split("\n");
        StringBuilder sb = new StringBuilder(entry);
        int limit = Math.min(lines.length, 24);
        for (int i = 0; i < limit; i++) {
            sb.append("\n").append(lines[i]);
        }
        sp.edit().putString(KEY_CALC_HISTORY, sb.toString()).apply();
    }

    private void showCalcHistory() {
        SharedPreferences sp = getSharedPreferences(SystemControlHelper.PREFS_NAME, MODE_PRIVATE);
        String raw = sp.getString(KEY_CALC_HISTORY, "");
        if (raw.isEmpty()) {
            toast("No calculation history yet");
            return;
        }
        final String[] items = raw.split("\n");
        new AlertDialog.Builder(this)
                .setTitle("Calculation History")
                .setItems(items, (dialog, which) -> {
                    String line = items[which];
                    int eq = line.indexOf('=');
                    if (eq > 0) {
                        String val = line.substring(eq + 1).trim();
                        calcExpr.setLength(0);
                        calcExpr.append(val);
                        calcJustEvaluated = false;
                        updateCalcDisplay();
                    }
                })
                .setNegativeButton("Clear", (d, w) ->
                        sp.edit().remove(KEY_CALC_HISTORY).apply())
                .setPositiveButton("Close", null)
                .show();
    }

    // ==================== TAB 4: UNIT CONVERTER ====================

    private void initConverter() {
        convCategorySpinner = findViewById(R.id.conv_category_spinner);
        convFromSpinner = findViewById(R.id.conv_from_spinner);
        convToSpinner = findViewById(R.id.conv_to_spinner);
        convInput = findViewById(R.id.conv_input);
        convResult = findViewById(R.id.conv_result);
        convAllResults = findViewById(R.id.conv_all_results);

        List<String> catNames = new ArrayList<>();
        for (UnitConverterData.Category c : UnitConverterData.CATEGORIES) {
            catNames.add(c.name);
        }
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, R.layout.spinner_item, catNames);
        catAdapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        convCategorySpinner.setAdapter(catAdapter);

        convCategorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                currentConvCat = pos;
                populateUnitSpinners(pos);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        AdapterView.OnItemSelectedListener unitListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                updateConversion();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        };
        convFromSpinner.setOnItemSelectedListener(unitListener);
        convToSpinner.setOnItemSelectedListener(unitListener);

        convInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateConversion();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.conv_swap_btn).setOnClickListener(v -> {
            int f = convFromSpinner.getSelectedItemPosition();
            int t = convToSpinner.getSelectedItemPosition();
            convFromSpinner.setSelection(t);
            convToSpinner.setSelection(f);
            updateConversion();
        });

        populateUnitSpinners(0);
    }

    private void populateUnitSpinners(int catIdx) {
        UnitConverterData.Category cat = UnitConverterData.CATEGORIES[catIdx];
        List<String> unitLabels = new ArrayList<>();
        for (UnitConverterData.Unit u : cat.units) {
            unitLabels.add(u.label);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, unitLabels);
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_item);
        convFromSpinner.setAdapter(adapter);
        convToSpinner.setAdapter(adapter);
        if (cat.units.length > 2 && catIdx == 0) {
            convFromSpinner.setSelection(2); // meter
            convToSpinner.setSelection(1);   // cm
        } else if (cat.units.length > 1) {
            convFromSpinner.setSelection(0);
            convToSpinner.setSelection(1);
        }
        updateConversion();
    }

    private void updateConversion() {
        if (convAllResults == null || convResult == null || convInput == null) return;
        UnitConverterData.Category cat = UnitConverterData.CATEGORIES[currentConvCat];
        String text = convInput.getText().toString().trim();
        double val = 0;
        if (!text.isEmpty() && !text.equals("-") && !text.equals(".")) {
            try {
                val = Double.parseDouble(text);
            } catch (NumberFormatException ignored) {}
        }
        int fromIdx = Math.max(0, convFromSpinner.getSelectedItemPosition());
        int toIdx = Math.max(0, convToSpinner.getSelectedItemPosition());
        if (fromIdx >= cat.units.length || toIdx >= cat.units.length) return;

        double res = UnitConverterData.convert(cat, val, fromIdx, toIdx);
        convResult.setText(UnitConverterData.formatValue(res) + " " + cat.units[toIdx].shortName);

        convAllResults.removeAllViews();
        for (int i = 0; i < cat.units.length; i++) {
            double v = UnitConverterData.convert(cat, val, fromIdx, i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(8), dp(8), dp(8), dp(8));
            if (i % 2 == 0) {
                row.setBackgroundColor(0x18FFFFFF);
            }

            TextView tvName = new TextView(this);
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tvName.setText(cat.units[i].label);
            tvName.setTextColor(getColor(R.color.text_secondary));
            tvName.setTextSize(13f);

            TextView tvVal = new TextView(this);
            tvVal.setText(UnitConverterData.formatValue(v) + " " + cat.units[i].shortName);
            tvVal.setTextColor(i == toIdx ? getColor(R.color.accent_emerald) : getColor(R.color.text_primary));
            tvVal.setTextSize(14f);
            tvVal.setTypeface(null, Typeface.BOLD);

            row.addView(tvName);
            row.addView(tvVal);
            convAllResults.addView(row);
        }
    }

    // ==================== TAB 5: RULER / SCALE ====================

    private void initRuler() {
        rulerView = findViewById(R.id.ruler_view);
        rulerMeasureCm = findViewById(R.id.ruler_measure_cm);
        rulerMeasureIn = findViewById(R.id.ruler_measure_in);

        rulerView.setOnMeasureListener(distMm -> {
            if (rulerMeasureCm != null) {
                rulerMeasureCm.setText(String.format(Locale.US, "%.2f cm  (%.1f mm)", distMm / 10f, distMm));
            }
            if (rulerMeasureIn != null) {
                rulerMeasureIn.setText(String.format(Locale.US, "%.2f in", distMm / 25.4f));
            }
        });

        findViewById(R.id.ruler_btn_rotate).setOnClickListener(v -> {
            rulerView.setHorizontal(!rulerView.isHorizontal());
            toast(rulerView.isHorizontal() ? "Horizontal ruler" : "Vertical ruler");
        });

        findViewById(R.id.ruler_btn_reset).setOnClickListener(v -> rulerView.resetMarkers());

        findViewById(R.id.ruler_btn_calibrate).setOnClickListener(v -> showCalibrationDialog());
    }

    private void showCalibrationDialog() {
        final float cardShortMm = 53.98f; // Standard ATM / CNIC card short edge fits cleanly on phone screen
        final float currentPxPerMm = rulerView.getPxPerMm();

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(14), dp(20), dp(10));
        layout.setGravity(Gravity.CENTER_HORIZONTAL);

        TextView info = new TextView(this);
        info.setText("Place the short edge of a CNIC or ATM card (53.98 mm) against the green bar and adjust the slider until it matches exactly.");
        info.setTextColor(getColor(R.color.text_primary));
        info.setTextSize(13f);
        info.setGravity(Gravity.CENTER);
        info.setPadding(0, 0, 0, dp(16));
        layout.addView(info);

        final View cardPreview = new View(this);
        cardPreview.setBackgroundColor(getColor(R.color.accent_emerald));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                Math.round(cardShortMm * currentPxPerMm), dp(52));
        cardPreview.setLayoutParams(cardLp);
        layout.addView(cardPreview);

        final TextView ppiLabel = new TextView(this);
        ppiLabel.setText(String.format(Locale.US, "Current: %.2f px/mm (~%.0f PPI)",
                currentPxPerMm, currentPxPerMm * 25.4f));
        ppiLabel.setTextColor(getColor(R.color.accent_amber));
        ppiLabel.setTextSize(12f);
        ppiLabel.setPadding(0, dp(12), 0, dp(8));
        layout.addView(ppiLabel);

        // SeekBar range: 8.0 to 28.0 px/mm (step 0.05 => 400 steps)
        final SeekBar seek = new SeekBar(this);
        seek.setMax(400);
        int initProgress = Math.round((currentPxPerMm - 8.0f) / 0.05f);
        seek.setProgress(Math.max(0, Math.min(400, initProgress)));
        LinearLayout.LayoutParams seekLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        seek.setLayoutParams(seekLp);
        layout.addView(seek);

        DisplayMetrics dm = getResources().getDisplayMetrics();
        final int maxPxWidth = Math.round(dm.widthPixels * 0.86f);
        final float[] chosenPxPerMm = {currentPxPerMm};

        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                float val = 8.0f + progress * 0.05f;
                chosenPxPerMm[0] = val;
                int w = Math.min(maxPxWidth, Math.round(cardShortMm * val));
                cardPreview.getLayoutParams().width = w;
                cardPreview.requestLayout();
                ppiLabel.setText(String.format(Locale.US, "Setting: %.2f px/mm (~%.0f PPI)", val, val * 25.4f));
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        new AlertDialog.Builder(this)
                .setTitle("Calibrate Ruler")
                .setView(layout)
                .setPositiveButton("Save", (d, which) -> {
                    rulerView.setCalibrationFactor(chosenPxPerMm[0]);
                    toast("Ruler calibrated");
                })
                .setNeutralButton("Default (440 PPI)", (d, which) -> {
                    rulerView.resetCalibration();
                    toast("Reset to default calibration");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==================== HELPERS ====================

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String msg) {
        try {
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }
}
