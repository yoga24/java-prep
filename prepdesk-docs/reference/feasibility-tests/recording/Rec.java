import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Receives calls inserted into the learner's classes and writes one JSON line for each step. */
public final class Rec {
    static final int STEPS = Integer.getInteger("steps", 2000), ITEMS = 50, BUDGET = 300, BYTES = 4 << 20;
    private static final OutputStream OUT = new FileOutputStream(FileDescriptor.out);
    private static final Map<Object, Integer> IDS = Collections.synchronizedMap(new IdentityHashMap<>());
    private static int steps, bytes;
    static volatile boolean stopped;
    /** True if the learner wrote a collection class: JDK views could then call the learner's code. */
    static volatile boolean ownCollections;

    private static final class State { boolean busy; StringBuilder vars = new StringBuilder(); int budget; }
    private static final ThreadLocal<State> STATE = ThreadLocal.withInitial(State::new);

    public static void var(String n, int v) { put(n, v); }
    public static void var(String n, long v) { put(n, v); }
    public static void var(String n, float v) { put(n, v); }
    public static void var(String n, double v) { put(n, v); }
    public static void var(String n, boolean v) { put(n, v); }
    public static void var(String n, char v) { put(n, v); }
    public static void var(String n, Object v) { put(n, v); }

    /** Values are written before the lock is taken, so a learner's own locks can never wait for ours. */
    private static void put(String name, Object value) {
        if (stopped) return;
        State s = STATE.get();
        if (s.busy) return;
        s.busy = true;
        try {
            if (s.vars.length() > 0) s.vars.append(',');
            text(s.vars, name);
            s.vars.append(':');
            s.budget = BUDGET;
            int start = s.vars.length();
            // For example a list that another thread is changing. The learner's program must not notice.
            try { value(s, value, 0, new IdentityHashMap<>()); }
            catch (RuntimeException e) { s.vars.setLength(start); s.vars.append("{\"unreadable\":true}"); }
        } finally { s.busy = false; }
    }

    public static void line(int line, String method) { step("line", line, method); }
    public static void set(int line, String method) { step("set", line, method); }

    private static void step(String kind, int line, String method) {
        if (stopped) return;
        State s = STATE.get();
        if (s.busy) return;
        s.busy = true;
        try {
            long depth = kind.equals("set") ? 0 : StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE)
                    .walk(f -> f.filter(x -> x.getDeclaringClass().getName().startsWith("Solution")).count());
            String json = "{\"" + kind + "\":" + line + ",\"method\":\"" + method + "\",\"depth\":" + depth
                    + ",\"thread\":" + Thread.currentThread().threadId() + ",\"vars\":{" + s.vars + "}}\n";
            s.vars.setLength(0);
            write(json, kind.equals("line"));
        } finally { s.busy = false; }
    }

    static void notRecorded(String name) { write("{\"notRecorded\":\"" + name + "\"}\n", false); }

    private static synchronized void write(String json, boolean counts) {
        if (stopped) return;
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        if ((counts && ++steps > STEPS) || (bytes += b.length) > BYTES) {
            stopped = true;
            b = "{\"truncated\":true}\n".getBytes(StandardCharsets.UTF_8);
        }
        try { OUT.write(b); } catch (IOException e) { stopped = true; }
    }

    private static void value(State s, Object o, int depth, Map<Object, Boolean> open) {
        StringBuilder b = s.vars;
        if (o == null) { b.append("null"); return; }
        if (--s.budget < 0 || depth > 60) { b.append("{\"more\":true}"); return; }
        Class<?> c = o.getClass();
        boolean jdk = c.getClassLoader() == null;
        if (o instanceof Boolean || o instanceof Integer || o instanceof Long || o instanceof Short || o instanceof Byte) { b.append(o); return; }
        if (o instanceof Character) { b.append("{\"char\":"); text(b, o.toString()); b.append('}'); return; }
        if (jdk && (o instanceof CharSequence || o instanceof Number)) { text(b, o.toString()); return; }
        if (o instanceof Enum<?> e) { text(b, e.name()); return; }
        if (open.containsKey(o)) { b.append("{\"ref\":").append(id(o)).append('}'); return; }
        open.put(o, true);
        try {
            if (c.isArray()) {
                int n = Array.getLength(o);
                b.append("{\"array\":[");
                for (int i = 0; i < Math.min(n, ITEMS); i++) { if (i > 0) b.append(','); value(s, Array.get(o, i), depth + 1, open); }
                b.append("],\"size\":").append(n).append('}');
            } else if (jdk && ownCollections && (c.getName().startsWith("java.util.Collections$") || c.getSimpleName().contains("SubList") || c.getSimpleName().contains("View") || c.getSimpleName().startsWith("Reverse"))) {
                b.append("{\"type\":"); text(b, c.getSimpleName()); b.append('}');
            } else if (jdk && o instanceof Collection<?> l) {
                b.append("{\"type\":\"").append(c.getSimpleName()).append("\",\"items\":[");
                int i = 0; boolean more = false;
                for (Object x : l) { if (i == ITEMS) { more = true; break; } if (i++ > 0) b.append(','); value(s, x, depth + 1, open); }
                b.append(']').append(more ? ",\"more\":true" : "").append('}');
            } else if (jdk && o instanceof Map<?, ?> m) {
                b.append("{\"type\":\"").append(c.getSimpleName()).append("\",\"entries\":[");
                int i = 0; boolean more = false;
                for (Map.Entry<?, ?> x : m.entrySet()) {
                    if (i == ITEMS) { more = true; break; }
                    b.append(i++ > 0 ? ",[" : "["); value(s, x.getKey(), depth + 1, open); b.append(','); value(s, x.getValue(), depth + 1, open); b.append(']');
                }
                b.append(']').append(more ? ",\"more\":true" : "").append('}');
            } else if (jdk || o.getClass().isHidden()) {
                b.append("{\"type\":"); text(b, o.getClass().isHidden() ? "lambda" : c.getSimpleName()); b.append('}');
            } else {   // a class written by the learner: read fields, never call its methods
                b.append("{\"object\":"); text(b, c.getSimpleName()); b.append(",\"id\":").append(id(o)).append(",\"fields\":{");
                boolean first = true;
                for (Class<?> k = c; k != null && k.getClassLoader() != null; k = k.getSuperclass())
                    for (Field f : k.getDeclaredFields()) {
                        if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) continue;
                        f.setAccessible(true);
                        if (!first) b.append(','); first = false;
                        text(b, f.getName()); b.append(':'); value(s, f.get(o), depth + 1, open);
                    }
                b.append("}}");
            }
        } catch (IllegalAccessException e) { throw new IllegalStateException(e);
        } finally { open.remove(o); }
    }

    private static int id(Object o) { synchronized (IDS) { return IDS.computeIfAbsent(o, k -> IDS.size() + 1); } }

    private static void text(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < Math.min(s.length(), 200); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 32 || c > 126) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        b.append('"');
    }
}
