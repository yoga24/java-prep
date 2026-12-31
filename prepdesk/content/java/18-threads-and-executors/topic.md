---
title: Threads and executors
day: 8
minutes: 55
summary: Explain the life of a thread, how to stop it safely, how executors manage tasks, and when virtual threads are the better choice.
---
## In simple words

A **thread** is a worker inside your program. It executes instructions one after the other. A program with several threads can do several things at the same time.

Think of a restaurant kitchen. One cook can prepare only one dish at a time. With four cooks, four dishes make progress. But the cooks share the fridge and the stove, so they need rules.

Hiring a new cook for each dish would be slow and expensive. A kitchen has a fixed team and a board with orders. Each free cook takes the next order. In Java this is an **executor**: you hand in tasks, and a team of threads works through them.

Three words help to keep things apart:

1. A **task** is the work: a `Runnable` or a `Callable`.
2. A **thread** is the worker that executes it.
3. An **executor** decides which worker executes which task, and when.

Since Java 21 there are also **virtual threads**. They are so cheap that you can have one for each task, even with many thousands of tasks that wait for a database or a network.

## In detail

### Creating and starting

```java
Runnable task = () -> System.out.println(Thread.currentThread().getName());
Thread platform = Thread.ofPlatform().name("mail-1").start(task);
Thread virtual = Thread.ofVirtual().name("order-1").start(task);
Thread classic = new Thread(task, "report-1");
classic.start();
```

`start()` asks the JVM to create a new thread, which then calls `run()`. If you call `run()` yourself, no thread is created. The code runs in the current thread like any other method.

### States

`Thread.getState()` returns one of six values:

| State | Meaning |
|---|---|
| `NEW` | Created, but not started |
| `RUNNABLE` | Running, or ready and waiting for a processor |
| `BLOCKED` | Waiting to enter a `synchronized` block |
| `WAITING` | Waiting without a time limit: `wait()`, `join()`, a `Lock` |
| `TIMED_WAITING` | Waiting with a limit: `sleep(ms)`, `wait(ms)`, `join(ms)` |
| `TERMINATED` | `run()` has ended, normally or with an exception |

```diagram flow The life of a thread
NEW -> RUNNABLE -> TERMINATED
RUNNABLE -[synchronized is taken]-> BLOCKED
RUNNABLE -[wait, join, Lock]-> WAITING
RUNNABLE -[sleep, wait with limit]-> TIMED_WAITING
```

From the three waiting states a thread returns to `RUNNABLE`. A terminated thread can never be started again.

### Stopping

Java has no safe way to kill a thread from outside. `Thread.stop()` only throws an `UnsupportedOperationException` since Java 20. Instead, one thread **asks** another to stop with `interrupt()`. This sets a flag. Methods such as `sleep`, `wait`, `join` and `BlockingQueue.take` notice the flag, clear it and throw `InterruptedException`. Code that only calculates has to check the flag itself.

### Executors

`ExecutorService` takes tasks and manages the threads. `submit` returns a `Future`, which will hold the result or the exception.

| Factory method | Threads | Typical use |
|---|---|---|
| `newFixedThreadPool(n)` | n, tasks wait in an unbounded queue | Limited parallel work |
| `newCachedThreadPool()` | As many as needed, idle ones end after 60 seconds | Short tasks with a known limit from elsewhere |
| `newSingleThreadExecutor()` | One | Tasks that must run in order |
| `newScheduledThreadPool(n)` | n core threads | Delayed and repeated tasks |
| `newWorkStealingPool()` | Based on the number of processors | Many small independent calculations |
| `newVirtualThreadPerTaskExecutor()` | One new virtual thread for each task | Many tasks that mostly wait |

## Internal working

### Platform threads

A platform thread is a thin wrapper around a thread of the operating system. The system reserves memory for its stack, often 1 or 2 MB of address space, and switches between threads itself. Creating such a thread takes noticeable time, and some thousands of them are a practical limit on many systems.

### A pool worker

A pool thread runs a loop. It takes a task from a queue, runs it and takes the next one. This is why a pool thread does not end after a task, and why its `ThreadLocal` values survive from task to task.

