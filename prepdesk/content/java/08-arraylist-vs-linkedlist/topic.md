---
title: ArrayList vs LinkedList
day: 3
minutes: 45
summary: Explain how both lists store their elements, what each operation really costs, and why ArrayList is almost always the right choice.
---
## In simple words

Both classes implement `List`: an ordered collection in which each element has a position. They store the elements in different ways.

An `ArrayList` is like a row of numbered seats in a theater. You can walk directly to seat 57. But if someone must sit between seats 3 and 4, everybody after seat 3 has to move one seat.

A `LinkedList` is like a treasure hunt. Each note contains one item and tells you where the next note is. Adding a note between two others is easy if you already stand there. But to reach note 57, you must follow all the notes before it.

In real programs, reading and adding at the end are the most common operations. `ArrayList` is very good at both. That is why it is the normal choice.

## In detail

`ArrayList` keeps references to the elements in one array. `LinkedList` creates a small object, a **node**, for each element. The node refers to the element, to the next node and to the previous node.

| Operation | `ArrayList` | `LinkedList` |
|---|---|---|
| `get(i)`, `set(i, x)` | O(1) | O(n), walks from the nearer end |
| `add(x)` at the end | O(1) amortized | O(1) |
| `add(0, x)`, `remove(0)` | O(n), moves all elements | O(1) |
| `add(i, x)`, `remove(i)` in the middle | O(n), moves the elements after it | O(n), must find the position first |
| `contains(x)`, `indexOf(x)` | O(n) | O(n) |
| `remove()` on the iterator | O(n), moves the elements after it | O(1) |
| Memory for each element | One reference, plus unused space | One node with three references |

Both allow `null` and duplicates, keep the insertion order, and are not safe for several threads.

`LinkedList` also implements `Deque`, so it can be used as a queue or a stack. For this purpose `ArrayDeque` is usually better, because it stores its elements in an array too.

### Views and fixed lists

Not every `List` is an `ArrayList`. These lists look similar but behave differently:

| Expression | `set` | `add`, `remove` | `null` | Linked to the source |
|---|---|---|---|---|
| `new ArrayList<>(source)` | Yes | Yes | Yes | No |
| `Arrays.asList(array)` | Yes | No | Yes | Yes, writes into the array |
| `List.of(a, b)` | No | No | No | No |
| `List.copyOf(source)` | No | No | No | No |
| `Collections.unmodifiableList(source)` | No | No | Yes | Yes, shows later changes |
| `source.subList(1, 3)` | Yes | Yes | Yes | Yes, in both directions |
| `stream.toList()` | No | No | Yes | No |

The row for `subList` describes the view of an `ArrayList`.

## Internal working

### How ArrayList stores and grows

```diagram cells An ArrayList with size 3 and capacity 10
index | 0 | 1 | 2 | 3 | … | 9
elementData | "pen" | "cup" | *"book"* | empty | … | empty
```

The **size** is the number of elements. The **capacity** is the length of the array.

- `new ArrayList<>()` uses a shared empty array. The first `add` creates an array of 10.
- When the array is full, a new array is created with about 1.5 times the length: `old + (old >> 1)`. The references are copied.
- With the default start, the capacities are 10, 15, 22, 33, 49, 73, 109 and so on.
- Removing elements never makes the array smaller. `trimToSize()` does this on request.

```diagram flow Adding to a full ArrayList
array is full -> new array, 1.5 times as long -> copy the references -> store the new element
```

### Why adding is still O(1)

A single `add` that grows the array costs O(n). But after growing from n to 1.5 n, the next n/2 calls need no copy. If you spread the copy over these calls, each one pays a small constant amount. This is called **amortized** constant time.

### How LinkedList finds a position

```diagram flow Nodes of a LinkedList
first -> "pen" -> "cup" -> "book" -> null
last -> "book"
```

Each node also refers to the previous one. `get(i)` starts at the end that is nearer. In the worst case it follows n/2 references. No index table helps.

