package com.lyu323.algocompute;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** 排序 / 查找过程的可视化柱状图。 */
final class ArrayView extends View {

    private int[] a = new int[0];
    private int[] marks = new int[0];
    private boolean done = false;
    private int found = -1;
    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);

    ArrayView(Context c) {
        super(c);
        line.setColor(Ui.LINE);
        line.setStrokeWidth(2);
    }

    void update(int[] arr, int[] m, boolean finished, int f) {
        a = arr;
        marks = m == null ? new int[0] : m;
        done = finished;
        found = f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        int w = getWidth(), h = getHeight();
        float pad = Ui.dp(getContext(), 8);
        c.drawLine(pad, h - pad, w - pad, h - pad, line);
        int n = a.length;
        if (n == 0) return;
        int max = 1;
        for (int v : a) if (v > max) max = v;
        float usableW = w - pad * 2;
        float usableH = h - pad * 2;
        float bw = usableW / n;
        float gap = Math.min(1.5f, bw * 0.12f);

        for (int i = 0; i < n; i++) {
            float bh = usableH * a[i] / max;
            float left = pad + i * bw;
            float right = left + bw - gap;
            if (right <= left) right = left + 1;
            int color = Ui.ACCENT;
            if (done) {
                color = (found >= 0 && i != found) ? 0xFF2B4A63 : Ui.GREEN;
            } else {
                for (int k = 0; k < marks.length; k++) {
                    if (marks[k] == i) {
                        color = k == 0 ? Ui.YELLOW : (k == 1 ? Ui.RED : Ui.PURPLE);
                        break;
                    }
                }
            }
            bar.setColor(color);
            c.drawRect(left, h - pad - bh, right, h - pad, bar);
        }
    }
}
