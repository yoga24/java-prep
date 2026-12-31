import com.sun.source.tree.*;
import com.sun.source.util.*;
import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.tools.*;

/** Suggests names at a position by asking the JDK's own compiler. It analyzes and never runs the code. */
public final class Completer {
    record Item(String name, String shown, String type, int rank) {}
    static final String ID = "zzCursorzz";
    static final List<String> PACKAGES = List.of("java.lang", "java.util", "java.util.function", "java.util.stream", "java.util.concurrent",
            "java.util.concurrent.atomic", "java.util.concurrent.locks", "java.time", "java.math", "java.io", "java.nio.file");
    static final List<String> WORDS = List.of("boolean", "break", "case", "catch", "char", "continue", "default", "double", "else", "enum", "false", "final", "finally", "for",
            "if", "instanceof", "int", "interface", "long", "new", "null", "private", "public", "record", "return", "static", "super", "switch", "synchronized", "this", "throw", "true", "try", "var", "void", "while", "yield");
    static final JavaCompiler JAVAC = ToolProvider.getSystemJavaCompiler();
    static final Map<Integer, Map<String, String>> TYPES = new HashMap<>();
    static final Map<Integer, StandardJavaFileManager> FILES = new HashMap<>();

    static List<Item> complete(String source, int cursor, int release) throws IOException {
        int start = cursor;
        while (start > 0 && Character.isJavaIdentifierPart(source.charAt(start - 1))) start--;
        int end = cursor;
        while (end < source.length() && Character.isJavaIdentifierPart(source.charAt(end))) end++;
        String prefix = source.substring(start, cursor);
        int open = scan(source, start);
        if (open < 0) return List.of();
        String text = source.substring(0, start) + ID + ending(source, end, open) + source.substring(end);

        var unit = new SimpleJavaFileObject(URI.create("string:///Solution.java"), JavaFileObject.Kind.SOURCE) {
            @Override public CharSequence getCharContent(boolean ignore) { return text; }
        };
        var files = FILES.computeIfAbsent(release, r -> JAVAC.getStandardFileManager(null, null, StandardCharsets.UTF_8));
        // The last option asks the compiler to go on after a syntax error. It is not documented by the JDK.
        var task = (JavacTask) JAVAC.getTask(Writer.nullWriter(), files, d -> {}, List.of("--release", "" + release, "-proc:none", "-XDshould-stop.ifError=FLOW"), null, List.of(unit));
        CompilationUnitTree tree = task.parse().iterator().next();
        task.analyze();
        var trees = Trees.instance(task);
        TreePath[] found = new TreePath[1];
        new TreePathScanner<Void, Void>() {
            void hit(Name n) { if (n.contentEquals(ID)) found[0] = getCurrentPath(); }
            @Override public Void visitIdentifier(IdentifierTree t, Void v) { hit(t.getName()); return super.visitIdentifier(t, v); }
            @Override public Void visitMemberSelect(MemberSelectTree t, Void v) { hit(t.getIdentifier()); return super.visitMemberSelect(t, v); }
            // An unfinished statement such as "s.trim;" is kept inside an error node, which is not searched by default.
            @Override public Void visitErroneous(ErroneousTree t, Void v) { return scan(t.getErrorTrees(), v); }
            @Override public Void visitMemberReference(MemberReferenceTree t, Void v) { hit(t.getName()); return super.visitMemberReference(t, v); }
        }.scan(tree, null);
        if (found[0] == null) return List.of();
        var items = new LinkedHashMap<String, Item>();
        Tree at = found[0].getLeaf();
        ExpressionTree before = at instanceof MemberSelectTree m ? m.getExpression() : at instanceof MemberReferenceTree r ? r.getQualifierExpression() : null;
        Scope scope = trees.getScope(found[0]);
        if (before != null) members(task, trees, new TreePath(found[0], before), scope, at instanceof MemberReferenceTree, prefix, items);
        else names(task, trees, found[0], scope, prefix, release, items);
        return items.values().stream().sorted(Comparator.comparingInt((Item i) -> i.name.startsWith(prefix) ? 0 : 1).thenComparingInt(Item::rank).thenComparing(Item::name)).toList();
    }

