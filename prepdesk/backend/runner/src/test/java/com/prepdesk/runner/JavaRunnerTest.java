package com.prepdesk.runner;

import static com.prepdesk.runner.Verdict.*;
import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class JavaRunnerTest {
    static final Path JDK = Path.of(System.getProperty("java.home"));
    static final Path PROBLEM = Path.of("../../content/problems/shortest-repeat-gap");
    @TempDir static Path work;
    static JavaRunner runner;
    static List<TestCase> tests;

    @BeforeAll static void start() throws Exception {
        runner = new JavaRunner(work, JDK);
        tests = Files.readAllLines(PROBLEM.resolve("tests.txt")).stream().filter(l -> !l.startsWith("#"))
                .map(l -> l.split(" \\| ")).map(f -> new TestCase(f[0], f[2], f[3], f[1].equals("hidden"))).toList();
    }

    @AfterAll static void stop() throws Exception {
        try (var left = Files.list(work)) {
            assertTrue(left.noneMatch(p -> p.getFileName().toString().startsWith("run-")), "run folders must be removed");
        }
        assertEquals(0, programsIn(work));
        runner.close();
    }

    static long programsIn(Path folder) throws Exception {
        String marker = folder.toRealPath() + "/run-";
        return ProcessHandle.allProcesses().filter(p -> p.info().commandLine().orElse("").contains(marker)).count();
    }

    static RunResult judge(String file, int level) throws Exception {
        return runner.run(new RunRequest(Files.readString(PROBLEM.resolve(file)), "shortestGap", level, tests, Limits.DEFAULT));
    }

    /** Runs one visible test whose expected answer is 0. */
    static RunResult body(String code) {
        return runner.run(new RunRequest("class Solution { int f(int x) throws Throwable { " + code + " } }", "f", 25,
                List.of(new TestCase("g", "1", "0", false)), Limits.DEFAULT));
    }

    @ParameterizedTest @ValueSource(ints = {17, 21, 25})
    void referenceSolutionPassesOnEveryLevel(int level) throws Exception {
        RunResult r = judge("solutions/LastPosition.java", level);
        assertEquals(ACCEPTED, r.verdict(), r.toString());
        assertEquals(30, r.passed());
    }

    @ParameterizedTest @ValueSource(strings = {"KeepsFirstPosition", "OnlyNeighbors"})
    void knownWrongSolutionsFail(String name) throws Exception {
        assertEquals(WRONG_ANSWER, judge("wrong/" + name + ".java", 21).verdict());
    }

    @Test void newerSyntaxIsRefusedOnOlderLevel() {
        String s = "class Solution { int f(Object o) { return switch (o) { case Integer i -> i; default -> 0; }; } }";
        var t = List.of(new TestCase("g", "1", "0", false));
        RunResult r = runner.run(new RunRequest(s, "f", 17, t, Limits.DEFAULT));
        assertEquals(COMPILE_ERROR, r.verdict());
        assertTrue(r.message().startsWith("Solution.java:1:"), r.message());
        assertFalse(r.message().contains(work.toString()));
        assertNotEquals(COMPILE_ERROR, runner.run(new RunRequest(s, "f", 21, t, Limits.DEFAULT)).verdict());
    }

    @ParameterizedTest @CsvSource(delimiter = '|', value = {
            "TIME_LIMIT    | while (true) {}",
            "MEMORY_LIMIT  | var l = new java.util.ArrayList<byte[]>(); while (true) l.add(new byte[1 << 20]);",
            "MEMORY_LIMIT  | var a = java.lang.foreign.Arena.global(); for (int i = 0; i < 3000; i++) { a.allocate(1 << 20).fill((byte) 1); if (i % 20 == 0) Thread.sleep(20); } return 0;",
            "THREAD_LIMIT  | for (int i = 0; i < 1500; i++) Thread.ofPlatform().daemon().start(() -> { try { Thread.sleep(9000); } catch (Exception e) {} }); Thread.sleep(3000); return 0;",
            "OUTPUT_LIMIT  | while (true) System.out.println(1234567890);",
            "OUTPUT_LIMIT  | var o = new java.io.FileOutputStream(java.io.FileDescriptor.out); while (true) o.write(new byte[9999]);",
            "RUNTIME_ERROR | System.exit(0); return 0;",
            "RUNTIME_ERROR | return f(x + 1) + 1;",
            "RUNTIME_ERROR | return new int[0][0].length / 0;",
            "ACCEPTED      | new Thread(() -> { while (true) {} }).start(); return 0;"})
    void badProgramsGetTheRightVerdict(Verdict expected, String code) {
        RunResult r = body(code);
        assertEquals(expected, r.verdict(), r.toString());
        assertTrue(r.runMs() < 5500, "took " + r.runMs());
    }

    @Test void explainsWhereTheErrorHappened() {
        assertEquals("ArithmeticException: / by zero (line 1)", body("return x / 0;").tests().getFirst().message());
    }

    @Test void wrongSignatureIsExplained() {
        RunResult r = runner.run(new RunRequest("class Solution { }", "f", 21, List.of(new TestCase("g", "1", "0", false)), Limits.DEFAULT));
        assertEquals(RUNTIME_ERROR, r.verdict());
        assertEquals("Solution needs a method f with 1 parameter(s)", r.message());
    }

    @ParameterizedTest @ValueSource(strings = {
            "java.nio.file.Files.list(java.nio.file.Path.of(\"HOME\")).count()",
            "java.nio.file.Files.writeString(java.nio.file.Path.of(\"/tmp/prepdesk-probe\"), \"x\")",
            "java.nio.file.Files.writeString(java.nio.file.Path.of(\"Solution.java\"), \"x\")",
            "new java.net.ServerSocket(0)",
            "java.net.InetAddress.getByName(\"example.com\")",
            "new ProcessBuilder(\"/bin/echo\").start()"})
    void sandboxBlocks(String action) {
        String code = action.replace("HOME", System.getProperty("user.home"));
        RunResult r = body("try { " + code + "; return 1; } catch (java.io.IOException e) { return 0; }");
        assertEquals(ACCEPTED, r.verdict(), r.toString());
    }

    @Test void hiddenDataNeverAppearsInTheResult() {
        String leak = "class Solution { int f(int x) { System.out.println(\"saw \" + x); throw new RuntimeException(\"saw \" + x); } }";
        RunResult r = runner.run(new RunRequest(leak, "f", 21, List.of(new TestCase("g", "424242", "515151", true)), Limits.DEFAULT));
        assertEquals(RUNTIME_ERROR, r.verdict());
        assertFalse(r.toString().contains("424242") || r.toString().contains("515151"), r.toString());
    }

    @Test void expectedAnswersNeverEnterTheProgram() {
        String s = "class Solution { String f(int x) throws Exception { var i = new java.io.File(\".\").list(); var in = new String(System.in.readAllBytes()); return String.join(\",\", i) + in; } }";
        RunResult r = runner.run(new RunRequest(s, "f", 25, List.of(new TestCase("g", "1", "515151", false)), Limits.DEFAULT));
        assertEquals(WRONG_ANSWER, r.verdict());
        assertFalse(r.tests().getFirst().actual().contains("515151"));
    }

    @Test void sameSubmissionAlwaysGetsTheSameVerdict() throws Exception {
        try (var pool = Executors.newFixedThreadPool(4)) {
            var all = IntStream.range(0, 100).mapToObj(i -> pool.submit(() ->
                    judge(i % 2 == 0 ? "solutions/LastPosition.java" : "wrong/KeepsFirstPosition.java", 21))).toList();
            for (int i = 0; i < all.size(); i++)
                assertEquals(i % 2 == 0 ? ACCEPTED : WRONG_ANSWER, all.get(i).get().verdict());
        }
    }

    @Test void secondRunnerOnTheSameFolderIsRefused() {
        assertThrows(IllegalStateException.class, () -> new JavaRunner(work, JDK));
    }

    @Test void leftoversOfACrashedRunnerAreStopped(@TempDir Path other) throws Exception {
        Process crashed = new ProcessBuilder(JDK.resolve("bin/java").toString(), "-cp",
                System.getProperty("java.class.path"), CrashingRunner.class.getName(), other.toString()).inheritIO().start();
        try {
            for (int i = 0; programsIn(other) == 0 || !Files.exists(other.resolve("looping")); i++) {
                assertTrue(i < 100, "the endless program did not start");
                Thread.sleep(100);
            }
            Thread.sleep(1500);
        } finally {
            crashed.destroyForcibly().waitFor();
        }
        assertEquals(1, programsIn(other), "the program outlives its runner");
        try (var restarted = new JavaRunner(other, JDK)) {
            assertEquals(0, programsIn(other));
        }
    }

    static class CrashingRunner {
        public static void main(String[] a) throws Exception {
            var r = new JavaRunner(Path.of(a[0]), JDK);
            Files.createFile(Path.of(a[0], "looping"));
            r.run(new RunRequest("class Solution { int f(int x) { while (true) {} } }", "f", 21,
                    List.of(new TestCase("g", "1", "0", false)),
                    new Limits(java.time.Duration.ofSeconds(15), java.time.Duration.ofSeconds(60), 128, 400, 256, 65536)));
        }
    }
}
