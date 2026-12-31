## Why is count++ not safe when several threads use it?
id: race-condition
level: basic
type: concept

### Short answer
`count++` looks like one step, but it is three: read the value, add one, write it back. Two threads can read the same value, and then one update is lost. I would use an `AtomicInteger`, a `LongAdder` or a lock, depending on what else must change together with the counter.

### Explanation
This is a **race condition**: the result depends on the timing of the threads. The general pattern is called read-modify-write. A second common pattern is check-then-act, for example "if the seat is free, book it".

There is also a visibility problem. Without synchronization, a thread may keep the value in a register and never see the changes of others. So even a plain read of a counter by another thread needs `volatile`, an atomic class or a lock.

Such errors are hard to find, because the program is often right. The gap between reading and writing is only nanoseconds long. A test with one user never shows it, and the error appears under load.

The first example below plays the bad order by hand, so you can see the lost update. The second part shows the repaired version with real threads.

### Example
```java run
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    static int count = 0;

    public static void main(String[] args) throws InterruptedException {
        int readByA = count;          // thread A reads 0
        int readByB = count;          // thread B reads 0
        count = readByA + 1;          // A writes 1
        count = readByB + 1;          // B writes 1 again
        System.out.println("two updates, count " + count);

        AtomicInteger safe = new AtomicInteger();
        Runnable job = () -> { for (int i = 0; i < 100_000; i++) safe.incrementAndGet(); };
        Thread a = new Thread(job), b = new Thread(job);
        a.start(); b.start();
        a.join(); b.join();
        System.out.println("atomic " + safe.get());
    }
}
```
```text
two updates, count 1
atomic 200000
```

### Remember
- Read, change, write are three steps.
- "It worked in my test" proves nothing for threads.
- One variable: atomic class. Several that belong together: a lock.

### Common wrong answers
- "volatile solves it." It makes the read fresh, but the gap between read and write remains.
- "int operations are atomic, so it is safe." A single read or write of an `int` is atomic, the sequence is not.

### Follow-ups
- **What is the difference between a race condition and a data race?** A data race is an unsynchronized access to the same variable with at least one write. A race condition is a logical error in timing. A program with atomic classes everywhere can still have race conditions.
- **How do you test for it?** With many threads that start together, many repetitions and a check of the total. The tool jcstress is made for this. Such tests can show an error, but never prove that there is none.

## What does synchronized lock on methods and blocks?
id: synchronized-basics
level: basic
type: concept

### Short answer
It locks the monitor of an object. An instance method locks `this`, a static method locks the `Class` object, and a block locks the object in the parentheses. Only one thread at a time can hold a monitor. The others wait, but only if they want the **same** object.

### Explanation
The lock belongs to the object, not to the code. Three consequences follow:

- Two threads can execute the same synchronized method at the same time on **different** instances.
- An instance method and a static method of one class do not exclude each other, because they use two different locks.
- A method without `synchronized` can be called at any time, even while another thread holds the lock. The lock protects only if everybody uses it.

`synchronized` also gives visibility. When a thread enters, it sees all changes made by the previous owner of the same lock.

The monitor is released automatically at the end of the block, also after an exception. If the exception leaves the object in a half-changed state, the next thread will see this state.

A private lock object is safer than `synchronized` methods. Every piece of code that has your object could lock `this` and block your methods.

### Example
```java run
public class Main {
    static final class Account {
        private final Object lock = new Object();
        synchronized String instance() {
            return Thread.holdsLock(this) + " " + Thread.holdsLock(Account.class);
        }
        static synchronized boolean ofClass() { return Thread.holdsLock(Account.class); }
        String block() {
            synchronized (lock) { return Thread.holdsLock(lock) + " " + Thread.holdsLock(this); }
        }
    }

    public static void main(String[] args) {
        Account a = new Account();
        System.out.println(a.instance());
        System.out.println(Account.ofClass());
        System.out.println(a.block());
    }
}
```
```text
true false
true
true false
```

### Remember
- The object matters, not the method.
- Readers must use the same lock as writers.
- Prefer a `private final` lock object.

### Common wrong answers
- "synchronized locks the method." Another synchronized method of the same object is blocked as well.
- "Only writing methods must be synchronized." An unprotected read may see old or half-changed data.

### Follow-ups
- **Can a constructor be synchronized?** No, that does not compile. Normally no other thread can know the object yet.
- **What does reentrant mean?** A thread that holds the monitor can enter another block with the same monitor. A counter makes sure that it is released only at the outermost exit.

## What does volatile guarantee, and what does it not guarantee?
id: volatile-guarantees
level: basic
type: concept

### Short answer
A read of a `volatile` variable sees the latest write to it by any thread. It also makes everything visible that the writing thread did before that write. It does not make compound steps such as `count++` atomic. It fits flags and references that are replaced as a whole.

### Explanation
There are three effects:

1. **Visibility.** The compiler must not keep the value in a register. A loop `while (!stop)` without `volatile` may run forever, because the JIT compiler can move the read out of the loop.
2. **Ordering.** A thread writes normal data and then sets the `volatile` flag. A reader that sees the flag also sees the data.
3. **Atomic 64-bit access.** Without `volatile`, the language allows a `long` or `double` to be written in two halves. With `volatile`, this is excluded. Common 64-bit JVMs write them in one step anyway.

It does not work when the new value depends on the old one and more than one thread writes. With exactly **one** writing thread, `volatile` is enough even for a counter, because no update can get lost between two writers.

A `volatile` reference to an array or a map covers only the reference. The elements are normal variables. For arrays there is `AtomicIntegerArray` or `VarHandle`.

### Example
```java run
public class Main {
    static volatile boolean stop = false;
    static long rounds = 0;                        // written by one thread, read after join

    public static void main(String[] args) throws InterruptedException {
        Thread poller = new Thread(() -> {
            while (!stop) rounds++;
            System.out.println("poller stopped");
        });
        poller.start();
        Thread.sleep(20);
        stop = true;
        poller.join();
        System.out.println(rounds >= 0);
    }
}
```
```text
poller stopped
true
```

### Remember
- One thread writes, many read: `volatile` is right.
- Several threads change based on the old value: atomic class or lock.
- It covers the variable, not the object behind it.

### Common wrong answers
- "volatile writes directly to main memory." The memory model does not say this. Caches of modern processors are kept consistent. The keyword mainly limits reordering and forbids keeping the value in a register.
- "volatile is a light version of synchronized." It has the visibility, but no mutual exclusion.

### Follow-ups
- **Is a volatile read expensive?** On x86 it is about as cheap as a normal read. A write costs more, because it needs a memory barrier.
- **Can a field be final and volatile?** No, the compiler forbids it. A final field never changes, so there is nothing to publish again.

## What is the difference between deadlock, livelock and starvation?
id: deadlock-livelock-starvation
level: basic
type: concept

### Short answer
In a deadlock, threads wait for each other in a circle and never continue. In a livelock, they are active but keep reacting to each other without progress. In starvation, one thread never gets the lock or processor time, because others are always served first. The usual remedies are a fixed lock order, random pauses and fairness.

### Explanation
A **deadlock** needs four conditions at the same time:

1. Mutual exclusion: only one thread can use the resource.
2. Hold and wait: a thread keeps one resource while it waits for another.
3. No preemption: nobody can take the resource away.
4. Circular wait: the waiting threads form a circle.

If one is missing, there is no deadlock. A fixed lock order removes the fourth, `tryLock` with a release weakens the second and third, and an immutable design removes the first.

A **livelock** often appears after a bad repair of a deadlock. Two threads take their first lock, fail with `tryLock` for the second, release, wait the same time and collide again. A **random** pause breaks the rhythm. The same happens between services when a failing message is delivered again and again.

