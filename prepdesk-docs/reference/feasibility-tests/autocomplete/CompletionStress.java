package com.prepdesk.runner;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeoutException;

/** Large and hostile sources, long use, and a restart after a request that takes too long. */
public final class CompletionStress {
    public static void main(String[] a) throws Exception {
        Path c = Path.of(a[0]);
        try (var s = new CompletionTest.Service(c)) {
            var big = new StringBuilder(); for (int i = 0; i < 330; i++) big.append("int v" + i + " = list.stream().filter(x -> x.length() > " + i + ").toList().size();\nif (v" + i + " > 3) {\n}\n");
            for (int i = 0; i < 20; i++) s.ask(21, CompletionTest.text("s.§"), 20);
            var t = new ArrayList<Double>(); for (int i = 0; i < 40; i++) { long x = System.nanoTime(); String r = s.ask(21, CompletionTest.text(big + "list.si§"), 20); if (!r.contains("size|")) System.out.println("wrong"); if (i >= 5) t.add((System.nanoTime() - x) / 1e6); }
            System.out.println("file of 1,000 lines: " + CompletionTest.times(t));
            t.clear(); int[] mb = new int[4];
            for (int i = 0; i < 4000; i++) { long x = System.nanoTime(); s.ask(new int[] {17, 21, 25}[i % 3], CompletionTest.text("list.stream().map(x -> x.§).toList();"), 20); t.add((System.nanoTime() - x) / 1e6); if (i % 1000 == 999) mb[i / 1000] = s.mb(); }
            System.out.println("4,000 requests, versions mixed: " + CompletionTest.times(t) + ". Memory after each 1,000: " + Arrays.toString(mb) + " MB");
        }
        var bad = new LinkedHashMap<String, String>();
        bad.put("20,000 open brackets", "int x = " + "(".repeat(20000) + "s.§");
        bad.put("text of 2 MB", "String t = \"" + "x".repeat(2_000_000) + "\";\ns.§");
        String nest = "1"; for (int i = 0; i < 12; i++) nest = "pick(() -> " + nest + ")"; bad.put("12 nested lambdas with overloads", "FULLimport java.util.function.*;\nclass Solution {\n static <T> T pick(Supplier<T> s) { return null; }\n static <T> T pick(java.util.concurrent.Callable<T> s) { return null; }\n void f(String s) {\n  Object o = " + nest + ";\n  s.§\n }\n}");
        bad.put("self-referring generic types", "FULLclass Solution {\n interface N<T> {}\n static class C<X> implements N<N<? super C<C<X>>>> {}\n N<? super C<Byte>> f(C<Byte> c) {\n  String s = \"\";\n  s.§\n  return c;\n }\n}");
        bad.put("null character and broken text", "String \u0000 \uD83D = ;\ns.§");
        for (var e : bad.entrySet()) try (var s = new CompletionTest.Service(c)) {
            s.ask(21, CompletionTest.text("s.§"), 20); long x = System.nanoTime(); String r;
            try { r = s.ask(21, CompletionTest.text(e.getValue()), 2); } catch (TimeoutException y) { r = "stopped after 2 s"; }
            long ms = (System.nanoTime() - x) / 1_000_000; String after = "restart needed";
            try { if (s.ask(21, CompletionTest.text("s.§"), 2).contains("length")) after = "service still works"; } catch (Exception y) {}
            System.out.println(e.getKey() + ": " + ms + " ms, " + (r == null ? "service ended" : r.contains("length|") ? "correct" : r.substring(0, Math.min(80, r.length()))) + ", " + after);
        }
        var t = new ArrayList<Double>();
        for (int i = 0; i < 10; i++) { long x = System.nanoTime(); try (var s = new CompletionTest.Service(c)) { s.ask(21, CompletionTest.text("s.§"), 20); } t.add((System.nanoTime() - x) / 1e6); }
        System.out.println("start and first answer: " + CompletionTest.times(t));
    }
}
