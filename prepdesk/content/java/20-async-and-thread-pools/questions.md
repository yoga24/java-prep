## Why do applications use thread pools instead of a new Thread for each task?
id: why-pools
level: basic
type: concept

### Short answer
A pool reuses threads and, more importantly, limits how many run at the same time. Creating a platform thread costs time and memory, and without a limit a traffic peak can create thousands of them. A pool also gives one place for the queue, for names, for monitoring and for a clean shutdown.

### Explanation
There are two separate reasons, and the second is the stronger one.

1. **Cost.** A platform thread is a thread of the operating system with its own stack. Starting one takes far longer than calling a method. For short tasks this cost can be larger than the work itself.
2. **Control.** A machine with 8 processors cannot calculate faster with 2,000 threads. It only loses time switching between them. A pool turns "how much may run at once" into a setting, and the queue turns "how much may wait" into another.

A pool also separates the two questions "what should be done" and "who does it". The code hands in a `Runnable` or `Callable`, and the pool can be changed without touching this code.

Since Java 21, virtual threads remove most of the first reason. They are cheap, so you create one for each task and never pool them. The second reason remains: a database with 30 connections still needs a limit, but now you express it with a `Semaphore` or with the connection pool itself.

### Example
```java
try (ExecutorService mails = Executors.newFixedThreadPool(4)) {
    Future<Integer> sent = mails.submit(() -> 3);
    mails.execute(() -> System.out.println("mail for order 42"));
}   // close() waits for both tasks, since Java 19
```

### Remember
- Reuse saves cost, the limit protects the system.
- The queue is part of the design, not a detail.
- Virtual threads are created for each task, not pooled.

### Common wrong answers
- "More threads always make it faster." For calculations, more threads than processors only add switching.
- "Virtual threads make limits unnecessary." They make waiting cheap. The database behind them has the same capacity as before.

### Follow-ups
- **What is the difference between Executor and ExecutorService?** `Executor` only has `execute`. `ExecutorService` adds `submit`, futures and shutdown.
- **What does submit return for a Runnable?** A `Future<?>` whose `get` returns `null` when the task is done, or throws if the task failed.

## How is CompletableFuture different from Future?
id: cf-vs-future
level: basic
type: concept

### Short answer
With a plain `Future` you can only ask whether it is done or block with `get`. A `CompletableFuture` lets you describe the next steps: transform the result, combine it with others and handle errors, without blocking a thread. You can also complete it yourself, which is where the name comes from.

### Explanation
A `Future` from Java 5 is the receipt for a task in a pool. To use the result you must stop and wait. If you have three of them, you wait for each, and you cannot say "continue when both are ready".

`CompletableFuture` (Java 8) implements `Future` and also `CompletionStage`, which contains the methods for the next steps. This changes three things:

- **Steps instead of waiting.** `thenApply`, `thenCompose` and `thenCombine` register functions that run when the value arrives.
- **Errors are part of the chain.** `exceptionally` and `handle` work like a `catch` for asynchronous code.
- **Completion from outside.** `complete(value)` connects code that works with callbacks, for example a message listener, to code that expects a future.

There is also a loss. `Future.cancel(true)` from a pool interrupts the thread. `CompletableFuture.cancel(true)` only marks the future as cancelled, because it does not know which thread is working for it.

Since Java 19, both have `resultNow()`, `exceptionNow()` and `state()` for futures that are already done.

### Example
```java run
import java.util.concurrent.CompletableFuture;

public class Main {
    public static void main(String[] args) {
        CompletableFuture<Integer> payment = new CompletableFuture<>();
        CompletableFuture<String> receipt = payment.thenApply(cents -> "Paid " + cents);
        System.out.println(receipt.isDone());
        payment.complete(1999);                 // for example from a message listener
        System.out.println(receipt.join());
        System.out.println(payment.complete(5) + " " + payment.join());
    }
}
```
```text
false
Paid 1999
false 1999
```

### Remember
- `Future`: ask or block. `CompletableFuture`: describe what comes next.
- It can be completed once. Later calls to `complete` return `false`.
- Cancelling it does not interrupt the work.

### Common wrong answers
- "CompletableFuture makes a blocking call non-blocking." The call still blocks a thread, only a different one.
- "get and join are the same." `get` throws checked exceptions and wraps errors in `ExecutionException`. `join` throws the unchecked `CompletionException`.

### Follow-ups
- **What is CompletionStage?** The interface with the methods for next steps. It has no `join` or `complete`, so it suits as a return type when callers should not complete the future.
- **How do you create a future that is already done?** With `CompletableFuture.completedFuture(value)` or `failedFuture(error)`, which exists since Java 9.

## What is the difference between thenApply, thenCompose and thenCombine?
id: apply-compose-combine
level: basic
type: concept

### Short answer
`thenApply` changes the value with a normal function. `thenCompose` is for a function that itself returns a future, and it removes the nesting. `thenCombine` waits for two independent futures and joins their results. It is the same difference as between `map` and `flatMap`, plus one method for pairs.

### Explanation
Choose by asking what the next function returns and what it needs:

| Next step | Method | Result type |
|---|---|---|
| `Order -> String` | `thenApply` | `CompletableFuture<String>` |
| `Order -> CompletableFuture<Customer>` | `thenCompose` | `CompletableFuture<Customer>` |
| `(Price, Stock) -> Offer` | `thenCombine` | `CompletableFuture<Offer>` |

If you use `thenApply` with a function that returns a future, you get `CompletableFuture<CompletableFuture<Customer>>`. The outer one is complete before the customer is loaded, and an error of the inner call does not reach the error handler of the outer chain. This is a real bug in code that ignores the inner future.

`thenCompose` describes a **sequence**: the second call needs the result of the first. `thenCombine` describes **parallel** work, but only if both futures were started before. The method itself starts nothing.

For results that nobody uses, there are `thenAccept` (takes the value, returns nothing) and `thenRun` (takes nothing).

### Example
```java run
import java.util.concurrent.CompletableFuture;

public class Main {
    static CompletableFuture<String> customerOf(int order) {
        return CompletableFuture.supplyAsync(() -> "Mia");
    }
    static CompletableFuture<Integer> totalOf(int order) {
        return CompletableFuture.supplyAsync(() -> 250);
    }

    public static void main(String[] args) {
        CompletableFuture<Integer> orderId = CompletableFuture.completedFuture(42);
        CompletableFuture<String> upper = orderId
            .thenCompose(Main::customerOf)
            .thenApply(String::toUpperCase);
        CompletableFuture<Integer> total = orderId.thenCompose(Main::totalOf);
        System.out.println(upper.thenCombine(total, (name, sum) -> name + " owes " + sum).join());
    }
}
```
```text
MIA owes 250
```

### Remember
- The function returns a value: `thenApply`. It returns a future: `thenCompose`.
- `thenCombine` joins two futures that are already running.
- A future inside a future is almost always a mistake.

### Common wrong answers
- "thenCompose runs both in parallel." It runs them one after the other, since the second needs the first.
- "thenApply runs in a new thread." Without `Async` it uses the completing thread or the calling thread.

### Follow-ups
- **How do you combine more than two?** Use `allOf(...)` and then read each future with `join`, which does not block any more at that point.
- **What does thenAcceptBoth do?** The same as `thenCombine`, but for a function without a result.

## How do exceptionally, handle and whenComplete differ in a CompletableFuture?
id: cf-errors
level: intermediate
type: concept

### Short answer
`exceptionally` runs only after an error and returns a replacement value. `handle` always runs, gets the value or the error, and returns a new result. `whenComplete` also always runs, but only observes: the original value or error passes through. I use them for fallback, for conversion and for logging, in this order.

