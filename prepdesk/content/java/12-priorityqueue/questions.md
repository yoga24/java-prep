## What is a PriorityQueue, and in which order does it return its elements?
id: what-is-priorityqueue
level: basic
type: concept

### Short answer
It is a queue that returns the smallest element first, not the oldest. The order comes from `compareTo` or from a comparator that I pass to the constructor. Only the head is guaranteed: `peek` and `poll` give the smallest element, but the rest is not kept in sorted order.

### Explanation
The class implements `Queue`, so it has the usual methods: `offer`, `poll`, `peek`. What changes is the meaning of "head".

It helps to compare it with sorting. If all elements are known at the start and you need all of them in order, sort a list. A priority queue is the better choice in two cases:

- Elements arrive while you are already taking others out, as in a scheduler.
- You need only the first few of many elements.

Elements must have an order. If the class does not implement `Comparable` and there is no comparator, `offer` throws a `ClassCastException` at run time. The compiler does not warn, because the type parameter of `PriorityQueue` has no bound.

The class is not a sorted collection in the sense of `SortedSet`. It keeps duplicates, and it has no methods such as `first`, `last` or `headSet`.

### Example
```java run
import java.util.PriorityQueue;
import java.util.Queue;

public class Main {
    public static void main(String[] args) {
        Queue<Integer> dueInDays = new PriorityQueue<>();
        dueInDays.offer(14);
        dueInDays.offer(3);
        dueInDays.offer(30);
        System.out.println(dueInDays.poll());
        dueInDays.offer(1);
        System.out.println(dueInDays.poll() + " " + dueInDays.poll() + " " + dueInDays.poll());
        try {
            new PriorityQueue<Object>().offer(new Object());
        } catch (ClassCastException e) {
            System.out.println("no order");
        }
    }
}
```
```text
3
1 14 30
no order
```

### Remember
- Smallest first, according to `compareTo` or the comparator.
- Only the head is defined.
- Duplicates are allowed, `null` is not.

### Common wrong answers
- "The highest number comes first, because it has the highest priority." By default the smallest comes first.
- "It is a sorted list." It only knows the smallest element. The rest is partly ordered.

### Follow-ups
- **What happens if you mix Integer and String in one raw queue?** The second `offer` throws a `ClassCastException`, because the two cannot be compared.
- **Which data structure is behind it?** A binary heap that is stored in an array.

## How do you create a PriorityQueue that returns the largest element first?
id: max-heap
level: basic
type: concept

### Short answer
Pass a reversed comparator: `new PriorityQueue<>(Comparator.reverseOrder())`. For objects, I use something like `Comparator.comparing(Order::total).reversed()`. There is no separate class for a max-heap in Java.

### Explanation
The heap always puts the element at the root that the comparator calls smallest. Reversing the comparator turns the meaning around, and nothing else changes.

Avoid two tricks that you often see:

- **`(a, b) -> b - a`** overflows. For example, with `a = -2_000_000_000` and `b = 2_000_000_000`, the result is negative, and the order is wrong.
- **Storing negative numbers** to simulate a max-heap. It makes the code hard to read, and `Integer.MIN_VALUE` has no positive counterpart.

A practical point: the constructor that takes a collection has no variant with a comparator. To build a max-heap from a list, create the empty queue with the comparator and call `addAll`. This inserts the elements one by one.

### Example
```java run
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

public class Main {
    record Order(String id, int total) {}

    public static void main(String[] args) {
        PriorityQueue<Integer> max = new PriorityQueue<>(Comparator.reverseOrder());
        max.addAll(List.of(5, 20, 10));
        System.out.println(max.poll());

        PriorityQueue<Order> orders = new PriorityQueue<>(Comparator.comparingInt(Order::total).reversed());
        orders.add(new Order("A", 70));
        orders.add(new Order("B", 250));
        System.out.println(orders.peek().id());

        PriorityQueue<Integer> wrong = new PriorityQueue<>((a, b) -> b - a);
        wrong.addAll(List.of(-2_000_000_000, 2_000_000_000));
        System.out.println(wrong.peek());
    }
}
```
```text
20
B
-2000000000
```

### Remember
- `Comparator.reverseOrder()` for the natural order.
- `.reversed()` for a comparator of your own.
- Never subtract in a comparator.

### Common wrong answers
- "Call Collections.reverse on the queue." That method needs a `List`, and the internal order is not the output order anyway.
- "Use the last element of the array as the maximum." In a min-heap, the largest element can be any leaf.

### Follow-ups
- **How do you find both the smallest and the largest quickly?** Use a `TreeSet` or `TreeMap`, or two heaps with lazy deletion.
- **Can the comparator be changed later?** No. Create a new queue and add all elements.

## What are the time complexities of the PriorityQueue operations?
id: priorityqueue-complexity
level: basic
type: concept

### Short answer
`offer` and `poll` take O(log n), and `peek` takes O(1). `contains` and `remove(Object)` take O(n), because a heap does not support searching. Building a queue from a collection takes O(n), and taking out all elements takes O(n log n).

### Explanation
The logarithm comes from the height of the tree. The tree is completely filled, so a million elements need only 20 levels. An element moves along one path, never through the whole tree.

For `offer`, O(log n) is the worst case, when the new element is the smallest. If elements arrive in random order, a new one usually stops after a few steps, because about half of all elements are leaves. So the average insert is close to constant time. For `poll` this does not hold: the element that is moved to the root comes from the bottom and usually sinks deep again.

`contains` cannot skip much, because the heap says nothing about the order between two branches. The implementation simply walks through the array and calls `equals`.

This matters in algorithms. In textbooks, Dijkstra's algorithm uses "decrease key". `PriorityQueue` does not have it. Using `remove(Object)` for it turns O(log n) into O(n) for each step. The usual Java solution adds a second entry and ignores outdated ones.

### Example
```java
PriorityQueue<String> tasks = new PriorityQueue<>(List.of("ship", "bill", "pack"));   // O(n)
tasks.offer("call");                       // O(log n)
String next = tasks.peek();                // O(1), "bill"
boolean known = tasks.contains("pack");    // O(n)
tasks.remove("ship");                      // O(n) search, then O(log n) repair
String first = tasks.poll();               // O(log n)
```

### Remember
- Height of the tree = log₂ n.
- Searching is linear.
- Reading the head is free, removing it is not.

### Common wrong answers
- "contains is O(log n), because it is a tree." It is a heap, not a search tree. It has no rule for left and right.
- "poll is O(1), because the smallest element is at the front." Reading it is. Afterwards the heap must be repaired.

### Follow-ups
- **How do you remove quickly by id?** Keep a map from id to entry, mark the entry as deleted, and skip marked entries in `poll`.
- **How much memory does it need?** One reference for each element plus the free positions at the end of the array.

## How is a binary heap stored in an array?
id: heap-in-array
level: intermediate
type: concept

### Short answer
The tree is filled level by level without gaps, so its elements can stand in an array in that order. The parent of index `i` is `(i - 1) / 2`, and the children are `2i + 1` and `2i + 2`. No node objects and no references between nodes are needed.

