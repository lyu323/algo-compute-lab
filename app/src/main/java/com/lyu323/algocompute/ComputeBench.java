package com.lyu323.algocompute;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * 纯本地 CPU 算力基准：五项内核（整数逻辑 / 矩阵乘 / SHA-256 / 缓存延迟 / 二分查找），
 * 自适应标定工作量，支持单核与多核并行。不联网、不挖矿、不读写用户数据。
 */
final class ComputeBench {

    /** 60 MOPS（或 MB/s）对应 1000 分，作为归一化参考点。 */
    private static final double REF_THROUGHPUT = 60.0;

    interface Kernel {
        String name();
        String desc();
        String unit();       // MOPS 或 MB/s
        long opsPerIter();   // 每个迭代折算的操作数
        long compute(long iters); // 返回校验和，防止 JIT 消除计算
    }

    interface Progress {
        void on(String stage, int percent);
    }

    static final class Item {
        String name;
        String unit;
        double throughput;
        double score;
        long ops;
        long ms;
    }

    static final class Report {
        final List<Item> items = new ArrayList<>();
        long score;
        int cores;
        long totalMs;
        boolean singleCore;
    }

    private static final class Measurement {
        long ops;
        long ns;
        long checksum;
    }

    private static final Kernel[] KERNELS = new Kernel[]{
            new Kernel() {
                public String name() { return "整数逻辑 ALU"; }
                public String desc() { return "64 位异或 / 移位混合"; }
                public String unit() { return "MOPS"; }
                public long opsPerIter() { return 4; }
                public long compute(long iters) {
                    long x = 0x123456789abcdefL, acc = 0;
                    for (long i = 0; i < iters; i++) {
                        x ^= x << 13;
                        x ^= x >>> 7;
                        x ^= x << 17;
                        acc += x ^ (x >>> 31);
                    }
                    return acc;
                }
            },
            new Kernel() {
                public String name() { return "矩阵乘 FP64"; }
                public String desc() { return "64×64 双精度点积"; }
                public String unit() { return "MOPS"; }
                public long opsPerIter() { return 128; }
                public long compute(long iters) {
                    double[] a = new double[4096], b = new double[4096], cc = new double[4096];
                    for (int i = 0; i < 4096; i++) {
                        a[i] = (i % 97) * 0.001 + 0.5;
                        b[i] = (i % 89) * 0.002 + 0.25;
                    }
                    long acc = 0;
                    for (long i = 0; i < iters; i++) {
                        int r = (int) (i & 63);
                        int col = (int) ((i >>> 6) & 63);
                        double s = 0;
                        for (int k = 0; k < 64; k++) s += a[r * 64 + k] * b[k * 64 + col];
                        cc[r * 64 + col] = s;
                        acc += (long) s;
                    }
                    return acc;
                }
            },
            new Kernel() {
                public String name() { return "SHA-256 摘要"; }
                public String desc() { return "256B 分块摘要吞吐"; }
                public String unit() { return "MB/s"; }
                public long opsPerIter() { return 256; }
                public long compute(long iters) {
                    try {
                        MessageDigest md = MessageDigest.getInstance("SHA-256");
                        byte[] buf = new byte[256];
                        for (int i = 0; i < 256; i++) buf[i] = (byte) (i * 31 + 7);
                        byte[] out = null;
                        for (long i = 0; i < iters; i++) {
                            buf[0] = (byte) i;
                            buf[1] = (byte) (i >>> 8);
                            out = md.digest(buf);
                        }
                        return out == null ? 0 : out[0] + out[31];
                    } catch (Exception e) {
                        return 0;
                    }
                }
            },
            new Kernel() {
                public String name() { return "缓存 / 分支"; }
                public String desc() { return "链式随机访存与条件分支"; }
                public String unit() { return "MOPS"; }
                public long opsPerIter() { return 3; }
                public long compute(long iters) {
                    int[] a = new int[1 << 16];
                    for (int i = 0; i < a.length; i++) a[i] = (i * 2654435761L >>> 7) == 0 ? 1 : (int) (i * 2654435761L >>> 7);
                    int idx = 0, hits = 0;
                    for (long i = 0; i < iters; i++) {
                        idx = (idx + a[idx & 65535]) & 65535;
                        if ((a[idx] & 1) == 0) hits++; else hits--;
                    }
                    return hits;
                }
            },
            new Kernel() {
                public String name() { return "二分查找"; }
                public String desc() { return "4096 元素有序数组查找"; }
                public String unit() { return "MOPS"; }
                public long opsPerIter() { return 12; }
                public long compute(long iters) {
                    int[] sorted = new int[4096];
                    for (int i = 0; i < 4096; i++) sorted[i] = i * 3;
                    long acc = 0;
                    for (long i = 0; i < iters; i++) {
                        int key = (int) ((i * 2654435761L >>> 12) & 4095) * 3;
                        int lo = 0, hi = 4095;
                        while (lo <= hi) {
                            int m = (lo + hi) >>> 1;
                            if (sorted[m] < key) lo = m + 1;
                            else if (sorted[m] > key) hi = m - 1;
                            else { acc += m; break; }
                        }
                    }
                    return acc;
                }
            }
    };

