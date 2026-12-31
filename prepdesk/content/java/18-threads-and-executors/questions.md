## What is the difference between a process and a thread in Java?
id: process-thread
level: basic
type: concept

### Short answer
A process is a running program with its own memory. A thread is one path of execution inside a process. All threads of a Java program share the heap, so they can exchange objects directly. Each thread has its own stack with its local variables and method calls.

### Explanation
Sharing memory is the strength and the danger of threads. Passing an object to another thread costs nothing, because only a reference is passed. But two threads can also change the same object at the same time, which needs protection.

What is shared and what is private:

- **Shared:** objects on the heap, static fields, loaded classes.
- **Private for each thread:** the stack with local variables, the current instruction, `ThreadLocal` values.

A local variable is therefore always safe. The object it refers to is safe only if no other thread can reach it.

Processes are isolated. If one crashes, the other continues. An `OutOfMemoryError` in one thread, however, affects the memory of all threads in the same JVM. That is one reason to split a system into several processes.

Even a simple Java program has several threads. Besides `main`, the JVM runs threads for garbage collection, compilation and reference handling.

### Example
```java run
public class Main {
    static int sharedTotal = 0;                         // one for all threads

    public static void main(String[] args) throws InterruptedException {
        Thread t = new Thread(() -> {
            int local = 40;                             // only on the stack of this thread
            sharedTotal = local + 2;
        });
        t.start();
        t.join();
        System.out.println(sharedTotal);
    }
}
```
```text
42
```

### Remember
- Heap is shared, stacks are private.
- Local variables need no protection, shared objects do.
- `join()` also guarantees that you see the changes of the finished thread.

### Common wrong answers
- "Each thread has its own heap." Threads have small private allocation areas in the heap, but every thread can use every object it can reach.
- "More threads always make a program faster." They help only if there is waiting time or a free processor.

### Follow-ups
- **What happens if one thread throws an exception?** Only this thread ends. The others continue.
- **How do two Java processes exchange data?** Through files, sockets, a database, a message broker or shared memory, but not through object references.

## What is the difference between calling start and run on a thread?
id: start-run
level: basic
type: concept

### Short answer
`start()` creates a new thread, and that thread calls `run()`. If I call `run()` directly, it is a normal method call in the current thread, and nothing runs in parallel. `start()` may be called only once for each `Thread` object.

### Explanation
`start()` registers the thread, asks the JVM to create the real thread and returns immediately. The caller does not know when `run()` begins. It may even be finished before the next line of the caller is executed.

The mistake of calling `run()` is easy to miss, because the program gives the right result. Only the speed is wrong. Evidence is the thread name in the log: it shows `main` instead of the expected name.

A second call of `start()` throws an `IllegalThreadStateException`, even after the thread has ended. To repeat the work, create a new `Thread` with the same `Runnable`, or use an executor.

### Example
```java run
public class Main {
    public static void main(String[] args) throws InterruptedException {
        Runnable task = () -> System.out.println("runs in " + Thread.currentThread().getName());
        Thread mail = new Thread(task, "mail");
        mail.run();
        mail.start();
        mail.join();
    }
}
```
```text
runs in main
runs in mail
```

### Remember
- `start()` returns at once, `run()` returns after the work.
- Do not rely on the order of two started threads.
- The task can be reused, the `Thread` object cannot.

### Common wrong answers
- "start calls run in the current thread." The new thread calls it.
- "run is private to the JVM." It is a public method, which is why the mistake compiles.

### Follow-ups
- **Why not extend Thread?** Implementing `Runnable` separates the work from the worker. The task can then go to a pool, and your class can extend something else.
- **What does start guarantee about memory?** Everything the starting thread wrote before `start()` is visible to the new thread.

## How do Runnable and Callable differ?
id: runnable-callable
level: basic
type: concept

### Short answer
`Runnable.run()` returns nothing and cannot throw checked exceptions. `Callable.call()` returns a value and may throw any exception. A `Thread` accepts only a `Runnable`. An `ExecutorService` accepts both, and `submit` returns a `Future` for the result.

### Explanation
`Runnable` exists since Java 1.0, `Callable` came with the executors in Java 5. Both are functional interfaces, so you usually write a lambda and the compiler chooses the type:

- `submit(() -> 7)` has a value, so it is a `Callable`.
- `submit(() -> { log(); })` has no value, so it is a `Runnable`. Its `Future.get()` returns `null`.

This has one practical effect. In `submit(() -> { Thread.sleep(10); })` the compiler sees a `Runnable`, which must handle the checked `InterruptedException`. If you add `return null;`, the lambda becomes a `Callable` and compiles.

To give a `Callable` to a `Thread`, wrap it in a `FutureTask`, which is a `Runnable` and a `Future` at the same time.

### Example
```java run
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

public class Main {
    public static void main(String[] args) throws Exception {
        Callable<Integer> countOrders = () -> 12;
        FutureTask<Integer> task = new FutureTask<>(countOrders);
        new Thread(task, "count").start();
        System.out.println(task.get());
    }
}
```
```text
12
```

### Remember
- `Callable`: a value and checked exceptions.
- `Runnable`: neither of them.
- `FutureTask` connects a `Callable` with a `Thread`.

### Common wrong answers
- "Callable runs in a new thread by itself." Both interfaces only describe work. An executor or a thread runs it.
- "A Runnable cannot throw any exception." It can throw unchecked exceptions.

### Follow-ups
- **What is the difference between submit(Runnable) and execute(Runnable)?** `execute` returns nothing, and an exception reaches the uncaught exception handler. `submit` stores the exception in the `Future`.
- **How does Callable differ from Supplier?** `Supplier.get()` declares no checked exceptions and has nothing to do with threads by convention.

## Which states can a Java thread have?
id: thread-states
level: intermediate
type: concept

### Short answer
There are six: `NEW`, `RUNNABLE`, `BLOCKED`, `WAITING`, `TIMED_WAITING` and `TERMINATED`. `RUNNABLE` covers both running and ready to run. `BLOCKED` means waiting for a `synchronized` lock. `WAITING` means waiting for a signal from another thread, for example in `wait()`, `join()` or `Lock.lock()`.

### Explanation
The states matter when you read a thread dump:

- **Many `BLOCKED` threads** on the same monitor: a hot `synchronized` block. Find the thread that holds it and look at what it does.
- **Many `WAITING` threads** in `ThreadPoolExecutor.getTask`: idle pool threads. This is normal.
- **`WAITING` in `AbstractQueuedSynchronizer`:** the thread waits for a `ReentrantLock`, a semaphore or a similar class. People often expect `BLOCKED` here, but this state is only for monitors.
- **`RUNNABLE` inside a socket read:** a platform thread that waits in a native call is still reported as `RUNNABLE`. The JVM cannot know what the operating system does. So `RUNNABLE` does not prove that a processor is busy.

A state is only a snapshot. `getState()` is meant for monitoring, not for controlling the program, because the state may change right after the call.