### Explanation
| Method | Runs on success | Runs on error | Can change the result |
|---|---|---|---|
| `exceptionally(e -> value)` | No | Yes | Yes, repairs the error |
| `handle((v, e) -> result)` | Yes | Yes | Yes |
| `whenComplete((v, e) -> ...)` | Yes | Yes | No |

**The position matters.** An error skips all normal steps until a handler repairs it. A handler covers only the steps before it. Put a fallback directly behind the call it belongs to, and a general handler at the end.

**The type of the exception matters.** When an exception passes from one stage to the next, it is wrapped in a `CompletionException`. But if you call `completeExceptionally(error)` and register `exceptionally` on this same future, the handler gets the original object. So code such as `if (e instanceof TimeoutException)` works in one place and fails in another. Unwrap it first.

**A handler can fail too.** If `whenComplete` throws and the stage was successful, the result becomes that new error. If the stage had already failed, the first error is kept.

Since Java 12, `exceptionallyCompose` allows a fallback that is itself asynchronous, for example asking a second server.

### Example
```java run
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

public class Main {
    static Throwable root(Throwable e) {
        return e instanceof CompletionException && e.getCause() != null ? e.getCause() : e;
    }

    public static void main(String[] args) {
        CompletableFuture<Integer> stock = new CompletableFuture<>();
        var direct = stock.exceptionally(e -> {
            System.out.println(e.getClass().getSimpleName());
            return 0;
        });
        var later = stock.thenApply(n -> n + 1)
            .exceptionally(e -> {
                System.out.println(e.getClass().getSimpleName() + " / " + root(e).getMessage());
                return 0;
            });
        stock.completeExceptionally(new IllegalStateException("stock service down"));
        System.out.println(direct.join() + later.join());
    }
}
```
```text
CompletionException / stock service down
IllegalStateException
0
```

### Remember
- Repair with `exceptionally`, convert with `handle`, observe with `whenComplete`.
- Unwrap `CompletionException` before you check the type.
- A chain without any handler and without `join` loses its error silently.

### Common wrong answers
- "whenComplete swallows the exception." It passes the error on. Only `exceptionally` and `handle` end it.
- "One handler at the start protects the whole chain." It only sees errors of earlier steps.

### Follow-ups
- **Why did the later handler print first in the example?** Dependent actions are kept on a stack, so the last one added often runs first. The order is not specified, and code must not rely on it.
- **How do you retry?** Use `exceptionallyCompose` with a new call, a counter and a delay from `CompletableFuture.delayedExecutor`.

## On which thread does a thenApply function run?
id: callback-thread
level: intermediate
type: tricky

### Short answer
It depends on timing. If the future is not complete when I call `thenApply`, the thread that completes it normally runs the function. If it is already complete, my own thread runs it immediately. If I need a certain thread, I use `thenApplyAsync` with an executor.

### Explanation
The method without `Async` gives no promise beyond "no new task is created for it". This has two practical effects.

**A slow function can block the wrong thread.** Asynchronous HTTP or messaging clients complete futures on a small number of internal threads. If your `thenApply` then does a database query, it occupies such a thread, and all other connections wait. The same code looks harmless in a test with a completed future.

**The thread can change between two runs.** On a fast day the result is there before `thenApply` is called, and the request thread does the work. On a slow day a pool thread does it. Code that reads a `ThreadLocal` works in one case and fails in the other.

`thenApplyAsync(f)` always hands the function to the default executor of the future, the common pool. `thenApplyAsync(f, executor)` uses yours. The price is one more hand-over between threads, which is unnecessary for a small calculation.

A useful rule: short functions that only calculate may use `thenApply`. Everything that blocks, takes long or needs a context gets `Async` with an executor.

### Example
```java run
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

public class Main {
    static String thread() { return Thread.currentThread().getName(); }

    public static void main(String[] args) {
        try (var db = Executors.newSingleThreadExecutor(r -> new Thread(r, "db-1"))) {
            var done = CompletableFuture.completedFuture("order");
            System.out.println(done.thenApply(o -> thread()).join());
            System.out.println(done.thenApplyAsync(o -> thread(), db).join());

            var open = new CompletableFuture<String>();
            var step = open.thenApply(o -> thread());
            db.execute(() -> open.complete("order"));
            System.out.println(step.join());
        }
    }
}
```
```text
main
db-1
db-1
```

### Remember
- Already complete: the calling thread. Not complete: normally the completing thread.
- `Async` without an executor means the common pool.
- Never block in a function that may run on a thread of a network library.

### Common wrong answers
- "thenApply always runs in the same thread as supplyAsync." Not if the future was already complete when you added the step.
- "thenApplyAsync continues in the pool I gave to supplyAsync." It does not remember that pool. Pass it again.

### Follow-ups
- **Can you change the default executor?** Yes, since Java 9 by overriding `defaultExecutor()` in a subclass. Overriding `newIncompleteFuture()` keeps the subclass for later stages.
- **Can a thread that calls join also run dependent functions?** Yes. A thread that waits in `join`, or adds a step at that moment, may help to run functions that are ready. This is one more reason not to depend on the thread.

## In which order does ThreadPoolExecutor use core threads, queue and maximum threads?
id: core-queue-max
level: intermediate
type: concept

### Short answer
First it starts threads up to the core size. After that, new tasks go into the queue. Only if the queue refuses a task does the pool start extra threads up to the maximum. If the maximum is reached too, the rejection handler decides.

### Explanation
The surprise is that the queue comes before the extra threads. Consider core 10, maximum 100:

- **With `new LinkedBlockingQueue<>()`** the queue accepts practically everything. The pool never has more than 10 threads. The number 100 is only decoration.
- **With `new ArrayBlockingQueue<>(50)`** the 61st waiting or running task starts thread 11. With 100 threads and 50 waiting tasks, number 151 is rejected.
- **With `new SynchronousQueue<>()`** the queue accepts a task only if a thread is waiting for one at that moment. So the pool grows directly. The cached pool works this way.

**Core threads are started for new tasks even when other core threads are idle.** The pool fills up to the core size first and only then reuses. `prestartAllCoreThreads()` starts them early, which avoids slow first requests.

**Extra threads end** after `keepAliveTime` without work. Core threads stay, unless you call `allowCoreThreadTimeOut(true)`.

If you want "grow first, then queue", the simple solution is core size = maximum size with `allowCoreThreadTimeOut(true)`. The pool then uses all threads before it queues, and shrinks when idle.

### Example
```java
ThreadPoolExecutor orders = new ThreadPoolExecutor(
    20, 20, 30, TimeUnit.SECONDS,
    new ArrayBlockingQueue<>(200),
    Thread.ofPlatform().name("orders-", 1).factory(),
    new ThreadPoolExecutor.AbortPolicy());
orders.allowCoreThreadTimeOut(true);   // idle threads end after 30 seconds
```

### Remember
- Core, queue, maximum, rejection.
- An unlimited queue makes the maximum size meaningless.
- An extra thread takes the new task, not the oldest waiting one.

### Common wrong answers
- "It grows to the maximum and then queues." This is the most common mistake about this class.
- "A larger maximum fixes long waiting times." Not if the queue never refuses a task.

### Follow-ups
- **What happens with core size 0 and an unlimited queue?** The first task is queued, and the pool starts one thread, because at least one is needed. It then works with a single thread.
- **Can you change the sizes while the pool runs?** Yes, with `setCorePoolSize` and `setMaximumPoolSize`. The queue capacity of an `ArrayBlockingQueue` cannot be changed.

## Which rejection policies does ThreadPoolExecutor have, and when do you use each?
id: rejection-policies
level: intermediate
type: concept

### Short answer
`AbortPolicy` is the default and throws `RejectedExecutionException`. `CallerRunsPolicy` lets the submitting thread do the work, which slows the producer down. `DiscardPolicy` and `DiscardOldestPolicy` drop tasks silently. For requests I prefer a quick, visible rejection. For batch work, caller-runs is often a good fit.

