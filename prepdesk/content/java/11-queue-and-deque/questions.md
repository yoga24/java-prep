## What is the difference between add and offer, remove and poll, element and peek in a Queue?
id: queue-method-pairs
level: basic
type: concept

### Short answer
Both methods of a pair do the same thing and differ only when it is not possible. `add`, `remove` and `element` throw an exception. `offer` returns `false`, and `poll` and `peek` return `null`. I use the second group when an empty or full queue is normal, and the first group when it would be a bug.

### Explanation
The pairs exist because "empty" has two meanings in programs. In a loop that works until nothing is left, an empty queue is the normal end, so `poll` with a `null` check reads well. In an algorithm where the queue can never be empty at that point, `remove` is better: it fails at the place of the bug, not later with a `NullPointerException`.

For inserting, the difference is only visible with a **bounded** queue. `ArrayDeque`, `LinkedList` and `PriorityQueue` have no limit, so `offer` always returns `true` there, and `add` never throws because of the size.

Two more details show experience. First, `remove(Object)` is a different method: it searches for an equal element and returns a `boolean`. Second, ignoring the result of `offer` on a bounded queue is a typical way to lose data without any error message.

### Example
```java run
import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;

public class Main {
    public static void main(String[] args) {
        Queue<String> orders = new ArrayBlockingQueue<>(1);
        System.out.println(orders.poll() + " " + orders.peek());
        System.out.println(orders.offer("A-1") + " " + orders.offer("A-2"));
        try {
            orders.add("A-3");
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
null null
true false
Queue full
```

### Remember
- Exception: `add`, `remove`, `element`.
- Special value: `offer`, `poll`, `peek`.
- `peek` and `element` do not remove anything.

### Common wrong answers
- "offer is for blocking queues only." It belongs to `Queue` and exists in every implementation.
- "poll waits until an element arrives." Only `take` and `poll` with a time do that, and only in a `BlockingQueue`.

### Follow-ups
- **Which exception does remove throw on an empty queue?** `NoSuchElementException`, an unchecked exception.
- **What are the matching methods in Deque?** The same pairs for both ends, for example `removeFirst` and `pollFirst`, or `addLast` and `offerLast`.

## What is a Deque, and how can it be both a queue and a stack?
id: deque-two-roles
level: basic
type: concept

### Short answer
A `Deque` is a queue with two open ends. If you add at the end and remove at the front, it is a FIFO queue. If you add and remove at the front, it is a LIFO stack. The interface offers `push` and `pop` for the stack role, and both work at the first position.

### Explanation
`Deque` extends `Queue`, so all queue methods have a fixed meaning: `offer` is `offerLast`, `poll` is `pollFirst`, `peek` is `peekFirst`. The stack methods are also only other names: `push` is `addFirst` and `pop` is `removeFirst`.

This leads to a common surprise. `add` and `push` insert at **opposite** ends. Code that mixes both names on one deque is hard to follow. Choose one role for a variable, and use only the method names of that role.

Some tasks really need both ends. An undo history adds and removes at one end, and drops the oldest entry at the other when it gets too long. A sliding window removes old elements at the front and weak candidates at the back.

Since Java 21, `Deque` also extends `SequencedCollection`. The method `reversed()` returns a view in the opposite order without copying.

### Example
```java run
import java.util.ArrayDeque;
import java.util.Deque;

public class Main {
    public static void main(String[] args) {
        Deque<String> queue = new ArrayDeque<>();
        queue.offer("first");
        queue.offer("second");
        System.out.println(queue.poll());

        Deque<String> stack = new ArrayDeque<>();
        stack.push("first");
        stack.push("second");
        System.out.println(stack.pop());

        stack.push("third");
        stack.add("at the end");
        System.out.println(stack + " " + stack.reversed());
    }
}
```
```text
first
second
[third, first, at the end] [at the end, first, third]
```

### Remember
- `push` = `addFirst`, `pop` = `removeFirst`.
- `add` and `offer` insert at the last position.
- One role for each variable.

### Common wrong answers
- "push adds at the end, like in an ArrayList." It adds at the first position of the deque.
- "A Deque gives access by index." It has no `get(int)`. Only the two ends are directly available.

### Follow-ups
- **What does pop do on an empty deque?** It throws `NoSuchElementException`. Use `pollFirst` to get `null` instead.
- **Is a Deque a List?** No. `LinkedList` implements both interfaces, `ArrayDeque` only `Deque`.

## Why should you use ArrayDeque instead of the class Stack?
id: arraydeque-vs-stack
level: basic
type: concept

### Short answer
`Stack` is an old class that extends `Vector`. Every method is synchronized, which costs time and rarely helps. It also inherits methods such as `add(index, e)`, which break the idea of a stack. `ArrayDeque` has a clean interface, no locks, and iterates from top to bottom.

### Explanation
There are three separate problems with `Stack`:

1. **Design.** Because it extends `Vector`, every stack is also a list. Callers can insert or remove in the middle. This is a well-known example of inheritance where composition would have been right.
2. **Synchronization.** Each single call takes a lock. A sequence such as `if (!stack.isEmpty()) stack.pop()` is still not safe between threads, so the locks do not give what people expect.
3. **Order.** A for-each loop over a `Stack` starts at the bottom, because it is a list. A deque used as a stack starts at the top.

The documentation of `Stack` itself recommends `Deque`. The changed iteration order is the one thing to check when you replace `Stack` in old code. So is `null`: a `Stack` accepts it, an `ArrayDeque` does not.

If several threads share a stack, use `ConcurrentLinkedDeque` or `LinkedBlockingDeque`.

### Example
```java
// Old
Stack<String> pages = new Stack<>();
pages.push("home");
pages.add(0, "not a stack operation");   // compiles

// New
Deque<String> history = new ArrayDeque<>();
history.push("home");
String current = history.peek();
```

### Remember
- `Stack` extends `Vector` and is synchronized.
- The iteration order is opposite in the two classes.
- `Deque` is the interface, `ArrayDeque` the usual implementation.

