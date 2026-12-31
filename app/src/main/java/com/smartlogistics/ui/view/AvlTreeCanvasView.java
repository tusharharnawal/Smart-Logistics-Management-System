package com.smartlogistics.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import com.smartlogistics.ds.AVLTree;

/**
 * Live visual representation of our Self-Balancing AVL Tree.
 * Renders node keys and their live balance factors (BF = height(L) - height(R)).
 */
public class AvlTreeCanvasView extends View {

    private AVLTree tree;
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint keyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bfPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint emptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public AvlTreeCanvasView(Context context) {
        this(context, null);
    }

    public AvlTreeCanvasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float d = context.getResources().getDisplayMetrics().density;

        linePaint.setColor(Color.parseColor("#94A3B8"));
        linePaint.setStrokeWidth(2f * d);

        nodePaint.setColor(Color.parseColor("#1E3A8A"));

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(Color.WHITE);
        borderPaint.setStrokeWidth(2f * d);

        keyPaint.setColor(Color.WHITE);
        keyPaint.setTextSize(9.5f * d);
        keyPaint.setFakeBoldText(true);
        keyPaint.setTextAlign(Paint.Align.CENTER);

        bfPaint.setColor(Color.parseColor("#059669"));
        bfPaint.setTextSize(8.5f * d);
        bfPaint.setFakeBoldText(true);
        bfPaint.setTextAlign(Paint.Align.CENTER);

        emptyPaint.setColor(Color.parseColor("#64748B"));
        emptyPaint.setTextSize(13f * d);
        emptyPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setAvlTree(AVLTree avlTree) {
        this.tree = avlTree;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float d = getResources().getDisplayMetrics().density;
        if (tree == null || tree.getRoot() == null) {
            canvas.drawText("AVL Tree is empty", getWidth() / 2f, getHeight() / 2f, emptyPaint);
            return;
        }
        int h = Math.max(1, tree.getHeight());
        float topY = 30f * d;
        float levelGap = Math.min(62f * d, (getHeight() - 60f * d) / Math.max(1, h - 1));
        drawNode(canvas, tree.getRoot(), getWidth() / 2f, topY, getWidth() / 4f, levelGap, d);
    }

    private void drawNode(Canvas canvas, AVLTree.Node node, float x, float y,
                          float offsetX, float levelGap, float d) {
        if (node == null) return;
        float nextOffset = Math.max(22f * d, offsetX / 2f);

        if (node.left != null) {
            canvas.drawLine(x, y, x - offsetX, y + levelGap, linePaint);
            drawNode(canvas, node.left, x - offsetX, y + levelGap, nextOffset, levelGap, d);
        }
        if (node.right != null) {
            canvas.drawLine(x, y, x + offsetX, y + levelGap, linePaint);
            drawNode(canvas, node.right, x + offsetX, y + levelGap, nextOffset, levelGap, d);
        }

        float r = 17f * d;
        int bf = tree.getBalanceFactor(node);
        nodePaint.setColor(Math.abs(bf) <= 1 ? Color.parseColor("#1D4ED8") : Color.parseColor("#DC2626"));
        canvas.drawCircle(x, y, r, nodePaint);
        canvas.drawCircle(x, y, r, borderPaint);

        String shortKey = node.key.startsWith("SHP-") ? node.key.substring(4) : node.key;
        canvas.drawText(shortKey, x, y + 3.5f * d, keyPaint);

        bfPaint.setColor(bf == 0 ? Color.parseColor("#059669") : Color.parseColor("#D97706"));
        canvas.drawText("bf:" + (bf > 0 ? "+" + bf : bf), x, y + r + 11f * d, bfPaint);
    }
}
