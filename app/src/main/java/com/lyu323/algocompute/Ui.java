package com.lyu323.algocompute;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 统一的暗色科技风 UI 小工具，全部用代码构建，避免额外依赖。 */
final class Ui {
    static final int BG = 0xFF0B1020;
    static final int CARD = 0xFF151D33;
    static final int ACCENT = 0xFF22D3EE;
    static final int PURPLE = 0xFFA78BFA;
    static final int GREEN = 0xFF34D399;
    static final int RED = 0xFFFB7185;
    static final int YELLOW = 0xFFFBBF24;
    static final int TEXT = 0xFFE8EEF9;
    static final int MUTED = 0xFF8B9AB8;
    static final int LINE = 0xFF263352;

    private Ui() {}

    static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    static GradientDrawable round(int color, float radiusDp, int strokeColor, int strokePx, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, radiusDp));
        if (strokePx > 0) d.setStroke(strokePx, strokeColor);
        return d;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout card(Context c) {
        LinearLayout l = column(c);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 0, 0, dp(c, 10));
        l.setLayoutParams(p);
        l.setBackground(round(CARD, 14, 0, 0, c));
        int pad = dp(c, 14);
        l.setPadding(pad, pad, pad, pad);
        return l;
    }

    static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return t;
    }

    static TextView label(Context c, String s) {
        return text(c, s, 11, MUTED, false);
    }

    static TextView button(Context c, String s, int bg, int fg) {
        TextView t = text(c, s, 13, fg, true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(round(bg, 10, 0, 0, c));
        int v = dp(c, 9), h = dp(c, 12);
        t.setPadding(h, v, h, v);
        return t;
    }

    static LinearLayout.LayoutParams matchWidth(int bottomMarginDp, Context c) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 0, 0, dp(c, bottomMarginDp));
        return p;
    }

    static android.widget.ScrollView scroll(Context c, android.view.View content) {
        android.widget.ScrollView s = new android.widget.ScrollView(c);
        s.setFillViewport(true);
        s.setVerticalScrollBarEnabled(false);
        s.addView(content, new android.widget.ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout wrap = column(c);
        int pad = dp(c, 16);
        wrap.setPadding(pad, dp(c, 4), pad, dp(c, 20));
        // content 已经是带 padding 的容器时不再重复设置
        s.setPadding(0, 0, 0, 0);
        return s;
    }
}