**Starvation** happens with an unfair lock that is used all the time, or when long tasks occupy all threads of a pool. A special case is a pool in which tasks wait for other tasks in the same queue. No lock is involved, but nothing moves, and `jstack` does not report a deadlock.

### Example
```java run
import java.util.concurrent.locks.ReentrantLock;

public class Main {
    // Takes both locks or none. It never waits while it holds one.
    static boolean withBoth(ReentrantLock first, ReentrantLock second, Runnable work) {
        if (!first.tryLock()) return false;
        try {
            if (!second.tryLock()) return false;
            try {
                work.run();
                return true;
            } finally { second.unlock(); }
        } finally { first.unlock(); }
    }

    public static void main(String[] args) throws InterruptedException {
        ReentrantLock stock = new ReentrantLock(), order = new ReentrantLock();
        order.lock();                                            // main holds the second lock
        Thread t = new Thread(() -> System.out.println(withBoth(stock, order, () -> {})));
        t.start();
        t.join();
        order.unlock();
        System.out.println(withBoth(stock, order, () -> System.out.println("both locks")));
    }
}
```
```text
false
both locks
true
```

### Remember
- Deadlock: idle and stuck. Livelock: busy and stuck. Starvation: others are always first.
- Remove one of the four conditions.
- A retry needs a random pause and a limit.

### Common wrong answers
- "A deadlock needs exactly two threads." The circle can have any length. With a lock that is not reentrant, one thread is enough.
- "The JVM resolves deadlocks." It only reports them in a thread dump. Databases do resolve them by ending one transaction.

### Follow-ups
- **What does a fair lock do?** `new ReentrantLock(true)` gives the lock to the thread that waited longest. This prevents starvation at this lock, but costs throughput.
- **Can the database cause a deadlock together with Java locks?** Yes. One thread holds a Java lock and waits for a row, another holds the row and waits for the Java lock. Neither side can see the complete circle.

## What does happens-before mean in the Java memory model?
id: happens-before
level: intermediate
type: concept

### Short answer
Happens-before is the guarantee that one action sees the results of another. If a write happens-before a read, the read sees it. The most important rules are: unlock before the next lock of the same monitor, volatile write before the later read, `start()` before the new thread, and the end of a thread before `join()` returns.

### Explanation
The name suggests time, but it is about **visibility**. Thread B may run an hour later than thread A and still see an old value, if there is no happens-before relation between them.

The rules can be combined, because the relation is transitive. This is how `volatile` publishes other data:

1. Thread A writes `price = 80`. Then it writes the volatile `ready`.
2. Thread B reads `ready` and sees `true`. Then it reads `price`.
3. The chain connects the first write with the last read, so B sees 80.

Ready classes give the same guarantee, and their documentation says so. Putting an object into a `ConcurrentHashMap` or a `BlockingQueue` happens-before the access by another thread. Everything before `submit` happens-before the task, and everything in the task happens-before `Future.get()` returns.

**Final fields** have a rule of their own. After the constructor has ended, every thread sees their correct values, even if the reference was passed on without synchronization. This holds only if `this` did not escape from the constructor.

If all accesses are ordered this way, the program has no data race. It then behaves as if the steps of all threads were simply mixed in one common sequence.

### Example
```java run
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class Main {
    static final class Order { int total; String status; }        // no volatile, no lock

    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<Order> queue = new ArrayBlockingQueue<>(1);
        Thread packer = new Thread(() -> {
            try {
                Order o = queue.take();                           // sees all writes before put
                System.out.println(o.total + " " + o.status);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        packer.start();
        Order o = new Order();
        o.total = 120;
        o.status = "PAID";
        queue.put(o);                                             // do not change o after this line
        packer.join();
    }
}
```
```text
120 PAID
```

### Remember
- It is about visibility, not about the clock.
- Both threads must use the **same** lock or the same volatile variable.
- Queues, futures and concurrent maps include the guarantee.

### Common wrong answers
- "If A runs before B in time, B sees the changes of A." Not without a rule that connects them.
- "The compiler never changes the order of my code." It may, as long as the single thread cannot notice it. Other threads can.

### Follow-ups
- **Does Thread.sleep create a happens-before relation?** No. A test with `sleep` may work by chance, but nothing is guaranteed.
- **What are weaker modes of VarHandle for?** `setRelease` and `getAcquire` give the publishing effect with fewer restrictions than `volatile`. They are for authors of low-level libraries.

## How do wait and notify work, and why does wait belong in a loop?
id: wait-notify
level: intermediate
type: concept

### Short answer
`wait()` releases the monitor and puts the thread to sleep until another thread calls `notify()` or `notifyAll()` on the same object. After waking up, it must get the monitor again. The condition may be false by then, so it has to be checked in a `while` loop. Both methods may be called only while holding the monitor.

### Explanation
There are three reasons for the loop:

1. **Another thread was faster.** Between the signal and the new acquisition of the monitor, someone else may have taken the element.
2. **Several conditions share one object.** `notifyAll` wakes threads that wait for something else.
3. **Spurious wakeups.** The specification allows `wait()` to return without a reason.

Why is the monitor required? Otherwise a signal could get lost. The consumer checks "is empty", then the producer adds an element and signals, and only then does the consumer begin to wait. With the monitor, checking and waiting are one atomic step.

`notify()` wakes one thread, and you cannot choose which one. If it waits for a different condition, the signal is wasted, and the program may stop. `notifyAll()` is the safe choice.

In new code, use a `BlockingQueue`, a `CountDownLatch` or a `Semaphore`. Interviewers ask about `wait` because it shows whether you understand conditions.

### Example
```java run
public class Main {
    static final class Slot {
        private String order;                                  // null means empty
        synchronized void put(String o) throws InterruptedException {
            while (order != null) wait();
            order = o;
            notifyAll();
        }
        synchronized String take() throws InterruptedException {
            while (order == null) wait();
            String o = order;
            order = null;
            notifyAll();
            return o;
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Slot slot = new Slot();
        Thread cook = new Thread(() -> {
            try {
                for (String o : new String[] {"soup", "pasta", "cake"}) slot.put(o);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        cook.start();
        for (int i = 0; i < 3; i++) System.out.println(slot.take());
        cook.join();
    }
}
```
```text
soup
pasta
cake
```

### Remember
- `while (!condition) wait();`, never `if`.
- `wait` releases this monitor, `sleep` releases nothing.
- `notifyAll` unless you can prove that `notify` is enough.

### Common wrong answers
- "notify hands the lock over at once." The other thread can continue only after the notifying thread has left its synchronized block.
- "wait releases all locks of the thread." Only the monitor on which it was called. Other locks stay held, which can cause a deadlock.

### Follow-ups
- **Why are wait and notify methods of Object?** Because every object can be a monitor, and waiting belongs to the monitor, not to the thread.
- **What happens if notify is called and nobody waits?** Nothing. The signal is not stored. That is why the state must be kept in a variable.

## When would you choose ReentrantLock over synchronized?
id: reentrantlock-synchronized
level: intermediate
type: concept

### Short answer
I use `synchronized` by default, because it is short and always releases the lock. I choose `ReentrantLock` when I need `tryLock`, a time limit, interruptible waiting, fairness or more than one condition. On Java 21 to 23, slow calls with virtual threads were another reason. Speed is normally not a reason.

### Explanation
What only `ReentrantLock` can do:

- **`tryLock()`** returns at once with `false` if the lock is taken. Useful for "skip this run if the last one is still active".
- **`tryLock(2, SECONDS)`** limits the wait and turns a possible deadlock into an error you can handle.
- **`lockInterruptibly()`** lets a waiting thread react to an interrupt.
- **Fairness** with `new ReentrantLock(true)`.
- **Several `Condition` objects**, for example "not full" and "not empty".
- **Locking across methods**: take it in one method and release it in another. Possible, but hard to read.