### Example
```java run
import java.util.concurrent.locks.LockSupport;

public class Main {
    static void waitFor(Thread t, Thread.State s) throws InterruptedException {
        while (t.getState() != s) Thread.sleep(1);
        System.out.println(t.getName() + " " + s);
    }

    public static void main(String[] args) throws InterruptedException {
        Object lock = new Object();
        Thread blocked = new Thread(() -> { synchronized (lock) { } }, "invoice");
        Thread parked = new Thread(() -> LockSupport.park(), "stock");
        System.out.println(blocked.getState());
        synchronized (lock) {
            blocked.start();
            waitFor(blocked, Thread.State.BLOCKED);
        }
        parked.start();
        waitFor(parked, Thread.State.WAITING);
        LockSupport.unpark(parked);
        waitFor(parked, Thread.State.TERMINATED);
    }
}
```
```text
NEW
invoice BLOCKED
stock WAITING
stock TERMINATED
```

### Remember
- `BLOCKED` is only for `synchronized`.
- Waiting for a `Lock` is `WAITING` or `TIMED_WAITING`.
- `RUNNABLE` may still mean waiting for the network.

### Common wrong answers
- "There is a RUNNING state." Java does not separate running from ready.
- "A sleeping thread is BLOCKED." It is `TIMED_WAITING`.

### Follow-ups
- **Can a thread go from WAITING to BLOCKED?** Yes. After `notify`, a thread leaves `wait()` but must first get the monitor again.
- **Does sleep release locks?** No. A sleeping thread keeps all its locks. `wait()` releases the monitor it was called on.

## How does thread interruption work, and how do you handle InterruptedException correctly?
id: interruption
level: intermediate
type: concept

### Short answer
`interrupt()` is a request to stop, not a force. It sets a flag. A thread in `sleep`, `wait`, `join` or a blocking queue wakes up with an `InterruptedException`, and the flag is cleared. I either pass the exception on, or I restore the flag with `Thread.currentThread().interrupt()` and end the work.

### Explanation
Three methods are easy to confuse:

| Method | Effect |
|---|---|
| `t.interrupt()` | Sets the flag of `t` and wakes it up |
| `t.isInterrupted()` | Reads the flag |
| `Thread.interrupted()` | Reads **and clears** the flag of the current thread |

A thread that only calculates never notices the request by itself. A long loop has to check `Thread.currentThread().isInterrupted()` from time to time.

Handling in practice:

1. **In a method that may throw:** declare `throws InterruptedException`. This is the most honest solution.
2. **In a `Runnable`:** restore the flag and return. The code that owns the thread, for example a pool, can then see the request.
3. **Only if you own the thread** and end it right away may you ignore the flag.

Some waiting does not react. Entering a `synchronized` block and classic blocking reads from a socket stream on a platform thread continue to wait. For locks there is `lockInterruptibly()`. For old socket streams you close the socket.

### Example
```java run
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<String> orders = new ArrayBlockingQueue<>(10);
        Thread worker = new Thread(() -> {
            try {
                while (true) System.out.println("process " + orders.take());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("stop, flag " + Thread.currentThread().isInterrupted());
            }
        });
        orders.put("A-1");
        worker.start();
        while (!orders.isEmpty() || worker.getState() != Thread.State.WAITING) Thread.sleep(1);
        worker.interrupt();
        worker.join();
    }
}
```
```text
process A-1
stop, flag true
```

### Remember
- The exception clears the flag.
- Never leave the `catch` block empty.
- Loops that calculate must check the flag themselves.

### Common wrong answers
- "interrupt stops the thread immediately." The thread decides when and whether it stops.
- "Catching the exception and logging it is enough." The request is then lost, and the thread continues.

### Follow-ups
- **Why was Thread.stop removed from use?** It released all locks at a random point, so other threads saw half-changed objects. Since Java 20 it only throws an `UnsupportedOperationException`.
- **Is a volatile boolean a good alternative?** It works for a loop that calculates, but it cannot wake a thread that sleeps or waits on a queue.

## What are daemon threads, and when should you use them?
id: daemon-threads
level: basic
type: concept

### Short answer
A daemon thread does not keep the JVM alive. When the last non-daemon thread ends, the JVM shuts down, and daemon threads simply stop in the middle of their work. They fit background helpers such as metrics or cache cleaning, but not work that must be completed.

### Explanation
The important detail is **how** they end. There is no exception, no interrupt, and `finally` blocks are not guaranteed to run. A daemon thread that writes a file can leave it incomplete.

Details that are often asked:

