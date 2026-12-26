package com.gravity.urdutoolkit;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.view.MotionEvent;
import android.view.View;

public class RulerView extends View {

    public interface OnMeasureListener {
        void onMeasureChanged(float distanceMm);
    }

    public static final String KEY_PX_PER_MM_V = "ruler_px_per_mm_v";
    public static final String KEY_PX_PER_MM_H = "ruler_px_per_mm_h";

    private boolean horizontal = false;
    private float pxPerMm = 17.32f; // default ~440 PPI / 25.4 (Infinix Hot 60 Pro!)
    private float markerA = 0f; // in mm
    private float markerB = 50f; // in mm
    private int draggingMarker = 0; // 0 none, 1 A, 2 B
    private boolean initializedMarkers = false;

    private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rulerFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMajor = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickMinor = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textInchPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badgeText = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint zonePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lineAPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lineBPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tempRect = new RectF();

    private OnMeasureListener listener;

    public RulerView(Context context) {
        super(context);
        init(context);
    }

    public RulerView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private float sp(float v) {
        return v * getResources().getDisplayMetrics().scaledDensity;
    }

    private void init(Context ctx) {
        loadCalibration(ctx);

        bgPaint.setColor(0xFF0B1120);
        rulerFill.setColor(0xFF141E33);

        tickMajor.setColor(0xFFF8FAFC);
        tickMajor.setStrokeWidth(dp(1.4f));
        tickMid.setColor(0xFF94A3B8);
        tickMid.setStrokeWidth(dp(1.0f));
        tickMinor.setColor(0xFF475569);
        tickMinor.setStrokeWidth(dp(0.75f));

        textPaint.setColor(0xFFF8FAFC);
        textPaint.setTextSize(sp(13f));
        textPaint.setFakeBoldText(true);

        textInchPaint.setColor(0xFFF59E0B);
        textInchPaint.setTextSize(sp(12.5f));
        textInchPaint.setFakeBoldText(true);

        zonePaint.setColor(0x2810B981);

        lineAPaint.setColor(0xFF10B981);
        lineAPaint.setStrokeWidth(dp(2.0f));

        lineBPaint.setColor(0xFF3B82F6);
        lineBPaint.setStrokeWidth(dp(2.0f));

        badgePaint.setColor(0xFF10B981);
        badgeText.setColor(0xFFFFFFFF);
        badgeText.setTextSize(sp(12f));
        badgeText.setFakeBoldText(true);
        badgeText.setTextAlign(Paint.Align.CENTER);
    }

    public void setOnMeasureListener(OnMeasureListener l) {
        this.listener = l;
    }

    public void loadCalibration(Context ctx) {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        float defaultVal = (horizontal ? dm.xdpi : dm.ydpi) / 25.4f;
        if (defaultVal < 5f || defaultVal > 40f) {
            defaultVal = dm.densityDpi / 25.4f;
        }
        SharedPreferences sp = ctx.getSharedPreferences(SystemControlHelper.PREFS_NAME, Context.MODE_PRIVATE);
        String key = horizontal ? KEY_PX_PER_MM_H : KEY_PX_PER_MM_V;
        pxPerMm = sp.getFloat(key, defaultVal);
    }

