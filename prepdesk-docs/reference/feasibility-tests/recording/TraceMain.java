import java.lang.classfile.*;
import java.lang.classfile.attribute.CodeAttribute;
import java.lang.classfile.instruction.*;
import java.lang.constant.*;
import java.lang.reflect.AccessFlag;
import java.nio.file.*;
import java.util.*;

/** Runs inside the sandbox: changes the learner's classes in memory while they are loaded, then starts the normal harness. */
public final class TraceMain {
    private static final ClassDesc REC = ClassDesc.of("Rec"), STR = ConstantDescs.CD_String;
    private static final MethodTypeDesc STEP = MethodTypeDesc.of(ConstantDescs.CD_void, ConstantDescs.CD_int, STR);

    public static void main(String[] args) throws Exception {
        Path folder = Path.of(args[0]);
        var loader = new ClassLoader(TraceMain.class.getClassLoader()) {
            @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                synchronized (getClassLoadingLock(name)) {
                    Class<?> c = findLoadedClass(name);
                    Path file = folder.resolve(name + ".class");
                    if (c != null || !Files.exists(file)) return c != null ? c : super.loadClass(name, resolve);
                    try {
                        byte[] b = Files.readAllBytes(file);
                        if (!name.startsWith("PrepDeskHarness")) {
                            // Java allows 64 KB for one method. If the recorded class does not fit, run it unchanged and say so.
                            try { b = change(b, folder); } catch (IllegalArgumentException e) { Rec.notRecorded(name); }
                        }
                        Class<?> made = defineClass(name, b, 0, b.length);
                        if (Collection.class.isAssignableFrom(made) || Map.class.isAssignableFrom(made)) Rec.ownCollections = true;
                        return made;
                    } catch (java.io.IOException e) { throw new ClassNotFoundException(name, e); }
                }
            }
        };
        var main = loader.loadClass("PrepDeskHarness").getDeclaredMethod("main", String[].class);
        main.setAccessible(true);
        main.invoke(null, (Object) Arrays.copyOfRange(args, 1, args.length));
    }

    static byte[] change(byte[] original, Path folder) {
        var find = ClassHierarchyResolver.ofResourceParsing(d -> {
            try {
                String n = d.descriptorString(); n = n.substring(1, n.length() - 1);
                Path f = folder.resolve(n + ".class");
                return Files.exists(f) ? Files.newInputStream(f) : ClassLoader.getSystemResourceAsStream(n + ".class");
            } catch (java.io.IOException e) { return null; }
        });
        var cf = ClassFile.of(ClassFile.ClassHierarchyResolverOption.of(find));
        return cf.transformClass(cf.parse(original), (cb, ce) -> {
            if (ce instanceof MethodModel m && m.code().isPresent() && !m.flags().has(AccessFlag.SYNTHETIC) || ce instanceof MethodModel l && l.code().isPresent() && l.methodName().stringValue().startsWith("lambda$"))
                cb.transformMethod((MethodModel) ce, (mb, me) -> {
                    if (me instanceof CodeModel code) mb.transformCode(code, new Lines((MethodModel) ce, (CodeAttribute) code)); else mb.with(me);
                });
            else cb.with(ce);
        });
    }

    private static final class Lines implements CodeTransform {
        record Local(int from, int to, int slot, String name, ClassDesc type) {}
        final List<Local> locals = new ArrayList<>();
        final String method; final boolean constructor;
        int at, line;

        Lines(MethodModel m, CodeAttribute code) {
            method = m.methodName().stringValue(); constructor = method.equals("<init>");
            for (var e : code) if (e instanceof LocalVariable v)
                locals.add(new Local(code.labelToBci(v.startScope()), code.labelToBci(v.endScope()), v.slot(), v.name().stringValue(), v.typeSymbol()));
            locals.sort(Comparator.comparingInt(Local::slot));
        }

        @Override public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
            if (e instanceof LineNumber n) {
                line = n.line();
                for (Local l : locals) if (l.from <= at && at < l.to && !(constructor && l.name.equals("this"))) show(b, l);
                b.loadConstant(line).loadConstant(method).invokestatic(REC, "line", STEP);
            }
            if (e instanceof Instruction i) {
                at += i.sizeInBytes();
                int slot = i instanceof StoreInstruction s ? s.slot() : i instanceof IncrementInstruction c ? c.slot() : -1;
                if (slot >= 0) for (Local l : locals) if (l.slot == slot && l.from <= at && at < l.to) {
                    show(b, l);
                    b.loadConstant(line).loadConstant(method).invokestatic(REC, "set", STEP);
                }
            }
        }

        private static void show(CodeBuilder b, Local l) {
            TypeKind k = TypeKind.from(l.type);
            ClassDesc t = switch (l.type.descriptorString()) {
                case "B", "S", "I" -> ConstantDescs.CD_int;
                case "Z", "C", "J", "F", "D" -> l.type;
                default -> ConstantDescs.CD_Object;
            };
            b.loadConstant(l.name).loadLocal(k, l.slot).invokestatic(REC, "var", MethodTypeDesc.of(ConstantDescs.CD_void, STR, t));
        }
    }
}
