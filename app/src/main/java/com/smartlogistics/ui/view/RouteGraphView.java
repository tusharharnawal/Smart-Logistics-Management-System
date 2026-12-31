package com.smartlogistics.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

import com.smartlogistics.model.RouteEdge;
import com.smartlogistics.model.Warehouse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Interactive Weighted Graph Network Canvas visualizing warehouse nodes,
 * highway distances, traffic indicators, and glowing Dijkstra shortest paths.
 */
public class RouteGraphView extends View {

    public interface OnNodeClickListener {
        void onNodeClicked(String warehouseCode);
    }

    private final List<Warehouse> warehouses = new ArrayList<>();
    private final List<RouteEdge> edges = new ArrayList<>();
    private final List<String> highlightedPath = new ArrayList<>();
    private final Set<String> highlightedEdges = new HashSet<>();
    private final Map<String, float[]> nodeCoords = new HashMap<>();

    private String sourceCode;
    private String destCode;
    private OnNodeClickListener nodeClickListener;

    private final Paint bgGridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightEdgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint highlightGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgeLabelBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgeLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeCirclePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeCodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cityPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public RouteGraphView(Context context) {
        this(context, null);
    }

    public RouteGraphView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float d = context.getResources().getDisplayMetrics().density;

        bgGridPaint.setColor(Color.parseColor("#E2E8F0"));
        bgGridPaint.setStrokeWidth(1f * d);

        edgePaint.setColor(Color.parseColor("#94A3B8"));
        edgePaint.setStrokeWidth(2.2f * d);

        highlightGlowPaint.setColor(Color.parseColor("#4D2563EB"));
        highlightGlowPaint.setStrokeWidth(11f * d);
        highlightGlowPaint.setStrokeCap(Paint.Cap.ROUND);

        highlightEdgePaint.setColor(Color.parseColor("#2563EB"));
        highlightEdgePaint.setStrokeWidth(4f * d);
        highlightEdgePaint.setStrokeCap(Paint.Cap.ROUND);

        edgeLabelBgPaint.setColor(Color.parseColor("#F8FAFC"));

        edgeLabelPaint.setColor(Color.parseColor("#475569"));
        edgeLabelPaint.setTextSize(9f * d);
        edgeLabelPaint.setTextAlign(Paint.Align.CENTER);
        edgeLabelPaint.setFakeBoldText(true);

        nodeBorderPaint.setStyle(Paint.Style.STROKE);
        nodeBorderPaint.setStrokeWidth(2.5f * d);
        nodeBorderPaint.setColor(Color.WHITE);

        nodeCodePaint.setColor(Color.WHITE);
        nodeCodePaint.setTextSize(10f * d);
        nodeCodePaint.setFakeBoldText(true);
        nodeCodePaint.setTextAlign(Paint.Align.CENTER);

        cityPaint.setColor(Color.parseColor("#1E293B"));
        cityPaint.setTextSize(9.5f * d);
        cityPaint.setFakeBoldText(true);
        cityPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setOnNodeClickListener(OnNodeClickListener listener) {
        this.nodeClickListener = listener;
    }

    public void setGraphData(List<Warehouse> hubs, List<RouteEdge> routeEdges) {
        warehouses.clear();
        if (hubs != null) warehouses.addAll(hubs);
        edges.clear();
        if (routeEdges != null) edges.addAll(routeEdges);
        invalidate();
    }

    public void setHighlightedRoute(String source, String destination, List<String> path) {
        this.sourceCode = source == null ? null : source.toUpperCase();
        this.destCode = destination == null ? null : destination.toUpperCase();
        highlightedPath.clear();
        highlightedEdges.clear();
        if (path != null) {
            for (String p : path) highlightedPath.add(p.toUpperCase());
            for (int i = 0; i < path.size() - 1; i++) {
                String a = path.get(i).toUpperCase();
                String b = path.get(i + 1).toUpperCase();
                highlightedEdges.add(edgeKey(a, b));
            }
        }
        invalidate();
    }

