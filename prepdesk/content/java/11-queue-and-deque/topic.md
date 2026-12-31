---
title: Queue and Deque
day: 4
minutes: 50
summary: Choose the right queue for one thread or many, explain how ArrayDeque and the blocking queues work, and use a bounded queue to protect a service from overload.
---
## In simple words

A **queue** is a line of waiting elements. New elements join at the end, called the **tail**. The next element to be served leaves at the front, called the **head**. This order is called FIFO: first in, first out. It is the line at a supermarket checkout.

A **deque** (say "deck") is a double-ended queue. You can add and remove at both ends. That makes it useful in two ways:

- Add at one end and remove at the other, and it is a queue.
- Add and remove at the same end, and it is a **stack**. This order is called LIFO: last in, first out. It is a pile of plates, where you always take the top one.

A queue also separates two parts of a program. One part produces work, the other part does the work, and neither needs to know the other. If the work arrives faster than it is done, the line gets longer. What should happen then is the most important design question about queues in real systems.

## In detail

### Two methods for every action

The `Queue` interface has each basic action twice. The two forms differ only when the action is not possible.

| Action | Throws an exception | Returns a special value |
|---|---|---|
| Insert | `add(e)`, `IllegalStateException` if full | `offer(e)`, `false` if full |
| Remove the head | `remove()`, `NoSuchElementException` if empty | `poll()`, `null` if empty |
| Look at the head | `element()`, `NoSuchElementException` if empty | `peek()`, `null` if empty |

Use the exception form when an empty or full queue would be a bug. Use the other form when it is a normal situation.

`Deque` has the same pairs for both ends: `addFirst`, `offerFirst`, `pollLast`, `peekLast` and so on. It also has the stack methods `push`, `pop` and `peek`, which all work at the **first** position.

### Blocking queues

`BlockingQueue`, in the package `java.util.concurrent`, adds two more forms:

| Action | Waits as long as needed | Waits for a limited time |
|---|---|---|
| Insert | `put(e)` | `offer(e, time, unit)` |
| Remove the head | `take()` | `poll(time, unit)` |

All waiting methods throw `InterruptedException`, so a waiting thread can be stopped.

### The important classes

| Class | Limit | Threads | Order |
|---|---|---|---|
| `ArrayDeque` | None | One | FIFO or LIFO |
| `LinkedList` | None | One | FIFO or LIFO |
| `PriorityQueue` | None | One | Smallest first |
| `ConcurrentLinkedQueue` | None | Many, never waits | FIFO |
| `ArrayBlockingQueue` | Always, fixed | Many, waits | FIFO |
| `LinkedBlockingQueue` | Optional | Many, waits | FIFO |
| `SynchronousQueue` | Holds nothing | Many, waits | Direct hand-off |

Of these classes, only `LinkedList` accepts `null`. The others throw a `NullPointerException`, because `null` is the answer of `poll` for "nothing there".

## Internal working

### ArrayDeque: a circular buffer

`ArrayDeque` keeps its elements in one array with two positions. `head` is the index of the first element. `tail` is the index where the next `addLast` writes. When a position passes the end of the array, it continues at index 0. The array is used like a ring.

```diagram cells Six positions, three elements that wrap around
index | 0 | 1 | 2 | 3 | 4 | 5
array | *C* |  |  |  | *A* | *B*
pointer |  | tail |  |  | head |
```

The order in this picture is A, B, C. Nothing moves when an element is added or removed:

- `addLast(e)` writes at `tail` and moves `tail` one step forward.
- `addFirst(e)` moves `head` one step back and writes there.
- `pollFirst()` reads at `head`, clears the position and moves `head` forward.

All of these take constant time. Clearing the position matters, because otherwise the array would keep the removed object in memory.

If `head` and `tail` meet after an insert, the array is full and must grow. In current JDK versions the length roughly doubles while it is below 64, and then grows by 50%. At least one position always stays empty, so equal pointers always mean an empty deque. The default array has 17 positions and holds 16 elements. Older versions such as Java 8 used a length that is a power of two and always doubled.

### How a blocking queue waits

