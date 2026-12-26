package com.gravity.urdutoolkit;

import android.content.Context;
import android.icu.util.IslamicCalendar;

import java.util.Calendar;

public final class HijriHelper {

    public static final String KEY_HIJRI_OFFSET = "hijri_offset";

    public static final String[] URDU_HIJRI_MONTHS = {
            "محرم الحرام",
            "صفر المظفر",
            "ربیع الاول",
            "ربیع الثانی",
            "جمادی الاول",
            "جمادی الثانی",
            "رجب المرجب",
            "شعبان المعظم",
            "رمضان المبارک",
            "شوال المکرم",
            "ذوالقعدہ",
            "ذوالحجہ"
    };

    public static final String[] URDU_GREG_MONTHS = {
            "جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون",
            "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    };

    public static final String[] URDU_DAYS_SHORT = {
            "اتوار", "پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ"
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
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(gregYear, gregMonth0, gregDay, 12, 0, 0);
        if (offsetDays != 0) {
            cal.add(Calendar.DAY_OF_MONTH, offsetDays);
        }
        IslamicCalendar ic = new IslamicCalendar();
        ic.setCalculationType(IslamicCalendar.CalculationType.ISLAMIC_UMALQURA);
        ic.setTimeInMillis(cal.getTimeInMillis());
        int hYear = ic.get(IslamicCalendar.YEAR);
        int hMonth = ic.get(IslamicCalendar.MONTH); // 0..11
        int hDay = ic.get(IslamicCalendar.DAY_OF_MONTH);
        return new int[]{hYear, hMonth, hDay};
    }

    public static String formatHijri(int[] h) {
        String m = (h[1] >= 0 && h[1] < 12) ? URDU_HIJRI_MONTHS[h[1]] : "";
        return h[2] + " " + m + " " + h[0] + " ہجری";
    }

    public static String getIslamicEvent(int hMonth0, int hDay) {
        if (hMonth0 == 0 && hDay == 1) return "یکم محرم — اسلامی نیا سال";
        if (hMonth0 == 0 && hDay == 10) return "یومِ عاشورہ (10 محرم)";
        if (hMonth0 == 2 && hDay == 12) return "عید میلاد النبی ﷺ";
        if (hMonth0 == 6 && hDay == 27) return "شبِ معراج";
        if (hMonth0 == 7 && hDay == 15) return "شبِ برأت";
        if (hMonth0 == 8 && hDay == 1) return "یکم رمضان المبارک";
        if (hMonth0 == 8 && hDay == 27) return "شبِ قدر (27 رمضان)";
        if (hMonth0 == 9 && hDay == 1) return "عید الفطر";
        if (hMonth0 == 11 && hDay == 9) return "یومِ عرفہ";
        if (hMonth0 == 11 && hDay == 10) return "عید الاضحیٰ";
        return null;
    }
}