### Explanation
A rejection happens in two cases: the pool is full, or it has been shut down.

| Policy | Good for | Danger |
|---|---|---|
| `AbortPolicy` | Requests: answer "busy" at once | Callers must handle the exception |
| `CallerRunsPolicy` | A producer that reads a file or a queue | Blocks the calling thread for the whole task |
| `DiscardPolicy` | Data that is worthless when late, such as a live position | Nobody notices the loss |
| `DiscardOldestPolicy` | Only the newest value matters | With a priority queue, "oldest" is the most important task |

**CallerRunsPolicy needs care.** If the caller is a thread of the web server, it now does background work and accepts no requests. If the caller is the event thread of a network library, the whole connection handling stops. Also, order is lost: the rejected task runs before the waiting ones.

**After a shutdown, CallerRunsPolicy drops the task silently.** It does not run it and does not throw. For work that must not be lost, this matters during a deployment.

A rejected task that came from `submit` with a discard policy leaves a `Future` that never completes. A thread that calls `get()` without a timeout waits forever.

Whatever you choose, count the rejections. A small custom handler can do both:

### Example
```java
AtomicLong rejected = new AtomicLong();
RejectedExecutionHandler countAndFail = (task, pool) -> {
    rejected.incrementAndGet();
    throw new RejectedExecutionException("order pool is full, waiting: " + pool.getQueue().size());
};
```

### Remember
- The default throws an exception.
- Caller-runs slows down the producer, which may be exactly right or very wrong.
- Discarding without a counter hides data loss.

### Common wrong answers
- "CallerRunsPolicy never loses a task." It does after the pool was shut down.
- "The submit method blocks when the pool is full." It never waits for a free place. A limit with waiting needs a `Semaphore` or a custom handler.

### Follow-ups
- **How do you make the producer wait instead?** Take a permit from a `Semaphore` before `execute` and release it in the `finally` of the task.
- **What should a web service do after a rejection?** Answer quickly, for example with status 503 and a `Retry-After` header, so that clients can slow down.

## How do you choose the size of a thread pool?
id: pool-size
level: advanced
type: concept

### Short answer
For pure calculation I start with the number of processors. For tasks that wait, I use processors × (1 + waiting time / calculating time) as a first estimate. Then I limit it by what the dependency can take, for example the number of database connections. Finally I check with a load test, because the formula is only a start.

### Explanation
**The formula.** A task that calculates 10 ms and waits 90 ms uses a processor for 10% of its time. On 8 processors, 8 × (1 + 90 / 10) = 80 threads keep them busy. With only 8 threads, the processors would be idle most of the time.

**The second view: Little's law.** Tasks in progress = arrival rate × time for each task. 200 requests per second with 100 ms each mean 20 tasks in progress on average. A pool with 80 threads is then larger than needed, and a pool with 15 can never keep up. This law tells you the need, the first formula tells you what the processors allow.

**The third limit is the other side.** If the database pool has 30 connections, 80 threads only move the queue to the connection pool. If a partner allows 20 parallel calls, 20 is your number.

**The queue belongs to the same decision.** The waiting time is about queue length × task time / threads. With 20 threads, 100 ms for each task and an accepted waiting time of 500 ms, the queue should hold about 100 tasks. A longer queue only stores requests whose clients have already given up.

**In a container,** `Runtime.availableProcessors()` follows the CPU limit. A limit of 2 on a machine with 64 processors gives 2, and the common pool then has a parallelism of 1.

With virtual threads you do not size a pool for waiting tasks. You size the limits around the scarce resources.

### Example
```java run
public class Main {
    static int threads(int processors, double waitMs, double cpuMs) {
        return (int) (processors * (1 + waitMs / cpuMs));
    }
    static double inProgress(double perSecond, double taskMs) { return perSecond * taskMs / 1000; }
    static int queueLength(int threads, double taskMs, double acceptedWaitMs) {
        return (int) (acceptedWaitMs / taskMs * threads);
    }

    public static void main(String[] args) {
        System.out.println(threads(8, 90, 10));
        System.out.println(inProgress(200, 100));
        System.out.println(queueLength(20, 100, 500));
    }
}
```
```text
80
20.0
100
```

### Remember
- Calculating: about one thread for each processor.
- Waiting: more, but never more than the dependency allows.
- Size the queue from the waiting time you accept.

### Common wrong answers
- "Twice the number of processors is always right." It ignores how long the tasks wait.
- "A big pool cannot do harm." It overloads the database and adds switching and memory.

### Follow-ups
- **What do you do with a mix of short and long tasks?** Use separate pools. Otherwise a few long reports occupy all threads, and short tasks wait.
- **Which measurement shows a pool that is too small?** A growing queue and waiting time while the processors and the dependency still have capacity.

## How does ConcurrentHashMap allow many threads to read and write safely?
id: chm-internals
level: advanced
type: concept

### Short answer
It uses the same buckets as HashMap, but protects them one by one. Reading uses volatile reads and no lock. Writing into an empty bucket is one compare-and-set. Writing into a used bucket locks only the first node of that bucket, so writers in different buckets do not block each other.

### Explanation
Follow one `put`:

1. If there is no table yet, one thread wins a compare-and-set on a control field and creates it. The others wait briefly.
2. Empty bucket: the new node is placed with a compare-and-set. If another thread was faster, the loop starts again.
3. The first node is a **forwarding node**: a resize is running and this bucket has already moved. The thread helps with the resize and then uses the new table.
4. Otherwise the thread does `synchronized` on the first node, checks that it is still the first, and changes the list or tree.
5. Finally the counter is updated, and a resize starts if the map is too full.

**Why reading needs no lock:** the value and the `next` reference of a node are volatile, and table elements are read with volatile semantics. A reader sees each finished `put` completely. A `get` that starts after a `put` has returned sees that value or a newer one.

**Atomic methods.** `compute`, `computeIfAbsent` and `merge` run your function while the bucket is locked. So the function runs at most once for each call and nobody else changes this key meanwhile. The price: other keys in the same bucket wait as well. Keep the function short, and never change the same map in it. Doing so can throw `IllegalStateException: Recursive update`.

`computeIfAbsent` first checks the first node without a lock. For other positions in the bucket it locks even if the key is present. In a very hot path, a `get` before it can reduce waiting.

**Java 7** had 16 segments with a `ReentrantLock` each. Java 8 replaced this with locks for each bucket and trees for long buckets.

### Example
```java run
import java.util.concurrent.ConcurrentHashMap;

public class Main {
    public static void main(String[] args) {
        var stock = new ConcurrentHashMap<String, Integer>();
        System.out.println(stock.putIfAbsent("book", 5));
        System.out.println(stock.computeIfPresent("book", (k, n) -> n > 1 ? n - 1 : null));
        System.out.println(stock.replace("book", 4, 9) + " " + stock.remove("book", 4));
        try {
            stock.computeIfAbsent("pen", k -> stock.computeIfAbsent("pen", x -> 1));
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + " " + stock);
        }
    }
}
```
```text
null
4
true false
Recursive update {book=9}
```

### Remember
- Lock for one bucket, not for the map.
- No lock for reading.
- Functions in `compute` methods run under the bucket lock.

### Common wrong answers
- "It is divided into 16 segments." That was true until Java 7. The parameter `concurrencyLevel` today only influences the initial size.
- "With this map all code is thread-safe." Each single call is. Two calls together are not, and the value objects need their own protection.

### Follow-ups
- **Why use synchronized and not ReentrantLock for a bucket?** Every node can serve as the lock without extra memory. A lock object for each bucket would be expensive.
- **How is it different from Collections.synchronizedMap?** That wrapper has one lock for everything, including reading, and you must lock it yourself while iterating.