### Explanation
The heap has two rules. The **shape rule** says that all levels are full, except perhaps the last one, which is filled from the left. The **order rule** says that no parent is greater than its children. The shape rule makes the array possible, and the order rule puts the smallest element at index 0.

The array has clear advantages over linked nodes:

- An element costs one reference instead of an object with several.
- Moving up and down is arithmetic, not following pointers.
- Neighbors in the array are often in the same cache line.

What the order rule does **not** say is as important. Two children have no fixed order. An element on level 3 can be smaller than one on level 2 in another branch. Therefore neither the array nor any simple walk through it is sorted. A sorted array, on the other hand, is always a valid heap.

The JDK writes the parent as `(k - 1) >>> 1`, which is a shift instead of a division.

### Example
```java run
import java.util.List;
import java.util.PriorityQueue;

public class Main {
    static boolean isHeap(Object[] a) {
        for (int i = 1; i < a.length; i++) {
            if ((Integer) a[(i - 1) / 2] > (Integer) a[i]) return false;
        }
        return true;
    }
    public static void main(String[] args) {
        Object[] array = new PriorityQueue<>(List.of(5, 3, 8, 1, 9, 2)).toArray();
        System.out.println(java.util.Arrays.toString(array) + " " + isHeap(array));
        System.out.println(isHeap(new Object[] {1, 2, 3, 4}) + " " + isHeap(new Object[] {1, 5, 2, 4}));
    }
}
```
```text
[1, 3, 2, 5, 9, 8] true
true false
```

### Remember
- Shape: complete tree, filled from the left.
- Order: parent ≤ children, nothing about siblings.
- Index 0 is the smallest element.

### Common wrong answers
- "Left children are smaller than right children." That is the rule of a binary search tree.
- "The array is sorted, only with small mistakes." It may look so for few elements. No order is promised except for the head.

### Follow-ups
- **Where can the largest element be?** Only among the leaves, which are the second half of the array.
- **Why not use a balanced search tree?** It can do more, for example search and iterate in order. For "give me the smallest", the heap is simpler and more compact.

## What happens inside a PriorityQueue during offer and poll?
id: sift-up-sift-down
level: intermediate
type: concept

### Short answer
`offer` writes the element at the end of the array and moves it up while it is smaller than its parent. `poll` takes the root, moves the last element to the top, and lets it sink while a child is smaller. It always changes places with the smaller child. Both follow one path in the tree, so they take O(log n).

### Explanation
Let us follow `poll` on `[1, 3, 2, 5, 9, 8]`:

1. The result is 1. The last element, 8, is taken from the end.
2. 8 should go to index 0. Its children are 3 and 2. The smaller one is 2, so 2 moves up.
3. 8 is now at index 2. It has no children any more, so it stays.
4. The array is `[2, 3, 8, 5, 9]`.

Why the **last** element? Removing it does not leave a gap in the tree. If you moved the smaller child up again and again, the hole would end somewhere in the last level, and the shape rule would be broken.

The JDK does not really swap. It keeps the moving element in a variable, shifts the others, and writes the element once at the end. This saves about half of the write operations.

`remove(Object)` needs both directions. The last element moves into the gap in the middle. It may have to sink, or, because it comes from another branch, it may have to rise.

### Example
```java run
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Main {
    static final List<Integer> heap = new ArrayList<>();

    static void offer(int x) {
        heap.add(x);
        int i = heap.size() - 1;
        while (i > 0 && heap.get(i) < heap.get((i - 1) / 2)) {
            Collections.swap(heap, i, (i - 1) / 2);
            i = (i - 1) / 2;
        }
    }
    static int poll() {
        int result = heap.getFirst();
        int last = heap.removeLast();
        if (heap.isEmpty()) return result;
        heap.set(0, last);
        int i = 0;
        while (2 * i + 1 < heap.size()) {
            int child = 2 * i + 1;
            if (child + 1 < heap.size() && heap.get(child + 1) < heap.get(child)) child++;
            if (heap.get(i) <= heap.get(child)) break;
            Collections.swap(heap, i, child);
            i = child;
        }
        return result;
    }
    public static void main(String[] args) {
        for (int x : new int[] {5, 3, 8, 1, 9, 2}) offer(x);
        System.out.println(heap);
        System.out.println(poll() + " " + heap);
        System.out.println(poll() + " " + heap);
    }
}
```
```text
[1, 3, 2, 5, 9, 8]
1 [2, 3, 8, 5, 9]
2 [3, 5, 8, 9]
```

### Remember
- Add at the end, move up.
- Replace the root with the last element, move down.
- Always change places with the smaller child.

### Common wrong answers
- "After poll, the next smallest element was already at index 1." It is at index 1 **or** 2.
- "The heap is sorted again after each poll." Only one path is repaired.

### Follow-ups
- **How many comparisons does sinking need for each level?** Two: one between the children and one with the moving element.
- **What does heapsort do?** It builds a max-heap in the array, and then puts the largest element at the end again and again. It needs no additional memory and is not stable.

## Why does building a heap from a collection take O(n) and not O(n log n)?
id: heapify-linear
level: advanced
type: concept

### Short answer
Heapify works from the bottom to the top and lets each element sink. Half of the elements are leaves and do nothing. A quarter can sink one level, an eighth two levels, and so on. The sum of all these steps is smaller than n. With single inserts, the many elements at the bottom have the long way up, which gives O(n log n) in the worst case.

### Explanation
The difference is **who** has the long way. In a complete tree, most elements are near the bottom:

- **Sift down for all** costs an element its distance to the bottom. Many elements have a short distance. The sum n/4 × 1 + n/8 × 2 + n/16 × 3 + … stays below n.
- **Sift up for all** costs an element its distance to the root. Many elements have a long distance, about log₂ n. In the worst case, when the elements arrive in descending order, each one goes all the way.

`new PriorityQueue<>(collection)` uses heapify. `addAll` does not: it is inherited and calls `add` for each element. For random order the difference is small, because an average insert stops early.

A useful detail: if the collection is a `SortedSet` or another `PriorityQueue`, the constructor takes over its comparator and its order. It does not need to heapify, because a sorted array is already a heap.

Can the elements also be **taken out** in O(n)? No. That would sort them with comparisons in linear time, which is proven to be impossible in general.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

