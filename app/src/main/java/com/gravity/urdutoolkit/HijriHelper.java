package com.gravity.urdutoolkit;

import android.content.Context;
import android.icu.util.IslamicCalendar;

import java.util.Calendar;

public final class HijriHelper {

    public static final String KEY_HIJRI_OFFSET = "hijri_offset";

    public static final String[] HIJRI_MONTHS = {
            "Muharram",
            "Safar",
            "Rabi' al-Awwal",
            "Rabi' al-Thani",
            "Jumada al-Ula",
            "Jumada al-Thani",
            "Rajab",
            "Sha'ban",
            "Ramadan",
            "Shawwal",
            "Dhul-Qi'dah",
            "Dhul-Hijjah"
    };

    public static final String[] GREG_MONTHS = {
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
    };

    public static final String[] DAYS_FULL = {
            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    };

    public static final String[] DAYS_SHORT = {
            "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"
    };

    private HijriHelper() {}

    public static int getOffset(Context ctx) {
        return ctx.getSharedPreferences(SystemControlHelper.PREFS_NAME, Context.MODE_PRIVATE)
                .getInt(KEY_HIJRI_OFFSET, 0);
    }

    public static void setOffset(Context ctx, int offset) {
        if (offset < -2) offset = -2;
        if (offset > 2) offset = 2;
        ctx.getSharedPreferences(SystemControlHelper.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_HIJRI_OFFSET, offset)
                .apply();
    }

    public static int[] toHijri(int gregYear, int gregMonth0, int gregDay, int offsetDays) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.clear();
            cal.set(gregYear, gregMonth0, gregDay, 12, 0, 0);
            if (offsetDays != 0) {
                cal.add(Calendar.DAY_OF_MONTH, offsetDays);
            }
            IslamicCalendar ic = new IslamicCalendar();
            try {
                ic.setCalculationType(IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
            } catch (Throwable ignored) {}
            ic.setTimeInMillis(cal.getTimeInMillis());
            int hYear = ic.get(IslamicCalendar.YEAR);
            int hMonth = ic.get(IslamicCalendar.MONTH); // 0..11
            int hDay = ic.get(IslamicCalendar.DAY_OF_MONTH);
            return new int[]{hYear, hMonth, hDay};
        } catch (Throwable ignored) {
            return new int[]{1448, 0, 1};
        }
    }

    public static String formatHijri(int[] h) {
        String m = (h[1] >= 0 && h[1] < 12) ? HIJRI_MONTHS[h[1]] : "";
        return h[2] + " " + m + " " + h[0] + " AH";
    }

    public static String getIslamicEvent(int hMonth0, int hDay) {
        if (hMonth0 == 0 && hDay == 1) return "1st Muharram — Islamic New Year";
        if (hMonth0 == 0 && hDay == 10) return "Day of Ashura (10 Muharram)";
        if (hMonth0 == 2 && hDay == 12) return "Eid Milad-un-Nabi";
        if (hMonth0 == 6 && hDay == 27) return "Shab-e-Miraj";
        if (hMonth0 == 7 && hDay == 15) return "Shab-e-Barat";
        if (hMonth0 == 8 && hDay == 1) return "1st Ramadan";
        if (hMonth0 == 8 && hDay == 27) return "Laylat-ul-Qadr (27 Ramadan)";
        if (hMonth0 == 9 && hDay == 1) return "Eid al-Fitr";
        if (hMonth0 == 11 && hDay == 9) return "Day of Arafah";
        if (hMonth0 == 11 && hDay == 10) return "Eid al-Adha";
        return null;
    }
}
