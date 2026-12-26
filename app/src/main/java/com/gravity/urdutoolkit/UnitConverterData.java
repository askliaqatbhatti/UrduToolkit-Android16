package com.gravity.urdutoolkit;

public final class UnitConverterData {

    public static final class Unit {
        public final String label;
        public final String shortName;
        public final double toBase; // factor to convert into category base unit

        public Unit(String label, String shortName, double toBase) {
            this.label = label;
            this.shortName = shortName;
            this.toBase = toBase;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    public static final class Category {
        public final String name;
        public final boolean isTemperature;
        public final Unit[] units;

        public Category(String name, boolean isTemperature, Unit[] units) {
            this.name = name;
            this.isTemperature = isTemperature;
            this.units = units;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static final Category[] CATEGORIES = {
            // Length (base: meter)
            new Category("لمبائی (Length)", false, new Unit[]{
                    new Unit("ملی میٹر (mm)", "mm", 0.001),
                    new Unit("سینٹی میٹر (cm)", "cm", 0.01),
                    new Unit("میٹر (m)", "m", 1.0),
                    new Unit("کلومیٹر (km)", "km", 1000.0),
                    new Unit("انچ (in)", "in", 0.0254),
                    new Unit("فٹ (ft)", "ft", 0.3048),
                    new Unit("گز (yd)", "yd", 0.9144),
                    new Unit("میل (mi)", "mi", 1609.344)
            }),
            // Weight (base: gram) — includes Pakistani units
            new Category("وزن (Weight)", false, new Unit[]{
                    new Unit("ملی گرام (mg)", "mg", 0.001),
                    new Unit("گرام (g)", "g", 1.0),
                    new Unit("کلوگرام (kg)", "kg", 1000.0),
                    new Unit("ٹن (tonne)", "t", 1_000_000.0),
                    new Unit("اونس (oz)", "oz", 28.349523125),
                    new Unit("پاؤنڈ (lb)", "lb", 453.59237),
                    new Unit("ماشہ (Masha)", "ماشہ", 0.972),
                    new Unit("تولہ (Tola)", "تولہ", 11.6638038),
                    new Unit("سیر (Seer)", "سیر", 933.1043),
                    new Unit("من (40 kg Maund)", "من", 40_000.0)
            }),
            // Area (base: sq meter) — includes Pakistani land units (Marla / Kanal)
            new Category("رقبہ (Area)", false, new Unit[]{
                    new Unit("مربع سینٹی میٹر (cm²)", "cm²", 0.0001),
                    new Unit("مربع میٹر (m²)", "m²", 1.0),
                    new Unit("مربع فٹ (ft²)", "ft²", 0.09290304),
                    new Unit("مربع گز (yd²)", "yd²", 0.83612736),
                    new Unit("مرلہ (272.25 ft²)", "مرلہ", 25.29285264),
                    new Unit("مرلہ چھوٹا (225 ft²)", "مرلہ(225)", 20.903184),
                    new Unit("کنال (20 مرلہ)", "کنال", 505.8570528),
                    new Unit("ایکڑ (Acre)", "ایکڑ", 4046.8564224),
                    new Unit("ہیکٹر (Hectare)", "ha", 10_000.0),
                    new Unit("مربع کلومیٹر (km²)", "km²", 1_000_000.0)
            }),
            // Temperature (special formula)
            new Category("درجہ حرارت (Temperature)", true, new Unit[]{
                    new Unit("سیلسیس (°C)", "°C", 1.0),
                    new Unit("فارن ہائیٹ (°F)", "°F", 1.0),
                    new Unit("کیلون (K)", "K", 1.0)
            }),
            // Volume (base: liter)
            new Category("حجم (Volume)", false, new Unit[]{
                    new Unit("ملی لیٹر (mL)", "mL", 0.001),
                    new Unit("لیٹر (L)", "L", 1.0),
                    new Unit("کپ (Cup)", "cup", 0.236588),
                    new Unit("پنٹ (Pint)", "pt", 0.473176),
                    new Unit("گیلن (US Gal)", "gal", 3.785411784),
                    new Unit("مکعب میٹر (m³)", "m³", 1000.0)
            }),
            // Speed (base: m/s)
            new Category("رفتار (Speed)", false, new Unit[]{
                    new Unit("میٹر/سیکنڈ (m/s)", "m/s", 1.0),
                    new Unit("کلومیٹر/گھنٹہ (km/h)", "km/h", 1.0 / 3.6),
                    new Unit("میل/گھنٹہ (mph)", "mph", 0.44704),
                    new Unit("ناٹ (Knot)", "kn", 0.514444444)
            }),
            // Time (base: second)
            new Category("وقت (Time)", false, new Unit[]{
                    new Unit("سیکنڈ (s)", "s", 1.0),
                    new Unit("منٹ (min)", "min", 60.0),
                    new Unit("گھنٹہ (hr)", "hr", 3600.0),
                    new Unit("دن (Day)", "دن", 86_400.0),
                    new Unit("ہفتہ (Week)", "ہفتہ", 604_800.0),
                    new Unit("مہینہ (30 دن)", "ماہ", 2_592_000.0),
                    new Unit("سال (365 دن)", "سال", 31_536_000.0)
            }),
            // Digital storage (base: byte, 1024-based)
            new Category("ڈیٹا (Storage)", false, new Unit[]{
                    new Unit("بائٹ (B)", "B", 1.0),
                    new Unit("کلوبائٹ (KB)", "KB", 1024.0),
                    new Unit("میگابائٹ (MB)", "MB", 1024.0 * 1024.0),
                    new Unit("گیگابائٹ (GB)", "GB", 1024.0 * 1024.0 * 1024.0),
                    new Unit("ٹیرابائٹ (TB)", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0)
            })
    };

    private UnitConverterData() {}

    public static double convert(Category cat, double value, int fromIdx, int toIdx) {
        if (fromIdx == toIdx) return value;
        if (cat.isTemperature) {
            double c;
            if (fromIdx == 0) c = value;
            else if (fromIdx == 1) c = (value - 32.0) * 5.0 / 9.0;
            else c = value - 273.15;

            if (toIdx == 0) return c;
            else if (toIdx == 1) return (c * 9.0 / 5.0) + 32.0;
            else return c + 273.15;
        }
        double base = value * cat.units[fromIdx].toBase;
        return base / cat.units[toIdx].toBase;
    }

    public static String formatValue(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return "0";
        if (Math.abs(v) < 1e-12) return "0";
        double abs = Math.abs(v);
        if (abs >= 1e11 || (abs > 0 && abs < 1e-5)) {
            return String.format(java.util.Locale.US, "%.5E", v).replaceAll("\\.?0+E", "E");
        }
        java.math.BigDecimal bd = java.math.BigDecimal.valueOf(v)
                .setScale(6, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros();
        return bd.toPlainString();
    }
}