public class Main {
    static int comparisons;
    record Price(int cents) implements Comparable<Price> {
        @Override public int compareTo(Price o) {
            comparisons++;
            return Integer.compare(cents, o.cents);
        }
    }
    public static void main(String[] args) {
        List<Price> prices = new ArrayList<>();
        for (int i = 100_000; i > 0; i--) prices.add(new Price(i));

        new PriorityQueue<>(prices);
        System.out.println("heapify stays below 2n: " + (comparisons < 200_000));
        comparisons = 0;
        new PriorityQueue<Price>().addAll(prices);
        System.out.println("single inserts, more than 10n: " + (comparisons > 1_000_000));
    }
}
```
```text
heapify stays below 2n: true
single inserts, more than 10n: true
```

### Remember
- Heapify: O(n). Inserting one by one: O(n log n) in the worst case.
- Most elements are near the leaves.
- The constructor uses heapify, `addAll` does not.

### Common wrong answers
- "n elements times log n steps gives O(n log n)." This is a correct upper bound, but not the exact one. Most elements have far fewer steps.
- "So sorting with a heap is O(n)." Building is. Taking out all elements still costs O(n log n).

### Follow-ups
- **Where does heapify start?** At index `n / 2 - 1`, the last element with a child, and it goes back to index 0.
- **How do you use heapify with your own comparator?** There is no such constructor. Let the elements implement `Comparable`, or accept `addAll`.

## Why is the output of a PriorityQueue not sorted when you print it?
id: iteration-not-sorted
level: intermediate
type: tricky

### Short answer
Because `toString`, for-each and streams walk through the internal array, and a heap is only partly ordered. The first element is the smallest, and the others follow no useful order. To get sorted elements, I call `poll` until the queue is empty, or copy the elements to a list and sort it.

### Explanation
Keeping everything sorted would cost more on each insert, and most users need only the head. The documentation says clearly that the iterator does not guarantee any order.

This is dangerous because small examples often **look** sorted. If you insert 1, 2, 3, the array is `[1, 2, 3]`. A test with three elements passes, and the error appears later with real data.

Watch out for these places:

- `queue.stream().limit(3)` does **not** give the three smallest elements. Write `queue.stream().sorted().limit(3)`, and pass your comparator to `sorted` if the queue has one.
- `new ArrayList<>(queue)` copies the internal order.
- A JSON response that contains a priority queue shows the internal order.

If you want to show the order without losing the elements, make a copy: `new PriorityQueue<>(queue)` keeps the comparator, and then empty the copy with `poll`.

### Example
```java run
import java.util.List;
import java.util.PriorityQueue;

public class Main {
    public static void main(String[] args) {
        PriorityQueue<Integer> small = new PriorityQueue<>(List.of(1, 2, 3));
        System.out.println(small + " looks sorted by chance");

        PriorityQueue<Integer> q = new PriorityQueue<>(List.of(1, 5, 2, 6, 7, 3));
        System.out.println(q.stream().limit(3).toList());
        System.out.println(q.stream().sorted().limit(3).toList());
        System.out.println(q.size());
    }
}
```
```text
[1, 2, 3] looks sorted by chance
[1, 5, 2]
[1, 2, 3]
6
```

The first line would pass a careless test. The second line shows the real order of the array: 5 stands before 2, because the two are only siblings in the tree.

### Remember
- Only `poll` gives the order.
- Small examples can look correct.
- `stream().sorted()` works on a copy and leaves the queue unchanged.

### Common wrong answers
- "The queue is broken or the comparator is wrong." The output is normal for a heap.
- "forEach uses the priority order." It uses the array order, like the iterator.

### Follow-ups
- **How do you print a queue with 5 elements in order, without changing it?** Use `queue.stream().sorted(comparator).toList()`.
- **Which collection is always iterated in sorted order?** `TreeSet`, but it drops elements that compare as equal.

## What happens if you change the priority of an element that is already in a PriorityQueue?
id: changing-priority
level: intermediate
type: tricky

### Short answer
Nothing happens at that moment, and that is the problem. The queue does not know about the change, so the element stays at its old position. Later calls of `poll` can return elements in the wrong order. The right way is to remove the element, change it, and insert it again, or better, to use immutable elements.

### Explanation
The heap compares elements only during `offer`, `poll` and `remove`. It trusts that all other comparisons are still valid. After a change this is no longer true, and every later step works on a broken structure. No exception appears.

There are three correct ways:

1. **Remove, change, add.** `remove(Object)` costs O(n). Remove **before** you change the element. Otherwise a class with a changed `equals` might not even be found.
2. **Lazy deletion.** Add a new entry with the new priority, and remember the current one in a map. When `poll` returns an outdated entry, skip it. This costs O(log n) and is the usual solution for Dijkstra's algorithm.
3. **An indexed heap.** It stores the position of each element, so it can be found and moved in O(log n). `ScheduledThreadPoolExecutor` does this internally so that a cancelled task can be removed quickly. `PriorityQueue` does not offer it.

### Example
```java run
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

public class Main {
    static final class Job {
        final String name; int priority;
        Job(String name, int priority) { this.name = name; this.priority = priority; }
    }
    record Entry(String name, int priority) {}

    public static void main(String[] args) {
        PriorityQueue<Job> broken = new PriorityQueue<>(Comparator.comparingInt(j -> j.priority));
        Job backup = new Job("backup", 9);
        broken.add(new Job("mail", 1));
        broken.add(new Job("invoice", 5));
        broken.add(backup);
        backup.priority = 0;
        System.out.println("broken: " + broken.poll().name);

        Map<String, Integer> current = new HashMap<>();
        PriorityQueue<Entry> lazy = new PriorityQueue<>(Comparator.comparingInt(Entry::priority));
        for (Entry e : new Entry[] {new Entry("mail", 1), new Entry("backup", 9), new Entry("backup", 0)}) {
            current.put(e.name(), e.priority());
            lazy.add(e);
        }
        for (Entry e; (e = lazy.poll()) != null; ) {
            if (current.get(e.name()) == e.priority()) System.out.println("lazy: " + e.name());
        }
    }
}
```
```text
broken: mail
lazy: backup
lazy: mail
```

### Remember
- The heap never checks an element again on its own.
- Remove first, then change, then add.
- Lazy deletion is faster than `remove(Object)`.

### Common wrong answers
- "The next poll sorts the queue again." It repairs only one path and trusts the rest.
- "It throws a ConcurrentModificationException." The structure of the queue was not changed, so nothing is detected.

### Follow-ups
- **What is the risk of lazy deletion?** Outdated entries use memory. Rebuild the queue from the valid entries when there are too many old ones.
- **Does the same problem exist in a TreeSet?** Yes, and it is worse: the element may not be found any more, and duplicates can appear.

## Does a PriorityQueue keep the insertion order of elements with equal priority?
id: priorityqueue-stability
level: advanced
type: concept

### Short answer
No. The documentation says that ties are broken arbitrarily. The last element is moved to the root during `poll`, and that destroys any arrival order. If I need FIFO inside one priority, I add a growing sequence number and use it as the second criterion of the comparator.

### Explanation
A structure is called *stable* if equal elements keep their order. `List.sort` is stable, and a binary heap is not. In `poll`, the last element jumps to the top. It is equal to others that arrived earlier, and nothing in the heap remembers this.

The solution turns ties into differences:

- Use an `AtomicLong` if several threads insert elements.
- Do not use the clock. Two elements can have the same time, and the wall clock can go backwards.
- A `long` counter does not overflow in practice. At a million elements a second, it lasts for more than 290,000 years.

With several threads there is one more point. The number is taken before the insert, so a thread can be paused between both steps. The order is then the order of the numbers, not exactly the order of the inserts. This is normally acceptable. If not, both steps must happen under one lock.

### Example
```java run
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

public class Main {
    record Job(String name, int priority, long number) {}

