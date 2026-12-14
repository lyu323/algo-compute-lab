package com.lyu323.algocompute;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/** 算力跑分面板：五项 CPU 内核基准 + 单核/多核切换 + 综合评分。 */
final class BenchPanel {

    private final Context ctx;
    private final ScrollView scroll;
    private final LinearLayout root;
    private final Handler h = new Handler(Looper.getMainLooper());
    private volatile boolean alive = true;
    private volatile boolean running = false;
    private volatile boolean single = false;

    private final TextView scoreTv;
    private final TextView rankTv;
    private final TextView modeBtn;
    private final TextView startBtn;
    private final TextView stageTv;
    private final ProgressBar progress;
    private final LinearLayout resultList;

    BenchPanel(Context c) {
        ctx = c;
        scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        root = Ui.column(c);
        root.setPadding(Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 设备信息
        LinearLayout info = Ui.card(c);
        info.addView(Ui.label(c, "设备信息"));
        TextView d = Ui.text(c, deviceInfo(), 12, Ui.TEXT, false);
        d.setLineSpacing(Ui.dp(c, 4), 1f);
        d.setPadding(0, Ui.dp(c, 8), 0, 0);
        info.addView(d);
        root.addView(info);

        // 得分与操作
        LinearLayout main = Ui.card(c);
        main.addView(Ui.label(c, "综合算力得分 · 几何平均"));
        scoreTv = Ui.text(c, "—", 44, Ui.ACCENT, true);
        scoreTv.setPadding(0, Ui.dp(c, 6), 0, 0);
        main.addView(scoreTv);
        rankTv = Ui.text(c, "点击开始测试本机算力", 12, Ui.MUTED, false);
        main.addView(rankTv);

        modeBtn = Ui.button(c, "模式：多核并行（点击切换）", 0xFF1B2942, Ui.PURPLE);
        LinearLayout.LayoutParams mp = Ui.matchWidth(8, c);
        mp.setMargins(0, Ui.dp(c, 12), 0, Ui.dp(c, 8));
        modeBtn.setLayoutParams(mp);
        main.addView(modeBtn);

        startBtn = Ui.button(c, "开始跑分", Ui.ACCENT, Ui.BG);
        startBtn.setLayoutParams(Ui.matchWidth(10, c));
        main.addView(startBtn);

        progress = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        progress.setIndeterminate(false);
        progress.setMax(100);
        progress.setLayoutParams(Ui.matchWidth(6, c));
        main.addView(progress);

        stageTv = Ui.text(c, "五项内核：整数逻辑 / 矩阵乘 / SHA-256 / 缓存 / 二分查找", 11, Ui.MUTED, false);
        main.addView(stageTv);
        root.addView(main);

        // 明细
        LinearLayout detail = Ui.card(c);
        detail.addView(Ui.label(c, "分项明细"));
        resultList = Ui.column(c);
        resultList.setPadding(0, Ui.dp(c, 8), 0, 0);
        detail.addView(resultList);
        root.addView(detail);

        TextView tip = Ui.text(c,
                "说明：工作量按本机性能自适应标定，约 5 秒完成；全程本地计算，不联网、不挖矿、不采集数据。",
                11, Ui.MUTED, false);
        tip.setLineSpacing(Ui.dp(c, 3), 1f);
        root.addView(tip);

        modeBtn.setOnClickListener(v -> {
            single = !single;
            modeBtn.setText(single ? "模式：单核（点击切换）" : "模式：多核并行（点击切换）");
        });
        startBtn.setOnClickListener(v -> start());
    }

    View view() { return scroll; }

    private String deviceInfo() {
        return "型号：" + SysInfo.deviceLine()
                + "\n处理器：" + SysInfo.cpuModel()
                + "\n核心数：" + Runtime.getRuntime().availableProcessors()
                + "\nABI：" + SysInfo.abi();
    }

    private void start() {
        if (running) return;
        running = true;
        startBtn.setText("正在测试…");
        startBtn.setEnabled(false);
        resultList.removeAllViews();
        scoreTv.setText("—");
        rankTv.setText("正在标定工作量，请稍候");
        progress.setProgress(0);
        final boolean useSingle = single;
        new Thread(() -> {
            ComputeBench.Report rep = ComputeBench.run(useSingle, (stage, pct) -> {
                if (!alive) return;
                h.post(() -> {
                    if (!alive) return;
                    stageTv.setText("正在测试：" + stage);
                    progress.setProgress(pct);
                });
            });
            if (!alive) return;
            h.post(() -> {
                running = false;
                if (!alive) return;
                startBtn.setText("重新跑分");
                startBtn.setEnabled(true);
                showResult(rep);
            });
        }, "bench-worker").start();
    }

    private void showResult(ComputeBench.Report rep) {
        scoreTv.setText(String.format(Locale.US, "%,d", rep.score));
        rankTv.setText(ComputeBench.rank(rep.score) + " · " + rep.cores + " 核并行 · 总耗时 "
                + rep.totalMs + " ms");
        stageTv.setText("测试完成，共 " + rep.items.size() + " 项内核");
        progress.setProgress(100);

        String[] descs = ComputeBench.descriptions();
        for (int i = 0; i < rep.items.size(); i++) {
            ComputeBench.Item it = rep.items.get(i);
            LinearLayout box = Ui.column(ctx);
            LinearLayout.LayoutParams bp = Ui.matchWidth(10, ctx);
            box.setLayoutParams(bp);

            LinearLayout head = Ui.row(ctx);
            TextView name = Ui.text(ctx, it.name, 13, Ui.TEXT, true);
            name.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            head.addView(name);
            head.addView(Ui.text(ctx, String.format(Locale.US, "%.0f 分", it.score),
                    13, Ui.ACCENT, true));
            box.addView(head);

            box.addView(Ui.text(ctx,
                    String.format(Locale.US, "%.1f %s · %d ms · %s ops · %s",
                            it.throughput, it.unit, it.ms, ComputeBench.humanOps(it.ops),
                            i < descs.length ? descs[i] : ""),
                    10.5f, Ui.MUTED, false));
            resultList.addView(box);
        }
    }

    void stop() {
        alive = false;
        h.removeCallbacksAndMessages(null);
    }
}