### Memory and the processor cache

On a usual 64-bit JVM with compressed references, a slot in the array takes 4 bytes. A `LinkedList` node takes 24 bytes: 12 for the object header and 4 for each of the three references.

The time difference is often larger than these numbers suggest. The processor loads memory in blocks, usually 64 bytes. One block holds 16 references of an array, and the hardware can load the next blocks in advance. Nodes may be spread over the heap. Then each step can mean waiting for main memory. So two operations that are both O(n) can have very different speed.

### Fail-fast iterators

Both lists count structural changes in a field `modCount`. An iterator remembers the value at its start. If the list changes in another way during the iteration, `next()` throws a `ConcurrentModificationException`. This helps to find bugs, but it is not guaranteed.

## Real-world examples

- **Rows from a database.** Read once, append, iterate. `ArrayList`, with a known size if possible.
- **Lines of an order in a web response.** `ArrayList` for building, `List.copyOf` for sharing.
- **Work queue inside one thread.** `ArrayDeque`, not `LinkedList` and not `ArrayList` with `remove(0)`.
- **Listeners of an event source.** Often read, rarely changed: `CopyOnWriteArrayList`.
- **Pages of a result.** `subList(from, to)` shows one page without a copy.
- **An editor with a cursor.** A `ListIterator` on a `LinkedList` inserts at the cursor in O(1). This is one of the few good cases, and real editors use more special structures.

## Code walkthrough

The program cleans a list of order amounts in several ways and shows typical surprises.

```java run
import java.util.ArrayList;
import java.util.Arrays;
import java.util.ConcurrentModificationException;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<Integer> amounts = new ArrayList<>(List.of(50, 5, 70, 5, 90));

        amounts.remove(1);
        System.out.println(amounts);
        amounts.remove(Integer.valueOf(5));
        System.out.println(amounts);

        try {
            for (Integer amount : amounts) {
                if (amount == 50) amounts.remove(amount);
            }
        } catch (ConcurrentModificationException e) {
            System.out.println("changed during iteration, now " + amounts);
        }

        amounts.removeIf(amount -> amount > 80);
        System.out.println(amounts);

        amounts.addAll(List.of(10, 20, 30));
        List<Integer> middle = amounts.subList(1, 3);
        middle.replaceAll(amount -> amount * 2);
        System.out.println(amounts + " " + middle);
        middle.clear();
        System.out.println(amounts);

        Integer[] array = {3, 1, 2};
        List<Integer> view = Arrays.asList(array);
        view.sort(null);
        System.out.println(array[0] + " " + view);
    }
}
```

```text
[50, 70, 5, 90]
[50, 70, 90]
changed during iteration, now [70, 90]
[70]
[70, 20, 40, 30] [20, 40]
[70, 30]
1 [1, 2, 3]
```

1. `remove(1)` gets an `int`, so it removes the element at **index** 1.
2. `remove(Integer.valueOf(5))` gets an object, so it removes the first **element** that equals 5.
3. The loop removes through the list and not through its iterator. The element is gone, and the next step of the iterator notices the change.
4. `removeIf` is the right tool. It goes through the array once.
5. `subList` is a view. Changing its elements changes the original list.
6. `clear()` on the view removes exactly this range from the original.
7. `Arrays.asList` writes through to the array, so sorting the list sorts the array.

## Advantages and disadvantages

| | Advantages | Disadvantages |
|---|---|---|
| `ArrayList` | Direct access by index. Compact memory. Fast iteration. Fast `add` at the end | Inserting or removing near the start moves many elements. Growing copies the array. Unused capacity stays |
| `LinkedList` | O(1) at both ends. O(1) insert and remove at an iterator position. No copy when it grows | Slow access by index. Much more memory. Many small objects for the garbage collector. Slow iteration for large lists |

## Comparison