### Common wrong answers
- "Stack is deprecated." It has no such mark. The documentation only recommends `Deque`.
- "Stack is needed for several threads." Its single calls are safe, but combined calls are not.

### Follow-ups
- **Where does the JVM use a stack?** Each thread has its own call stack with one frame for each running method. It has nothing to do with this class.
- **Which problems call for a stack?** Matching brackets, undo, evaluating expressions, and depth-first search without recursion.

## How does ArrayDeque work internally?
id: arraydeque-circular-buffer
level: intermediate
type: concept

### Short answer
It is a circular buffer: one array and two positions, `head` and `tail`. Adding and removing only write one cell and move one position, which continues at the other end of the array when it passes the border. So both ends work in constant time. When the array is full, a larger one is created and the elements are copied.

### Explanation
`head` points to the first element. `tail` points to the free cell after the last one. For a plain array, removing the first element would mean moving all others. The ring avoids this, because the front itself moves.

One cell always stays free. Otherwise `head == tail` could mean "empty" or "full". The array therefore grows as soon as the positions meet after an insert.

Growing copies the array. If the elements wrap around the border, one part must also be moved so that the ring stays closed. A single insert can cost O(n), but spread over many inserts each one costs O(1).

Versions differ. In Java 8, the length was always a power of two, so that the next index could be calculated with `& (length - 1)`. The current code has a default length of 17, allows any length, and compares the index with the end of the array. Growth is about double below 64 cells and 50% above.

The array never shrinks. After a peak of a million elements, the deque keeps the large array until the deque itself is collected.

### Example
```java run
public class Main {
    static final String[] ring = new String[4];
    static int head = 0, tail = 0;

    static void addLast(String s) {
        ring[tail] = s;
        tail = (tail + 1) % ring.length;
        if (tail == head) throw new IllegalStateException("a real deque would grow now");
    }
    static String pollFirst() {
        String s = ring[head];
        ring[head] = null;
        if (s != null) head = (head + 1) % ring.length;
        return s;
    }
    public static void main(String[] args) {
        addLast("A"); addLast("B"); addLast("C");
        System.out.println(pollFirst() + pollFirst());
        addLast("D"); addLast("E");
        System.out.println(java.util.Arrays.toString(ring) + " head=" + head + " tail=" + tail);
        System.out.println(pollFirst() + pollFirst() + pollFirst() + " " + pollFirst());
    }
}
```
```text
AB
[E, null, C, D] head=2 tail=1
CDE null
```

### Remember
- Two positions move, the elements do not.
- One free cell separates "empty" from "full".
- Removed cells are set to `null`, so the objects can be collected.

### Common wrong answers
- "Removing the first element shifts the array, as in ArrayList." Only `head` moves.
- "ArrayDeque has O(1) for everything." `contains` and `remove(Object)` search the whole array.

### Follow-ups
- **How do you avoid growing?** Pass the expected number of elements to the constructor: `new ArrayDeque<>(10_000)`.
- **Is it safe for threads?** No. Two threads can write to the same cell or damage the positions. Use a concurrent queue.

## Is ArrayDeque or LinkedList the better queue?
id: arraydeque-vs-linkedlist
level: intermediate
type: concept

### Short answer
`ArrayDeque`, in almost every case. Both have constant time at the ends, but `LinkedList` creates a node object for every element. That costs memory, creates work for the garbage collector, and spreads the data over the heap. `LinkedList` only wins if you need `null` elements or removal through an iterator in the middle.

### Explanation
The complexity table looks the same, so the difference is in the constants:

- **Memory.** A `LinkedList` node has a header and three references: the element, the next node and the previous node. An `ArrayDeque` needs one reference for each element plus the free cells.
- **Cache.** The references of an `ArrayDeque` lie next to each other. The processor loads several with one memory access. List nodes can be anywhere.
- **Allocation.** After its growth phase, an `ArrayDeque` works without creating any object.

`LinkedList` has one advantage in latency: no insert ever copies a large array. For very large queues with strict latency limits, this may matter. Setting the size of the `ArrayDeque` in advance solves it too.

Removing in the middle while iterating is O(1) for `LinkedList`, and O(n) for `ArrayDeque`, which must close the gap. But reaching the middle costs O(n) in both. If you do this often, a `LinkedHashMap` or `LinkedHashSet` is normally the better structure.

### Example
```java
Queue<String> jobs = new ArrayDeque<>();
jobs.offer("invoice-17");

Queue<String> withNull = new LinkedList<>();
withNull.offer(null);              // allowed, but poll() is now ambiguous
boolean looksEmpty = withNull.peek() == null;   // true, although size() is 1
```

### Remember
- Same complexity, very different constants.
- `ArrayDeque` allocates nothing for each element.
- Declare the type as `Queue` or `Deque`, so that the class can be changed.

### Common wrong answers
- "LinkedList is faster because inserting never moves elements." `ArrayDeque` does not move elements at its ends either.
- "LinkedList is right for a queue because a queue is a linked structure." A queue is defined by its behavior, not by its storage.

### Follow-ups
- **When would you choose ArrayList as a queue?** Never for FIFO. `remove(0)` moves all other elements, so emptying the list costs O(n²).
- **What is the cost of iterating?** O(n) for both, but the array is normally faster because of the processor cache.

## Why do most queues refuse null elements?
id: queue-null-ban
level: intermediate
type: tricky

### Short answer
Because `poll` and `peek` return `null` to say "the queue is empty". If `null` could also be an element, the caller could not tell the two cases apart. In a concurrent queue you could not even check afterwards, because the state may have changed. `LinkedList` is the exception, because it is also a general list.

### Explanation
In one thread, you could call `isEmpty()` before `poll()`. With several threads, the answer of `isEmpty()` may be out of date before the next line runs. So `null` must have exactly one meaning.

There is a second, internal reason. `ArrayDeque` uses a `null` cell as the sign for "no element here". `ConcurrentLinkedQueue` marks a node as removed by setting its item to `null`. An element `null` would break both.

If a missing value is a valid message, say so with a type. Use a sealed interface with a `NoResult` record, or `Optional`. A special constant works too, as with a poison pill.

