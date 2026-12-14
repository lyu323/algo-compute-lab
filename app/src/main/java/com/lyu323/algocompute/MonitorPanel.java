package com.lyu323.algocompute;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/** 每秒刷新的 CPU / 内存 / 频率 / 温度 / 电池状态监控。 */
final class MonitorPanel {

    private final Context ctx;
    private final ScrollView scroll;
    private final Handler h = new Handler(Looper.getMainLooper());
    private volatile boolean alive = true;
    private boolean refreshing = false;
    private long[] prev;
    private int samples = 0;

    private final TextView cpuTv, memTv, freqTv, tempTv, battTv, statusTv;
    private final HistoryView chart;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!alive || !refreshing) return;
            refresh();
            h.postDelayed(this, 1000);
        }
    };

    MonitorPanel(Context c) {
        ctx = c;
        scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = Ui.column(c);
        root.setPadding(Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout info = Ui.card(c);
        info.addView(Ui.label(c, "硬件概览"));
        TextView d = Ui.text(c, "型号：" + SysInfo.deviceLine()
                + "\n处理器：" + SysInfo.cpuModel()
                + "\nABI：" + SysInfo.abi()
                + "\n核心数：" + Runtime.getRuntime().availableProcessors(), 12, Ui.TEXT, false);
        d.setLineSpacing(Ui.dp(c, 4), 1f);
        d.setPadding(0, Ui.dp(c, 8), 0, 0);
        info.addView(d);
        root.addView(info);

        LinearLayout cpuCard = Ui.card(c);
        cpuCard.addView(Ui.label(c, "CPU 占用"));
        cpuTv = Ui.text(c, "0.0%", 36, Ui.ACCENT, true);
        cpuCard.addView(cpuTv);
        chart = new HistoryView(c);
        chart.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 130)));
        cpuCard.addView(chart);
        TextView legend = Ui.text(c, "━ CPU 占用    ━ 内存占用   最近 60 秒", 10, Ui.MUTED, false);
        cpuCard.addView(legend);
        root.addView(cpuCard);

        LinearLayout stat = Ui.card(c);
        stat.addView(Ui.label(c, "实时状态"));
        memTv = addStat(stat, c, "内存可用 / 总量");
        freqTv = addStat(stat, c, "CPU 当前频率");
        tempTv = addStat(stat, c, "芯片温度");
        battTv = addStat(stat, c, "电池");
        root.addView(stat);

        LinearLayout foot = Ui.card(c);
        statusTv = Ui.text(c, "进入本页开始采样", 11, Ui.MUTED, false);
        foot.addView(statusTv);
        TextView tip = Ui.text(c,
                "数据来源：/proc/stat、/proc/meminfo、/sys/class/thermal、电池系统广播；只读，无需任何权限。部分机型会限制频率与温度传感器访问。",
                10.5f, Ui.MUTED, false);
        tip.setLineSpacing(Ui.dp(c, 3), 1f);
        tip.setPadding(0, Ui.dp(c, 8), 0, 0);
        foot.addView(tip);
        root.addView(foot);
    }

    private TextView addStat(LinearLayout parent, Context c, String label) {
        LinearLayout r = Ui.row(c);
        r.setLayoutParams(Ui.matchWidth(8, c));
        TextView l = Ui.text(c, label, 12, Ui.MUTED, false);
        l.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        r.addView(l);
        TextView v = Ui.text(c, "—", 12, Ui.TEXT, true);
        r.addView(v);
        parent.addView(r);
        return v;
    }

    View view() { return scroll; }

    void start() {
        if (refreshing || !alive) return;
        refreshing = true;
        prev = SysInfo.cpuSnapshot();
        refresh();
        h.postDelayed(tick, 1000);
    }

    void stop() {
        refreshing = false;
        h.removeCallbacksAndMessages(null);
    }

    private void refresh() {
        if (!alive) return;
        long[] cur = SysInfo.cpuSnapshot();
        float cpu = SysInfo.cpuUsage(prev, cur);
        prev = cur;
        float[] m = SysInfo.memory();
        int freq = SysInfo.cpuFreqMhz();
        float temp = SysInfo.temperature();
        samples++;

        cpuTv.setText(String.format(Locale.US, "%.1f%%", cpu));
        memTv.setText(String.format(Locale.US, "%.0f / %.0f MB (%.0f%%)", m[1], m[0], m[2]));
        freqTv.setText(freq > 0 ? freq + " MHz" : "传感器受限");
        tempTv.setText(temp >= 0 ? String.format(Locale.US, "%.1f °C", temp) : "传感器受限");
        battTv.setText(SysInfo.battery(ctx));
        statusTv.setText("每秒刷新 · 已采样 " + samples + " 次");
        chart.push(cpu, m[2]);
    }
}
