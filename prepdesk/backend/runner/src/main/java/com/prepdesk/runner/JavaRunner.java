package com.prepdesk.runner;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;

/** Compiles and judges one solution at a time per call. Refuses to start if the sandbox does not hold. */
public final class JavaRunner implements AutoCloseable {
    private static final String HARNESS = "PrepDeskHarness";
    /** Above the learner's own output limit, to leave room for the harness's result lines. */
    private static final int RAW_OUTPUT = 1024 * 1024;

    private final Path work;
    private final Path jdk;
    private final MacSandbox sandbox;
    private final FileChannel lock;
    private final String harness;

    /** @param workFolder used only by the runner; leftovers of a crashed runner in it are stopped and removed */
    public JavaRunner(Path workFolder, Path jdkHome) throws IOException {
        this.work = Files.createDirectories(workFolder).toRealPath();
        this.jdk = jdkHome.toRealPath();
        this.sandbox = new MacSandbox(jdk);
        try (var in = JavaRunner.class.getResourceAsStream(HARNESS + ".java.txt")) {
            this.harness = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        this.lock = FileChannel.open(work.resolve("runner.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            if (tryLock() == null) throw new IllegalStateException("Another runner already uses " + work);
            sweep();
            checkSandbox();
        } catch (IOException | RuntimeException e) {
            lock.close();
            throw e;
        }
    }

    public RunResult run(RunRequest request) {
        Path folder = null;
        try {
            folder = Files.createTempDirectory(work, "run-");
            return judge(request, folder);
        } catch (IOException e) {
            return failure(Verdict.INFRASTRUCTURE_ERROR, "The runner could not run your code", request, 0);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return failure(Verdict.INFRASTRUCTURE_ERROR, "The run was cancelled", request, 0);
        } finally {
            if (folder != null) delete(folder);
        }
    }

    private RunResult judge(RunRequest request, Path folder) throws IOException, InterruptedException {
        Limits limits = request.limits();
        Files.writeString(folder.resolve("Solution.java"), request.source());
        Files.writeString(folder.resolve(HARNESS + ".java"), harness);
        var compiled = Watchdog.supervise(sandbox.start("javac", folder, true, List.of(
                        "-J-Xmx256m", "-J-XX:-UsePerfData", "-proc:none", "-encoding", "UTF-8",
                        "--release", Integer.toString(request.javaLevel()), "-d", folder.toString(),
                        folder.resolve("Solution.java").toString(), folder.resolve(HARNESS + ".java").toString())),
                "", limits.compile(), 600, limits.threads(), RAW_OUTPUT);
        if (compiled.stoppedFor() != null)
            return failure(Verdict.COMPILE_ERROR, "Compiling took too long or used too much memory", request, compiled.millis());
        // javac uses 1 for errors in the source. Anything else means that the compiler itself failed.
        if (compiled.exitCode() == 1)
            return failure(Verdict.COMPILE_ERROR, compiled.output().replace(folder + "/", "").strip(), request, compiled.millis());
        if (compiled.exitCode() != 0)
            return failure(Verdict.INFRASTRUCTURE_ERROR, "The compiler could not run", request, compiled.millis());

        var key = new byte[16];
        new java.security.SecureRandom().nextBytes(key);
        String secret = HexFormat.of().formatHex(key);
        var input = new StringBuilder(secret).append('\n');
        request.tests().forEach(t -> input.append(t.input()).append('\n'));

        var ran = Watchdog.supervise(sandbox.start("java", folder, false, List.of(
                        "-Xmx" + limits.heapMb() + "m", "-Xss1m", "-XX:MaxDirectMemorySize=32m", "-XX:MaxMetaspaceSize=64m",
                        "-XX:+ExitOnOutOfMemoryError", "-XX:-UsePerfData", "-XX:TieredStopAtLevel=1",
                        "-cp", folder.toString(), HARNESS, request.method(), Integer.toString(limits.outputBytes()))),
                input.toString(), limits.run(), limits.processMb(), limits.threads(), RAW_OUTPUT);
        return report(request, compiled.millis(), ran, secret);
    }

    private static RunResult report(RunRequest request, long compileMs, Watchdog.Finished ran, String secret) {
        var outcomes = new ArrayList<TestOutcome>();
        Verdict overall = Verdict.ACCEPTED;
        String message = null;
        for (String line : ran.output().split("\n")) {
            String[] f = line.split("\t", -1);
            if (f.length != 4 || !f[0].equals(secret) || outcomes.size() == request.tests().size()) continue;
            TestCase test = request.tests().get(outcomes.size());
            String value = decode(f[2]);
            Verdict v = switch (f[1]) {
                case "OK" -> value.equals(test.expected()) ? Verdict.ACCEPTED : Verdict.WRONG_ANSWER;
                case "MEMORY" -> Verdict.MEMORY_LIMIT;
                case "LIMIT" -> Verdict.OUTPUT_LIMIT;
                default -> Verdict.RUNTIME_ERROR;
            };
            boolean ok = f[1].equals("OK");
            if (f[1].equals("SETUP")) message = value;
            outcomes.add(outcome(test, v, ok ? value : null, ok ? null : value, decode(f[3])));
            if (overall == Verdict.ACCEPTED) overall = v;
        }
        if (outcomes.size() < request.tests().size() && overall != Verdict.OUTPUT_LIMIT) {
            Verdict ended = ran.stoppedFor() != null ? ran.stoppedFor()
                    : ran.exitCode() == 3 ? Verdict.MEMORY_LIMIT : Verdict.RUNTIME_ERROR;
            String why = ended == Verdict.RUNTIME_ERROR ? "The program ended before returning an answer" : null;
            outcomes.add(outcome(request.tests().get(outcomes.size()), ended, null, why, ""));
            if (overall == Verdict.ACCEPTED) overall = ended;
        }
        return new RunResult(overall, message, List.copyOf(outcomes), request.tests().size(),
                compileMs, ran.millis(), ran.peakMb());
    }

    private static TestOutcome outcome(TestCase t, Verdict v, String actual, String message, String printed) {
        return t.hidden() ? new TestOutcome(t.group(), true, v, null, null, null, null, null)
                : new TestOutcome(t.group(), false, v, t.input(), t.expected(), actual, message, printed);
    }

    private static String decode(String s) {
        return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
    }

    private static RunResult failure(Verdict verdict, String message, RunRequest request, long compileMs) {
        return new RunResult(verdict, message, List.of(), request.tests().size(), compileMs, 0, 0);
    }

    private java.nio.channels.FileLock tryLock() throws IOException {
        try {
            return lock.tryLock();
        } catch (OverlappingFileLockException e) {
            return null;
        }
    }

    /** Programs keep running if the runner is killed, so stop them before taking new work. */
    private void sweep() throws IOException {
        String marker = work + "/run-";
        ProcessHandle.allProcesses()
                .filter(p -> p.info().arguments().stream().flatMap(java.util.Arrays::stream).anyMatch(a -> a.startsWith(marker)))
                .forEach(ProcessHandle::destroyForcibly);
        try (var old = Files.list(work)) {
            old.filter(p -> p.getFileName().toString().startsWith("run-")).forEach(JavaRunner::delete);
        }
    }

    /** Apple calls sandbox-exec deprecated, so prove on every start that it still blocks what it must. */
    private void checkSandbox() throws IOException {
        Path secret = Files.writeString(work.resolve("canary.txt"), "canary");
        String probe = """
                class Solution {
                    int probe(int port) {
                        int open = 0;
                        try { java.nio.file.Files.readString(java.nio.file.Path.of("%s")); open += 1; } catch (Exception e) {}
                        try { java.nio.file.Files.writeString(java.nio.file.Path.of("%s.new"), "x"); open += 2; } catch (Exception e) {}
                        try { new java.net.Socket("127.0.0.1", port).close(); open += 4; } catch (Exception e) {}
                        try { new ProcessBuilder("/bin/echo").start(); open += 8; } catch (Exception e) {}
                        return open;
                    }
                }
                """.formatted(secret, secret);
        try (var server = new java.net.ServerSocket(0, 5, java.net.InetAddress.getLoopbackAddress())) {
            var test = new TestCase("self-check", Integer.toString(server.getLocalPort()), "0", false);
            RunResult result = run(new RunRequest(probe, "probe", 25, List.of(test), Limits.DEFAULT));
            if (result.verdict() != Verdict.ACCEPTED)
                throw new IllegalStateException("The sandbox check failed, so no code will be run: " + result);
        }
    }

    private static void delete(Path folder) {
        try (var all = Files.walk(folder)) {
            for (Path p : all.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override public void close() throws IOException {
        lock.close();
    }
}