```diagram flow The path of a submitted task
submit(callable) -> FutureTask -> queue -> worker thread -> result or exception in the Future -> get()
```

`submit` wraps the task in a `FutureTask`. This object catches every exception and stores it. The exception appears only when somebody calls `get()`, wrapped in an `ExecutionException`. With `execute`, the exception ends the worker thread and goes to the uncaught exception handler. The pool then replaces the worker.

### Virtual threads

A virtual thread is an ordinary Java object managed by the JVM. To run, it is **mounted** on a platform thread, called its **carrier**. When it waits in a blocking call, the JVM copies its stack to the heap and **unmounts** it. The carrier is then free for another virtual thread.

```diagram layers How virtual threads run
Many virtual threads: one for each task, stacks on the heap
Carriers: by default as many platform threads as processors
Operating system: schedules only the carriers
```

If a virtual thread cannot be unmounted while it waits, it is **pinned** and blocks its carrier. In Java 21 to 23 this happened inside `synchronized` blocks. **Since Java 24** `synchronized` no longer pins. The remaining cases are rare, mainly waiting while a native method is on the stack.

The six states exist for virtual threads too. They are always daemon threads, and their priority cannot be changed.

## Real-world examples

- **Web servers.** Each request runs in its own thread. Many Java servers can use virtual threads for this, so a slow downstream service does not use up a small pool.
- **Calling three services for one page.** Stock, price and reviews are loaded in parallel. The page then takes as long as the slowest call, not the sum.
- **Background jobs.** A scheduled executor removes expired carts every ten minutes.
- **Ordered processing.** Account movements of one customer go to a single-thread executor, so they are applied in the order in which they arrived.
- **Parallel calculation.** A price simulation is split into as many parts as there are processors.

## Code walkthrough

The program calculates order totals in a pool, handles a failing task and stops a worker with an interrupt.

```java run
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Main {
    static int total(int orderId) {
        if (orderId == 3) throw new IllegalStateException("order 3 is damaged");
        return orderId * 100;
    }

    public static void main(String[] args) throws InterruptedException {
        List<Callable<Integer>> tasks = List.of(() -> total(1), () -> total(2), () -> total(3));

        try (var pool = Executors.newFixedThreadPool(2)) {
            for (Future<Integer> f : pool.invokeAll(tasks)) {
                try {
                    System.out.println("total " + f.get());
                } catch (ExecutionException e) {
                    System.out.println("failed: " + e.getCause().getMessage());
                }
            }
        }

        CountDownLatch started = new CountDownLatch(1);
        Thread poller = Thread.ofPlatform().name("poller").start(() -> {
            try {
                started.countDown();
                Thread.sleep(60_000);
                System.out.println("never printed");
            } catch (InterruptedException e) {
                System.out.println("poller cleans up");
            }
        });
        started.await();
        poller.interrupt();
        poller.join();
        System.out.println(poller.getState());
    }
}
```

```text
total 100
total 200
failed: order 3 is damaged
poller cleans up
TERMINATED
```

1. Each `Callable` returns a value and may throw. The pool has two threads for three tasks, so one task waits in the queue.
2. `invokeAll` waits until all tasks are finished. It returns the futures in the order of the tasks, not in the order of completion.
3. The third task fails. The exception is stored in its `Future`. `get()` throws an `ExecutionException`, and `getCause()` gives the original one.
4. `ExecutorService` is `AutoCloseable` since Java 19. At the end of the `try` block, `close()` stops the acceptance of tasks and waits for the running ones.
5. The poller would sleep for a minute. `interrupt()` ends the sleep at once with an `InterruptedException`. If the interrupt comes just before `sleep`, the flag is already set and `sleep` throws immediately. So the result is the same.
6. `join()` waits for the end of the thread. After that the state is certainly `TERMINATED`.

## Advantages and disadvantages

| Advantages of several threads | Disadvantages |
|---|---|
| Waiting for one thing does not stop everything | Shared data needs protection |
| Uses all processors for calculations | Errors depend on timing and are hard to repeat |
| Independent tasks finish earlier | Each platform thread costs memory and switching time |
| Slow work can move to the background | Exceptions can disappear if nobody reads the `Future` |

