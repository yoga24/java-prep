---
title: PriorityQueue
day: 4
minutes: 50
summary: Explain how a binary heap always gives you the smallest element, use it for top K, merging and running medians, and avoid the traps with order, ties and changed priorities.
---
## In simple words

A normal queue serves whoever came first. A **priority queue** serves whoever is most important. Think of the emergency room of a hospital: a patient with a heart attack is treated before a patient with a small cut, even if the cut arrived an hour earlier.

In Java, `PriorityQueue` always gives you the **smallest** element first. "Smallest" is decided by the natural order of the elements or by a `Comparator` that you provide. With a reversed comparator, the largest element comes first.

It is important to know what it does **not** do. It does not keep all elements sorted. It only knows which one is next. That is less work than sorting, and this is exactly why it is useful when elements arrive and leave all the time.

## In detail

| Operation | Cost | What happens |
|---|---|---|
| `offer`, `add` | O(log n) | The element moves up to its place |
| `poll`, `remove()` | O(log n) | The head leaves, and another element moves down |
| `peek`, `element` | O(1) | Reads the head |
| `contains(o)`, `remove(o)` | O(n) | Must search the whole array |
| `new PriorityQueue<>(list)` | O(n) | Builds the heap in one pass |
| Taking out all elements | O(n log n) | This gives the sorted order |

More rules to know:

- The queue has no size limit and grows automatically.
- `null` is not allowed. `offer(null)` throws a `NullPointerException`.
- Elements must be comparable with each other, or you must give a comparator. Otherwise `offer` throws a `ClassCastException`.
- Equal elements are allowed. Which one comes first is not defined.
- The class is not safe for several threads. Use `PriorityBlockingQueue` there.

## Internal working

### A tree inside an array

A `PriorityQueue` is a **binary heap**: a tree in which every parent is smaller than or equal to its children. The children among themselves have no order. The smallest element is therefore always at the root.

```diagram tree A heap with six elements
1
  3
    5
    9
  2
    8
```

The tree is always filled level by level, from left to right, without gaps. So it needs no node objects. It fits into an array, and simple arithmetic finds the neighbors:

- Parent of index `i`: `(i - 1) / 2`
- Children of index `i`: `2 * i + 1` and `2 * i + 2`

```diagram cells The same heap as an array
index | 0 | 1 | 2 | 3 | 4 | 5
value | *1* | 3 | 2 | 5 | 9 | 8
parent index | none | 0 | 0 | 1 | 1 | 2
```

### Adding: sift up

The new element goes to the first free position at the end. As long as it is smaller than its parent, both change places. The path to the root has about log₂ n steps: 20 for a million elements.

```diagram flow Adding an element
write at the end -> smaller than the parent? -[yes]-> change places -> smaller than the parent?
smaller than the parent? -[no]-> done
```

### Removing the head: sift down

The root is taken out. This leaves a gap at the top. The **last** element of the array moves into the gap, which keeps the tree without holes. Then it moves down: as long as a child is smaller, it changes places with the **smaller** child. Taking the larger child would put a larger element above a smaller one and break the rule.

### Building from a collection: heapify

`new PriorityQueue<>(list)` copies the elements and then repairs the tree from the bottom to the top. It starts at the last element that has a child and calls sift down for each position up to the root. Half of the elements are leaves and need no work, and most others can move only a few levels. In total this is O(n), cheaper than n single inserts with O(n log n) in the worst case.

### Growing

The array starts with 11 positions. When it is full, it roughly doubles while it is below 64 and then grows by 50%. It never shrinks.

## Real-world examples

- **Job schedulers.** The job with the earliest start time is at the head. `ScheduledThreadPoolExecutor` uses a heap of its own for this.
- **Shortest route.** Dijkstra's algorithm always continues with the place that has the smallest known distance.
- **Top 10 lists.** A heap with ten elements finds the ten best sellers among millions of products.
- **Merging sorted files.** The heap holds the next line of each file and always gives the smallest.
- **Support desks.** Urgent tickets are handled first, and equal ones in the order of arrival.

## Code walkthrough

A support desk handles tickets by priority. Tickets with the same priority must be served in the order of arrival.

```java run
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Queue;

public class Main {
    record Ticket(int priority, long number, String text) {}

    public static void main(String[] args) {
        Queue<Ticket> desk = new PriorityQueue<>(
                Comparator.comparingInt(Ticket::priority).thenComparingLong(Ticket::number));
        long number = 0;
        desk.offer(new Ticket(3, number++, "change my address"));
        desk.offer(new Ticket(1, number++, "payment fails"));
        desk.offer(new Ticket(2, number++, "slow page"));
        desk.offer(new Ticket(1, number++, "cannot log in"));

        System.out.println("next: " + desk.peek().text());
        for (Ticket t; (t = desk.poll()) != null; ) {
            System.out.println(t.priority() + " " + t.text());
        }
    }
}
```

