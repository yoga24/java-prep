package com.prepdesk.runner;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Asks the completion service, which runs inside the real sandbox, at every position of cases.txt. */
public final class CompletionTest {
    static final String BEFORE = "import java.util.*;\nimport java.util.stream.*;\n\nclass Solution {\n    record Point(int x, int y) {}\n    record Box(Object value) {}\n    enum Color { RED, GREEN }\n    static class Other {\n        private int secret;\n        String label;\n        void open() {}\n    }\n"
            + "    private List<String> names;\n    private int count2;\n    int helper(int v) {\n        return v;\n    }\n    static <T> T first(List<T> all) {\n        return all.get(0);\n    }\n    void m(String s, List<String> list, Map<String, Integer> map, int[] a) {\n        ";
    static final class Service implements AutoCloseable {
        final Process p; final BufferedReader in; final PrintStream out; final ExecutorService one = Executors.newSingleThreadExecutor(Thread.ofPlatform().daemon().factory());
        Service(Path classes) throws IOException {
            p = new MacSandbox(Path.of(System.getProperty("java.home")).toRealPath()).start("java", classes.toRealPath(), false,
                    List.of("-Xmx256m", "-XX:MaxMetaspaceSize=128m", "-XX:+ExitOnOutOfMemoryError", "-XX:-UsePerfData", "-cp", classes.toRealPath().toString(), "Completer"));
            in = p.inputReader(StandardCharsets.UTF_8); out = new PrintStream(p.getOutputStream(), true);
        }
        String ask(int release, String text, int seconds) throws Exception {
            int at = text.indexOf('§');
            String t = Base64.getEncoder().encodeToString((text.substring(0, at) + text.substring(at + 1)).getBytes(StandardCharsets.UTF_8));
            return one.submit(() -> { out.println(release + " " + at + " " + t); return in.readLine(); }).get(seconds, TimeUnit.SECONDS);
        }
        String askAt(int release, String text, int cursor, int millis) throws Exception {
            String t = Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
            return one.submit(() -> { out.println(release + " " + cursor + " " + t); return in.readLine(); }).get(millis, TimeUnit.MILLISECONDS);
        }
        int mb() throws Exception { return Integer.parseInt(new String(new ProcessBuilder("/bin/ps", "-o", "rss=", "-p", "" + p.pid()).start().getInputStream().readAllBytes()).strip()) / 1024; }
        public void close() { p.destroyForcibly(); one.shutdownNow(); }
    }
    static String text(String code) { code = code.replace("\\n", "\n"); return code.startsWith("FULL") ? code.substring(4) : BEFORE + code.replace("\n", "\n        ") + "\n    }\n}\n"; }
    static String times(List<Double> l) { Collections.sort(l); return String.format("median %.0f ms, 95%% %.0f ms, max %.0f ms", l.get(l.size() / 2), l.get((int) Math.ceil(l.size() * .95) - 1), l.getLast()); }

    public static void main(String[] a) throws Exception {
        var cases = Files.readAllLines(Path.of(a[2])).stream().filter(l -> !l.startsWith("#") && !l.isBlank()).map(l -> l.split(";", 4)).toList();
        int release = Integer.parseInt(a[1]); var times = new ArrayList<Double>(); int ok = 0, n = 0, top = 0, expected = 0;
        try (var s = new Service(Path.of(a[0]))) {
            long t0 = System.nanoTime(); s.ask(release, text("s.§"), 20); double first = (System.nanoTime() - t0) / 1e6;
            for (int i = 0; i < 15; i++) s.ask(release, text("list.stream().map(x -> x.§)"), 20);
            for (int round = 0; round < 4; round++) for (String[] c : cases) {
                long t = System.nanoTime(); String r = s.ask(release, text(c[3]), 20); times.add((System.nanoTime() - t) / 1e6);
                if (round > 0) continue;
                List<String> names = new ArrayList<>(); if (r.startsWith("OK\t")) for (String x : r.substring(3).split("\t")) names.add(x.split("\\|")[0]);
                boolean newer = Integer.parseInt(c[1]) > release; var wrong = new ArrayList<String>(); n++;
                for (String e : c[2].split(",")) {
                    boolean want = e.startsWith("+") && !newer;    // an older version must not offer newer members
                    if (names.contains(e.substring(1)) != want && !(newer && c[0].startsWith("pattern"))) wrong.add((want ? "missing " : "unwanted ") + e.substring(1));
                    if (want && c[3].matches("(?s).*\\w\\w§.*")) { expected++; if (names.stream().distinct().limit(8).toList().contains(e.substring(1))) top++; }
                }
                if (wrong.isEmpty() && !r.startsWith("ERROR")) ok++; else System.out.println("  Java " + release + " " + c[0] + ": " + wrong + " " + (names.size() > 6 ? names.subList(0, 6) : names) + (r.startsWith("ERROR") ? r : ""));
            }
            System.out.printf("Java %d: %d of %d positions correct. After 2 letters, %d of %d expected names are in the first 8. First request %.0f ms, then %d requests: %s. Memory %d MB%n", release, ok, n, top, expected, first, times.size(), times(times), s.mb());
        }
    }
}