    public void setCalibrationFactor(float newPxPerMm) {
        if (newPxPerMm < 6f) newPxPerMm = 6f;
        if (newPxPerMm > 35f) newPxPerMm = 35f;
        this.pxPerMm = newPxPerMm;
        String key = horizontal ? KEY_PX_PER_MM_H : KEY_PX_PER_MM_V;
        getContext().getSharedPreferences(SystemControlHelper.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putFloat(key, newPxPerMm)
                .apply();
        invalidate();
        notifyListener();
    }

    public void resetCalibration() {
        String key = horizontal ? KEY_PX_PER_MM_H : KEY_PX_PER_MM_V;
        getContext().getSharedPreferences(SystemControlHelper.PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(key)
                .apply();
        loadCalibration(getContext());
        invalidate();
        notifyListener();
    }

    public float getPxPerMm() {
        return pxPerMm;
    }

    public void setHorizontal(boolean horiz) {
        this.horizontal = horiz;
        initializedMarkers = false;
        loadCalibration(getContext());
        invalidate();
    }

    public boolean isHorizontal() {
        return horizontal;
    }

    public float getMeasuredMm() {
        return Math.abs(markerB - markerA);
    }

    public void resetMarkers() {
        markerA = 0f;
        markerB = 50f;
        invalidate();
        notifyListener();
    }

    private void notifyListener() {
        if (listener != null) {
            listener.onMeasureChanged(getMeasuredMm());
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        float padPx = 28f;

        if (!initializedMarkers) {
            float maxMm = ((horizontal ? w : h) - 2 * padPx) / pxPerMm;
            markerA = 0f;
            markerB = Math.min(50f, Math.max(10f, maxMm * 0.45f));
            initializedMarkers = true;
            notifyListener();
        }

        canvas.drawRect(0, 0, w, h, bgPaint);

        if (!horizontal) {
            drawVerticalRuler(canvas, w, h, padPx);
        } else {
            drawHorizontalRuler(canvas, w, h, padPx);
        }
    }

    private void drawVerticalRuler(Canvas canvas, int w, int h, float startY) {
        // Subtle side ruler strips
        canvas.drawRect(0, 0, w * 0.28f, h, rulerFill);
        canvas.drawRect(w * 0.72f, 0, w, h, rulerFill);

        // Highlight measurement zone between marker A and B
        float yA = startY + markerA * pxPerMm;
        float yB = startY + markerB * pxPerMm;
        float yTop = Math.min(yA, yB);
        float yBot = Math.max(yA, yB);
        canvas.drawRect(0, yTop, w, yBot, zonePaint);

        int maxMm = (int) Math.ceil((h - startY) / pxPerMm);

        // Left side: cm / mm
        tickMajor.setColor(0xFFF8FAFC);
        tickMid.setColor(0xFF94A3B8);
        tickMinor.setColor(0xFF475569);
        for (int mm = 0; mm <= maxMm; mm++) {
            float y = startY + mm * pxPerMm;
            if (y > h) break;
            if (mm % 10 == 0) {
                canvas.drawLine(0, y, dp(30f), y, tickMajor);
                textPaint.setTextAlign(Paint.Align.LEFT);
                canvas.drawText(String.valueOf(mm / 10), dp(35f), y + dp(4.5f), textPaint);
            } else if (mm % 5 == 0) {
                canvas.drawLine(0, y, dp(20f), y, tickMid);
            } else {
                canvas.drawLine(0, y, dp(11f), y, tickMinor);
            }
        }
        textPaint.setTextSize(sp(11f));
        canvas.drawText("cm", dp(8f), h - dp(8f), textPaint);
        textPaint.setTextSize(sp(13f));

        // Right side: inches (1/16")
        float pxPerSixteenth = (pxPerMm * 25.4f) / 16f;
        int maxSixteenths = (int) Math.ceil((h - startY) / pxPerSixteenth);
        Paint inchMajor = new Paint(tickMajor);
        inchMajor.setColor(0xFFF59E0B);
        Paint inchMid = new Paint(tickMid);
        inchMid.setColor(0xFFD97706);
        for (int s = 0; s <= maxSixteenths; s++) {
            float y = startY + s * pxPerSixteenth;
            if (y > h) break;
            if (s % 16 == 0) {
                canvas.drawLine(w - dp(30f), y, w, y, inchMajor);
                textInchPaint.setTextAlign(Paint.Align.RIGHT);
                canvas.drawText(String.valueOf(s / 16), w - dp(35f), y + dp(4.5f), textInchPaint);
            } else if (s % 8 == 0) {
                canvas.drawLine(w - dp(22f), y, w, y, inchMid);
            } else if (s % 4 == 0) {
                canvas.drawLine(w - dp(16f), y, w, y, tickMid);
            } else if (s % 2 == 0) {
                canvas.drawLine(w - dp(11f), y, w, y, tickMinor);
            } else {
                canvas.drawLine(w - dp(7f), y, w, y, tickMinor);
            }
        }
        textInchPaint.setTextAlign(Paint.Align.RIGHT);
        textInchPaint.setTextSize(sp(11f));
        canvas.drawText("in", w - dp(8f), h - dp(8f), textInchPaint);
        textInchPaint.setTextSize(sp(12.5f));

        // Draggable caliper lines A & B
        canvas.drawLine(0, yA, w, yA, lineAPaint);
        drawHandle(canvas, w * 0.5f, yA, "A", 0xFF10B981);

        canvas.drawLine(0, yB, w, yB, lineBPaint);
        drawHandle(canvas, w * 0.5f, yB, "B", 0xFF3B82F6);

        // Center live distance label
        float midY = (yTop + yBot) * 0.5f;
        float distMm = Math.abs(markerB - markerA);
        if (yBot - yTop > dp(44f)) {
            badgePaint.setColor(0xE61E293B);
            String label = String.format(java.util.Locale.US, "%.1f cm  |  %.2f in", distMm / 10f, distMm / 25.4f);
            float bw = badgeText.measureText(label) + dp(20f);
            tempRect.set(w * 0.5f - bw * 0.5f, midY - dp(13f), w * 0.5f + bw * 0.5f, midY + dp(13f));
            canvas.drawRoundRect(tempRect, dp(13f), dp(13f), badgePaint);
            canvas.drawText(label, w * 0.5f, midY + dp(4.5f), badgeText);
        }
    }

    private void drawHorizontalRuler(Canvas canvas, int w, int h, float startX) {
        canvas.drawRect(0, 0, w, h * 0.28f, rulerFill);
        canvas.drawRect(0, h * 0.72f, w, h, rulerFill);

        float xA = startX + markerA * pxPerMm;
        float xB = startX + markerB * pxPerMm;
        float xL = Math.min(xA, xB);
        float xR = Math.max(xA, xB);
        canvas.drawRect(xL, 0, xR, h, zonePaint);

        int maxMm = (int) Math.ceil((w - startX) / pxPerMm);
        for (int mm = 0; mm <= maxMm; mm++) {
            float x = startX + mm * pxPerMm;
            if (x > w) break;
            if (mm % 10 == 0) {
                canvas.drawLine(x, 0, x, dp(28f), tickMajor);
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(String.valueOf(mm / 10), x, dp(42f), textPaint);
            } else if (mm % 5 == 0) {
                canvas.drawLine(x, 0, x, dp(19f), tickMid);
            } else {
                canvas.drawLine(x, 0, x, dp(11f), tickMinor);
            }
        }

        float pxPerSixteenth = (pxPerMm * 25.4f) / 16f;
        int maxSixteenths = (int) Math.ceil((w - startX) / pxPerSixteenth);
        Paint inchMajor = new Paint(tickMajor);
        inchMajor.setColor(0xFFF59E0B);
        Paint inchMid = new Paint(tickMid);
        inchMid.setColor(0xFFD97706);
        for (int s = 0; s <= maxSixteenths; s++) {
            float x = startX + s * pxPerSixteenth;
            if (x > w) break;
            if (s % 16 == 0) {
                canvas.drawLine(x, h - dp(28f), x, h, inchMajor);
                textInchPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(String.valueOf(s / 16), x, h - dp(34f), textInchPaint);
            } else if (s % 8 == 0) {
                canvas.drawLine(x, h - dp(21f), x, h, inchMid);
            } else if (s % 4 == 0) {
                canvas.drawLine(x, h - dp(15f), x, h, tickMid);
            } else if (s % 2 == 0) {
                canvas.drawLine(x, h - dp(10f), x, h, tickMinor);
            } else {
                canvas.drawLine(x, h - dp(6f), x, h, tickMinor);
            }
        }

        canvas.drawLine(xA, 0, xA, h, lineAPaint);
        drawHandle(canvas, xA, h * 0.5f, "A", 0xFF10B981);

        canvas.drawLine(xB, 0, xB, h, lineBPaint);
        drawHandle(canvas, xB, h * 0.5f, "B", 0xFF3B82F6);
    }

    private void drawHandle(Canvas canvas, float cx, float cy, String tag, int color) {
        badgePaint.setColor(color);
        canvas.drawCircle(cx, cy, dp(16f), badgePaint);
        canvas.drawText(tag, cx, cy + dp(4.5f), badgeText);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float padPx = 28f;
        float coord = horizontal ? event.getX() : event.getY();
        float maxCoord = (horizontal ? getWidth() : getHeight()) - 8f;
        float posA = padPx + markerA * pxPerMm;
        float posB = padPx + markerB * pxPerMm;

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                float dA = Math.abs(coord - posA);
                float dB = Math.abs(coord - posB);
                draggingMarker = (dA <= dB) ? 1 : 2;
                updateDraggedMarker(coord, padPx, maxCoord);
                return true;
            case MotionEvent.ACTION_MOVE:
                updateDraggedMarker(coord, padPx, maxCoord);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                draggingMarker = 0;
                getParent().requestDisallowInterceptTouchEvent(false);
                return true;
        }
        return super.onTouchEvent(event);
    }

    private void updateDraggedMarker(float coord, float padPx, float maxCoord) {
        float clamped = Math.max(padPx, Math.min(maxCoord, coord));
        float mm = (clamped - padPx) / pxPerMm;
        if (draggingMarker == 1) markerA = mm;
        else if (draggingMarker == 2) markerB = mm;
        invalidate();
        notifyListener();
    }
}