The price is discipline. The correct form is `lock()` directly **before** `try`, and `unlock()` in `finally`. If `lock()` stands inside the `try` and fails, `unlock()` throws an `IllegalMonitorStateException` and hides the first error.

With `tryLock()`, `unlock()` may be called only if the result was `true`.

A small surprise: `tryLock()` without arguments ignores fairness and takes a free lock even if others are waiting. `tryLock(0, SECONDS)` respects it.

### Example
```java run
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

public class Main {
    static final ReentrantLock REPORT = new ReentrantLock();

    static String createReport() throws InterruptedException {
        if (!REPORT.tryLock(50, TimeUnit.MILLISECONDS)) return "already running, please try later";
        try {
            return "report created";
        } finally {
            REPORT.unlock();
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println(createReport());
        REPORT.lock();
        try {
            Thread other = new Thread(() -> {
                try {
                    System.out.println(createReport());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            other.start();
            other.join();
        } finally {
            REPORT.unlock();
        }
    }
}
```
```text
report created
already running, please try later
```

### Remember
- Default: `synchronized`. Special needs: `ReentrantLock`.
- `lock()` before `try`, `unlock()` in `finally`.
- Check the result of `tryLock`.

### Common wrong answers
- "ReentrantLock is always faster." That was a topic in Java 5. Today measure your own case, the difference is rarely important.
- "synchronized is not reentrant, hence the name." Both are reentrant.

### Follow-ups
- **What does fairness cost?** The lock goes to the longest waiting thread, which first has to wake up. In the meantime nobody works, so throughput drops.
- **How do both look in a thread dump?** A thread at a monitor is `BLOCKED`, and the dump shows the owner. At a `ReentrantLock` it is `WAITING (parking)`. Start `jstack -l` to see the owned locks of this kind.

## When does a ReadWriteLock help, and when does it make things slower?
id: readwritelock
level: intermediate
type: concept

### Short answer
A `ReadWriteLock` allows many readers at the same time, but only one writer alone. It helps when reads are frequent and take some time, and writes are rare. For very short reads it is often slower than a simple lock, because managing the readers costs more than the protected work.

### Explanation
Every reader changes the shared counter of readers with a CAS when it enters and leaves. So all processors compete for the same memory location, even though nobody writes data. If the protected block only reads one field, this cost dominates.

Points to know about `ReentrantReadWriteLock`:

- **Both locks are reentrant.** A thread with the write lock can also take the read lock.
- **Downgrading works:** take the write lock, then the read lock, then release the write lock. No other writer can come in between.
- **Upgrading does not work:** with the read lock, waiting for the write lock never ends.
- **Writers can wait for a long time** when readers arrive all the time. The default mode has only a simple rule against this: a new reader normally waits if a writer is first in the queue.

Often there are better solutions for data that is read very often:

- A `ConcurrentHashMap`, whose reads normally need no lock.
- An immutable object behind a `volatile` reference. Readers need no lock, a writer replaces the object.

### Example
```java run
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class Main {
    static final class PriceList {
        private final ReadWriteLock lock = new ReentrantReadWriteLock();
        private final TreeMap<String, Integer> prices = new TreeMap<>();   // protected by lock

        void set(String product, int cents) {
            lock.writeLock().lock();
            try { prices.put(product, cents); } finally { lock.writeLock().unlock(); }
        }
        int totalOf(String from, String to) {
            lock.readLock().lock();
            try {
                return prices.subMap(from, true, to, true).values().stream().mapToInt(i -> i).sum();
            } finally { lock.readLock().unlock(); }
        }
    }

    public static void main(String[] args) {
        PriceList list = new PriceList();
        Map.of("apple", 30, "bread", 250, "milk", 120).forEach(list::set);
        System.out.println(list.totalOf("apple", "bread"));
    }
}
```
```text
280
```

### Remember
- Useful for long reads and rare writes.
- Down from write to read is possible, up from read to write is not.
- An immutable snapshot behind `volatile` is often simpler and faster.

### Common wrong answers
- "Readers do not need a lock, only the writers do." Then a reader could see a `TreeMap` in the middle of a change.
- "It is always better than a simple lock for reading." Measure it. For short blocks the overhead wins.

### Follow-ups
- **What is the snapshot solution in code?** `private volatile Map<String, Integer> prices = Map.of();`, and the writer assigns `Map.copyOf(changed)`. Several writers still need a lock among themselves.
- **Can an LRU cache use the read lock for get?** Not with a `LinkedHashMap` in access order. There, `get` changes the order of the entries, so it is a write.

## How do atomic classes work without a lock?
id: cas-atomics
level: intermediate
type: concept

### Short answer
They use the processor instruction compare and set, CAS. It writes a new value only if the variable still has the expected old value. If another thread was faster, it fails, and the method reads again and repeats. No thread is suspended, and a deadlock is not possible.

### Explanation
`updateAndGet` shows the pattern: read, calculate, CAS, repeat on failure. So the function you pass can be called **several times** for one update. It must have no side effects, such as sending a message, and it should be fast.

The approach is optimistic: it assumes that nobody interferes and checks this at the end. A lock is pessimistic. The optimistic way wins when conflicts are rare and the calculation is short. With heavy contention, many attempts are wasted.

"Lock-free" has an exact meaning: at least one thread always makes progress. If a thread is stopped by the operating system in the middle of an update, others can still continue. With a lock they would all wait.

The limit is **one variable**. If two values belong together, put them into an immutable record and use an `AtomicReference` for the record. If the conditions become complicated, a lock is easier to read.

Useful methods are `getAndIncrement`, `incrementAndGet`, `compareAndSet`, `updateAndGet`, `accumulateAndGet` and `getAndSet`.

### Example
```java run
import java.util.concurrent.atomic.AtomicReference;

public class Main {
    record Stats(int orders, long revenue) {
        Stats add(long amount) { return new Stats(orders + 1, revenue + amount); }
    }

    public static void main(String[] args) throws InterruptedException {
        AtomicReference<Stats> stats = new AtomicReference<>(new Stats(0, 0));
        Runnable shop = () -> { for (int i = 0; i < 10_000; i++) stats.updateAndGet(s -> s.add(5)); };
        Thread a = new Thread(shop), b = new Thread(shop);
        a.start(); b.start();
        a.join(); b.join();
        System.out.println(stats.get());                      // both values always fit together
    }
}
```
```text
Stats[orders=20000, revenue=100000]
```

### Remember
- CAS: "write only if nothing has changed".
- Functions in `updateAndGet` may run more than once.
- Several values: one immutable object in an `AtomicReference`.

### Common wrong answers
- "Atomic classes use synchronized inside." They use CAS or a similar instruction such as an atomic add.
- "Two atomic variables are updated together." Each is atomic alone. Between the two changes, other threads see a mixed state.

### Follow-ups
- **What is weakCompareAndSetPlain and its relatives for?** They may fail without a reason and give fewer ordering guarantees. That is cheaper on some processors, and useful only in a loop.
- **Is incrementAndGet a CAS loop?** On common processors the JIT compiler replaces it with an atomic add instruction, which needs no loop in the Java code.

## What is the ABA problem with compare and set?
id: aba-problem
level: advanced
type: concept

### Short answer
CAS checks only whether the value is the same as before, not whether it was changed in between. If a value goes from A to B and back to A, the CAS succeeds, although the world around it may be different. An additional version number solves it, for example with `AtomicStampedReference`.

### Explanation
The classic case is a lock-free stack that reuses its nodes. Thread 1 reads the top node A and its next node B. It is then paused. Other threads remove A and B, and put A back. Thread 1 continues, its CAS on A succeeds, and it sets B as the top, although B is no longer in the stack.

