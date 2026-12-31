---
title: Locks, atomics and deadlocks
day: 9
minutes: 60
summary: Explain what the Java memory model guarantees, choose between volatile, locks and atomic classes, and find and prevent deadlocks.
---
## In simple words

Two threads that change the same data can disturb each other. Imagine two people who update one paper list at the same time. Both read "5 items left", both cross it out and both write "4". Two items were sold, but the list shows only one sale.

There are three ways to prevent this:

1. **A lock.** Only the person with the key may touch the list. Everyone else waits.
2. **An atomic step.** The change is done in one move that nobody can interrupt: "if it still says 5, make it 4, otherwise tell me".
3. **No sharing.** Each person has a private list, and somebody adds them up at the end.

There is a second problem, which is less obvious. A thread may not **see** what another thread has written. Processors and compilers reorder work and keep values in registers. Java has rules that say when a change must be visible. `volatile`, locks and atomic classes follow these rules.

Locks bring their own danger. If Mia holds key A and waits for key B, while Tom holds key B and waits for key A, both wait forever. This is a **deadlock**.

## In detail

### Three properties

- **Atomicity:** a group of steps happens completely or not at all, as seen by other threads. `count++` is not atomic. It reads, adds and writes.
- **Visibility:** a write by one thread is seen by another.
- **Ordering:** other threads see the steps in a sensible order.

| Tool | Atomicity | Visibility and ordering |
|---|---|---|
| `volatile` | Only single reads and writes | Yes |
| Atomic classes | One operation on one variable | Yes |
| `synchronized` and `Lock` | The whole protected block | Yes |
| `final` fields | Not needed, they never change | Yes, after a correct constructor |

### synchronized

Each Java object can serve as a lock, called its **monitor**. `synchronized` on an instance method locks `this`. On a static method it locks the `Class` object. A block names the object itself. The lock is released at the end of the block, also when an exception is thrown.

A monitor is **reentrant**: the thread that holds it can enter again. Otherwise a synchronized method could not call another one of the same object.

### Lock classes

| Class | Special feature |
|---|---|
| `ReentrantLock` | `tryLock`, time limit, interruptible waiting, optional fairness, several conditions |
| `ReentrantReadWriteLock` | Many readers or one writer |
| `StampedLock` | Optimistic reading without a lock, not reentrant |

These classes need an explicit `unlock()` in a `finally` block.

### Atomic classes

`AtomicInteger`, `AtomicLong`, `AtomicBoolean` and `AtomicReference` change one variable without a lock. `LongAdder` is built for counters that many threads increase.

### Waiting for a condition

A thread sometimes needs more than the lock. It needs a state, for example "the queue is not empty". `wait()` releases the monitor and sleeps until another thread calls `notify()` or `notifyAll()`. For a `Lock`, the class `Condition` has `await()`, `signal()` and `signalAll()`.

## Internal working

### Happens-before

The Java memory model does not speak about caches. It defines a relation called **happens-before**. If action A happens-before action B, then B sees everything that A wrote.

The rules you need most:

- Inside one thread, each action happens-before the next one in the program.
- Releasing a lock happens-before the next acquisition of **the same** lock.
- Writing a `volatile` variable happens-before every later read of this variable.
- `thread.start()` happens-before everything in the new thread.
- Everything in a thread happens-before the return of `join()` on it.
- The relation is transitive.

```diagram flow A volatile flag publishes normal data
price = 80 -> ready = true (volatile) -> other thread reads ready == true -> it also sees price = 80
```

Without such a chain, two threads that access the same variable, at least one of them writing, have a **data race**. The reading thread may then see an old value for any length of time.

### Compare and set

Atomic classes use an instruction of the processor: **compare and set**, CAS. It writes a new value only if the current one is as expected, and it reports success or failure. An update is a loop:

```java
static int addAndGet(AtomicInteger stock, int delta) {
    while (true) {
        int old = stock.get();
        int next = old + delta;
        if (stock.compareAndSet(old, next)) return next;   // otherwise somebody was faster: try again
    }
}
```