### Example
```java run
import java.util.ArrayDeque;
import java.util.LinkedList;
import java.util.Queue;

public class Main {
    public static void main(String[] args) {
        Queue<String> list = new LinkedList<>();
        list.offer(null);
        System.out.println(list.size() + " " + list.poll() + " " + list.poll());
        try {
            new ArrayDeque<String>().offer(null);
        } catch (NullPointerException e) {
            System.out.println("ArrayDeque refuses null");
        }
    }
}
```
```text
1 null null
ArrayDeque refuses null
```

### Remember
- `null` from `poll` means "empty".
- `ArrayDeque`, `PriorityQueue` and all queues in `java.util.concurrent` throw `NullPointerException`.
- `offer(null)` throws as well. It does not return `false`.

### Common wrong answers
- "offer(null) returns false." `false` means "no space". A `null` argument is a programming error and causes an exception.
- "PriorityQueue accepts null if the comparator can handle it." It checks for `null` before it calls the comparator.

### Follow-ups
- **Does ArrayDeque.contains(null) throw?** No. It returns `false`, because no element can be `null`.
- **Does the interface forbid null?** The documentation of `Queue` says that `null` should not be inserted, even where an implementation allows it. `BlockingQueue` forbids it.

## Which BlockingQueue implementations exist, and how do you choose one?
id: blockingqueue-family
level: intermediate
type: concept

### Short answer
`ArrayBlockingQueue` has a fixed limit and is my default for work queues. `LinkedBlockingQueue` has an optional limit and separate locks for both ends. `SynchronousQueue` passes elements directly from thread to thread. `PriorityBlockingQueue` sorts by priority, and `DelayQueue` releases elements only after a time. The last two have no limit.

### Explanation
I ask three questions:

1. **What order?** For FIFO, take one of the first two. For priorities, `PriorityBlockingQueue`. For "not before 10:15", `DelayQueue`.
2. **What limit?** If memory must be protected, the queue must be bounded. `PriorityBlockingQueue`, `DelayQueue` and `LinkedTransferQueue` can never be full, so `put` never waits.
3. **How much traffic?** Under heavy traffic, one lock can become the bottleneck. `LinkedBlockingQueue` lets one producer and one consumer work in parallel, but it creates a node for each element. Measure before you choose for speed.

`LinkedBlockingDeque` offers both ends with one lock. It fits work stealing or "put it back at the front".

`LinkedTransferQueue` has the method `transfer`, which waits until a consumer has received the element. A normal `put` returns at once.

All of them give the same visibility guarantee: what a thread did before inserting an element happens-before the actions of the thread that takes it out.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<Integer> bounded = new ArrayBlockingQueue<>(2);
        BlockingQueue<Integer> linked = new LinkedBlockingQueue<>();
        BlockingQueue<Integer> direct = new SynchronousQueue<>();
        System.out.println(bounded.remainingCapacity());
        System.out.println(linked.remainingCapacity() == Integer.MAX_VALUE);
        System.out.println(direct.offer(1) + " " + direct.size());

        linked.addAll(List.of(10, 20, 30));
        List<Integer> batch = new ArrayList<>();
        System.out.println(linked.drainTo(batch, 2) + " " + batch + " " + linked);
    }
}
```
```text
2
true
false 0
2 [10, 20] [30]
```

### Remember
- Limit first, then order, then speed.
- `LinkedBlockingQueue` without an argument is practically unlimited.
- `drainTo` takes many elements at once, which is good for batches.

### Common wrong answers
- "LinkedBlockingQueue is always unbounded." It has a constructor with a capacity.
- "PriorityBlockingQueue blocks producers when it is full." It grows until the memory ends. Only consumers wait.

### Follow-ups
- **What does the fair parameter of ArrayBlockingQueue do?** Waiting threads get access in the order of arrival. This prevents starvation but lowers the throughput.
- **What does drainTo do on an empty queue?** It returns 0 at once. Combine it with one `take` or a timed `poll` to wait for the first element.

## What is the difference between put, offer and add on a BlockingQueue?
id: blocking-insert-forms
level: intermediate
type: concept

### Short answer
They react differently when the queue is full. `put` waits until there is space. `offer` returns `false` at once, or after a waiting time if you give one. `add` throws an `IllegalStateException`. In request code I prefer `offer` with a time limit, because nothing should wait for ever.

### Explanation
The choice decides how the system behaves under overload:

- **`put`** passes the pressure back to the caller. This is right for a batch job that reads a file: it simply reads more slowly.
- **`offer` without a time** fits data that may be dropped, such as debug events. Count the rejected elements.
- **`offer` with a time** fits request threads. After, say, 100 milliseconds, the service answers "try again later", which is status 503 or 429 in HTTP.
- **`add`** fits only if a full queue can never happen by design.

The reading side has the same choice with `take`, `poll`, `poll` with a time, and `remove`. A consumer that must also do regular work, for example send an incomplete batch every second, uses `poll` with a time.

`put`, `take` and the timed forms throw `InterruptedException`. That is how `ExecutorService.shutdownNow()` can wake up waiting workers. If you catch it, either end the work or call `Thread.currentThread().interrupt()`.

### Example
```java run
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<String> payments = new ArrayBlockingQueue<>(1);
        payments.put("P-1");
        System.out.println(payments.offer("P-2"));
        System.out.println(payments.offer("P-2", 50, TimeUnit.MILLISECONDS));

        Thread consumer = Thread.ofVirtual().start(() -> payments.poll());
        payments.put("P-2");           // waits until the consumer has made space
        consumer.join();
        System.out.println(payments);
    }
}
```
```text
false
false
[P-2]
```

### Remember
- `put` waits, `offer` answers, `add` throws.
- Always handle the `false` of `offer`.
- Never swallow `InterruptedException`.

### Common wrong answers
- "put returns false if the queue is full." `put` returns nothing and waits.
- "offer with a timeout throws a TimeoutException." It returns `false`. The timed `poll` returns `null`.

### Follow-ups
- **Can put wait on an unbounded queue?** No. There is always space, so it returns at once and gives no protection.
- **Is waiting in put a problem with virtual threads?** No. A waiting virtual thread releases its carrier thread, so waiting is cheap.

## How do ArrayBlockingQueue and LinkedBlockingQueue differ in their locking?
id: array-vs-linked-blocking-locks
level: advanced
type: concept

### Short answer
`ArrayBlockingQueue` has one lock for both ends, so producers and consumers exclude each other. `LinkedBlockingQueue` has a put lock and a take lock, plus an atomic counter for the size. One producer and one consumer can work at the same time. The price is a new node for every element.

### Explanation
In the array version, `put` and `take` both change the field `count`. One lock protects everything, and the critical section is very short. The class allocates nothing after construction, which makes its timing regular.

In the linked version, the two ends are separated by a dummy node at the head, so both ends never change the same node reference in a conflicting way. The size is an `AtomicInteger`, because both sides change it under different locks.

An interesting detail is *cascading notification*. A producer that finds space left after its insert wakes the next waiting producer. So a consumer does not need to take the put lock for each element. It signals waiting producers only when the queue was full before.

Which is faster? It depends on the number of threads, the element size, and how often the queue is empty or full. Often consumers are faster than producers, the queue is nearly always empty, and the second lock helps little. Measure with JMH and with realistic work for each element. If the work takes a millisecond, the queue does not matter at all.

Only `ArrayBlockingQueue` offers a fair mode.

### Example
```java
// The idea of LinkedBlockingQueue.put, reduced to the important steps
class TwoLockQueue<E> {
    static class Node<E> { E item; Node<E> next; Node(E item) { this.item = item; } }
    final int capacity = 100;
    final AtomicInteger count = new AtomicInteger();
    final ReentrantLock putLock = new ReentrantLock();
    final Condition notFull = putLock.newCondition();
    Node<E> last = new Node<>(null);