    static String order(Comparator<Job> comparator) {
        AtomicLong counter = new AtomicLong();
        PriorityQueue<Job> queue = new PriorityQueue<>(comparator);
        for (String name : "a b c d e".split(" ")) {
            queue.add(new Job(name, 1, counter.getAndIncrement()));
        }
        StringBuilder result = new StringBuilder();
        while (!queue.isEmpty()) result.append(queue.poll().name());
        return result.toString();
    }
    public static void main(String[] args) {
        Comparator<Job> byPriority = Comparator.comparingInt(Job::priority);
        System.out.println(order(byPriority));
        System.out.println(order(byPriority.thenComparingLong(Job::number)));
    }
}
```
```text
aedcb
abcde
```

### Remember
- Ties have no defined order.
- A sequence number makes the order complete.
- Counters are better than timestamps.

### Common wrong answers
- "Equal elements come out in FIFO order, because it is a queue." Only the priority counts.
- "It is random." It is deterministic for the same sequence of calls, but it is not specified and can change between versions.

### Follow-ups
- **Does PriorityBlockingQueue handle ties differently?** No. Its documentation also recommends a sequence number.
- **Is there an alternative for few priority levels?** Yes. Keep one FIFO queue for each level and serve them from the highest to the lowest.

## When do you choose a TreeSet instead of a PriorityQueue?
id: priorityqueue-vs-treeset
level: intermediate
type: concept

### Short answer
I choose a `TreeSet` when I need more than the smallest element: the largest too, neighbors of a value, removal of any element in O(log n), or iteration in order. I choose a `PriorityQueue` when I only take the head, because it is more compact and keeps duplicates. A `TreeSet` drops elements that compare as equal.

### Explanation
A `TreeSet` is a red-black tree, a search tree with a complete order. It can answer `first`, `last`, `floor`, `ceiling`, `headSet`. It pays for this with one node object for each element and more work to stay balanced.

The largest trap is the handling of equality. A `TreeSet` never calls `equals`. If the comparator returns 0, the element counts as already present and is **not** added. A set of jobs that compares only the priority would keep one job for each priority. The comparator needs a final criterion that is unique, such as an id.

With such a comparator, a `TreeSet` is a good priority queue with changeable priorities: `remove(old)` and `add(changed)` take O(log n) each. For Dijkstra's algorithm, this is an alternative to lazy deletion.

For a queue used by several threads, `ConcurrentSkipListSet` offers the same functions as a `TreeSet` without a lock for the whole set. Its method `pollFirst` returns and removes the smallest element.

### Example
```java run
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.TreeSet;

public class Main {
    record Job(int id, int priority) {}

    public static void main(String[] args) {
        List<Job> jobs = List.of(new Job(1, 5), new Job(2, 5), new Job(3, 1));
        Comparator<Job> byPriority = Comparator.comparingInt(Job::priority);

        PriorityQueue<Job> queue = new PriorityQueue<>(byPriority);
        queue.addAll(jobs);
        TreeSet<Job> losesJobs = new TreeSet<>(byPriority);
        losesJobs.addAll(jobs);
        TreeSet<Job> complete = new TreeSet<>(byPriority.thenComparingInt(Job::id));
        complete.addAll(jobs);

        System.out.println(queue.size() + " " + losesJobs.size() + " " + complete.size());
        System.out.println(complete.first().id() + " " + complete.last().id());
    }
}
```
```text
3 2 3
3 2
```

### Remember
- Only the head: `PriorityQueue`. Both ends, search or removal: `TreeSet`.
- A `TreeSet` treats a comparison of 0 as "the same element".
- Add a unique last criterion to the comparator.

### Common wrong answers
- "Both are sorted, so they are the same." Only the `TreeSet` can be iterated in order.
- "TreeSet is always slower." For `remove(Object)` it is much faster: O(log n) instead of O(n).

### Follow-ups
- **What do you use if you need duplicates and both ends?** A `TreeMap` from value to count, or a `TreeSet` with an id in the comparator.
- **Which one is better for "the 10 smallest of a stream"?** A max-heap with 10 elements. It is small and needs only one comparison for most values.

## How does PriorityBlockingQueue differ from PriorityQueue and from other blocking queues?
id: priorityblockingqueue
level: advanced
type: concept

### Short answer
It is the version of the heap for several threads. One lock protects all operations, and `take` waits while the queue is empty. Unlike `ArrayBlockingQueue`, it has no limit, so `put` never waits. The number in the constructor is only the initial size. So it gives me priorities but no back pressure.

### Explanation
Internally it is the same binary heap with a `ReentrantLock` and one condition, `notEmpty`. A second condition for "not full" does not exist, because the queue is never full.

One detail of the implementation is interesting. Growing the array can take long for large queues. Therefore the thread releases the main lock while it allocates the new array, and protects the allocation with a small spin lock. Consumers can go on with `take` in the meantime. Then the thread takes the main lock again and copies the elements.

Limits for users:

- **Memory.** You must limit the number of elements yourself, for example with a `Semaphore`: the producer acquires a permit before `put`, the consumer releases it after `take`.
- **Iteration** shows a snapshot in no useful order. `drainTo` does remove the elements in priority order.
- **Priority does not interrupt running work.** If all consumers are busy with long unimportant tasks, an urgent one must still wait. Reserve a consumer for urgent work if this matters.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.PriorityBlockingQueue;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        PriorityBlockingQueue<Integer> queue = new PriorityBlockingQueue<>(2);   // initial size only
        for (int p : new int[] {5, 3, 8, 1}) queue.put(p);                       // never waits
        System.out.println(queue.remainingCapacity() == Integer.MAX_VALUE);
        System.out.println(queue.take());
        List<Integer> rest = new ArrayList<>();
        queue.drainTo(rest);
        System.out.println(rest);
    }
}
```
```text
true
1
[3, 5, 8]
```

### Remember
- One lock, one condition, no limit.
- The constructor argument is not a maximum.
- Combine it with a `Semaphore` for a limit.

### Common wrong answers
- "put blocks when the initial capacity is reached." The array grows.
- "It is lock-free, because it is in java.util.concurrent." It uses a normal lock.

### Follow-ups
- **What is the difference to Collections.synchronizedCollection(new PriorityQueue<>())?** That wrapper has no waiting `take`, and it is not even a `Queue`, so `poll` is missing.
- **How do you stop consumers with a poison pill here?** The pill needs the lowest priority, so that it comes after all real work.

## How does a DelayQueue work, and what would you use it for?
id: delayqueue
level: advanced
type: concept

### Short answer
A `DelayQueue` holds elements that become available only after a certain time. Internally it is a priority queue ordered by the expiry time. `take` waits until the first element has expired. Typical uses are retries after a pause, reservations that end after 15 minutes, and expiring sessions, as long as losing them at a restart is acceptable.

### Explanation
Elements implement `Delayed`, which has two parts:

- `getDelay(TimeUnit)` returns the remaining time. Zero or less means expired.
- `compareTo` must order the elements by the same time. If both disagree, an expired element can hide behind one that is not expired.

Calculate the end time with `System.nanoTime()`, not with the wall clock. The wall clock can jump when it is corrected.