No thread ever waits for a sleeping lock owner. Under heavy contention, however, many attempts fail and cost processor time. `LongAdder` answers this with several cells. Threads add to different cells, and `sum()` adds them up.

### How a Lock is built

`ReentrantLock` and most other classes in the package use `AbstractQueuedSynchronizer`. It has an `int` state, changed with CAS, and a queue of waiting threads. A thread that does not get the lock is added to the queue and **parked**, which means that it uses no processor time. Releasing the lock wakes the first one in the queue.

The JVM also avoids expensive steps for `synchronized`. If there is no contention, entering costs little more than a CAS on the header of the object. A real wait in the operating system is needed only if another thread holds the lock.

### Deadlock

```diagram flow A cycle of two threads and two locks
Mia's thread -[wants]-> lock B
lock B -[held by]-> Tom's thread
Tom's thread -[wants]-> lock A
lock A -[held by]-> Mia's thread
```

Four conditions are necessary: exclusive use, holding one lock while waiting for another, no way to take a lock away, and a circle of waiting threads. If you remove one of them, no deadlock is possible. In practice you usually remove the circle: **all threads take the locks in the same order**.

## Real-world examples

- **Bank transfer.** Two accounts change together. Both locks are needed, always in the order of the account numbers.
- **Stop flag.** A worker checks a `volatile boolean`. One thread writes, others read. No lock is needed.
- **Request counter.** Hundreds of threads increase a metric. `LongAdder` fits well.
- **Configuration.** An immutable object with all settings is kept in a `volatile` field or an `AtomicReference`. A reload replaces the whole object, so nobody sees half of a change.
- **Connection pool.** Threads wait on a condition until a connection is free.

## Code walkthrough

A warehouse protects its stock with a lock, counts requests with an atomic class and is stopped with a volatile flag.

```java run
import java.util.concurrent.atomic.LongAdder;
import java.util.concurrent.locks.ReentrantLock;

public class Main {
    static final class Warehouse {
        private final ReentrantLock lock = new ReentrantLock();
        private final LongAdder requests = new LongAdder();
        private volatile boolean open = true;
        private int stock;                                 // protected by lock
        private int sold;                                  // protected by lock

        Warehouse(int stock) { this.stock = stock; }

        boolean sell() {
            requests.increment();
            if (!open) return false;
            lock.lock();
            try {
                if (stock == 0) return false;
                stock--;
                sold++;
                return true;
            } finally {
                lock.unlock();
            }
        }

        void close() { open = false; }

        String report() {
            lock.lock();
            try {
                return "stock " + stock + ", sold " + sold + ", requests " + requests.sum();
            } finally {
                lock.unlock();
            }
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Warehouse w = new Warehouse(1_500);
        Runnable buyer = () -> { for (int i = 0; i < 1_000; i++) w.sell(); };
        Thread a = new Thread(buyer), b = new Thread(buyer);
        a.start();
        b.start();
        a.join();
        b.join();
        System.out.println(w.report());
        w.close();
        System.out.println(w.sell() + " " + w.report());
    }
}
```

```text
stock 0, sold 1500, requests 2000
false stock 0, sold 1500, requests 2001
```

1. The check `stock == 0` and the change `stock--` are inside **one** locked block. Otherwise two threads could both see the last item and both sell it.
2. `stock` and `sold` belong together, so the same lock protects both. Two atomic variables would allow a moment in which only one of them is changed.
3. `unlock()` stands in `finally`. It also runs for the early `return` and for exceptions.
4. `requests` needs no connection to the other fields. A `LongAdder` avoids a longer time in the lock.
5. `open` is only written and read as a whole, so `volatile` is enough. A sale that has already passed the check may still finish after `close()`. That is acceptable here.
6. `join()` makes sure that both buyers have finished, so the sum of the `LongAdder` is exact.

## Advantages and disadvantages

| Tool | Advantages | Disadvantages |
|---|---|---|
| `volatile` | Very simple, never blocks | No protection for read-modify-write |
| Atomic classes | No deadlock, fast for one variable | Not suitable for several variables that belong together |
| `synchronized` | Cannot forget to release, short code | No time limit, waiting cannot be interrupted |
| `ReentrantLock` | Time limit, interruption, fairness, conditions | Longer code, `unlock()` can be forgotten |
| `ReadWriteLock` | Readers do not block each other | More overhead, often slower for short blocks |
| No sharing | No errors of this kind at all | Needs a different design, sometimes copies |