    void put(E e) throws InterruptedException {
        int before;
        putLock.lockInterruptibly();
        try {
            while (count.get() == capacity) notFull.await();
            last = last.next = new Node<>(e);
            before = count.getAndIncrement();
            if (before + 1 < capacity) notFull.signal();   // wake the next producer
        } finally {
            putLock.unlock();
        }
        // if before == 0, one waiting consumer is signaled under the take lock
    }
}
```

### Remember
- One lock against two locks.
- The atomic counter connects both ends.
- No allocation in the array version, one node for each element in the linked version.

### Common wrong answers
- "ArrayBlockingQueue could easily use two locks as well." Its authors chose one lock. Two locks would need an atomic counter and make iterators much more complex.
- "LinkedBlockingQueue is lock-free." It has two locks. `ConcurrentLinkedQueue` is the one without locks.

### Follow-ups
- **Why is await inside a while loop?** After waking up, another thread may already have used the space. A thread may also wake up without a signal. The condition must be checked again.
- **What is the default capacity of LinkedBlockingQueue?** `Integer.MAX_VALUE`, which is 2,147,483,647.

## How does ConcurrentLinkedQueue work, and when do you prefer it to a BlockingQueue?
id: concurrentlinkedqueue
level: advanced
type: concept

### Short answer
It is an unbounded linked list that uses compare-and-set instead of locks. A thread that loses a race tries again, and no thread can block the others. I use it when consumers never need to wait, for example to collect events that a timer picks up. For producer and consumer threads, a blocking queue is the better choice.

### Explanation
To insert, a thread finds the last node and sets its `next` reference from `null` to the new node with one atomic compare-and-set. If another thread was faster, the step fails, and the thread looks for the new last node. To remove, a thread sets the `item` of the first live node to `null` in the same way. The winner owns the element.

The algorithm is based on the work of Michael and Scott. The Java version updates `head` and `tail` only now and then, not on each operation, which saves expensive atomic writes.

The consequences for users:

- **No waiting.** A consumer that finds nothing must do something else. A loop around `poll` burns processor time.
- **No limit.** A slow consumer leads to an `OutOfMemoryError`.
- **`size()` is O(n)** and only a snapshot. `isEmpty()` is cheap.
- **Iterators are weakly consistent.** They never throw `ConcurrentModificationException` and may or may not show later changes.
- **Bulk operations such as `addAll` are not atomic** as a whole.

### Example
```java run
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) {
        Queue<Integer> events = new ConcurrentLinkedQueue<>();
        try (var pool = Executors.newFixedThreadPool(4)) {
            for (int t = 0; t < 4; t++) {
                pool.submit(() -> { for (int i = 0; i < 1_000; i++) events.add(i); });
            }
        }
        long sum = 0;
        int n = 0;
        for (Integer e; (e = events.poll()) != null; n++) sum += e;
        System.out.println(n + " " + sum);
    }
}
```
```text
4000 1998000
```

### Remember
- Compare-and-set and retry, no locks.
- No waiting and no limit.
- Use `isEmpty()`, not `size() == 0`.

### Common wrong answers
- "Lock-free means that it is always faster." Under very heavy competition, many retries also cost time. A blocking queue with batches can be faster.
- "It can replace a BlockingQueue in a thread pool." `ThreadPoolExecutor` needs `take` and so requires a `BlockingQueue`.

### Follow-ups
- **What does lock-free guarantee?** At any time, at least one thread makes progress. A single thread may still have to retry several times.
- **Is there a version with two ends?** Yes, `ConcurrentLinkedDeque`. It costs more, so use it only if you need both ends.

## What is a SynchronousQueue good for if it cannot store anything?
id: synchronousqueue-handoff
level: advanced
type: tricky

### Short answer
It is a meeting point. Each `put` waits until another thread calls `take`, and the element goes directly from one to the other. This is useful when work should never wait in a queue: either a thread is free now, or we react. `Executors.newCachedThreadPool()` uses it for exactly this reason.

### Explanation
A `ThreadPoolExecutor` first tries `queue.offer(task)`. On a `SynchronousQueue`, `offer` succeeds only if a worker is already waiting in `take` or a timed `poll`. If not, `offer` returns `false`, and the pool starts a new thread. When the maximum number of threads is reached, the task is rejected. So there is no hidden waiting line, and overload is visible at once.

With the maximum of `newCachedThreadPool`, which is `Integer.MAX_VALUE`, this can create a huge number of threads. In production, combine a `SynchronousQueue` with a sensible maximum and a rejection policy such as `CallerRunsPolicy`.

The queue always looks empty: `size()` is 0, `peek()` is `null`, and iterating shows nothing, even if ten producers are waiting in `put`.

`LinkedTransferQueue` combines both ideas. `put` stores and returns at once, while `transfer` waits until a consumer has the element.

### Example
```java run
import java.util.concurrent.SynchronousQueue;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        SynchronousQueue<String> desk = new SynchronousQueue<>();
        System.out.println("nobody waits: " + desk.offer("parcel 1"));
        Thread driver = new Thread(() -> {
            try {
                System.out.println("driver got " + desk.take());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        driver.start();
        desk.put("parcel 2");
        driver.join();
        System.out.println("size " + desk.size());
    }
}
```
```text
nobody waits: false
driver got parcel 2
size 0
```

### Remember
- Capacity 0, not 1.
- `offer` succeeds only if a consumer is waiting at that moment.
- It shows overload immediately instead of hiding it in a queue.

### Common wrong answers
- "It is the same as an ArrayBlockingQueue of size 1." There, `put` returns before anyone has taken the element.
- "It is a synchronized version of a normal queue." The name means that two threads meet, not that methods use `synchronized`.

### Follow-ups
- **Does the order of waiting threads matter?** By default no order is promised. With `new SynchronousQueue<>(true)` waiting threads are served in FIFO order.
- **What happens to a task that is offered and refused?** The caller still has it and must decide: run it, retry it, or report an error.

## What is back pressure, and how does a bounded queue create it?
id: back-pressure
level: advanced
type: concept

### Short answer
Back pressure means that a slow consumer can slow down its producer. With a bounded blocking queue it comes for free: when the queue is full, `put` waits. Without it, the difference in speed collects in memory until the process fails. At the edge of the system, the last step must be to reject work, because users cannot be slowed down.

### Explanation
Suppose 500 requests a second arrive and the consumer can handle 400. Each second, 100 elements more wait. No queue size solves this. A large queue only means that every element waits longer, until the callers have given up. Then the system works at full speed on results that nobody needs.

The relation between waiting time and length is Little's law: average number in the system = arrival rate × average time in the system. Read it backwards to choose a limit. If an element may wait one second and 400 are handled each second, the queue should hold about 400.

When the limit is reached, there are four honest answers:

1. **Wait.** Good if the producer can wait, for example when it reads a file.
2. **Reject.** Good for request threads: answer early with "try later".
3. **Drop.** The newest or the oldest element, for data such as metrics or positions, where a newer value replaces an older one.
4. **Let the caller do it.** `CallerRunsPolicy` runs the task in the submitting thread, which slows down submission.

The pressure must continue through every stage. One unbounded queue in the middle of a chain breaks it. The same idea appears in TCP with its receive window and in `java.util.concurrent.Flow`, where a subscriber asks for `n` elements.

### Example
```java run
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<Integer> queue = new ArrayBlockingQueue<>(3);
        int accepted = 0, rejected = 0;
        for (int second = 1; second <= 4; second++) {
            for (int i = 0; i < 5; i++) {
                if (queue.offer(i)) accepted++; else rejected++;
            }
            queue.poll();
            queue.poll();
            System.out.println("second " + second + ": accepted=" + accepted
                    + " rejected=" + rejected + " waiting=" + queue.size());
        }
    }
}
```
```text
second 1: accepted=3 rejected=2 waiting=1
second 2: accepted=5 rejected=5 waiting=1
second 3: accepted=7 rejected=8 waiting=1
second 4: accepted=9 rejected=11 waiting=1
```

After the first second, exactly two orders are accepted each second. That is the speed of the consumer.

### Remember
- A queue handles peaks, not a lasting overload.
- Limit = allowed waiting time × speed of the consumer.
- Every stage needs a limit, not only the first.

### Common wrong answers
- "A larger queue increases the throughput." It smooths peaks. Under lasting overload it only increases the waiting time.
- "Rejecting requests is a failure." A quick and clear rejection protects all other requests.

### Follow-ups
- **How do virtual threads change this?** They remove the pool size as a natural limit. You need an explicit one, for example a `Semaphore` before the database call.
- **What should you measure?** The queue length, the age of the oldest element, and the number of rejected elements.

## What does this program print? Empty queue methods
id: output-empty-queue
level: basic
type: output

```java
import java.util.ArrayDeque;
import java.util.NoSuchElementException;
import java.util.Queue;