## How does ConcurrentHashMap resize and count its size without stopping other threads?
id: chm-resize-size
level: advanced
type: concept

### Short answer
Several threads copy the table together, each taking a range of buckets. Moved buckets get a forwarding node, so readers continue in the new table and writers help to copy. The size is kept in a base counter plus several counter cells. `size()` adds them up and is only an estimate while other threads write.

### Explanation
**Resizing.** A thread that finds the map too full creates a table of double length and starts to move buckets from the end to the start. It reserves a range of at least 16 buckets with a compare-and-set. Other writers that arrive reserve the next ranges. While one bucket is moved, its first node is locked. After that, the old table holds a forwarding node at this position.

A reader never waits. If the bucket has not moved, the old nodes are still valid. If it has, the forwarding node leads to the new table. So the cost of growing is distributed, and there is no moment when the whole map is locked. Still, a resize copies the whole table, so give an initial size for large maps.

Notice a difference from `HashMap`: the constructor argument means the number of **elements**. `new ConcurrentHashMap<>(16)` creates 32 buckets, so that 16 elements fit without growing.

**Counting.** One shared counter would make all writers compete for the same memory location. The map therefore uses the idea of `LongAdder`: first try to change the base count, and under contention add to one of several cells. The cells lie on separate cache lines, so processors do not disturb each other.

`size()` reads the cells one after another. Changes during this time may or may not be included. The value is right when nobody writes. It is good for monitoring and wrong for decisions such as "if the size is below 100, then put".

`size()` returns an `int` and stops at `Integer.MAX_VALUE`. `mappingCount()` returns a `long`.

### Example
```java
ConcurrentHashMap<String, String> sessions = new ConcurrentHashMap<>(50_000);
Semaphore places = new Semaphore(10_000);          // an exact limit needs its own tool

boolean login(String id, String user) {
    if (!places.tryAcquire()) return false;
    if (sessions.putIfAbsent(id, user) == null) return true;
    places.release();                              // the session existed already
    return false;
}
```

### Remember
- Writers help with the resize, readers follow the forwarding node.
- The counter is distributed, so `size()` is an estimate under load.
- The constructor argument is the expected number of elements.

### Common wrong answers
- "size() locks the map." It does not lock anything in the current implementation.
- "The table is locked while it grows." Only the bucket that is being moved is locked.

### Follow-ups
- **What does isEmpty tell you while others write?** Only that the map was empty or not at some moment during the call.
- **How do you sum values over the whole map?** With `reduceValuesToLong` or a loop. Both are weakly consistent, so the total is no snapshot of one moment.

## CountDownLatch, CyclicBarrier or Semaphore: which one do you choose?
id: latch-barrier-semaphore
level: intermediate
type: concept

### Short answer
A `CountDownLatch` lets threads wait until a number of events has happened, and works once. A `CyclicBarrier` lets a group of threads wait for each other, again and again. A `Semaphore` limits how many threads may use something at the same time. The first two are about "when", the third is about "how many".

### Explanation
**CountDownLatch.** The threads that count down and the threads that wait can be different. Typical use: main waits until three services have started. It cannot be reset. Call `countDown()` in a `finally` block. Otherwise one failed task leaves everybody waiting.

**CyclicBarrier.** The participants themselves wait. When the last one arrives, all continue, and an optional action runs first. Typical use: a simulation with rounds. If one participant is interrupted or runs into a timeout, the barrier is "broken" and all others get a `BrokenBarrierException`.

**Semaphore.** It holds permits. `acquire` takes one or waits, `release` gives one back. Three details are popular in interviews:

- A semaphore has no owner. Any thread can call `release`, even one that never acquired. A surplus `release` increases the limit.
- `tryAcquire(200, MILLISECONDS)` is usually better than `acquire`, because a request should not wait without a limit.
- The default is not fair. `new Semaphore(20, true)` serves waiting threads in order, with lower throughput. `tryAcquire()` without a time ignores fairness.

With virtual threads, the semaphore becomes more important. The pool size no longer limits the parallel calls, so the semaphore has to.

### Example
```java run
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        var bankCalls = new Semaphore(3);
        var finished = new CountDownLatch(20);
        var now = new AtomicInteger();
        var highest = new AtomicInteger();
        for (int i = 0; i < 20; i++) {
            Thread.ofVirtual().start(() -> {
                try {
                    bankCalls.acquire();
                    try {
                        highest.accumulateAndGet(now.incrementAndGet(), Math::max);
                        Thread.sleep(5);
                        now.decrementAndGet();
                    } finally {
                        bankCalls.release();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    finished.countDown();
                }
            });
        }
        finished.await();
        System.out.println(highest.get() <= 3);
        System.out.println(bankCalls.availablePermits());
    }
}
```
```text
true
3
```

### Remember
- Latch: once. Barrier: repeated. Semaphore: permits.
- `countDown` and `release` belong in `finally`.
- Acquire before the inner `try`, so that `release` runs only for a permit you really have.

### Common wrong answers
- "A semaphore with one permit is the same as a lock." It has no owner and is not reentrant, so a thread that acquires twice blocks itself.
- "Calling countDown more often than the count is an error." The count stays at zero and nothing happens.

### Follow-ups
- **Can allOf replace a latch?** Yes, if the work is started as futures. It also carries errors, which a latch cannot.
- **When do you use a Phaser?** When the number of participants changes while the phases run.

## Does orTimeout or cancel stop the work behind a CompletableFuture?
id: timeout-does-not-stop
level: intermediate
type: tricky

### Short answer
No. Both only complete the future, with a `TimeoutException` or a `CancellationException`. The thread that does the work knows nothing about it and continues. To really free the thread, the call itself needs a timeout, or I must keep the pool's `Future` and cancel that one.

### Explanation
A `CompletableFuture` is a holder for a result. It has no reference to the thread that will deliver it, so it cannot interrupt that thread. The parameter of `cancel(boolean mayInterruptIfRunning)` has no effect here.

The result in production: users get their timeout answer after 2 seconds, and the dashboards look fine. But the pool threads stay blocked in the slow call. After some time all are occupied, and new calls run into the timeout while still waiting in the queue.

What to do:

1. **Set the timeout at the lowest level:** connect and read timeouts of the HTTP client, a query timeout for the database. This frees the thread.
2. **Use `orTimeout` in addition,** as a limit for the whole chain.
3. **If you must interrupt,** submit to an `ExecutorService`, keep the `Future`, and call `cancel(true)` on it. The task must react to interrupts.

`completeOnTimeout(value, ...)` is the variant with a default value instead of an error. Both exist since Java 9.

Cancelling also does not travel backwards. If you cancel the last stage of a chain, the earlier stages continue.

### Example
```java run
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) {
        var answer = new CountDownLatch(1);
        try (var pool = Executors.newSingleThreadExecutor()) {
            var stock = CompletableFuture.supplyAsync(() -> {
                try {
                    answer.await();              // a slow remote call
                    System.out.println("the task still finished");
                } catch (InterruptedException e) {
                    System.out.println("interrupted");
                }
                return 7;
            }, pool).orTimeout(50, TimeUnit.MILLISECONDS);
            try {
                stock.join();
            } catch (CompletionException e) {
                System.out.println(e.getCause().getClass().getSimpleName());
            }
            answer.countDown();
        }
        System.out.println("pool closed");
    }
}
```
```text
TimeoutException
the task still finished
pool closed
```

### Remember
- The future gives up, the work does not.
- Real timeouts belong into the client that makes the call.
- `cancel(true)` on a `CompletableFuture` interrupts nobody.

### Common wrong answers
- "After orTimeout the thread is free." It is occupied until the call returns.
- "cancel(true) interrupts, because the parameter says so." That is true for the `Future` of a pool, not for this class.

