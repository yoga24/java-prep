## Which memory areas does the JVM have?
id: memory-areas
level: basic
type: concept

### Short answer
All threads share the heap with the objects, the metaspace with class data, and the code cache with compiled machine code. Each thread has its own stack with a frame for each method call, and a program counter. Outside of this there is native memory, for example for direct buffers.

### Explanation
| Area | Shared | Contains | When it is full |
|---|---|---|---|
| Heap | Yes | Objects, arrays, static field values | `OutOfMemoryError: Java heap space` |
| Metaspace | Yes | Classes, methods, constant pools | `OutOfMemoryError: Metaspace` |
| Code cache | Yes | Machine code from the JIT compilers | The compiler stops, the program gets slow |
| Stack | No | Frames: parameters, local variables | `StackOverflowError` |
| Native memory | Yes | Direct buffers, collector data, libraries | Different errors, or the process is killed |

**Heap and stack in one line of code.** In `Order o = new Order(5)` inside a method, the variable `o` is in the stack frame and holds a reference. The object with its fields is on the heap. An `int` field of the order is therefore on the heap, although `int` is a primitive type.

**Specification and implementation differ.** The JVM specification speaks of a "method area". In HotSpot this is the metaspace since Java 8. Before that it was the permanent generation, an area with a fixed limit that the garbage collector managed. Interned strings moved from there to the normal heap in Java 7.

**Virtual threads** keep the frames of their stack on the heap while they wait. So a million of them needs heap, not a million large stacks.

### Example
```java
class Shop {
    static int visits;                 // value on the heap, with the Class object
    int openOrders;                    // on the heap, inside the Shop object

    int total(int price, int count) {  // price, count and sum: in the stack frame
        int sum = price * count;
        int[] parts = {sum, 0};        // the reference in the frame, the array on the heap
        return parts[0];
    }
}
```

### Remember
- Objects on the heap, references and primitive locals in the frame.
- Fields always live where their object lives.
- Metaspace is native memory and has no limit by default.

### Common wrong answers
- "Primitives are on the stack." Only local ones. Primitive fields are inside objects.
- "The PermGen stores the classes." It was removed in Java 8.

### Follow-ups
- **Does Java pass objects by reference?** No. The value of the reference is copied. A method can change the object but not the variable of the caller.
- **How do you change the stack size?** With `-Xss` for new threads. A larger stack allows deeper recursion, and each thread may need more memory.

## What happens between Java source code and running machine code?
id: source-to-machine
level: basic
type: concept

### Short answer
`javac` compiles source code into bytecode in class files. The JVM loads and verifies a class when it is needed and interprets its bytecode. Methods that run often are compiled into machine code by the JIT compilers. So Java is both compiled and interpreted.

### Explanation
`javac` does almost no optimization. It checks types and translates. The result is a stack language: values are pushed, and instructions work with the top of the stack. You can read it with `javap -c`:

| Java | Bytecode |
|---|---|
| `return price * count;` | `iload_0`, `iload_1`, `imul`, `ireturn` |

Every class file contains the version it was made for. Java 25 writes version 69. An older JVM refuses it with `UnsupportedClassVersionError`. The reverse works: a new JVM runs old class files.

**Why not compile everything to machine code at once?** At run time, the JVM knows more: which branches are used, which classes are really behind an interface, which processor is present. The JIT compiler uses this for better code than a simple ahead-of-time translation. The price is the slow start.

**The words JDK, JRE and JVM.** The JVM runs bytecode. The JRE was the JVM plus the standard library. The JDK adds tools such as `javac` and `jcmd`. Since Java 11, Oracle and OpenJDK do not offer a separate JRE download. With `jlink` you can build a small runtime with only the modules you need.

### Example
```java
class Prices {
    static int total(int price, int count) {
        return price * count;       // javap -c Prices shows iload_0, iload_1, imul, ireturn
    }
}
```

### Remember
- `javac` translates, the JIT optimizes.
- Bytecode is the same for all platforms, the JVM is not.
- A class file needs a JVM of the same or a newer version.

### Common wrong answers
- "Java is an interpreted language." Hot code runs as optimized machine code.
- "The JIT compiles the program at the start." It compiles single methods when they become hot.

### Follow-ups
- **How do you compile for an older Java version?** With `javac --release 17`. This also checks that you use only library methods of that version, which `-source` and `-target` do not.
- **Can other languages use the JVM?** Yes. Kotlin, Scala and Groovy produce bytecode too. The JVM only knows class files.

## When is an object garbage, and what is a GC root?
id: reachability
level: basic
type: concept

### Short answer
An object is garbage when no chain of strong references leads to it from a GC root. Roots are for example local variables of running methods, static fields and running threads. References between garbage objects do not matter, so cycles are no problem.

### Explanation
The collector does not search for garbage. It searches for living objects. It starts at the roots and follows each reference. What it has not reached at the end can be overwritten.

Important roots:

- Local variables and parameters in the frames of all threads
- Static fields of classes whose loader is alive
- Running threads
- References held by native code (JNI)
- Objects used as locks at this moment

**This explains leaks.** In Java, a leak is an object the program no longer needs but can still reach. A static list, a registered listener or a `ThreadLocal` in a pool thread keeps it alive. The collector cannot know that nobody will use it.

**It also explains why Java does not count references.** With counting, two objects that point to each other would never reach zero.

**A surprising detail:** a local variable stops being a root after its last use, not at the end of the block. The JIT knows where the last use is. So setting local variables to `null` is almost never useful. The exception is a long method in the interpreter, or a field in a long-lived object.

### Example
```java
class Report {
    static final List<byte[]> HISTORY = new ArrayList<>();   // a root through the class

    static void create() {
        byte[] page = new byte[1_000];     // reachable through the frame
        byte[] copy = page.clone();        // garbage after its last use
        HISTORY.add(page);                 // reachable for as long as the class exists
    }
}
```

### Remember
- Reachable from a root means alive, useful or not.
- Cycles without a root are garbage.
- The collector's work depends on living objects.

### Common wrong answers
- "An object is removed when its variable goes out of scope." It becomes removable. When it is removed is not defined, and perhaps never.
- "Setting a variable to null deletes the object." It only removes one reference.

### Follow-ups
- **How do you find the root of a leaked object?** In a heap dump, a tool such as Eclipse MAT shows the shortest path to a GC root.
- **What is retained size?** The memory that would become free if this object disappeared, including everything only it keeps alive. Shallow size is the object alone.

## How are classes loaded, and what is the delegation model?
id: class-loading
level: intermediate
type: concept

### Short answer
Loading reads the bytes and creates the `Class` object. Linking verifies the code, prepares static fields and resolves references. Initialization then runs the static initializers. A class loader asks its parent first, so core classes always come from the JDK. A class is identified by its name together with its defining loader.

### Explanation
| Phase | What happens | Typical error |
|---|---|---|
| Loading | Find the bytes, create the `Class` object | `ClassNotFoundException`, `NoClassDefFoundError` |
| Verification | Check the bytecode | `VerifyError` |
| Preparation | Static fields get 0, `false` or `null` | |
| Resolution | Names become direct references, often later | `NoSuchMethodError` |
| Initialization | Static initializers run | `ExceptionInInitializerError` |

**The loaders since Java 9:** bootstrap, platform (it replaced the extension loader) and application. The application loader is no longer a `URLClassLoader`, so old code with this cast fails.

**Two errors that sound alike.** `ClassNotFoundException` is a checked exception from an explicit search, such as `Class.forName`. `NoClassDefFoundError` appears when code that was compiled with a class cannot find or use it at run time.

**`NoSuchMethodError`** nearly always means two versions of a library on the class path. The one that is found first wins. A build tool can show the dependency tree.