- `setDaemon(true)` must be called before `start()`. On a running thread it throws an `IllegalThreadStateException`.
- A new thread inherits the daemon status from the thread that creates it, unless you set it.
- Threads of `Executors.newFixedThreadPool` are **not** daemon threads. That is why a program with a forgotten `shutdown()` does not end.
- Threads of the common `ForkJoinPool` are daemon threads. A `main` method that starts a `CompletableFuture` and returns may lose the work.
- Virtual threads are always daemon threads. `setDaemon(false)` throws an `IllegalArgumentException`.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        Thread cleaner = new Thread(() -> {
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                return;
            } finally {
                System.out.println("never printed");
            }
        });
        cleaner.setDaemon(true);
        cleaner.start();
        System.out.println(cleaner.isDaemon() + " " + Thread.ofVirtual().unstarted(() -> {}).isDaemon());
    }
}
```
```text
true true
```

The program ends at once and does not wait for a minute.

### Remember
- The JVM ends when the last non-daemon thread ends.
- `finally` is not guaranteed in a daemon thread at shutdown.
- Set the daemon flag before `start()`.

### Common wrong answers
- "Daemon threads have a low priority." Daemon status and priority are independent.
- "The JVM waits for daemon threads to finish their current task." It does not wait at all.

### Follow-ups
- **A tool prints its result but never exits. Where do you look?** Take a thread dump and search for non-daemon threads. Usually idle workers of a pool wait for tasks, because nobody closed the executor.
- **How do you finish important work at shutdown?** Use non-daemon threads and stop them in order, for example from a shutdown hook with a time limit.
- **Is the main thread a daemon?** No. But it is not special either: if `main` returns, other non-daemon threads keep the JVM running.

## What does an ExecutorService give you compared with creating threads yourself?
id: why-executor
level: intermediate
type: concept

### Short answer
It separates the task from the way it is executed. Threads are reused, their number is limited, and waiting tasks are kept in a queue. I also get a `Future` for the result, a defined shutdown and one place to monitor. With `new Thread` for each task, I would have to build all of this myself.

### Explanation
With one platform thread for each task, a burst of requests creates thousands of threads. Each needs memory for its stack, and the system spends its time switching between them. A pool turns this overload into a queue, which can be measured and limited.

The main methods are:

- `execute(runnable)`: start it and expect nothing back.
- `submit(task)`: returns a `Future` with the result or the exception.
- `invokeAll(tasks)`: waits for all tasks and returns the futures in the order of the tasks.
- `invokeAny(tasks)`: returns the first successful result and cancels the others.

The code that submits does not know whether the pool has one or fifty threads. In a test you can pass an executor that runs everything in the calling thread, `Runnable::run`, because `Executor` is a functional interface.

Virtual threads change one part of the picture: reuse is no longer necessary. The executor stays useful for the results, for waiting and for the shutdown.

### Example
```java run
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class Main {
    static void sendReceipt(Executor executor, String order) {
        executor.execute(() -> System.out.println("receipt " + order));
    }

    public static void main(String[] args) throws Exception {
        sendReceipt(Runnable::run, "A-1");                    // a test can run it directly
        try (var pool = Executors.newFixedThreadPool(2)) {
            List<Callable<String>> mirrors = List.of(
                    () -> { throw new IllegalStateException("mirror 1 is down"); },
                    () -> "ok");
            System.out.println(pool.invokeAny(mirrors));
        }
    }
}
```
```text
receipt A-1
ok
```

### Remember
- Task, thread and scheduling are three separate things.
- `invokeAll` for all results, `invokeAny` for the fastest success.
- Pass the executor in as a parameter to make code testable.

### Common wrong answers
- "A pool makes each task faster." A task takes the same time. The start of threads and overload are avoided.
- "invokeAny returns the result of the first task that ends." A failed task is ignored as long as another can still succeed.

### Follow-ups
- **What happens if all tasks of invokeAny fail?** It throws an `ExecutionException` with one of the causes.
- **Which executor do parallel streams use?** The common `ForkJoinPool`, shared by the whole JVM. So avoid blocking calls in them.

## What is the difference between shutdown, shutdownNow and close on an ExecutorService?
id: shutdown
level: intermediate
type: concept

### Short answer
`shutdown()` accepts no new tasks, but finishes all submitted ones. `shutdownNow()` also interrupts the running tasks and returns those that never started. Both return without waiting. `close()`, since Java 19, calls `shutdown()` and then waits until everything is finished.

### Explanation
Neither method can force a task to end. `shutdownNow()` only sends an interrupt. A task that ignores interrupts continues to run.

For a service with a limited time to stop, use three steps:

1. `shutdown()` to stop the acceptance of tasks.
2. `awaitTermination(limit)` to let running tasks finish.
3. `shutdownNow()` if the limit is reached, then wait a little once more.

`close()` has **no time limit**. It waits for as long as the tasks need. If the waiting thread is interrupted, it calls `shutdownNow()`, continues to wait and restores the flag at the end. So `close()` is ideal for a block with short tasks, but not alone for the shutdown of a server.

A task submitted after the shutdown is rejected with a `RejectedExecutionException`.

### Example
```java run
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        ExecutorService pool = Executors.newSingleThreadExecutor();
        CountDownLatch started = new CountDownLatch(1);
        pool.execute(() -> {
            started.countDown();
            try {
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                System.out.println("interrupted");
            }
        });
        pool.execute(() -> System.out.println("never printed"));
        started.await();

        List<Runnable> waiting = pool.shutdownNow();
        System.out.println(pool.awaitTermination(5, TimeUnit.SECONDS) + ", not started: " + waiting.size());
        try {
            pool.execute(() -> {});
        } catch (RejectedExecutionException e) {
            System.out.println("rejected");
        }
    }
}
```
```text
interrupted
true, not started: 1
rejected
```

### Remember
- `shutdown` is patient, `shutdownNow` interrupts, `close` waits without a limit.
- Always give `awaitTermination` a limit and check its result.
- Tasks must react to interrupts, otherwise `shutdownNow` has no effect on them.

### Common wrong answers
- "shutdown waits until the tasks are done." It returns at once. `awaitTermination` or `close` waits.
- "shutdownNow kills the threads." It interrupts them. The task decides.

### Follow-ups
- **What do you do with the list from shutdownNow?** Log or store the tasks so that they can be repeated. If they were given with `submit`, they are `FutureTask` objects, not your original ones.
- **What if a pool is never shut down?** Its non-daemon threads keep the JVM alive. In a redeployed web application they also keep the old class loader in memory.

## Which thread pools does the Executors class offer, and what are their risks?
id: pool-types
level: intermediate
type: concept

### Short answer
Fixed, cached, single-thread, scheduled, work-stealing and, since Java 21, one virtual thread for each task. The fixed and single-thread pools have an unbounded queue, so memory can fill up. The cached pool has no limit on threads. For servers I choose explicit limits instead of these defaults.

### Explanation
- **`newFixedThreadPool(n)`**: n threads and an unbounded queue. If tasks arrive faster than they finish, the queue grows until the memory is full. Before that, tasks wait for minutes and nobody notices.
- **`newCachedThreadPool()`**: no queue. If no thread is free, a new one is created. A slow database plus a burst of requests leads to thousands of threads. Good for few, short tasks.
- **`newSingleThreadExecutor()`**: tasks run one after the other in the order of submission. If a task kills the thread, a new one continues.
- **`newScheduledThreadPool(n)`**: for delays and repetition. Replaces `java.util.Timer`, where one exception ends the only thread.
- **`newWorkStealingPool()`**: a `ForkJoinPool`. Each worker has its own queue and takes work from others. It does not guarantee any order.
- **`newVirtualThreadPerTaskExecutor()`**: no pool and no limit. Combine it with a `Semaphore` for scarce resources.

The risk is always the missing limit, either in the queue or in the number of threads. With `ThreadPoolExecutor` you can set both limits and a rule for rejected tasks.

### Example
```java run
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws Exception {
        StringBuffer log = new StringBuffer();
        try (var single = Executors.newSingleThreadExecutor()) {
            for (String step : List.of("debit ", "credit ", "receipt")) {
                single.execute(() -> log.append(step));
            }
        }
        System.out.println(log);
        ScheduledExecutorService timer = Executors.newScheduledThreadPool(1);
        System.out.println(timer.schedule(() -> "reminder sent", 20, TimeUnit.MILLISECONDS).get());
        timer.shutdown();
    }
}
```
```text
debit credit receipt
reminder sent
```

### Remember
- Fixed: the queue has no limit. Cached: the threads have no limit.
- Single-thread keeps the order.
- Virtual threads need another way to limit the load.

### Common wrong answers
- "A fixed pool rejects tasks when all threads are busy." It queues them without a limit.
- "newCachedThreadPool caches results." It only keeps idle threads for 60 seconds.

### Follow-ups
- **What is the difference between scheduleAtFixedRate and scheduleWithFixedDelay?** The first aims at a fixed distance between the starts, the second waits a fixed time after each end. Runs of the same task never overlap in either case.
- **Why is single-thread executor not the same as newFixedThreadPool(1)?** The fixed pool can be cast to `ThreadPoolExecutor` and resized. The single-thread executor is wrapped to prevent that.

## What are the limits of Future, and what exactly does cancel do?
id: future-cancel
level: advanced
type: concept

### Short answer
A `Future` lets me wait for one result, with or without a time limit, and cancel the task. It cannot call me back, chain a next step or combine several results. `cancel(true)` marks the future as cancelled and interrupts the thread. The task itself stops only if it reacts to the interrupt.

### Explanation
**Reading.** `get()` has four outcomes: the value, an `ExecutionException` with the cause, a `CancellationException`, or an `InterruptedException` for the waiting thread. With a limit there is also a `TimeoutException`. A timeout does **not** stop the task. If you no longer want the result, call `cancel(true)` yourself, or the work continues in the background and uses a pool thread.

**Cancelling.**

- Not started: the task will never run.
- Running and `cancel(true)`: the thread gets an interrupt. The `Future` counts as cancelled immediately, even if the task is still running.
- Running and `cancel(false)`: the task continues, only its result is dropped.
- Finished: `cancel` returns `false` and changes nothing.

**Newer methods.** Since Java 19 there are `state()`, `resultNow()` and `exceptionNow()`. They are useful after `invokeAll`, when all tasks are known to be finished, because no checked exception must be handled.

For callbacks and combinations there is `CompletableFuture`. Its `cancel` has another meaning: it never interrupts the running task. Structured concurrency solves the same problems on the level of a code block, but it is still a preview feature in Java 25.

### Example
```java run
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class Main {
    public static void main(String[] args) throws Exception {
        CountDownLatch started = new CountDownLatch(1), stopped = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(1)) {
            Future<String> slow = pool.submit(() -> {
                started.countDown();
                try {
                    Thread.sleep(60_000);
                    return "report";
                } finally {
                    stopped.countDown();
                }
            });
            started.await();
            try {
                slow.get(100, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                System.out.println("timeout, done " + slow.isDone());
            }
            System.out.println(slow.cancel(true) + " " + slow.state() + " " + slow.isDone());
            stopped.await();
            System.out.println("thread is free again");
        }
    }
}
```
```text
timeout, done false
true CANCELLED true
thread is free again
```

### Remember
- A timeout in `get` does not cancel the task.
- `isDone()` is `true` after a cancel, although the task may still run.
- `resultNow()` avoids checked exceptions for finished futures.

### Common wrong answers
- "cancel(true) stops the task for sure." It sends an interrupt, nothing more.
- "get throws the original exception." It throws an `ExecutionException`, and the original one is the cause.

### Follow-ups
- **How do you process results as soon as each one is ready?** With an `ExecutorCompletionService`, whose `take()` returns finished futures in order of completion.
- **Can you use a cancelled task again?** No. Submit the original `Callable` again to get a new `Future`.

## How do virtual threads work, and when do they help?
id: virtual-threads
level: advanced
type: concept

### Short answer
A virtual thread is managed by the JVM and runs on a small set of platform threads, the carriers. When it waits for input or output, the JVM takes it off the carrier, which then runs another virtual thread. This allows very many waiting tasks with simple blocking code. It does not make calculations faster.

### Explanation
Virtual threads are final since Java 21. The goal is **throughput**, not speed of a single task. By Little's law, the number of requests in progress is the arrival rate times the duration. With 1,000 requests per second and one second of waiting each, about 1,000 requests are in progress. With one platform thread for each request, the thread count becomes the limit long before the processor is busy.

What happens in detail:

1. The virtual thread is mounted on a carrier from a dedicated `ForkJoinPool`. By default it has as many carriers as there are processors.
2. At a blocking call in the JDK, its stack is copied to the heap, and the carrier is released.
3. When the data has arrived, the virtual thread is put into the queue again and may continue on another carrier.

Consequences for design:

- **Do not pool them.** A pool limits and reuses something expensive. Virtual threads are cheap.
- **Limit resources explicitly.** Without a small pool, 10,000 threads may ask for 20 database connections. Use a `Semaphore` or the limit of the connection pool.
- **Calculations stay in a platform pool.** Scheduling is not time-sliced, so long calculations keep their carriers busy, and other virtual threads wait.
- **Be careful with `ThreadLocal` caches.** A cached buffer for each thread was useful with 200 threads. With 100,000 short-lived threads it is waste.

### Example
```java run
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) {
        AtomicInteger done = new AtomicInteger();
        long start = System.nanoTime();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 5_000; i++) {
                executor.submit(() -> {
                    Thread.sleep(Duration.ofMillis(200));       // stands for a remote call
                    return done.incrementAndGet();
                });
            }
        }
        long seconds = Duration.ofNanos(System.nanoTime() - start).toSeconds();
        System.out.println(done.get() + " tasks, one after the other: 1000 s");
        System.out.println("here under 10 s: " + (seconds < 10));
    }
}
```
```text
5000 tasks, one after the other: 1000 s
here under 10 s: true
```

### Remember
- They help when tasks wait, not when they calculate.
- One virtual thread for each task, no pool.
- The next bottleneck is often the database connection pool.

### Common wrong answers
- "Virtual threads are faster threads." They run the same code at the same speed. There can only be many more of them.
- "They replace reactive programming in every case." They replace much of it for simple request handling. Streams of data with backpressure are another topic.

### Follow-ups
- **How do you see virtual threads in a thread dump?** `jstack` does not list them. Use `jcmd <pid> Thread.dump_to_file -format=json <file>`.
- **How do you turn them on in Spring Boot?** With `spring.threads.virtual.enabled=true`, since Spring Boot 3.2 on Java 21 or later.

## What is pinning of virtual threads, and what changed in Java 24?
id: pinning
level: advanced
type: concept

### Short answer
Pinning means that a virtual thread cannot leave its carrier while it waits, so a platform thread is blocked. In Java 21 to 23 this happened when it waited inside a `synchronized` block or method. Since Java 24, the JVM can unmount it there too. What remains are mainly calls through native code.

### Explanation
Before Java 24, a monitor was tied to the platform thread. If a virtual thread released its carrier while it held a monitor, the carrier would have looked like the owner. So the JVM kept them together. With a few carriers, a few slow calls inside `synchronized` could stop all virtual threads. In bad cases this looked like a deadlock.

JEP 491, delivered in Java 24, ties monitors to the virtual thread itself. Waiting to enter a monitor, waiting inside it and `Object.wait()` now release the carrier.

Remaining cases in Java 24 and 25 are, for example:

- A native method on the stack that calls back into Java code, which then blocks.
- Waiting during class loading or during the static initialization of a class.

Advice depends on the version:

- **Java 21 to 23:** replace `synchronized` with `ReentrantLock` around slow input and output, and update the libraries. Find places with the JFR event `jdk.VirtualThreadPinned`.
- **Java 24 and later:** a rewrite only because of pinning is no longer needed. The option `jdk.tracePinnedThreads` was removed, the JFR event stays.

Holding a lock during a slow call is still a bad idea. Other threads must wait for it, pinned or not.

### Example
```java run
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    static final class Account {
        private int visits;
        synchronized void slowVisit() throws InterruptedException {
            Thread.sleep(20);                      // releases the carrier since Java 24
            visits++;
        }
    }

    public static void main(String[] args) {
        AtomicInteger done = new AtomicInteger();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1_000; i++) {
                Account own = new Account();       // no two tasks share a lock
                executor.submit(() -> { own.slowVisit(); return done.incrementAndGet(); });
            }
        }
        System.out.println(done.get());
    }
}
```
```text
1000
```

The result is the same on Java 21, but there only as many tasks sleep at the same time as there are carriers.

### Remember
- Pinned means: the carrier waits together with the virtual thread.
- `synchronized` pins in Java 21 to 23, not since Java 24.
- JFR shows the remaining cases.

### Common wrong answers
- "Pinning gives wrong results." It is a problem of throughput. The code stays correct.
- "All `synchronized` blocks must be replaced, also in Java 25." That advice was for Java 21 to 23.

### Follow-ups
- **Does a short synchronized block in Java 21 hurt?** No. Pinning matters only if the thread waits for a long time while pinned.
- **Can you raise the number of carriers?** Yes, with the system property `jdk.virtualThreadScheduler.parallelism`. It is a last resort, not a normal setting.

## What is ThreadLocal for, and why is it dangerous in a thread pool?
id: threadlocal
level: advanced
type: concept

### Short answer
A `ThreadLocal` gives each thread its own copy of a variable, for example the current user or a transaction. In a pool the thread lives longer than the task, so the value stays and the next task sees it. This can show data of another user or leak memory. The rule is to call `remove()` in a `finally` block.

### Explanation
Each `Thread` object has a small map. The key is the `ThreadLocal`, held by a **weak** reference, and the value is a normal strong reference. If the `ThreadLocal` object itself becomes unreachable, the key disappears, but the value stays until the map happens to clean this position or the thread ends. A pool thread may never end.

In application servers this causes the classic class loader leak. A value whose class belongs to the old deployment stays in a server thread, and with it the complete old application.

`InheritableThreadLocal` copies values when a **new thread is created**. With a pool this happens at the wrong time: the worker gets the values of whoever triggered its creation.

**Scoped values** are the modern alternative, final in Java 25. A `ScopedValue` is set for the duration of one call, cannot be changed inside, and disappears by itself afterwards. That fits the current user or a request id, and it costs little with many virtual threads. It does not replace a `ThreadLocal` that caches a mutable object.

### Example
```java run
import java.util.concurrent.Executors;