In Java the problem is **less common** than in languages with manual memory management. As long as thread 1 holds a reference to A, the garbage collector cannot reuse this memory. A **new** node is never the same as the old one by accident. The problem returns if you recycle nodes yourself, or if the values are numbers, enums or shared constants.

For a counter or a balance, ABA often does no harm. If the stock was 5, then 4, then 5 again, selling one item is still correct. The question is whether the **history** matters.

The same idea exists in databases. Optimistic locking uses a version column that only grows, and does not compare the old content.

### Example
```java run
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicStampedReference;

public class Main {
    enum Status { OPEN, LOCKED }

    public static void main(String[] args) {
        AtomicReference<Status> plain = new AtomicReference<>(Status.OPEN);
        Status seen = plain.get();
        plain.set(Status.LOCKED);                                // another thread locks and opens again
        plain.set(Status.OPEN);
        System.out.println(plain.compareAndSet(seen, Status.LOCKED));

        AtomicStampedReference<Status> stamped = new AtomicStampedReference<>(Status.OPEN, 0);
        int version = stamped.getStamp();
        stamped.set(Status.LOCKED, 1);
        stamped.set(Status.OPEN, 2);
        System.out.println(stamped.compareAndSet(Status.OPEN, Status.LOCKED, version, version + 1));
    }
}
```
```text
true
false
```

### Remember
- CAS compares the value, not the history.
- A version that only grows makes every change visible.
- Garbage collection prevents the classic memory variant, but not the logical one.

### Common wrong answers
- "Java cannot have the ABA problem." It can, with reused nodes, numbers, enums and other shared values.
- "volatile prevents it." It makes the current value visible, but not that it changed twice.

### Follow-ups
- **What is AtomicMarkableReference?** The same idea with one boolean instead of a number. It is used to mark a node as deleted, not to count versions.
- **Can the stamp overflow?** It is an `int`, so after about four billion changes it repeats. The failure would need exactly this number of changes between read and CAS.

## When is LongAdder better than AtomicLong?
id: longadder
level: advanced
type: concept

### Short answer
When many threads increase the same counter and it is read only now and then, for example a metric. `LongAdder` spreads the additions over several cells, so the threads disturb each other less. `AtomicLong` is right when each update needs the exact new value, for example for a sequence number.

### Explanation
With `AtomicLong`, all processors write to the same memory location. The cache line with this value moves from core to core, and each update waits for it. The more threads, the slower each update.

`LongAdder` starts with one field, `base`. Only when a CAS on it fails does it create an array of cells. Each thread is assigned to a cell and can switch to another one after a collision. The table grows in powers of two, up to about the number of processors. The cells are padded so that two of them do not share a cache line. Otherwise they would slow each other down although they are independent. That effect is called **false sharing**.

The price:

- **`sum()` is not a snapshot.** It adds the cells while others may continue. If all writing threads have finished and you have a happens-before relation to them, for example after `join()`, it is exact.
- **There is no `compareAndSet`** and no "add and tell me the result". A limit such as "at most 100" cannot be built on it.
- **More memory** once there is contention.

`LongAccumulator` generalizes the idea to other functions, such as the maximum. The function must not depend on the order of the values.

### Example
```java run
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAccumulator;
import java.util.concurrent.atomic.LongAdder;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        LongAdder requests = new LongAdder();
        LongAccumulator slowest = new LongAccumulator(Math::max, 0);
        AtomicLong invoiceNumber = new AtomicLong(1000);
        Runnable client = () -> {
            for (int ms = 1; ms <= 5_000; ms++) {
                requests.increment();
                slowest.accumulate(ms);
            }
        };
        Thread[] threads = new Thread[4];
        for (int i = 0; i < threads.length; i++) (threads[i] = new Thread(client)).start();
        for (Thread t : threads) t.join();
        System.out.println(requests.sum() + " " + slowest.get() + " " + invoiceNumber.incrementAndGet());
    }
}
```
```text
20000 5000 1001
```

### Remember
- Write often, read rarely: `LongAdder`.
- Exact value for each step, or a condition: `AtomicLong`.
- `sum()` is exact only when nobody is writing.

### Common wrong answers
- "LongAdder is always the better counter." Without contention there is little difference, and it can do less.
- "Read sum() and then reset() to collect metrics." Updates between the two calls are lost. `sumThenReset()` reduces the gap, but is not atomic as a whole either.

### Follow-ups
- **How do you count for each key?** `map.computeIfAbsent(key, k -> new LongAdder()).increment()` on a `ConcurrentHashMap`.
- **How do you see false sharing in practice?** With a hardware profiler, for example `perf c2c` on Linux. A sign is independent counters that become much faster when they are moved apart in memory.

## What is optimistic reading with StampedLock?
id: stampedlock
level: advanced
type: concept

### Short answer
`tryOptimisticRead` returns a number, the stamp, without taking a lock. I copy the fields into local variables and then ask `validate(stamp)` whether a writer was active in the meantime. If so, I repeat the read with a real read lock. Readers do not change any shared state, so this scales better than a `ReadWriteLock`.

### Explanation
The lock contains a version that changes with each write. `validate` returns `false` if the version is no longer the same. If a writer is active at the start, the stamp is 0, and `validate(0)` is always `false`.

Between reading and validating, the values may be **inconsistent**, a mix of old and new. So the rules are strict:

1. Only copy fields into local variables. Do not calculate with them, do not use them as an index, and do not call other methods before `validate`.
2. The data should be a few simple fields. Walking through a `HashMap` that is just being changed can throw exceptions or even loop.
3. Always have the fallback with a real read lock.

The price of the speed:

- **Not reentrant.** A thread that takes the write lock twice blocks itself forever.
- **No `Condition`,** and no owner. The lock does not know which thread holds it, so a thread dump helps less.
- Two ideas in one class are easy to use wrongly.

It is a tool for small, hot data structures inside libraries, such as a point with two coordinates. In business code, an immutable record in a `volatile` field is usually equally fast to read and much simpler.

### Example
```java run
import java.util.concurrent.locks.StampedLock;

public class Main {
    static final StampedLock LOCK = new StampedLock();
    static double net = 100, tax = 19;                         // belong together

    static void change(double newNet, double newTax) {
        long stamp = LOCK.writeLock();
        try { net = newNet; tax = newTax; } finally { LOCK.unlockWrite(stamp); }
    }

    static double gross(Runnable inBetween) {
        long stamp = LOCK.tryOptimisticRead();
        double n = net;
        inBetween.run();                                       // simulates a writer at a bad moment
        double t = tax;
        if (LOCK.validate(stamp)) return n + t;
        System.out.println("changed, read again: " + n + " and " + t);
        stamp = LOCK.readLock();
        try { return net + tax; } finally { LOCK.unlockRead(stamp); }
    }

    public static void main(String[] args) {
        System.out.println(gross(() -> {}));
        System.out.println(gross(() -> change(200, 38)));
    }
}
```
```text
119.0
changed, read again: 100.0 and 38.0
238.0
```

### Remember
- Copy, validate, then calculate.
- Not reentrant and without conditions.
- Without the fallback the code is wrong.

### Common wrong answers
- "An optimistic read blocks writers." It takes no lock at all, so writers are never delayed.
- "StampedLock replaces ReentrantReadWriteLock everywhere." It lacks reentrancy, conditions and an owner.

### Follow-ups
- **Can you turn a read into a write?** `tryConvertToWriteLock(stamp)` tries it and returns 0 if it is not possible. Unlike with `ReentrantReadWriteLock`, a failure is reported and does not block forever.
- **Why must the fields not be used before validate?** Because a combination that never existed can cause an error that is hard to explain, for example a division by zero or an index outside the array.