**Who breaks the parent-first rule?** Web containers load the classes of an application first from the application itself, except for core classes. This lets two applications use different versions of a library. It also produces the famous message that `Order` cannot be cast to `Order`: same name, different loaders.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        ClassLoader app = Main.class.getClassLoader();
        System.out.println(app.getName());
        System.out.println(app.getParent().getName());
        System.out.println(app.getParent().getParent());
        System.out.println(int[].class.getClassLoader() == null);
        try {
            Class.forName("com.shop.Order");
        } catch (ClassNotFoundException e) {
            System.out.println("not found: " + e.getMessage());
        }
    }
}
```
```text
app
platform
null
true
not found: com.shop.Order
```

### Remember
- Load, link, initialize.
- Ask the parent first.
- Identity of a class is name plus defining loader.

### Common wrong answers
- "All classes are loaded at the start." They are loaded when first needed.
- "ClassNotFoundException and NoClassDefFoundError are the same." One is an exception from a search by name, the other an error during linking.

### Follow-ups
- **How do you see from where a class was loaded?** With `-Xlog:class+load`, or in code with `getProtectionDomain().getCodeSource()`.
- **When is a class unloaded?** Only when its loader, all its classes and their objects are unreachable. Classes of the three built-in loaders stay.

## How does the JIT compiler make Java code fast?
id: jit
level: advanced
type: concept

### Short answer
The JVM starts in the interpreter and counts calls and loop rounds. Hot methods are compiled by C1 quickly, with counters for profiling. Very hot ones are compiled again by C2 with strong optimizations based on this profile. If an assumption turns out to be wrong, the code is thrown away and the method continues in the interpreter.

### Explanation
**The levels** in HotSpot are 0 (interpreter), 1 to 3 (C1 with no, little or full profiling) and 4 (C2). The usual way is 0, 3, 4. With default settings, about 200 calls lead to level 3 and about 5,000 to level 4. Loops count too, and the limits rise when the compiler is busy. Compilation happens in background threads.

**What C2 does:**

- **Inlining.** The body of a called method is copied into the caller. By default methods up to 35 bytes of bytecode qualify, hot ones up to 325. This is why many small methods cost nothing in hot code.
- **Speculation about types.** If a call through an interface has met only one class, C2 inlines this method and adds a cheap check. With two classes it can still inline both. With three or more in balanced use, it is normally a real virtual call.
- **Escape analysis**, removal of unused code, loop unrolling and the use of vector instructions.

**Deoptimization.** The checks lead to a "trap". When it is hit, the frame is rebuilt for the interpreter, and a new profile is collected. A few of these after the start are normal. The same method again and again is a problem.

**In practice** this means: measure only after warm-up, use JMH for small measurements, and expect the first minutes after a deployment to be slower. The code cache (240 MB by default) can become full. The JVM then logs a warning and may stop compiling.

Java 25 can store method profiles from a training run in the AOT cache, so C2 can start earlier.

### Example
```java
interface Discount { int apply(int cents); }
record Percent(int p) implements Discount { public int apply(int c) { return c - c * p / 100; } }

static long sum(int[] prices, Discount d) {
    long total = 0;
    for (int price : prices) {
        total += d.apply(price);   // one class seen so far: inlined, with a cheap type check
    }
    return total;
}
```

### Remember
- Interpreter, C1 with profile, C2.
- Inlining enables most other optimizations.
- Speculation is safe, because the JVM can go back.

### Common wrong answers
- "final methods are faster, because they can be inlined." The JVM inlines non-final methods as well, as long as no override is loaded or the profile shows one target.
- "A C++ program is always faster because it is compiled." The JIT knows the real behavior and processor. The start is the weak point.

### Follow-ups
- **How do you see what is compiled?** With `-XX:+PrintCompilation`, or with the compilation events of Java Flight Recorder.
- **What is on-stack replacement?** The change from interpreted to compiled code in the middle of a running loop. Without it, `main` with one long loop would stay slow.

## Are Java objects always created on the heap?
id: escape-analysis
level: advanced
type: tricky

### Short answer
In the language model yes, in optimized code not always. If C2 proves that an object never leaves a method, it can replace the object by its fields in registers or on the stack. This is escape analysis with scalar replacement. HotSpot does not put whole objects on the stack. It removes the object completely.

### Explanation
C2 sorts each new object into one of three groups:

| Result | Meaning | Optimization |
|---|---|---|
| No escape | Used only in this method after inlining | No allocation, no lock |
| Argument escape | Passed to a method that was not inlined, but not stored | Lock can be removed |
| Global escape | Stored in a field, returned, or given to another thread | None |

**What breaks it in practice:** a called method that is too big to be inlined, storing the object in a field or collection, some patterns where two different objects meet in one variable, and code that is not hot.

**What it gives you:** small records, iterators, `Optional` and lambda objects in hot code are often free. So write clear code with small immutable objects first, and look at a profiler before you replace them.

**You can observe it.** Run the example below with JDK 25 on a normal machine. Only the first round allocates some memory, before C2 has compiled `calc`. Later rounds show 0 KB. With `-XX:-DoEscapeAnalysis`, every round allocates about 24,000 KB: one million points of 24 bytes each.

This is no guarantee of the language. It depends on the JVM, its version and the surrounding code.

### Example
```java run varies
public class Main {
    record Point(int x, int y) {}
    static long sum;

    static int calc(int n) {
        Point p = new Point(n, n + 1);      // never leaves this method
        return p.x() + p.y();
    }

    public static void main(String[] args) {
        var threads = (com.sun.management.ThreadMXBean)
            java.lang.management.ManagementFactory.getThreadMXBean();
        for (int round = 0; round < 4; round++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int i = 0; i < 1_000_000; i++) sum += calc(i);
            System.out.println((threads.getCurrentThreadAllocatedBytes() - before) / 1000 + " KB");
        }
    }
}
```

### Remember
- Scalar replacement removes the object, it does not move it to the stack.
- It needs hot code and successful inlining.
- It is an optimization, never a promise.

### Common wrong answers
- "Local objects are stored on the stack." The reference is. The object is on the heap unless C2 removes it.
- "Object pools are faster than new." For small objects, allocation is usually only a pointer move, and pooled objects make the collector work more.

### Follow-ups
- **What is lock elision?** If an object with a lock does not escape, no other thread can compete for it, so C2 removes the lock. A local `StringBuffer` is the usual example.
- **What do value classes change?** Project Valhalla develops classes without identity, which the JVM can store flat inside arrays and fields. They are not part of Java 25.

## What are strong, soft, weak and phantom references?
id: reference-types
level: intermediate
type: concept

### Short answer
A strong reference is a normal variable and keeps the object alive. A soft reference lets the collector remove the object when memory gets short. A weak reference does not keep it alive at all. A phantom reference never returns the object. It only tells you that the object is gone, so that you can clean up.

### Explanation
**Soft.** The JVM guarantees that all softly reachable objects are cleared before it throws an `OutOfMemoryError`. Until then, HotSpot decides by the time since the last use and the free memory, by default one second for each free megabyte of heap. This sounds ideal for caches, but the cache then fills the whole heap, collections become frequent, and everything may disappear in one moment. A cache with a size limit is easier to predict.

**Weak.** Good for additional data about objects that somebody else owns. `WeakHashMap` holds its **keys** weakly. If a value points strongly to its own key, the entry never disappears. `ThreadLocal` uses weak keys internally too, but the values are strong, which is why forgotten values stay.

**Phantom.** `get()` always returns `null`. The reference is put into a `ReferenceQueue` after the object became unreachable. The class `Cleaner` (Java 9) is the comfortable form. It replaces `finalize`, which could bring objects back to life, ran at unknown times and slowed the collector down.

A cleaner is only a safety net. The normal way to release files or native memory is `close()` with `try`-with-resources. The cleaning action must not reference the object itself, or the object never becomes unreachable. That is why the state is a separate static class in the example.

### Example
```java
final class NativeBuffer implements AutoCloseable {
    private static final Cleaner CLEANER = Cleaner.create();