public class Main {
    static final ThreadLocal<String> USER = new ThreadLocal<>();
    static final ScopedValue<String> CALLER = ScopedValue.newInstance();

    static void handle(String user, boolean clean) {
        try {
            if (user != null) USER.set(user);
            System.out.println("request of " + USER.get());
        } finally {
            if (clean) USER.remove();
        }
    }

    public static void main(String[] args) {
        try (var pool = Executors.newFixedThreadPool(1)) {
            pool.submit(() -> handle("Mia", false));
            pool.submit(() -> handle(null, true));          // sees the old value
            pool.submit(() -> handle(null, true));
        }
        ScopedValue.where(CALLER, "Tom").run(() -> System.out.println("scoped " + CALLER.get()));
        System.out.println(CALLER.isBound());
    }
}
```
```text
request of Mia
request of Mia
request of null
scoped Tom
false
```

### Remember
- Set, use, and remove in `finally`.
- The key is weak, the value is not.
- `ScopedValue` cleans up by itself, final since Java 25.

### Common wrong answers
- "The weak reference prevents every leak." Only the key is weak, and a static `ThreadLocal` is never collected anyway.
- "ThreadLocal makes an object safe for several threads." It avoids sharing. If all threads store the same object, nothing is protected.

### Follow-ups
- **How do you pass a user to an asynchronous task?** Read the value before you submit, capture it in the lambda, set it in the task and remove it at the end. Many frameworks offer a task decorator for this.
- **Does ThreadLocal work with virtual threads?** Yes, each virtual thread has its own values. But caching expensive objects this way makes no sense if each thread runs only one task.

## Why does an exception in a submitted task disappear without a log entry?
id: lost-exception
level: intermediate
type: tricky

### Short answer
Because `submit` wraps the task in a `FutureTask`, which catches the exception and stores it. It appears only when someone calls `get()`. With `execute`, the exception ends the worker and goes to the uncaught exception handler, which prints a stack trace by default.

### Explanation
Many services use `submit` out of habit and ignore the returned `Future`. The task then fails silently, sometimes for months.

Ways to make errors visible:

1. Use `execute` if you do not need a result.
2. Keep the `Future` and call `get()`.
3. Catch and log exceptions inside the task. This is the most robust way, because the log can contain the order number.
4. Override `afterExecute` in your own `ThreadPoolExecutor` and look into the finished `Future`.

An uncaught exception handler can be set for one thread, `setUncaughtExceptionHandler`, or for all, `Thread.setDefaultUncaughtExceptionHandler`. It does not help with `submit`, because from the point of view of the thread nothing was uncaught.

### Example
```java run
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        CountDownLatch handled = new CountDownLatch(1);
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            System.out.println("handler: " + e.getMessage());
            handled.countDown();
        });
        Future<?> lost;
        try (var pool = Executors.newFixedThreadPool(1)) {
            lost = pool.submit(() -> { throw new IllegalStateException("payment 1 failed"); });
            pool.execute(() -> { throw new IllegalStateException("payment 2 failed"); });
        }
        handled.await();
        try {
            lost.get();
        } catch (ExecutionException e) {
            System.out.println("get: " + e.getCause().getMessage());
        }
    }
}
```
```text
handler: payment 2 failed
get: payment 1 failed
```

### Remember
- `submit` stores, `execute` reports.
- Nobody calls `get()` means nobody sees the error.
- Handle exceptions inside the task, with business data in the message.

### Common wrong answers
- "The pool stops after an exception." The worker thread may end, but the pool replaces it and continues.
- "A default exception handler catches everything." Not for tasks given to `submit`.

### Follow-ups
- **What happens in a scheduled task that repeats?** The exception ends the repetition, and only the `ScheduledFuture` knows it.
- **How does this look with CompletableFuture?** The same way. An exception stays in the future until somebody calls `join`, `exceptionally` or `whenComplete`.

## Can you start the same thread twice, and what does join do on a thread that never started?
id: start-twice
level: basic
type: tricky

### Short answer
No. A second `start()` throws an `IllegalThreadStateException`, even if the thread has already ended. `join()` on a thread that was never started returns immediately, because it waits only as long as the thread is alive. Both cases show that a `Thread` object represents exactly one run.

### Explanation
`start()` checks that the state is still `NEW`. After the end the state is `TERMINATED`, and there is no way back. To repeat the work, keep the `Runnable` and give it to a new `Thread` or to an executor.

`join()` waits while `isAlive()` is true. A thread is alive from the start until the end of `run()`. Before that and after that, `join()` has nothing to wait for. This leads to a silent bug: if you forget `start()`, the program continues after `join()` as if the work were done.

The newer method `join(Duration)`, since Java 19, is stricter. It throws an `IllegalThreadStateException` if the thread was not started, and it returns a boolean that tells whether the thread has ended.

### Example
```java run
import java.time.Duration;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        Thread export = new Thread(() -> System.out.println("export"));
        export.join();
        System.out.println("join returned, state " + export.getState());
        try {
            export.join(Duration.ofSeconds(1));
        } catch (IllegalThreadStateException e) {
            System.out.println("not started");
        }
        export.start();
        System.out.println(export.join(Duration.ofSeconds(5)));
        try {
            export.start();
        } catch (IllegalThreadStateException e) {
            System.out.println("only once");
        }
    }
}
```
```text
join returned, state NEW
not started
export
true
only once
```

### Remember
- One `Thread` object, one run.
- `join()` returns at once for a thread that is not alive.
- `join(Duration)` checks the state and returns a result.

### Common wrong answers
- "You can start it again after it has terminated." Never. The state cannot go back.
- "join starts the thread if necessary." It only waits.

### Follow-ups
- **How can a pool thread run many tasks then?** Its single `run()` method contains a loop that takes tasks from a queue.
- **What does join(500) tell you about the result?** Nothing directly. It returns after the end or after 500 ms, so you must check `isAlive()` afterwards.

## What does this program print? Thread names with run, start and an executor
id: output-thread-names
level: basic
type: output

```java
import java.util.concurrent.Executors;

