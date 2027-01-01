package org.telegram.messenger.utils;

import android.annotation.TargetApi;
import android.os.Build;
import android.os.Debug;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.view.FrameMetrics;
import android.view.Window;

import java.util.Locale;

/**
 * An explicitly started, bounded, in-memory test of one window and its process.
 * No payload, identifier, persistent storage, logging, or transport is involved.
 * Lifecycle operations belong to the main thread; frame and memory samples use one worker.
 */
@TargetApi(24)
public final class PerformanceTestSession {
    private static final long LIMIT_MS = 120_000L;
    private static final long SAMPLE_MS = 5_000L;
    private static final int HISTOGRAM_MS = 256;
    private static final long NS_PER_MS = 1_000_000L;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final long[] frameHistogram = new long[HISTOGRAM_MS + 2];
    private final long started;
    private final long cpuStarted;
    private final boolean optimizationEnabled;
    private Window window;
    private HandlerThread thread;
    private Handler worker;
    private boolean running;
    private long cpuMs, cpuWallMs, durationMs;
    private long frames, droppedReports, firstDraws, deadlineFrames, missedDeadlines;
    private long memorySamples, javaHeapPeakBytes, nativeHeapPeakBytes;
    private String report;

    private final Runnable timeout = this::stop;
    private final Window.OnFrameMetricsAvailableListener listener = (window, frame, dropped) -> {
        // Read primitives within the callback; Android reuses the FrameMetrics object.
        long total = frame.getMetric(FrameMetrics.TOTAL_DURATION);
        long deadline = Build.VERSION.SDK_INT >= 31 ? frame.getMetric(FrameMetrics.DEADLINE) : -1;
        recordFrame(total, deadline, frame.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1, dropped);
    };
    private final Runnable sample = new Runnable() {
        @Override
        public void run() {
            if (sampleProcess()) {
                synchronized (PerformanceTestSession.this) {
                    if (running && worker != null) {
                        worker.postDelayed(this, SAMPLE_MS);
                    }
                }
            }
        }
    };

    private PerformanceTestSession(Window window, boolean optimizationEnabled) {
        this.window = window;
        this.optimizationEnabled = optimizationEnabled;
        cpuStarted = Process.getElapsedCpuTime();
        started = SystemClock.elapsedRealtime();
    }

    /** Must be called on the main thread with a foreground, hardware-accelerated window. */
    public static PerformanceTestSession start(Window window, boolean optimizationEnabled) {
        if (Build.VERSION.SDK_INT < 24 || window == null || !window.getDecorView().isHardwareAccelerated()) {
            return null;
        }
        PerformanceTestSession session = new PerformanceTestSession(window, optimizationEnabled);
        try {
            session.thread = new HandlerThread("PerformanceTest");
            session.thread.start();
            session.worker = new Handler(session.thread.getLooper());
            synchronized (session) {
                session.running = true;
            }
            window.addOnFrameMetricsAvailableListener(session.listener, session.worker);
            session.worker.post(session.sample);
            session.main.postDelayed(session.timeout, LIMIT_MS);
            return session;
        } catch (RuntimeException e) {
            session.stop();
            return null;
        }
    }

    public synchronized boolean isRunning() {
        return running;
    }

    /** The last completed report; never exposes a partially collected session. */
    public synchronized String getReport() {
        return report;
    }

    private boolean withinLimit(long now) {
        return running && now - started < LIMIT_MS;
    }

    private synchronized void recordFrame(long total, long deadline, boolean firstDraw, int dropped) {
        if (!withinLimit(SystemClock.elapsedRealtime())) {
            return;
        }
        droppedReports += Math.max(0, dropped);
        if (firstDraw) {
            firstDraws++;
            return;
        }
        if (total < 0) {
            return;
        }
        // Round up to a 1 ms bin, overflow included without narrowing or overflow arithmetic.
        int bucket = total > HISTOGRAM_MS * NS_PER_MS ? HISTOGRAM_MS + 1
                : (int) ((total + NS_PER_MS - 1) / NS_PER_MS);
        frameHistogram[bucket]++;
        frames++;
        if (deadline > 0) {
            deadlineFrames++;
            if (total >= deadline) {
                missedDeadlines++;
            }
        }
    }