`ArrayBlockingQueue` uses one lock and two conditions, `notEmpty` and `notFull`:

```diagram flow A call to put on an ArrayBlockingQueue
take the lock -> is the array full? -[no]-> store the element -> signal notEmpty -> release the lock
is the array full? -[yes]-> wait on notFull -> is the array full?
```

`take` does the mirror image: it waits on `notEmpty` and signals `notFull`. While a thread waits on a condition, it gives the lock back, so others can work. After waking up, it checks again in a loop, because another thread may have been faster.

`LinkedBlockingQueue` has two locks, one for each end. A producer and a consumer can then work at the same time. An `AtomicInteger` holds the size for both.

### ConcurrentLinkedQueue: no locks

`ConcurrentLinkedQueue` is a linked list that is changed with *compare-and-set*: "replace this reference only if it still has the value that I saw". If another thread was faster, the operation tries again. No thread ever holds a lock, so a paused thread cannot stop the others.

The price: there is no waiting for elements, no limit, and `size()` must walk through the whole list.

## Real-world examples

- **Thread pools.** Every `ThreadPoolExecutor` has a `BlockingQueue` with tasks that wait for a free thread.
- **Writing logs in the background.** Request threads put log events into a bounded queue. One thread takes them and writes to disk.
- **Breadth-first search.** To find the shortest route in steps, you visit nodes in the order of discovery. That is a queue.
- **Undo.** An editor pushes each change on a stack. Undo pops the last one. When the stack is too long, the oldest change is removed at the other end, which only a deque can do.
- **Rate limits.** Keep the times of the last requests in a deque. Remove old ones at the front, add the new one at the end, and compare the size with the limit.

## Code walkthrough

A shop accepts orders faster than it can pack them. A queue with space for two orders connects both sides.

```java run
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class Main {
    record Order(int id) {}
    static final Order END = new Order(-1);

    public static void main(String[] args) throws InterruptedException {
        BlockingQueue<Order> queue = new ArrayBlockingQueue<>(2);

        Thread packer = new Thread(() -> {
            try {
                while (true) {
                    Order order = queue.take();
                    if (order == END) return;
                    System.out.println("packed " + order.id());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        packer.start();

        for (int id = 1; id <= 5; id++) queue.put(new Order(id));
        queue.put(END);
        packer.join();
        System.out.println("left in queue: " + queue.size());
    }
}
```

```text
packed 1
packed 2
packed 3
packed 4
packed 5
left in queue: 0
```

1. The queue has a fixed capacity of 2. The main thread is the producer, `packer` is the consumer.
2. `put` waits when two orders are already in the queue. The producer automatically slows down to the speed of the packer.
3. `take` waits when the queue is empty. No loop with `sleep` is needed.
4. The queue is FIFO and there is one consumer, so the orders are packed in the order of their ids.
5. `END` is a special object, often called a *poison pill*. It tells the consumer that nothing more will come. It is compared with `==`, so no real order can be mistaken for it.
6. If the consumer is interrupted while it waits, it restores the interrupt flag and ends.
7. No `synchronized` is needed for the orders. Everything a thread did before `put` is visible to the thread that takes the element.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| Producer and consumer are separated and can run at different speeds | A queue adds waiting time to each element |
| Constant time at both ends with `ArrayDeque` | No fast access to the middle, no search |
| Blocking queues solve waiting and visibility between threads | Work in a memory queue is lost if the process stops |
| A bounded queue protects memory | You must decide what happens when it is full |

A queue handles short peaks. It does not make a slow consumer faster. If more work arrives than can be done over a long time, every queue will fill up, and a larger one only delays that moment.

## Comparison

### For one thread

| | `ArrayDeque` | `LinkedList` | `Stack` |
|---|---|---|---|
| Structure | Circular array | One node for each element | `Vector`, a synchronized array |
| Both ends | O(1), sometimes a copy to grow | O(1) | Only one end is efficient |
| `null` allowed | No | Yes | Yes |
| Memory for each element | One reference, plus free space | A node object with three references | One reference, plus free space |
| Iterating a stack | Top to bottom | Top to bottom | Bottom to top |
| Use it for | The default | Rarely the best choice | Old code only |