public class Main {
    static void show(String step) {
        System.out.println(step + " " + Thread.currentThread().getName());
    }

    public static void main(String[] args) throws Exception {
        Thread t = new Thread(() -> show("task"), "worker");
        t.run();
        t.start();
        t.join();
        try (var pool = Executors.newFixedThreadPool(2, r -> new Thread(r, "pool"))) {
            pool.submit(() -> show("pool task")).get();
            Runnable direct = () -> show("direct");
            direct.run();
        }
        System.out.println(t.isAlive());
    }
}
```

### Short answer
It prints `task main`, `task worker`, `pool task pool`, `direct main` and `false`. Only `start()` and the executor use another thread. Calling `run()` on a `Thread` or a `Runnable` stays in `main`.

### Explanation
1. `t.run()` executes the lambda in the current thread, so the name is `main`. The thread object stays in the state `NEW`.
2. Therefore `t.start()` is still allowed. The new thread is called `worker`.
3. `join()` makes the order certain. Without it, `task worker` could appear later.
4. The pool uses the given `ThreadFactory`, which names the threads `pool`. `get()` waits for the task, so the order is certain again.
5. `direct.run()` is an ordinary method call.
6. The worker has ended, so `isAlive()` is `false`.

### Example
```java run
import java.util.concurrent.Executors;

