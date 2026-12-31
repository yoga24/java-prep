---
title: JVM internals
day: 11
minutes: 70
summary: Explain how the JVM loads, runs and optimizes code, how it manages memory, and how to find the cause of memory and pause problems.
---
## In simple words

You write Java source code. The compiler `javac` turns it into **bytecode**, a language for an imaginary machine. The **Java Virtual Machine** (JVM) is the program that plays this machine. It exists for each operating system, so the same bytecode runs everywhere.

The JVM does three big jobs:

1. **It loads classes** when they are needed, checks them and prepares them.
2. **It runs the code.** First it reads the bytecode step by step. Parts that run often are translated into fast machine code while the program is running.
3. **It manages memory.** You create objects, and the **garbage collector** removes those that the program can no longer reach.

Think of a large hotel. The guests are objects, and the building is the heap. You never ask a guest to leave. A cleaning team checks which rooms are still in use and frees the others. If somebody keeps a key for a room and forgets it, the room stays reserved. This is a memory leak in Java: the object is useless, but a reference still points to it.

## In detail

### Memory areas

```diagram layers Memory of a Java process
Heap: all objects and arrays, shared by all threads, cleaned by the garbage collector
Metaspace: class data and methods, shared, outside the heap
Code cache: machine code made by the JIT compilers, shared, outside the heap
Thread stacks: one for each platform thread, a frame for each method call
Direct buffers and other native memory: used by NIO, by the collector and by libraries
```

A **stack frame** holds the parameters, the local variables and the intermediate values of one method call. It disappears when the method returns. A local variable of type `Order` is only a reference. The order itself is on the heap.

The limits are separate, and this explains many production problems:

| Area | Flag | Default in JDK 25 |
|---|---|---|
| Heap, maximum | `-Xmx` or `-XX:MaxRAMPercentage` | 25% of the memory |
| Heap, start | `-Xms` or `-XX:InitialRAMPercentage` | About 1.6% of the memory |
| Stack of a thread | `-Xss` | Depends on the platform, 1 MB on Linux x64 |
| Metaspace | `-XX:MaxMetaspaceSize` | No limit |
| Code cache | `-XX:ReservedCodeCacheSize` | 240 MB |
| Direct buffers | `-XX:MaxDirectMemorySize` | About the maximum heap size |

### Class loading

A class is loaded when it is first needed. Three class loaders work together: **bootstrap** (core classes), **platform** (other JDK modules) and **application** (your class path). A loader first asks its parent. So an application cannot replace `java.lang.String` with its own version.

### Running code

The interpreter starts at once but is slow. Two **JIT compilers** (just in time) take over hot methods: C1 compiles quickly, C2 compiles more slowly but optimizes strongly. C2 uses facts collected while the program runs, for example "this call always reaches the same method".

### Garbage collection

An object is alive if a chain of references leads to it from a **GC root**: a local variable of a running method, a static field, a running thread, a reference held by native code. Everything else is garbage, even if garbage objects point to each other.

Most objects die young. Collectors use this: they keep new objects in a **young generation** that is cleaned often and cheaply. Objects that survive several collections move to the **old generation**.

## Internal working

### From class file to ready class

```diagram flow Life of a class
load the bytes -> verify -> prepare static fields with 0 or null -> resolve references -> initialize
initialize -[success]-> class is ready
initialize -[exception]-> class is unusable
```

- **Verify** checks that the bytecode cannot break the JVM, for example by reading an `int` as a reference.
- **Prepare** creates static fields with default values.
- **Initialize** runs static initializers and `static {}` blocks from top to bottom. It happens at the first active use: a new object, a static method, or a static field that is not a compile-time constant. The JVM guarantees that only one thread does it.

If the initializer throws, the first user gets `ExceptionInInitializerError`, and every later user gets `NoClassDefFoundError`.

### Tiered compilation

```diagram flow A method becomes hot
interpreter -[about 200 calls]-> C1 code with counters
C1 code with counters -[about 5,000 calls]-> C2 code
C2 code -[an assumption was wrong]-> interpreter
```

Loops count too, so a method with a long loop can be replaced while it is still running (on-stack replacement). When an assumption of C2 fails, for example because a second implementation of an interface is loaded, the JVM throws the machine code away and continues in the interpreter. This is called **deoptimization** and is normal.

The most important optimization is **inlining**: the body of a small method is copied to the place of the call. After that, others become possible, such as **escape analysis**: an object that never leaves the method needs no memory on the heap.

### Allocation and a young collection

Each thread gets a private piece of the young generation, a **TLAB**. Creating an object usually means moving a pointer forward in it. No lock is needed.