    private static final class State implements Runnable {
        private long address = 42;                       // the resource, without the NativeBuffer
        @Override public void run() { address = 0; }     // free the native memory here
    }

    private final Cleaner.Cleanable cleanable = CLEANER.register(this, new State());

    @Override public void close() { cleanable.clean(); } // runs the action at most once
}
```

### Remember
- Soft: until memory is short. Weak: until the next collection notices. Phantom: message after death.
- `WeakHashMap` is about keys, not values.
- Use `close()` first, a `Cleaner` only as a safety net.

### Common wrong answers
- "Weak references are removed immediately." They are cleared when a collection finds the object only weakly reachable.
- "WeakHashMap is a cache." Entries can disappear at any collection, and a key held elsewhere keeps its entry forever.

### Follow-ups
- **Why must you store the result of get in a variable?** Between a check and a second call, the collector could clear the reference. The variable is a strong reference for that time.
- **How many collections does an object with finalize need?** At least two. The first finds it and queues it, and only after the method has run can a later one free the memory.

## How does the G1 garbage collector work?
id: g1
level: advanced
type: concept

### Short answer
G1 divides the heap into regions of equal size, and each region is Eden, survivor, old or humongous. Young collections stop the application and copy living objects to new regions. When the old part grows, G1 marks living objects while the application runs. After that, mixed collections also clean the old regions with the most garbage, within a pause goal of 200 ms.

### Explanation
**Regions.** Between 1 and 32 MB by default, chosen so that there are about 2,048. The roles of regions change, so the size of the young generation can adapt to the pause goal.

**The cycle:**

1. **Young collections.** Eden is full, living objects are copied to survivor or old regions. Everything stops, many threads work in parallel.
2. **Concurrent marking** starts when the old part reaches about 45% of the heap. G1 adapts this value. It runs beside the application, with two short pauses: *Remark* and *Cleanup*.
3. **Mixed collections.** The following pauses clean the young regions plus some old ones, those with the least living data first.
4. **Full collection.** The emergency case, if no free region is left. It stops everything and is slow. Since Java 10 it uses several threads.

**Remembered sets.** To collect one region, G1 must know which references from other old regions point into it. Small write barriers after reference changes record this. They cost some memory and speed. This is the price for collecting parts of the heap.

**Humongous objects** take at least half a region. They get their own regions, and the rest of the last one is wasted. Many large `byte[]` arrays fill the heap quickly and start marking early. Larger regions (`-XX:G1HeapRegionSize=16m`) or smaller arrays help.

**The pause goal is a goal, not a promise.** `-XX:MaxGCPauseMillis=50` makes G1 use a smaller young generation. It then collects more often, and the throughput falls.

### Example
```java
long half = 4L * 1024 * 1024 / 2;            // with regions of 4 MB, half a region
byte[] normal = new byte[1_000_000];         // allocated in Eden
byte[] humongous = new byte[(int) half];     // gets its own region at once
```

### Remember
- Regions, copy living objects, most garbage first.
- Marking runs beside the application, copying does not.
- A `Pause Full` in the log means that something is wrong.

### Common wrong answers
- "G1 has no stop-the-world pauses." Every young and mixed collection is one.
- "G1 always reaches the pause goal." With too much living data or load, it does not.

### Follow-ups
- **What is an evacuation failure?** G1 found no free space to copy survivors. The log shows it, and a full collection often follows. More heap or an earlier marking start helps.
- **Which flags do you set first?** The heap size, then perhaps the pause goal. Do not set `-Xmn`, because it removes the main control G1 has.

## G1, ZGC, Shenandoah, Parallel or Serial: how do you choose a collector?
id: choose-collector
level: advanced
type: concept

### Short answer
I choose by the goal. For most services I keep G1. If long pauses break a latency requirement, I test ZGC, or Shenandoah if the JDK build contains it. For batch jobs where only the total time counts, Parallel is a good choice. Serial fits very small containers. The decision needs a measurement with the real load.

### Explanation
Three goals compete: **throughput** (share of time for the application), **latency** (length of pauses) and **memory use**. No collector is best at all three.

| Collector | Work beside the application | Cost |
|---|---|---|
| Serial | None | Long pauses with larger heaps |
| Parallel | None | Long pauses, but very little cost between them |
| G1 | Marking | Barriers and remembered sets |
| ZGC, Shenandoah | Marking **and moving objects** | More processor time, more free heap needed |

**How can ZGC move objects while the program uses them?** It stores state in some bits of each reference. When a reference is loaded from the heap, a small piece of code, the load barrier, checks these bits. If the object has moved, the reference is corrected. So the pauses contain only tiny tasks, and they do not grow with the heap.

**Consequences for ZGC:** it does not use compressed references, so small heaps with many references need more memory. It must finish faster than the application allocates. Otherwise threads have to wait, which the log shows as `Allocation Stall`.

**Versions:** ZGC is ready for production since Java 15 and has a generational mode since Java 21. This mode became the default in Java 23, and the old one was removed in Java 24. Shenandoah's generational mode is no longer experimental since Java 25. Oracle's own builds do not include Shenandoah.

**The JVM's own choice:** G1, but Serial if it sees fewer than two processors or less than about 1.8 GB of memory. Many small containers run Serial without anybody knowing. Check with `jcmd <pid> VM.flags` or the first line of the GC log.

### Example
```java run varies
import java.lang.management.ManagementFactory;