public class Main {
    static void show(String step) {
        System.out.println(step + " " + Thread.currentThread().getName());
    }

    public static void main(String[] args) throws Exception {
        Thread t = new Thread(() -> show("task"), "worker");
        t.run();
        t.start();
        t.join();
        try (var pool = Executors.newFixedThreadPool(2, r -> new Thread(r, "pool"))) {
            pool.submit(() -> show("pool task")).get();
            Runnable direct = () -> show("direct");
            direct.run();
        }
        System.out.println(t.isAlive());
    }
}
```
```text
task main
task worker
pool task pool
direct main
false
```

### Remember
- `Thread.currentThread()` is the thread that executes the line, not the object the line belongs to.
- `run()` before `start()` does not use up the thread.
- A `ThreadFactory` is the place for thread names.

### Common wrong answers
- "The first line is `task worker`, because t has this name." The name belongs to the thread that runs the code, and that is `main`.
- "t.start() throws, because the task already ran." The state is still `NEW`.

### Follow-ups
- **What is the default name of pool threads?** `pool-N-thread-M`. That says nothing about the purpose, so set your own names.
- **Which name do virtual threads have by default?** An empty one. Use `Thread.ofVirtual().name("order-", 0).factory()` for numbered names.

## What does this program print? Futures, failures and cancellation
id: output-future-states
level: intermediate
type: output

```java
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

public class Main {
    public static void main(String[] args) throws Exception {
        Callable<Integer> bad = () -> Integer.parseInt("12x");
        FutureTask<Integer> failed = new FutureTask<>(bad);
        failed.run();
        System.out.println(failed.isDone() + " " + failed.state());
        try {
            failed.get();
        } catch (ExecutionException e) {
            System.out.println(e.getCause().getClass().getSimpleName());
        }

        FutureTask<Integer> cancelled = new FutureTask<>(() -> { System.out.println("run"); return 1; });
        System.out.println(cancelled.cancel(false));
        cancelled.run();
        System.out.println(cancelled.isCancelled() + " " + cancelled.isDone());
        System.out.println(CompletableFuture.completedFuture(5).cancel(true));
    }
}
```

### Short answer
It prints `true FAILED`, `NumberFormatException`, `true`, `true true` and `false`. A failed task counts as done. A cancelled task never runs, so `run` is not printed. A completed future cannot be cancelled any more.

### Explanation
The program uses `FutureTask.run()` in the main thread, so everything happens in order.

1. The exception is caught and stored. `isDone()` means "finished in any way", including failure and cancellation. `state()` exists since Java 19.
2. `get()` throws an `ExecutionException`. Its cause is the original `NumberFormatException`.
3. `cancel(false)` succeeds, because the task has not started. The later call of `run()` sees the state and returns without calling the lambda.
4. After a cancel, both `isCancelled()` and `isDone()` are `true`.
5. `completedFuture(5)` already has a result, so `cancel` returns `false`, and the value stays 5.

### Example
```java run
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

public class Main {
    public static void main(String[] args) throws Exception {
        Callable<Integer> bad = () -> Integer.parseInt("12x");
        FutureTask<Integer> failed = new FutureTask<>(bad);
        failed.run();
        System.out.println(failed.isDone() + " " + failed.state());
        try {
            failed.get();
        } catch (ExecutionException e) {
            System.out.println(e.getCause().getClass().getSimpleName());
        }

        FutureTask<Integer> cancelled = new FutureTask<>(() -> { System.out.println("run"); return 1; });
        System.out.println(cancelled.cancel(false));
        cancelled.run();
        System.out.println(cancelled.isCancelled() + " " + cancelled.isDone());
        System.out.println(CompletableFuture.completedFuture(5).cancel(true));
    }
}
```
```text
true FAILED
NumberFormatException
true
true true
false
```

### Remember
- `isDone()` does not mean success.
- `cancel` returns `false` if the task has already completed.
- Use `state()` or `isCancelled()` to tell the outcomes apart.

### Common wrong answers
- "failed.run() throws the NumberFormatException." `FutureTask` stores it.
- "isDone is false for a cancelled task." It is `true` for every final state.

### Follow-ups
- **What would cancelled.get() do?** It throws a `CancellationException`, which is an unchecked exception.
- **What does resultNow() do on the failed task?** It throws an `IllegalStateException`. For the exception there is `exceptionNow()`.

## What does this program print? Interrupt flag and InterruptedException
id: output-interrupt-flag
level: intermediate
type: output

```java
public class Main {
    static boolean pause() {
        try {
            Thread.sleep(10);
            return true;
        } catch (InterruptedException e) {
            return false;
        }
    }