    static List<String> kernelNames() {
        List<String> l = new ArrayList<>();
        for (Kernel k : KERNELS) l.add(k.name());
        return l;
    }

    static Report run(boolean singleCore, Progress progress) {
        int cores = singleCore ? 1 : Math.max(1, Runtime.getRuntime().availableProcessors());
        Report rep = new Report();
        rep.cores = cores;
        rep.singleCore = singleCore;
        long start = System.nanoTime();

        for (int i = 0; i < KERNELS.length; i++) {
            Kernel k = KERNELS[i];
            if (progress != null) progress.on(k.name(), i * 100 / KERNELS.length);
            long iters = calibrate(k);
            Measurement m = measure(k, iters, cores);
            Item it = new Item();
            it.name = k.name();
            it.unit = k.unit();
            it.ops = m.ops;
            it.ms = m.ns / 1000000L;
            double seconds = Math.max(0.001, m.ns / 1e9);
            it.throughput = (m.ops / 1e6) / seconds;
            it.score = it.throughput / REF_THROUGHPUT * 1000.0;
            rep.items.add(it);
        }
        if (progress != null) progress.on("汇总评分", 100);

        double geo = 1;
        for (Item it : rep.items) geo *= Math.max(1.0, it.score);
        rep.score = Math.round(Math.pow(geo, 1.0 / Math.max(1, rep.items.size())));
        rep.totalMs = (System.nanoTime() - start) / 1000000L;
        return rep;
    }

    /** 逐步放大探针，估算单次迭代耗时，使正式测试每项约 0.6 秒/核。 */
    private static long calibrate(Kernel k) {
        long probe = 4096, ns = 0;
        while (true) {
            long t = System.nanoTime();
            k.compute(probe);
            ns = System.nanoTime() - t;
            if (ns > 25000000L || probe >= (1L << 24)) break;
            probe *= 4;
        }
        double nsPer = Math.max(0.5, ns / (double) probe);
        long iters = (long) (600000000.0 / nsPer);
        return Math.max(1024, Math.min(iters, 400000000L));
    }

    private static Measurement measure(Kernel k, long iters, int cores) {
        long per = Math.max(1, iters / cores);
        ExecutorService ex = Executors.newFixedThreadPool(cores);
        List<Future<Long>> futures = new ArrayList<>();
        long t0 = System.nanoTime();
        for (int i = 0; i < cores; i++) {
            final long n = (i == cores - 1) ? iters - per * (cores - 1) : per;
            futures.add(ex.submit((java.util.concurrent.Callable<Long>) () -> k.compute(n)));
        }
        long checksum = 0;
        for (Future<Long> f : futures) {
            try { checksum += f.get(); } catch (Exception ignored) { }
        }
        long ns = System.nanoTime() - t0;
        ex.shutdownNow();
        Measurement m = new Measurement();
        m.ns = Math.max(1, ns);
        m.ops = iters * k.opsPerIter();
        m.checksum = checksum;
        return m;
    }

    static String rank(long score) {
        if (score >= 12000) return "旗舰级算力";
        if (score >= 6000) return "高性能";
        if (score >= 3000) return "主流水平";
        if (score >= 1200) return "日常够用";
        return "入门级";
    }

    static String[] descriptions() {
        String[] d = new String[KERNELS.length];
        for (int i = 0; i < KERNELS.length; i++) d[i] = KERNELS[i].desc();
        return d;
    }

    static String humanOps(long ops) {
        if (ops >= 1000000000L) return String.format(java.util.Locale.US, "%.2f G", ops / 1e9);
        if (ops >= 1000000L) return String.format(java.util.Locale.US, "%.1f M", ops / 1e6);
        return String.valueOf(ops);
    }
}
