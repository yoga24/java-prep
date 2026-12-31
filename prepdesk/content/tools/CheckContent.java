import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import java.util.stream.*;
import javax.tools.*;

/** Checks structure, compiles every Java block and runs every program. Usage: java tools/CheckContent.java [topic folder ...] */
public class CheckContent {
    static final List<String> SECTIONS = List.of("In simple words", "In detail", "Internal working", "Real-world examples", "Code walkthrough",
            "Advantages and disadvantages", "Comparison", "Common mistakes", "Best practices", "Production scenarios", "Quick revision");
    static final String IMPORTS = Stream.of("java.util", "java.util.function", "java.util.stream", "java.util.concurrent", "java.util.concurrent.atomic", "java.util.concurrent.locks",
            "java.time", "java.math", "java.io", "java.nio.file", "java.nio.charset", "java.lang.reflect", "java.lang.ref", "java.lang.annotation", "java.net", "java.text").map(p -> "import " + p + ".*;").collect(Collectors.joining("\n")) + "\n";
    static final JavaCompiler JAVAC = ToolProvider.getSystemJavaCompiler();
    static final List<String> problems = Collections.synchronizedList(new ArrayList<>());
    static final Map<String, Integer> counts = new ConcurrentSkipListMap<>();
    static final Map<String, String> titles = new ConcurrentHashMap<>();
    record Job(String where, String code, String expected) {}

    static void bad(String where, String what) { problems.add(where + ": " + what); }
    static void count(String k) { counts.merge(k, 1, Integer::sum); }

    public static void main(String[] a) throws Exception {
        Path root = Path.of("java");
        List<Path> topics;
        if (a.length > 0) topics = Arrays.stream(a).map(Path::of).toList();
        else try (var s = Files.list(root)) { topics = s.filter(Files::isDirectory).sorted().toList(); }
        try (var pool = Executors.newFixedThreadPool(Math.max(2, Runtime.getRuntime().availableProcessors() - 3))) {
            for (Path t : topics) pool.submit(() -> { try { topic(t); } catch (Throwable e) { bad(t.toString(), "cannot be read: " + e); } });
        }
        problems.stream().sorted().forEach(System.out::println);
        System.out.println(topics.size() + " topics " + counts + ", " + problems.size() + " problems");
        System.exit(problems.isEmpty() ? 0 : 1);
    }

    static void topic(Path dir) throws Exception {
        String name = dir.getFileName().toString();
        String t = Files.readString(dir.resolve("topic.md"));
        Matcher h = Pattern.compile("^---\\n(.*?)\\n---\\n", Pattern.DOTALL).matcher(t);
        if (!h.find()) bad(name, "header missing"); else for (String k : List.of("title", "day", "minutes", "summary")) if (!h.group(1).matches("(?s)(.*\\n)?" + k + ": \\S.*")) bad(name, "header needs " + k);
        var found = new LinkedHashMap<String, String>();
        for (String s : split(t, "## ")) found.put(s.lines().findFirst().orElse("").strip(), s);
        if (!List.copyOf(found.keySet()).equals(SECTIONS)) bad(name, "sections are " + found.keySet());
        found.forEach((k, v) -> { if (v.length() < 250) bad(name, "section too short: " + k); });
        if (!found.getOrDefault("Comparison", "").contains("|---")) bad(name, "Comparison needs a table");
        if (!found.getOrDefault("Code walkthrough", "").contains("```java run")) bad(name, "Code walkthrough needs a program");
        if (!t.contains("```diagram")) bad(name, "needs a diagram");
        code(name + "/topic", t);
        questions(name, Files.readString(dir.resolve("questions.md")));
        quiz(name, Files.readString(dir.resolve("quiz.json")));
    }

    /** Splits at lines that start with the mark, but not inside code blocks. */
    static List<String> split(String text, String mark) {
        var out = new ArrayList<String>(); StringBuilder now = null; boolean code = false;
        for (String l : text.split("\n", -1)) {
            if (l.startsWith("```")) code = !code;
            if (!code && l.startsWith(mark)) { if (now != null) out.add(now.toString()); now = new StringBuilder(); l = l.substring(mark.length()); }
            if (now != null) now.append(l).append('\n');
        }
        if (now != null) out.add(now.toString());
        return out;
    }