public class Main {
    public static void main(String[] args) {
        // prints the names of the active collectors, for example "G1 Young Generation"
        ManagementFactory.getGarbageCollectorMXBeans().forEach(gc ->
            System.out.println(gc.getName() + ": " + gc.getCollectionCount() + " collections"));
        System.out.println(Runtime.getRuntime().availableProcessors() + " processors");
    }
}
```

### Remember
- Each collector is a compromise between latency, throughput and memory.
- ZGC needs free heap and processor time.
- Check which collector is really active in a small container.

### Common wrong answers
- "ZGC is newer, so it is better." For a batch job, Parallel often finishes earlier.
- "Changing the collector repairs a leak." It only changes how the problem looks.

### Follow-ups
- **What is Epsilon?** An experimental collector that never frees memory. It is useful for performance tests and very short programs.
- **What happened to CMS?** Deprecated in Java 9 and removed in Java 14. Old start scripts with its flag prevent the JVM from starting.

## Does calling System.gc() free the memory?
id: system-gc
level: intermediate
type: tricky

### Short answer
It is only a request, and the specification does not promise that anything is freed. In HotSpot it normally starts a full collection at once, which can stop the application for a long time. It never helps against a leak, because leaked objects are still reachable.

### Explanation
Without `System.gc()`, the collector starts when it is needed and with a plan for the right part of the heap. An explicit call destroys this plan. With G1 the default is a full collection with everything stopped.

**Where do such calls come from?** Often not from your own code:

- Old libraries and PDF or image tools
- The JDK itself: when the limit for direct buffers is reached, it calls `System.gc()` to free unreachable buffers
- Remote method invocation (RMI), which triggers regular collections

You find them in the GC log by the cause: `Pause Full (System.gc())`.

**Two flags:**

| Flag | Effect | Danger |
|---|---|---|
| `-XX:+DisableExplicitGC` | Ignores the calls | Direct buffers may no longer be freed in time |
| `-XX:+ExplicitGCInvokesConcurrent` | Starts a concurrent cycle with G1 instead | Usually the better choice |

**Another surprise:** even after a collection, the process may not become smaller for the operating system. Free heap stays reserved for the next objects. G1 gives memory back after a marking cycle or a full collection, ZGC after some idle time.

In tests that need a collected object, a loop with a `WeakReference` and a time limit is more honest than a single call.

### Example
```java
static boolean collected(WeakReference<?> ref) throws InterruptedException {
    for (int i = 0; i < 50 && ref.get() != null; i++) {
        System.gc();                 // a request, acceptable in a test, not in a service
        Thread.sleep(20);
    }
    return ref.get() == null;
}
```

### Remember
- A request, not a command.
- It costs a full pause in HotSpot by default.
- Leaks are reachable, so no collection removes them.

### Common wrong answers
- "It frees memory immediately." Nothing guarantees it, and only unreachable objects qualify.
- "It is good after a large import." The next normal collection does the same without an extra full pause.

### Follow-ups
- **Does setting references to null before help?** Only if they are fields or static variables of living objects. Then the object may become unreachable.
- **Is Runtime.getRuntime().gc() different?** No. `System.gc()` calls exactly this method.

## Which kinds of OutOfMemoryError exist, and what does each one mean?
id: oom-kinds
level: intermediate
type: concept

### Short answer
The text behind the error names the area. "Java heap space" means the heap is full, "Metaspace" means too many classes, "unable to create native thread" means thread or memory limits of the system. "Cannot reserve ... direct buffer memory" means NIO buffers. Each needs another answer, and a larger heap helps only for the first.

### Explanation
| Message | Usual cause | First step |
|---|---|---|
| `Java heap space` | Leak, or too much data at once | Heap dump, look at the largest owner |
| `GC overhead limit exceeded` | The collector, for example Parallel, needs over 98% of the time and frees under 2% of the heap | Same as above |
| `Metaspace` | Class loader leak, or very many generated classes | `jcmd <pid> VM.classloader_stats` |
| `Compressed class space` | Same, in a sub-area with 1 GB by default | Same as Metaspace |
| `Requested array size exceeds VM limit` | A size calculated wrongly | Find the allocation in the stack trace |
| `Cannot reserve ... bytes of direct buffer memory` | Direct buffers are not released | Check the buffer pool of the network library |
| `unable to create native thread` | Too many threads, or a system limit | Count threads with a thread dump |

**Can the program continue?** An `OutOfMemoryError` hits the thread that asked for memory at the wrong moment, not the guilty one. That thread may have been in the middle of an update. A pool thread may die quietly while the health check still says "ok". So many teams use `-XX:+ExitOnOutOfMemoryError` and let the platform restart the process.

**Heap dumps.** `-XX:+HeapDumpOnOutOfMemoryError` works for heap, metaspace and array size errors. It does not write a dump for direct buffers and native threads, since a heap dump would not explain them.

One case has no error at all: if the operating system kills the process, Java cannot react.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        int rows = Integer.MAX_VALUE;                  // for example a wrong value from a file header
        try {
            int[] report = new int[rows];
            System.out.println(report.length);
        } catch (OutOfMemoryError e) {
            System.out.println(e.getMessage());
        }
        System.out.println("small allocations still work: " + new int[10].length);
    }
}
```
```text
Requested array size exceeds VM limit
small allocations still work: 10
```

### Remember
- Read the text before you change a flag.
- The thread that fails is often not the cause.
- Write a heap dump and restart.

### Common wrong answers
- "Always increase -Xmx." For native threads this makes it worse, because less memory remains for stacks.
- "OutOfMemoryError cannot be caught." It can, as shown, but only a very local handling is sensible.

### Follow-ups
- **Why does an error with a wrong array size leave the heap intact?** The allocation is refused as a whole. Nothing was filled.
- **How can metaspace grow without redeployment?** Frameworks generate proxy classes, script engines compile scripts, and serializers create helpers. If this happens for each request, the number of classes never stops growing.

## How much memory does a Java object need?
id: object-size
level: advanced
type: concept

### Short answer
An object needs a header, its fields, and padding to a multiple of 8 bytes. In JDK 25 the header has 12 bytes by default, so an object with two `int` fields takes 24 bytes. References take 4 bytes with compressed oops, which works for heaps below about 32 GB. Java 25 offers compact headers of 8 bytes as an option.

### Explanation
**The header** contains the mark word (8 bytes: lock state, identity hash code, age for the collector) and a compressed class pointer (4 bytes). Arrays have 4 more bytes for the length.

These sizes were measured with JDK 25 on a 64-bit machine, in bytes:

| Object | Default | With `-XX:+UseCompactObjectHeaders` |
|---|---|---|
| `new Object()` | 16 | 8 |
| `Integer` | 16 | 16 |
| `Long` | 24 | 16 |
| Record with two `int` | 24 | 16 |
| `new int[1000]` | 4,016 | 4,016 |

**Field order.** The JVM sorts fields to avoid gaps, so the order in the source does not matter.

**The 32 GB limit.** Objects start at multiples of 8. A 32-bit reference can therefore address 4 billion × 8 bytes = 32 GB. With `-Xmx31g` the references have 4 bytes, with `-Xmx32g` they have 8. A heap of 34 GB can hold **less** than one of 31 GB. ZGC never uses compressed references.

**Why it matters.** An `ArrayList<Integer>` with a million different large numbers needs about 20 bytes for each: 4 for the reference and 16 for the object. An `int[]` needs 4. The array is also continuous in memory, so the processor reads it much faster.

Compact headers are a normal product flag since Java 25, and switched off by default. They were experimental in Java 24.

### Example
```java run varies
import java.lang.management.ManagementFactory;
import java.util.function.Supplier;

public class Main {
    record Point(int x, int y) {}
    static Object keep;                              // the objects must escape

    static void measure(String name, Supplier<Object> create) {
        var threads = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        create.get();                                // loads classes first
        long before = threads.getCurrentThreadAllocatedBytes();
        for (int i = 0; i < 1000; i++) keep = create.get();
        long bytes = threads.getCurrentThreadAllocatedBytes() - before;
        System.out.println(name + ": " + Math.round(bytes / 1000.0) + " bytes");
    }

    public static void main(String[] args) {
        measure("Object", Object::new);
        measure("Point", () -> new Point(1, 2));
        measure("Long", () -> Long.valueOf(99_999));
        measure("int[1000]", () -> new int[1000]);
    }
}
```

### Remember
- Header 12, fields, then round up to 8.
- Stay below 32 GB of heap, or go clearly above it.
- A list of boxed numbers needs about five times the memory of an `int[]`.

### Common wrong answers
- "A boolean field needs one bit." It needs a byte, and padding may add more.
- "More heap is always better." Crossing 32 GB makes every reference twice as large.

### Follow-ups
- **How do you measure the size of real objects?** With the JOL tool of OpenJDK, a class histogram, or a heap dump for whole structures.
- **Can you use compressed references above 32 GB?** Yes, with `-XX:ObjectAlignmentInBytes=16` up to about 64 GB. The larger alignment wastes memory in small objects.

## A Java container is killed with exit code 137, but the heap was never full. Why?
id: scenario-oom-killed
level: advanced
type: scenario

A service runs in Kubernetes with a memory limit of 1 GB and `-Xmx1g`. Every few days the pod restarts with the reason `OOMKilled`. The log has no `OutOfMemoryError`, and there is no heap dump. Monitoring shows at most 700 MB of used heap.

### Short answer
The limit applies to the whole process, not to the heap. Heap, metaspace, code cache, thread stacks and direct buffers together passed 1 GB, and the kernel killed the process. I would measure the parts with Native Memory Tracking, set the heap to about 60 to 75% of the limit, and limit the area that grows.

### Explanation
Exit code 137 is 128 + 9: signal 9, `SIGKILL`. The JVM cannot react to it, so there is no error and no dump.

**What needs memory besides the heap:**

| Part | Typical control |
|---|---|
| Metaspace | `-XX:MaxMetaspaceSize` |
| Code cache, up to 240 MB | `-XX:ReservedCodeCacheSize` |
| Thread stacks | Number of threads, `-Xss` |
| Direct buffers, by default allowed up to about the heap size | `-XX:MaxDirectMemorySize` |
| Data of the collector | Choice of the collector |
| Native libraries, memory allocator | Only visible from outside |

