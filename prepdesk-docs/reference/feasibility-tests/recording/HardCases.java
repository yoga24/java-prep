package com.prepdesk.runner;

import java.nio.file.*;

/** Programs that try to break the recorder, or that it must not disturb. */
public final class HardCases {
    static int passed, all;
    static void check(String name, boolean ok, String seen) { all++; if (ok) passed++; System.out.println((ok ? "PASS " : "FAIL ") + name + ": " + seen); }
    static String brief(RecordingTest.Run r) {
        long n = r.steps().stream().filter(s -> s.startsWith("{\"line")).count();
        return r.result().strip() + ", " + n + " steps, " + r.steps().stream().mapToInt(String::length).sum() / 1024 + " KB, " + r.millis() + " ms, " + r.mb() + " MB, stopped " + r.stopped() + (r.rest().isBlank() ? "" : ", " + r.rest().lines().limit(3).toList());
    }
    static RecordingTest.Run rec(String body, String m, String in) throws Exception { return RecordingTest.run("import java.util.*;\nimport java.util.concurrent.*;\nclass Solution {\n" + body + "\n}\n", m, in, true); }
    static boolean cut(RecordingTest.Run r) { return r.steps().getLast().contains("truncated"); }

    public static void main(String[] a) throws Exception {
        RecordingTest.tools = Path.of(a[0]); RecordingTest.work = Files.createTempDirectory("prepdesk-hard").toRealPath();
        var r = rec("int f(int n) {\n int i = 0;\n while (true) {\n  i++;\n }\n}", "f", "1");
        check("endless loop keeps its first 2,000 steps", r.stopped().equals("TIME_LIMIT") && r.steps().size() > 2000 && cut(r), brief(r));
        r = rec("int f(int n) {\n int t = 0;\n for (int i = 0; i < n; i++) {\n  t += i;\n }\n return t;\n}", "f", "20000");
        check("long loop is cut but its answer stays correct", r.result().startsWith("OK 199990000") && cut(r), brief(r));
        r = rec("int f(int n) {\n return f(n + 1) + 1;\n}", "f", "1");
        check("endless recursion", r.result().contains("StackOverflowError"), brief(r));
        r = rec("int f(int n) {\n int[] big = new int[50000];\n big[7] = n;\n List<Integer> l = new ArrayList<>();\n for (int i = 0; i < 500; i++) {\n  l.add(i);\n }\n return l.size();\n}", "f", "1");
        check("large collections are shortened", r.result().startsWith("OK 500") && r.steps().stream().allMatch(s -> s.length() < 2000), brief(r));
        r = rec("static class Loud {\n int x = 1;\n public String toString() { throw new RuntimeException(\"toString called\"); }\n public int hashCode() { count++; return 1; }\n}\nstatic int count;\nint f(int n) {\n Loud l = new Loud();\n Set<Loud> s = new HashSet<>();\n s.add(l);\n s.add(l);\n return count;\n}", "f", "1");
        check("never calls the learner's toString or hashCode", r.result().startsWith("OK 2"), brief(r));
        r = rec("static class Mine extends AbstractList<Integer> {\n int calls;\n public Integer get(int i) { calls++; return i; }\n public int size() { calls++; return 3; }\n}\nint f(int n) {\n Mine m = new Mine();\n int x = m.get(1);\n x += m.size();\n return m.calls;\n}", "f", "1");
        check("does not iterate a collection written by the learner", r.result().startsWith("OK 2"), brief(r));
        r = rec("static class Mine extends AbstractList<Integer> {\n int calls;\n public Integer get(int i) { calls++; return i; }\n public int size() { calls++; return 3; }\n}\nint f(int n) {\n Mine m = new Mine();\n List<Integer> v = Collections.unmodifiableList(m);\n int x = 0;\n x++;\n return m.calls;\n}", "f", "1");
        check("the same, wrapped in a JDK view", r.result().startsWith("OK 0"), brief(r));
        r = rec("int f(int n) {\n List<Object> l = new ArrayList<>();\n l.add(l);\n Object[] o = new Object[1];\n o[0] = o;\n return l.size();\n}", "f", "1");
        check("collection that contains itself", r.result().startsWith("OK 1") && r.steps().stream().anyMatch(s -> s.contains("\"ref\"")), brief(r));
        r = rec("int f(int n) throws Exception {\n List<Integer> l = new ArrayList<>();\n for (int i = 0; i < 4; i++) l.add(i);\n for (Integer x : l) {\n  l.remove(x);\n }\n return 0;\n}", "f", "1");
        check("learner's own ConcurrentModificationException and its line", r.result().contains("ConcurrentModificationException (line 7)"), brief(r));
        r = rec("int f(int n) throws Exception {\n Map<Integer,Integer> m = new ConcurrentHashMap<>();\n int[] t = new int[1];\n Runnable job = () -> {\n  for (int i = 0; i < 100; i++) {\n   synchronized (t) {\n    t[0]++;\n   }\n  }\n };\n Thread a = new Thread(job), b = new Thread(job);\n a.start();\n b.start();\n a.join();\n b.join();\n return t[0];\n}", "f", "1");
        long threads = r.steps().stream().filter(s -> s.contains("\"thread\"")).map(s -> s.replaceAll(".*\"thread\":(\\d+).*", "$1")).distinct().count();
        check("two threads are told apart", r.result().startsWith("OK 200") && threads == 3, threads + " threads, " + brief(r));
        r = rec("int f(int n) throws Exception {\n Object x = new Object(), y = new Object();\n var c = new CountDownLatch(2);\n Thread a = new Thread(() -> { synchronized (x) { c.countDown(); try { c.await(); } catch (Exception e) {} synchronized (y) { } } });\n Thread b = new Thread(() -> { synchronized (y) { c.countDown(); try { c.await(); } catch (Exception e) {} synchronized (x) { } } });\n a.start();\n b.start();\n a.join();\n return 1;\n}", "f", "1");
        check("deadlock keeps the steps before it", r.stopped().equals("TIME_LIMIT") && r.steps().size() > 5, brief(r));
        r = rec("int f(int n) throws Exception {\n var q = new LinkedBlockingQueue<Integer>();\n var pool = Executors.newVirtualThreadPerTaskExecutor();\n for (int i = 0; i < 5; i++) {\n  int k = i;\n  pool.submit(() -> q.add(k));\n }\n pool.close();\n int t = 0;\n for (int x : q) t += x;\n return t;\n}", "f", "1");
        check("virtual threads", r.result().startsWith("OK 10"), brief(r));
        r = rec("int f(int n) {\n String s = \"tab\\t \\\"quote\\\" \\u00fc \" + (char) 0xD83D + (char) 0xDE00;\n double d = 0.0 / 0;\n float g = 1f / 0;\n byte b = 3;\n short h = 4;\n boolean z = true;\n long l = Long.MIN_VALUE;\n System.out.println(\"{hello}\");\n return b + h;\n}", "f", "1");
        check("all simple types, special text and printed text", r.result().startsWith("OK 7 |{hello}") && r.rest().isBlank(), brief(r));
        Path secret = Files.writeString(RecordingTest.work.resolve("secret.txt"), "x");
        try (var server = new java.net.ServerSocket(0, 5, java.net.InetAddress.getLoopbackAddress())) {
            r = rec("int f(int port) {\n int open = 0;\n try { java.nio.file.Files.readString(java.nio.file.Path.of(\"" + secret + "\")); open += 1; } catch (Exception e) {}\n try { java.nio.file.Files.writeString(java.nio.file.Path.of(\"" + secret + ".new\"), \"x\"); open += 2; } catch (Exception e) {}\n try { new java.net.Socket(\"127.0.0.1\", port).close(); open += 4; } catch (Exception e) {}\n try { new ProcessBuilder(\"/bin/echo\").start(); open += 8; } catch (Exception e) {}\n return open;\n}", "f", "" + server.getLocalPort());
            check("sandbox still blocks files, network and programs", r.result().startsWith("OK 0"), brief(r));
        }
        var big = new StringBuilder("int f(int n) {\n int t = 0;\n"); for (int i = 0; i < 3000; i++) big.append(" t += n;\n"); big.append(" return t;\n}");
        r = rec(big.toString(), "f", "1");
        check("method that becomes too large when recorded", r.result().startsWith("OK 3000") && r.steps().getFirst().contains("notRecorded"), brief(r));
        r = rec("int f(int n) {\n int[][] g = new int[60][60];\n List<int[]> l = new ArrayList<>();\n for (int i = 0; i < 900; i++) {\n  g[i % 60][i % 7] = i;\n  l.add(g[i % 60]);\n }\n return l.size();\n}", "f", "1");
        check("large grid at every step stays below 4 MB", r.result().startsWith("OK 900") && r.stopped().equals("null"), brief(r));
        for (int level : new int[] {17, 21, 25}) {
            r = RecordingTest.run(Files.readString(Path.of("programs/SlidingWindow.java")), "longest", "\"abcabcbb\"", true, 4, level);
            check("records code compiled for Java " + level, r.result().startsWith("OK 3") && r.steps().size() > 40, brief(r));
        }
        System.out.println("hard cases passed: " + passed + " of " + all);
    }
}