    static void questions(String name, String text) {
        var ids = new HashSet<String>(); var n = new HashMap<String, Integer>(); var all = split(text, "## ");
        for (String q : all) {
            String title = q.lines().findFirst().orElse("").strip(), id = field(q, "id"), level = field(q, "level"), type = field(q, "type"), at = name + "/" + id;
            count("questions"); n.merge(level, 1, Integer::sum); n.merge(type, 1, Integer::sum);
            if (!id.matches("[a-z0-9-]+") || !ids.add(id)) bad(name, "bad or repeated id '" + id + "': " + title);
            String other = titles.putIfAbsent(title.toLowerCase(), at); if (other != null) bad(at, "same question as " + other);
            if (!Set.of("basic", "intermediate", "advanced").contains(level)) bad(at, "level " + level);
            if (!Set.of("concept", "tricky", "scenario", "output", "coding").contains(type)) bad(at, "type " + type);
            var parts = new LinkedHashMap<String, String>();
            for (String p : split(q, "### ")) parts.put(p.lines().findFirst().orElse("").strip(), p.substring(p.indexOf('\n') + 1).strip());
            var need = new ArrayList<>(List.of("Short answer", "Explanation", "Remember", "Common wrong answers", "Follow-ups"));
            if (type.equals("coding")) need.add("Solution");
            for (String p : need) if (parts.getOrDefault(p, "").length() < 40) bad(at, "missing or too short: " + p);
            for (String p : parts.keySet()) if (!need.contains(p) && !p.equals("Example")) bad(at, "unknown part " + p);
            for (String p : List.of("Remember", "Common wrong answers", "Follow-ups")) if (parts.containsKey(p) && !parts.get(p).startsWith("- ")) bad(at, p + " must be a list");
            if (parts.getOrDefault("Follow-ups", "").lines().filter(l -> l.startsWith("- ")).anyMatch(l -> !l.matches("- \\*\\*.+\\?\\*\\* .{10,}"))) bad(at, "Follow-ups need the form **Question?** Answer");
            String body = q.substring(q.indexOf('\n') + 1); int cut = body.indexOf("### "); body = cut < 0 ? body : body.substring(0, cut);
            if (type.equals("output") && !body.contains("```java")) bad(at, "output question without code");
            if (type.equals("output") && body.contains("```text")) bad(at, "the output must be in the short answer, not in the question");
            if (type.equals("coding") && body.length() < 200) bad(at, "coding question needs a description and examples");
            code(at, q);
        }
        int[] min = {3, 5, 4, 2, 2, 3, 2}; String[] what = {"basic", "intermediate", "advanced", "tricky", "scenario", "output", "coding"};
        for (int i = 0; i < 7; i++) if (n.getOrDefault(what[i], 0) < min[i]) bad(name, "needs " + min[i] + " " + what[i] + " questions, has " + n.getOrDefault(what[i], 0));
        if (all.size() < 16) bad(name, "needs 16 questions, has " + all.size());
    }
    static String field(String q, String k) { Matcher m = Pattern.compile("^" + k + ": (.*)$", Pattern.MULTILINE).matcher(q); return m.find() ? m.group(1).strip() : ""; }

    static void code(String where, String text) {
        Matcher m = Pattern.compile("^```(\\w+)?([^\\n]*)\\n(.*?)^```", Pattern.MULTILINE | Pattern.DOTALL).matcher(text);
        String lang = null, how = "", src = null; int n = 0; boolean waiting = false;
        while (m.find()) {
            String l = m.group(1), h = m.group(2).strip(), body = m.group(3);
            if (waiting) { waiting = false; run(where + " #" + n, src, "text".equals(l) ? body : null); if ("text".equals(l)) continue; }
            if ("diagram".equals(l)) { count("diagrams"); if (!h.matches("(flow|cells|tree|layers) .+")) bad(where, "diagram needs a kind and a caption: " + h); continue; }
            if (l == null) { bad(where, "code block without a language"); continue; }
            if (!l.equals("java")) continue;
            n++; count("java blocks"); src = body; String at = where + " #" + n;
            for (String x : body.split("\n")) if (x.length() > 110) { bad(at, "line longer than 110 characters"); break; }
            switch (h) {
                case "run" -> waiting = true;
                case "run varies" -> { count("programs run"); execute(at, src); }
                case "" -> { String e = anyWay(src); if (e != null) bad(at, "does not compile: " + e); }
                case "error" -> { if (anyWay(src) == null) bad(at, "compiles, but should not"); }
                case "fragment" -> count("unchecked fragments");
                default -> bad(at, "unknown kind " + h);
            }
        }
        if (waiting) run(where + " #" + n, src, null);
    }

    static void run(String at, String src, String expected) {
        count("programs run");
        if (expected == null) { bad(at, "program without a following text block"); return; }
        String got = execute(at, src);
        if (got != null && !clean(got).equals(clean(expected))) bad(at, "prints:\n" + got.strip().indent(4) + "  but the text says:\n" + expected.strip().indent(4));
    }
    static String clean(String s) { return s.lines().map(String::stripTrailing).collect(Collectors.joining("\n")).strip(); }

    static String anyWay(String src) {
        var imports = new StringBuilder(IMPORTS); var rest = new StringBuilder();
        for (String l : src.split("\n")) (l.startsWith("import ") ? imports : rest).append(l).append('\n');
        String first = null;
        for (String s : List.of(imports + rest.toString(), imports + "class Wrap {\n" + rest + "\n}", imports + "class Wrap {\n void run() throws Throwable {\n" + rest + "\n}}")) {
            String e = compile(s, null); if (e == null) return null;
            if (first == null || !e.contains("expected") && !e.contains("main")) first = e;
        }
        return first;
    }

