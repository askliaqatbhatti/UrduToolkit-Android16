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
            new Category("Length", false, new Unit[]{
                    new Unit("Millimeter (mm)", "mm", 0.001),
                    new Unit("Centimeter (cm)", "cm", 0.01),
                    new Unit("Meter (m)", "m", 1.0),
                    new Unit("Kilometer (km)", "km", 1000.0),
                    new Unit("Inch (in)", "in", 0.0254),
                    new Unit("Foot (ft)", "ft", 0.3048),
                    new Unit("Yard (yd)", "yd", 0.9144),
                    new Unit("Mile (mi)", "mi", 1609.344)
            }),
            // Weight (base: gram) — includes Pakistani traditional units
            new Category("Weight", false, new Unit[]{
                    new Unit("Milligram (mg)", "mg", 0.001),
                    new Unit("Gram (g)", "g", 1.0),
                    new Unit("Kilogram (kg)", "kg", 1000.0),
                    new Unit("Tonne (t)", "t", 1_000_000.0),
                    new Unit("Ounce (oz)", "oz", 28.349523125),
                    new Unit("Pound (lb)", "lb", 453.59237),
                    new Unit("Masha", "masha", 0.972),
                    new Unit("Tola", "tola", 11.6638038),
                    new Unit("Seer", "seer", 933.1043),
                    new Unit("Maund (40 kg)", "maund", 40_000.0)
            }),
            // Area (base: sq meter) — includes Pakistani land units
            new Category("Area", false, new Unit[]{
                    new Unit("Sq. Centimeter (cm²)", "cm²", 0.0001),
                    new Unit("Sq. Meter (m²)", "m²", 1.0),
                    new Unit("Sq. Foot (ft²)", "ft²", 0.09290304),
                    new Unit("Sq. Yard (yd²)", "yd²", 0.83612736),
                    new Unit("Marla (272.25 ft²)", "marla", 25.29285264),
                    new Unit("Marla (225 ft²)", "marla(225)", 20.903184),
                    new Unit("Kanal (20 Marla)", "kanal", 505.8570528),
                    new Unit("Acre", "acre", 4046.8564224),
                    new Unit("Hectare (ha)", "ha", 10_000.0),
                    new Unit("Sq. Kilometer (km²)", "km²", 1_000_000.0)
            }),
            // Temperature (special formula)
            new Category("Temperature", true, new Unit[]{
                    new Unit("Celsius (°C)", "°C", 1.0),
                    new Unit("Fahrenheit (°F)", "°F", 1.0),
                    new Unit("Kelvin (K)", "K", 1.0)
            }),
            // Volume (base: liter)
            new Category("Volume", false, new Unit[]{
                    new Unit("Milliliter (mL)", "mL", 0.001),
                    new Unit("Liter (L)", "L", 1.0),
                    new Unit("Cup", "cup", 0.236588),
                    new Unit("Pint (pt)", "pt", 0.473176),
                    new Unit("US Gallon (gal)", "gal", 3.785411784),
                    new Unit("Cubic Meter (m³)", "m³", 1000.0)
            }),
            // Speed (base: m/s)
            new Category("Speed", false, new Unit[]{
                    new Unit("Meters/sec (m/s)", "m/s", 1.0),
                    new Unit("Kilometers/hr (km/h)", "km/h", 1.0 / 3.6),
                    new Unit("Miles/hr (mph)", "mph", 0.44704),
                    new Unit("Knot (kn)", "kn", 0.514444444)
            }),
            // Time (base: second)
            new Category("Time", false, new Unit[]{
                    new Unit("Second (s)", "s", 1.0),
                    new Unit("Minute (min)", "min", 60.0),
                    new Unit("Hour (hr)", "hr", 3600.0),
                    new Unit("Day", "d", 86_400.0),
                    new Unit("Week", "wk", 604_800.0),
                    new Unit("Month (30 days)", "mo", 2_592_000.0),
                    new Unit("Year (365 days)", "yr", 31_536_000.0)
            }),
            // Digital storage (base: byte, 1024-based)
            new Category("Data Storage", false, new Unit[]{
                    new Unit("Byte (B)", "B", 1.0),
                    new Unit("Kilobyte (KB)", "KB", 1024.0),
                    new Unit("Megabyte (MB)", "MB", 1024.0 * 1024.0),
                    new Unit("Gigabyte (GB)", "GB", 1024.0 * 1024.0 * 1024.0),
                    new Unit("Terabyte (TB)", "TB", 1024.0 * 1024.0 * 1024.0 * 1024.0)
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
