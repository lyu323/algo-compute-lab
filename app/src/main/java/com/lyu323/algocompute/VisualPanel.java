package com.lyu323.algocompute;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.Locale;

/** 排序 / 查找算法逐帧可视化，可调算法、规模与速度。 */
final class VisualPanel {

    private final Context ctx;
    private final ScrollView scroll;
    private final Handler h = new Handler(Looper.getMainLooper());
    private volatile boolean alive = true;

    private int algoIndex = 0;
    private int n = 48;
    private int speed = 50;
    private boolean playing = false;
    private int[] arr;
    private SortEngine.Stepper stepper;

    private final ArrayView arrayView;
    private final TextView[] algoBtns = new TextView[SortEngine.NAMES.length];
    private final TextView playBtn, noteTv, statTv, complexityTv, sizeTv, speedTv;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!alive || !playing) return;
            int steps = 1 + speed / 12;
            for (int i = 0; i < steps && !stepper.done; i++) stepper.step();
            arrayView.update(arr, stepper.marks, stepper.done, stepper.found);
            updateStats();
            if (stepper.done) {
                playing = false;
                playBtn.setText("重新开始");
                return;
            }
            h.postDelayed(this, Math.max(8, 120 - speed));
        }
    };

    VisualPanel(Context c) {
        ctx = c;
        scroll = new ScrollView(c);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = Ui.column(c);
        root.setPadding(Ui.dp(c, 16), Ui.dp(c, 4), Ui.dp(c, 16), Ui.dp(c, 24));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 控制面板
        LinearLayout ctrl = Ui.card(c);
        ctrl.addView(Ui.label(c, "选择算法"));

        LinearLayout algoRow = Ui.row(c);
        algoRow.setLayoutParams(Ui.matchWidth(12, c));
        for (int i = 0; i < algoBtns.length; i++) {
            final int k = i;
            TextView b = Ui.button(c, SortEngine.NAMES[i], 0xFF1B2942, Ui.MUTED);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            p.setMargins(0, Ui.dp(c, 8), Ui.dp(c, 4), 0);
            b.setLayoutParams(p);
            b.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10.5f);
            b.setPadding(Ui.dp(c, 2), Ui.dp(c, 8), Ui.dp(c, 2), Ui.dp(c, 8));
            b.setOnClickListener(v -> selectAlgo(k));
            algoBtns[i] = b;
            algoRow.addView(b);
        }
        ctrl.addView(algoRow);

        sizeTv = Ui.text(c, "", 11, Ui.MUTED, false);
        ctrl.addView(sizeTv);
        SeekBar sizeSeek = new SeekBar(c);
        sizeSeek.setMax(104);
        sizeSeek.setProgress(n - 16);
        sizeSeek.setLayoutParams(Ui.matchWidth(8, c));
        sizeSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                n = 16 + p;
                sizeTv.setText(String.format(Locale.US, "数据规模：%d 个元素", n));
                if (fromUser) reset();
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        ctrl.addView(sizeSeek);

        speedTv = Ui.text(c, "", 11, Ui.MUTED, false);
        ctrl.addView(speedTv);
        SeekBar speedSeek = new SeekBar(c);
        speedSeek.setMax(100);
        speedSeek.setProgress(speed);
        speedSeek.setLayoutParams(Ui.matchWidth(12, c));
        speedSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                speed = p;
                speedTv.setText(String.format(Locale.US, "播放速度：%d / 100", speed));
            }
            public void onStartTrackingTouch(SeekBar s) { }
            public void onStopTrackingTouch(SeekBar s) { }
        });
        ctrl.addView(speedSeek);

        LinearLayout btnRow = Ui.row(c);
        playBtn = Ui.button(c, "开始", Ui.ACCENT, Ui.BG);
        TextView resetBtn = Ui.button(c, "重置", 0xFF1B2942, Ui.TEXT);
        TextView shuffleBtn = Ui.button(c, "打乱", 0xFF1B2942, Ui.TEXT);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        playBtn.setLayoutParams(lp);
        resetBtn.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        shuffleBtn.setLayoutParams(new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        btnRow.addView(playBtn);
        btnRow.addView(resetBtn);
        btnRow.addView(shuffleBtn);
        ctrl.addView(btnRow);
        root.addView(ctrl);

        // 可视化区
        LinearLayout stage = Ui.card(c);
        stage.addView(Ui.label(c, "数组状态"));
        arrayView = new ArrayView(c);
        arrayView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(c, 190)));
        stage.addView(arrayView);
        noteTv = Ui.text(c, "就绪", 12, Ui.YELLOW, true);
        stage.addView(noteTv);
        TextView legend = Ui.text(c, "青：待处理  黄：比较位  红：交换位  紫：边界  绿：完成 / 命中",
                10, Ui.MUTED, false);
        stage.addView(legend);
        root.addView(stage);

        // 统计与复杂度
        LinearLayout stat = Ui.card(c);
        stat.addView(Ui.label(c, "运行统计"));
        statTv = Ui.text(c, "", 12, Ui.TEXT, false);
        statTv.setPadding(0, Ui.dp(c, 6), 0, 0);
        stat.addView(statTv);
        complexityTv = Ui.text(c, "", 11, Ui.MUTED, false);
        complexityTv.setLineSpacing(Ui.dp(c, 3), 1f);
        complexityTv.setPadding(0, Ui.dp(c, 10), 0, 0);
        stat.addView(complexityTv);
        root.addView(stat);

        sizeTv.setText(String.format(Locale.US, "数据规模：%d 个元素", n));
        speedTv.setText(String.format(Locale.US, "播放速度：%d / 100", speed));
        highlightAlgo();
        reset();

        playBtn.setOnClickListener(v -> togglePlay());
        resetBtn.setOnClickListener(v -> { pause(); reset(); });
        shuffleBtn.setOnClickListener(v -> { pause(); reset(); });
    }

    View view() { return scroll; }

    private void selectAlgo(int k) {
        algoIndex = k;
        highlightAlgo();
        pause();
        reset();
    }

    private void highlightAlgo() {
        for (int i = 0; i < algoBtns.length; i++) {
            boolean sel = i == algoIndex;
            algoBtns[i].setBackground(Ui.round(sel ? Ui.ACCENT : 0xFF1B2942, 10, 0, 0, ctx));
            algoBtns[i].setTextColor(sel ? Ui.BG : Ui.MUTED);
        }
        complexityTv.setText(SortEngine.COMPLEXITY[algoIndex]);
    }

    private void reset() {
        arr = SortEngine.randomArray(n);
        stepper = SortEngine.create(algoIndex, arr);
        playBtn.setText("开始");
        arrayView.update(arr, stepper.marks, false, -1);
        updateStats();
    }

    private void togglePlay() {
        if (stepper.done) reset();
        playing = !playing;
        playBtn.setText(playing ? "暂停" : "继续");
        if (playing) h.post(tick);
        else h.removeCallbacks(tick);
    }

    void pause() {
        playing = false;
        h.removeCallbacks(tick);
    }

    private void updateStats() {
        noteTv.setText(stepper.note);
        statTv.setText(String.format(Locale.US,
                "比较 %d 次 · 移动/交换 %d 次 · 步数 %d%s",
                stepper.comparisons, stepper.moves, stepper.steps,
                stepper.done ? " · 已完成" : ""));
    }

    void stop() {
        alive = false;
        playing = false;
        h.removeCallbacksAndMessages(null);
    }
}
