package com.gravity.urdutoolkit;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class ExpressionEvaluator {

    private ExpressionEvaluator() {}

    public static double evaluate(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Empty");
        }
        String expr = normalize(raw);
        Parser parser = new Parser(expr);
        double result = parser.parse();
        if (Double.isNaN(result) || Double.isInfinite(result)) {
            throw new ArithmeticException("Undefined");
        }
        return result;
    }

    public static String formatNumber(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return "Error";
        }
        if (Math.abs(value) < 1e-12) {
            return "0";
        }
        double abs = Math.abs(value);
        if (abs >= 1e12 || (abs > 0 && abs < 1e-8)) {
            return String.format(java.util.Locale.US, "%.6E", value)
                    .replaceAll("\\.?0+E", "E");
        }
        BigDecimal bd = BigDecimal.valueOf(value).setScale(10, RoundingMode.HALF_UP).stripTrailingZeros();
        return bd.toPlainString();
    }

    private static String normalize(String s) {
        s = s.replace(" ", "")
                .replace("×", "*")
                .replace("÷", "/")
                .replace("−", "-")
                .replace("π", "(" + Math.PI + ")")
                .replace("√(", "sqrt(")
                .replace("√", "sqrt");
        // Balance trailing open parentheses softly
        int open = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') open++;
            else if (c == ')') open--;
        }
        if (open > 0) {
            StringBuilder sb = new StringBuilder(s);
            for (int i = 0; i < open; i++) sb.append(')');
            s = sb.toString();
        }
        return s;
    }

    private static final class Parser {
        private final String s;
        private int pos = -1;
        private int ch;

        Parser(String s) {
            this.s = s;
            nextChar();
        }

        private void nextChar() {
            ch = (++pos < s.length()) ? s.charAt(pos) : -1;
        }

        private boolean eat(int charToEat) {
            while (ch == ' ') nextChar();
            if (ch == charToEat) {
                nextChar();
                return true;
            }
            return false;
        }

        double parse() {
            double x = parseExpression();
            if (pos < s.length()) {
                throw new IllegalArgumentException("Unexpected: " + (char) ch);
            }
            return x;
        }

        private double parseExpression() {
            double x = parseTerm();
            while (true) {
                if (eat('+')) {
                    double rhs = parseTerm();
                    x += rhs;
                } else if (eat('-')) {
                    double rhs = parseTerm();
                    x -= rhs;
                } else {
                    return x;
                }
            }
        }

        private double parseTerm() {
            double x = parseFactor();
            while (true) {
                if (eat('*')) {
                    x *= parseFactor();
                } else if (eat('/')) {
                    double d = parseFactor();
                    if (d == 0.0) throw new ArithmeticException("Divide by zero");
                    x /= d;
                } else if (eat('%')) {
                    // Percentage of left value if followed by nothing/op, else modulo?
                    // Standard calculator behavior: x% = x / 100
                    x = x / 100.0;
                } else if (ch == '(' || Character.isLetter(ch)) {
                    // Implicit multiplication e.g. 2(3+4)
                    x *= parseFactor();
                } else {
                    return x;
                }
            }
        }

        private double parseFactor() {
            if (eat('+')) return +parseFactor();
            if (eat('-')) return -parseFactor();

            double x;
            int startPos = this.pos;

            if (eat('(')) {
                x = parseExpression();
                if (!eat(')')) throw new IllegalArgumentException("Missing ')'");
            } else if ((ch >= '0' && ch <= '9') || ch == '.') {
                while ((ch >= '0' && ch <= '9') || ch == '.') nextChar();
                // Scientific notation E
                if (ch == 'E' || ch == 'e') {
                    nextChar();
                    if (ch == '+' || ch == '-') nextChar();
                    while (ch >= '0' && ch <= '9') nextChar();
                }
                x = Double.parseDouble(s.substring(startPos, this.pos));
            } else if (ch >= 'a' && ch <= 'z') {
                while (ch >= 'a' && ch <= 'z') nextChar();
                String func = s.substring(startPos, this.pos);
                x = parseFactor();
                switch (func) {
                    case "sqrt":
                        if (x < 0) throw new ArithmeticException("Negative sqrt");
                        x = Math.sqrt(x);
                        break;
                    case "sin":
                        x = Math.sin(Math.toRadians(x));
                        break;
                    case "cos":
                        x = Math.cos(Math.toRadians(x));
                        break;
                    case "tan":
                        x = Math.tan(Math.toRadians(x));
                        break;
                    case "log":
                        if (x <= 0) throw new ArithmeticException("Log domain");
                        x = Math.log10(x);
                        break;
                    case "ln":
                        if (x <= 0) throw new ArithmeticException("Ln domain");
                        x = Math.log(x);
                        break;
                    default:
                        throw new IllegalArgumentException("Unknown function: " + func);
                }
            } else {
                throw new IllegalArgumentException("Unexpected char: " + (char) ch);
            }

            if (eat('^')) {
                x = Math.pow(x, parseFactor());
            }
            if (ch == '%') {
                nextChar();
                x = x / 100.0;
            }
            return x;
        }
    }
}