The waiting is clever. If ten threads wait in `take`, it would be wasteful to wake all of them when the first element expires. So one thread becomes the *leader* and waits exactly until that time. The others wait without a limit. When the leader has its element, it wakes one of the others. If a new element with an earlier time arrives, the leader role is given up and a thread waits for the new time.

Note that `size()` and iteration include elements that have **not** expired, and `peek()` returns the head even if it is not expired. `poll()` returns `null` in this case.

For running code at a certain time, `ScheduledExecutorService` is simpler. It uses the same idea. For work that must survive a restart, store the due time in a database.

### Example
```java run
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

public class Main {
    static long now = 0;   // a clock that the program controls, in seconds

    record Retry(String payment, long dueAt) implements Delayed {
        @Override public long getDelay(TimeUnit unit) { return unit.convert(dueAt - now, TimeUnit.SECONDS); }
        @Override public int compareTo(Delayed o) { return Long.compare(dueAt, ((Retry) o).dueAt); }
    }
    static String name(Retry r) { return r == null ? "nothing" : r.payment(); }

    public static void main(String[] args) {
        DelayQueue<Retry> retries = new DelayQueue<>();
        retries.add(new Retry("P-1", 30));
        retries.add(new Retry("P-2", 10));
        System.out.println(name(retries.poll()) + ", size " + retries.size()
                + ", head " + name(retries.peek()));
        now = 10;
        System.out.println(name(retries.poll()) + " then " + name(retries.poll()));
        now = 60;
        System.out.println(name(retries.poll()));
    }
}
```
```text
nothing, size 2, head P-2
P-2 then nothing
P-1
```

### Remember
- Priority queue by expiry time, plus waiting.
- `getDelay` and `compareTo` must agree.
- No limit, and nothing survives a restart.

### Common wrong answers
- "Elements are removed automatically when they expire." They stay until somebody calls `take` or `poll`.
- "poll waits until the delay is over." `poll()` returns `null` at once. `take()` waits.

### Follow-ups
- **How would you build a cache with expiry?** Not only with a `DelayQueue`: updating an entry leaves old elements in the queue. A caching library solves this better.
- **How many threads do you need for a million delayed elements?** One consumer thread is enough. Only the head is waited for.

## Why does submit fail with ClassCastException on a pool with a PriorityBlockingQueue?
id: priority-thread-pool
level: advanced
type: tricky

A team wants urgent tasks to run first. `execute` works, but `submit` with the same task fails:

```java
record PriorityTask(int priority) implements Runnable, Comparable<PriorityTask> {
    @Override public void run() { }
    @Override public int compareTo(PriorityTask o) { return Integer.compare(priority, o.priority); }
}
```

### Short answer
`submit` wraps the task in a `FutureTask` and puts this wrapper into the queue. `FutureTask` is not `Comparable`, so the queue throws a `ClassCastException`. `execute` puts the original object into the queue. The solutions are to use `execute`, or to override `newTaskFor` so that the wrapper carries the priority.

### Explanation
The error appears only when a task has to **wait**. While core threads are being started, tasks go directly to a thread and are never compared. So a small test can pass, and the first busy moment in production fails.

Solutions, from simple to complete:

1. Call `execute`, and use a `CompletableFuture` in the task if you need a result.
2. Extend `ThreadPoolExecutor` and override `newTaskFor(Runnable, T)` and `newTaskFor(Callable)`. Return a subclass of `FutureTask` that implements `Comparable`.
3. Pass a comparator to the queue that can handle all the types that may arrive.

Remember two more effects. `PriorityBlockingQueue` has no limit, so the pool never grows above its core size and never rejects a task. And tasks with equal priority have no order without a sequence number.

### Example
```java run
import java.util.concurrent.*;

public class Main {
    record PriorityTask(String name, int priority) implements Runnable, Comparable<PriorityTask> {
        @Override public void run() { System.out.println("run " + name); }
        @Override public int compareTo(PriorityTask o) { return Integer.compare(priority, o.priority); }
    }
    public static void main(String[] args) throws InterruptedException {
        var pool = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new PriorityBlockingQueue<>());
        CountDownLatch start = new CountDownLatch(1);
        pool.execute(() -> {
            try { start.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        pool.execute(new PriorityTask("report", 9));
        pool.execute(new PriorityTask("payment", 1));
        try {
            pool.submit(new PriorityTask("mail", 5));
        } catch (ClassCastException e) {
            System.out.println("submit failed");
        }
        start.countDown();
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
    }
}
```
```text
submit failed
run payment
run report
```

The first task is a lambda and not comparable. It causes no error, because it goes directly to the new thread.

### Remember
- `submit` wraps, `execute` does not.
- The error needs a waiting task, so test with a busy pool.
- Override `newTaskFor` to keep `submit` usable.

### Common wrong answers
- "PriorityBlockingQueue cannot be used in an executor." It can, with `execute` or with a suitable wrapper.
- "The task class must also implement Callable." This does not change the fact that the wrapper has no order.

### Follow-ups
- **Can you give threads a priority instead?** `Thread.setPriority` is only a hint for the operating system and does not order waiting tasks.
- **Can a virtual thread executor use priorities?** No. It starts each task at once and has no queue. Use your own queue in front of a limited resource.

## What does this program print? Adding to a PriorityQueue and printing it
id: output-heap-array
level: intermediate
type: output

```java
import java.util.PriorityQueue;

public class Main {
    public static void main(String[] args) {
        PriorityQueue<Integer> q = new PriorityQueue<>();
        for (int i : new int[] {4, 2, 3, 1}) q.offer(i);
        System.out.println(q);
        q.poll();
        System.out.println(q);
        StringBuilder order = new StringBuilder();
        while (!q.isEmpty()) order.append(q.poll());
        System.out.println(order);
    }
}
```

### Short answer
It prints `[1, 2, 3, 4]`, then `[2, 4, 3]`, then `234`. Printing shows the internal array of the heap. It looks sorted at first by chance, and after one `poll` it does not any more. Polling gives the right order.

### Explanation
Follow the array:

1. Add 4: `[4]`.
2. Add 2 at the end. It is smaller than its parent 4, so they change places: `[2, 4]`.
3. Add 3. Its parent is 2, which is smaller, so it stays: `[2, 4, 3]`.
4. Add 1 at index 3. Its parent is 4 at index 1: change places. The next parent is 2: change places again. Result: `[1, 2, 3, 4]`.
5. `poll` takes 1. The last element, 4, goes to the root. The smaller child is 2, so they change places: `[2, 4, 3]`.

In an interview, draw the tree while you explain. The result is less important than the two rules: add at the end and go up, replace the root with the last element and go down.

### Example
```java run
import java.util.PriorityQueue;

public class Main {
    public static void main(String[] args) {
        PriorityQueue<Integer> q = new PriorityQueue<>();
        for (int i : new int[] {4, 2, 3, 1}) q.offer(i);
        System.out.println(q);
        q.poll();
        System.out.println(q);
        StringBuilder order = new StringBuilder();
        while (!q.isEmpty()) order.append(q.poll());
        System.out.println(order);
    }
}
```
```text
[1, 2, 3, 4]
[2, 4, 3]
234
```

### Remember
- `toString` shows the array, level by level.
- A sorted look is chance.
- Draw the tree to find the answer.