**Why "700 MB used" misleads.** Used heap is what living and dead objects occupy. The system counts the pages the heap has ever touched and not given back. With `-Xmx1g` that can reach the full 1 GB, even if 300 MB are free inside.

**Steps:**

1. Start with `-XX:NativeMemoryTracking=summary`. It slows the application down a little, so check the effect.
2. Take a baseline with `jcmd <pid> VM.native_memory baseline`, and later `summary.diff` to see what grows.
3. Replace `-Xmx1g` with `-XX:MaxRAMPercentage=65`, so that the heap follows the limit.
4. If the total from the tracking is much lower than the memory of the process, look for native libraries or fragmentation in the memory allocator.

Without any flag, the heap would be only 25% of the limit. The JVM reads container limits since Java 10, and version 2 of control groups since Java 15.

### Example
```java run varies
import java.lang.management.ManagementFactory;
import java.lang.management.BufferPoolMXBean;

public class Main {
    public static void main(String[] args) {
        var memory = ManagementFactory.getMemoryMXBean();
        long heap = memory.getHeapMemoryUsage().getCommitted();
        long other = memory.getNonHeapMemoryUsage().getCommitted();
        System.out.println("heap committed     " + heap / 1024 + " KB");
        System.out.println("non-heap committed " + other / 1024 + " KB");
        for (var pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) {
            System.out.println(pool.getName() + " buffers " + pool.getMemoryUsed() / 1024 + " KB");
        }
        System.out.println("threads " + ManagementFactory.getThreadMXBean().getThreadCount());
    }
}
```

### Remember
- 137 means killed from outside.
- The process is larger than the heap.
- Leave 25 to 40% of the limit for the rest, then measure.

### Common wrong answers
- "Set -Xmx equal to the container limit." This is the cause of the problem here.
- "It is a memory leak in Java objects." Then there would normally be an `OutOfMemoryError` at the heap limit first.

### Follow-ups
- **Should -Xms equal -Xmx?** In a container with a fixed limit it is often sensible. Problems then appear at the start and not at night. `-XX:+AlwaysPreTouch` makes the system provide the pages at once.
- **Why can many threads cause this?** Each platform thread has its own stack. The memory counts when it is touched, so a thousand deep stacks take much more than a thousand idle ones.

## Memory grows with every user session and never goes down. How do you find the leak?
id: scenario-listener-leak
level: advanced
type: scenario

An online shop gets slower every day. After each full collection, 30 MB more stay in the heap than the day before. The number of active sessions is constant. A restart helps for about a week.

### Short answer
Rising memory after full collections means that objects stay reachable. I would compare two heap dumps to see which class grows, then follow the path to the GC root. A typical result here is a listener: every session registers itself at a global event bus and is never removed. The fix is to unregister it when the session ends.

### Explanation
**1. Confirm that it is a leak.** Used heap always goes up and down. Only the value after a full or mixed collection counts. The GC log shows it.

**2. Compare.** `jcmd <pid> GC.class_histogram` twice, with some hours between them, shows which class grows. It is cheap compared with a dump. Growing `byte[]` and `String` say little, because they belong to somebody. Look for the first class of your own.

**3. Heap dump.** `jcmd <pid> GC.heap_dump` pauses the application while it writes, and the file contains personal data. Take the instance out of traffic first, and protect the file.

**4. Follow the owner.** In Eclipse MAT, open the dominator tree, choose the class and ask for the path to GC roots without weak and soft references. Here: `CartView` ← `ArrayList` ← `PriceBus.listeners` ← static field.

**5. Repair the cause.** Unregister in the code that ends the session. A registration that returns an `AutoCloseable` makes this hard to forget. Weak references for listeners are possible, but a lambda that nobody else holds then disappears too early.

**Other common owners:** `ThreadLocal` values in pool threads, tasks scheduled with a pool and never cancelled, inner classes that hold their outer object, and connection or stream objects that were never closed.

Java Flight Recorder can also collect samples of old objects with the place of their allocation. This works in production at low cost.

### Example
```java run
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.IntConsumer;

public class Main {
    interface Registration extends AutoCloseable { @Override void close(); }

    static final class PriceBus {
        private final List<IntConsumer> listeners = new CopyOnWriteArrayList<>();
        Registration register(IntConsumer listener) {
            listeners.add(listener);
            return () -> listeners.remove(listener);
        }
        void publish(int cents) { listeners.forEach(l -> l.accept(cents)); }
    }

    public static void main(String[] args) {
        var bus = new PriceBus();
        for (int session = 0; session < 1_000; session++) {
            byte[] cart = new byte[1_000];                       // kept alive by the lambda
            bus.register(cents -> cart[0]++);                    // the leak: result is ignored
        }
        System.out.println("listeners after 1000 sessions: " + bus.listeners.size());

        bus.listeners.clear();
        for (int session = 0; session < 1_000; session++) {
            byte[] cart = new byte[1_000];
            try (Registration r = bus.register(cents -> cart[0]++)) {
                bus.publish(1999);
            }
        }
        System.out.println("listeners with close: " + bus.listeners.size());
    }
}
```
```text
listeners after 1000 sessions: 1000
listeners with close: 0
```

### Remember
- Compare memory **after** collections, not in between.
- Find the class that grows, then its path to a root.
- Everything that is registered needs a place where it is removed.

### Common wrong answers
- "The collector is configured badly." It works correctly. The objects are reachable.
- "The class with the most bytes is the leak." That is nearly always `byte[]`. Ask who holds it.

### Follow-ups
- **What is the difference between shallow and retained size in this case?** The listener itself is tiny. Its retained size includes the cart it keeps alive, so sort by retained size.
- **How do you prevent this in the future?** Watch the memory after collection as a metric, and add a load test that opens and closes many sessions.

## Metaspace grows after every redeployment. What holds the old classes?
id: scenario-metaspace
level: advanced
type: scenario

An application server runs several web applications. After about ten redeployments of one application without a restart, it fails with `OutOfMemoryError: Metaspace`. The heap has enough free space.

### Short answer
Class data is freed only when the class loader of the old application is unreachable. One single object that is still referenced from outside keeps the loader and all its classes. Typical causes are running threads, `ThreadLocal` values in server threads, registered JDBC drivers and shutdown hooks. I would find the old loader in a heap dump and follow its path to a root.

### Explanation
The chain is always the same: object → its class → the class loader → **all** classes of the application. So one forgotten object of 16 bytes can keep many megabytes of metaspace.

```diagram flow Why one object keeps a whole application
server thread -> ThreadLocal value -> class of the old application -> old class loader -> all old classes
```

**Find it:**

1. `jcmd <pid> VM.classloader_stats` lists the loaders with their number of classes. Several loaders of the same application prove the leak.
2. Take a heap dump and search for the class of the loader, for example the web application loader of the server.
3. Ask for the shortest path to a GC root of an old one.

**Typical holders and their fixes:**

| Holder | Fix |
|---|---|
| A thread or timer started by the application | Stop it when the application stops |
| `ThreadLocal` in a pool thread of the server | `remove()` in `finally` |
| `DriverManager` with a driver of the application | Deregister it, or put the driver in the server |
| Shutdown hook, or a listener in a shared library | Remove it at the end |

**Setting `-XX:MaxMetaspaceSize` is no repair.** It is still useful: without a limit, the leak takes the memory of the whole machine.

The simplest protection is the modern way of deployment: one process for each application, and a new process for each version. Then the operating system frees everything.

The same error without redeployment points to generated classes, for example a new script engine or proxy for each request.

