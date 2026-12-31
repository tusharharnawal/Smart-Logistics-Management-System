package com.smartlogistics.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.smartlogistics.model.Shipment;
import com.smartlogistics.util.FormatUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Live Binary Min-Heap visualizer displaying complete binary tree structure,
 * array indices [0..n-1], and priority-tier coloring.
 */
public class MinHeapCanvasView extends View {

    private final List<Shipment> snapshot = new ArrayList<>();
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint idPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint idxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public MinHeapCanvasView(Context context) {
        this(context, null);
    }

    public MinHeapCanvasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float d = context.getResources().getDisplayMetrics().density;

        linePaint.setColor(Color.parseColor("#CBD5E1"));
        linePaint.setStrokeWidth(2f * d);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStrokeWidth(2f * d);

        idPaint.setColor(Color.WHITE);
        idPaint.setTextSize(8.5f * d);
        idPaint.setFakeBoldText(true);
        idPaint.setTextAlign(Paint.Align.CENTER);

        idxPaint.setColor(Color.parseColor("#475569"));
        idxPaint.setTextSize(8.5f * d);
        idxPaint.setTextAlign(Paint.Align.CENTER);

        emptyPaint.setColor(Color.parseColor("#64748B"));
        emptyPaint.setTextSize(13f * d);
        emptyPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setHeapSnapshot(List<Shipment> heapArray) {
        snapshot.clear();
        if (heapArray != null) snapshot.addAll(heapArray);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float d = getResources().getDisplayMetrics().density;
        if (snapshot.isEmpty()) {
            canvas.drawText("Min-Heap queue is empty (all delivered)", getWidth() / 2f, getHeight() / 2f, emptyPaint);
            return;
        }
        int levels = (int) Math.floor(Math.log(snapshot.size()) / Math.log(2)) + 1;
        float topY = 28f * d;
        float levelGap = Math.min(62f * d, (getHeight() - 60f * d) / Math.max(1, levels - 1));
        drawHeapNode(canvas, 0, getWidth() / 2f, topY, getWidth() / 4f, levelGap, d);
    }

    private void drawHeapNode(Canvas canvas, int idx, float x, float y,
                              float offsetX, float levelGap, float d) {
        if (idx >= snapshot.size()) return;
        int left = 2 * idx + 1;
        int right = 2 * idx + 2;
        float nextOffset = Math.max(20f * d, offsetX / 2f);

        if (left < snapshot.size()) {
            canvas.drawLine(x, y, x - offsetX, y + levelGap, linePaint);
            drawHeapNode(canvas, left, x - offsetX, y + levelGap, nextOffset, levelGap, d);
        }
        if (right < snapshot.size()) {
            canvas.drawLine(x, y, x + offsetX, y + levelGap, linePaint);
            drawHeapNode(canvas, right, x + offsetX, y + levelGap, nextOffset, levelGap, d);
        }

        Shipment s = snapshot.get(idx);
        float r = 17f * d;
        circlePaint.setColor(FormatUtils.priorityColor(s.getPriority()));
        canvas.drawCircle(x, y, r, circlePaint);
        canvas.drawCircle(x, y, r, borderPaint);

        canvas.drawText("P" + s.getPriority(), x, y - 1f * d, idPaint);
        String num = s.getId().startsWith("SHP-") ? s.getId().substring(4) : s.getId();
        canvas.drawText(num, x, y + 9f * d, idPaint);
        canvas.drawText("[" + idx + "]", x, y + r + 11f * d, idxPaint);
    }
}