    public static void main(String[] args) {
        Thread me = Thread.currentThread();
        me.interrupt();
        System.out.println(me.isInterrupted() + " " + me.isInterrupted());
        System.out.println(pause() + " " + pause());
        me.interrupt();
        System.out.println(Thread.interrupted() + " " + Thread.interrupted());
    }
}
```

### Short answer
It prints `true true`, `false true` and `true false`. `isInterrupted()` only reads the flag. `sleep` throws because the flag is set, and it clears the flag, so the second pause works normally. `Thread.interrupted()` reads and clears the flag.

### Explanation
A thread may interrupt itself. The effect comes with the next blocking call.

- Line 1: two reads, nothing changes.
- Line 2: the first `sleep` sees the flag, clears it and throws immediately. `pause()` returns `false`. The second `sleep` finds a clear flag and sleeps.
- Line 3: the static method `interrupted()` clears the flag on the first call, so the second returns `false`.

This is also a small example of bad code. `pause()` swallows the interrupt. The caller of `pause()` gets `false`, but any code after that does not know that someone asked the thread to stop. `pause()` should restore the flag in the `catch` block.

### Example
```java run
public class Main {
    static boolean pause() {
        try {
            Thread.sleep(10);
            return true;
        } catch (InterruptedException e) {
            return false;
        }
    }

    public static void main(String[] args) {
        Thread me = Thread.currentThread();
        me.interrupt();
        System.out.println(me.isInterrupted() + " " + me.isInterrupted());
        System.out.println(pause() + " " + pause());
        me.interrupt();
        System.out.println(Thread.interrupted() + " " + Thread.interrupted());
    }
}
```
```text
true true
false true
true false
```

### Remember
- The instance method reads, the static method reads and clears.
- `sleep` throws at once if the flag was set before.
- The exception resets the flag.

### Common wrong answers
- "The second pause also returns false." The first exception cleared the flag.
- "interrupt on a running thread is lost." The flag stays set until something clears it.

### Follow-ups
- **What would change if pause restored the flag?** The second `sleep` would throw as well, and line 2 would print `false false`.
- **Does interrupt work on a virtual thread?** Yes, in the same way. In addition, a blocking socket read in a virtual thread also ends when it is interrupted.

## After a switch to virtual threads, the service fails under load with connection timeouts. Why?
id: scenario-virtual-migration
level: advanced
type: scenario

A service used 200 platform threads for requests and a database pool with 20 connections. The team turned on virtual threads on Java 21. In the load test, many requests now fail with "connection is not available, request timed out after 30 seconds". Before, requests were only slow.

### Short answer
The 200 request threads were a hidden limit. They kept the rest of the load waiting outside. Now thousands of requests run at once and compete for 20 connections, and most of them wait too long. I would add an explicit limit, shorten the time a connection is held, and check for pinning, because this is Java 21.

### Explanation
**The mechanism.** Virtual threads remove the limit on threads, but not on the database. The queue moved from the request pool to the connection pool, which has a timeout.

Steps in this order:

1. **Measure:** waiting time for a connection, time a connection is held, number of active requests. If each request holds a connection for 50 ms, 20 connections serve at most 400 requests per second. No thread model changes this number.
2. **Hold connections for a shorter time.** Do not call other services inside a transaction. This is often the largest gain.
3. **Set limits on purpose.** A `Semaphore` around the database part, or a limit for concurrent requests at the server. Reject early with status 503 or 429 instead of letting everyone wait for 30 seconds.
4. **Check pinning.** On Java 21, a wait inside `synchronized` in the driver or the pool blocks a carrier. JFR event `jdk.VirtualThreadPinned` shows it. Update the driver, or move to Java 24 or later.
5. **Look at `ThreadLocal` caches** in libraries, because memory grows with the number of threads.

Raising the connection pool to 1,000 is not a solution. It moves the overload into the database.

### Example
```java run
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    static final Semaphore DB_LIMIT = new Semaphore(20);
    static final AtomicInteger active = new AtomicInteger(), highest = new AtomicInteger();

    static String loadOrder(int id) throws InterruptedException {
        DB_LIMIT.acquire();
        try {
            highest.accumulateAndGet(active.incrementAndGet(), Math::max);
            Thread.sleep(2);                                        // stands for the query
            return "order " + id;
        } finally {
            active.decrementAndGet();
            DB_LIMIT.release();
        }
    }

    public static void main(String[] args) {
        AtomicInteger loaded = new AtomicInteger();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 2_000; i++) {
                int id = i;
                executor.submit(() -> { loadOrder(id); return loaded.incrementAndGet(); });
            }
        }
        System.out.println(loaded.get() + " loaded, never more than 20 at once: " + (highest.get() <= 20));
    }
}
```
```text
2000 loaded, never more than 20 at once: true
```

### Remember
- A thread pool is also a limit. Replace it with an explicit one.
- Throughput of the database part = connections ÷ time each one is held.
- Fail early rather than let all requests wait.

### Common wrong answers
- "Virtual threads are not ready for production." The bottleneck was there before. It is only more visible.
- "Put the virtual threads into a pool of 200." The limit belongs to the scarce resource, and a semaphore expresses exactly that.

### Follow-ups
- **Is a fair semaphore better here?** `new Semaphore(20, true)` serves waiting threads in order. It avoids very long waits for single requests, but costs some throughput.
- **When would you go back to platform threads?** When the service mostly calculates, or when a native library blocks the carriers.

## A scheduled cleanup job stopped running a week ago, and there is no error in the log. What happened?
id: scenario-scheduled-job
level: advanced
type: scenario

A service removes expired carts every ten minutes with `scheduleAtFixedRate`. The disk is now full of old carts. The service itself is healthy, and nobody restarted it. The job worked for months.

### Short answer
Most likely one run threw an exception. A scheduled executor then cancels all later runs, and the exception is stored only in the `ScheduledFuture`, which nobody reads. I would catch and log exceptions inside the task, add a metric for the last successful run, and set an alarm on it.

### Explanation
**First confirm it.** A thread dump shows whether the scheduler thread is idle, busy or stuck:

- Idle in `DelayedWorkQueue.take`: the task is no longer scheduled. The exception is the likely cause.
- Inside a database or socket call: the job hangs. Runs of the same task never overlap, so one hanging run stops everything. The reason is a missing timeout.
- Another long task occupies the only thread of the scheduler: use more threads or a separate scheduler.

**Then repair it.**

1. Catch exceptions inside the task, log them, and let the next run try again.
2. Set timeouts for each query and remote call.
3. Record the time of the last success as a metric. An alarm on "older than 30 minutes" finds all three causes, also those you did not think of.
4. With several instances of the service, make sure that the job runs only once at a time, for example with a lock in the database.

Catch `Exception` rather than `Throwable` in general. After an `OutOfMemoryError` a restart is usually better than one more attempt.

### Example
```java run
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    static void cleanup(int run) {
        if (run == 2) throw new IllegalStateException("database is restarting");
    }

    public static void main(String[] args) throws Exception {
        var timer = Executors.newScheduledThreadPool(1);
        AtomicInteger unsafe = new AtomicInteger(), safe = new AtomicInteger();
        CountDownLatch five = new CountDownLatch(5);
        Runnable unsafeJob = () -> cleanup(unsafe.incrementAndGet());
        var broken = timer.scheduleAtFixedRate(unsafeJob, 0, 5, TimeUnit.MILLISECONDS);
        timer.scheduleAtFixedRate(() -> {
            int run = safe.incrementAndGet();
            try {
                cleanup(run);
            } catch (Exception e) {
                System.out.println("run " + run + " failed: " + e.getMessage());
            } finally {
                five.countDown();
            }
        }, 0, 5, TimeUnit.MILLISECONDS);
        five.await();
        System.out.println("broken job: " + unsafe.get() + " runs, " + broken.state());
        timer.shutdownNow();
    }
}
```
```text
run 2 failed: database is restarting
broken job: 2 runs, FAILED
```

### Remember
- One exception ends the repetition silently.
- Monitor the last success, not only errors.
- One hanging run blocks all later ones.

### Common wrong answers
- "The scheduler retries automatically." It cancels the task after an exception.
- "Use Timer instead." With `Timer`, an unchecked exception ends the only thread and with it all other tasks.

### Follow-ups
- **Does Spring's @Scheduled behave the same way?** Spring catches and logs exceptions of repeated tasks by default, so the next run takes place. A hanging run is still a problem.
- **What happens if one run takes longer than the period?** The next run starts late, right after the current one. The runs do not overlap.

## Count matching orders in parallel with an ExecutorService
id: coding-parallel-count
level: intermediate
type: coding

Write a method that counts the values in an `int[]` that are greater than a limit. Use a given number of threads, and split the array into blocks of nearly equal size.

- Array `1, 2, …, 1000`, limit 900, 4 threads: result `100`
- An empty array gives `0`
- More threads than elements must work

Each block should count locally. The tasks must not share a counter.

### Short answer
I calculate the borders of each block, create one `Callable<Integer>` for each, and pass the list to `invokeAll`. Each task counts in a local variable and returns it. In the end the main thread adds the partial results. No lock is needed, because nothing is shared for writing.

### Explanation
The main idea is to **avoid shared state**. An `AtomicInteger` that all threads increase would be correct, but the threads would compete for the same memory location and could be slower than one thread.

For the borders, `(long) n * i / parts` gives blocks whose sizes differ by at most one. The `long` prevents an overflow for large arrays. If there are more parts than elements, some blocks are empty, which is harmless.

Reading the array from several threads is safe here. It was filled before the tasks were submitted, and `submit` guarantees that the tasks see these values.

Say when it is worth it: for a thousand numbers, the overhead is larger than the gain. For real data volumes, `Arrays.stream(values).parallel().filter(...).count()` is shorter.

Time is O(n / p) for each of the p threads plus O(p) for the sum. Extra space is O(p).

### Solution
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

public class Main {
    static int countAbove(int[] amounts, int limit, int threads) throws InterruptedException {
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            int from = (int) ((long) amounts.length * i / threads);
            int to = (int) ((long) amounts.length * (i + 1) / threads);
            tasks.add(() -> {
                int count = 0;
                for (int k = from; k < to; k++) if (amounts[k] > limit) count++;
                return count;
            });
        }
        try (var pool = Executors.newFixedThreadPool(threads)) {
            int total = 0;
            for (Future<Integer> part : pool.invokeAll(tasks)) total += part.get();
            return total;
        } catch (ExecutionException e) {
            throw new IllegalStateException("counting failed", e.getCause());
        }
    }

    public static void main(String[] args) throws InterruptedException {
        int[] amounts = IntStream.rangeClosed(1, 1000).toArray();
        System.out.println(countAbove(amounts, 900, 4));
        System.out.println(countAbove(new int[0], 900, 4));
        System.out.println(countAbove(new int[] {5, 950}, 900, 8));
    }
}
```
```text
100
0
1
```