### Common wrong answers
- "The second line is [2, 3, 4]." The array is not shifted. The last element moves to the top and sinks.
- "The first line is [4, 2, 3, 1]." The elements are arranged at each insert.

### Follow-ups
- **What would new PriorityQueue<>(List.of(4, 2, 3, 1)) show?** Heapify works in another way: 1 and 2 change places, then 4 sinks. The result is `[1, 2, 3, 4]` too, but in general the two ways can give different arrays.
- **Is this output the same in all Java versions?** The algorithm has been stable for years, but only the order of `poll` is specified.

## What does this program print? A PriorityQueue with reversed order
id: output-reversed-queue
level: basic
type: output

```java
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

public class Main {
    public static void main(String[] args) {
        PriorityQueue<String> q = new PriorityQueue<>(Collections.reverseOrder());
        q.addAll(List.of("10", "9", "100", "9"));
        System.out.println(q.poll() + " " + q.poll() + " " + q.peek() + " " + q.size());
    }
}
```

### Short answer
It prints `9 9 100 2`. The elements are strings, so they are compared character by character, and `"9"` is the largest. Duplicates are kept. `peek` does not remove `"100"`, so two elements remain.

### Explanation
In the natural order of strings, `"10"` comes before `"100"`, because it is a prefix of it, and both come before `"9"`, because the character `1` is smaller than `9`. Reversed, the order is `"9"`, `"9"`, `"100"`, `"10"`.

The mistake behind this question appears in real systems when numbers arrive as text, for example version numbers, order numbers or values from a CSV file. Convert them to numbers before you compare them: `Comparator.comparingInt(Integer::parseInt)`. Better, store them with the right type from the beginning.

`Collections.reverseOrder()` and `Comparator.reverseOrder()` do the same thing.

### Example
```java run
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

public class Main {
    public static void main(String[] args) {
        PriorityQueue<String> q = new PriorityQueue<>(Collections.reverseOrder());
        q.addAll(List.of("10", "9", "100", "9"));
        System.out.println(q.poll() + " " + q.poll() + " " + q.peek() + " " + q.size());
    }
}
```
```text
9 9 100 2
```

### Remember
- Strings are ordered by characters, not by numeric value.
- A priority queue keeps duplicates.
- `poll` removes, `peek` does not.

### Common wrong answers
- "100 is first, because it is the largest number." These are strings.
- "One 9 is dropped, as in a set." Only sets drop duplicates.

### Follow-ups
- **How do you sort strings with numbers inside, such as "file10"?** You need a natural-sort comparator that splits the text into digits and other characters. The JDK does not have one.
- **What would the output be without reverseOrder?** `10 100 9 2`.

## What does this program print? Copying a sorted collection into a PriorityQueue
id: output-copied-comparator
level: advanced
type: output

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        SortedSet<Integer> set = new TreeSet<>(Comparator.reverseOrder());
        set.addAll(List.of(1, 2, 3));
        Collection<Integer> sameSet = set;
        List<Integer> list = new ArrayList<>(set);

        System.out.println(new PriorityQueue<>(sameSet).peek());
        System.out.println(new PriorityQueue<>(list).peek());
        PriorityQueue<Integer> copy = new PriorityQueue<>(new PriorityQueue<>(set));
        copy.add(10);
        System.out.println(copy.peek());
    }
}
```

### Short answer
It prints `3`, `1`, `10`. If the source is a `SortedSet` or another `PriorityQueue`, the new queue takes over its comparator. Here that is the reversed order. A list has no comparator, so the queue uses the natural order.

### Explanation
There are separate constructors for `SortedSet` and `PriorityQueue`. The constructor for a general `Collection` also checks at **run time** whether the argument is one of these types. That is why the declared type `Collection` in the program makes no difference.

This behavior is useful for copies: `new PriorityQueue<>(queue)` has the same order as the original. It can surprise you when a method receives a `Collection` and builds a queue from it. The result then depends on the class of the argument. If the order matters, say it yourself: create the queue with a comparator and call `addAll`.

The copy is also cheap. A sorted array is already a valid heap, and the array of another `PriorityQueue` is one too, so nothing must be rearranged.

### Example
```java run
import java.util.*;

public class Main {
    public static void main(String[] args) {
        SortedSet<Integer> set = new TreeSet<>(Comparator.reverseOrder());
        set.addAll(List.of(1, 2, 3));
        Collection<Integer> sameSet = set;
        List<Integer> list = new ArrayList<>(set);

        System.out.println(new PriorityQueue<>(sameSet).peek());
        System.out.println(new PriorityQueue<>(list).peek());
        PriorityQueue<Integer> copy = new PriorityQueue<>(new PriorityQueue<>(set));
        copy.add(10);
        System.out.println(copy.peek());
    }
}
```
```text
3
1
10
```

### Remember
- `SortedSet` and `PriorityQueue` hand over their comparator.
- All other collections lead to the natural order.
- The check is made at run time.

### Common wrong answers
- "The constructor always uses the natural order." Only for sources without a comparator of their own.
- "The declared type Collection hides the comparator." The constructor uses `instanceof`.

### Follow-ups
- **Does the same hold for new TreeSet<>(collection)?** It has a constructor for `SortedSet` that takes over the comparator, but the choice is made at compile time. With the declared type `Collection`, it uses the natural order.
- **How do you ask a queue for its comparator?** Call `comparator()`. It returns `null` for the natural order.

## Low-priority jobs in a priority queue are never executed. How do you fix it?
id: scenario-starvation
level: advanced
type: scenario

A service processes jobs with the priorities 1 (urgent) to 3 (low). During business hours, urgent jobs arrive all the time. Jobs with priority 3 wait until the night, and some customers wait two days for an export.

### Short answer
This is starvation: strict priorities allow urgent work to block everything else. I would use aging, where waiting time improves the position. A simple form is to order by a due time: arrival time plus an allowance that depends on the priority. Then every job becomes the first one at some point. I would also check whether there is simply too little capacity.

### Explanation
First I look at the numbers: arrival rate, processing rate and waiting time for each priority. If the total work exceeds the capacity, no order solves the problem. It only decides who suffers.

If there is enough capacity on average, I have three options:

1. **Due time instead of priority.** Give each job a target, for example 1 minute, 10 minutes and 60 minutes. Order by `arrival + target`. The value is fixed at the start, so the heap stays correct. This is important: a comparator that uses the **current** waiting time would change its results while the elements are in the heap.
2. **Weighted queues.** Keep one queue for each priority and serve them, for example, in the ratio 6 : 3 : 1. This guarantees a share for each level and is easy to explain.
3. **Separate workers.** Reserve one thread for low priorities. This is simple, but the thread can be idle while others are busy.

I would choose the first option for one shared queue, and the second if each level needs a guaranteed share. In both cases I would measure the age of the oldest job for each priority and set an alert on it. An average over all priorities would hide the problem.

### Example
```java run
import java.util.Comparator;
import java.util.PriorityQueue;