### Follow-ups
- **Does orTimeout return a new future?** No, it returns the same one. So the original future fails too, for everybody who uses it. Use `copy()` first if only one user should have the limit.
- **Is there a better tool for stopping related tasks together?** Structured concurrency does this with `StructuredTaskScope`. In Java 25 it is still a preview feature.

## All CompletableFuture calls of a service become slow at the same time. What do you check?
id: scenario-common-pool
level: advanced
type: scenario

A service runs in a container with a limit of 4 processors. It calls a partner with `supplyAsync(() -> client.load(id))`. When the partner needs 5 seconds instead of 50 ms, unrelated functions also become slow, among them a price calculation with a parallel stream. The processor load is low.

### Short answer
`supplyAsync` without an executor uses the common pool, which has only three worker threads here. The slow partner blocks all three, and everything else that uses this pool waits. I would confirm it with a thread dump, move the blocking calls to their own bounded pool or to virtual threads, and set a timeout on the client.

### Explanation
**Prove it first.** Take two or three thread dumps some seconds apart with `jcmd <pid> Thread.print`. The threads named `ForkJoinPool.commonPool-worker-...` are all inside a socket read. Low processor load together with waiting tasks points to blocked threads, not to missing computing power.

**Why unrelated code suffers.** The common pool exists once for each JVM. It is used by `CompletableFuture` without an executor, by parallel streams and by libraries. Its parallelism is processors minus one, designed for calculations that never block. A parallel stream still makes progress, because the calling thread takes part, but it loses its helpers.

**Repair in steps:**

1. Give the client connect and read timeouts, for example 300 ms.
2. Pass an executor: a bounded pool only for this partner, or virtual threads with a `Semaphore`.
3. Decide what happens when the partner is slow: a fallback, a cached value or a quick error. A circuit breaker library can automate this.
4. Add metrics for the new pool.

**What not to do:** increase the common pool with the system property `java.util.concurrent.ForkJoinPool.common.parallelism`. It hides the problem, and it gives parallel streams more threads than processors.

This separation is called a bulkhead: one broken part must not take the others with it.

### Example
```java
Semaphore partnerCalls = new Semaphore(20);
ExecutorService partnerIo = Executors.newVirtualThreadPerTaskExecutor();

CompletableFuture<String> load(String id, Function<String, String> client) {
    return CompletableFuture.supplyAsync(() -> {
        if (!partnerCalls.tryAcquire()) throw new RejectedExecutionException("partner is busy");
        try {
            return client.apply(id);       // the client has its own timeouts
        } finally {
            partnerCalls.release();
        }
    }, partnerIo);
}
```

### Remember
- No executor means the common pool, shared by the whole JVM.
- Low processor load and long waiting: look for blocked threads.
- One pool or one limit for each dependency.

### Common wrong answers
- "Add more processors." The threads are waiting, not calculating.
- "Use the Async methods everywhere." Without an executor they put even more work on the same pool.

### Follow-ups
- **What if the container has only one processor?** The common pool has a parallelism of 1. Before Java 25, `supplyAsync` then started a new thread for each task. Since Java 25 it uses the common pool with at least two workers.
- **Why can class loading fail only inside supplyAsync?** Threads of the common pool use the system class loader as context class loader. Libraries that search for services with the context class loader may not find them in an application server or a packaged application.

## A service with newFixedThreadPool gets slower for hours and then runs out of memory. Why?
id: scenario-unbounded-queue
level: advanced
type: scenario

An order service hands invoices to `Executors.newFixedThreadPool(10)`. Each invoice takes 200 ms. In the evening, 70 orders arrive each second. After some hours there is an `OutOfMemoryError`, and invoices arrive with a long delay before that.

### Short answer
Ten threads with 200 ms each finish 50 invoices per second, but 70 arrive. The other 20 wait in the queue, and the queue of `newFixedThreadPool` has no real limit. So the waiting time and the memory grow until the heap is full. I would use a bounded queue, decide what happens when it is full, and monitor queue length and waiting time.

### Explanation
**Do the calculation aloud.** Capacity is 10 / 0.2 s = 50 per second. The surplus is 20 per second, which is 72,000 waiting tasks after one hour. A new task then waits 72,000 / 50 = 1,440 seconds, or 24 minutes. Each task holds its order, so the heap fills up. The memory error is only the last symptom.

**Repair:**

1. **Limit the queue.** With an accepted delay of 10 seconds, about 500 places fit.
2. **Choose the reaction.** Invoices must not be lost, so discarding is wrong. Store the jobs in a database table or a message broker, and let the pool take only what it can handle.
3. **Raise the capacity.** 70 per second need at least 14 busy threads on average, better 20 for peaks, if the systems behind them can take it.
4. **Protect against a crash.** Tasks in a memory queue are lost when the process ends. This is another reason for a durable queue.

**Monitor these values** of `ThreadPoolExecutor`:

| Value | What it tells you |
|---|---|
| `getActiveCount()` close to the maximum | The pool is fully used |
| `getQueue().size()` | Is it growing or stable? |
| Waiting time of a task | The delay users notice |
| Number of rejections | The limit has been reached |
| `getCompletedTaskCount()` over time | The real throughput |

The waiting time is not offered by the class. Record the submission time in a wrapper and measure when the task starts.

### Example
```java run
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) {
        var printer = new CountDownLatch(1);
        try (var invoices = new ThreadPoolExecutor(2, 2, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(3))) {
            int refused = 0;
            for (int i = 0; i < 7; i++) {
                try {
                    invoices.execute(() -> {
                        try {
                            printer.await();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    });
                } catch (RejectedExecutionException e) {
                    refused++;                  // store the job for later instead of losing it
                }
            }
            System.out.println("threads " + invoices.getPoolSize() + ", waiting " + invoices.getQueue().size()
                + ", free places " + invoices.getQueue().remainingCapacity() + ", refused " + refused);
            printer.countDown();
        }
    }
}
```
```text
threads 2, waiting 3, free places 0, refused 2
```

### Remember
- Arrival rate above capacity means an endless queue, whatever its size.
- `newFixedThreadPool` and `newSingleThreadExecutor` have no useful queue limit.
- Watch the waiting time, not only the processor load.

### Common wrong answers
- "Increase the heap." It moves the crash to a later hour and makes the delay longer.
- "Use newCachedThreadPool." It has no thread limit, so the same peak creates far too many threads.

### Follow-ups
- **Why not simply use a very long queue?** Clients have a timeout. The pool would work on requests nobody waits for any more.
- **How do you stop this pool during a deployment?** Call `shutdown`, wait with `awaitTermination` for a limited time, then call `shutdownNow` and store the returned tasks.

## The tenant id is missing or wrong in tasks that run in a thread pool. How do you fix it?
id: scenario-context
level: advanced
type: scenario

A web application stores the tenant id in a `ThreadLocal` for each request. Since some work moved to a pool, log lines sometimes have no tenant. Twice, data of the wrong tenant was read.

### Short answer
A `ThreadLocal` belongs to a thread, and the pool uses other threads. No value means it was never copied. A wrong value means it was left in the thread by an earlier task. I would pass the tenant explicitly where possible. Otherwise I wrap each task so that the context is copied at submission, set before the run and restored in `finally`.

### Explanation
The wrong tenant is a security incident, so clear up that part first: search for every `set` without a `remove` in a `finally` block.

**Options, from simple to complex:**

1. **An explicit parameter.** `process(tenantId, order)` cannot be forgotten and is easy to test. It is the best answer for business data such as the tenant.
2. **A wrapping executor.** One class copies the context for every task. Nobody has to think about it at each call. Frameworks have a place for this, for example `TaskDecorator` in Spring, and libraries for tracing do the same.
3. **`ScopedValue`,** final since Java 25. A value is bound for the duration of a call, cannot be changed inside, and disappears by itself. It is inherited by subtasks of a `StructuredTaskScope`, which is still a preview in Java 25. A normal pool does not inherit it.