### Example
```java
class AppLifecycle implements AutoCloseable {
    private final ScheduledExecutorService jobs = Executors.newSingleThreadScheduledExecutor();
    private final Thread hook = new Thread(() -> System.out.println("server stops"));

    void start() { Runtime.getRuntime().addShutdownHook(hook); }

    @Override public void close() {                      // called when the application is removed
        jobs.shutdownNow();                              // otherwise the thread holds the loader
        Runtime.getRuntime().removeShutdownHook(hook);
    }
}
```

### Remember
- Classes disappear only together with their loader.
- One reference is enough to keep everything.
- `VM.classloader_stats` shows the leak in a minute.

### Common wrong answers
- "Increase the heap." Metaspace is outside of it.
- "Static fields are the cause." Static fields of the old application are only reachable through its loader. Something outside must hold the loader first.

### Follow-ups
- **When does the JVM collect metaspace?** When its use reaches an internal limit that grows over time, a collection is started that can unload classes. G1 also unloads classes after concurrent marking.
- **Why does PermGen no longer appear in this error?** Java 8 replaced it. The old message was "PermGen space", with a small fixed limit by default.

## A service has pauses of several seconds. How do you use the GC log?
id: scenario-gc-pauses
level: advanced
type: scenario

A service with an 8 GB heap and G1 normally answers in 40 ms. A few times a day, all requests take 3 to 5 seconds at the same moment. The processor load is normal before it happens.

### Short answer
First I check whether the pauses are garbage collections at all, by comparing the times in the GC log with the slow requests. If I find `Pause Full` or `Evacuation Failure`, I look at the heap before and after, and at the cause in brackets. Then I repair the reason: a leak, a heap that is too small, or large arrays. If the log shows no pause, I check safepoints and the machine.

### Explanation
**Switch the log on.** `-Xlog:gc*,safepoint:file=gc.log:time,uptime,level,tags:filecount=5,filesize=20M`. It costs very little, so it should always run.

**Read one line.** `GC(812) Pause Young (Normal) (G1 Evacuation Pause) 6012M->2210M(8192M) 38.120ms` means: collection 812, 6,012 MB used before, 2,210 MB after, 8,192 MB heap size, 38 ms pause.

**What different patterns say:**

| In the log | Likely reason | Answer |
|---|---|---|
| `Pause Full`, memory stays high after it | Leak, or heap too small | Heap dump, then decide |
| `Pause Full`, memory low after it | Garbage appeared faster than G1 worked | More heap, or start marking earlier |
| `G1 Humongous Allocation` very often | Large arrays | Process data in parts, or larger regions |
| `Pause Full (System.gc())` | Somebody calls it | Find the library |
| Young pauses grow slowly | More and more survivors | Look at what lives too long |

**If the GC log is innocent:** for some operations all threads must reach a *safepoint*. The safepoint log shows how long this took. Other candidates are swapping, a processor limit of the container (throttling), and slow disks. A sign of throttling or swapping is a pause with little processor time but a long real time in the `User=... Sys=... Real=...` line.

Only then change flags, one at a time. A switch to ZGC is reasonable if living data is really large and pauses must be short. It does not repair a leak.

### Example
```java
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// "GC(812) Pause Young (Normal) (G1 Evacuation Pause) 6012M->2210M(8192M) 38.120ms"
static final Pattern PAUSE =
    Pattern.compile("GC\\((\\d+)\\) (Pause .+?) (\\d+)M->(\\d+)M\\((\\d+)M\\) ([\\d.]+)ms");

static Optional<String> longPause(String line, double limitMs) {
    Matcher m = PAUSE.matcher(line);
    if (!m.find() || Double.parseDouble(m.group(6)) < limitMs) return Optional.empty();
    return Optional.of(m.group(2) + " took " + m.group(6) + " ms, " + m.group(4) + " MB still used");
}
```

### Remember
- First prove that the pause is a collection.
- Memory **after** a full collection separates "leak" from "too slow".
- One change, then a new measurement.

### Common wrong answers
- "Lower MaxGCPauseMillis." That influences young and mixed pauses, not a full collection. It can even make full ones more likely.
- "A bigger heap always gives longer pauses." Young pauses depend on survivors. A bigger heap often makes full collections rarer.

### Follow-ups
- **What is a safepoint?** A state in which all Java threads are stopped at a known position. The JVM needs it for pauses of the collector, for some deoptimizations and for thread dumps.
- **What is the allocation rate?** The amount of memory for new objects per second. It decides how often young collections happen, and a profiler such as Flight Recorder shows the code behind it.

## One Java process uses 100% of a processor. How do you find the code?
id: scenario-cpu
level: intermediate
type: scenario

After a release, one instance of a service permanently uses one full processor core. Requests still work but are slower. No errors are logged.

### Short answer
I take three thread dumps some seconds apart with `jcmd <pid> Thread.print` and look for a thread that is runnable in the same method each time. The dump also shows the processor time of each thread. If the busy thread belongs to the garbage collector, it is a memory problem instead. For a more exact picture, I record a minute with Flight Recorder.

### Explanation
**Step 1: which thread?** On Linux, `top -H -p <pid>` shows the threads with their ids. In the thread dump, this id is the value `nid`. In JDK 25 it is a decimal number. Older versions print it in hexadecimal. Current dumps also contain `cpu=` and `elapsed=` for each thread, so you can compare two dumps directly.

**Step 2: what is it doing?** One dump is only a photo. If a thread is in `OrderMatcher.find` in three of three dumps, you have a strong hint. Usual reasons:

- An endless loop with a wrong exit condition
- A loop that polls a queue without waiting
- A regular expression that needs exponential time for a certain text
- A very large data set and an algorithm with O(n²)

**Step 3: or the JVM itself?** Threads such as `GC Thread#0` or `G1 Conc#0` on top mean that the collector works permanently. Then look at the heap. `C2 CompilerThread0` is normal for some minutes after a start.

**If the dump shows waiting threads instead,** the problem is another one: `BLOCKED` threads wait for a lock, and the dump names the owner. A real deadlock is reported at the end of the dump.

**Virtual threads** are not listed by `Thread.print`. Use `jcmd <pid> Thread.dump_to_file -format=json threads.json`.

A profiler is the exact tool: `jcmd <pid> JFR.start duration=60s filename=cpu.jfr`, then open the file in JDK Mission Control.

### Example
```java run varies
import java.lang.management.ManagementFactory;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        Thread busy = new Thread(() -> { while (!Thread.currentThread().isInterrupted()) { } }, "price-sync");
        busy.start();
        Thread.sleep(200);
        var threads = ManagementFactory.getThreadMXBean();
        for (long id : threads.getAllThreadIds()) {
            var info = threads.getThreadInfo(id);
            long ms = threads.getThreadCpuTime(id) / 1_000_000;
            if (info != null && ms > 50) System.out.println(info.getThreadName() + " used " + ms + " ms");
        }
        busy.interrupt();
        busy.join();
    }
}
```

### Remember
- Several dumps, not one.
- Match the thread id of the system with `nid`.
- Busy GC threads mean a memory problem.

### Common wrong answers
- "RUNNABLE means the thread is calculating." A thread that waits for data from a socket is also shown as `RUNNABLE`.
- "Restart it first." Then the evidence is gone. A dump takes only seconds.

### Follow-ups
- **Is it safe to take a thread dump in production?** Yes. It stops the application only for a short moment.
- **Why do sampling profilers sometimes show the wrong line?** Some can look at threads only at safepoints. Flight Recorder and async-profiler do not have this limit.

## What does this program print? When a class is initialized
id: output-class-init
level: intermediate
type: output

```java
public class Main {
    static class Config {
        static final int MAX = 10;
        static final Integer LIMIT = 20;
        static { System.out.println("Config"); }
    }
    static class Base {
        static int count = 1;
        static { System.out.println("Base"); }
    }
    static class Child extends Base {
        static { System.out.println("Child"); }
    }

    public static void main(String[] args) {
        System.out.println(Config.MAX);
        System.out.println(Child.count);
        System.out.println(new Child[2].length);
        System.out.println(Config.LIMIT);
        new Child();
    }
}
```

