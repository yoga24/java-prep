import com.sun.jdi.*;
import com.sun.jdi.event.*;
import com.sun.jdi.request.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Independent check: the JDK's debugger stops at every line and prints the same variables. Runs outside the sandbox, only on our own programs. */
public final class Oracle {
    public static void main(String[] a) throws Exception {
        var c = Bootstrap.virtualMachineManager().defaultConnector(); var args = c.defaultArguments();
        args.get("main").setValue("PrepDeskHarness " + a[1] + " 65536"); args.get("options").setValue("-cp \"" + a[0] + "\"");
        VirtualMachine vm = c.launch(args);
        Process p = vm.process();
        Thread.ofVirtual().start(() -> { try { p.getInputStream().transferTo(OutputStream.nullOutputStream()); } catch (IOException e) {} });
        var prep = vm.eventRequestManager().createClassPrepareRequest(); prep.addClassFilter("Solution*"); prep.enable();
        vm.resume();
        p.getOutputStream().write(("KEY\n" + a[2] + "\n").getBytes()); p.getOutputStream().close();
        try (var out = new PrintStream(a[3])) {
            while (true) {
                EventSet set = vm.eventQueue().remove();
                for (Event e : set) {
                    if (e instanceof VMDisconnectEvent) return;
                    if (e instanceof ClassPrepareEvent cp) for (Method m : cp.referenceType().methods()) {
                        if (m.isAbstract() || m.isNative() || m.isSynthetic() && !m.name().startsWith("lambda$")) continue;
                        try { for (Location l : m.allLineLocations()) { var b = vm.eventRequestManager().createBreakpointRequest(l); b.setSuspendPolicy(EventRequest.SUSPEND_ALL); b.enable(); } } catch (AbsentInformationException x) {}
                    }
                    if (e instanceof BreakpointEvent b) {
                        ThreadReference t = b.thread(); int depth = 0;
                        for (StackFrame f : t.frames()) if (f.location().declaringType().name().startsWith("Solution") && !f.location().declaringType().name().contains("$$Lambda")) depth++;
                        var names = new ArrayList<LocalVariable>(); try { names.addAll(t.frame(0).visibleVariables()); } catch (AbsentInformationException x) {}
                        var line = new StringBuilder(b.location().lineNumber() + "\t" + b.location().method().name() + "\t" + depth);
                        for (LocalVariable v : names) { Value value = t.frame(0).getValue(t.frame(0).visibleVariableByName(v.name())); line.append('\t').append(v.name()).append('=').append(show(value, t)); }
                        out.println(line);
                    }
                }
                set.resume();
            }
        }
    }
    static String show(Value v, ThreadReference t) throws Exception {
        if (v instanceof StringReference s) return s.value();
        if (v instanceof ArrayReference r) { var l = new ArrayList<String>(); for (Value x : r.getValues()) l.add(show(x, t)); return l.toString(); }
        if (v instanceof ObjectReference o) {
            var type = (ClassType) o.referenceType();
            if (type.name().startsWith("Solution$") && !type.name().contains("Lambda") && !type.isEnum()) {
                var l = new ArrayList<String>();
                for (Field f : type.allFields()) if (!f.isStatic() && !f.isSynthetic()) l.add(f.name() + "=" + (o.getValue(f) instanceof ObjectReference q && q.referenceType().name().startsWith("Solution") ? "obj" : show(o.getValue(f), t)));
                return type.name().substring(9) + l;
            }
            return ((StringReference) o.invokeMethod(t, type.concreteMethodByName("toString", "()Ljava/lang/String;"), List.of(), ObjectReference.INVOKE_SINGLE_THREADED)).value();
        }
        return String.valueOf(v);
    }
}
