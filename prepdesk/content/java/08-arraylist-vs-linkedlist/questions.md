## What is the difference between ArrayList and LinkedList?
id: arraylist-vs-linkedlist
level: basic
type: concept

### Short answer
An ArrayList stores references in one growing array, so access by index is O(1). A LinkedList has a node for each element with links to both neighbors, so it is O(1) at both ends but O(n) by index. ArrayList is the default, because it uses less memory and is faster for nearly all real tasks.

### Explanation
A good answer compares operations and not only structures:

- **Read by index:** O(1) against O(n).
- **Add at the end:** cheap in both. ArrayList sometimes copies its array, but on average the cost is constant.
- **Add or remove at the start:** O(n) in an ArrayList, O(1) in a LinkedList.
- **Insert in the middle:** O(n) in both. One moves elements, the other searches the position.
- **Memory:** one reference for each slot against one object with three references for each element.

Then give your recommendation. Many candidates stop at "LinkedList is better for inserts". This is true only at the ends or at the position of an iterator. And for work at the ends, `ArrayDeque` is normally the better class.

### Example
```java run
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class Main {
    static String edit(List<String> cart) {
        cart.add("pen");
        cart.add("cup");
        cart.add(1, "book");
        cart.remove("pen");
        return cart + " " + cart.get(0);
    }

    public static void main(String[] args) {
        System.out.println(edit(new ArrayList<>()));
        System.out.println(edit(new LinkedList<>()));
        System.out.println(new ArrayList<>(List.of(1, 2)).equals(new LinkedList<>(List.of(1, 2))));
    }
}
```
```text
[book, cup] book
[book, cup] book
true
```

The behavior is the same. Only the costs differ.

### Remember
- ArrayList = array, LinkedList = nodes with two links.
- Default: ArrayList. Queue or stack: ArrayDeque.
- Two lists are equal if they have equal elements in the same order, whatever their class.

### Common wrong answers
- "LinkedList is faster for all inserts." It must first walk to the position.
- "ArrayList has a fixed size." The array inside is replaced by a larger one when needed.

### Follow-ups
- **What does LinkedList offer that ArrayList does not?** It implements `Deque`, with methods such as `offerFirst` and `pollLast`.
- **When would you really use a LinkedList?** When you go through a long list with a `ListIterator` and insert or remove many elements on the way. This is rare.

## How does an ArrayList grow?
id: arraylist-growth
level: basic
type: concept

### Short answer
When the internal array is full, the list creates a new array that is about 50% longer and copies the references. A list from `new ArrayList<>()` gets its first array with 10 slots at the first `add`. The array never becomes smaller by itself.

### Explanation
Distinguish **size**, the number of elements, from **capacity**, the length of the array. `size()` returns the first. There is no public method for the second.

The new length is `old + (old >> 1)`. If `addAll` brings more elements than this, the array grows to the needed length at once.

The constructors differ in a detail:

- `new ArrayList<>()` starts with a shared empty array, so an unused list costs little. It jumps to 10.
- `new ArrayList<>(0)` also starts empty, but then grows in tiny steps: 1, 2, 3, 4, 6, 9.
- `new ArrayList<>(500)` creates the array of 500 at once.
- `new ArrayList<>(collection)` creates an array that fits exactly. The next `add` must already grow.

During the copy, both arrays exist. For very large lists this short peak in memory can matter.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        int capacity = 10, copies = 0, copied = 0;
        StringBuilder steps = new StringBuilder("10");
        for (int size = 0; size < 100; size++) {
            if (size == capacity) {
                copied += capacity;
                copies++;
                capacity += capacity >> 1;
                steps.append(' ').append(capacity);
            }
        }
        System.out.println(steps);
        System.out.println(copies + " copies, " + copied + " references moved for 100 elements");
    }
}
```
```text
10 15 22 33 49 73 109
6 copies, 202 references moved for 100 elements
```

The program repeats the rule of the JDK. It does not read the real array.

### Remember
- First array: 10, created at the first `add`.
- Growth factor: about 1.5.
- Shrinking only with `trimToSize()`.

### Common wrong answers
- "It doubles." `HashMap` doubles, and the old `Vector` doubles by default. ArrayList grows by half.
- "The elements are copied." Only the references are copied. The objects stay where they are.

### Follow-ups
- **When do you set the capacity?** When the size is known or can be estimated well, for example from the size of a source list.
- **What is `ensureCapacity`?** It grows the array in advance, before many single `add` calls.

## What is the difference between Arrays.asList and List.of?
id: aslist-vs-listof
level: basic
type: concept

### Short answer
`Arrays.asList` returns a fixed-size view of an array: you can replace elements, but not add or remove them. `List.of`, since Java 9, returns an unmodifiable list, which allows no change at all and no `null`. If I need a normal list, I pass either of them to `new ArrayList<>(...)`.

### Explanation
The view of `Arrays.asList` works in both directions. `list.set(0, x)` changes the array, and a change in the array appears in the list. When you pass single values, the compiler creates the array for you, and nobody else sees it.

`List.of` is stricter:

- `null` as an element throws a `NullPointerException`. Even `contains(null)` throws.
- Every change throws an `UnsupportedOperationException`.
- The class may be a special small one without an array for one or two elements.

"Unmodifiable" does not mean that the elements are frozen. A mutable object in the list can still change.

`Stream.toList()`, since Java 16, also returns an unmodifiable list, but it allows `null`. `Collectors.toList()` makes no promise about the type or whether the list can be changed.

### Example
```java run
import java.util.Arrays;
import java.util.List;

public class Main {
    static void tryIt(String name, Runnable action) {
        try {
            action.run();
            System.out.println(name + ": ok");
        } catch (RuntimeException e) {
            System.out.println(name + ": " + e.getClass().getSimpleName());
        }
    }