    private boolean sampleProcess() {
        synchronized (this) {
            if (!withinLimit(SystemClock.elapsedRealtime())) {
                return false;
            }
        }
        Runtime runtime = Runtime.getRuntime();
        long javaHeap = Math.max(0, runtime.totalMemory() - runtime.freeMemory());
        long nativeHeap = Math.max(0, Debug.getNativeHeapAllocatedSize());
        synchronized (this) {
            if (!withinLimit(SystemClock.elapsedRealtime())) {
                return false;
            }
        }
        long cpu = Process.getElapsedCpuTime();
        long now = SystemClock.elapsedRealtime();
        synchronized (this) {
            if (!withinLimit(now)) {
                return false;
            }
            memorySamples++;
            javaHeapPeakBytes = Math.max(javaHeapPeakBytes, javaHeap);
            nativeHeapPeakBytes = Math.max(nativeHeapPeakBytes, nativeHeap);
            recordCpu(cpu, now);
            return true;
        }
    }

    private void recordCpu(long cpu, long now) {
        if (now >= started && now - started <= LIMIT_MS && cpu >= cpuStarted) {
            cpuMs = cpu - cpuStarted;
            cpuWallMs = now - started;
        }
    }

    /** Stop before pause/destruction. No wait for the worker and no auto-resume. Main thread only. */
    public void stop() {
        synchronized (this) {
            if (!running && thread == null) {
                return;
            }
            running = false;
            long now = SystemClock.elapsedRealtime();
            if (now - started < LIMIT_MS) {
                long cpu = Process.getElapsedCpuTime();
                now = SystemClock.elapsedRealtime();
                recordCpu(cpu, now);
            }
            durationMs = Math.max(0, Math.min(LIMIT_MS, now - started));
            report = buildReport();
        }
        main.removeCallbacks(timeout);
        if (window != null) {
            try {
                window.removeOnFrameMetricsAvailableListener(listener);
            } catch (RuntimeException ignored) {
                // A failed registration or destroyed window cannot retain useful measurements.
            }
            window = null;
        }
        if (worker != null) {
            worker.removeCallbacksAndMessages(null);
            worker = null;
        }
        if (thread != null) {
            thread.quitSafely();
            thread = null;
        }
    }

    private int percentile95UpperMs() {
        if (frames == 0) {
            return -1;
        }
        long target = frames - frames / 20;
        long seen = 0;
        for (int i = 0; i <= HISTOGRAM_MS; i++) {
            seen += frameHistogram[i];
            if (seen >= target) {
                return i;
            }
        }
        return -1; // p95 lies in the >256 ms bucket.
    }

    private String buildReport() {
        // Fixed whitelist of numeric aggregates; no wall-clock timestamp or runtime identifiers.
        return String.format(Locale.US, "schema=1\noptimization_enabled=%d\nduration_ms=%d\ncpu_time_ms=%d\ncpu_wall_ms=%d\n"
                        + "memory_samples=%d\njava_heap_peak_bytes=%d\nnative_heap_peak_bytes=%d\n"
                        + "frames=%d\nfirst_draw_frames=%d\ndropped_reports=%d\nframe_p95_ms_upper=%d\n"
                        + "frames_over_256ms=%d\ndeadline_frames=%d\nmissed_deadlines=%d",
                optimizationEnabled ? 1 : 0, durationMs, cpuMs, cpuWallMs, memorySamples, javaHeapPeakBytes, nativeHeapPeakBytes,
                frames, firstDraws, droppedReports, percentile95UpperMs(), frameHistogram[HISTOGRAM_MS + 1],
                deadlineFrames, missedDeadlines);
    }
}