| | `ArrayList` | `LinkedList` | `ArrayDeque` | `CopyOnWriteArrayList` |
|---|---|---|---|---|
| Inside | Growing array | Nodes with two links | Circular array | Array that is replaced on each write |
| `get(i)` | O(1) | O(n) | Not offered | O(1) |
| Add at the end | O(1) amortized | O(1) | O(1) amortized | O(n) |
| Add at the start | O(n) | O(1) | O(1) amortized | O(n) |
| `null` elements | Yes | Yes | No | Yes |
| `RandomAccess` | Yes | No | No | Yes |
| Several threads | No | No | No | Yes |
| Iterator | Fail-fast | Fail-fast | Weaker checks | Snapshot, never throws `ConcurrentModificationException` |
| Use it for | The default | Rare cases with a `ListIterator` | Queues and stacks | Many reads, very few writes |

## Common mistakes

- **Choosing `LinkedList` because "we insert often".** Finding the position is O(n). Only inserts at the ends or at an iterator are cheap.
- **Calling `get(i)` in a loop over a `LinkedList`.** The whole loop becomes O(n²). Use the enhanced `for` loop.
- **Removing elements inside an enhanced `for` loop.** Use `removeIf` or the iterator's `remove`.
- **Mixing up `remove(int)` and `remove(Object)`.** For a `List<Integer>`, `list.remove(5)` means index 5.
- **Expecting `Arrays.asList` to return a normal list.** `add` and `remove` throw `UnsupportedOperationException`.
- **Passing `int[]` to `Arrays.asList`.** You get a list with one element, the array.
- **Keeping a small `subList` of a huge list.** The view keeps the whole list in memory. Copy it with `new ArrayList<>(view)`.
- **Using an `ArrayList` as a queue with `remove(0)`.** Each call moves all remaining elements.

## Best practices

1. Use `ArrayList` as the default. Change only for a reason that you have measured.
2. Declare variables, parameters and return types as `List`.
3. If you know the size, pass it: `new ArrayList<>(rows)`. This avoids copies while the list grows.
4. Use `ArrayDeque` for queues and stacks.
5. Remove with `removeIf`. Change all elements with `replaceAll`.
6. Return `List.copyOf(list)` or an unmodifiable view, so callers cannot change your state.
7. Do not write code for "any list" with `get(i)`. Iterate instead.
8. Use `getFirst()`, `getLast()` and `reversed()` since Java 21.

## Production scenarios

### A nightly job gets slower every month

The job reads rows into a `LinkedList` and later calls `rows.get(i)` in a loop. The number of rows doubled, and the time became four times as long. Thread dumps show `LinkedList.node`. This is typical for O(n²). The fix is one line: collect into an `ArrayList`. In addition, replace the index loop with an iteration, so that the list type does not matter.

### The heap is full, but the lists are short

A heap dump shows large `Object[]` arrays inside `ArrayList` objects with few elements. The lists were huge during an import and were then reduced with `clear()`. The capacity stays. Create a new list for each import, or call `trimToSize()` if the list lives long.

### A listener disappears or an exception appears at random

One thread sends events to an `ArrayList` of listeners while another thread registers a new one. Sometimes a `ConcurrentModificationException` appears, and sometimes a registration is lost. `CopyOnWriteArrayList` fits here: sending iterates over a stable snapshot, and registrations are rare.

## Quick revision

- `ArrayList`: one array, `get` O(1), `add` at the end O(1) amortized.
- Starts with 10 on the first `add`, grows by about 50%, never shrinks alone.
- `LinkedList`: nodes with two links, `get` O(n), ends O(1).
- Middle insert is O(n) for both. The array is usually faster because of the cache.
- `modCount` makes iterators fail-fast. Use `removeIf` or `Iterator.remove`.
- `remove(int)` is an index, `remove(Object)` is an element.
- `Arrays.asList`: fixed size, writes into the array. `List.of`: unmodifiable, no `null`.
- `subList` is a view and keeps the parent alive.
- Queue or stack: `ArrayDeque`. Many readers, few writers: `CopyOnWriteArrayList`.