    public static void main(String[] args) {
        String[] array = {"b", "a"};
        List<String> view = Arrays.asList(array);
        List<String> fixed = List.of("b", "a");
        tryIt("asList set", () -> view.set(0, "z"));
        tryIt("asList add", () -> view.add("c"));
        tryIt("List.of set", () -> fixed.set(0, "z"));
        tryIt("List.of contains null", () -> fixed.contains(null));
        System.out.println(array[0]);
    }
}
```
```text
asList set: ok
asList add: UnsupportedOperationException
List.of set: UnsupportedOperationException
List.of contains null: NullPointerException
z
```

### Remember
- `asList`: fixed size, writes into the array, `null` allowed.
- `List.of`: no change, no `null`.
- `new ArrayList<>(...)` gives an independent list.

### Common wrong answers
- "`Arrays.asList` returns a `java.util.ArrayList`." It returns a private class with the same simple name.
- "`Arrays.asList` is immutable." `set` and `sort` work.

### Follow-ups
- **What does `List.copyOf` do for a list that is already unmodifiable?** If it comes from `List.of` or `List.copyOf`, it normally returns the same object.
- **How do you turn an `int[]` into a list?** `Arrays.stream(numbers).boxed().toList()`.

## What does amortized O(1) mean for ArrayList.add?
id: amortized-add
level: intermediate
type: concept

### Short answer
A single `add` can cost O(n), because the array may be full and must be copied. But this happens so rarely that the average over many calls is constant. Amortized O(1) is a statement about the whole sequence of calls, not about each one.

### Explanation
After the array has grown from n to 1.5 n, the next n/2 calls are cheap. The next copy moves 1.5 n references. If these n/2 calls share this cost, each pays for about three moves. This number does not grow with n, so the average is O(1).

The important part is the **factor**. If the array grew by a fixed amount, for example 10 slots each time, then n calls would need n/10 copies with an average length of n/2. That is O(n²) in total.

Amortized is not the same as "average case". The average case depends on random input. The amortized cost is guaranteed for every sequence of calls that adds at the end.

For systems with strict response times, the single slow call can still matter. A list with 50 million references copies about 200 MB at the moment it grows, if a reference takes 4 bytes. Set the capacity in advance, or use several smaller blocks.

### Example
```java run
public class Main {
    static long moves(int n, boolean byFactor) {
        long moves = 0;
        int capacity = 10;
        for (int size = 0; size < n; size++) {
            if (size == capacity) {
                moves += capacity;
                capacity += byFactor ? capacity >> 1 : 10;
            }
        }
        return moves;
    }

    public static void main(String[] args) {
        for (int n : new int[] {1_000, 10_000, 100_000}) {
            System.out.println(n + ": " + moves(n, true) + " or " + moves(n, false));
        }
    }
}
```
```text
1000: 2456 or 49500
10000: 28096 or 4995000
100000: 213413 or 499950000
```

With a factor, the moves stay at about two to three times n. With fixed steps, ten times more elements need a hundred times more moves.

### Remember
- Rare expensive calls, shared by many cheap ones.
- It needs growth by a factor, not by a constant.
- One single call can still be slow.

### Common wrong answers
- "`add` is O(n), because it may copy." This is the worst case of one call and not the cost of a sequence.
- "Amortized means probably." No probability is involved.

### Follow-ups
- **What does a larger factor change?** Fewer copies, but more unused memory. A factor of 1.5 wastes at most about a third of the array after it grows.
- **Is `add(0, x)` also amortized O(1)?** No. It moves all elements every time.

## Is inserting into the middle of a LinkedList O(1)?
id: middle-insert
level: intermediate
type: tricky

### Short answer
Only if you already have the position, which means through a `ListIterator`. `list.add(index, x)` must first walk to the index, and that is O(n). An ArrayList is also O(n) here, but it moves the references as one block, which is usually much faster than following links.

### Explanation
Textbooks say: "Insert in a linked list is O(1)". They mean the change of the links **after** you have found the node. The Java API does not give you nodes. It gives you an index or an iterator.

Compare the two O(n) operations:

- LinkedList follows up to n/2 references. Each step depends on the one before and may wait for main memory.
- ArrayList calls `System.arraycopy` once. It moves one block of memory, which the processor can do very efficiently.

So for one insert, ArrayList often wins even in the middle.

The good case for a LinkedList looks like this: you walk through the list once and change many positions on the way. With an iterator the whole pass is O(n). In an ArrayList, each insert moves the rest, so the pass is O(n²). But there is a third way that beats both in most cases: build a **new** ArrayList during the pass. This is O(n) with compact memory.

### Example
```java run
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;

public class Main {
    static void insertInPlace(LinkedList<String> stops) {
        ListIterator<String> it = stops.listIterator();
        while (it.hasNext()) {
            if (it.next().startsWith("Hub")) it.add("Break");
        }
    }
    static List<String> buildNew(List<String> stops) {
        List<String> result = new ArrayList<>(stops.size() + 8);
        for (String stop : stops) {
            result.add(stop);
            if (stop.startsWith("Hub")) result.add("Break");
        }
        return result;
    }