public class Main {
    public static void main(String[] args) {
        Queue<Integer> q = new ArrayDeque<>();
        q.offer(7);
        System.out.println(q.peek() + " " + q.size());
        System.out.println(q.poll() + " " + q.poll());
        try {
            q.remove();
        } catch (NoSuchElementException e) {
            System.out.println("empty");
        }
        int first = q.peek() == null ? 0 : q.peek();
        System.out.println(first);
    }
}
```

### Short answer
It prints `7 1`, then `7 null`, then `empty`, then `0`. `peek` does not remove the element. The second `poll` finds nothing and returns `null`, and `remove` throws an exception in the same situation.

### Explanation
The last lines contain a trap that the program avoids. Writing `int first = q.poll();` compiles, but on an empty queue it throws a `NullPointerException`, because `null` cannot be unboxed. The exception appears in a line where no object seems to be used, which makes it confusing.

A clean loop reads each element once:

`Integer job; while ((job = q.poll()) != null) { ... }`

This works only because the queue cannot contain `null`. It is also the right pattern for concurrent queues, since checking and taking are one step.

### Example
```java run
import java.util.ArrayDeque;
import java.util.NoSuchElementException;
import java.util.Queue;

public class Main {
    public static void main(String[] args) {
        Queue<Integer> q = new ArrayDeque<>();
        q.offer(7);
        System.out.println(q.peek() + " " + q.size());
        System.out.println(q.poll() + " " + q.poll());
        try {
            q.remove();
        } catch (NoSuchElementException e) {
            System.out.println("empty");
        }
        int first = q.peek() == null ? 0 : q.peek();
        System.out.println(first);
    }
}
```
```text
7 1
7 null
empty
0
```

### Remember
- `peek` reads, `poll` reads and removes.
- `poll` returns `null` on an empty queue, `remove` throws.
- Do not assign `poll()` directly to an `int`.

### Common wrong answers
- "The second poll throws an exception." That is `remove()`.
- "size() is 0 after peek." `peek` leaves the queue unchanged.

### Follow-ups
- **What does element() do here at the end?** It throws `NoSuchElementException`, like `remove()`.
- **Would the output change with a LinkedList?** No. Both follow the contract of `Queue`.

## What does this program print? Iterating over Stack and ArrayDeque
id: output-stack-order
level: intermediate
type: output

```java
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Stack;