## How do you write double-checked locking correctly, and what are better alternatives?
id: double-checked-locking
level: advanced
type: concept

### Short answer
Check the field without a lock, then lock, check again, and create the object. The field must be `volatile`. Otherwise another thread can see the reference before it sees the content of the object. For static fields, the holder class is simpler and needs no `volatile` and no lock in my code.

### Explanation
**Why two checks?** The first avoids the lock in the normal case. The second is needed because two threads can pass the first check at the same time.

**Why `volatile`?** `instance = new Config()` consists of several steps: allocate memory, run the constructor, store the reference. Without `volatile`, another thread may see the stored reference but not the writes of the constructor. This thread does not take the lock, so there is no happens-before relation. The pattern works only since Java 5, when the memory model was revised.

A local variable in the method avoids a second volatile read.

Better alternatives:

1. **Holder class.** The JVM initializes a class at its first use and guarantees that this happens once, with full visibility.
2. **Enum with one constant.** Also safe against reflection and serialization.
3. **Eager creation** in a static final field. Fine if the object is cheap or always needed.
4. **A dependency injection container** that manages single instances.

Java 25 contains `StableValue` as a **preview** feature for lazy values that the JIT compiler can treat like constants.

If creating the object can fail, the holder class has a disadvantage. After a failed static initialization, each later access throws a `NoClassDefFoundError`. Double-checked locking can try again.

### Example
```java run
public class Main {
    static final class Config {
        private static volatile Config instance;
        private static int created = 0;
        private Config() { created++; }

        static Config get() {
            Config c = instance;                       // one volatile read in the normal case
            if (c == null) {
                synchronized (Config.class) {
                    c = instance;
                    if (c == null) instance = c = new Config();
                }
            }
            return c;
        }
    }
    static final class Rates {
        private Rates() { System.out.println("rates loaded"); }
        private static final class Holder { static final Rates INSTANCE = new Rates(); }
        static Rates get() { return Holder.INSTANCE; }
    }

    public static void main(String[] args) throws InterruptedException {
        Thread[] threads = new Thread[8];
        for (int i = 0; i < threads.length; i++) (threads[i] = new Thread(Config::get)).start();
        for (Thread t : threads) t.join();
        System.out.println("created " + Config.created);
        System.out.println("before first use");
        System.out.println(Rates.get() == Rates.get());
    }
}
```
```text
created 1
before first use
rates loaded
true
```

### Remember
- `volatile` is required, not an optimization.
- Two checks, one lock, one local variable.
- Holder class for static fields, double-checked locking for instance fields.

### Common wrong answers
- "The second check is not necessary." Two threads can wait at the lock, and both would create an object.
- "It works without volatile, I tested it." The error depends on compiler and processor. A test that passes proves nothing.

### Follow-ups
- **Does it work without volatile if the object is immutable?** If all its fields are final, their content is seen correctly. But the unprotected field may be read twice with different results, so you must also read it only once into a local variable. `volatile` is clearer.
- **Is a simple synchronized getter acceptable?** Very often yes. An uncontended lock is cheap. Use the complicated version only if a measurement shows a problem.

## What is wrong with synchronizing on an Integer or another field that changes?
id: lock-on-boxed
level: intermediate
type: tricky

### Short answer
The lock belongs to the object, not to the variable. With `synchronized (count) { count++; }`, the increment stores a **new** `Integer` in the field. The next thread then locks a different object, and both are inside at the same time. The lock must be a `private final` object that never changes.

### Explanation
There are two separate problems:

1. **The object changes.** `count++` on an `Integer` unboxes, adds and boxes again. After that, the field points to another object. Mutual exclusion is gone.
2. **The object is shared.** Small `Integer` values come from a cache of the JVM. Two classes that both lock `Integer.valueOf(1)` block each other without knowing it. The same is true for string literals, which are shared in the whole JVM.

In addition, wrapper classes are value-based since Java 16. The compiler warns when you lock on them, and code must not depend on their identity.

The same error appears with a list: `synchronized (orders) { orders = new ArrayList<>(orders); }`. It looks harmless, and the lock is replaced in the middle.

If only a number is counted, no lock is needed at all. `AtomicInteger` does it.

### Example
```java run
public class Main {
    static Integer count = 0;
    static final Object LOCK = new Object();

    public static void main(String[] args) {
        synchronized (count) {
            System.out.println(Thread.holdsLock(count));
            count++;
            System.out.println(Thread.holdsLock(count));     // now another object
        }
        synchronized (LOCK) {
            count++;
            System.out.println(Thread.holdsLock(LOCK));
        }
    }
}
```
```text
true
false
true
```

### Remember
- Lock fields are `private` and `final`.
- Never lock on boxed numbers, strings or other shared objects.
- Boxed numbers never change, a new object takes their place.

### Common wrong answers
- "The variable count is locked, so it is safe." There is no lock on variables in Java.
- "It throws an exception at the end of the block." The block releases the object it locked at the beginning. Nothing fails visibly.

### Follow-ups
- **Is synchronized (getClass()) a good idea?** No. In a subclass it gives a different object. Name the class explicitly: `synchronized (Account.class)`.
- **What happens with synchronized (null)?** A `NullPointerException` when the block is entered.

## Why does a thread hang when it goes from the read lock to the write lock?
id: read-to-write-upgrade
level: advanced
type: tricky

### Short answer
In `ReentrantReadWriteLock`, the write lock waits until **all** readers have released their lock. One of these readers is the thread itself, so it waits for itself forever. The way out is to release the read lock, take the write lock and check the condition again.

### Explanation
Why did the designers not support an upgrade? If two readers wanted it at the same time, each would wait for the other to release its read lock. So a general upgrade would be a source of deadlocks.

The correct sequence for a cache is:

1. Take the read lock and look. If the value exists, return it.
2. Release the read lock.
3. Take the write lock and **look again**, because another thread may have been faster.
4. Load and store the value.
5. If you still need to read afterwards, take the read lock **before** you release the write lock. This downgrade is allowed.

This error is dangerous in production. It appears only on the path with a missing value, and a thread dump does not report it as a deadlock: the JVM does not record which threads hold a read lock, so it cannot find a circle. After that, every new writer waits as well, and soon also the readers.

`tryLock()` shows the problem without hanging.

### Example
```java run
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class Main {
    public static void main(String[] args) {
        ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
        lock.readLock().lock();
        System.out.println("upgrade " + lock.writeLock().tryLock());
        lock.readLock().unlock();

        lock.writeLock().lock();
        System.out.println("downgrade " + lock.readLock().tryLock());
        lock.writeLock().unlock();
        System.out.println(lock.getReadHoldCount() + " " + lock.isWriteLocked());
        lock.readLock().unlock();
    }
}
```
```text
upgrade false
downgrade true
1 false
```

### Remember
- Read to write: never directly.
- After changing the lock, check the condition again.
- The JVM does not detect deadlocks with read locks.

### Common wrong answers
- "The lock is reentrant, so it works." Reentrant means the same lock again, or write to read. Read to write is excluded.
- "It throws an IllegalMonitorStateException." `lock()` simply waits.

### Follow-ups
- **What would you use for such a cache today?** `ConcurrentHashMap.computeIfAbsent`. It locks only a small part of the table and loads each value once.
- **How does StampedLock solve it?** `tryConvertToWriteLock` succeeds if the thread is the only reader. Otherwise it returns 0, and you take the normal way.

## What does this program print? ReentrantLock hold counts
id: output-hold-count
level: basic
type: output

