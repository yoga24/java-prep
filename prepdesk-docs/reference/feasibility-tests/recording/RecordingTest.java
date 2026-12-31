package com.prepdesk.runner;

import java.nio.file.*;
import java.time.Duration;
import java.util.*;

/** Uses the real sandbox and limits of the runner. Arguments: classes of the recorder, folder for results, number of timed runs. */
public final class RecordingTest {
    record Run(String result, List<String> steps, long compile, long millis, int mb, String stopped, String rest) {}
    static Path jdk = Path.of(System.getProperty("java.home")), tools, work;

    static Run run(String source, String method, String input, boolean record) throws Exception { return run(source, method, input, record, 4, 21); }

    static Run run(String source, String method, String input, boolean record, int seconds, int level) throws Exception {
        Path folder = Files.createTempDirectory(work, "trace-").toRealPath();
        try {
            var sandbox = new MacSandbox(jdk.toRealPath());
            Files.writeString(folder.resolve("Solution.java"), source);
            try (var in = JavaRunner.class.getResourceAsStream("PrepDeskHarness.java.txt")) { Files.write(folder.resolve("PrepDeskHarness.java"), in.readAllBytes()); }
            var c = Watchdog.supervise(sandbox.start("javac", folder, true, List.of("-J-Xmx256m", "-J-XX:-UsePerfData", "-g", "-proc:none", "--release", "" + level,
                    "-d", folder.toString(), folder + "/Solution.java", folder + "/PrepDeskHarness.java")), "", Duration.ofSeconds(15), 600, 256, 1 << 20);
            if (c.exitCode() != 0) throw new IllegalStateException(c.output());
            var args = new ArrayList<>(List.of("-Xmx128m", "-Xss1m", "-XX:MaxDirectMemorySize=32m", "-XX:MaxMetaspaceSize=64m", "-XX:+ExitOnOutOfMemoryError", "-XX:-UsePerfData", "-XX:TieredStopAtLevel=1", "-cp"));
            if (record) {
                Path t = Files.createDirectory(folder.resolve("tool"));
                try (var all = Files.list(tools)) { for (Path p : all.filter(p -> p.toString().endsWith(".class")).toList()) Files.copy(p, t.resolve(p.getFileName())); }
                args.addAll(List.of(t.toString(), "TraceMain", folder.toString(), method, "65536"));
            } else args.addAll(List.of(folder.toString(), "PrepDeskHarness", method, "65536"));
            var r = Watchdog.supervise(sandbox.start("java", folder, false, args), "KEY\n" + input + "\n", Duration.ofSeconds(seconds), 400, 256, 6 << 20);
            var steps = new ArrayList<String>(); var rest = new StringBuilder(); String result = "none";
            for (String l : r.output().split("\n")) {
                if (l.startsWith("{")) steps.add(l);
                else if (l.startsWith("KEY\t")) { String[] f = l.split("\t", -1); result = f[1] + " " + new String(Base64.getDecoder().decode(f[2])) + " |" + new String(Base64.getDecoder().decode(f[3])); }
                else rest.append(l).append('\n');
            }
            return new Run(result, steps, c.millis(), r.millis(), r.peakMb(), "" + r.stoppedFor(), rest.toString());
        } finally { try (var all = Files.walk(folder)) { for (Path p : all.sorted(Comparator.reverseOrder()).toList()) Files.delete(p); } }
    }

    public static void main(String[] a) throws Exception {
        tools = Path.of(a[0]); Path out = Files.createDirectories(Path.of(a[1])); work = Files.createTempDirectory("prepdesk-recording").toRealPath();
        int runs = Integer.parseInt(a[2]); var total = new ArrayList<Long>(); int same = 0, n = 0;
        try (var files = Files.list(Path.of("programs"))) {
            for (Path p : files.sorted().toList()) {
                String src = Files.readString(p), name = p.getFileName().toString().replace(".java", "");
                String[] h = src.lines().findFirst().get().substring(3).split(" \\| ");
                Run plain = run(src, h[0], h[1], false), traced = run(src, h[0], h[1], true);
                Files.write(out.resolve(name + ".steps"), traced.steps);
                boolean ok = plain.result.equals(traced.result) && plain.result.equals("OK " + h[2] + " |"); n++; if (ok) same++;
                for (int i = 0; i < runs; i++) { Run r = run(src, h[0], h[1], true); total.add(r.compile + r.millis); if (!r.steps.equals(traced.steps)) System.out.println("  steps differ between runs: " + name); }
                System.out.printf("%-20s %s  %4d steps %6d bytes  normal %d ms, recorded %d ms, %d MB  %s %s%n", name, ok ? "same result" : "DIFFERENT " + plain.result + " / " + traced.result,
                        traced.steps.stream().filter(s -> s.startsWith("{\"line")).count(), traced.steps.stream().mapToInt(String::length).sum(), plain.millis, traced.millis, traced.mb, traced.stopped.equals("null") ? "" : traced.stopped, traced.rest.lines().limit(6).toList());
            }
        }
        Collections.sort(total);
        System.out.printf("results equal: %d of %d%n", same, n);
        if (!total.isEmpty()) System.out.printf("compile + recorded run, %d runs: median %d ms, 95%% %d ms, max %d ms%n", total.size(), total.get(total.size() / 2), total.get((int) Math.ceil(total.size() * .95) - 1), total.getLast());
    }
}