    public static void main(String[] args) {
        List<String> route = List.of("Shop 1", "Hub A", "Shop 2", "Hub B");
        LinkedList<String> linked = new LinkedList<>(route);
        insertInPlace(linked);
        System.out.println(linked);
        System.out.println(buildNew(route).equals(linked));
    }
}
```
```text
[Shop 1, Hub A, Break, Shop 2, Hub B, Break]
true
```

### Remember
- Changing the links is O(1). Finding the node is O(n).
- Only a `ListIterator` keeps a position.
- Building a new list is often the best solution.

### Common wrong answers
- "Yes, a linked list never moves elements." It moves nothing, but it searches.
- "Then both are equally fast, because both are O(n)." Big O hides the constant, and here it differs a lot.

### Follow-ups
- **What does `it.add` do with the next call of `it.next()`?** The new element is placed before the next one and is not returned by `next()`.
- **How would you prove the difference?** With a benchmark tool such as JMH and realistic sizes, not with a simple loop and `System.nanoTime()`.

## What are fail-fast iterators, and how does modCount work?
id: fail-fast
level: intermediate
type: concept

### Short answer
Lists such as ArrayList count each structural change in a field called `modCount`. An iterator stores this number when it is created and compares it on each step. If the numbers differ, the list was changed in another way, and the iterator throws a `ConcurrentModificationException`.

### Explanation
A structural change is one that changes the size or the structure: `add`, `remove`, `clear`. Replacing an element with `set` is not a structural change, so `set` during an iteration is fine.

The name of the exception misleads many people. "Concurrent" does not mean that two threads are involved. The most common cause is one thread that removes elements in an enhanced `for` loop. The compiler turns this loop into iterator calls, and the removal goes past the iterator.

The check is a help for finding bugs, not a guarantee. It can fail to notice a change:

- `hasNext()` does not check. If the loop ends early, no exception appears.
- `modCount` is a normal field. With several threads, a change may be seen late or never.

So never catch this exception to continue the work, and never use it as protection between threads.

### Example
```java run
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<String> orders = new ArrayList<>(List.of("A1", "A2", "A3"));
        Iterator<String> it = orders.iterator();
        it.next();
        orders.set(1, "B2");
        System.out.println(it.next());
        orders.add("A4");
        try {
            it.next();
        } catch (ConcurrentModificationException e) {
            System.out.println("list has " + orders.size() + " elements, iterator is not valid");
        }
    }
}
```
```text
B2
list has 4 elements, iterator is not valid
```

### Remember
- `add` and `remove` change `modCount`, `set` does not.
- One thread is enough to get the exception.
- It is a best-effort check.

### Common wrong answers
- "It happens only with several threads." Most cases have one thread.
- "Use `Collections.synchronizedList` to avoid it." The same loop still throws. The wrapper does not change the iteration.

### Follow-ups
- **Which collections have no such exception?** Concurrent ones. `CopyOnWriteArrayList` iterates over a snapshot, and `ConcurrentHashMap` is weakly consistent.
- **Why does `iterator.remove()` not throw it?** The iterator does the removal itself and then takes over the new `modCount`.

## How do you remove elements from a list while iterating?
id: remove-while-iterating
level: intermediate
type: concept

### Short answer
The best way is `list.removeIf(condition)`. If I need more logic in the loop, I use an explicit iterator and its `remove()` method. Calling `list.remove` inside an enhanced `for` loop is wrong and usually throws a `ConcurrentModificationException`.

### Explanation
Correctness is only half of the answer. The costs differ too:

| Way | ArrayList | LinkedList |
|---|---|---|
| `removeIf` | O(n) for all | O(n) for all |
| `iterator.remove()` for k elements | O(n · k) | O(n) |
| New list with the kept elements | O(n) | O(n) |

In an ArrayList, each single `remove` moves all following elements. If half of a million elements are removed one by one, this takes a very long time. `removeIf` first marks the elements to remove and then moves each kept element at most once.

A loop with an index also works if it goes **backwards**. Going forwards with `i++` skips the element after each removed one. It is a popular trap, because no exception appears.

Removing many elements given by a second list also has a trap. `list.removeAll(other)` calls `other.contains` for each element. If `other` is a list, this is O(n · m). Pass a `HashSet`.

### Example
```java run
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<Integer> source = List.of(5, 80, 90, 7);

        List<Integer> a = new ArrayList<>(source);
        a.removeIf(x -> x >= 80);

        List<Integer> b = new ArrayList<>(source);
        for (Iterator<Integer> it = b.iterator(); it.hasNext(); ) {
            if (it.next() >= 80) it.remove();
        }

        List<Integer> wrong = new ArrayList<>(source);
        for (int i = 0; i < wrong.size(); i++) {
            if (wrong.get(i) >= 80) wrong.remove(i);
        }
        System.out.println(a + " " + b + " " + wrong);
    }
}
```
```text
[5, 7] [5, 7] [5, 90, 7]
```

The last loop misses 90, because 90 moves to index 1 while `i` becomes 2.

### Remember
- First choice: `removeIf`.
- Forward index loops skip elements.
- Give `removeAll` a `HashSet`.

### Common wrong answers
- "Iterate over a copy and remove from the original." Correct, but it needs a copy, and `remove(Object)` searches each element again: O(n²).
- "Use a LinkedList when you remove often." `removeIf` on an ArrayList has the same O(n) and better memory use.

### Follow-ups
- **What does `removeIf` return?** `true` if at least one element was removed.
- **What happens if you call `it.remove()` twice after one `next()`?** An `IllegalStateException`.

## What does this program print? The integer overloads of List.remove
id: output-remove-overloads
level: basic
type: output

```java
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<Integer> numbers = new ArrayList<>(List.of(10, 20, 30, 1));
        numbers.remove(1);
        numbers.remove(Integer.valueOf(1));
        System.out.println(numbers);

        List<Character> letters = new ArrayList<>(List.of('a', 'b'));
        try {
            letters.remove('a');
        } catch (IndexOutOfBoundsException e) {
            System.out.println(e.getMessage());
        }
    }
}
```

### Short answer
It prints `[10, 30]` and then `Index 97 out of bounds for length 2`. `remove(1)` removes by index, so 20 disappears. `remove(Integer.valueOf(1))` removes the element 1. The `char` value `'a'` is widened to the `int` 97 and used as an index.

### Explanation
`List` has two methods with this name: `remove(int index)` and `remove(Object o)`. The compiler chooses in phases. First it looks for a method that fits **without boxing**. An `int` argument fits `remove(int)` exactly, so boxing to `Integer` is never tried.

The same happens with `char`. Widening from `char` to `int` is allowed in the first phase, so the index method wins again.

This is a design problem from the time when generics and boxing were added in Java 5. Before that, a call with an `int` could only mean an index.

The results differ as well: `remove(int)` returns the removed element, `remove(Object)` returns a `boolean`. In a review, look at every `remove` on a `List<Integer>`, `List<Short>` or `List<Character>`. To remove **all** occurrences, use `removeIf(x -> x == 1)`.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<Integer> numbers = new ArrayList<>(List.of(10, 20, 30, 1));
        numbers.remove(1);
        numbers.remove(Integer.valueOf(1));
        System.out.println(numbers);

        List<Character> letters = new ArrayList<>(List.of('a', 'b'));
        try {
            letters.remove('a');
        } catch (IndexOutOfBoundsException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
[10, 30]
Index 97 out of bounds for length 2
```

### Remember
- Primitive argument: index. Object argument: element.
- Overloads without boxing are tried first.
- `remove(Object)` removes only the first match.

### Common wrong answers
- "Java sees that the list holds Integer and removes the element." The element type does not influence this choice.
- "The char call does not compile." It compiles because of widening to `int`.

### Follow-ups
- **Is the problem the same for `Set<Integer>`?** No. A set has no index, so there is only `remove(Object)`.
- **What does `numbers.remove((Integer) 1)` do?** The cast boxes the value, so the element is removed.

## What does this program print? Removing the second-last element in a loop
id: output-second-last
level: intermediate
type: output

```java
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;

public class Main {
    static String removeInLoop(String target) {
        List<String> names = new ArrayList<>(List.of("Ann", "Bob", "Cid"));
        try {
            for (String name : names) {
                if (name.equals(target)) names.remove(name);
            }
            return names.toString();
        } catch (ConcurrentModificationException e) {
            return "exception, " + names;
        }
    }

    public static void main(String[] args) {
        System.out.println(removeInLoop("Ann"));
        System.out.println(removeInLoop("Bob"));
        System.out.println(removeInLoop("Cid"));
    }
}
```

### Short answer
It prints `exception, [Bob, Cid]`, then `[Ann, Cid]` without an exception, and then `exception, [Ann, Bob]`. Removing the second-last element makes the loop end early, so the check in `next()` never runs.

### Explanation
The loop calls `hasNext()` and then `next()`. In an ArrayList, `hasNext()` only compares the position of the iterator with the size. `next()` compares `modCount`.

- **Ann:** position 1, size 2. `hasNext()` is true, and `next()` finds the change.
- **Bob:** position 2, size 2. `hasNext()` is false. The loop ends as if everything were fine. `Cid` was never visited.
- **Cid:** position 3, size 2. The two numbers are different, so `hasNext()` returns true, and `next()` throws. This surprises most people, because the loop was finished in their mind.

The second case is the dangerous one. A test with three elements passes, but one element was silently skipped. In production, another list then throws the exception.

### Example
```java run
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;

public class Main {
    static String removeInLoop(String target) {
        List<String> names = new ArrayList<>(List.of("Ann", "Bob", "Cid"));
        try {
            for (String name : names) {
                if (name.equals(target)) names.remove(name);
            }
            return names.toString();
        } catch (ConcurrentModificationException e) {
            return "exception, " + names;
        }
    }

    public static void main(String[] args) {
        System.out.println(removeInLoop("Ann"));
        System.out.println(removeInLoop("Bob"));
        System.out.println(removeInLoop("Cid"));
    }
}
```
```text
exception, [Bob, Cid]
[Ann, Cid]
exception, [Ann, Bob]
```

### Remember
- `hasNext()` compares position and size, and `next()` checks `modCount`.
- No exception does not mean that the loop was right.
- The element is already removed when the exception appears.