public class Main {
    public static void main(String[] args) {
        Stack<Integer> stack = new Stack<>();
        Deque<Integer> deque = new ArrayDeque<>();
        for (int i = 1; i <= 3; i++) {
            stack.push(i);
            deque.push(i);
        }
        System.out.println(stack + " " + deque);
        System.out.println(stack.pop() + " " + deque.pop());
        List<Integer> a = new ArrayList<>(stack);
        List<Integer> b = new ArrayList<>(deque);
        System.out.println(a.equals(b) + " " + stack.get(0) + " " + deque.peekLast());
    }
}
```

### Short answer
It prints `[1, 2, 3] [3, 2, 1]`, then `3 3`, then `false 1 1`. Both classes pop the same element, but they iterate in opposite directions.

### Explanation
`Stack` is a `Vector`. `push` appends at the end, and iteration runs from index 0, the bottom. For `ArrayDeque`, `push` inserts at the front, and iteration starts at the front, the top.

As long as code uses only `push`, `pop` and `peek`, both behave the same. The difference appears in `toString`, for-each loops, streams, and copies such as `new ArrayList<>(stack)`. When you replace `Stack` in old code, look for these places. A typical victim is code that builds a path or breadcrumb from the stack by iterating over it.

To get the bottom-to-top order from a deque, use `descendingIterator()`, or `reversed()` since Java 21.

### Example
```java run
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Stack;

public class Main {
    public static void main(String[] args) {
        Stack<Integer> stack = new Stack<>();
        Deque<Integer> deque = new ArrayDeque<>();
        for (int i = 1; i <= 3; i++) {
            stack.push(i);
            deque.push(i);
        }
        System.out.println(stack + " " + deque);
        System.out.println(stack.pop() + " " + deque.pop());
        List<Integer> a = new ArrayList<>(stack);
        List<Integer> b = new ArrayList<>(deque);
        System.out.println(a.equals(b) + " " + stack.get(0) + " " + deque.peekLast());
    }
}
```
```text
[1, 2, 3] [3, 2, 1]
3 3
false 1 1
```

### Remember
- `Stack` iterates from bottom to top.
- A deque with `push` iterates from top to bottom.
- `pop` gives the same result in both.

### Common wrong answers
- "Both print [3, 2, 1], because a stack is LIFO." LIFO describes removing. Iteration of `Stack` comes from `Vector`.
- "The lists are equal, because they contain the same elements." List equality includes the order.

### Follow-ups
- **What does stack.search(3) return?** The distance from the top, starting with 1, or -1 if the object is missing. `Deque` has no such method.
- **Does ArrayDeque define equals by content?** No. It inherits identity from `Object`, so two deques with the same elements are not equal.

## What does this program print? remove with an int on a LinkedList and a Deque
id: output-remove-int
level: intermediate
type: output

```java
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        LinkedList<Integer> list = new LinkedList<>(List.of(5, 1, 9));
        Deque<Integer> sameClass = new LinkedList<>(List.of(5, 1, 9));
        Deque<Integer> array = new ArrayDeque<>(List.of(5, 1, 9));
        list.remove(0);
        System.out.println(sameClass.remove(0) + " " + array.remove(1));
        System.out.println(list + " " + sameClass + " " + array);
    }
}
```

### Short answer
It prints `false true`, then `[1, 9] [5, 1, 9] [5, 9]`. On the variable of type `LinkedList`, `remove(0)` removes by index. On a `Deque`, there is only `remove(Object)`, so the number is boxed and searched as an element.

### Explanation
The compiler chooses the method by the declared type of the variable, not by the class of the object. `LinkedList` inherits `remove(int index)` from `List`. An `int` argument matches it exactly, so it wins against `remove(Object)`.

`Deque` does not have a method with an index. For `sameClass.remove(0)`, the compiler boxes `0` to an `Integer` and calls `remove(Object)`. There is no element 0, so the result is `false`. `array.remove(1)` finds the element 1 and removes it.

So changing the declared type from `LinkedList` to `Deque` can change the meaning of a line that still compiles. In a refactoring, write `removeFirst()` or `removeFirstOccurrence(x)`, which say exactly what is meant.

### Example
```java run
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        LinkedList<Integer> list = new LinkedList<>(List.of(5, 1, 9));
        Deque<Integer> sameClass = new LinkedList<>(List.of(5, 1, 9));
        Deque<Integer> array = new ArrayDeque<>(List.of(5, 1, 9));
        list.remove(0);
        System.out.println(sameClass.remove(0) + " " + array.remove(1));
        System.out.println(list + " " + sameClass + " " + array);
    }
}
```
```text
false true
[1, 9] [5, 1, 9] [5, 9]
```

### Remember
- `List.remove(int)` works by index, `Collection.remove(Object)` by equality.
- The declared type decides which overload is called.
- With `Integer` elements, prefer methods with a clear name.

### Common wrong answers
- "Both LinkedList objects behave the same, because the class is the same." Overloads are chosen at compile time from the declared type.
- "Deque.remove(1) does not compile." Boxing makes it fit `remove(Object)`.

### Follow-ups
- **How do you remove the element 1 from a List of Integer?** `list.remove(Integer.valueOf(1))`.
- **How expensive is remove(Object) on an ArrayDeque?** O(n). It searches, and then it moves elements to close the gap.

## An executor queue grows during a slow database, and the service dies. What do you change?
id: scenario-unbounded-queue
level: advanced
type: scenario

A service writes audit records through `Executors.newFixedThreadPool(8)`. Each night the database is slow for twenty minutes. Memory rises, garbage collection takes more and more time, and the service fails with `OutOfMemoryError`. After the restart, thousands of audit records are missing.

### Short answer
The pool has an unbounded queue, so the slow database turns into a memory problem. I would limit the queue, set time limits for the database, and write in batches. Because audit records must not be lost, a queue in memory is the wrong place for them. I would store them in the same transaction as the business data, or send them to a durable broker.

### Explanation
I separate the immediate repair from the design error.

**Confirm it.** A class histogram shows many `LinkedBlockingQueue$Node` and `FutureTask` objects. Thread dumps show all eight workers waiting for the database.

**Stop the crash.**

1. Create the pool with `new ThreadPoolExecutor(8, 8, 0, SECONDS, new ArrayBlockingQueue<>(limit), policy)`.
2. Choose the policy. `CallerRunsPolicy` slows down the request threads, so also check that they cannot all end up waiting for the database.
3. Set connection and query time limits, so that a worker cannot wait for ever.
4. Take up to a few hundred records at once with `drainTo` and insert them as a batch. This often gives much more throughput than more threads.

**Repair the design.** Audit data has a stricter requirement: no loss. Any queue in memory loses its content when the process ends. The *transactional outbox* pattern writes the record into a table in the same transaction as the business change. A separate job then moves the records to their final place and can repeat after a failure.

**Make it visible.** Report queue size, age of the oldest record and rejections. The slow period happens each night, so also find its cause, for example a backup or a report.

### Example
```java
ThreadPoolExecutor auditPool = new ThreadPoolExecutor(
        8, 8, 0L, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(2_000),
        Thread.ofPlatform().name("audit-", 0).factory(),
        new ThreadPoolExecutor.CallerRunsPolicy());

