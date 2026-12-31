---
title: CompletableFuture, ConcurrentHashMap and thread pools
day: 10
minutes: 65
summary: Explain how a thread pool accepts work, how to combine asynchronous calls safely, and how ConcurrentHashMap lets many threads share data.
---
## In simple words

Many programs wait more than they calculate. A checkout page waits for the price service, the stock service and the payment service. If it calls them one after the other, the waiting times add up. If it calls them at the same time, the customer waits only for the slowest one.

Three tools help with this:

- A **thread pool** is a team of workers with a list of open jobs. You hand in a job, and a free worker takes it. The workers stay, so you do not pay for a new thread each time.
- A **CompletableFuture** is a receipt for a result that comes later. You can write on the receipt what should happen next: "when the price is there, add the tax".
- A **ConcurrentHashMap** is a shared table that many workers can read and change at the same time without damaging it.

Think of a restaurant kitchen. The cooks are the pool. The order slips on the wall are the queue. If guests order faster than the cooks can work, the wall fills up. A good kitchen then says "please wait" or "sorry, we are full". A bad one accepts every order, and all guests wait for hours. The size of the team and the length of the wall are the two important decisions.

## In detail

### Thread pools

`ThreadPoolExecutor` is the class behind most pools. Its constructor shows all decisions:

| Setting | Meaning |
|---|---|
| `corePoolSize` | Threads that are kept, even when idle |
| `maximumPoolSize` | Upper limit, used only when the queue refuses a task |
| `keepAliveTime` | How long an extra thread may be idle before it ends |
| `workQueue` | Where tasks wait |
| `threadFactory` | Creates threads, so it is the place for names |
| `handler` | What happens when a task cannot be accepted |

The methods in `Executors` are shortcuts with fixed choices:

- `newFixedThreadPool(n)` has `n` threads and a queue **without a useful limit**.
- `newCachedThreadPool()` has no queue space at all and up to `Integer.MAX_VALUE` threads.
- `newSingleThreadExecutor()` has one thread and a queue without a useful limit.
- `newVirtualThreadPerTaskExecutor()` (Java 21) starts one virtual thread for each task. It is not a pool, because nothing is reused.

### CompletableFuture

A `CompletableFuture<T>` is either not complete, complete with a value, or complete with an exception. Methods fall into groups:

| Need | Method |
|---|---|
| Start work | `supplyAsync`, `runAsync` |
| Change a result | `thenApply` |
| Use a result that starts another asynchronous call | `thenCompose` |
| Combine two independent results | `thenCombine` |
| Wait for many | `allOf`, `anyOf` |
| React to errors | `exceptionally`, `handle`, `whenComplete` |
| Limit the waiting time (Java 9) | `orTimeout`, `completeOnTimeout` |
| Get the value | `join`, `get`, and `resultNow` since Java 19 |

Most methods exist in three forms: `thenApply(f)`, `thenApplyAsync(f)` and `thenApplyAsync(f, executor)`. The form decides **which thread** runs your function.

### ConcurrentHashMap

Reading takes no lock. Writing locks only one bucket, so threads that change different buckets do not wait for each other. The atomic methods `putIfAbsent`, `computeIfAbsent`, `compute` and `merge` do "check and change" as one step for one key. `null` is not allowed as key or value.

### Coordination tools

| Tool | Question it answers | Reusable |
|---|---|---|
| `CountDownLatch` | Have N events happened? | No |
| `CyclicBarrier` | Have all N threads arrived at this point? | Yes |
| `Semaphore` | May one more enter? At most N at the same time | Yes |
| `Phaser` | Like a barrier, but the number of parties can change | Yes |

## Internal working

### How a pool accepts a task

This order surprises most people:

```diagram flow What execute() does with a new task
new task -> fewer than core threads?
fewer than core threads? -[yes]-> start a core thread
fewer than core threads? -[no]-> does the queue accept it?
does the queue accept it? -[yes]-> task waits
does the queue accept it? -[no]-> fewer than max threads?
fewer than max threads? -[yes]-> start an extra thread
fewer than max threads? -[no]-> rejection handler
```

The queue comes **before** the extra threads. A pool with core 5, maximum 50 and an unlimited queue never grows past 5, because the queue never refuses.

An extra thread runs the new task directly. The tasks already in the queue keep waiting. So a later task can start before an earlier one.

Each worker is a loop: take a task from the queue, run it, repeat. If a task given to `execute` throws an exception, the worker thread ends and the pool starts a replacement. A task given to `submit` is wrapped in a `FutureTask`, which catches the exception and stores it in the `Future`.

### How a CompletableFuture runs the next step

A future keeps its result and a stack of dependent actions. When it completes, the completing thread takes the actions and starts them.

- If you add `thenApply` **before** completion, the completing thread normally runs the function.
- If you add it **after** completion, your own thread runs it at once.
- With `thenApplyAsync`, the function goes to an executor: the one you pass, or the default.