### Common wrong answers
- "All three calls throw." The second-last element is the special case.
- "Removing the last element is safe, because the loop is over." The position is then greater than the size, and `hasNext()` returns true.

### Follow-ups
- **How do you write this correctly?** `names.removeIf(name -> name.equals(target))`.
- **What if you add `break` after the removal?** Then it is correct, because the iterator is not used again. This is fine for removing one element.

## How do you convert a list to an array, and why toArray(new String[0])?
id: to-array
level: intermediate
type: concept

### Short answer
`list.toArray()` returns an `Object[]`, and casting it to `String[]` fails at runtime. `list.toArray(new String[0])` returns a real `String[]`. Since Java 11, `list.toArray(String[]::new)` does the same and is easy to read. An empty array as argument is fine, there is no need for the exact size.

### Explanation
Generics are erased, so the list does not know its element type at runtime. The argument supplies the type of the array.

The rules for `toArray(T[] a)`:

- If the array is too small, a new one of the same type is created.
- If it is large enough, it is filled and returned. The slot directly after the last element is set to `null`. Later slots keep their old content.

Why pass a length of 0 and not `list.size()`? For a list that other threads change, the size may differ between the two calls. Then the array can contain `null` at the end. Also, the JVM does not need to fill a new array with zeros if it knows that the copy will overwrite it at once. So the short form is not slower.

A cast such as `(String[]) list.toArray()` compiles but throws a `ClassCastException` for an ArrayList. The compiler cannot know the real type of the returned array.

### Example
```java run
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<String> skus = new ArrayList<>(List.of("P1", "P2"));
        System.out.println(skus.toArray().getClass().getSimpleName());
        System.out.println(skus.toArray(String[]::new).getClass().getSimpleName());
        System.out.println(Arrays.toString(skus.toArray(new String[] {"a", "b", "c", "d"})));
        try {
            String[] wrong = (String[]) skus.toArray();
        } catch (ClassCastException e) {
            System.out.println("cannot cast Object[] to String[]");
        }
    }
}
```
```text
Object[]
String[]
[P1, P2, null, d]
cannot cast Object[] to String[]
```

### Remember
- `toArray()` gives `Object[]`.
- `toArray(String[]::new)` since Java 11.
- The result is a new array, so changing it does not change the list.

### Common wrong answers
- "Passing `new String[0]` wastes time, because a second array is needed." The empty array is tiny, and the exact size brings no gain on current JVMs.
- "The array is a view of the list." This is the other direction, `Arrays.asList`.

### Follow-ups
- **What happens if the element type does not fit the array?** An `ArrayStoreException` at runtime.
- **How do you get an `int[]` from a `List<Integer>`?** `list.stream().mapToInt(Integer::intValue).toArray()`.

## What are the traps of subList?
id: sublist-traps
level: advanced
type: concept

### Short answer
`subList` returns a view and not a copy. Changes go through in both directions. After a structural change of the parent list, the view is broken and usually throws a `ConcurrentModificationException`. And the view keeps the complete parent list in memory.

### Explanation
The view stores a reference to the parent, an offset and a size. It is created in O(1), whatever the length. This makes it a good tool:

- `list.subList(from, to).clear()` removes a whole range with one move.
- Algorithms can work on a part: `Collections.sort(list.subList(0, 100))`.
- Batches can be processed without copies.

The three traps:

1. **Structural change of the parent.** After `parent.add(x)`, even `view.size()` throws. The documentation leaves the behavior undefined in this case, so do not depend on the exception.
2. **Memory.** A cache that keeps "the first ten results" as a `subList` keeps all million results alive.
3. **Boundaries.** The end index is exclusive. The last page must use `Math.min(from + size, list.size())`.

If the part must live longer than the current method, copy it with `List.copyOf(view)`.

### Example
```java run
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<Integer> scores = new ArrayList<>(List.of(9, 8, 7, 6, 5));
        List<Integer> top = scores.subList(0, 2);
        List<Integer> copy = List.copyOf(top);

        scores.set(0, 10);
        System.out.println(top + " " + copy);

        scores.subList(2, 4).clear();
        System.out.println(scores);
        try {
            System.out.println(top.size());
        } catch (ConcurrentModificationException e) {
            System.out.println("the old view is broken");
        }
    }
}
```
```text
[10, 8] [9, 8]
[10, 8, 5]
the old view is broken
```

### Remember
- View: O(1) to create, shares elements and memory.
- Do not change the size of the parent while you use the view.
- Copy it before you store or return it.

### Common wrong answers
- "subList copies the range." It creates only a small view object.
- "Changes through the view also break it." The view may change itself. Only structural changes that bypass it are a problem.

### Follow-ups
- **What about a sublist of a sublist?** It is also a view. A structural change through the inner view updates the outer ones correctly.
- **Is `subList` of a `LinkedList` fast?** Creating it is cheap, but each access must walk to the position. Avoid it for index access.

## Why is ArrayList usually faster, even when both lists are O(n)?
id: cache-locality
level: advanced
type: concept

### Short answer
Because of memory. The array lies in one block, so the processor loads many references at once and can load the next ones in advance. LinkedList nodes are separate objects, and each step depends on the link before it. Big O counts steps, but here one step costs much more than the other.

### Explanation
A processor reads memory in cache lines, usually 64 bytes. With compressed references of 4 bytes, one line holds 16 slots of the array. The next line is easy to predict, so it is often there before it is needed.

A linked node takes 24 bytes with the usual settings. The address of the next node is known only after the current node is loaded. If the nodes are spread over the heap, each step may wait for main memory. That is far slower than a read from the first cache level.

Be careful with two points:

- The **elements** are separate objects in both cases. If you read a field of each element, the ArrayList also follows a reference for each one. The advantage becomes smaller. A primitive array such as `long[]` avoids this too.
- Nodes that are created one after another often lie next to each other. A garbage collector may also move them together. So a simple benchmark can show a small difference that is larger in an old, busy heap.

