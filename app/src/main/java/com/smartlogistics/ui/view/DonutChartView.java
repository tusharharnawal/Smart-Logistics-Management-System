package com.smartlogistics.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight Donut Chart with center KPI readout and side legend.
 */
public class DonutChartView extends View {

    public static class Slice {
        public final String label;
        public final float value;
        public final int color;

        public Slice(String label, float value, int color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    private final List<Slice> slices = new ArrayList<>();
    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bgRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerValuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint centerLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint legendPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private String centerValue = "0";
    private String centerSubtitle = "Total";

    public DonutChartView(Context context) {
        this(context, null);
    }

    public DonutChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float d = context.getResources().getDisplayMetrics().density;

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);

        bgRingPaint.setStyle(Paint.Style.STROKE);
        bgRingPaint.setColor(Color.parseColor("#E2E8F0"));

        centerValuePaint.setColor(Color.parseColor("#0F172A"));
        centerValuePaint.setTextSize(19f * d);
        centerValuePaint.setFakeBoldText(true);
        centerValuePaint.setTextAlign(Paint.Align.CENTER);

        centerLabelPaint.setColor(Color.parseColor("#64748B"));
        centerLabelPaint.setTextSize(10f * d);
        centerLabelPaint.setTextAlign(Paint.Align.CENTER);

        legendPaint.setColor(Color.parseColor("#334155"));
        legendPaint.setTextSize(11.5f * d);
    }

    public void setData(List<Slice> newSlices, String centerVal, String centerSub) {
        slices.clear();
        if (newSlices != null) slices.addAll(newSlices);
        this.centerValue = centerVal == null ? "0" : centerVal;
        this.centerSubtitle = centerSub == null ? "" : centerSub;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float d = getResources().getDisplayMetrics().density;
        float h = getHeight();
        float w = getWidth();
        if (h <= 0 || w <= 0) return;

        float stroke = 16f * d;
        arcPaint.setStrokeWidth(stroke);
        bgRingPaint.setStrokeWidth(stroke);

        float diameter = Math.min(h - stroke - 16f * d, w * 0.45f);
        float cx = diameter / 2f + stroke / 2f + 10f * d;
        float cy = h / 2f;
        float r = diameter / 2f;

        oval.set(cx - r, cy - r, cx + r, cy + r);
        canvas.drawOval(oval, bgRingPaint);

        float total = 0f;
        for (Slice s : slices) total += s.value;

        if (total > 0f) {
            float startAngle = -90f;
            for (Slice s : slices) {
                if (s.value <= 0) continue;
                float sweep = (s.value / total) * 360f;
                arcPaint.setColor(s.color);
                canvas.drawArc(oval, startAngle, Math.max(2f, sweep - 1.5f), false, arcPaint);
                startAngle += sweep;
            }
        }

        canvas.drawText(centerValue, cx, cy + 4f * d, centerValuePaint);
        canvas.drawText(centerSubtitle, cx, cy + 18f * d, centerLabelPaint);

        // Legend on the right side
        float legendX = cx + r + stroke / 2f + 22f * d;
        float itemH = 22f * d;
        float startY = cy - ((slices.size() - 1) * itemH) / 2f;
        for (int i = 0; i < slices.size(); i++) {
            Slice s = slices.get(i);
            float y = startY + i * itemH;
            dotPaint.setColor(s.color);
            canvas.drawCircle(legendX, y - 3.5f * d, 4.5f * d, dotPaint);
            String txt = String.format("%s  (%.0f)", s.label, s.value);
            canvas.drawText(txt, legendX + 11f * d, y, legendPaint);
        }
    }
}
