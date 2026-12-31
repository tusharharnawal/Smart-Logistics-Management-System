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
 * Lightweight rounded vertical Bar Chart rendered directly on Android Canvas.
 */
public class BarChartView extends View {

    public static class BarEntry {
        public final String label;
        public final float value;
        public final int color;

        public BarEntry(String label, float value, int color) {
            this.label = label;
            this.value = value;
            this.color = color;
        }
    }

    private final List<BarEntry> entries = new ArrayList<>();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private String suffix = "";

    public BarChartView(Context context) {
        this(context, null);
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = context.getResources().getDisplayMetrics().density;

        gridPaint.setColor(Color.parseColor("#E2E8F0"));
        gridPaint.setStrokeWidth(1f * density);

        labelPaint.setColor(Color.parseColor("#64748B"));
        labelPaint.setTextSize(10.5f * density);
        labelPaint.setTextAlign(Paint.Align.CENTER);

        valuePaint.setColor(Color.parseColor("#0F172A"));
        valuePaint.setTextSize(11f * density);
        valuePaint.setFakeBoldText(true);
        valuePaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(List<BarEntry> newEntries, String valueSuffix) {
        entries.clear();
        if (newEntries != null) entries.addAll(newEntries);
        this.suffix = valueSuffix == null ? "" : valueSuffix;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (entries.isEmpty()) return;

        float density = getResources().getDisplayMetrics().density;
        float padTop = 24f * density;
        float padBottom = 28f * density;
        float padSide = 10f * density;

        float chartWidth = getWidth() - padSide * 2;
        float chartHeight = getHeight() - padTop - padBottom;
        if (chartWidth <= 0 || chartHeight <= 0) return;

        float maxVal = 1f;
        for (BarEntry e : entries) {
            if (e.value > maxVal) maxVal = e.value;
        }

        // Draw subtle horizontal guide lines
        for (int i = 0; i <= 3; i++) {
            float y = padTop + (chartHeight * i) / 3f;
            canvas.drawLine(padSide, y, getWidth() - padSide, y, gridPaint);
        }

        int n = entries.size();
        float slotW = chartWidth / n;
        float barW = Math.min(slotW * 0.56f, 40f * density);
        float radius = 6f * density;
        float baseLine = padTop + chartHeight;

        for (int i = 0; i < n; i++) {
            BarEntry e = entries.get(i);
            float cx = padSide + slotW * i + slotW / 2f;
            float frac = Math.max(0f, e.value / maxVal);
            float barH = Math.max(4f * density, frac * (chartHeight - 6f * density));

            rect.set(cx - barW / 2f, baseLine - barH, cx + barW / 2f, baseLine);
            barPaint.setColor(e.color);
            canvas.drawRoundRect(rect, radius, radius, barPaint);

            String valText = (e.value == Math.floor(e.value))
                    ? String.format("%.0f%s", e.value, suffix)
                    : String.format("%.1f%s", e.value, suffix);
            canvas.drawText(valText, cx, rect.top - 6f * density, valuePaint);
            canvas.drawText(e.label, cx, getHeight() - 8f * density, labelPaint);
        }
    }
}