### Remember
- Split, count locally, combine at the end.
- `invokeAll` waits for all tasks and keeps their order.
- Unwrap the `ExecutionException` and keep the cause.

### Common wrong answers
- "Use a shared int and increase it in each task." `count++` is not atomic, so results get lost.
- "Block size = n / threads, and that is all." The remainder at the end of the array would be ignored.

### Follow-ups
- **Would you create the pool inside the method in production?** No. Pass an executor in, so that threads are reused and limited for the whole application.
- **How many threads are useful here?** About as many as there are processors, because the task only calculates.

## Ask several suppliers for a price at the same time with a common deadline, using threads
id: coding-deadline
level: advanced
type: coding

A shop asks several suppliers for a price. All calls run at the same time. After a given time the method returns the prices that have arrived. Suppliers that fail or are too slow are left out, and slow calls must be cancelled.

- `north` answers 20, `south` fails, `east` answers 18, `west` needs a minute
- With a deadline of one second the result is `{east=18, north=20}`
- The method returns after about one second, not after a minute

### Short answer
I start one virtual thread for each supplier and use `invokeAll` with a time limit. It waits for all tasks or until the deadline, and it cancels the rest. Then I look at the state of each future and take only the successful ones.

### Explanation
`invokeAll(tasks, timeout, unit)` does nearly everything that is required:

- It gives one **common** deadline. A loop with `get(1, SECONDS)` for each future could take one second for each supplier in the worst case.
- After the deadline it cancels unfinished tasks with an interrupt.
- All returned futures are done, so `state()` and `resultNow()`, both since Java 19, can be used without waiting.

Virtual threads fit, because the calls mostly wait. The surrounding `try` calls `close()`, which waits for the cancelled tasks to end. If a supplier call ignores the interrupt, `close()` waits too long. So each call also needs its own read timeout.

The result distinguishes only success and "not available". In production, log the difference between `FAILED` and `CANCELLED`, because one points to an error and the other to a slow partner.

With n suppliers there are n threads, and the method takes at most about the deadline.

### Solution
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class Main {
    static Map<String, Integer> prices(Map<String, Callable<Integer>> suppliers, long millis)
            throws InterruptedException {
        List<String> names = new ArrayList<>(suppliers.keySet());
        List<Callable<Integer>> calls = names.stream().map(suppliers::get).toList();
        Map<String, Integer> result = new TreeMap<>();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Integer>> futures = executor.invokeAll(calls, millis, TimeUnit.MILLISECONDS);
            for (int i = 0; i < names.size(); i++) {
                Future<Integer> f = futures.get(i);
                if (f.state() == Future.State.SUCCESS) result.put(names.get(i), f.resultNow());
            }
        }
        return result;
    }

    public static void main(String[] args) throws InterruptedException {
        Map<String, Callable<Integer>> suppliers = Map.of(
                "north", () -> 20,
                "south", () -> { throw new IllegalStateException("status 500"); },
                "east", () -> 18,
                "west", () -> { Thread.sleep(60_000); return 1; });
        long start = System.nanoTime();
        System.out.println(prices(suppliers, 1000));
        System.out.println("in time: " + (System.nanoTime() - start < 10_000_000_000L));
    }
}
```
```text
{east=18, north=20}
in time: true
```

### Remember
- One deadline for all calls, not one for each `get`.
- `invokeAll` with a limit cancels what is not finished.
- A cancelled call ends only if it reacts to the interrupt.

### Common wrong answers
- "Call get with a timeout in a loop." The limits add up, and the tasks continue to run in the background.
- "Use invokeAny." It returns only one result and drops the others.

### Follow-ups
- **How would you return early when three prices are enough?** Use an `ExecutorCompletionService`, take finished futures one by one, and cancel the rest after the third.
- **What does structured concurrency add?** Subtasks live inside a block, are cancelled together, and appear as a group in thread dumps. It is still a preview feature in Java 25.