```diagram cells G1 divides the heap into regions of equal size
heap | Eden | Eden | Survivor | Old | *Humongous* | free | Old | Eden
```

When Eden is full, G1 pauses the application threads and copies the living objects into survivor or old regions. The old copies are not cleaned one by one. The complete region is simply free again. The work depends on what **survives**, not on the amount of garbage. This is why many short-lived objects are cheap.

An object of at least half a region is **humongous** and gets its own regions. When the old part reaches a limit, 45% of the heap at the start, G1 marks living objects while the application runs. Then it cleans the regions with the most garbage first. That is where the name "Garbage First" comes from.

### What an object costs

An object has a header, its fields, and padding up to a multiple of 8 bytes. In JDK 25 the header has 12 bytes by default, arrays have 4 more for the length. References take 4 bytes as long as the heap is smaller than about 32 GB (**compressed oops**), otherwise 8.

## Real-world examples

- **A web service in a container** with a memory limit of 1 GB. The heap may use only a part of it. The rest is needed for stacks, metaspace, code cache and buffers.
- **A batch job at night.** Total time matters, pauses do not. The Parallel collector is a good choice.
- **A trading screen or a game server.** A pause of 200 ms is visible to users. ZGC keeps pauses very short and needs more processor time and memory for this.
- **An application server with several applications.** Each application has its own class loader, so two of them can use different versions of the same library.
- **Slow first requests after a deployment.** The code still runs in the interpreter. Teams warm up the instance before it gets traffic.

## Code walkthrough

This program makes class initialization, class loaders, unreachable objects and memory numbers visible.

```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static class PriceTable {
        static final int VERSION = 3;                    // compile-time constant
        static final List<Integer> PRICES = new ArrayList<>(List.of(10, 20));
        static { System.out.println("PriceTable is initialized"); }
    }

    static class Node { Node partner; }

    static int depth(int n) { return n == 0 ? 0 : 1 + depth(n - 1); }

    public static void main(String[] args) throws Exception {
        System.out.println("version " + PriceTable.VERSION);
        System.out.println("class literal " + PriceTable.class.getSimpleName());
        System.out.println("prices " + PriceTable.PRICES);

        System.out.println(String.class.getClassLoader());
        System.out.println(Main.class.getClassLoader() == ClassLoader.getSystemClassLoader());

        Node a = new Node();
        Node b = new Node();
        a.partner = b;
        b.partner = a;
        a = null;
        b = null;                                        // both are garbage now

        System.out.println("frames " + depth(1_000));
        Runtime jvm = Runtime.getRuntime();
        long used = jvm.totalMemory() - jvm.freeMemory();
        System.out.println(used > 0 && used <= jvm.maxMemory());
    }
}
```

```text
version 3
class literal PriceTable
PriceTable is initialized
prices [10, 20]
null
true
frames 1000
true
```

1. `VERSION` is a compile-time constant. The compiler copied the 3 into `Main`, so the class is not even needed.
2. `PriceTable.class` loads the class but does not initialize it.
3. `PRICES` is a static field with a calculated value. Reading it starts the initialization, and the message appears.
4. `String` comes from the bootstrap loader, which Java shows as `null`. `Main` comes from the application loader.
5. `a` and `b` point to each other but cannot be reached from any root. The collector may remove both. It does not count references.
6. `depth(1_000)` needs about 1,000 frames on the stack at the same time. A much larger number would end with a `StackOverflowError`.
7. `totalMemory` is the current heap, `maxMemory` the limit, and `freeMemory` the unused part of the current heap.

## Advantages and disadvantages

| The JVM gives you | The price |
|---|---|
| No manual `free`, so no use of freed memory | Pauses or extra processor work for the collector |
| Machine code optimized for the real behavior | Slow start until the hot code is compiled |
| The same program on every platform | More basic memory than a native program |
| Very good tools for diagnosis in production | Many flags, and wrong ones make it worse |

If the start time is the main problem, there are two directions. An **AOT cache** stores loaded classes and, since Java 25, also profiles from a training run (`-XX:AOTCacheOutput=app.aot`, then `-XX:AOTCache=app.aot`). A **native image** with GraalVM compiles everything before the start, but restricts dynamic features such as reflection.

## Comparison

| Collector | Flag | Pauses | Good for |
|---|---|---|---|
| Serial | `-XX:+UseSerialGC` | Everything stops, one thread | Small heaps, one processor |
| Parallel | `-XX:+UseParallelGC` | Everything stops, many threads | Batch jobs, highest throughput |
| G1 | Default since Java 9 | Short, with a goal of 200 ms | Most services |
| ZGC | `-XX:+UseZGC` | Usually below 1 ms, independent of the heap size | Low latency, very large heaps |
| Shenandoah | `-XX:+UseShenandoahGC` | Very short | Low latency. Not in Oracle's JDK builds |