    /** @return number of open round brackets since the last ; { or }, or -1 inside a comment or text */
    static int scan(String s, int end) {
        int open = 0;
        for (int i = 0; i < end; i++) {
            char c = s.charAt(i);
            if (s.startsWith("//", i)) { int n = s.indexOf('\n', i); if (n < 0 || n >= end) return -1; i = n; }
            else if (s.startsWith("/*", i)) { int n = s.indexOf("*/", i + 2); if (n < 0 || n >= end) return -1; i = n + 1; }
            else if (s.startsWith("\"\"\"", i)) { int n = s.indexOf("\"\"\"", i + 3); if (n < 0 || n >= end) return -1; i = n + 2; }
            else if (c == '"' || c == '\'') { int n = i + 1; while (n < s.length() && s.charAt(n) != c && s.charAt(n) != '\n') n += s.charAt(n) == '\\' ? 2 : 1; if (n >= end) return -1; i = n; }
            else if (c == '(') open++; else if (c == ')') open--; else if (c == ';' || c == '{' || c == '}') open = 0;
        }
        return Math.max(open, 0);
    }

    /** Finishes the statement if the rest of the line is empty. Otherwise the next line would be read as part of it. */
    static String ending(String s, int end, int open) {
        int n = end;
        while (n < s.length() && (s.charAt(n) == ' ' || s.charAt(n) == '\t')) n++;
        if (n < s.length() && s.charAt(n) != '\n') return "";
        while (n < s.length() && Character.isWhitespace(s.charAt(n))) n++;
        return n < s.length() && ".),?:&|+-*".indexOf(s.charAt(n)) >= 0 ? "" : ")".repeat(open) + ";";
    }

    static void members(JavacTask task, Trees trees, TreePath path, Scope scope, boolean reference, String prefix, Map<String, Item> items) {
        Element e = trees.getElement(path);
        if (e instanceof PackageElement p) { for (Element x : p.getEnclosedElements()) if (x.getModifiers().contains(Modifier.PUBLIC)) add(items, prefix, x.getSimpleName().toString(), x.getSimpleName().toString(), "", 0); return; }
        TypeMirror type = trees.getTypeMirror(path);
        boolean isType = e != null && (e.getKind().isClass() || e.getKind().isInterface());
        if (type == null) return;
        if (type.getKind() == TypeKind.ARRAY) { add(items, prefix, "length", "length", "int", 0); return; }
        while (type instanceof TypeVariable v) type = v.getUpperBound();
        if (type instanceof IntersectionType i) type = i.getBounds().get(0);
        if (!(type instanceof DeclaredType d) || type.getKind() == TypeKind.ERROR) return;
        for (Element x : task.getElements().getAllMembers((TypeElement) d.asElement())) {
            boolean fixed = x.getModifiers().contains(Modifier.STATIC);
            if (x.getKind() == ElementKind.CONSTRUCTOR || isType && !fixed && !reference || !isType && fixed || !trees.isAccessible(scope, x, d)) continue;
            add(items, prefix, x, d, task, x.getEnclosingElement().toString().equals("java.lang.Object") ? 5 : x.getEnclosingElement().equals(d.asElement()) ? 0 : 1);
        }
    }