**Why `InheritableThreadLocal` is not a solution:** the value is copied when a thread is **created**. Pool threads are created once and reused, so they keep the tenant of the request that happened to start them. This produces exactly the wrong data described here.

Restoring matters too. With `CallerRunsPolicy` the task runs on the request thread itself. A wrapper that simply calls `remove()` at the end would delete the context of the request.

### Example
```java run
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class Main {
    static final ThreadLocal<String> TENANT = new ThreadLocal<>();

    static Executor withTenant(Executor target) {
        return task -> {
            String captured = TENANT.get();                 // runs in the submitting thread
            target.execute(() -> {
                String before = TENANT.get();               // runs in the pool thread
                TENANT.set(captured);
                try {
                    task.run();
                } finally {
                    if (before == null) TENANT.remove(); else TENANT.set(before);
                }
            });
        };
    }

    public static void main(String[] args) {
        try (var pool = Executors.newSingleThreadExecutor()) {
            TENANT.set("shop-a");
            pool.execute(() -> System.out.println("plain: " + TENANT.get()));
            withTenant(pool).execute(() -> System.out.println("wrapped: " + TENANT.get()));
            pool.execute(() -> System.out.println("afterwards: " + TENANT.get()));
        }
    }
}
```
```text
plain: null
wrapped: shop-a
afterwards: null
```

### Remember
- Copy at submission, set before running, restore in `finally`.
- `InheritableThreadLocal` copies at thread creation, which is wrong for pools.
- For business data, a parameter is safer than a hidden context.

### Common wrong answers
- "ThreadLocal is shared by the pool." Each thread has its own value.
- "Virtual threads solve this." A new virtual thread has no old values, so the wrong tenant disappears, but the value is still not copied from the request.

### Follow-ups
- **Does a CompletableFuture chain keep the context?** No. Each `Async` step may run in another thread. Pass the wrapping executor to each of them.
- **Why is a ThreadLocal in a pool also a memory problem?** The value lives as long as the thread, which in a pool can be the whole life of the application.

## What does this program print? A small pool with a short queue
id: output-pool-order
level: intermediate
type: output

```java
import java.util.concurrent.*;

public class Main {
    static final CountDownLatch gate = new CountDownLatch(1);
    static final CountDownLatch started = new CountDownLatch(2);

    static Runnable task(String name, ConcurrentSkipListSet<String> running) {
        return () -> {
            running.add(name);
            started.countDown();
            try { gate.await(); } catch (InterruptedException e) { }
        };
    }

    public static void main(String[] args) throws Exception {
        var running = new ConcurrentSkipListSet<String>();
        var pool = new ThreadPoolExecutor(1, 2, 1, TimeUnit.SECONDS, new ArrayBlockingQueue<>(2));
        for (String name : "A B C D E".split(" ")) {
            try {
                pool.execute(task(name, running));
            } catch (RejectedExecutionException e) {
                System.out.println("rejected " + name);
            }
        }
        started.await();
        System.out.println(running + " " + pool.getQueue().size());
        gate.countDown();
        pool.close();
        System.out.println(running);
    }
}
```

### Short answer
It prints `rejected E`, then `[A, D] 2`, then `[A, B, C, D]`. A uses the core thread, B and C go into the queue, D starts the second thread because the queue is full, and E is rejected.

### Explanation
Go through the tasks one by one:

| Task | Threads before | Queue before | Decision |
|---|---|---|---|
| A | 0 | 0 | Start the core thread |
| B | 1 | 0 | Queue |
| C | 1 | 1 | Queue |
| D | 1 | 2, full | Extra thread, runs D directly |
| E | 2, maximum | 2, full | Rejected |

D starts although B and C came earlier. The extra thread gets the task that caused its creation. This is why a pool does not guarantee the order of submission, even with a first-in, first-out queue.

After the gate opens, both threads take B and C from the queue. `close()` waits for them, so the last line contains all four.

If the order matters, use a pool with one thread, or one queue for each key, for example each customer.

### Example
```java run
import java.util.concurrent.*;

public class Main {
    static final CountDownLatch gate = new CountDownLatch(1);
    static final CountDownLatch started = new CountDownLatch(2);

    static Runnable task(String name, ConcurrentSkipListSet<String> running) {
        return () -> {
            running.add(name);
            started.countDown();
            try { gate.await(); } catch (InterruptedException e) { }
        };
    }

    public static void main(String[] args) throws Exception {
        var running = new ConcurrentSkipListSet<String>();
        var pool = new ThreadPoolExecutor(1, 2, 1, TimeUnit.SECONDS, new ArrayBlockingQueue<>(2));
        for (String name : "A B C D E".split(" ")) {
            try {
                pool.execute(task(name, running));
            } catch (RejectedExecutionException e) {
                System.out.println("rejected " + name);
            }
        }
        started.await();
        System.out.println(running + " " + pool.getQueue().size());
        gate.countDown();
        pool.close();
        System.out.println(running);
    }
}
```
```text
rejected E
[A, D] 2
[A, B, C, D]
```

### Remember
- At most maximum threads + queue capacity tasks fit: here 2 + 2.
- The task that finds the queue full can overtake the waiting ones.
- A pool with more than one thread promises no order.

### Common wrong answers
- "A and B run, because the maximum is 2." The second thread starts only when the queue is full.
- "E waits until there is a free place." `execute` never waits. The default policy throws an exception.

### Follow-ups
- **What changes with core size 2?** A and B run, C and D wait, and E is rejected.
- **What changes with CallerRunsPolicy here?** `main` runs E itself and waits at the gate that only `main` can open. The program hangs.

## What does this program print? An error in a CompletableFuture chain
id: output-cf-chain
level: intermediate
type: output

```java
import java.util.concurrent.CompletableFuture;

public class Main {
    public static void main(String[] args) {
        int result = CompletableFuture.completedFuture(100)
            .thenApply(cents -> { System.out.println("split"); return cents / 0; })
            .thenApply(cents -> { System.out.println("round"); return cents + 1; })
            .whenComplete((v, e) -> System.out.println(v + " " + e.getClass().getSimpleName()))
            .exceptionally(e -> { System.out.println(e.getCause().getMessage()); return -1; })
            .thenApply(cents -> cents * 2)
            .join();
        System.out.println(result);
    }
}
```

### Short answer
It prints `split`, `null CompletionException`, `/ by zero` and `-2`. The step "round" is skipped because of the error. `whenComplete` only looks at the error and passes it on. `exceptionally` replaces it with -1, and the chain continues normally.

### Explanation
1. The first step prints "split" and fails with an `ArithmeticException`. Its future completes with this error, wrapped in a `CompletionException`.
2. The second `thenApply` needs a value. There is none, so its function is not called. The error goes to the next stage.
3. `whenComplete` is called for errors as well. The value is `null`. It returns a stage with the **same** outcome, so the error continues.
4. `exceptionally` gets the `CompletionException`. Its cause is the original exception with the message "/ by zero". The returned -1 ends the error.
5. From here the chain is healthy again, and -1 is doubled.

Compare it with `try` and `catch`: `exceptionally` is the `catch` block, `whenComplete` is close to `finally`, and the steps after an error are the lines that are jumped over.

Everything runs in the main thread here, because the first future is already complete and no `Async` method is used.