More nodes also mean more work for the garbage collector: more objects to mark and more references to follow.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        long elements = 1_000_000;
        long arraySlots = elements * 4;
        long worstArray = elements * 3 / 2 * 4;
        long nodes = elements * 24;
        System.out.println("array, exact size:  " + arraySlots / 1_000_000 + " MB");
        System.out.println("array, just grown:  " + worstArray / 1_000_000 + " MB");
        System.out.println("linked nodes:       " + nodes / 1_000_000 + " MB");
    }
}
```
```text
array, exact size:  4 MB
array, just grown:  6 MB
linked nodes:       24 MB
```

This is a calculation for compressed references and 12-byte object headers. The elements themselves come on top in both cases.

### Remember
- One block of memory is easy to predict and to load.
- A node costs six times as much as a slot.
- Big O says how the cost grows, not how large it is.

### Common wrong answers
- "Both are O(n), so they take the same time." The constant factor can be large.
- "The objects of an ArrayList lie next to each other." Only the references do. Real flat storage of objects is a goal of the project Valhalla.

### Follow-ups
- **How would you store ten million numbers?** In a `long[]`, not in a list of boxed values.
- **How do you measure the real size of a structure?** With the tool JOL or with a heap dump, on the JVM that you use in production.

## When do you use a CopyOnWriteArrayList?
id: copy-on-write
level: advanced
type: concept

### Short answer
When many threads read and iterate, and changes are rare, for example for a list of listeners. Each change copies the whole array, so reading needs no lock and an iterator sees a stable snapshot. For lists that change often or are large, it is the wrong choice.

### Explanation
The list holds a `volatile` reference to an array that is never changed after it is published. A write takes a lock, copies the array, changes the copy and publishes it. A read only uses the current array.

Consequences:

- Iterators never throw a `ConcurrentModificationException`. They also never see later changes.
- `iterator.remove()` is not supported.
- `add` is O(n). Adding n elements one by one is O(n²). Use one `addAll` or pass a collection to the constructor.
- Two calls together are not atomic. `if (!list.contains(x)) list.add(x)` can add twice. Use `addIfAbsent`.
- `size()` followed by `get(size - 1)` can fail, because another thread may remove an element in between.

The alternative `Collections.synchronizedList` locks every single call. An iteration must be protected by hand with `synchronized (list)`. During this time all other threads wait. If a listener then calls slow or foreign code, this becomes a real problem. With the snapshot, no lock is held.

Another modern option is to keep an immutable list in an `AtomicReference` or a `volatile` field and replace it as a whole. This fits configuration that is always loaded completely.

### Example
```java run
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class Main {
    interface Listener { void onOrder(String id); }

    public static void main(String[] args) {
        var listeners = new CopyOnWriteArrayList<Listener>();
        listeners.add(id -> System.out.println("mail for " + id));
        listeners.add(new Listener() {
            @Override public void onOrder(String id) {
                System.out.println("first order " + id);
                listeners.remove(this);
            }
        });
        for (String id : List.of("A1", "A2")) {
            for (Listener l : listeners) l.onOrder(id);
        }
        System.out.println(listeners.size() + " listener left");
    }
}
```
```text
mail for A1
first order A1
mail for A2
1 listener left
```

The second listener removes itself during the iteration. With an ArrayList this is unsafe.

### Remember
- Every write copies the array.
- Reading is free of locks, iterators are snapshots.
- Good for listeners and small configuration lists.

### Common wrong answers
- "It is the thread-safe ArrayList, so use it whenever threads share a list." Frequent writes make it slow and create much garbage.
- "Iterators show the current state." They show the state at the time when they were created.

### Follow-ups
- **Is there a set with the same idea?** `CopyOnWriteArraySet`. It uses such a list inside, so `contains` is O(n).
- **What would you use for a work queue between threads?** A `BlockingQueue`, such as `ArrayBlockingQueue` with a fixed limit.

## What is the RandomAccess interface good for?
id: random-access
level: intermediate
type: concept

### Short answer
`RandomAccess` is a marker interface without methods. A list that implements it promises that access by index is fast. ArrayList has it, LinkedList does not. Algorithms can check it and choose between a loop with an index and an iterator.

### Explanation
Some algorithms need to jump, for example binary search. On an ArrayList, `get(mid)` is one step. On a LinkedList, each jump walks through nodes. `Collections.binarySearch` therefore checks the interface. For a long list without `RandomAccess` it moves an iterator to the position instead of calling `get`. The number of comparisons stays O(log n), but it still walks O(n) links.

In your own code, you rarely need the check. The better rule is: iterate with the enhanced `for` loop, which is efficient for every list. If an algorithm really needs index access, copy the input into an ArrayList first, or say in the documentation what you expect.

The wrappers keep this information. `Collections.unmodifiableList(arrayList)` also implements `RandomAccess`, and the wrapper of a LinkedList does not.

A marker interface is used here, and not an annotation, because `instanceof` is simple and fast.

### Example
```java run
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.RandomAccess;

public class Main {
    static <T> List<T> indexable(List<T> list) {
        return list instanceof RandomAccess ? list : new ArrayList<>(list);
    }

    public static void main(String[] args) {
        List<Integer> linked = new LinkedList<>(List.of(1, 3, 5));
        System.out.println(linked instanceof RandomAccess);
        System.out.println(Arrays.asList(1, 2) instanceof RandomAccess);
        System.out.println(Collections.unmodifiableList(linked) instanceof RandomAccess);
        System.out.println(indexable(linked).getClass().getSimpleName());
        System.out.println(Collections.binarySearch(linked, 5));
    }
}
```
```text
false
true
false
ArrayList
2
```

### Remember
- Marker: no methods, only information.
- `get(i)` in a loop is safe only for `RandomAccess` lists.
- The enhanced `for` loop is right for all lists.

### Common wrong answers
- "It makes access fast." It only describes a property. The implementation must provide it.
- "It has to do with random numbers or shuffling." The word means access to any position in any order.

### Follow-ups
- **Do other marker interfaces exist in the JDK?** Yes: `Serializable` and `Cloneable`.
- **Does the enhanced `for` loop cost more than an index loop on an ArrayList?** It uses an iterator object, which the JIT compiler can often remove. The difference is rarely important.

## What did SequencedCollection change for lists in Java 21?
id: sequenced-collection
level: intermediate
type: concept

### Short answer
Java 21 added the interface `SequencedCollection` for all collections with a defined order. Lists now have `getFirst`, `getLast`, `addFirst`, `addLast`, `removeFirst`, `removeLast` and `reversed`. Before that, every type had its own way, such as `list.get(list.size() - 1)`.

### Explanation
`List`, `Deque` and `LinkedHashSet` now share one parent type. A method that needs "something with a first and a last element" can declare it.

Details that matter:

- `reversed()` returns a **view**, not a copy. Writing to the view changes the original. `list.reversed().add(x)` inserts at the start of an ArrayList, which is O(n).
- `getFirst()` on an empty list throws `NoSuchElementException`. `get(0)` throws `IndexOutOfBoundsException`. When you replace one with the other, check your `catch` blocks.
- On unmodifiable lists, `addFirst` and `removeLast` throw `UnsupportedOperationException`.

There is a compatibility trap as well. If you compile with JDK 21 or later but only set `-source 17 -target 17`, `list.removeFirst()` compiles against the new library and fails on Java 17 with a `NoSuchMethodError`. Use `--release 17`, which also checks the library.

Own classes that implement both `List` and `Deque` can stop compiling, because both now define `reversed()` with different return types.

### Example
```java run
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.SequencedCollection;

public class Main {
    static <T> String ends(SequencedCollection<T> c) { return c.getFirst() + ".." + c.getLast(); }

