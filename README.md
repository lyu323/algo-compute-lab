# 算法算力 AlgoComputeLab

一个纯本地运行的 Android 算力实验工具，把「跑分、监控、算法演示」装进同一个 App。无需联网、无需任何权限、不申请敏感数据、不挖矿。

## 功能

### 1. 算力跑分
- 五项 CPU 内核基准：整数逻辑 ALU、64×64 矩阵乘 FP64、SHA-256 摘要吞吐、缓存/分支访存、二分查找
- 工作量自适应标定，按每核约 0.6 秒自动伸缩，快慢设备都能在数秒内跑完
- 支持单核 / 多核并行切换（线程池按 `availableProcessors()` 切分任务）
- 输出各分项吞吐量（MOPS / MB/s）、耗时、操作数与单项分，综合分取几何平均

### 2. 算力状态监控
- 每秒采样 CPU 占用（`/proc/stat` 差分）、内存可用量（`/proc/meminfo`）、CPU 频率、芯片温度、电池状态
- 自绘 60 秒双曲线图（CPU 青色 / 内存紫色）
- 只读系统节点与电池系统广播，部分机型会限制频率/温度传感器访问，界面会标注「传感器受限」

### 3. 算法可视化
- 冒泡、选择、插入、快速排序 + 二分查找，全部实现为可单步执行的状态机
- 柱状图逐帧高亮：黄色比较位、红色交换位、紫色边界、绿色完成/命中
- 可调数据规模（16–120）与播放速度，实时统计比较次数、移动/交换次数、步数
- 展示每种算法的最好/平均/最坏时间复杂度、空间复杂度与稳定性

## 技术栈

| 项 | 值 |
|---|---|
| 语言 | Java 17（源码兼容 Java 8 语法风格） |
| 最低系统 | Android 5.0 (API 21) |
| 编译/目标 SDK | 34 |
| 构建 | Gradle 8.6 + Android Gradle Plugin 8.4.0 |
| 依赖 | 零第三方库，仅 Android 框架 API |

UI 全部由代码构建 + 两个自绘 `View`（柱状数组、历史曲线），无 AndroidX、无网络权限。

## 目录结构

```
app/src/main/java/com/lyu323/algocompute/
├── MainActivity.java     三页签容器
├── Ui.java               暗色主题 UI 工具
├── ComputeBench.java     跑分内核与并行调度
├── SysInfo.java          /proc 与 /sys 只读采样
├── SortEngine.java       排序/查找状态机
├── ArrayView.java        柱状数组自绘
├── HistoryView.java      60 秒曲线自绘
├── BenchPanel.java       跑分页
├── MonitorPanel.java     监控页
└── VisualPanel.java      可视化页
.github/workflows/build.yml  自动编译并回写 APK
```

## 构建

```bash
# Android Studio 直接打开本目录，或命令行：
./gradlew assembleDebug
```

产物：`app/build/outputs/apk/debug/app-debug.apk`（debug 签名，可直接安装）。

仓库也已启用 GitHub Actions：向 `main` 推送代码会自动编译，把 wrapper 与编译好的 APK 回写到 `apk/` 目录，同时上传为 Actions artifact。可直接下载 `apk/AlgoComputeLab-v1.0.0-debug.apk` 安装。

## 说明

- 跑分分数仅供同一设备不同状态（如省电模式、温控前后）的横向对比，不是跨架构的绝对性能标准；ARM 与 x86、不同 ABI、JIT 预热差异都会影响结果。
- 长时间高频跑分会引起发热降频，属正常现象。

## License

MIT