    private String edgeKey(String a, String b) {
        return a.compareTo(b) < 0 ? a + "_" + b : b + "_" + a;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float d = getResources().getDisplayMetrics().density;
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Subtle coordinate grid background
        float step = 32f * d;
        for (float x = step; x < w; x += step) {
            canvas.drawLine(x, 0, x, h, bgGridPaint);
        }
        for (float y = step; y < h; y += step) {
            canvas.drawLine(0, y, w, y, bgGridPaint);
        }

        float padX = 32f * d;
        float padY = 28f * d;
        float usableW = w - padX * 2;
        float usableH = h - padY * 2;

        nodeCoords.clear();
        for (Warehouse wh : warehouses) {
            float x = padX + wh.getMapX() * usableW;
            float y = padY + wh.getMapY() * usableH;
            nodeCoords.put(wh.getCode().toUpperCase(), new float[]{x, y});
        }

        // Draw non-highlighted edges first
        for (RouteEdge e : edges) {
            float[] p1 = nodeCoords.get(e.getFromCode().toUpperCase());
            float[] p2 = nodeCoords.get(e.getToCode().toUpperCase());
            if (p1 == null || p2 == null) continue;
            if (highlightedEdges.contains(edgeKey(e.getFromCode(), e.getToCode()))) continue;

            if ("HIGH".equals(e.getTrafficLevel())) {
                edgePaint.setColor(Color.parseColor("#FCA5A5"));
            } else if ("MODERATE".equals(e.getTrafficLevel())) {
                edgePaint.setColor(Color.parseColor("#CBD5E1"));
            } else {
                edgePaint.setColor(Color.parseColor("#94A3B8"));
            }
            canvas.drawLine(p1[0], p1[1], p2[0], p2[1], edgePaint);
            drawDistanceTag(canvas, p1, p2, String.format("%.0f", e.getDistanceKm()), false, d);
        }

        // Draw highlighted Dijkstra shortest path edges on top
        for (RouteEdge e : edges) {
            if (!highlightedEdges.contains(edgeKey(e.getFromCode(), e.getToCode()))) continue;
            float[] p1 = nodeCoords.get(e.getFromCode().toUpperCase());
            float[] p2 = nodeCoords.get(e.getToCode().toUpperCase());
            if (p1 == null || p2 == null) continue;
            canvas.drawLine(p1[0], p1[1], p2[0], p2[1], highlightGlowPaint);
            canvas.drawLine(p1[0], p1[1], p2[0], p2[1], highlightEdgePaint);
            drawDistanceTag(canvas, p1, p2, String.format("%.0f km", e.getDistanceKm()), true, d);
        }

        // Draw warehouse vertex nodes
        float nodeR = 18f * d;
        for (Warehouse wh : warehouses) {
            String code = wh.getCode().toUpperCase();
            float[] p = nodeCoords.get(code);
            if (p == null) continue;

            int fill;
            if (code.equals(sourceCode)) {
                fill = Color.parseColor("#059669"); // Emerald = Origin
            } else if (code.equals(destCode)) {
                fill = Color.parseColor("#DC2626"); // Red = Destination
            } else if (highlightedPath.contains(code)) {
                fill = Color.parseColor("#2563EB"); // Blue = Intermediate shortest path node
            } else {
                fill = Color.parseColor("#0F172A"); // Navy = Standard hub
            }

            nodeCirclePaint.setColor(fill);
            canvas.drawCircle(p[0], p[1], nodeR, nodeCirclePaint);
            canvas.drawCircle(p[0], p[1], nodeR, nodeBorderPaint);
            canvas.drawText(code, p[0], p[1] + 3.5f * d, nodeCodePaint);
            canvas.drawText(wh.getCity(), p[0], p[1] + nodeR + 12f * d, cityPaint);
        }
    }

    private void drawDistanceTag(Canvas canvas, float[] p1, float[] p2, String text,
                                 boolean highlighted, float d) {
        float mx = (p1[0] + p2[0]) / 2f;
        float my = (p1[1] + p2[1]) / 2f;
        float halfW = edgeLabelPaint.measureText(text) / 2f + 4f * d;
        edgeLabelBgPaint.setColor(highlighted ? Color.parseColor("#DBEAFE") : Color.parseColor("#F8FAFC"));
        edgeLabelPaint.setColor(highlighted ? Color.parseColor("#1D4ED8") : Color.parseColor("#475569"));
        canvas.drawRoundRect(mx - halfW, my - 8f * d, mx + halfW, my + 6f * d,
                4f * d, 4f * d, edgeLabelBgPaint);
        canvas.drawText(text, mx, my + 2f * d, edgeLabelPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_UP && nodeClickListener != null) {
            float tx = event.getX();
            float ty = event.getY();
            float threshold = 30f * getResources().getDisplayMetrics().density;
            for (Map.Entry<String, float[]> entry : nodeCoords.entrySet()) {
                float dx = tx - entry.getValue()[0];
                float dy = ty - entry.getValue()[1];
                if (Math.hypot(dx, dy) <= threshold) {
                    nodeClickListener.onNodeClicked(entry.getKey());
                    performClick();
                    return true;
                }
            }
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