    public static void main(String[] args) {
        List<Integer> steps = new ArrayList<>(List.of(1, 2, 3));
        System.out.println(ends(steps) + " " + ends(new LinkedHashSet<>(List.of("a", "b"))));
        List<Integer> back = steps.reversed();
        back.add(0);
        steps.removeLast();
        System.out.println(steps + " " + back);
    }
}
```
```text
1..3 a..b
[0, 1, 2] [2, 1, 0]
```

### Remember
- Same names for the first and last element in all ordered collections.
- `reversed()` is a live view.
- Compile with `--release`.

### Common wrong answers
- "`reversed()` works like `Collections.reverse`." `Collections.reverse` changes the list itself. `reversed()` gives another view of it.
- "`HashSet` has these methods too." It has no defined order, so it does not implement the interface.

### Follow-ups
- **Does this make an ArrayList a good queue?** No. `removeFirst()` on an ArrayList still moves all elements.
- **What is the version for maps?** `SequencedMap`, implemented by `LinkedHashMap` and `TreeMap`, among others.

## What does this program print? Arrays.asList and its array
id: output-aslist-view
level: intermediate
type: output

```java
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        Integer[] prices = {30, 10, 20};
        List<Integer> view = Arrays.asList(prices);
        List<Integer> copy = new ArrayList<>(view);
        Collections.sort(view);
        prices[2] = 99;
        System.out.println(prices[0] + " " + view + " " + copy);

        int[] raw = {30, 10, 20};
        System.out.println(Arrays.asList(raw).size() + " " + Arrays.asList(raw).contains(10));
    }
}
```

### Short answer
It prints `10 [10, 20, 99] [30, 10, 20]` and then `1 false`. The list is a view, so sorting changes the array, and changing the array changes the list. The copy is independent. With `int[]`, the list has only one element, the array itself.

### Explanation
`Arrays.asList(T... a)` keeps the array that you pass. `Collections.sort(view)` therefore sorts `prices`. The later assignment `prices[2] = 99` is visible in the view.

The second part is about type inference. `T` must be a reference type. `Integer[]` fits `T...` with `T = Integer`. `int[]` cannot fit with `T = int`, so the compiler uses the whole array as one element: `T = int[]`. The result is a `List<int[]>` of size 1. `contains(10)` compares an `Integer` with an array and returns false. Nothing warns you.

The practical danger is a method that receives such a list, sorts it, and by this changes an array that another part of the program still uses.

### Example
```java run
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        Integer[] prices = {30, 10, 20};
        List<Integer> view = Arrays.asList(prices);
        List<Integer> copy = new ArrayList<>(view);
        Collections.sort(view);
        prices[2] = 99;
        System.out.println(prices[0] + " " + view + " " + copy);

        int[] raw = {30, 10, 20};
        System.out.println(Arrays.asList(raw).size() + " " + Arrays.asList(raw).contains(10));
    }
}
```
```text
10 [10, 20, 99] [30, 10, 20]
1 false
```

### Remember
- `asList` shares the array.
- `new ArrayList<>(...)` copies the references.
- Primitive arrays become one element.

### Common wrong answers
- "The second line prints 3 true." This would need an `Integer[]`.
- "Sorting a fixed-size list throws an exception." Sorting replaces elements and does not change the size, so it is allowed.

### Follow-ups
- **What does `List.of(prices)` do with the array?** It copies the elements, so later changes of the array have no effect.
- **How do you check if an `int[]` contains a value?** `Arrays.stream(raw).anyMatch(x -> x == 10)`.

## What goes wrong when two threads add to the same ArrayList?
id: threads-arraylist
level: advanced
type: tricky

### Short answer
Elements can be lost, slots can be `null`, the size can be wrong, and sometimes an `ArrayIndexOutOfBoundsException` appears. The reason is that `add` consists of several steps without a lock. Often nothing visible happens, which makes the bug dangerous.

### Explanation
Simplified, `add` does this: check the capacity, write to `elementData[size]`, set `size` to `size + 1`. Two threads can mix these steps:

- **Lost element.** Both read size 5 and write to slot 5. One value overwrites the other.
- **`null` in the list.** One thread grows and copies the array while the other still writes to the old one. The size counts the element, but the new array does not have it.
- **Exception.** One thread uses an old, shorter array with an index that is already too large.
- **Old values.** Without synchronization, a third thread may not see the changes at all.

A common version of this bug today is `parallelStream().forEach(list::add)`. The correct form is a collector or `toList()`, which combines partial results safely and keeps the order.

Choose the repair by the use case: collect separate results and join them at the end (best, because nothing is shared), `Collections.synchronizedList` for simple shared adding, `CopyOnWriteArrayList` for rare writes, or a queue if threads exchange work.

### Example
```java run
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

public class Main {
    public static void main(String[] args) {
        List<Integer> shared = Collections.synchronizedList(new ArrayList<>());
        try (var pool = Executors.newFixedThreadPool(4)) {
            for (int t = 0; t < 4; t++) {
                pool.submit(() -> {
                    for (int i = 0; i < 10_000; i++) shared.add(i);
                });
            }
        }
        System.out.println(shared.size());

        List<Integer> squares = IntStream.range(0, 40_000).parallel().map(i -> i % 7).boxed().toList();
        System.out.println(squares.size() + " " + squares.subList(0, 8));
    }
}
```
```text
40000
40000 [0, 1, 2, 3, 4, 5, 6, 0]
```

With a plain ArrayList, the first number would often be smaller, or a task would fail.

### Remember
- `add` is not atomic.
- No exception does not mean correct.
- Best solution: do not share. Collect and combine.

### Common wrong answers
- "You always get a ConcurrentModificationException." This check belongs to iterators. `add` does not make it.
- "Give the list enough capacity, then it is safe." Two threads can still write to the same slot.

### Follow-ups
- **Why did the test find nothing?** Timing. Few elements and short tasks rarely overlap. A stress test makes it more likely but proves nothing.
- **In the example, where would an exception from a task go?** Into the `Future` returned by `submit`. Here nobody reads it, so it would be lost. Real code must check it.

## A batch job over 200,000 rows became extremely slow. The code uses a LinkedList. How do you proceed?
id: scenario-linkedlist-batch
level: intermediate
type: scenario

The job loads rows, stores them in a `LinkedList`, and compares neighbors with `rows.get(i)` and `rows.get(i + 1)`. With 20,000 rows it took seconds. Now it does not finish in time. Explain how you find and repair the problem.

### Short answer
Ten times more rows and about a hundred times more time point to O(n²). I confirm it with thread dumps, which would show the thread inside `LinkedList.node`. The cause is `get(i)` in a loop over a LinkedList. I switch to an ArrayList or iterate and remember the previous row.

### Explanation
Steps in a good order:

1. **Look before you change.** Take several thread dumps or a short profile. If the top frame is always `LinkedList.node`, the cause is clear. If the thread waits for the database instead, the list is not the problem.
2. **Estimate.** Each `get(i)` walks up to n/2 nodes, on average n/4. For 200,000 rows and two calls each, this is about 20 billion steps. The estimate matches the observation.
3. **Smallest safe fix.** Create an `ArrayList` where the rows are loaded. Every other line can stay, if the variables have the type `List`.
4. **Better code.** Go through the rows once and keep the previous one. This is O(n) for every kind of list and even works when the rows arrive as a stream from the database.
5. **Prevent it.** Search for other uses of `LinkedList`. Add a test with a realistic number of rows and a generous time limit.

Mention memory too: if the job only compares neighbors, it does not need all rows in memory at all.

### Example
```java run
import java.util.LinkedList;
import java.util.List;
import java.util.stream.IntStream;