### For several threads

| | `ArrayBlockingQueue` | `LinkedBlockingQueue` | `SynchronousQueue` | `ConcurrentLinkedQueue` |
|---|---|---|---|---|
| Limit | Required | Optional, else 2³¹ − 1 | Holds no elements | None |
| Locks | One for both ends | One for each end | None, threads meet in pairs | None |
| Waiting methods | Yes | Yes | Yes | No |
| New object for each element | No | Yes, a node | Internal nodes for waiting threads | Yes, a node |
| Typical use | Bounded work queue | Work queue with much parallel traffic | Direct hand-off | Collecting events without waiting |

## Common mistakes

- **Using `new LinkedBlockingQueue<>()` without a limit.** Its capacity is `Integer.MAX_VALUE`. In practice the heap ends first.
- **Expecting `offer` to always succeed.** On a full bounded queue it returns `false`. If nobody checks the result, work disappears silently.
- **Calling `isEmpty()` and then `remove()` on a shared queue.** Another thread can take the last element in between. Call `poll()` once and check for `null`.
- **Waiting with a loop around `poll()`.** This keeps a processor busy for nothing. Use `take()` or `poll` with a time limit.
- **Calling `size()` on a `ConcurrentLinkedQueue` often.** Each call walks through all elements.
- **Swallowing `InterruptedException`.** The consumer can then not be stopped. End the loop or restore the flag.
- **Using `Stack` in new code.** It is synchronized, it extends `Vector`, and so it allows inserting in the middle of a "stack".

## Best practices

1. Use `ArrayDeque` for queues and stacks inside one thread. Declare the variable as `Queue` or `Deque`.
2. Between threads, use a `BlockingQueue` with a limit.
3. Choose the limit from the allowed waiting time. If a consumer handles 100 elements a second and an element may wait 2 seconds, 200 is a sensible limit.
4. Decide what happens when the queue is full: wait, reject, or drop. Write the decision down.
5. Use `offer` with a time limit in request threads. An unlimited `put` can block the whole server.
6. Measure the queue size and the age of the oldest element.
7. Plan the shutdown: stop producers first, then let consumers finish the rest.
8. If work must survive a restart, use a database table or a message broker, not a queue in memory.

## Production scenarios

### The service gets slower and then runs out of memory

An executor from `Executors.newFixedThreadPool(10)` sends emails. The mail server becomes slow. The ten threads wait, and new tasks collect in the unbounded queue inside the executor.

- **How you see it:** the heap grows, and a class histogram shows many `LinkedBlockingQueue$Node` objects and tasks.
- **Fix:** create a `ThreadPoolExecutor` with an `ArrayBlockingQueue` and a rejection policy. Add a time limit for calls to the mail server.
- **Afterwards:** set an alert on the queue size, so that you know about the problem before memory runs out.

### Events are missing, but there is no error

A producer calls `queue.offer(event)` and ignores the result. During peaks the bounded queue is full, and `offer` returns `false`. Either wait with a time limit, or count each rejected event in a metric. Losing data can be a valid decision, for example for debug logs. It must be visible.

### The application does not stop

A consumer thread waits in `take()` for ever, because the producers have already ended. The thread is not a daemon, so the JVM stays alive. Interrupt the consumer, or send a poison pill for each consumer.

## Quick revision

- Queue is FIFO, stack is LIFO, a deque can do both.
- `add`, `remove`, `element` throw. `offer`, `poll`, `peek` return `false` or `null`.
- `put` and `take` wait. `offer` and `poll` with a time wait for a limited time.
- `ArrayDeque`: ring in an array, `head` and `tail`, O(1) at both ends, no `null`, one thread.
- `push`, `pop` and `peek` work at the first position.
- `ArrayBlockingQueue`: one lock, fixed limit. `LinkedBlockingQueue`: two locks, optional limit.
- `ConcurrentLinkedQueue`: compare-and-set, never waits, no limit, `size()` is O(n).
- `SynchronousQueue` has no capacity. Each `put` waits for a `take`.
- Back pressure: a full queue slows the producer down.
- Monotonic deque: sliding window maximum in O(n).