public class Main {
    record Job(String name, int priority, long arrivedAt) {
        long dueAt() {
            return arrivedAt + switch (priority) { case 1 -> 1; case 2 -> 10; default -> 60; };
        }
    }
    public static void main(String[] args) {
        PriorityQueue<Job> queue = new PriorityQueue<>(
                Comparator.comparingLong(Job::dueAt).thenComparing(Job::name));
        queue.add(new Job("export", 3, 0));                 // due at minute 60
        queue.add(new Job("payment 1", 1, 5));
        queue.add(new Job("payment 2", 1, 58));             // due at minute 59
        queue.add(new Job("payment 3", 1, 70));
        while (!queue.isEmpty()) System.out.println(queue.poll().name());
    }
}
```
```text
payment 1
payment 2
export
payment 3
```

### Remember
- Strict priority can starve low levels.
- Use a fixed due time, not a changing age, in the comparator.
- Measure the waiting time for each priority.

### Common wrong answers
- "Raise the priority field of old jobs from time to time." Changing elements inside the heap breaks it. You would have to rebuild the queue.
- "Add more priority levels." This makes starvation more likely, not less.

### Follow-ups
- **What if all users mark their jobs as urgent?** Then the priority has no meaning. Derive it from facts, or limit the number of urgent jobs for each customer.
- **What is priority inversion?** An important task waits for a lock held by an unimportant one. A queue cannot solve this. Shorter lock times can.

## Finding the 10 largest of 50 million orders runs out of memory. What do you suggest?
id: scenario-top-k-memory
level: intermediate
type: scenario

A nightly job reads all orders from a file, adds them to an `ArrayList`, sorts the list by amount and writes the first 10 to a report. With 50 million orders it fails with an `OutOfMemoryError`.

### Short answer
Nothing requires all orders in memory. I would read the file line by line and keep a min-heap with only 10 orders. The smallest of the current top 10 is at the head. If a new order is larger, it replaces the head, otherwise it is ignored. This needs memory for 10 orders and O(n log 10) time.

### Explanation
The choice of a **min**-heap for the **largest** elements surprises many people. The question for every new order is: "Is it better than the worst of my current ten?" The worst one must be quickly available, so it must be at the head.

For most orders, one comparison with the head is enough. The heap changes only when an order really enters the top 10. In random data this becomes rare very soon.

Before writing code, I would ask whether the data comes from a database. Then `ORDER BY amount DESC LIMIT 10` is the better solution, and with an index on the amount the database reads only ten rows.

Other points for a complete solution:

- Read as a stream, for example with `Files.lines` in a try-with-resources block or a `BufferedReader`.
- Define what happens with equal amounts, so that the report is the same in each run. Here the smaller order number wins.
- If the work is split over several threads or machines, each part calculates its own top 10. Combine these small results in a last step.

### Example
```java run
import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Main {
    record Order(int id, long cents) {}

    static List<Order> largest(Stream<Order> orders, int k) {
        Comparator<Order> weakestFirst = Comparator.comparingLong(Order::cents)
                .thenComparing(Order::id, Comparator.reverseOrder());
        PriorityQueue<Order> top = new PriorityQueue<>(k, weakestFirst);
        orders.forEach(o -> {
            if (top.size() < k) {
                top.add(o);
            } else if (weakestFirst.compare(o, top.peek()) > 0) {
                top.poll();
                top.add(o);
            }
        });
        List<Order> result = new ArrayList<>(top);
        result.sort(weakestFirst.reversed());
        return result;
    }
    public static void main(String[] args) {
        Stream<Order> orders = IntStream.rangeClosed(1, 1_000_000).mapToObj(i -> new Order(i, i % 1_000));
        System.out.println(largest(orders, 3));
    }
}
```
```text
[Order[id=999, cents=999], Order[id=1999, cents=999], Order[id=2999, cents=999]]
```

### Remember
- K largest: min-heap of size K.
- Memory O(K), time O(n log K).
- Let the database do it if the data is there.

### Common wrong answers
- "Use a max-heap with all orders and call poll ten times." It works for small data, but it still holds 50 million orders in memory.
- "stream.sorted().limit(10) is lazy and saves memory." `sorted` must first collect all elements.

### Follow-ups
- **What if K is 1 million?** The heap still works if a million orders fit into memory. Otherwise sort parts of the file and merge them.
- **Is there a method without a heap?** Yes, quickselect finds the K largest in O(n) on average, but it needs all elements in memory.

## Return the K most frequent products with a PriorityQueue
id: coding-top-k-frequent
level: intermediate
type: coding

Given a list of sold product names and a number `k`, return the `k` most frequent names, the most frequent first. If two products were sold equally often, the name that comes first in the alphabet wins.

- Input: `[tea, milk, tea, rice, milk, tea]`, `k = 2`. Output: `[tea, milk]`
- Input: `[b, a, c]`, `k = 2`. Output: `[a, b]`

The solution should be faster than sorting all different products when `k` is small.

### Short answer
First I count with a map. Then I go through the entries and keep a heap with at most `k` of them, where the weakest entry is at the head. When the heap has more than `k` entries, I remove the head. At the end I empty the heap and reverse the result. The time is O(n + m log k) for m different products.

### Explanation
The comparator must describe "weaker": fewer sales first, and for equal sales the name **later** in the alphabet first, because that one should be removed. The direction of the second criterion is the most common mistake here.

`poll` returns the weakest first, so the result must be reversed. Using `addFirst` on a linked list or a deque does this without an additional step.

The simple alternative is to sort all m entries, which costs O(m log m). For a few thousand products the difference does not matter, and the version with `stream().sorted(...).limit(k)` is easier to read. The heap wins when m is large and k is small. Say this in the interview: it shows that you weigh complexity against readability.

### Solution
```java run
import java.util.*;

public class Main {
    static List<String> mostFrequent(List<String> sold, int k) {
        Map<String, Integer> counts = new HashMap<>();
        for (String name : sold) counts.merge(name, 1, Integer::sum);

        Comparator<Map.Entry<String, Integer>> weakestFirst =
                Map.Entry.<String, Integer>comparingByValue()
                        .thenComparing(Map.Entry.comparingByKey(Comparator.reverseOrder()));
        PriorityQueue<Map.Entry<String, Integer>> top = new PriorityQueue<>(weakestFirst);
        for (var entry : counts.entrySet()) {
            top.add(entry);
            if (top.size() > k) top.poll();
        }
        List<String> result = new ArrayList<>();
        while (!top.isEmpty()) result.add(top.poll().getKey());
        return result.reversed();
    }