## Comparison

| | `synchronized` | `ReentrantLock` |
|---|---|---|
| Release | Automatic | `unlock()` in `finally` |
| Try without waiting | No | `tryLock()` |
| Time limit | No | `tryLock(time, unit)` |
| Interrupt while waiting | No | `lockInterruptibly()` |
| Fair order | No | `new ReentrantLock(true)` |
| Wait conditions | One for each object | Several, with `newCondition()` |
| State of a waiting thread | `BLOCKED` | `WAITING` or `TIMED_WAITING` |
| Virtual threads | Pinned in Java 21 to 23, not since Java 24 | Never pinned by it |

| | Deadlock | Livelock | Starvation |
|---|---|---|---|
| Threads | Wait forever | Are active, but make no progress | One never gets its turn |
| Processor | Idle | Busy | Busy with other threads |
| Remedy | Same order of locks, `tryLock` | Random pause before a retry | Fair lock, shorter locked blocks |

## Common mistakes

- **Using `volatile` for a counter.** `count++` still loses updates.
- **Checking outside and changing inside the lock.** The state may change in between.
- **Locking different objects.** `synchronized (new Object())` protects nothing. The same is true for a field that gets a new object.
- **Locking only the writing side.** Readers need the same lock, or they may see old values.
- **Calling `wait()` in an `if`.** Threads can wake up without a reason, so it must be a loop.
- **Calling foreign code or a remote service while holding a lock.** This makes locks long and can close a deadlock circle.
- **Locking strings, boxed numbers or `this`.** Other code may lock the same object.

## Best practices

1. First try to avoid shared mutable state: immutable objects, local variables, messages through a queue.
2. Then use ready classes: `ConcurrentHashMap`, `BlockingQueue`, atomic classes.
3. Write your own locks last. Keep the locked block short, and do only memory operations in it.
4. Use a `private final Object lock = new Object()` or a `ReentrantLock` field.
5. Write down which lock protects which field. A comment such as "protected by lock" is enough.
6. If several locks are needed, define one global order.
7. Use `tryLock` with a limit where a circle cannot be excluded.
8. Prefer `notifyAll()` and `signalAll()`, unless every waiting thread waits for the same condition and one is enough.

## Production scenarios

### Requests hang, and the processor is idle

Take a thread dump with `jstack <pid>` or `jcmd <pid> Thread.print`. For platform threads, the JVM searches for circles and prints "Found one Java-level deadlock" with the names, the locks and the lines of code. A deadlock does not disappear by itself, so the process must be restarted. Take the dump first. Then repair the order of the locks.

### Response times rise with each additional processor

Many threads are `BLOCKED` on one monitor. More processors only bring more waiting threads. Look for slow work inside the block: logging, a database call, building a large text. Move it outside, or split one lock into several, for example one for each customer.

### The settings are half old and half new

A reload writes ten fields one after the other, while requests read them. Put all values into one immutable record and replace the reference in a single `volatile` write. Each request reads the reference once and works with a consistent set.

## Quick revision

- `count++` has three steps and is not atomic, also with `volatile`.
- Happens-before rules: unlock → lock, volatile write → read, `start`, `join`, transitivity.
- `synchronized` locks an object. Instance method: `this`. Static method: the class.
- `wait` and `notify` need the monitor, and `wait` belongs in a loop.
- `ReentrantLock`: time limit, interruption, fairness, several conditions. `unlock` in `finally`.
- Read lock to write lock is not possible in `ReentrantReadWriteLock` and blocks forever.
- `StampedLock` is not reentrant, and optimistic reads need `validate`.
- CAS is the base of atomic classes. `LongAdder` for hot counters.
- Double-checked locking needs `volatile`.
- Deadlock: four conditions. Prevent it with a fixed order. Find it with `jstack` or `jcmd`.