int waiting = auditPool.getQueue().size();   // report this as a metric
```

### Remember
- `newFixedThreadPool` limits the threads, not the queue.
- A queue in memory is not a safe store.
- Batches often help more than additional threads.

### Common wrong answers
- "Increase the heap or the number of threads." More heap delays the failure. More threads put more load on a database that is already slow.
- "Use a cached thread pool." It would create a thread for each record and fail even earlier.

### Follow-ups
- **What if auditing may never slow down requests?** Then you must accept loss or store the records locally on disk. Speed, no loss and no limit are not possible together.
- **Why name the threads?** Thread dumps and logs then show at once which pool a thread belongs to.

## How do you shut down producers and consumers without losing queued work?
id: scenario-graceful-shutdown
level: advanced
type: scenario

A service has two threads that receive orders and three threads that process them from one `BlockingQueue`. During each deployment, a few orders disappear. The platform sends a termination signal and kills the process after 30 seconds.

### Short answer
Stop in the direction of the flow. First stop accepting orders and wait for the producers to end. Then send one poison pill for each consumer behind the last order, and wait for the consumers with a time limit. What is left after that must be written to a durable place or returned to the sender.

### Explanation
Orders are lost for one of two reasons: the consumers stop before the queue is empty, or a producer still adds an order after the consumers have ended. The order of the steps solves both.

1. **Close the entrance.** Report "not ready" to the load balancer and stop the receiving threads. Join them.
2. **Send the pills.** The queue is FIFO, so a pill is seen after all real orders. With three consumers you need three pills, because each consumer takes one and ends. If the queue is bounded, use `put`, which waits for space.
3. **Wait with a limit** that is shorter than the 30 seconds of the platform.
4. **Handle the rest.** Interrupt the consumers, call `drainTo` and save what is left.

Interrupting the consumers at once is not a graceful solution: they would leave the queue as it is. If you use an `ExecutorService` instead of your own threads, `shutdown()` followed by `awaitTermination` has the same meaning, because the pool finishes its queued tasks. `shutdownNow()` returns the tasks that never started.

Even a perfect shutdown does not help against a crash. If no order may be lost, the sender must keep it until processing is confirmed. Processing must then be idempotent, because an order can arrive twice.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    static final String STOP = new String("STOP");   // compared by identity

    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<String> orders = new ArrayBlockingQueue<>(10);
        AtomicInteger processed = new AtomicInteger();
        List<Thread> consumers = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            consumers.add(Thread.ofPlatform().start(() -> {
                try {
                    for (String o = orders.take(); o != STOP; o = orders.take()) processed.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        List<Thread> producers = new ArrayList<>();
        for (int p = 0; p < 2; p++) {
            producers.add(Thread.ofPlatform().start(() -> {
                try {
                    for (int i = 0; i < 100; i++) orders.put("order");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }));
        }
        for (Thread t : producers) t.join();
        for (int i = 0; i < consumers.size(); i++) orders.put(STOP);
        for (Thread t : consumers) t.join();
        System.out.println(processed.get() + " processed, " + orders.size() + " left");
    }
}
```
```text
200 processed, 0 left
```

### Remember
- Producers first, then the queue, then the consumers.
- One poison pill for each consumer.
- Always wait with a time limit in production.

### Common wrong answers
- "Set a volatile boolean to false." A consumer that waits in `take` does not see the flag. It needs an element or an interrupt.
- "A daemon thread solves it." Daemon threads are simply stopped when the JVM ends, and the queue content is lost.

### Follow-ups
- **What if the queue is a PriorityBlockingQueue?** A pill must have the lowest priority, otherwise it overtakes real orders.
- **How does code react to the termination signal?** With a shutdown hook, `Runtime.getRuntime().addShutdownHook(thread)`, or with the stop events of the framework.

## Find the maximum of every sliding window in O(n) with a monotonic deque
id: coding-sliding-window-maximum
level: advanced
type: coding

A monitoring page shows response times. For each position, it needs the highest value of the last `k` measurements.