```text
next: payment fails
1 payment fails
1 cannot log in
2 slow page
3 change my address
```

1. The comparator looks at the priority first. Priority 1 is the most urgent, so the smallest number wins.
2. Each ticket gets a growing number. It decides between tickets with the same priority. Without it, the order of the two urgent tickets would not be defined.
3. `peek` shows the next ticket and leaves it in the queue.
4. The loop uses `poll` until it returns `null`. Only this gives the elements in order. A for-each loop over the queue would not.
5. The record is immutable. Nobody can change the priority while the ticket is in the queue, which would damage the heap.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| The smallest element is available at once | Only one end: there is no quick access to the largest |
| Adding and removing the head take O(log n) | Searching and removing any other element take O(n) |
| One compact array, no node objects | Iteration has no useful order |
| Building from a collection takes O(n) | Equal elements come out in no defined order |
| Any order through a comparator | Changing an element inside breaks the order silently |

## Comparison

| | `PriorityQueue` | `TreeSet` | Sorted `ArrayList` |
|---|---|---|---|
| Smallest element | O(1) | O(log n) | O(1) |
| Insert | O(log n) | O(log n) | O(n), because elements move |
| Remove the smallest | O(log n) | O(log n) | O(1) if sorted in descending order, else O(n) |
| Remove any element | O(n) | O(log n) | O(n) |
| Largest element | O(n) | O(log n) | O(1) |
| Equal elements | Kept | Dropped | Kept |
| Iterating in order | No | Yes | Yes |
| Memory | One array | One node for each element | One array |

The versions for several threads:

| | `PriorityQueue` | `PriorityBlockingQueue` | `DelayQueue` |
|---|---|---|---|
| Threads | One | Many | Many |
| Head | Smallest | Smallest | The one that expires first |
| Empty queue | `poll` returns `null` | `take` waits | `take` waits until an element has expired |
| Limit | None | None | None |
| Element type | Any with an order | Any with an order | Must implement `Delayed` |

## Common mistakes

- **Printing or iterating and expecting sorted output.** You see the internal array. Only repeated `poll` gives the order.
- **Changing the priority of an element inside the queue.** The heap does not notice. Remove the element, change it, and add it again.
- **Subtracting in the comparator.** `(a, b) -> a - b` gives wrong results when the numbers overflow. Use `Integer.compare` or `Comparator.comparingInt`.
- **Expecting FIFO for equal priorities.** Add a sequence number to the comparison.
- **Using a max-heap of all elements for "top 10".** A min-heap with ten elements needs far less memory.
- **Calling `remove(Object)` in a loop.** Each call searches the whole array.
- **Forgetting that `PriorityBlockingQueue` has no limit.** Its `put` never waits, so it does not protect memory.

## Best practices

1. Use immutable elements, for example records.
2. Write the comparator with `Comparator.comparing...` and always add a rule for ties.
3. Build the queue from a collection if you already have all elements.
4. For the K largest, use a min-heap of size K. For the K smallest, use a max-heap of size K.
5. If you need to change priorities often, add a new entry and ignore the old one when it appears. This is called lazy deletion.
6. If you need both ends or quick removal, use a `TreeSet` with a comparator that never treats different elements as equal.
7. If all elements are known and nothing changes, simply sort a list.

## Production scenarios

### Low priorities are never served

New urgent jobs arrive all the time, and a report job with low priority waits for days. This is called starvation. A common solution is *aging*: the order uses the arrival time plus a fixed waiting allowance for each priority. Then every job becomes the oldest one at some point.

### Memory rises after changing to a priority queue

A bounded work queue was replaced by a `PriorityBlockingQueue`. This class cannot be bounded, and the constructor argument is only the initial size. Put a `Semaphore` in front of it that limits the number of waiting elements, or use one bounded queue for each priority level.

### A scheduler starts jobs in the wrong order

The job objects have a setter for the start time, and an administration page calls it while the job is in the queue. The position in the heap no longer fits the value. Make the job immutable, and replace it in the queue when the time changes.

## Quick revision

- Binary heap in an array. Every parent is less than or equal to its children.
- Parent `(i - 1) / 2`, children `2i + 1` and `2i + 2`.
- `offer` and `poll` O(log n), `peek` O(1), `contains` and `remove(o)` O(n), building O(n).
- Smallest first. Use `Comparator.reverseOrder()` for largest first.
- Iteration and `toString` are not sorted.
- Ties have no defined order: add a sequence number.
- Never change an element while it is inside.
- Top K largest: min-heap of size K, O(n log K).
- Running median: two heaps. Merging k lists: heap with k entries.
- `PriorityBlockingQueue` and `DelayQueue` are for threads and have no limit.
