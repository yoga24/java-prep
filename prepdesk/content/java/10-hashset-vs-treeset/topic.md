---
title: HashSet vs TreeSet
day: 3
minutes: 45
summary: Explain how sets decide that two elements are the same, what order and speed each set gives, and how to choose the right one.
---
## In simple words

A **set** is a collection without duplicates. If you add the same element twice, the second call changes nothing.

Think of the guest list of a party. Each name appears once. The question at the door is always: "Is this person on the list?"

- A `HashSet` is like a coat check with numbered hooks. A rule leads directly to the hook. It is very fast, but the coats hang in no useful order.
- A `TreeSet` is like a phone book. The names are sorted. You find a name quickly by opening the book in the middle again and again. You can also ask: "Which name comes next after Miller?"
- A `LinkedHashSet` is a coat check where somebody also writes down the order of arrival.

Use a `HashSet` when you only need "is it there?". Use a `TreeSet` when you need order, ranges or neighbors.

## In detail

All sets answer the same question, but they use different rules to decide what "the same" means:

| Set | An element is the same if | Order of iteration |
|---|---|---|
| `HashSet` | equal `hashCode`, then `equals` | None |
| `LinkedHashSet` | equal `hashCode`, then `equals` | Order of insertion |
| `TreeSet` | `compareTo` or the comparator returns 0 | Sorted |
| `EnumSet` | same enum constant | Order of declaration |

This difference is the source of many bugs. A `TreeSet` never calls `equals` to find an element.

| Operation | `HashSet` | `TreeSet` |
|---|---|---|
| `add`, `remove`, `contains` | O(1) on average | O(log n) |
| Smallest or largest element | O(n) | O(log n) |
| Next larger or smaller element | O(n) | O(log n) |
| Going through all elements | O(capacity + n) | O(n), sorted |

`add` returns `true` if the element was new, and `false` if it was already there. In the second case, the **old** element stays in the set.

### Navigation in a TreeSet

`TreeSet` implements `NavigableSet`. With the set `[10, 20, 30, 40]`:

| Call | Result | Meaning |
|---|---|---|
| `lower(20)` | 10 | Largest element smaller than 20 |
| `floor(25)` | 20 | Largest element smaller than or equal to 25 |
| `ceiling(25)` | 30 | Smallest element larger than or equal to 25 |
| `higher(40)` | `null` | No larger element |
| `headSet(30)` | `[10, 20]` | Elements below 30, without 30 |
| `tailSet(30)` | `[30, 40]` | Elements from 30, with 30 |
| `subSet(10, 30)` | `[10, 20]` | From 10 to below 30 |
| `descendingSet()` | `[40, 30, 20, 10]` | Reversed view |

The last four return **views**. Changes in the view and in the set are visible in both.

## Internal working

### HashSet is a HashMap with one value

```diagram flow What add does in a HashSet
set.add("pen") -> map.put("pen", PRESENT) -> old value is null? -> true: element was new
```

A `HashSet` has a `HashMap` inside. The elements are its keys. Every key has the same dummy value, a constant called `PRESENT`. So everything you know about `HashMap` is valid here: buckets, load factor 0.75, growing by doubling, and trees for long buckets.

`LinkedHashSet` uses a `LinkedHashMap`. Each entry also has links to the entry before and after it. These links give the insertion order.

### TreeSet is a TreeMap with one value

`TreeSet` uses a `TreeMap`, which is a **red-black tree**. This is a binary search tree that keeps itself nearly balanced.

```diagram tree A red-black tree with 7 elements, smaller values listed first
40 black
  20 red
    10 black
    30 black
  60 red
    50 black
    70 black
```

A search starts at the top. Smaller elements are on one side, larger ones on the other. Each comparison goes down one level.

The rules of the colors are:

1. The top is black.
2. A red node has no red child.
3. Every path from a node down to an empty place contains the same number of black nodes.