The default executor is `ForkJoinPool.commonPool()`, shared by the whole JVM and also by parallel streams. Its usual parallelism is the number of processors minus one. Up to Java 24, a new thread was started for each task if that parallelism was not above one. Since Java 25, the common pool is always used, with at least two workers for this purpose.

Exceptions travel down the chain. Steps such as `thenApply` are skipped until a step handles the error. On the way, the exception is wrapped once in a `CompletionException`.

### How ConcurrentHashMap works

The structure is the same as in `HashMap`: an array of buckets with lists or trees. The difference is how it is changed.

```diagram layers Writing to a bucket in ConcurrentHashMap
Empty bucket: one compare-and-set puts the first node in place, no lock
Bucket with nodes: synchronized on the first node, then list or tree is changed
Bucket already moved: a forwarding node sends the thread to help with the resize
Reading: volatile reads only, never waits for a writer
```

Growing is shared work. The table is copied in parts of at least 16 buckets, and writing threads that meet a moved bucket help to copy. Readers that meet a forwarding node continue in the new table.

The size is not one number, because all writers would then compete for it. The map keeps a base count and, under contention, several counter cells. `size()` adds them up, so it is only an estimate while others write. `mappingCount()` returns the same as a `long`.

Before Java 8, the map consisted of segments, 16 by default, each with its own lock. An answer that describes segments describes an old version.

## Real-world examples

- **A product page.** Price, stock and reviews come from three services. Start all three, combine them, and show the page without reviews if that call takes longer than 300 ms.
- **Sending emails after an order.** The request puts the job into a pool with a limited queue and returns. The customer does not wait for the mail server.
- **A limit for a partner.** The bank allows 20 parallel calls. A `Semaphore` with 20 permits protects the agreement, whatever the size of your pool.
- **Counting errors for each customer.** A `ConcurrentHashMap<String, LongAdder>` takes many updates each second with little waiting.
- **Starting a service.** A `CountDownLatch` holds back the traffic until three caches are filled.

## Code walkthrough

This program loads an order, then loads customer and discount at the same time, and falls back to no discount when that service fails.

```java run
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {
    record Order(int id, String customerId, int cents) {}

    static Order loadOrder(int id) { return new Order(id, "c7", 10_000); }
    static String loadName(String customerId) { return "Mia"; }
    static int loadDiscount(String customerId) {
        throw new IllegalStateException("discount service is down");
    }

    public static void main(String[] args) {
        try (ExecutorService io = Executors.newFixedThreadPool(4)) {
            CompletableFuture<String> invoice = CompletableFuture
                .supplyAsync(() -> loadOrder(42), io)
                .thenCompose(order -> {
                    var name = CompletableFuture.supplyAsync(() -> loadName(order.customerId()), io);
                    var percent = CompletableFuture
                        .supplyAsync(() -> loadDiscount(order.customerId()), io)
                        .exceptionally(error -> {
                            System.out.println("No discount: " + error.getCause().getMessage());
                            return 0;
                        });
                    return name.thenCombine(percent,
                        (n, p) -> n + " pays " + order.cents() * (100 - p) / 100 + " cents");
                })
                .orTimeout(2, TimeUnit.SECONDS);
            System.out.println(invoice.join());
        }
    }
}
```

```text
No discount: discount service is down
Mia pays 10000 cents
```

1. The pool `io` is passed to every `supplyAsync`. Nothing runs on the common pool.
2. `thenCompose` is used because the function returns another future. `thenApply` would give a future inside a future.
3. Name and discount are started before either is needed, so they run at the same time.
4. `exceptionally` stands directly behind the discount call. Only this call gets a fallback. An error in `loadOrder` would still fail the invoice.
5. The error arrives wrapped in a `CompletionException`, so the program asks `getCause()` for the original.
6. `orTimeout` limits the total time. `join` waits for the result.
7. `close()` at the end of `try` (Java 19) stops accepting tasks and waits for the running ones.

## Advantages and disadvantages

| Tool | Advantages | Disadvantages |
|---|---|---|
| Thread pool | Limits the load, reuses threads, one place for monitoring | Wrong sizes cause waiting, rejection or a full memory |
| `CompletableFuture` | Parallel calls and combined results without blocking | Stack traces are hard to read, cancellation does not stop the work |
| `ConcurrentHashMap` | Fast reading, little waiting, atomic methods for one key | No atomic action over several keys, size is an estimate |
| Virtual threads | Simple blocking code for many waiting tasks | No help for calculations, and other limits such as connections remain |

For new code that mostly waits, compare a chain of futures with plain blocking code on virtual threads. The second is often easier to read and to debug.

## Comparison

