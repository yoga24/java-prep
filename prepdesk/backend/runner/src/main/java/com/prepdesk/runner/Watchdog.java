package com.prepdesk.runner;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

/** Limits a process from outside, because Java's own settings cover neither native memory nor threads. */
final class Watchdog {
    private static final int POLL_MS = 50;

    record Finished(Verdict stoppedFor, int exitCode, String output, long millis, int peakMb) {}

    static Finished supervise(Process process, String input, Duration time, int maxMb, int maxThreads, int maxOutput)
            throws IOException, InterruptedException {
        long start = System.nanoTime();
        var reason = new AtomicReference<Verdict>();
        var output = new ByteArrayOutputStream();
        Thread reader = Thread.ofVirtual().start(() -> {
            var buffer = new byte[8192];
            try (var in = process.getInputStream()) {
                for (int n; (n = in.read(buffer)) > 0; ) {
                    if (output.size() + n > maxOutput) {
                        stop(process, reason, Verdict.OUTPUT_LIMIT);
                        return;
                    }
                    output.write(buffer, 0, n);
                }
            } catch (IOException ended) {
                // The pipe closes when the process is stopped.
            }
        });
        Thread writer = Thread.ofVirtual().start(() -> {
            try (var out = process.getOutputStream()) {
                out.write(input.getBytes(StandardCharsets.UTF_8));
            } catch (IOException ended) {
                // The program may end without reading everything.
            }
        });
        int peakMb = 0;
        try {
            while (!process.waitFor(POLL_MS, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                if (System.nanoTime() - start > time.toNanos()) stop(process, reason, Verdict.TIME_LIMIT);
                int[] usage = usage(process.pid());
                peakMb = Math.max(peakMb, usage[0]);
                if (usage[0] > maxMb) stop(process, reason, Verdict.MEMORY_LIMIT);
                if (usage[1] > maxThreads) stop(process, reason, Verdict.THREAD_LIMIT);
            }
        } finally {
            process.destroyForcibly().waitFor();
        }
        reader.join();
        writer.join();
        return new Finished(reason.get(), process.exitValue(), output.toString(StandardCharsets.UTF_8),
                (System.nanoTime() - start) / 1_000_000, peakMb);
    }

    private static void stop(Process process, AtomicReference<Verdict> reason, Verdict why) {
        if (process.isAlive() && reason.compareAndSet(null, why)) process.destroyForcibly();
    }

    /** @return memory in MB and number of threads; zeros if the process has just ended */
    private static int[] usage(long pid) throws IOException, InterruptedException {
        String[] memory = ps("-o", "rss=", "-p", Long.toString(pid));
        if (memory.length == 0) return new int[2];
        // One header line, then one line for each thread.
        int threads = Math.max(0, ps("-M", "-p", Long.toString(pid)).length - 1);
        return new int[] {Integer.parseInt(memory[0].strip()) / 1024, threads};
    }

    private static String[] ps(String... args) throws IOException, InterruptedException {
        var command = new java.util.ArrayList<>(java.util.List.of("/bin/ps"));
        command.addAll(java.util.List.of(args));
        Process ps = new ProcessBuilder(command).redirectErrorStream(true).start();
        String text = new String(ps.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return ps.waitFor() == 0 && !text.isBlank() ? text.strip().split("\n") : new String[0];
    }

    private Watchdog() {}
}