From this follows that the longest path is at most twice as long as the shortest. After an insertion or removal, the tree repairs the rules by changing colors and by a few **rotations**. A rotation changes the links of a small group of nodes and keeps the sort order. For one million elements, the height is at most about 40.

### Where the element goes

```diagram flow Adding to a TreeSet
new element -> compare with the node -> smaller or larger: go down one level -> 0: it is a duplicate, nothing is added
```

The comparison uses the comparator given to the constructor. Without one, it uses `compareTo` of the elements. If the elements are not `Comparable`, the first `add` throws a `ClassCastException`.

### EnumSet is a number

For an enum with up to 64 constants, an `EnumSet` stores one `long`. Each constant has one bit. `contains` checks a bit, and joining two sets is a single `|`. For larger enums it uses an array of `long`.

## Real-world examples

- **Remove duplicates.** `new LinkedHashSet<>(emails)` keeps each address once and in the original order.
- **Check permissions.** `EnumSet<Permission>` for a user is small and fast.
- **Already processed?** A set of message ids: `if (!seen.add(id)) return;` skips repeated messages.
- **Next free date.** `TreeSet<LocalDate>` with `ceiling(date)` finds the next delivery day.
- **Compare two states.** The difference of two sets shows which products are new and which are gone.
- **Shared ranking.** `ConcurrentSkipListSet` holds sorted entries that several threads change.

## Code walkthrough

The program shows order, the different rules for duplicates, and navigation.

```java run
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    record Product(String name, int cents) {}

    public static void main(String[] args) {
        List<String> tags = List.of("sale", "new", "Sale", "new");
        System.out.println(new LinkedHashSet<>(tags));
        System.out.println(new TreeSet<>(tags));
        Set<String> ignoreCase = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        ignoreCase.addAll(tags);
        System.out.println(ignoreCase + " " + ignoreCase.contains("SALE"));

        List<Product> products = List.of(
                new Product("pen", 120), new Product("cup", 500), new Product("cap", 500));
        Set<Product> byPrice = new TreeSet<>(Comparator.comparingInt(Product::cents));
        byPrice.addAll(products);
        System.out.println(new HashSet<>(products).size() + " " + byPrice.size());

        TreeSet<Integer> deliveryDays = new TreeSet<>(List.of(3, 10, 17, 24));
        System.out.println(deliveryDays.ceiling(11) + " " + deliveryDays.floor(2));
        Set<Integer> firstHalf = deliveryDays.headSet(15);
        deliveryDays.add(5);
        System.out.println(firstHalf);
    }
}
```

```text
[sale, new, Sale]
[Sale, new, sale]
[new, sale] true
3 2
17 null
[3, 5, 10]
```

1. `LinkedHashSet` removes the second `"new"` and keeps the order. `"sale"` and `"Sale"` are different by `equals`.
2. `TreeSet` sorts by `compareTo` of `String`. Capital letters come before small letters.
3. With `CASE_INSENSITIVE_ORDER`, `"Sale"` compares as 0 with `"sale"`. The first one stays. `contains("SALE")` is true, although no equal string is in the set.
4. All three products are different for the `HashSet`. The comparator looks only at the price, so the `TreeSet` treats the cup and the cap as duplicates and **loses the cap**.
5. `ceiling(11)` finds the next day, 17. There is no day at or before 2, so `floor` returns `null`.
6. `headSet(15)` is a view. The new day 5 appears in it.

## Advantages and disadvantages

| | Advantages | Disadvantages |
|---|---|---|
| `HashSet` | Fastest `contains`. Needs only `equals` and `hashCode`. Allows one `null` | No order. Order can change after growing. Bad hash codes make it slow |
| `LinkedHashSet` | Same speed class, stable order | Two more links for each element |
| `TreeSet` | Always sorted. Neighbors, ranges, smallest and largest | O(log n) with a comparison at each level. Needs a correct order |

