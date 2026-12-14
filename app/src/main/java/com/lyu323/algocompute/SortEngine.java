package com.lyu323.algocompute;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Random;

/** 把排序 / 查找算法拆成可单步执行的状态机，供可视化面板逐帧播放。 */
final class SortEngine {

    static final String[] NAMES = {"冒泡排序", "选择排序", "插入排序", "快速排序", "二分查找"};

    static final String[] COMPLEXITY = {
            "冒泡 · 最好 O(n) / 平均·最坏 O(n²) / 空间 O(1) · 稳定 · 相邻比较交换",
            "选择 · 最好·平均·最坏 O(n²) / 空间 O(1) · 不稳定 · 每轮选最小值",
            "插入 · 最好 O(n) / 平均·最坏 O(n²) / 空间 O(1) · 稳定 · 逐个元素前插",
            "快排 · 平均·最好 O(n log n) / 最坏 O(n²) / 空间 O(log n) · 不稳定 · 分治与分区",
            "二分 · 最好 O(1) / 平均·最坏 O(log n) / 空间 O(1) · 前提：数组有序"
    };

    private SortEngine() {}

    abstract static class Stepper {
        final int[] a;
        int comparisons, moves, steps, found = -1;
        int[] marks = new int[0];
        boolean done = false;
        String note = "就绪";

        Stepper(int[] a) { this.a = a; }

        abstract void step();

        void mark(int... m) { marks = m; }

        void swap(int i, int j) {
            int t = a[i];
            a[i] = a[j];
            a[j] = t;
            moves++;
        }
    }

    static Stepper create(int index, int[] a) {
        switch (index) {
            case 1: return new Selection(a);
            case 2: return new Insertion(a);
            case 3: return new Quick(a);
            case 4: return new Binary(a);
            default: return new Bubble(a);
        }
    }

    static int[] randomArray(int n) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = i + 1;
        Random r = new Random();
        for (int i = n - 1; i > 0; i--) {
            int j = r.nextInt(i + 1);
            int t = a[i]; a[i] = a[j]; a[j] = t;
        }
        return a;
    }

    private static final class Bubble extends Stepper {
        int i = 0, j = 0;
        Bubble(int[] a) { super(a); }
        void step() {
            if (done) return;
            while (i < a.length - 1 && j >= a.length - 1 - i) { j = 0; i++; }
            if (i >= a.length - 1) { done = true; mark(); note = "完成"; return; }
            steps++; comparisons++;
            mark(j, j + 1);
            if (a[j] > a[j + 1]) { swap(j, j + 1); note = "交换"; } else note = "比较";
            j++;
        }
    }

    private static final class Selection extends Stepper {
        int i = 0, j = 1, min = 0;
        Selection(int[] a) { super(a); }
        void step() {
            if (done) return;
            while (i < a.length - 1 && j >= a.length) {
                if (min != i) swap(i, min);
                i++; j = i + 1; min = i;
            }
            if (i >= a.length - 1) { done = true; mark(); note = "完成"; return; }
            steps++; comparisons++;
            mark(min, j);
            if (a[j] < a[min]) min = j;
            j++;
        }
    }

    private static final class Insertion extends Stepper {
        int i = 1, j = 1, key;
        Insertion(int[] a) { super(a); key = a.length > 1 ? a[1] : 0; }
        void step() {
            if (done) return;
            if (i >= a.length) { done = true; mark(); note = "完成"; return; }
            steps++;
            if (j > 0 && a[j - 1] > key) {
                comparisons++;
                a[j] = a[j - 1]; moves++; j--;
                mark(j, j + 1); note = "右移";
            } else {
                comparisons++;
                a[j] = key;
                mark(j);
                i++;
                if (i < a.length) { j = i; key = a[i]; } else done = true;
                note = "插入";
            }
        }
    }

    private static final class Quick extends Stepper {
        final ArrayDeque<int[]> ranges = new ArrayDeque<>();
        int lo = 0, hi = 0, i = 0, j = 0, pivot = 0;
        boolean partitioning = false;
        Quick(int[] a) { super(a); ranges.push(new int[]{0, a.length - 1}); }
        void step() {
            if (done) return;
            steps++;
            while (!partitioning) {
                if (ranges.isEmpty()) { done = true; mark(); note = "完成"; return; }
                int[] r = ranges.pop();
                lo = r[0]; hi = r[1];
                if (lo >= hi) continue;
                pivot = a[hi]; i = lo - 1; j = lo; partitioning = true;
            }
            if (j <= hi) {
                comparisons++;
                mark(j, hi);
                if (a[j] <= pivot) { i++; if (i != j) swap(i, j); }
                j++;
                note = "分区比较";
            } else {
                partitioning = false;
                mark(i);
                if (lo <= i - 1) ranges.push(new int[]{lo, i - 1});
                if (i + 1 <= hi) ranges.push(new int[]{i + 1, hi});
                note = "基准归位";
            }
        }
    }

    private static final class Binary extends Stepper {
        int lo, hi, target;
        Binary(int[] a) {
            super(a);
            Arrays.sort(a);
            lo = 0; hi = a.length - 1;
            target = a.length > 0 ? a[a.length / 2] : 0;
            note = "目标值 " + target;
        }
        void step() {
            if (done) return;
            steps++;
            if (lo > hi) { done = true; mark(); note = "未找到"; return; }
            int m = (lo + hi) >>> 1;
            comparisons++;
            mark(m, lo, hi);
            if (a[m] == target) { found = m; done = true; note = "命中 " + target; }
            else if (a[m] < target) { lo = m + 1; note = "取右半区"; }
            else { hi = m - 1; note = "取左半区"; }
        }
    }
}