### Short answer
It prints `10`, `Base`, `1`, `2`, `Config`, `20`, `Child`. The constant `MAX` does not initialize its class. `Child.count` initializes only `Base`, which declares the field. The array creates no `Child`. `LIMIT` is not a compile-time constant, because its type is `Integer`.

### Explanation
A class is initialized at its first active use. These are: creating an object, calling a static method, reading or writing a static field that is not a constant variable, `Class.forName(name)`, and initialization of a subclass. The class with `main` is also initialized at the start.

Line by line:

1. `Config.MAX` is `static final`, has a primitive type and a constant value. The compiler writes 10 directly into `Main`.
2. `Child.count` is a field of `Base`. The rule says: only the class that **declares** the field is initialized. "Child" is not printed.
3. `new Child[2]` creates an array of references. No `Child` object is created, so nothing is initialized.
4. `Integer` is not a primitive type or `String`. The value comes from boxing at run time, so the field is read, and `Config` is initialized first.
5. `new Child()` initializes `Child`. `Base` is already done and is not repeated.

**Practical consequence of the first point:** if `MAX` changes in a library and you only replace the library, your old class files still contain 10. All users must be compiled again.

### Example
```java run
public class Main {
    static class Config {
        static final int MAX = 10;
        static final Integer LIMIT = 20;
        static { System.out.println("Config"); }
    }
    static class Base {
        static int count = 1;
        static { System.out.println("Base"); }
    }
    static class Child extends Base {
        static { System.out.println("Child"); }
    }

    public static void main(String[] args) {
        System.out.println(Config.MAX);
        System.out.println(Child.count);
        System.out.println(new Child[2].length);
        System.out.println(Config.LIMIT);
        new Child();
    }
}
```
```text
10
Base
1
2
Config
20
Child
```

### Remember
- Compile-time constants are copied into the using class.
- The declaring class is initialized, not the one you wrote.
- A superclass is initialized before its subclass.

### Common wrong answers
- "Every mention of a class initializes it." Constants, class literals and arrays do not.
- "static final fields are always constants." Only primitive types and `String` with a constant expression are.

### Follow-ups
- **How does the lazy holder singleton use this?** The instance is in a nested class that is initialized only when `getInstance` reads its field. The JVM makes sure that this happens once, also with many threads.
- **Does initializing a class initialize its interfaces?** Only an interface that has default methods. Other interfaces are initialized when one of their non-constant fields is used.

## What does this program print? The class loader of five types
id: output-class-loaders
level: advanced
type: output

The program is started with `java -cp . Main`.

```java
import java.sql.Timestamp;

public class Main {
    static String loader(Class<?> type) {
        ClassLoader l = type.getClassLoader();
        return l == null ? "bootstrap" : l.getName();
    }
    public static void main(String[] args) {
        System.out.println(loader(String.class));
        System.out.println(loader(Timestamp.class));
        System.out.println(loader(Main.class));
        System.out.println(loader(Main[].class) + " " + loader(int.class));
        System.out.println(Main.class.getClassLoader().getParent().getParent());
    }
}
```

### Short answer
It prints `bootstrap`, `platform`, `app`, then `app bootstrap`, then `null`. Core classes come from the bootstrap loader, which Java code sees as `null`. `java.sql` belongs to the platform loader, and my own classes to the application loader.

### Explanation
A running program has three built-in loaders:

- The **bootstrap** loader is part of the JVM and loads `java.base` and some other core modules. It is no Java object, so `getClassLoader()` returns `null`.
- The **platform** loader loads other modules of the JDK, such as `java.sql`.
- The **app** loader loads your class path and module path.

An array class is created by the JVM, not loaded from a file. It reports the loader of its element type, so `Main[]` gives `app`. A primitive type such as `int` has no loader and also gives `null`. The helper method therefore prints `bootstrap` for it, although nothing loaded it.

The last line walks up: app, then platform, then `null` for bootstrap.

This has a practical side. Libraries that call `type.getClassLoader().getResource(...)` fail with a `NullPointerException` for JDK classes. Up to Java 8 there was an extension loader in place of the platform loader, and the application loader could be cast to `URLClassLoader`. Code with that cast fails since Java 9.

### Example
```java run
import java.sql.Timestamp;

public class Main {
    static String loader(Class<?> type) {
        ClassLoader l = type.getClassLoader();
        return l == null ? "bootstrap" : l.getName();
    }
    public static void main(String[] args) {
        System.out.println(loader(String.class));
        System.out.println(loader(Timestamp.class));
        System.out.println(loader(Main.class));
        System.out.println(loader(Main[].class) + " " + loader(int.class));
        System.out.println(Main.class.getClassLoader().getParent().getParent());
    }
}
```
```text
bootstrap
platform
app
app bootstrap
null
```

### Remember
- `null` from `getClassLoader()` means bootstrap or a primitive type.
- Arrays report the loader of their element type.
- The application loader is no `URLClassLoader` since Java 9.

### Common wrong answers
- "All JDK classes come from the bootstrap loader." Modules such as `java.sql` come from the platform loader.
- "`getParent()` never returns null." It does when the parent is the bootstrap loader.

### Follow-ups
- **Which loader does a web application use?** Its own one, created by the server, so that two applications can use different versions of a library.
- **What is the context class loader?** A loader stored in the thread. Frameworks in a parent loader use it to find classes of the application.

## What does this program print? Recursion without an end
id: output-stack-overflow
level: basic
type: output

```java
public class Main {
    static int calls = 0;

    static void next() {
        calls++;
        next();
    }

    public static void main(String[] args) {
        try {
            next();
        } catch (StackOverflowError e) {
            System.out.println("caught " + (e.getMessage() == null) + " " + (calls > 1000));
        }
        System.out.println(e(3));
    }

    static int e(int n) { return n == 0 ? 1 : n * e(n - 1); }
}
```

### Short answer
It prints `caught true true` and then `6`. Each call needs a frame, and the stack has a fixed maximum size. The JVM throws a `StackOverflowError` without a message. After it is caught, the frames are gone and the program continues normally.

### Explanation
Java does not turn a call at the end of a method into a loop. So each recursion level uses its own frame, even here, where nothing remains to be done after the call.

**How deep can it go?** This is not fixed. It depends on the stack size (`-Xss`), the number of local variables, and whether the code is interpreted or compiled. The same program reaches different depths in different runs. With simple methods, expect some thousands to tens of thousands of levels with the default size.

**Is it safe to catch it?** It is an `Error`, so normal code should not. The stack itself is fine after unwinding. But the error can appear at **any** call, also in the middle of an update of a library object, which may then be inconsistent.

**Real causes** are rarely so obvious: `toString` or `hashCode` of two entities that refer to each other, JSON conversion of such a pair, a getter that calls itself by mistake, or a very deep data structure such as a long linked chain of nodes.

The stack trace holds at most 1,024 lines by default (`-XX:MaxJavaStackTraceDepth`), so the beginning of the recursion may be missing. The repeating part is what you need.

### Example
```java run
public class Main {
    static int calls = 0;

    static void next() {
        calls++;
        next();
    }

    public static void main(String[] args) {
        try {
            next();
        } catch (StackOverflowError e) {
            System.out.println("caught " + (e.getMessage() == null) + " " + (calls > 1000));
        }
        System.out.println(e(3));
    }

    static int e(int n) { return n == 0 ? 1 : n * e(n - 1); }
}
```
```text
caught true true
6
```

### Remember
- One frame for each call that has not returned.
- The possible depth is not a constant.
- Look for the repeating lines in the stack trace.

### Common wrong answers
- "It ends with an OutOfMemoryError." The heap is not involved. A thread that cannot get a stack at its creation is a different case.
- "The program ends after a StackOverflowError." Only if nobody catches it, and even then only this thread ends.