### Example
```java run
import java.util.concurrent.CompletableFuture;

public class Main {
    public static void main(String[] args) {
        int result = CompletableFuture.completedFuture(100)
            .thenApply(cents -> { System.out.println("split"); return cents / 0; })
            .thenApply(cents -> { System.out.println("round"); return cents + 1; })
            .whenComplete((v, e) -> System.out.println(v + " " + e.getClass().getSimpleName()))
            .exceptionally(e -> { System.out.println(e.getCause().getMessage()); return -1; })
            .thenApply(cents -> cents * 2)
            .join();
        System.out.println(result);
    }
}
```
```text
split
null CompletionException
/ by zero
-2
```

### Remember
- After an error, normal steps are skipped, not executed with `null`.
- `whenComplete` observes, `exceptionally` repairs.
- After the repair the next steps run normally.

### Common wrong answers
- "join throws, because one step failed." The error was handled before `join`.
- "exceptionally ends the chain." It delivers a normal value to the next step.

### Follow-ups
- **What if exceptionally stood before the failing step?** It would do nothing, and `join` would throw a `CompletionException`.
- **What happens in whenComplete if the chain succeeds here?** `e` is `null`, so `e.getClass()` throws a `NullPointerException`, and the stage fails. Handlers must check for `null`.

## What does this program print? Changing a ConcurrentHashMap while iterating
id: output-weakly-consistent
level: intermediate
type: output

```java
import java.util.concurrent.ConcurrentHashMap;

public class Main {
    public static void main(String[] args) {
        var stock = new ConcurrentHashMap<Integer, String>();
        stock.put(1, "book");
        stock.put(2, "pen");
        stock.put(3, "lamp");
        for (var entry : stock.entrySet()) {
            if (entry.getKey() == 1) {
                stock.remove(2);
                stock.put(4, "desk");
            }
            System.out.print(entry.getKey() + " ");
        }
        System.out.println(stock.keySet());
    }
}
```

### Short answer
It prints `1 2 3 4 [1, 3, 4]`. There is no `ConcurrentModificationException`. The iterator still shows the removed key 2, because it had already read that node, and it also shows the new key 4, because its bucket was not reached yet.

### Explanation
The iterator of a `ConcurrentHashMap` is **weakly consistent**. The specification promises three things: it never throws `ConcurrentModificationException`, it shows each element that existed when it was created at most once, and it may, but need not, show later changes.

Here is what happens in this implementation. The iterator always holds the next node in advance, so that `hasNext` can answer. When the loop body for key 1 runs, the iterator already has the node of key 2. Removing it from the map does not change the iterator. Key 4 goes into bucket 4, which the iterator visits later.

So the exact output follows from the current implementation and from small `Integer` keys, not from the specification. In an interview, say both: what is printed, and that no program may rely on it.

A `HashMap` would throw a `ConcurrentModificationException` in this loop, since its iterators check for structural changes.

### Example
```java run
import java.util.concurrent.ConcurrentHashMap;

public class Main {
    public static void main(String[] args) {
        var stock = new ConcurrentHashMap<Integer, String>();
        stock.put(1, "book");
        stock.put(2, "pen");
        stock.put(3, "lamp");
        for (var entry : stock.entrySet()) {
            if (entry.getKey() == 1) {
                stock.remove(2);
                stock.put(4, "desk");
            }
            System.out.print(entry.getKey() + " ");
        }
        System.out.println(stock.keySet());
    }
}
```
```text
1 2 3 4 [1, 3, 4]
```

### Remember
- Weakly consistent: no exception, no snapshot.
- An iterator can show an element that is already gone.
- A stable view needs a copy, and even the copy is not taken at one single moment.

### Common wrong answers
- "It iterates over a snapshot." That is true for `CopyOnWriteArrayList`, not for this map.
- "It throws a ConcurrentModificationException." The concurrent collections of `java.util.concurrent` do not do that.

### Follow-ups
- **Is it safe to remove entries while iterating this map?** Yes, with `map.remove`, with the iterator or with `removeIf` on a view. `remove(key, value)` is best if the entry may have changed.
- **How do you get a real snapshot?** Publish an immutable map through a volatile field and replace it completely on each change, or protect reads and writes with a lock.

## Write a rate limiter for each customer
id: coding-rate-limiter
level: advanced
type: coding

An API allows each customer short bursts, but only a limited rate over time. Write a class `RateLimiter` with the method `boolean allow(String customer)`. Each customer has a bucket with a maximum of `capacity` tokens. One token returns after each `refillNanos`. A call takes one token or is refused. Many threads call the method. The clock must be replaceable for tests.

- capacity 2, one token each second: calls at 0 s, 0 s, 0 s give `true`, `true`, `false`
- the next call at 1 s gives `true`, and a second one at 1 s gives `false`
- another customer has a separate bucket

### Short answer
I use the token bucket algorithm. A `ConcurrentHashMap` keeps an immutable state for each customer, and `compute` replaces it atomically. No timer is needed: on each call I calculate how many tokens have returned since the last time. The clock is passed in as a `LongSupplier`.

### Explanation
The decisions to explain:

- **Calculate, do not schedule.** The number of new tokens is elapsed time divided by the interval. A timer for each customer would be expensive and imprecise.
- **`compute` as the lock.** Reading, calculating and writing must be one step for each customer. Different customers normally do not block each other.
- **Keep the remainder.** The time moves forward by whole intervals only. Setting it to "now" would lose part of an interval at each call, and an active customer would get fewer tokens than promised.
- **`System.nanoTime`, not `currentTimeMillis`.** The wall clock can jump when it is corrected.

**Limits to mention.** The map grows with the number of customers, so remove idle ones, for example buckets that would be full again. With several servers, each has its own count. A shared limit needs a shared store, usually with an atomic script there.

Alternatives: a fixed window counter is simpler but allows double the rate at the border between two windows. A log of all timestamps is exact but needs more memory.

Each call takes O(1) time. The memory is O(number of customers).

### Solution
```java run
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

public class Main {
    static final class RateLimiter {
        private record Bucket(long tokens, long time, boolean allowed) {}
        private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
        private final long capacity;
        private final long refillNanos;
        private final LongSupplier clock;

        RateLimiter(long capacity, long refillNanos, LongSupplier clock) {
            this.capacity = capacity;
            this.refillNanos = refillNanos;
            this.clock = clock;
        }

        boolean allow(String customer) {
            return buckets.compute(customer, (key, old) -> next(old, clock.getAsLong())).allowed();
        }

        private Bucket next(Bucket old, long now) {
            if (old == null) return new Bucket(capacity - 1, now, true);
            long returned = (now - old.time()) / refillNanos;
            long tokens = Math.min(capacity, old.tokens() + returned);
            long time = old.time() + returned * refillNanos;      // keeps the remainder
            return tokens > 0 ? new Bucket(tokens - 1, time, true) : new Bucket(0, time, false);
        }
    }

    public static void main(String[] args) throws InterruptedException {
        var now = new AtomicLong();
        var limiter = new RateLimiter(2, TimeUnit.SECONDS.toNanos(1), now::get);
        System.out.println(limiter.allow("mia") + " " + limiter.allow("mia") + " " + limiter.allow("mia"));
        System.out.println(limiter.allow("tom"));
        now.addAndGet(TimeUnit.SECONDS.toNanos(1));
        System.out.println(limiter.allow("mia") + " " + limiter.allow("mia"));

        var busy = new RateLimiter(100, TimeUnit.SECONDS.toNanos(1), now::get);
        var allowed = new AtomicLong();
        Thread[] threads = new Thread[8];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = Thread.ofVirtual().start(() -> {
                for (int n = 0; n < 1_000; n++) if (busy.allow("mia")) allowed.incrementAndGet();
            });
        }
        for (Thread t : threads) t.join();
        System.out.println(allowed.get());
    }
}
```
```text
true true false
true
true false
100
```

### Remember
- Token bucket: bursts up to the capacity, a fixed rate over time.
- Calculate returned tokens when a call arrives.
- An injected clock makes the test exact and fast.

