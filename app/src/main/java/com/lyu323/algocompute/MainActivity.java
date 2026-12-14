package com.lyu323.algocompute;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private BenchPanel bench;
    private MonitorPanel monitor;
    private VisualPanel visual;
    private final TextView[] tabs = new TextView[3];
    private int current = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ((TextView) findViewById(R.id.subtitle)).setText(SysInfo.deviceLine());

        FrameLayout container = findViewById(R.id.container);
        bench = new BenchPanel(this);
        monitor = new MonitorPanel(this);
        visual = new VisualPanel(this);
        container.addView(bench.view(), frameParams());
        container.addView(monitor.view(), frameParams());
        container.addView(visual.view(), frameParams());

        tabs[0] = findViewById(R.id.tab_bench);
        tabs[1] = findViewById(R.id.tab_monitor);
        tabs[2] = findViewById(R.id.tab_visual);
        for (int i = 0; i < tabs.length; i++) {
            final int k = i;
            tabs[i].setOnClickListener(v -> setTab(k));
        }
        setTab(0);
    }

    private void setTab(int i) {
        if (current == i) return;
        current = i;
        bench.view().setVisibility(i == 0 ? View.VISIBLE : View.GONE);
        monitor.view().setVisibility(i == 1 ? View.VISIBLE : View.GONE);
        visual.view().setVisibility(i == 2 ? View.VISIBLE : View.GONE);
        for (int k = 0; k < tabs.length; k++) {
            boolean sel = k == i;
            tabs[k].setBackground(Ui.round(sel ? Ui.ACCENT : Ui.CARD, 10, 0, 0, this));
            tabs[k].setTextColor(sel ? Ui.BG : Ui.MUTED);
        }
        if (i == 1) monitor.start(); else monitor.stop();
        if (i != 2) visual.pause();
    }

    private FrameLayout.LayoutParams frameParams() {
        return new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    @Override
    protected void onDestroy() {
        bench.stop();
        monitor.stop();
        visual.stop();
        super.onDestroy();
    }
}