| | `Future` | `CompletableFuture` | Virtual threads with blocking code |
|---|---|---|---|
| Since | Java 5 | Java 8 | Java 21 |
| Get the result | Blocking `get` | Next step or `join` | The method simply returns it |
| Combine results | By hand | `thenCombine`, `allOf` | Start several, then wait |
| Errors | `ExecutionException` | `exceptionally`, `handle` | `try` and `catch` |
| Cancel stops the work | Yes, by interrupt, if the task reacts | No | Yes, by interrupt, if the task reacts |

| Queue | Effect in a pool |
|---|---|
| `ArrayBlockingQueue(n)` | Fixed limit. The pool grows to its maximum when it is full |
| `LinkedBlockingQueue()` | Practically no limit. The maximum size has no effect |
| `SynchronousQueue` | No waiting place. Each task needs a free or a new thread |
| `PriorityBlockingQueue` | Important tasks first, no limit |

| Rejection policy | What happens |
|---|---|
| `AbortPolicy` (default) | Throws `RejectedExecutionException` |
| `CallerRunsPolicy` | The submitting thread runs the task itself |
| `DiscardPolicy` | The task is dropped silently |
| `DiscardOldestPolicy` | The oldest waiting task is dropped, then the new one is tried again |

## Common mistakes

- **Expecting the pool to grow before the queue is full.** It grows only after the queue refuses.
- **Blocking calls on the common pool.** All parts of the application share its few threads.
- **Ignoring the `Future` from `submit`.** The exception is stored there and nobody sees it.
- **Waiting inside a pool for tasks of the same pool.** If all threads wait, nobody is left to work.
- **Calling `join` inside a stream that also starts the futures.** Streams are lazy, so each call finishes before the next one starts. Collect the futures in a list first.
- **Two steps on a ConcurrentHashMap.** `if (!map.containsKey(k)) map.put(k, v)` is not atomic. Use `putIfAbsent` or `computeIfAbsent`.
- **Changing the same map inside `computeIfAbsent`.** It can throw `IllegalStateException: Recursive update`.
- **Creating a pool in each request.** The threads add up, and unclosed pools are a leak.

## Best practices

1. Create a `ThreadPoolExecutor` with a bounded queue and an explicit rejection policy.
2. Give threads a name with a `ThreadFactory`. Thread dumps then explain themselves.
3. Use separate pools for separate dependencies, so that one slow service does not stop everything.
4. Always pass your own executor to `supplyAsync` for work that blocks.
5. Give every remote call its own timeout. `orTimeout` alone does not free the working thread.
6. Put the error handling near the call that may fail, and one last handler at the end of the chain.
7. Measure active threads, queue length, waiting time and rejected tasks.
8. Restore the interrupt flag when you catch `InterruptedException`.
9. Close pools: `shutdown`, then `awaitTermination`, then `shutdownNow`.

## Production scenarios

### Latency rises slowly, then the memory is full

A service uses `newFixedThreadPool(20)`. A database becomes slow. New tasks arrive faster than old ones finish, and the unlimited queue hides the problem. All processors look idle, but each request waits minutes in the queue.

- **See it:** export the queue length and the age of the oldest task.
- **Fix it:** a bounded queue, a quick rejection with a clear answer such as HTTP 503, and a timeout on the query.

### Everything hangs, and the processor is idle

A thread dump shows all pool threads in `CompletableFuture.join`. Each task started a subtask in the same pool and waits for it. The subtasks sit in the queue. Use a second pool for the subtasks, or combine with `thenCompose` instead of waiting.

### The customer id is missing in some log lines

The logging context lives in a `ThreadLocal`. After `supplyAsync` the code runs in another thread, so the value is gone, or it is left from an earlier task. Wrap each task: copy the context on submission, set it before running and restore it afterwards.

```java
static Runnable withContext(ThreadLocal<String> context, Runnable task) {
    String captured = context.get();
    return () -> {
        String before = context.get();
        context.set(captured);
        try {
            task.run();
        } finally {
            if (before == null) context.remove(); else context.set(before);
        }
    };
}
```

## Quick revision

- Order in a pool: core threads, then queue, then extra threads, then rejection.
- Unlimited queue: the maximum size never matters, and memory is the only limit.
- Threads for waiting work: processors × (1 + waiting time / calculating time), limited by what the other side can take.
- `execute` shows an exception in the thread's handler. `submit` hides it in the `Future`.
- `thenApply` changes a value, `thenCompose` starts another future, `thenCombine` joins two.
- Without `Async`, the completing thread or your own thread runs the function.
- `allOf` waits for all, even if one fails. Cancelling a CompletableFuture does not stop the work.
- `orTimeout` fails the future. The task keeps running.
- ConcurrentHashMap: compare-and-set for an empty bucket, a lock on the first node otherwise, no lock for reading.
- `size()` is an estimate, and iterators are weakly consistent: no exception, maybe old data.