    static String compile(String src, Path out) {
        Matcher m = Pattern.compile("^public\\s+(?:(?:final|abstract|sealed|non-sealed)\\s+)*(?:class|interface|record|enum)\\s+(\\w+)", Pattern.MULTILINE).matcher(src);
        String file = m.find() ? m.group(1) : "Main"; var errors = new DiagnosticCollector<JavaFileObject>(); Path tmp = null;
        try {
            Path to = out != null ? out : (tmp = Files.createTempDirectory("content"));
            var unit = new SimpleJavaFileObject(java.net.URI.create("string:///" + file + ".java"), JavaFileObject.Kind.SOURCE) { public CharSequence getCharContent(boolean i) { return src; } };
            boolean ok = JAVAC.getTask(new StringWriter(), null, errors, List.of("-d", to.toString(), "-proc:none", "-Xlint:none"), null, List.of(unit)).call();
            return ok ? null : errors.getDiagnostics().stream().filter(d -> d.getKind() == Diagnostic.Kind.ERROR).findFirst().map(d -> d.getMessage(Locale.ENGLISH).replace('\n', ' ')).orElse("failed");
        } catch (IOException e) { throw new UncheckedIOException(e); } finally { if (tmp != null) delete(tmp); }
    }

    static String execute(String at, String src) {
        Path dir = null;
        try {
            dir = Files.createTempDirectory("content"); String e = compile(src, dir);
            if (e != null) { bad(at, "does not compile: " + e); return null; }
            Path err = dir.resolve("err.txt"), out = dir.resolve("out.txt");
            Process p = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-XX:TieredStopAtLevel=1", "-Xmx256m", "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-cp", dir.toString(), "Main")
                    .directory(dir.toFile()).redirectError(err.toFile()).redirectOutput(out.toFile()).start();
            if (!p.waitFor(15, TimeUnit.SECONDS)) { p.destroyForcibly().waitFor(); bad(at, "still running after 15 seconds"); return null; }
            String first = Files.readString(err).lines().filter(l -> !l.startsWith("WARNING")).findFirst().orElse("");
            return Files.readString(out) + (p.exitValue() != 0 ? first + "\n" : "");
        } catch (IOException | InterruptedException e) { bad(at, "could not run: " + e); return null; } finally { if (dir != null) delete(dir); }
    }
    static void delete(Path d) { try (var s = Files.walk(d)) { for (Path p : s.sorted(Comparator.reverseOrder()).toList()) Files.delete(p); } catch (IOException e) {} }

    static void quiz(String name, String json) {
        Object o = new Json(json).read(); if (!(o instanceof List<?> l)) { bad(name, "quiz.json must be a list"); return; }
        if (l.size() < 8) bad(name, "quiz needs 8 entries, has " + l.size());
        int i = 0; var used = new int[4];
        for (Object x : l) {
            String at = name + "/quiz " + ++i; count("quiz questions");
            if (!(x instanceof Map<?, ?> q) || !(q.get("options") instanceof List<?> op) || !(q.get("answer") instanceof Double d) || !(q.get("q") instanceof String) || !(q.get("why") instanceof String why)) { bad(at, "incomplete"); continue; }
            int ans = d.intValue();
            if (op.size() != 4 || new HashSet<>(op).size() != 4 || ans < 0 || ans > 3) { bad(at, "needs 4 different options and an answer from 0 to 3"); continue; }
            used[ans]++; if (why.length() < 40) bad(at, "why is too short");
            if (q.get("code") instanceof String c) {
                if (Boolean.TRUE.equals(q.get("run"))) { count("programs run"); String got = execute(at, c); if (got != null && !clean(got).equals(clean(((String) op.get(ans)).replace("`", "")))) bad(at, "prints '" + clean(got) + "', but the answer is '" + op.get(ans) + "'"); }
                else { String e = anyWay(c); if (e != null && !((String) q.get("q")).contains("compil") && !why.contains("compil")) bad(at, "does not compile: " + e); }
            }
        }
        if (Arrays.stream(used).filter(u -> u > 0).count() < 3) bad(name, "correct answers are always at the same place");
    }

    static final class Json {
        final String s; int i; Json(String s) { this.s = s; }
        void skip() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        Object read() {
            skip(); char c = s.charAt(i);
            if (c == '[') { var l = new ArrayList<Object>(); i++; for (skip(); s.charAt(i) != ']'; skip()) { l.add(read()); skip(); if (s.charAt(i) == ',') i++; } i++; return l; }
            if (c == '{') { var m = new LinkedHashMap<String, Object>(); i++; for (skip(); s.charAt(i) != '}'; skip()) { String k = (String) read(); skip(); i++; m.put(k, read()); skip(); if (s.charAt(i) == ',') i++; } i++; return m; }
            if (c == '"') { var b = new StringBuilder(); i++; while (s.charAt(i) != '"') { char x = s.charAt(i++); if (x == '\\') { x = s.charAt(i++); switch (x) { case 'n' -> b.append('\n'); case 't' -> b.append('\t'); case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; } default -> b.append(x); } } else b.append(x); } i++; return b.toString(); }
            int j = i; while (i < s.length() && ",]} \n\r\t".indexOf(s.charAt(i)) < 0) i++; String w = s.substring(j, i);
            return w.equals("true") ? Boolean.TRUE : w.equals("false") ? Boolean.FALSE : w.equals("null") ? null : (Object) Double.valueOf(w);
        }
    }
}