```java
import java.util.concurrent.locks.ReentrantLock;

public class Main {
    static final ReentrantLock lock = new ReentrantLock();

    static void otherThread() throws InterruptedException {
        Thread t = new Thread(() -> {
            boolean ok = lock.tryLock();
            System.out.println("other " + ok + " " + lock.getHoldCount());
            if (ok) lock.unlock();
        });
        t.start();
        t.join();
    }

    public static void main(String[] args) throws InterruptedException {
        lock.lock();
        lock.lock();
        System.out.println("main " + lock.getHoldCount());
        lock.unlock();
        otherThread();
        lock.unlock();
        otherThread();
    }
}
```

### Short answer
It prints `main 2`, `other false 0` and `other true 1`. The main thread took the lock twice, so it must release it twice. After the first `unlock()` the lock is still taken, and `tryLock()` in the other thread returns `false` at once.

### Explanation
A `ReentrantLock` remembers its owner and a counter. Each `lock()` of the owner adds one, each `unlock()` subtracts one. The lock is free only at zero.

`getHoldCount()` tells how often the **current** thread holds the lock. In the other thread it is 0, although the lock is taken. For the general question there is `isLocked()`.

`tryLock()` never waits. That is why the program cannot hang here. With `lock()`, the first call of `otherThread()` would wait forever: main waits in `join()`, and the other thread waits for main.

### Example
```java run
import java.util.concurrent.locks.ReentrantLock;

public class Main {
    static final ReentrantLock lock = new ReentrantLock();

    static void otherThread() throws InterruptedException {
        Thread t = new Thread(() -> {
            boolean ok = lock.tryLock();
            System.out.println("other " + ok + " " + lock.getHoldCount());
            if (ok) lock.unlock();
        });
        t.start();
        t.join();
    }

    public static void main(String[] args) throws InterruptedException {
        lock.lock();
        lock.lock();
        System.out.println("main " + lock.getHoldCount());
        lock.unlock();
        otherThread();
        lock.unlock();
        otherThread();
    }
}
```
```text
main 2
other false 0
other true 1
```

### Remember
- One `unlock()` for each `lock()`.
- `getHoldCount()` belongs to the calling thread.
- `tryLock()` answers immediately.

### Common wrong answers
- "The first unlock releases the lock completely." It only reduces the counter from 2 to 1.
- "A second lock() by the same thread is a deadlock." Not with a reentrant lock. It would be one with `StampedLock`.

### Follow-ups
- **What happens with one unlock too many?** An `IllegalMonitorStateException`, because the thread is no longer the owner.
- **What are these methods good for?** For assertions, for example `assert lock.isHeldByCurrentThread();` in a private method that expects the lock.

## What does this program print? compareAndSet with Integer objects
id: output-cas-integer
level: intermediate
type: output

```java
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class Main {
    public static void main(String[] args) {
        AtomicInteger number = new AtomicInteger(1000);
        System.out.println(number.compareAndSet(1000, 1001));

        AtomicReference<Integer> small = new AtomicReference<>(100);
        System.out.println(small.compareAndSet(100, 101));

        AtomicReference<Integer> price = new AtomicReference<>(1000);
        System.out.println(price.compareAndSet(1000, 1001));
        Integer current = price.get();
        System.out.println(price.compareAndSet(current, 1001) + " " + price.get());
    }
}
```

### Short answer
With default settings it prints `true`, `true`, `false` and `true 1001`. `AtomicInteger` compares numbers. `AtomicReference` compares with `==`, so it needs the **same object**. For 100, both boxes come from the `Integer` cache. For 1000, two different objects are created.

### Explanation
The literal `1000` is boxed twice, once in the constructor call and once as the expected value. `Integer.valueOf` guarantees shared objects only for -128 to 127. For larger numbers it creates a new object, unless the JVM was started with a larger cache.

The correct pattern reads the current reference first and passes exactly this object as the expected value. `updateAndGet` does this for you.

The bug is dangerous, because tests often use small numbers. With small prices everything works. In production, the `compareAndSet` fails each time, and a retry loop that boxes the expected value again never ends.

### Example
```java run
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class Main {
    public static void main(String[] args) {
        AtomicInteger number = new AtomicInteger(1000);
        System.out.println(number.compareAndSet(1000, 1001));

        AtomicReference<Integer> small = new AtomicReference<>(100);
        System.out.println(small.compareAndSet(100, 101));

        AtomicReference<Integer> price = new AtomicReference<>(1000);
        System.out.println(price.compareAndSet(1000, 1001));
        Integer current = price.get();
        System.out.println(price.compareAndSet(current, 1001) + " " + price.get());
    }
}
```
```text
true
true
false
true 1001
```

### Remember
- `AtomicReference` compares identity, not `equals`.
- Use `AtomicInteger` and `AtomicLong` for numbers.
- Pass the object you got from `get()` as the expected value.

### Common wrong answers
- "It uses equals, so all are true." The documentation says `==`, and the processor instruction can compare only the reference.
- "The third line throws an exception." A failed `compareAndSet` returns `false` and changes nothing.

### Follow-ups
- **Does the same problem exist with String?** Yes. A literal is shared, but a string built at run time is a different object with the same text.
- **How does ConcurrentHashMap.replace(key, old, new) compare?** With `equals`. So it works with boxed numbers of any size.

## What does this program print? notify and unlock without owning the lock
id: output-not-owner
level: intermediate
type: output

```java
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Main {
    static void attempt(String name, Runnable action) {
        try {
            action.run();
            System.out.println(name + " ok");
        } catch (RuntimeException e) {
            System.out.println(name + " " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        Object monitor = new Object();
        ReentrantLock lock = new ReentrantLock();
        Condition changed = lock.newCondition();

        attempt("notify", monitor::notify);
        attempt("notify inside", () -> { synchronized (monitor) { monitor.notify(); } });
        attempt("signal", changed::signal);
        attempt("unlock", lock::unlock);
        synchronized (lock) {
            attempt("signal in synchronized", changed::signal);
        }
    }
}
```

### Short answer
It prints `notify IllegalMonitorStateException`, `notify inside ok`, and then the same exception for `signal`, `unlock` and `signal in synchronized`. Every one of these operations needs the ownership of its own lock. `synchronized (lock)` takes the monitor of the lock object, which has nothing to do with `lock.lock()`.

### Explanation
`notify`, `notifyAll` and `wait` check whether the current thread holds the monitor of the object. `signal`, `signalAll` and `await` check whether it holds the `Lock` that created the condition. `unlock` checks the owner as well.

In the second attempt nobody waits. `notify()` does nothing, and that is allowed.

The last line shows a real mistake. A `ReentrantLock` is an object, so it also has a monitor. `synchronized (lock)` compiles, but it is a second, independent lock. If one thread uses `lock.lock()` and another uses `synchronized (lock)`, they do not exclude each other. Both threads look protected in a code review, so static analysis tools have a rule for it.

### Example
```java run
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Main {
    static void attempt(String name, Runnable action) {
        try {
            action.run();
            System.out.println(name + " ok");
        } catch (RuntimeException e) {
            System.out.println(name + " " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        Object monitor = new Object();
        ReentrantLock lock = new ReentrantLock();
        Condition changed = lock.newCondition();

        attempt("notify", monitor::notify);
        attempt("notify inside", () -> { synchronized (monitor) { monitor.notify(); } });
        attempt("signal", changed::signal);
        attempt("unlock", lock::unlock);
        synchronized (lock) {
            attempt("signal in synchronized", changed::signal);
        }
    }
}
```
```text
notify IllegalMonitorStateException
notify inside ok
signal IllegalMonitorStateException
unlock IllegalMonitorStateException
signal in synchronized IllegalMonitorStateException
```