### Common wrong answers
- "An AtomicInteger that a timer resets each second is enough." It allows double the rate around the reset.
- "get, check, then put on a ConcurrentHashMap." Two threads can both take the last token.

### Follow-ups
- **How is a leaky bucket different?** It lets requests out at a constant rate, so bursts are smoothed instead of allowed.
- **Why must the function passed to compute be free of side effects?** It runs while the bucket of the map is locked, so it must be short, and it must not touch the same map.

## Write a cache that loads each key only once, even with many threads
id: coding-load-once
level: advanced
type: coding

Loading a product takes a long time. Write `LoadingCache<K, V>` with `V get(K key)`. If several threads ask for the same missing key, only one loads it and the others wait for that result. Loading one key must not block other keys. A failed load must not be remembered.

- 10 threads ask for product 7 at the same time: the loader is called once, and all get the same value
- the loader throws for product 9: the caller gets the error, and the next call tries again

### Short answer
I store a `CompletableFuture` for each key, not the value. `putIfAbsent` decides which thread loads. The winner loads outside the map and completes the future, the others wait with `join`. After an error I remove the entry before I complete the future with the exception.

### Explanation
**Why not simply `computeIfAbsent(key, loader)`?** It is correct and also loads only once. But the loader runs while the bucket is locked. Other keys in the same bucket wait for the whole loading time, a resize can be held up, and a loader that uses the same cache may fail with "Recursive update". For fast functions it is the better, simpler choice. For slow loading, the future is better, because only the tiny `putIfAbsent` happens inside the map.

**The order after a failure matters.** Remove first, then complete exceptionally. In the other order, a thread could wake up, try again and find the failed future still in the map. `remove(key, mine)` removes only our own entry, not one from a newer attempt.

**Catch `Throwable`, not only `Exception`.** If an `Error` left the future incomplete, all waiting threads would wait forever.

**What is missing for production:** a size limit, an expiry time and metrics. A caching library such as Caffeine offers these. Explain that you would use one, and that the interview version shows the principle.

A hit costs one map lookup, O(1) on average.

### Solution
```java run
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

public class Main {
    static final class LoadingCache<K, V> {
        private final ConcurrentHashMap<K, CompletableFuture<V>> entries = new ConcurrentHashMap<>();
        private final Function<K, V> loader;
        LoadingCache(Function<K, V> loader) { this.loader = loader; }

        V get(K key) {
            CompletableFuture<V> found = entries.get(key);
            if (found != null) return found.join();
            var mine = new CompletableFuture<V>();
            CompletableFuture<V> other = entries.putIfAbsent(key, mine);
            if (other != null) return other.join();
            try {
                V value = loader.apply(key);
                mine.complete(value);
                return value;
            } catch (Throwable error) {
                entries.remove(key, mine);            // first remove, then wake up the others
                mine.completeExceptionally(error);
                throw error;
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        var calls = new AtomicInteger();
        var cache = new LoadingCache<Integer, String>(id -> {
            int call = calls.incrementAndGet();
            if (id == 9 && call == 2) throw new IllegalStateException("catalog is down");
            return "product " + id;
        });
        var start = new CountDownLatch(1);
        var same = new AtomicInteger();
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 10; i++) {
                pool.execute(() -> {
                    try { start.await(); } catch (InterruptedException e) { return; }
                    if (cache.get(7).equals("product 7")) same.incrementAndGet();
                });
            }
            start.countDown();
        }
        System.out.println(same + " answers, " + calls + " load");
        try {
            cache.get(9);
        } catch (IllegalStateException e) {
            System.out.println("failed: " + e.getMessage());
        }
        System.out.println(cache.get(9) + ", " + calls + " loads");
    }
}
```
```text
10 answers, 1 load
failed: catalog is down
product 9, 3 loads
```

### Remember
- Cache the future, not the value, when loading is slow.
- Remove a failed entry before you wake up the waiting threads.
- Complete the future on every path.

### Common wrong answers
- "get, and if null then load and put." Ten threads then load ten times. This is called a cache stampede.
- "A synchronized get method." It is correct, but loading one product blocks all others.

### Follow-ups
- **Which exception do the waiting threads get?** A `CompletionException` with the original as its cause, while the loading thread gets the original. A finished version should unwrap it.
- **What happens if the loader asks the cache for the same key?** The thread waits for its own future, which never completes. Detecting this needs an extra check, for example a `ThreadLocal` with the keys being loaded.

## Load many prices with at most three calls in parallel
id: coding-limited-fan-out
level: intermediate
type: coding

Write `List<Integer> prices(List<String> products, int limit, Function<String, Integer> client)`. It calls the client for each product, never more than `limit` at the same time. The result has the same order as the input. If a call fails, its price is `-1`, and the others continue.

- products `book, pen, lamp` with prices 20, 2, 35 return `[20, 2, 35]`
- the call for `pen` fails: `[20, -1, 35]`

### Short answer
I start one virtual thread for each product and use a `Semaphore` for the limit. All futures are collected in a list first, and only then do I wait for them in the same order. A failure is handled for each product, so one error does not stop the rest.

### Explanation
Three points decide whether the solution is good:

1. **Two phases.** First start everything, then wait. A single stream `products.stream().map(start).map(join)` processes one element completely before the next, so nothing runs in parallel. The intermediate `toList()` forces all starts.
2. **The order comes from the list of futures,** not from who finishes first. No sorting is needed.
3. **The limit protects the other side.** A fixed pool with `limit` threads would also work and is the usual answer before Java 21. With virtual threads the semaphore does this job.

`acquireUninterruptibly` keeps the example short. In a service, use `tryAcquire` with a timeout, and set a timeout in the client.

With `n` products, a call time `t` and the limit `k`, the whole run takes about `n × t / k`. Started one after the other it would take `n × t`.

### Solution
```java run
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

public class Main {
    static List<Integer> prices(List<String> products, int limit, Function<String, Integer> client) {
        var permits = new Semaphore(limit);
        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<Integer>> started = products.stream()
                .map(product -> CompletableFuture.supplyAsync(() -> {
                    permits.acquireUninterruptibly();
                    try {
                        return client.apply(product);
                    } finally {
                        permits.release();
                    }
                }, threads).exceptionally(error -> -1))
                .toList();                                    // all calls are started here
            return started.stream().map(CompletableFuture::join).toList();
        }
    }

    public static void main(String[] args) {
        var known = Map.of("book", 20, "lamp", 35, "desk", 120, "chair", 80);
        var now = new AtomicInteger();
        var highest = new AtomicInteger();
        Function<String, Integer> client = product -> {
            highest.accumulateAndGet(now.incrementAndGet(), Math::max);
            try {
                Thread.sleep(10);
                return known.get(product).intValue();         // fails for an unknown product
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            } finally {
                now.decrementAndGet();
            }
        };
        System.out.println(prices(List.of("book", "pen", "lamp", "desk", "chair"), 3, client));
        System.out.println(highest.get() <= 3);
    }
}
```
```text
[20, -1, 35, 120, 80]
true
```

### Remember
- Start all, collect in a list, then join.
- Handle the error for each element, not once for all.
- A semaphore limits calls, whatever kind of thread you use.

### Common wrong answers
- "Use a parallel stream." It runs on the common pool, blocks its threads, and the limit cannot be chosen for each call.
- "allOf returns the list of results." It returns `CompletableFuture<Void>`. You must read each future yourself.

### Follow-ups
- **What does allOf do when one future fails?** It waits until all are complete and then fails with a `CompletionException`. It does not stop the others.
- **How would you return after the first valid answer?** `anyOf` takes the first completion, even a failed one. `invokeAny` of an `ExecutorService` returns the first successful result and cancels the rest.