    static void names(JavacTask task, Trees trees, TreePath path, Scope scope, String prefix, int release, Map<String, Item> items) {
        Tree parent = path.getParentPath().getLeaf();
        for (TreePath p = path; p != null; p = p.getParentPath()) {      // constants of the enum in: case …
            if (p.getLeaf() instanceof CaseTree c && c.getLabels().stream().anyMatch(l -> l.toString().contains(ID))) {
                Tree s = p.getParentPath().getLeaf();
                ExpressionTree on = s instanceof SwitchTree t ? t.getExpression() : ((SwitchExpressionTree) s).getExpression();
                if (trees.getTypeMirror(new TreePath(p.getParentPath(), on)) instanceof DeclaredType d && d.asElement().getKind() == ElementKind.ENUM)
                    for (Element x : d.asElement().getEnclosedElements()) if (x.getKind() == ElementKind.ENUM_CONSTANT) add(items, prefix, x, null, task, 0);
            }
        }
        boolean typesOnly = parent instanceof NewClassTree n && n.getIdentifier() == path.getLeaf();
        boolean fixed = scope.getEnclosingMethod() != null && scope.getEnclosingMethod().getModifiers().contains(Modifier.STATIC);
        long here = trees.getSourcePositions().getStartPosition(path.getCompilationUnit(), path.getLeaf());
        for (Scope s = scope; s != null; s = s.getEnclosingScope()) {
            for (Element x : s.getLocalElements()) {
                boolean type = x.getKind().isClass() || x.getKind().isInterface();
                if (typesOnly && !type || x.getKind() == ElementKind.CONSTRUCTOR) continue;
                add(items, prefix, x, null, task, type ? 3 : 0);
            }
            if (s.getEnclosingClass() != null && !typesOnly) for (Element x : task.getElements().getAllMembers(s.getEnclosingClass())) {
                if (x.getKind() == ElementKind.CONSTRUCTOR || fixed && !x.getModifiers().contains(Modifier.STATIC) || !trees.isAccessible(s, x, (DeclaredType) s.getEnclosingClass().asType())) continue;
                add(items, prefix, x, null, task, x.getEnclosingElement().toString().equals("java.lang.Object") ? 6 : 1);
            }
        }
        if (prefix.isEmpty()) return;
        TYPES.computeIfAbsent(release, r -> {
            var all = new LinkedHashMap<String, String>();
            for (String p : PACKAGES) for (Element x : task.getElements().getPackageElement(p).getEnclosedElements())
                if (x.getModifiers().contains(Modifier.PUBLIC)) all.putIfAbsent(x.getSimpleName().toString(), p);
            return all;
        }).forEach((n, p) -> add(items, prefix, n, n, p, p.equals("java.lang") || p.equals("java.util") ? 3 : 4));
        if (!typesOnly) for (String w : WORDS) add(items, prefix, w, w, "", 2);
    }

    static void add(Map<String, Item> items, String prefix, Element x, DeclaredType in, JavacTask task, int rank) {
        String name = x.getSimpleName().toString(), shown = name, type = "";
        if (name.equals(ID) || !name.regionMatches(true, 0, prefix, 0, prefix.length())) return;
        if (x instanceof ExecutableElement m) {
            TypeMirror t = m.asType();
            if (in != null) try { t = task.getTypes().asMemberOf(in, m); } catch (IllegalArgumentException e) {}
            var x2 = (ExecutableType) t;
            var parts = new StringJoiner(", ", "(", ")");
            for (int i = 0; i < m.getParameters().size(); i++) parts.add(brief(x2.getParameterTypes().get(i)) + " " + m.getParameters().get(i).getSimpleName());
            shown += parts; type = brief(x2.getReturnType());
        } else if (x instanceof VariableElement v) type = brief(v.asType());
        add(items, prefix, name, shown, type, rank);
    }
    static String brief(TypeMirror t) { return t.toString().replaceAll("\\b[a-z][\\w]*\\.(?=[\\w.]*[A-Z])", ""); }
    static void add(Map<String, Item> items, String prefix, String name, String shown, String type, int rank) {
        if (name.regionMatches(true, 0, prefix, 0, prefix.length())) items.putIfAbsent(shown, new Item(name, shown, type, rank));
    }

    /** Request: version, cursor and number of characters on one line, then the text in Base64. Answer: one line. */
    public static void main(String[] a) throws Exception {
        var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        var out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        for (String line; (line = in.readLine()) != null; ) {
            String[] f = line.split(" ");
            String answer;
            try {
                var l = new StringJoiner("\t");
                for (Item i : complete(new String(Base64.getDecoder().decode(f[2]), StandardCharsets.UTF_8), Integer.parseInt(f[1]), Integer.parseInt(f[0]))) l.add(i.name + "|" + i.shown + "|" + i.type);
                answer = "OK\t" + l;
            } catch (StackOverflowError | RuntimeException e) { answer = "ERROR\t" + e; }
            out.println(answer);
        }
    }
}