### Remember
- `wait` and `notify` need `synchronized`, `await` and `signal` need the `Lock`.
- A `Lock` object also has a monitor, and the two are independent.
- Calling `wait()` on a `Condition` instead of `await()` is a related typing error.

### Common wrong answers
- "notify without waiting threads throws." It only throws if the monitor is not held.
- "The code does not compile." The compiler does not check who owns a lock.

### Follow-ups
- **Why is the exception unchecked?** It shows an error in the program, not a situation the caller could handle.
- **Can another thread release a lock for you?** Not a `ReentrantLock`. A `Semaphore` has no owner, so any thread can release a permit.

## A service hangs completely in production, and the processor is idle. How do you check for a deadlock?
id: scenario-hang
level: advanced
type: scenario

An order service answers no requests. The process is running, processor load is near zero, and the health check times out. The operations team wants to restart it immediately.

### Short answer
Before the restart I take two or three thread dumps with `jstack` or `jcmd <pid> Thread.print`, a few seconds apart. If there is a deadlock of platform threads, the JVM names the threads and locks at the end of the dump. If not, I look for what most threads have in common, for example the same socket read or the same connection pool. Then the service can be restarted.

### Explanation
**Evidence first.** A restart destroys it, and the error will come back. The dumps take seconds. Remove one instance from the load balancer if possible, and keep it for the analysis.

**Reading the dump:**

1. Look for "Found one Java-level deadlock". It lists both threads, the lock each one waits for and who holds it. Add `-l` to see locks from `java.util.concurrent`.
2. No report does not mean that there is no deadlock. The JVM does not see circles that involve read locks, semaphores, a pool whose tasks wait for each other, or a lock in the database.
3. Compare the dumps. Threads with the same stack in all of them are stuck.
4. **Virtual threads** do not appear in `jstack`. Use `jcmd <pid> Thread.dump_to_file -format=json <file>`. In Java 25 the file shows on which object a thread is blocked and which monitors it owns, but it does not search for circles.

**Repair:** define one order for the locks, reduce the locked part, or use `tryLock` with a limit.

**Prevention:** a monitor in the application can call `ThreadMXBean.findDeadlockedThreads()` every minute, log the result and raise an alarm. The JVM cannot dissolve a deadlock, so a restart after the alarm is the only way.

### Example
```java run
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;

public class Main {
    static Thread worker(String name, Object first, Object second, CountDownLatch bothHoldOne) {
        Thread t = new Thread(() -> {
            synchronized (first) {
                bothHoldOne.countDown();
                try { bothHoldOne.await(); } catch (InterruptedException e) { return; }
                synchronized (second) { System.out.println("never printed"); }
            }
        }, name);
        t.setDaemon(true);                                       // so that this demo can end
        t.start();
        return t;
    }

    public static void main(String[] args) throws InterruptedException {
        Object stock = new Object(), orders = new Object();
        CountDownLatch latch = new CountDownLatch(2);
        worker("booking", stock, orders, latch);
        worker("cancelling", orders, stock, latch);

        ThreadMXBean threads = ManagementFactory.getThreadMXBean();
        long[] ids;
        while ((ids = threads.findDeadlockedThreads()) == null) Thread.sleep(10);
        Arrays.stream(threads.getThreadInfo(ids))
                .map(i -> i.getThreadName() + " waits for " + i.getLockOwnerName())
                .sorted().forEach(System.out::println);
    }
}
```
```text
booking waits for cancelling
cancelling waits for booking
```

### Remember
- Thread dumps before the restart, always more than one.
- No deadlock report does not mean no deadlock.
- Virtual threads need `Thread.dump_to_file`.

### Common wrong answers
- "A heap dump shows the reason." It shows objects. For waiting threads, the thread dump is quicker and smaller.
- "Interrupt the blocked threads." A thread that waits for a monitor does not react to an interrupt.

### Follow-ups
- **The dump shows no deadlock, but all request threads wait for a connection. What next?** Find out who holds the connections. Often the same threads need a second connection while holding the first, which is a deadlock over a pool.
- **How do you get a dump in a container without a JDK?** Send `SIGQUIT` with `kill -3 <pid>`. The JVM writes the dump to its standard output, so it appears in the container log.

## Response times explode under load, and many threads are BLOCKED on one monitor. What do you do?
id: scenario-contention
level: advanced
type: scenario

A price service has this method. With 10 users it takes 40 ms, with 200 users several seconds. The processors are mostly idle.

```java
class PriceService {
    interface Partner { int fetchCents(String product); }     // remote call, about 30 ms
    private final Partner partner;
    private final Map<String, Integer> cache = new HashMap<>();
    PriceService(Partner partner) { this.partner = partner; }

    synchronized int cents(String product) {
        Integer known = cache.get(product);
        if (known != null) return known;
        int loaded = partner.fetchCents(product);
        cache.put(product, loaded);
        return loaded;
    }
}
```

### Short answer
The lock is held during a remote call, so all requests wait in one line, even for different products and even for cached ones. At 30 ms for each call, the method can load about 33 products per second, no matter how many processors there are. I would use a `ConcurrentHashMap` and make sure that only requests for the same product wait for each other.

### Explanation
**Confirm it.** Thread dumps show many threads as `BLOCKED` on the same address, and one thread in a socket read that holds it. Java Flight Recorder has the event `jdk.JavaMonitorEnter` with the waiting times for each lock.

**Options, from simple to complete:**

1. **`ConcurrentHashMap.computeIfAbsent`.** Reading known values no longer waits. Each value is loaded once. But the function runs while a bin of the table is locked, so other keys in the same bin wait for the remote call. For slow loading this is not ideal.
2. **A map of futures.** The table stores a `CompletableFuture` for each product. Putting it in is fast, and the remote call runs outside the map's lock. Only requests for the same product wait. A failed load must be removed, otherwise the error stays in the cache.
3. **A caching library** adds a size limit, expiry and a refresh in the background. For production this is normally the right end.

**Also needed:** a timeout for the partner. Without it, one hanging call still blocks all requests for that product.

**General rule:** never do input or output while you hold a lock that many threads need. Measure the time *in* the lock, not only the time of the method.

### Example
```java run
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToIntFunction;

public class Main {
    static final class PriceService {
        private final ConcurrentMap<String, CompletableFuture<Integer>> cache = new ConcurrentHashMap<>();
        private final ToIntFunction<String> partner;
        PriceService(ToIntFunction<String> partner) { this.partner = partner; }

        int cents(String product) {
            CompletableFuture<Integer> mine = new CompletableFuture<>();
            CompletableFuture<Integer> other = cache.putIfAbsent(product, mine);
            if (other != null) return other.join();             // somebody loads it or has loaded it
            try {
                int loaded = partner.applyAsInt(product);       // no lock is held here
                mine.complete(loaded);
                return loaded;
            } catch (RuntimeException e) {
                cache.remove(product, mine);                    // the next request may try again
                mine.completeExceptionally(e);
                throw e;
            }
        }
    }

    public static void main(String[] args) {
        AtomicInteger calls = new AtomicInteger(), sum = new AtomicInteger();
        PriceService prices = new PriceService(p -> { calls.incrementAndGet(); return p.length() * 100; });
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 300; i++) {
                String product = i % 3 == 0 ? "tea" : i % 3 == 1 ? "milk" : "bread";
                pool.submit(() -> sum.addAndGet(prices.cents(product)));
            }
        }
        System.out.println("requests 300, partner calls " + calls.get() + ", sum " + sum.get());
    }
}
```
```text
requests 300, partner calls 3, sum 120000
```

### Remember
- Throughput of a lock = 1 ÷ time it is held.
- No remote calls, no file access and no slow logging inside a hot lock.
- Lock for each key instead of one lock for everything.