    public static void main(String[] args) {
        System.out.println(mostFrequent(List.of("tea", "milk", "tea", "rice", "milk", "tea"), 2));
        System.out.println(mostFrequent(List.of("b", "a", "c"), 2));
        System.out.println(mostFrequent(List.of("a"), 5));
    }
}
```
```text
[tea, milk]
[a, b]
[a]
```

Time O(n + m log k), memory O(m) for the map. `List.reversed()` exists since Java 21. In older versions, use `Collections.reverse`.

### Remember
- Count first, then select.
- The head of the heap is the candidate for removal.
- Define what happens for ties.

### Common wrong answers
- "The heap must have the most frequent element at the head." Then you could not quickly remove the weakest one.
- "Iterate over the heap to build the result." The iteration order is not sorted. Use `poll`.

### Follow-ups
- **Can it be done in O(n)?** Yes, with bucket sort: a frequency is at most n, so use an array of lists with the frequency as index. Ties by name would still need sorting.
- **How do you handle an endless stream of sales?** Exact counts need memory for each product. Approximate structures such as a count-min sketch limit the memory.

## Merge K sorted lists into one sorted list with a PriorityQueue
id: coding-merge-k-sorted
level: advanced
type: coding

Several servers write log files, each sorted by time. Given `k` sorted lists of numbers, return one sorted list with all elements. Lists can be empty.

- Input: `[[1, 4, 9], [2, 4], [], [3]]`. Output: `[1, 2, 3, 4, 4, 9]`
- Input: `[]`. Output: `[]`

`n` is the total number of elements. The solution should be better than O(n × k).

### Short answer
The heap holds one entry for each list: its next element. I take the smallest entry, add it to the result, and insert the next element of the same list. The heap never has more than `k` entries, so the time is O(n log k). This also works for files that do not fit into memory.

### Explanation
The smallest remaining element must be the first remaining element of one of the lists. So only `k` candidates exist at any time. Comparing all of them for each output costs O(n × k). The heap reduces it to O(n log k).

I store an `Iterator` together with the current value. This has two advantages: there is no index arithmetic, and the same code works for any source that can be read step by step, such as open files. This is the merge phase of *external sorting*, which sorts data that is larger than memory.

Alternatives are worth a sentence. Merging the lists in pairs, like in merge sort, also takes O(n log k). Putting everything into one list and calling `sort` takes O(n log n) in theory. In practice it is surprisingly good, because TimSort finds the sorted parts and merges them. For lists in memory, this one-line solution may be the best in real code.

### Solution
```java run
import java.util.*;

public class Main {
    static final class Source implements Comparable<Source> {
        int value;
        final Iterator<Integer> rest;
        Source(Iterator<Integer> it) { value = it.next(); rest = it; }
        @Override public int compareTo(Source o) { return Integer.compare(value, o.value); }
    }

    static List<Integer> merge(List<List<Integer>> lists) {
        PriorityQueue<Source> heads = new PriorityQueue<>();
        for (List<Integer> list : lists) {
            if (!list.isEmpty()) heads.add(new Source(list.iterator()));
        }
        List<Integer> result = new ArrayList<>();
        while (!heads.isEmpty()) {
            Source smallest = heads.poll();
            result.add(smallest.value);
            if (smallest.rest.hasNext()) {
                smallest.value = smallest.rest.next();   // safe, it is outside the heap now
                heads.add(smallest);
            }
        }
        return result;
    }

    public static void main(String[] args) {
        System.out.println(merge(List.of(List.of(1, 4, 9), List.of(2, 4), List.of(), List.of(3))));
        System.out.println(merge(List.of()));
    }
}
```
```text
[1, 2, 3, 4, 4, 9]
[]
```

Time O(n log k). Memory O(k) for the heap, plus the result.

### Remember
- One candidate for each list in the heap.
- After taking an element, insert its successor from the same list.
- Change an entry only while it is outside the heap.

### Common wrong answers
- "Put all n elements into the heap." It is correct, but it takes O(n log n) time and O(n) memory and ignores that the lists are sorted.
- "Merge the first two lists, then the third, and so on." The first elements are copied again and again, which costs O(n × k).

### Follow-ups
- **How do you keep the merge stable?** Give each source the number of its list, and use it as the second criterion.
- **How do you remove duplicates while merging?** Compare each value with the last one in the result and skip it if they are equal.

## Calculate the median of a growing stream of numbers with two heaps
id: coding-running-median
level: advanced
type: coding

A dashboard shows the median response time after every new measurement. Write a class with `add(int value)` and `double median()`.

The median is the middle value of the sorted numbers. For an even count, it is the average of the two middle values.

- `add(5)` gives the median 5.0
- `add(2)` gives 3.5
- `add(9)` gives 5.0
- `add(4)` gives 4.5

`add` should take O(log n), and `median` O(1).

### Short answer
I split the numbers into a lower and an upper half. The lower half is a max-heap, the upper half a min-heap, so the two middle values are always at the heads. After each insert I keep the sizes equal, or let the lower half have one more. The median is the head of the lower half, or the average of both heads.

### Explanation
Two rules must always hold:

1. Every number in the lower half is less than or equal to every number in the upper half.
2. The lower half has the same number of elements as the upper half, or exactly one more.

A simple way to keep the first rule is to send each number through both heaps: insert it into the lower half, then move the largest of the lower half to the upper half. If the upper half is now larger, move its smallest back. There are no special cases for empty heaps.

Take care with the average. `(a + b) / 2.0` can overflow, because the sum is calculated as `int` first. Convert one value to `long` or `double` before adding.

If old values must leave, as in "the median of the last 5 minutes", the heaps are less suitable, because removing any element is O(n). Use lazy deletion, or two `TreeSet`s with an index in the comparator. For monitoring with large amounts of data, approximate structures such as histograms are the usual choice.

### Solution
```java run
import java.util.Comparator;
import java.util.PriorityQueue;

public class Main {
    static final class RunningMedian {
        private final PriorityQueue<Integer> lower = new PriorityQueue<>(Comparator.reverseOrder());
        private final PriorityQueue<Integer> upper = new PriorityQueue<>();

        void add(int value) {
            lower.add(value);
            upper.add(lower.poll());
            if (upper.size() > lower.size()) lower.add(upper.poll());
        }
        double median() {
            if (lower.isEmpty()) throw new IllegalStateException("no values yet");
            if (lower.size() > upper.size()) return lower.peek();
            return ((long) lower.peek() + upper.peek()) / 2.0;
        }
    }

    public static void main(String[] args) {
        RunningMedian m = new RunningMedian();
        for (int value : new int[] {5, 2, 9, 4}) {
            m.add(value);
            System.out.println("add " + value + " -> " + m.median());
        }
        RunningMedian large = new RunningMedian();
        large.add(Integer.MAX_VALUE);
        large.add(Integer.MAX_VALUE);
        System.out.println(large.median() == Integer.MAX_VALUE);
    }
}
```
```text
add 5 -> 5.0
add 2 -> 3.5
add 9 -> 5.0
add 4 -> 4.5
true
```

`add` does at most three inserts and two removals, each O(log n). `median` takes O(1). The memory is O(n).

### Remember
- Max-heap for the lower half, min-heap for the upper half.
- Pass each value through both heaps, then balance the sizes.
- Avoid the overflow in the average.

### Common wrong answers
- "Keep a sorted ArrayList and insert with binary search." Finding the place is O(log n), but moving the elements is O(n).
- "One heap is enough, the median is in the middle of the array." The array of a heap is not sorted, so its middle has no meaning.

### Follow-ups
- **How do you get the 95th percentile instead?** Change the size rule, so that the lower heap holds 95% of the elements.
- **What if all values are between 0 and 1,000?** Count how often each value occurs in an array with 1,001 cells. `add` is O(1), and the median is found by walking through the counts.