An executor removes part of the cost: threads are reused, the number is limited, and there is one place for shutdown and monitoring. It adds the danger of a queue that grows without limit.

## Comparison

| | Platform thread | Virtual thread |
|---|---|---|
| Final since | Java 1.0 | Java 21 |
| Managed by | Operating system | JVM |
| Reasonable number | Hundreds to some thousands | Very many, limited by heap memory |
| Good for | Calculations, few long-lived threads | Tasks that mostly wait |
| Pool | Yes | No, create one for each task |
| Daemon | Your choice | Always |
| Speed of one calculation | Same | Same |

| | `Runnable` | `Callable<V>` |
|---|---|---|
| Method | `void run()` | `V call() throws Exception` |
| Result | None | Yes |
| Checked exceptions | Must be handled inside | Allowed |
| Accepted by `new Thread(...)` | Yes | No |
| `submit` returns | `Future<?>` | `Future<V>` |

## Common mistakes

- **Calling `run()` instead of `start()`.** Everything runs in the current thread.
- **Swallowing `InterruptedException`.** An empty `catch` block destroys the request to stop. Pass the exception on, or restore the flag with `Thread.currentThread().interrupt()`.
- **Forgetting `shutdown()`.** Threads of a normal pool are not daemon threads, so the program does not end.
- **Ignoring the `Future` of `submit`.** Exceptions disappear without a trace in the log.
- **Leaving a value in a `ThreadLocal`.** The next task on the same pool thread sees the data of another user.
- **Creating a pool for each request.** This creates threads all the time, and often they are never stopped.
- **Pooling virtual threads.** They are made to be created and thrown away.

## Best practices

1. Submit tasks to an executor. Create threads by hand only for special cases.
2. Give threads names. A thread dump with `order-import-3` is much more useful than `pool-7-thread-3`.
3. Use `try` with resources for executors with a short life, since Java 19.
4. Always set a time limit when you wait: `get(2, SECONDS)`, `awaitTermination(30, SECONDS)`.
5. Treat an interrupt as a polite request to stop: clean up and return soon.
6. Remove `ThreadLocal` values in a `finally` block.
7. Use virtual threads for blocking work. Limit the use of scarce resources with a `Semaphore`, not with the number of threads.
8. For calculations, use about as many platform threads as there are processors.

## Production scenarios

### The service stops answering, but the processor is idle

A thread dump shows all 200 request threads in `TIMED_WAITING` or `RUNNABLE` inside a socket read to one partner system. The partner became slow, and every thread waits for it.

- **Now:** switch off or limit calls to the partner.
- **Fix:** connect and read timeouts for every remote call, and a separate limit for each partner.
- **Note:** virtual threads avoid the lack of threads, but not the wait. Without timeouts, requests and memory still pile up.

### A user sees the name of another user

A filter stores the current user in a `ThreadLocal` and does not remove it. The pool thread later handles a request without login and still finds the old value. Set the value before the call and remove it in `finally`. The same mistake with large objects shows up as a memory leak.

### Deployments take 30 seconds longer than needed

The process is asked to stop, but a worker catches `InterruptedException`, logs it and continues its loop. After 30 seconds the platform kills the process, and a half-written file remains. The loop must end on an interrupt, and the shutdown code should call `shutdown`, wait with a limit, and then call `shutdownNow`.

## Quick revision

- `start()` creates a thread, `run()` is only a method call. A thread starts once.
- States: `NEW`, `RUNNABLE`, `BLOCKED`, `WAITING`, `TIMED_WAITING`, `TERMINATED`.
- `Callable` returns a value and may throw checked exceptions. `Runnable` cannot.
- `interrupt()` is a request. `InterruptedException` clears the flag.
- `execute` sends an exception to the handler, `submit` hides it in the `Future`.
- `shutdown` finishes the queue, `shutdownNow` interrupts and returns waiting tasks, `close` waits (Java 19).
- The JVM ends when the last non-daemon thread ends.
- `ThreadLocal` in a pool: always `remove()` in `finally`.
- Virtual threads: final in Java 21, for waiting and not for calculating, do not pool them.
- `synchronized` pinned virtual threads until Java 23, not since Java 24.