Given an array `values` and a number `k` with `1 <= k <= values.length`, return the maximum of every window of `k` neighboring values.

- Input: `[1, 3, -1, -3, 5, 3, 6, 7]`, `k = 3`. Output: `[3, 3, 5, 5, 6, 7]`
- Input: `[9, 8, 7]`, `k = 1`. Output: `[9, 8, 7]`

### Short answer
I keep a deque of indexes whose values get smaller from front to back. Before I add a new index, I remove all smaller or equal values from the back, because they can never be a maximum again. At the front I remove the index that has left the window. The front is then always the maximum. Each index enters and leaves once, so the time is O(n).

### Explanation
The simple solution looks at `k` values for each window and needs O(n × k). The better one asks which values can still matter. If a newer value is at least as large as an older one, the older one will leave the window first and can never be the maximum again. So it can be forgotten now.

What is left is a deque with decreasing values. For `[1, 3, -1, -3, 5]` and `k = 3`:

```diagram cells The deque after each step, front on the left
new value | 1 | 3 | -1 | -3 | 5
deque values | 1 | 3 | 3, -1 | 3, -1, -3 | 5
window maximum |  |  | *3* | *3* | *5*
```

Store **indexes**, not values. Only the index tells you when an element leaves the window.

The inner loop looks like O(n × k), but it is not. Every index is added once and removed at most once, so all rounds of the inner loop together take at most `n` steps.

### Solution
```java run
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

public class Main {
    static int[] windowMaximum(int[] values, int k) {
        int[] result = new int[values.length - k + 1];
        Deque<Integer> candidates = new ArrayDeque<>();
        for (int i = 0; i < values.length; i++) {
            if (!candidates.isEmpty() && candidates.peekFirst() <= i - k) candidates.pollFirst();
            while (!candidates.isEmpty() && values[candidates.peekLast()] <= values[i]) candidates.pollLast();
            candidates.addLast(i);
            if (i >= k - 1) result[i - k + 1] = values[candidates.peekFirst()];
        }
        return result;
    }

    public static void main(String[] args) {
        System.out.println(Arrays.toString(windowMaximum(new int[] {1, 3, -1, -3, 5, 3, 6, 7}, 3)));
        System.out.println(Arrays.toString(windowMaximum(new int[] {9, 8, 7}, 1)));
        System.out.println(Arrays.toString(windowMaximum(new int[] {4, 4, 4}, 2)));
    }
}
```
```text
[3, 3, 5, 5, 6, 7]
[9, 8, 7]
[4, 4]
```

Time O(n). Memory O(k) for the deque, plus the result.

### Remember
- Remove weak candidates at the back, old ones at the front.
- Store indexes.
- Each element enters once and leaves once, so the total is O(n).

### Common wrong answers
- "Use a PriorityQueue." It works in O(n log n) if you skip old elements at the top, but removing them directly with `remove(Object)` costs O(n) each.
- "The while loop makes it quadratic." Count the removals over the whole run, not for one step.

### Follow-ups
- **How do you get the minimum instead?** Turn the comparison around, so that values increase from front to back.
- **How does it work with a time window of 60 seconds?** Store the time with each value, and remove from the front while the time is too old. Several elements can leave at once, so use a loop there.

## Build a FIFO queue from two stacks
id: coding-queue-from-stacks
level: intermediate
type: coding

Implement a queue with `offer(x)`, `poll()` and `isEmpty()`. You may only use two stacks with `push`, `pop` and `isEmpty`. `poll` on an empty queue returns `null`.

Example: `offer(1)`, `offer(2)`, `poll()` returns 1, `offer(3)`, `poll()` returns 2, `poll()` returns 3.

State the cost of each operation.

### Short answer
One stack receives new elements, the other gives them out. When the output stack is empty, I move everything from the input stack to it, which reverses the order. Then the oldest element is on top. A single `poll` can cost O(n), but each element is moved only once, so the average cost is O(1).

### Explanation
A stack reverses the order of its elements. Two stacks reverse it twice, which gives the original order.

The important rule is to move elements only when the output stack is **empty**. If you moved them earlier, newer elements would land on top of older ones and the order would be wrong.

The cost is a good example of amortized analysis. Every element is pushed twice and popped twice in its life: four steps, no matter how the calls are mixed. So `n` operations cost O(n) in total. A single call can still be slow, which matters if each call has a strict time limit.

The idea has practical relatives. Splitting a structure into a write side and a read side, and exchanging them in one step, is a common way to reduce conflicts between producers and consumers.

### Solution
```java run
import java.util.ArrayDeque;
import java.util.Deque;

public class Main {
    static final class TwoStackQueue<E> {
        private final Deque<E> in = new ArrayDeque<>();
        private final Deque<E> out = new ArrayDeque<>();

        void offer(E e) { in.push(e); }

        E poll() {
            if (out.isEmpty()) {
                while (!in.isEmpty()) out.push(in.pop());
            }
            return out.isEmpty() ? null : out.pop();
        }
        boolean isEmpty() { return in.isEmpty() && out.isEmpty(); }
    }

    public static void main(String[] args) {
        TwoStackQueue<Integer> q = new TwoStackQueue<>();
        q.offer(1);
        q.offer(2);
        System.out.println(q.poll());
        q.offer(3);
        System.out.println(q.poll() + " " + q.poll() + " " + q.poll() + " " + q.isEmpty());
    }
}
```
```text
1
2 3 null true
```

`offer` takes O(1). `poll` takes O(1) on average and O(n) in the worst case. The memory is O(n).

### Remember
- Move only when the output stack is empty.
- Each element moves exactly once.
- Average cost and worst case of one call are different things.

### Common wrong answers
- "Move all elements back after each poll." It gives the right order, but every `poll` then costs O(n).
- "poll is O(n), so the solution is slow." Over many calls, the average is constant.

### Follow-ups
- **How do you add peek?** Do the same transfer, and then return the top of the output stack without removing it.
- **Can you build a stack from queues?** Yes, with one queue: after each insert, take out all older elements and add them again. Then the newest is in front, and each insert costs O(n).