CMS was removed in Java 14. In a container with one processor or less than about 1.8 GB of memory, JDK 25 chooses Serial by itself and not G1.

| | Heap | Stack |
|---|---|---|
| Contains | Objects and arrays | Frames with local variables |
| Visible to | All threads | One thread |
| Freed by | Garbage collector | Return of the method |
| Error when full | `OutOfMemoryError` | `StackOverflowError` |

| Reference | Object may be removed | Typical use |
|---|---|---|
| Strong | Never while reachable | Normal variables |
| Soft | When memory gets short | Simple caches, with care |
| Weak | At the next collection that notices it | Extra data for an object of somebody else |
| Phantom | Object is already gone for the program | Cleanup of native resources |

## Common mistakes

- **Setting `-Xmx` to the memory limit of the container.** The process needs more than the heap and is killed.
- **Calling `System.gc()`** to solve a memory problem. A leak stays, and the application gets a full pause.
- **Raising the heap when Metaspace or direct memory is full.** Read the text behind `OutOfMemoryError` first.
- **Measuring speed with a simple loop.** The JIT needs warm-up and can remove code without effect. Use the tool JMH.
- **Setting many GC flags copied from another project.** They often come from another version or collector. Start with heap size and pause goal only.
- **Setting a fixed young generation size with G1.** `-Xmn` prevents G1 from reaching its pause goal.
- **Believing that Java has no memory leaks.** Any forgotten reference is one.

## Best practices

1. In containers, set `-XX:MaxRAMPercentage`, for example 60 to 75, and leave room for the rest.
2. Always start with `-XX:+HeapDumpOnOutOfMemoryError` and `-XX:HeapDumpPath` on a volume that survives a restart.
3. Consider `-XX:+ExitOnOutOfMemoryError`, so that a damaged process is restarted.
4. Write a GC log in production: `-Xlog:gc*:file=gc.log:time,uptime,level,tags:filecount=5,filesize=20M`.
5. Keep static collections limited, and unregister listeners.
6. Release resources with `try`-with-resources. Do not use `finalize`, which is deprecated for removal since Java 18.
7. Measure before you change a flag, change one, and measure again.
8. Learn the command `jcmd`. It covers heap dumps, thread dumps, flags and native memory.

## Production scenarios

### The container is killed, but there is no OutOfMemoryError

Kubernetes shows `OOMKilled` and exit code 137. The heap was never full, but the **process** used more than the limit: heap plus metaspace, stacks, code cache and direct buffers. The kernel ends the process, so there is no heap dump. Start with `-XX:NativeMemoryTracking=summary`, compare with `jcmd <pid> VM.native_memory summary`, then lower the heap percentage or limit the area that grows.

### Memory after each full collection is a little higher

A saw-tooth line is healthy. A rising line of **low points** is a leak. Take two heap dumps an hour apart and compare the classes that grew. Then follow the path to the GC root. Typical owners: static collections, listeners that were never removed, `ThreadLocal` values in pool threads, and caches without a limit.

### Pauses of several seconds every few hours

The GC log contains `Pause Full` or `Evacuation Failure`. G1 found no free regions in time. Look for large arrays (`G1 Humongous Allocation`), a heap that is too small, or a sudden load. The answer about GC logs in the questions shows the steps.

### Useful commands

```text
jcmd <pid> GC.heap_info                  used and committed heap
jcmd <pid> GC.class_histogram            number and size of objects for each class
jcmd <pid> GC.heap_dump /data/app.hprof  heap dump, starts a full collection first
jcmd <pid> Thread.print                  stack traces of all platform threads
jcmd <pid> VM.flags                      flags of the running process
jcmd <pid> JFR.start duration=60s filename=/data/app.jfr
```

## Quick revision

- Heap: objects, shared. Stack: frames, one for each thread. Metaspace: class data, outside the heap.
- Load, verify, prepare, resolve, initialize. A compile-time constant and `X.class` do not initialize.
- Parent first: bootstrap, platform, application. A class is identified by its name **and** its loader.
- Interpreter, then C1, then C2. Wrong assumptions lead to deoptimization.
- Alive means reachable from a GC root. Cycles are no problem.
- A young collection costs time for survivors, not for garbage.
- G1 is the default since Java 9, 200 ms pause goal, marking starts at 45% and adapts.
- ZGC is always generational since Java 24.
- `OutOfMemoryError` has several texts, and each needs a different answer.
- Maximum heap is 25% of the memory by default, also in a container.
- Heap below about 32 GB keeps 4-byte references.
- Exit code 137 means killed from outside. Look at native memory.