On a usual 64-bit JVM with compressed references, an entry of a `HashSet` takes 32 bytes plus its share of the array. An entry of a `TreeSet` or a `LinkedHashSet` takes 40 bytes. The elements come on top.

## Comparison

| | `HashSet` | `LinkedHashSet` | `TreeSet` | `EnumSet` | `ConcurrentSkipListSet` | `Set.of` |
|---|---|---|---|---|---|---|
| Inside | `HashMap` | `LinkedHashMap` | Red-black tree | Bits | Skip list | Small array |
| Order | None | Insertion | Sorted | Declaration | Sorted | None, differs between runs |
| `contains` | O(1) average | O(1) average | O(log n) | O(1) | O(log n) average | O(1) average |
| `null` | One | One | Only with a suitable comparator | No | No | No |
| Several threads | No | No | No | No | Yes | Yes, never changes |
| Use it for | The default | Stable output | Ranges, neighbors | Enum values | Sorted and shared | Constants |

## Common mistakes

- **A comparator that compares too little.** Elements with the same price are treated as duplicates and vanish. Add a second criterion with `thenComparing`.
- **Changing an element inside a set.** A `HashSet` searches in the wrong bucket, a `TreeSet` goes the wrong way in the tree.
- **Relying on the order of a `HashSet`.** Small numbers often look sorted. This is a side effect of their hash codes.
- **Forgetting `hashCode`.** Then a `HashSet` contains "duplicates".
- **Expecting `new HashSet<>(1000)` to hold 1000 elements without growing.** Use `HashSet.newHashSet(1000)` since Java 19.
- **Sorting a `HashSet` again and again.** If you need order all the time, use a `TreeSet`. If you need it once at the end, sort once.
- **Adding `null` to a `TreeSet`.** With natural order it throws a `NullPointerException`.

## Best practices

1. Start with `HashSet`. Use `LinkedHashSet` if people see the output or tests compare it.
2. Use `TreeSet` only if you need order **during** the work: ranges, neighbors, smallest.
3. Make elements immutable: `String`, numbers, enums or records.
4. Write comparators that are consistent with `equals`: 0 only for equal elements.
5. Use the result of `add` and do not call `contains` first.
6. Use `EnumSet` for enum values.
7. Use `Set.of` and `Set.copyOf` for constants and for results that must not change.
8. Declare variables as `Set`, `SortedSet` or `NavigableSet`, depending on the methods you need.

## Production scenarios

### Orders disappear from a report

A report collects orders in a `TreeSet` sorted by creation time. Two orders with the same time appear as one. The totals are too low, but only on busy days. The fix is `Comparator.comparing(Order::createdAt).thenComparing(Order::id)`. A test with two equal times prevents the error from coming back.

### A message is processed twice

A consumer keeps ids in a `HashSet`, and two threads use it. Both call `contains`, both get `false`, and both process the message. One atomic call is needed: `ConcurrentHashMap.newKeySet().add(id)`. With several servers even this is not enough. Then the check belongs in the database, for example as a unique key.

### A test fails only on the build server

A test compares the text of a set from `Set.of`. The iteration order of these sets is different in each run of the JVM by design. Compare sets with `equals`, or sort before you compare text.

## Quick revision

- `HashSet` = `HashMap` with a dummy value. `TreeSet` = `TreeMap` with a dummy value.
- `HashSet` uses `hashCode` and `equals`. `TreeSet` uses only the comparison.
- Comparison returns 0: duplicate, not added, the old element stays.
- `HashSet` O(1) average, no order. `TreeSet` O(log n), sorted.
- Red-black tree: nearly balanced, height at most 2 · log₂(n + 1).
- `floor`, `ceiling`, `lower`, `higher`, `headSet`, `tailSet`, `subSet`. Ranges are views.
- `null`: `HashSet` yes, `TreeSet` only with a comparator that allows it.
- Enum values: `EnumSet`. Shared and sorted: `ConcurrentSkipListSet`. Shared: `ConcurrentHashMap.newKeySet()`.