public class Main {
    static int countDrops(List<Integer> rows) {
        int drops = 0;
        Integer previous = null;
        for (Integer row : rows) {
            if (previous != null && row < previous) drops++;
            previous = row;
        }
        return drops;
    }

    public static void main(String[] args) {
        List<Integer> source = IntStream.range(0, 200_000).map(i -> i % 1000).boxed().toList();
        List<Integer> rows = new LinkedList<>(source);
        System.out.println(countDrops(rows));
        long n = rows.size();
        System.out.println(2 * n * (n / 4) / 1_000_000_000 + " billion steps with get(i)");
    }
}
```
```text
199
20 billion steps with get(i)
```

### Remember
- Input × 10 and time × 100 means O(n²).
- Confirm with a thread dump first.
- Iterating is right for every list.

### Common wrong answers
- "Give the job more memory or more processors." One thread doing 20 billion steps does not get faster by this.
- "Split the work over threads." This hides the problem for some months. Fix the algorithm first.

### Follow-ups
- **What if other code still needs the queue methods of the LinkedList?** Use an `ArrayDeque` for this part and an `ArrayList` for the index access.
- **Would `Collections.sort` on the LinkedList be a problem?** Not much. The list is copied to an array, sorted there and written back.

## A service spends its time in ArrayList.remove(0). What is happening, and what do you change?
id: scenario-queue-remove-first
level: advanced
type: scenario

A service keeps waiting tasks in an `ArrayList`. New tasks are added at the end, and a worker takes the next one with `tasks.remove(0)`. When many tasks wait, the processor is busy, but few tasks are completed. A profile shows `System.arraycopy`.

### Short answer
The list is used as a queue, and `remove(0)` moves all other references one slot to the left. With 500,000 waiting tasks, each removal moves about 2 MB. So the service gets slower exactly when it has the most work. I replace the list with a real queue, and I limit its size.

### Explanation
This is a dangerous feedback loop: more waiting tasks make each removal slower, the worker completes fewer tasks, and so even more tasks wait.

The choice of the queue depends on the threads:

- **One thread:** `ArrayDeque`. Both ends are O(1), because it moves only an index in a circular array.
- **Several threads:** a `BlockingQueue`. `ArrayBlockingQueue` has a fixed limit and one array. `LinkedBlockingQueue` has separate locks for both ends, and you should give it a limit as well.

An ArrayList shared by several threads would also be a correctness problem, so I would check this at the same time.

The larger lesson is the **limit**. A queue without a limit hides an overload until the memory is full. With a limit you must decide what happens when it is full: block the producer, reject the task, or drop old ones. This decision belongs to the business, not to the default of a class.

I would also add metrics: queue length and the age of the oldest task. The age shows trouble earlier than the processor load.

### Example
```java run
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.ArrayBlockingQueue;

public class Main {
    public static void main(String[] args) {
        Queue<Integer> waiting = new ArrayDeque<>();
        for (int i = 0; i < 500_000; i++) waiting.add(i);
        long sum = 0;
        for (Integer task; (task = waiting.poll()) != null; ) sum += task;
        System.out.println(sum + " " + waiting.isEmpty());

        var limited = new ArrayBlockingQueue<String>(2);
        System.out.println(limited.offer("a") + " " + limited.offer("b") + " " + limited.offer("c"));
        System.out.println(500_000L * 4 / 1_000_000 + " MB moved by one remove(0)");
    }
}
```
```text
124999750000 true
true true false
2 MB moved by one remove(0)
```

### Remember
- `remove(0)` on an ArrayList is O(n).
- Queue in one thread: `ArrayDeque`. Between threads: a `BlockingQueue` with a limit.
- Measure the length and the age of waiting tasks.

### Common wrong answers
- "Use a LinkedList." It repairs the cost of the removal but not the threads, the memory or the missing limit.
- "Take from the end with `removeLast()`." This is fast but changes the order. The oldest tasks could wait forever.

### Follow-ups
- **What is the difference between `poll()` and `take()`?** `poll()` returns `null` at once if the queue is empty. `take()` of a `BlockingQueue` waits for an element.
- **How do you change this without losing tasks?** Tasks in memory are lost at every restart anyway. If they matter, store them in a database or a message broker first.

## Implement a small dynamic array like ArrayList
id: coding-dynamic-array
level: intermediate
type: coding

Write a generic class `DynamicArray<E>` with `add(e)`, `add(index, e)`, `get(index)`, `remove(index)` and `size()`. It must grow when it is full.

- Adding `a`, `b`, `c` and then `add(1, "x")` gives `[a, x, b, c]`
- `remove(0)` on this returns `a` and leaves `[x, b, c]`
- An index outside the valid range throws `IndexOutOfBoundsException`

Say the cost of each method.

### Short answer
I keep an `Object[]` and a size. Before adding, I grow the array by half if it is full. Inserting and removing move the rest with `System.arraycopy`. `get` is O(1), `add` at the end is amortized O(1), and the other two are O(n).

### Explanation
Interviewers look at four details:

1. **Generic array.** `new E[10]` does not compile. Use `Object[]` and one cast in `get`.
2. **Growth.** `length + (length >> 1)` gives 1 for a length of 1, so the array would not grow. Use at least `length + 1`.
3. **Valid indexes.** `get` and `remove` allow 0 to size - 1. `add(index, e)` also allows `index == size`. `Objects.checkIndex(index, size + 1)` expresses this.
4. **Memory.** After `remove`, set the free slot to `null`. Otherwise the array keeps the last object alive, and the garbage collector cannot remove it.

Always check the index against the **size** and not against the array length. Slots between size and capacity exist but are not part of the list.

### Solution
```java run
import java.util.Arrays;
import java.util.Objects;

public class Main {
    static class DynamicArray<E> {
        private Object[] items = new Object[2];
        private int size;

        void add(E e) { add(size, e); }

        void add(int index, E e) {
            Objects.checkIndex(index, size + 1);
            if (size == items.length) {
                items = Arrays.copyOf(items, Math.max(size + 1, size + (size >> 1)));
            }
            System.arraycopy(items, index, items, index + 1, size - index);
            items[index] = e;
            size++;
        }

        @SuppressWarnings("unchecked")
        E get(int index) { return (E) items[Objects.checkIndex(index, size)]; }

        E remove(int index) {
            E old = get(index);
            System.arraycopy(items, index + 1, items, index, size - index - 1);
            items[--size] = null;
            return old;
        }

        int size() { return size; }

        @Override public String toString() { return Arrays.toString(Arrays.copyOf(items, size)); }
    }