### Follow-ups
- **How do you repair a recursion that is correct but too deep?** Use a loop and keep the open work in an `ArrayDeque`. The heap has much more space than a thread stack.
- **Does -Xss apply to the main thread?** With the normal `java` launcher yes, because it runs `main` in a new thread with this size. For your own threads, a constructor of `Thread` accepts a size too.

## Load two versions of the same class with a custom ClassLoader
id: coding-class-loader
level: advanced
type: coding

A shop system supports plugins. Two plugins may contain a class with the same name. Write a class loader that defines a given class itself instead of asking its parent. Show that two loaders create two independent classes.

- both classes have the same name, but `a == b` is `false`
- static fields are separate: counting in one does not change the other
- an object of a plugin class is not an instance of the class known to `Main`

### Short answer
I extend `ClassLoader` and override `loadClass`, so that the plugin class is defined from its bytes in this loader. All other classes go to the parent. The JVM identifies a class by name and defining loader, so each plugin gets its own class with its own static fields.

### Explanation
**Which method to override?** Normally only `findClass`. Then the parent is asked first, which is the safe standard. Here the parent also knows the class, so parent-first would always return the parent's version. Changing the order requires `loadClass`.

**Details an interviewer checks:**

- `getClassLoadingLock(name)` protects against two threads that define the same class at the same time.
- `findLoadedClass(name)` must come first. Defining the same name twice in one loader throws a `LinkageError`.
- Everything except the plugin's own classes goes to the parent. The JVM even forbids defining classes in `java.*` packages.

**How do host and plugin talk to each other?** Through an interface that is loaded by the **parent** and therefore shared. In the example this is `Runnable`. If the plugin brought its own copy of the interface, a cast would fail with the confusing message that a class cannot be cast to itself.

**Unloading.** When no object, class or thread of a plugin is reachable, the loader and its classes can be collected. This is the only way to unload a class.

In real projects, use `URLClassLoader` for a JAR file, or module layers.

### Solution
```java run
import java.io.IOException;
import java.io.InputStream;

public class Main {
    public static class Plugin implements Runnable {
        static int runs = 0;
        @Override public void run() { runs++; System.out.println("run " + runs); }
    }

    static final class PluginLoader extends ClassLoader {
        private final String own;
        PluginLoader(String own) { super(Main.class.getClassLoader()); this.own = own; }

        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.equals(own)) return super.loadClass(name, resolve);
            synchronized (getClassLoadingLock(name)) {
                Class<?> known = findLoadedClass(name);
                if (known != null) return known;
                try (InputStream in = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                    if (in == null) throw new ClassNotFoundException(name);
                    byte[] bytes = in.readAllBytes();
                    return defineClass(name, bytes, 0, bytes.length);
                } catch (IOException e) {
                    throw new ClassNotFoundException(name, e);
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        String name = Plugin.class.getName();
        Class<?> a = new PluginLoader(name).loadClass(name);
        Class<?> b = new PluginLoader(name).loadClass(name);
        System.out.println(a.getName().equals(b.getName()) + " " + (a == b));

        Runnable first = (Runnable) a.getConstructor().newInstance();
        Runnable second = (Runnable) b.getConstructor().newInstance();
        first.run();
        first.run();
        second.run();
        System.out.println(first instanceof Plugin);
        System.out.println(a.getClassLoader() instanceof PluginLoader);
    }
}
```
```text
true false
run 1
run 2
run 1
false
true
```

### Remember
- Name plus defining loader is the identity of a class.
- Override `findClass` normally, `loadClass` only to change the order.
- Shared interfaces must come from a common parent.

### Common wrong answers
- "Two classes with the same name are not possible in one JVM." They are, with two loaders.
- "Static means once for each JVM." It means once for each class, and so once for each loader.

### Follow-ups
- **Why did the instanceof check not even fail to compile?** The compiler only sees `Runnable` and `Plugin`, and this check is legal. At run time the object belongs to another class with the same name.
- **What is the context class loader for?** Code in a parent loader, for example a service search in the JDK, can find classes of the application through the loader stored in the current thread.

## Write a deadlock detector with ThreadMXBean
id: coding-deadlock-detector
level: intermediate
type: coding

Write a method `List<String> deadlocks()` that returns one line for each thread in a deadlock, in the form `thread waits for owner`, sorted by name. Without a deadlock the list is empty. Test it with two transfers that lock two accounts in opposite order.

- no deadlock: `[]`
- transfer A→B and transfer B→A at the same moment: two lines, each naming the other thread

### Short answer
The JVM can find deadlocks itself. `ThreadMXBean.findDeadlockedThreads()` returns the ids of threads that wait for each other in a circle, or `null`. For each id I read the `ThreadInfo`, which contains the thread name and the owner of the lock. This works for `synchronized` and for `ReentrantLock`.

### Explanation
The method follows the relation "thread waits for lock, lock belongs to thread" and looks for circles. It is the same information that a thread dump prints at its end.

**Points to mention:**

- **Two methods exist.** `findMonitorDeadlockedThreads` knows only `synchronized`. `findDeadlockedThreads` also finds locks such as `ReentrantLock`, which know their owner.
- **`null` means none.** Forgetting this gives a `NullPointerException` in the healthy case.
- **`getThreadInfo` can return `null`** for a thread that has ended meanwhile.
- **Not everything is found.** A `Semaphore` or a latch has no owner, so waiting for each other through them stays invisible. The same applies to a pool whose tasks wait for tasks in its queue. Virtual threads are not included either.

**What do you do with the result?** Log it and raise an alarm. The threads cannot be freed from outside if they use `synchronized`, so usually only a restart helps. The real repair is a fixed order for all locks, for example by account number.

In the test, a latch makes sure that both threads hold their first lock. So the deadlock happens every time. The threads are daemons, otherwise the program would never end.

### Solution
```java run
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;

public class Main {
    static List<String> deadlocks() {
        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        long[] ids = threads.findDeadlockedThreads();
        if (ids == null) return List.of();
        return Arrays.stream(threads.getThreadInfo(ids))
            .filter(Objects::nonNull)
            .map((ThreadInfo t) -> t.getThreadName() + " waits for " + t.getLockOwnerName())
            .sorted()
            .toList();
    }

    static Thread transfer(String name, Object from, Object to, CountDownLatch bothHoldOne) {
        Thread t = new Thread(() -> {
            synchronized (from) {
                bothHoldOne.countDown();
                try { bothHoldOne.await(); } catch (InterruptedException e) { return; }
                synchronized (to) { System.out.println("never printed"); }
            }
        }, name);
        t.setDaemon(true);
        t.start();
        return t;
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println(deadlocks());
        Object accountA = new Object();
        Object accountB = new Object();
        var bothHoldOne = new CountDownLatch(2);
        transfer("transfer-1", accountA, accountB, bothHoldOne);
        transfer("transfer-2", accountB, accountA, bothHoldOne);
        while (deadlocks().size() < 2) Thread.sleep(10);
        deadlocks().forEach(System.out::println);
    }
}
```
```text
[]
transfer-1 waits for transfer-2
transfer-2 waits for transfer-1
```

### Remember
- `findDeadlockedThreads` returns `null` when all is well.
- Only locks with an owner can be analyzed.
- Prevent deadlocks with one order for all locks.

### Common wrong answers
- "The JVM resolves deadlocks automatically." It can show them, but it never frees a thread.
- "Threads in state BLOCKED are deadlocked." Most of them only wait for a moment. A deadlock needs a circle.

### Follow-ups
- **How do you get the stack traces too?** Call `getThreadInfo(ids, true, true)`. It adds the stack, the held monitors and the owned locks.
- **How expensive is the check?** It has to stop the threads for a short time, so run it perhaps once a minute and not for each request.