### Common wrong answers
- "More threads or more processors." They only make the line longer.
- "Remove synchronized." Then several threads change a `HashMap` at the same time, which loses entries and can damage its structure.

### Follow-ups
- **What if all prices expire at the same moment?** Many loads start together. Give each entry a slightly different lifetime, and refresh before the end of it.
- **Does this protect against overselling when there are three servers?** No. A Java lock works only inside one JVM. For shared stock, use the database, for example `UPDATE ... SET stock = stock - 1 WHERE id = ? AND stock > 0`.

## Transfer money between two accounts without a deadlock
id: coding-transfer
level: intermediate
type: coding

Write `transfer(from, to, amount)` for accounts that many threads use at the same time. Both balances must change together, and there must never be a deadlock.

- Returns `false` and changes nothing if the balance is too low
- A transfer from an account to itself must not hang
- After many transfers in both directions, the total amount is unchanged

Explain first why the simple solution with two nested locks can hang.

### Short answer
If one thread locks A and then B, while another locks B and then A, both can wait forever. I always lock the account with the smaller id first, independent of the direction of the transfer. Then no circle is possible. The check of the balance is done inside both locks.

### Explanation
The order needs a property that is unique and never changes. The account id is ideal. `System.identityHashCode` is sometimes suggested, but two objects can have the same value. Then you need an additional lock for this case.

The transfer to the same account works, because monitors are reentrant: the thread enters the same monitor twice.

An alternative is `tryLock` for both locks with release and a random pause. This is useful if the order is unknown, but it is more code and can fail.

Mention what happens in a real bank system: the balances are in a **database**. There the same rule applies. Lock the rows in the order of the id, with `SELECT ... FOR UPDATE`, inside one transaction. The database also detects deadlocks and ends one of the transactions, which the application must then repeat.

One transfer takes O(1) time. Transfers with different accounts run in parallel.

### Solution
```java run
public class Main {
    static final class Account {
        final long id;
        private long cents;                                    // protected by the monitor of this account
        Account(long id, long cents) { this.id = id; this.cents = cents; }
        synchronized long cents() { return cents; }
    }

    static boolean transfer(Account from, Account to, long amount) {
        if (amount <= 0) throw new IllegalArgumentException("amount must be positive");
        Account first = from.id < to.id ? from : to;
        Account second = first == from ? to : from;
        synchronized (first) {
            synchronized (second) {
                if (from.cents < amount) return false;
                from.cents -= amount;
                to.cents += amount;
                return true;
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Account a = new Account(1, 50_000), b = new Account(2, 50_000), c = new Account(3, 100);
        Thread there = new Thread(() -> { for (int i = 0; i < 100_000; i++) transfer(a, b, 7); });
        Thread back = new Thread(() -> { for (int i = 0; i < 100_000; i++) transfer(b, a, 5); });
        there.start(); back.start();
        there.join(); back.join();
        System.out.println("total " + (a.cents() + b.cents()));
        System.out.println(transfer(a, b, 1_000_000) + " " + transfer(c, c, 1));
        System.out.println("total " + (a.cents() + b.cents()));
    }
}
```
```text
total 100000
false true
total 100000
```

### Remember
- One global order for all locks.
- Check and change inside the same locks.
- The order key must be unique and constant.

### Common wrong answers
- "Lock `from` first and then `to`." That is exactly the version that hangs with two opposite transfers.
- "Make both balances atomic." Each change is then safe, but another thread can see the money missing in both accounts.

### Follow-ups
- **How do you read the total of all accounts consistently?** Lock all accounts in the order of the id, or use a snapshot in the database. Adding them one by one without locks can give a total that never existed.
- **Would one global lock be acceptable?** It is correct and simple. With low load it is a good solution. It becomes a bottleneck when many transfers run at the same time.

## Build a bounded buffer with Lock and Condition
id: coding-bounded-buffer
level: advanced
type: coding

Write a buffer with a fixed capacity for producers and consumers. `put` waits while it is full, `take` waits while it is empty. Use `ReentrantLock` and `Condition`, not a ready `BlockingQueue`.

- Capacity 2: a third `put` waits until somebody calls `take`
- Elements leave in the order in which they arrived
- Three producers with 1,000 numbers each and two consumers: nothing is lost and nothing is taken twice

### Short answer
I use one lock, a ring of array positions and two conditions: `notFull` for producers and `notEmpty` for consumers. Each method waits in a `while` loop, changes the state and signals the other side. Because both groups wait separately, `signal()` is enough and wakes exactly one useful thread.

### Explanation
**Why two conditions?** With `wait` and `notify` there is only one waiting room for each object. `notify()` could wake a producer although a consumer is needed. So `notifyAll()` would be necessary, and all threads would wake up for each element. With two conditions, the signal always reaches the right group.

**Why is `signal()` correct here?** All threads that wait on `notEmpty` wait for the same thing, and one new element is enough for exactly one of them.

`await()` works like `wait()`: it releases the lock, waits and takes the lock again. The `while` loop is needed for the same reasons. `lockInterruptibly()` makes it possible to stop a thread that is waiting for the lock.

The slot is set to `null` after `take`, so the garbage collector can free the element.

`ArrayBlockingQueue` in the JDK has the same structure: one lock and two conditions. Mention that you would use it in real code.

Each operation takes O(1) time, plus waiting. The memory is O(capacity).

### Solution
```java run
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class Main {
    static final class Buffer<T> {
        private final Object[] slots;
        private int head, size;                                // protected by lock
        private final ReentrantLock lock = new ReentrantLock();
        private final Condition notFull = lock.newCondition(), notEmpty = lock.newCondition();

        Buffer(int capacity) { slots = new Object[capacity]; }

        void put(T value) throws InterruptedException {
            lock.lockInterruptibly();
            try {
                while (size == slots.length) notFull.await();
                slots[(head + size) % slots.length] = value;
                size++;
                notEmpty.signal();
            } finally { lock.unlock(); }
        }

        @SuppressWarnings("unchecked")
        T take() throws InterruptedException {
            lock.lockInterruptibly();
            try {
                while (size == 0) notEmpty.await();
                T value = (T) slots[head];
                slots[head] = null;
                head = (head + 1) % slots.length;
                size--;
                notFull.signal();
                return value;
            } finally { lock.unlock(); }
        }
    }

    public static void main(String[] args) throws Exception {
        Buffer<Integer> buffer = new Buffer<>(2);
        Callable<Long> consumer = () -> {
            long sum = 0;
            for (int i = 0; i < 1_500; i++) sum += buffer.take();
            return sum;
        };
        try (var pool = Executors.newFixedThreadPool(5)) {
            Future<Long> first = pool.submit(consumer), second = pool.submit(consumer);
            for (int p = 0; p < 3; p++) {
                int start = p * 1_000;
                pool.submit(() -> { for (int i = 1; i <= 1_000; i++) buffer.put(start + i); return null; });
            }
            System.out.println(first.get() + second.get() + " expected " + 3_000L * 3_001 / 2);
        }
        buffer.put(7);
        buffer.put(8);
        System.out.println(buffer.take() + " " + buffer.take());
    }
}
```
```text
4501500 expected 4501500
7 8
```

### Remember
- One lock, two conditions.
- `while` around `await`, `unlock` in `finally`.
- Position of the next free slot: `(head + size) % capacity`.

### Common wrong answers
- "Use an if before await." After waking up, another consumer may already have taken the element.
- "Signal before changing the state." It works while the lock is held, but it is hard to read. Change first, then signal.

### Follow-ups
- **How would you add offer with a time limit?** Use `awaitNanos` in the loop. It returns the remaining time, so a wakeup without a reason does not extend the limit.
- **How do you stop the consumers?** Interrupt them, or put one special end element into the buffer for each consumer.