    public static void main(String[] args) {
        DynamicArray<String> list = new DynamicArray<>();
        list.add("a");
        list.add("b");
        list.add("c");
        list.add(1, "x");
        System.out.println(list + " " + list.size());
        System.out.println(list.remove(0) + " " + list);
        System.out.println(list.remove(2) + " " + list);
        try {
            list.get(2);
        } catch (IndexOutOfBoundsException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
[a, x, b, c] 4
a [x, b, c]
c [x, b]
Index 2 out of bounds for length 2
```

### Remember
- Clear the slot after a removal.
- Grow by a factor, but at least by one.
- `System.arraycopy` handles overlapping ranges correctly.

### Common wrong answers
- "Grow by one slot each time." Then n calls of `add` cost O(n²).
- "Copy to a new array for each insert." Correct, but it creates garbage without need. The array has free slots.

### Follow-ups
- **How would you add a fail-fast iterator?** Count changes in a field, store the value in the iterator, and compare it in `next()`.
- **When would you shrink the array?** For example when only a quarter is used, and then to half of its length. Shrinking at one half could make add and remove at the border switch between growing and shrinking.

## Reverse a singly linked list
id: coding-reverse-linked-list
level: intermediate
type: coding

A list consists of nodes with a value and a reference to the next node. Reverse it without creating new nodes and return the new first node.

- `1 -> 2 -> 3` becomes `3 -> 2 -> 1`
- A list with one node stays the same
- `null`, the empty list, stays `null`

Explain time and space, and compare the loop with a recursive solution.

### Short answer
I walk through the list with two references, the previous and the current node. In each step I save the next node, turn the link around and move on. At the end, the previous node is the new start. This is O(n) time and O(1) extra space.

### Explanation
The order of the four steps in the loop is the whole task:

1. Save `current.next`, because step 2 overwrites it.
2. Point `current.next` to `previous`.
3. Move `previous` to `current`.
4. Move `current` to the saved node.

If you forget step 1, the rest of the list is lost.

The recursive form is short, but it needs one stack frame for each node. A list with some ten thousand nodes can end with a `StackOverflowError`. Java does not optimize this kind of recursion. So the loop is the better answer for real code.

The question also shows why such structures are rare in business code. In Java you would call `list.reversed()` since Java 21, or `Collections.reverse(list)`. The interviewer wants to see that you can handle references carefully.

### Solution
```java run
public class Main {
    static final class Node {
        final int value;
        Node next;
        Node(int value, Node next) { this.value = value; this.next = next; }
    }

    static Node reverse(Node first) {
        Node previous = null;
        Node current = first;
        while (current != null) {
            Node next = current.next;
            current.next = previous;
            previous = current;
            current = next;
        }
        return previous;
    }

    static String text(Node n) {
        StringBuilder out = new StringBuilder();
        for (; n != null; n = n.next) out.append(n.value).append(n.next == null ? "" : " -> ");
        return out.isEmpty() ? "empty" : out.toString();
    }

    public static void main(String[] args) {
        System.out.println(text(reverse(new Node(1, new Node(2, new Node(3, null))))));
        System.out.println(text(reverse(new Node(7, null))));
        System.out.println(text(reverse(null)));

        Node large = null;
        for (int i = 0; i < 1_000_000; i++) large = new Node(i, large);
        System.out.println(reverse(large).value);
    }
}
```
```text
3 -> 2 -> 1
7
empty
0
```

### Remember
- Save the next node before you change the link.
- Return `previous`, not `current`, which is `null` at the end.
- The loop needs constant space, the recursion needs O(n) stack.

### Common wrong answers
- "Copy the values into an ArrayList and write them back in reverse." It works, but needs O(n) extra space and misses the point of the task.
- "Return the first node." After the loop it is the last node.

### Follow-ups
- **How do you find out if a list contains a cycle?** Use two references, one moving one step and one moving two steps. If they meet, there is a cycle.
- **How do you find the middle in one pass?** With the same two references. When the fast one reaches the end, the slow one is in the middle.

## Split a list into batches of a fixed size
id: coding-batches
level: advanced
type: coding

A remote service accepts at most `size` ids for each call. Write `batches(list, size)` that splits a list into parts.

- `[1, 2, 3, 4, 5]` with size 2 gives `[[1, 2], [3, 4], [5]]`
- An empty list gives no batches
- A size below 1 is an error
- A later change of the source list must not change the batches

Discuss the version with views and the version with copies.

### Short answer
I go through the start indexes 0, size, 2 · size and so on, and take `subList(from, min(from + size, n))`. Views alone need no copy of the elements. Because the batches must not depend on the source, I copy the list once at the start and return views of this unmodifiable copy.

### Explanation
There are three versions, and choosing between them is the real task:

- **Views of the source.** O(n / size) time and memory. But if somebody adds to the source, all batches break. Good inside one method.
- **A copy for each batch.** Independent, O(n). Each batch can be collected by the garbage collector alone when it is done.
- **One copy, then views.** Independent and simple, and only one large array. But one batch keeps the whole copy alive.

`Math.min` handles the last part. The number of batches is `n / size`, rounded up. The formula `(n + size - 1) / size` can overflow for a very large size. For the same reason, the loop below does not calculate `from + size` with `int`: with a size of `Integer.MAX_VALUE`, the sum would be negative. `Math.ceilDiv`, since Java 18, avoids the first problem.

Since Java 24, streams have `Gatherers.windowFixed(size)`, which does this for any stream, also when the total number is unknown.

### Solution
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Gatherers;

public class Main {
    static <T> List<List<T>> batches(List<T> source, int size) {
        if (size < 1) throw new IllegalArgumentException("size must be at least 1, was " + size);
        List<T> all = List.copyOf(source);
        List<List<T>> result = new ArrayList<>(Math.ceilDiv(all.size(), size));
        for (long from = 0; from < all.size(); from += size) {
            result.add(all.subList((int) from, (int) Math.min(from + size, all.size())));
        }
        return result;
    }

    public static void main(String[] args) {
        List<Integer> ids = new ArrayList<>(List.of(1, 2, 3, 4, 5));
        List<List<Integer>> parts = batches(ids, 2);
        ids.clear();
        System.out.println(parts);
        System.out.println(batches(List.of(), 3));
        System.out.println(batches(List.of(1, 2), Integer.MAX_VALUE));
        System.out.println(List.of(1, 2, 3, 4, 5).stream().gather(Gatherers.windowFixed(2)).toList());
        try {
            batches(List.of(1), 0);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
[[1, 2], [3, 4], [5]]
[]
[[1, 2]]
[[1, 2], [3, 4], [5]]
size must be at least 1, was 0
```

### Remember
- `subList` with `Math.min` for the last part.
- Decide who owns the data: view or copy.
- `Gatherers.windowFixed` is a final feature since Java 24.

### Common wrong answers
- "Use `stream().skip(i * size).limit(size)` for each batch." It works, but each batch is a new stream, and a source without index access is walked again each time.
- "Return views of the parameter." This breaks the last requirement.

### Follow-ups
- **What if one remote call fails in the middle?** Remember the finished batches, repeat only the failed one, and make the remote operation safe to repeat.
- **What does `List.copyOf` do with `null` ids?** It throws a `NullPointerException`. For ids this is good, because the error appears early.
