## How does a HashSet work internally?
id: hashset-internals
level: basic
type: concept

### Short answer
A HashSet contains a HashMap. The elements are the keys, and every key has the same dummy value. `add` calls `put` and returns true if there was no value before. So the speed, the growth and the rules for `hashCode` and `equals` are the same as in a HashMap.

### Explanation
Follow one call of `add("pen")`:

1. The set calls `map.put("pen", PRESENT)`. `PRESENT` is a constant object.
2. The map finds the bucket with the hash code and looks for an equal key.
3. If the key is new, `put` returns `null`, and `add` returns `true`.
4. If the key exists, `put` returns the old dummy value, and `add` returns `false`. The map replaces only the value. The **first** key object stays.

Step 4 has a practical result. If you add an element that is equal but contains newer data in other fields, the set keeps the old one. To replace it, call `remove` and then `add`, or use a map.

Why is there no separate implementation? It saves code, and all improvements of `HashMap` help the set too. The price is one unused reference in each entry.

### Example
```java run
import java.util.HashSet;
import java.util.Set;

public class Main {
    static final class Customer {
        final int id;
        final String name;
        Customer(int id, String name) { this.id = id; this.name = name; }
        @Override public boolean equals(Object o) { return o instanceof Customer c && c.id == id; }
        @Override public int hashCode() { return Integer.hashCode(id); }
        @Override public String toString() { return id + ":" + name; }
    }

    public static void main(String[] args) {
        Set<Customer> customers = new HashSet<>();
        System.out.println(customers.add(new Customer(1, "Mia")));
        System.out.println(customers.add(new Customer(1, "Mia Berg")));
        System.out.println(customers);
    }
}
```
```text
true
false
[1:Mia]
```

### Remember
- HashSet = keys of a HashMap.
- `add` returns `false` for a duplicate.
- The old element stays.

### Common wrong answers
- "The second add replaces the element." Only the dummy value is replaced.
- "The element is both key and value." The value is one shared constant.

### Follow-ups
- **How do you give the set the right size at the start?** With `HashSet.newHashSet(expected)` since Java 19. The constructor argument is the number of buckets.
- **How can you build a set from another map class?** With `Collections.newSetFromMap(map)`, for example with a `WeakHashMap`.

## When do you use HashSet, LinkedHashSet or TreeSet?
id: choose-a-set
level: basic
type: concept

### Short answer
HashSet is the default and the fastest, but without order. LinkedHashSet keeps the insertion order at nearly the same speed. TreeSet keeps the elements sorted and can answer questions about ranges and neighbors, but each operation costs O(log n).

### Explanation
Ask two questions:

1. **Do I need an order?** If not, use `HashSet`.
2. **Which order?** The order of arrival leads to `LinkedHashSet`. A sorted order leads to `TreeSet`, or to one sort at the end.

The second part of point 2 is what a senior should mention. If the program first collects everything and then prints it sorted, a `HashSet` and one sort are simpler and usually faster. A `TreeSet` is right if you need the order **while** elements come and go. For example: "give me the smallest open ticket", then add a ticket, then ask again.

There is also a difference in requirements. A `HashSet` needs good `equals` and `hashCode`. A `TreeSet` needs a total order that fits your idea of equality.

### Example
```java run
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        List<String> visits = List.of("home", "cart", "home", "account", "cart");
        Set<String> inOrder = new LinkedHashSet<>(visits);
        TreeSet<String> sorted = new TreeSet<>(visits);
        System.out.println(inOrder);
        System.out.println(sorted);
        System.out.println(sorted.first() + " " + sorted.higher("cart"));
    }
}
```
```text
[home, cart, account]
[account, cart, home]
account home
```

### Remember
- No order: `HashSet`. Arrival: `LinkedHashSet`. Sorted with queries: `TreeSet`.
- Sorted output once: sort at the end.
- Enum values: `EnumSet`.

### Common wrong answers
- "HashSet prints sorted output, I have seen it." This happens for small integers by accident. It is not guaranteed.
- "LinkedHashSet is slow because of the links." The links cost some memory. The operations stay O(1) on average.

### Follow-ups
- **Does adding an existing element change its place in a LinkedHashSet?** No, it keeps its first position. Since Java 21, `addLast` moves it to the end.
- **Which set is best for a stable JSON output?** `LinkedHashSet` if the source has a good order, otherwise a sorted one.

## How does a set recognize duplicates?
id: set-duplicates
level: basic
type: concept

### Short answer
It depends on the kind of set. A HashSet first compares the hash codes and then calls `equals`. A TreeSet only looks at the result of the comparison: 0 means duplicate. So the class of the elements must implement the right methods, or the set gives wrong results.

### Explanation
For a `HashSet`, three cases are possible:

- Both methods are correct: duplicates are found.
- Only `equals` is written: two equal objects usually have different hash codes. The set stores both.
- Neither is written: identity counts. Two objects with the same content are different.

For a `TreeSet`, a class without `Comparable` and without a comparator fails at the first `add` with a `ClassCastException`. This is better than silent errors, because you see it at once.

`IdentityHashMap` gives a third rule. With `Collections.newSetFromMap(new IdentityHashMap<>())` you get a set in which only the same object counts as a duplicate. This is useful when you go through an object graph and must remember which **objects** you have visited.

Records are the simplest way to get correct elements for a `HashSet`.

### Example
```java run
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;

public class Main {
    static class Plain {
        final String sku;
        Plain(String sku) { this.sku = sku; }
    }
    record Item(String sku) {}

    static int count(Set<Object> set, Object a, Object b) {
        set.add(a);
        set.add(b);
        return set.size();
    }

    public static void main(String[] args) {
        System.out.println(count(new HashSet<>(), new Plain("P1"), new Plain("P1")));
        System.out.println(count(new HashSet<>(), new Item("P1"), new Item("P1")));
        Set<Object> identity = Collections.newSetFromMap(new IdentityHashMap<>());
        System.out.println(count(identity, new Item("P1"), new Item("P1")));
    }
}
```
```text
2
1
2
```

### Remember
- HashSet: `hashCode`, then `equals`.
- TreeSet: comparison returns 0.
- Without these methods, identity counts.

### Common wrong answers
- "Equal hash codes make two elements duplicates." `equals` makes the decision.
- "The compiler checks that `hashCode` exists." Every class inherits one from `Object`. Nothing warns you by default.

### Follow-ups
- **How do you find the duplicates in a list?** Add each element to a set and collect those for which `add` returns `false`.
- **How do you keep the newest of several equal elements?** Use a map from the key to the object. `put` replaces the value.

## Why can a TreeSet lose elements that are not equal?
id: treeset-comparator-loses
level: intermediate
type: tricky

### Short answer
Because a TreeSet uses only the comparison. If the comparator returns 0 for two different objects, the second one is treated as a duplicate and not added. This happens when a comparator looks at one field only, such as the price. The solution is a second criterion, normally a unique id.

### Explanation
The documentation of `SortedSet` asks for an order that is **consistent with equals**. That means: the comparison returns 0 exactly when `equals` returns true. The class works without this, but it no longer behaves as the general contract of `Set` describes.

The error is hard to see. `add` returns `false`, and nearly nobody checks it. The test data usually has different prices or times, so all tests pass.

A good comparator for a set has two parts:

1. the order you want to see, for example the price;
2. a unique value to separate equal ones, for example the id.

Two more bugs belong to this group. `(a, b) -> a.cents() - b.cents()` can overflow and give a wrong sign. Use `Integer.compare` or `Comparator.comparingInt`. And a comparator that is not transitive can place elements where a later search does not find them.

### Example
```java run
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

public class Main {
    record Order(int id, long cents) {}

    public static void main(String[] args) {
        List<Order> orders = List.of(new Order(1, 500), new Order(2, 500), new Order(3, 100));

        var wrong = new TreeSet<Order>(Comparator.comparingLong(Order::cents));
        wrong.addAll(orders);
        var right = new TreeSet<Order>(Comparator.comparingLong(Order::cents).thenComparingInt(Order::id));
        right.addAll(orders);

        System.out.println(wrong.size() + " " + wrong.contains(new Order(99, 500)));
        System.out.println(right.size() + " " + right.contains(new Order(99, 500)));
    }
}
```
```text
2 true
3 false
```

The first set even claims to contain order 99, which never existed.

### Remember
- Comparison 0 = duplicate, whatever `equals` says.
- End the comparator with a unique field.
- Never subtract in a comparator.

### Common wrong answers
- "TreeSet calls equals if the comparison returns 0." It does not.
- "Then the comparator should return 1 instead of 0." This breaks the contract. The set could not find or remove its own elements.

### Follow-ups
- **Does sorting a list with the same comparator lose elements?** No. Sorting keeps all elements, and equal ones stay in their old order, because the sort is stable.
- **When is an inconsistent order useful?** For a set of names without attention to case: `new TreeSet<>(String.CASE_INSENSITIVE_ORDER)`. Do this on purpose and document it.

## Which navigation methods does a TreeSet offer, and where do they help?
id: navigation-methods
level: intermediate
type: concept

### Short answer
`floor` and `ceiling` find the nearest element including the given one, `lower` and `higher` exclude it. `first`, `last`, `pollFirst` and `pollLast` work at the ends. `headSet`, `tailSet` and `subSet` return a range as a view. All searches take O(log n).

### Explanation
These methods are the real reason to choose a `TreeSet`. Typical tasks:

- **Price levels:** which discount level is valid for a total of 73? `levels.floor(73)`.
- **Dates:** the next working day on or after a date: `days.ceiling(date)`.
- **Time windows:** all events of the last hour: `events.tailSet(start)`.
- **Clean-up:** `events.headSet(limit).clear()` removes everything older than the limit.

Two details are common traps:

- If nothing fits, the four search methods return `null`, but `first()` and `last()` throw a `NoSuchElementException` on an empty set. `pollFirst()` returns `null`.
- `headSet(x)` excludes `x`, and `tailSet(x)` includes it. Both exist with a `boolean` parameter that makes it explicit.

A range view is created without copying. But `size()` of a range must count its elements, so it is O(size of the range). Do not call it in a loop.

If you need a value for each border, such as the discount percentage, use a `TreeMap` with `floorEntry`.

### Example
```java run
import java.util.List;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        TreeSet<Integer> levels = new TreeSet<>(List.of(0, 50, 100, 200));
        System.out.println(levels.floor(73) + " " + levels.ceiling(73));
        System.out.println(levels.lower(50) + " " + levels.higher(200));
        System.out.println(levels.headSet(100) + " " + levels.headSet(100, true) + " " + levels.tailSet(100));

        TreeSet<Integer> eventTimes = new TreeSet<>(List.of(900, 915, 1000, 1030));
        eventTimes.headSet(1000).clear();
        System.out.println(eventTimes + " " + eventTimes.pollFirst() + " " + eventTimes);
        System.out.println(new TreeSet<Integer>().pollFirst());
    }
}
```
```text
50 100
0 null
[0, 50] [0, 50, 100] [100, 200]
[1000, 1030] 1000 [1030]
null
```

### Remember
- `floor`/`ceiling` include, `lower`/`higher` exclude.
- Start included, end excluded by default.
- Ranges are live views.

### Common wrong answers
- "`subSet` returns a copy." It is a view, and `clear()` on it changes the original set.
- "`floor` rounds a number." It searches the largest existing element that is not greater.

### Follow-ups
- **How do you go through the set backwards?** With `descendingSet()` or `descendingIterator()`. Since Java 21 also with `reversed()`.
- **What happens if you add an element outside a range view?** The view throws an `IllegalArgumentException`.

## Can sets contain null?
id: null-in-sets
level: intermediate
type: concept

### Short answer
HashSet and LinkedHashSet allow one `null`. A TreeSet with natural order throws a `NullPointerException`, but it works with a comparator that handles `null`, such as `Comparator.nullsFirst`. `Set.of`, `EnumSet` and ConcurrentSkipListSet reject `null`.

### Explanation
The reasons follow from the structure. A `HashMap` treats `null` as a key with the hash 0. So a `HashSet` can store it. A tree must compare elements, and `null.compareTo(x)` is impossible.

There is a historical detail. Before Java 7, a bug allowed a `TreeSet` with natural order to take `null` as its **first** element, because nothing was compared. The next `add` then failed. Since Java 7 the first element is compared with itself as a check, so the error comes at once. The same check finds elements that are not `Comparable`.

Look at `contains(null)` too. A `HashSet` answers false or true. `Set.of(...).contains(null)` throws a `NullPointerException`. This can break code after a change from `new HashSet<>()` to `Set.of()`. An `EnumSet` answers false.

As a rule, keep `null` out of sets. It mostly means "unknown", and an unknown value is not a member. Filter with `Objects::nonNull` when you load the data.

### Example
```java run
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    static void tryAdd(String name, Set<String> set) {
        try {
            set.add("b");
            set.add(null);
            set.add("a");
            System.out.println(name + " " + set.size() + " " + set.contains(null));
        } catch (NullPointerException e) {
            System.out.println(name + " rejects null");
        }
    }

    public static void main(String[] args) {
        tryAdd("HashSet", new HashSet<>());
        tryAdd("TreeSet", new TreeSet<>());
        Set<String> nullsFirst = new TreeSet<>(Comparator.nullsFirst(Comparator.naturalOrder()));
        tryAdd("TreeSet with nullsFirst", nullsFirst);
        System.out.println(nullsFirst);
        try {
            Set.of("a").contains(null);
        } catch (NullPointerException e) {
            System.out.println("Set.of does not accept the question");
        }
    }
}
```
```text
HashSet 3 true
TreeSet rejects null
TreeSet with nullsFirst 3 true
[null, a, b]
Set.of does not accept the question
```

### Remember
- Hash sets: one `null`. Trees: only with a suitable comparator.
- `Set.of(...).contains(null)` throws.
- Better: no `null` in collections.

### Common wrong answers
- "A TreeSet accepts null if it is the first element." This was a bug before Java 7.
- "A set can hold several nulls." `null` equals `null` here, so one is the maximum.

### Follow-ups
- **What does `stream.collect(Collectors.toSet())` do with `null`?** Today it returns a `HashSet`, which accepts it. The documentation does not promise the type.
- **What does `Set.copyOf` do?** It throws a `NullPointerException` if the source contains `null`.

## How does the red-black tree in a TreeSet stay balanced?
id: red-black-tree
level: advanced
type: concept

### Short answer
Each node is red or black, and rules about the colors limit the height to 2 · log₂(n + 1). A new node starts red. If this breaks a rule, the tree repairs itself with color changes and at most two rotations. So search, insert and remove are O(log n) also in the worst case.

### Explanation
A simple binary search tree has a weakness. If you insert sorted data, every element goes to the same side. The tree becomes a list, and a search is O(n).

The color rules prevent this:

1. The top node is black.
2. A red node never has a red child.
3. Every path down to an empty place has the same number of black nodes.

Rules 2 and 3 together mean: the shortest possible path has only black nodes, and the longest one alternates between black and red. So no path is more than twice as long as another.

Compared with an **AVL tree**, the balance is less strict. An AVL tree is a little flatter, so searching needs fewer comparisons. A red-black tree needs fewer rotations when the data changes, in particular when removing. This is a good compromise for a general library.

Compared with a **hash table**, the tree gives a guaranteed O(log n) and an order, but each level costs a comparison and often a memory access that is not in the cache. For disks, databases use B-trees. Their nodes hold many keys, so the tree has few levels.

### Example
```java run
public class Main {
    static final class Node {
        final int value;
        Node left, right;
        Node(int value) { this.value = value; }
    }

    /** Height of a search tree without balancing. */
    static int simpleHeight(int n) {
        Node top = new Node(1);
        int height = 1;
        for (int v = 2; v <= n; v++) {
            Node node = top;
            int depth = 2;
            while (node.right != null) {
                node = node.right;
                depth++;
            }
            node.right = new Node(v);
            height = Math.max(height, depth);
        }
        return height;
    }

    static int redBlackLimit(int n) { return (int) (2 * Math.log(n + 1) / Math.log(2)); }

    public static void main(String[] args) {
        for (int n : new int[] {100, 1000, 10_000}) {
            System.out.println(n + " sorted inserts: " + simpleHeight(n)
                    + ", red-black at most " + redBlackLimit(n));
        }
        System.out.println("1000000: at most " + redBlackLimit(1_000_000));
    }
}
```
```text
100 sorted inserts: 100, red-black at most 13
1000 sorted inserts: 1000, red-black at most 19
10000 sorted inserts: 10000, red-black at most 26
1000000: at most 39
```

### Remember
- Height at most 2 · log₂(n + 1).
- New nodes are red. Repairs use new colors and rotations.
- A rotation never changes the sort order.

### Common wrong answers
- "The tree is perfectly balanced." It is only nearly balanced, and that is enough.
- "TreeSet degrades to O(n) with sorted input." That is the simple tree without balancing.

### Follow-ups
- **Where else does the JDK use red-black trees?** In `HashMap` and `ConcurrentHashMap`, for buckets with many entries.
- **Can you build a TreeSet faster from sorted data?** Yes. Copying from another sorted set with the same order takes O(n), because the tree is built directly without comparisons.

## How do you build union, intersection and difference of two sets?
id: set-operations
level: intermediate
type: concept

### Short answer
With `addAll`, `retainAll` and `removeAll`. These methods change the set on which they are called, so I first make a copy. If the arguments are hash sets, the work is O(n) on average. `containsAll` checks for a subset and `Collections.disjoint` for no common element.

### Explanation
The three methods return a `boolean`: did the set change? Many people expect a new set as the result.

The costs depend on the **argument**:

- `a.retainAll(b)` goes through `a` and calls `b.contains` for each element. If `b` is a list, this is O(n · m).
- `a.removeAll(b)` for a `HashSet` compares the sizes first. If `a` is larger, it goes through `b` and removes each element from `a`. Otherwise it goes through `a` and calls `b.contains`. If `b` is a list and at least as large as `a`, this second way is very slow.

So convert a list into a `HashSet` before you use it as an argument.

For a stream version, `a.stream().filter(b::contains).toList()` builds an intersection without changing `a`.

For the intersection, start with a copy of the **smaller** set. This keeps the copy small and the loop short.

### Example
```java run
import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        Set<String> yesterday = Set.of("cup", "pen", "cap");
        Set<String> today = Set.of("pen", "cap", "book");

        Set<String> union = new TreeSet<>(yesterday);
        union.addAll(today);
        Set<String> both = new TreeSet<>(yesterday);
        both.retainAll(today);
        Set<String> gone = new TreeSet<>(yesterday);
        gone.removeAll(today);

        System.out.println(union + " " + both + " " + gone);
        System.out.println(union.containsAll(today) + " " + Collections.disjoint(gone, today));
    }
}
```
```text
[book, cap, cup, pen] [cap, pen] [cup]
true true
```

### Remember
- `addAll` = union, `retainAll` = intersection, `removeAll` = difference.
- They change the receiver. Copy first.
- The argument should have a fast `contains`.

### Common wrong answers
- "`a.retainAll(b)` returns the intersection." It returns a `boolean` and changes `a`.
- "`removeAll` with a list is always fine." With a large list it can be O(n · m).

### Follow-ups
- **How do you calculate the symmetric difference?** Union minus intersection: elements that are in exactly one of the sets.
- **What if both sets are too large for memory?** Sort both on disk and merge them, or let the database do it with a join.

## Why do removeAll and equals give strange results with different comparators?
id: mixed-comparators
level: advanced
type: tricky

### Short answer
Because each set uses its own rule for "the same", and it depends on the situation which set is asked. A TreeSet that ignores case says that `"a"` is contained, a HashSet with `"A"` says no. So `x.equals(y)` can differ from `y.equals(x)`, and `removeAll` can change its result with the sizes.

### Explanation
`AbstractSet.equals` compares the sizes and then calls `this.containsAll(other)`. The rule of **this** set decides. With a comparator that is not consistent with `equals`, the two directions give different answers. This breaks the symmetry that `equals` requires.

`removeAll` is worse, because the direction depends on the sizes:

- If this set is larger, it goes through the argument and calls `this.remove(e)`. The rule of this set decides.
- Otherwise it goes through this set and calls `argument.contains(e)`. The rule of the argument decides.

So one more element in either set can turn the result around. A test with small data tells you nothing about real data.

The lesson is not to memorize this code. The lesson is: do not mix sets with different rules. Normalize the **data** instead, for example with `toLowerCase(Locale.ROOT)`, and then use normal sets everywhere. If a special comparator is needed, keep this set private and do not pass it to foreign code.

### Example
```java run
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    static Set<String> ignoringCase(String... values) {
        Set<String> set = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        set.addAll(List.of(values));
        return set;
    }

    public static void main(String[] args) {
        Set<String> tree = ignoringCase("A");
        Set<String> hash = new HashSet<>(List.of("a"));
        System.out.println(tree.equals(hash) + " " + hash.equals(tree));

        Set<String> small = new HashSet<>(List.of("a", "b"));
        small.removeAll(ignoringCase("A", "B"));
        Set<String> large = new HashSet<>(List.of("a", "b", "c"));
        large.removeAll(ignoringCase("A", "B"));
        System.out.println(small.size() + " " + large.size());
    }
}
```
```text
true false
0 3
```

The same argument removes everything from the small set and nothing from the large one.

### Remember
- The rule of the asked set decides.
- `removeAll` chooses the direction by size.
- Normalize data, do not mix rules.

### Common wrong answers
- "Set.equals does not depend on the implementation." This is true only if all sets use an order that is consistent with `equals`.
- "This is a bug in the JDK." The documentation warns about orders that are not consistent with `equals`.

### Follow-ups
- **Are a HashSet and a TreeSet with the same strings equal?** Yes, with natural order, because `String.compareTo` is consistent with `equals`.
- **Which common class has a natural order that is not consistent?** `BigDecimal`: `1.0` and `1.00` compare as 0 but are not equal.

## What happens if an element changes while it is in a TreeSet?
id: mutable-in-treeset
level: advanced
type: concept

### Short answer
The set does not notice it. The element stays at its old place, but the tree is no longer sorted. Searches can go the wrong way and miss this element or even others. Iteration returns a wrong order. The correct way is to remove the element, change it and add it again, or to use immutable elements.

### Explanation
A `TreeSet` compares elements only when it inserts or searches. It has no way to learn that a field has changed.

The damage is larger than in a `HashSet`. In a `HashSet`, a changed element cannot be found, but the others are not affected. In a tree, an element is also a **signpost** for the elements below it. If the signpost is wrong, a search for a different, unchanged element can turn to the wrong side. Then even duplicates can be added.

A typical case is a ranking of players sorted by score. The score changes, but the player stays in the set. Correct:

1. `ranking.remove(player)`, while the old score is still there.
2. Change the score.
3. `ranking.add(player)`.

With several threads, these steps must happen under one lock.

A cleaner design uses immutable entries: `record Entry(int score, String player)`. A map from player to the current entry finds the old entry, and the set holds the order. This pair of structures is a common answer for ranking tasks.

### Example
```java run
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public class Main {
    static final class Ticket {
        int priority;
        Ticket(int priority) { this.priority = priority; }
        @Override public String toString() { return "T" + priority; }
    }
    record Entry(int score, String player) {}

    public static void main(String[] args) {
        Ticket a = new Ticket(1), b = new Ticket(2), c = new Ticket(3);
        var tickets = new TreeSet<Ticket>(Comparator.comparingInt((Ticket t) -> t.priority));
        tickets.addAll(List.of(a, b, c));
        b.priority = 10;
        System.out.println(tickets + ", finds the unchanged T3: " + tickets.contains(c));

        var ranking = new TreeSet<Entry>(Comparator.comparingInt(Entry::score).thenComparing(Entry::player));
        Map<String, Entry> current = new HashMap<>();
        for (Entry e : List.of(new Entry(5, "Mia"), new Entry(7, "Tom"), new Entry(9, "Mia"))) {
            Entry old = current.put(e.player(), e);
            if (old != null) ranking.remove(old);
            ranking.add(e);
        }
        System.out.println(ranking);
    }
}
```
```text
[T1, T10, T3], finds the unchanged T3: false
[Entry[score=7, player=Tom], Entry[score=9, player=Mia]]
```

`T10` is at the top of the tree. A search for 3 goes to the smaller side and never reaches `T3`.

### Remember
- The tree does not react to changes.
- One changed element can hide others.
- Remove, change, add. Better: immutable elements.

### Common wrong answers
- "The TreeSet sorts again at the next access." It compares only on the path of a search or insertion.
- "Iterating repairs it." Iterating only follows the links.

### Follow-ups
- **How do you repair a damaged set?** Copy all elements into a new one: `var fixed = new TreeSet<Ticket>(comparator); fixed.addAll(old);`.
- **Is it safe to change fields that the comparator does not use?** For the order, yes. For other threads that read the element, you still need synchronization.

## Why is EnumSet so efficient, and when do you use it?
id: enumset
level: intermediate
type: concept

### Short answer
An EnumSet stores one bit for each constant of the enum. Up to 64 constants fit in a single `long`. So `add` and `contains` are simple bit operations, and set operations handle all elements at once. I use it for every set of enum values, such as permissions or states.

### Explanation
Each constant has a number, `ordinal()`. The set contains it if the bit at this position is 1. `EnumSet.of(...)` returns one of two hidden classes: one with a `long` for small enums and one with a `long[]` for larger ones.

Advantages over a `HashSet`:

- No entry objects, no hash codes, no collisions.
- Iteration in the order of declaration, always the same.
- `addAll`, `retainAll` and `removeAll` with another EnumSet are operations on whole numbers.
- Useful factories: `noneOf`, `allOf`, `range`, `complementOf`.

It also replaces the old style of `int` constants with `|`. You keep the speed but get types, names and a readable `toString`.

Limits: `null` is not allowed, it is not safe for several threads, and it can be changed. For a constant, wrap it: `Collections.unmodifiableSet(EnumSet.of(...))`. `Set.copyOf(enumSet)` is also unmodifiable, but it loses the bits and the order.

Do not store the bits or `ordinal()` values in a database. If somebody adds a constant in the middle, all old values change their meaning. Store the names.

### Example
```java run
import java.util.EnumSet;
import java.util.Set;

public class Main {
    enum Permission { READ, WRITE, DELETE, ADMIN }

    public static void main(String[] args) {
        Set<Permission> editor = EnumSet.of(Permission.WRITE, Permission.READ);
        Set<Permission> needed = EnumSet.range(Permission.READ, Permission.DELETE);
        System.out.println(editor + " " + editor.containsAll(needed));

        Set<Permission> missing = EnumSet.copyOf(needed);
        missing.removeAll(editor);
        System.out.println(missing + " " + EnumSet.complementOf(EnumSet.copyOf(editor)));
    }
}
```
```text
[READ, WRITE] false
[DELETE] [DELETE, ADMIN]
```

### Remember
- One bit for each constant.
- Order of declaration.
- `EnumMap` is the matching map.

### Common wrong answers
- "EnumSet is only shorter to write." It also has a much smaller memory need than a hash table.
- "Create it with `new EnumSet<>()`." The class is abstract. Use the factory methods.

### Follow-ups
- **What does `EnumSet.copyOf` do with an empty list?** It throws an `IllegalArgumentException`, because it cannot know the enum type. With an empty `EnumSet` as argument it works.
- **How does it know the enum type for `noneOf`?** You pass the class: `EnumSet.noneOf(Permission.class)`.

## Which sets can several threads use safely?
id: concurrent-sets
level: advanced
type: concept

### Short answer
For a normal shared set I use `ConcurrentHashMap.newKeySet()`. If the elements must be sorted, I use ConcurrentSkipListSet. For small sets that rarely change, CopyOnWriteArraySet is fine. `Collections.synchronizedSet` works too, but one lock protects every call, and iteration needs a manual lock.

### Explanation
`ConcurrentSkipListSet` is the concurrent partner of `TreeSet`. A **skip list** consists of a sorted linked list with several faster lanes above it. A search starts in the top lane, moves right as far as possible and then goes down. The lanes are chosen by random numbers, so the cost is O(log n) on average.

Why not a concurrent red-black tree? A rotation changes several nodes that lie near the top. Many threads would need the same locks. In a skip list, an insertion changes only a few neighboring links, which is possible with atomic compare-and-set steps and without locks.

Know the limits of concurrent sets:

- Single calls are atomic, sequences are not. Use the result of `add` and not `contains` followed by `add`.
- Iterators are weakly consistent. They never throw a `ConcurrentModificationException` and may or may not show changes made during the iteration.
- `size()` is only an estimate while other threads change the set.
- `addAll` and `removeAll` are not atomic as a whole.
- `null` is not allowed.

### Example
```java run
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class Main {
    public static void main(String[] args) {
        Set<Integer> seen = ConcurrentHashMap.newKeySet();
        AtomicInteger processed = new AtomicInteger();
        try (var pool = Executors.newFixedThreadPool(4)) {
            for (int t = 0; t < 4; t++) {
                pool.execute(() -> {
                    for (int id = 0; id < 1000; id++) {
                        if (seen.add(id)) processed.incrementAndGet();
                    }
                });
            }
        }
        System.out.println(processed.get() + " processed once");

        var open = new ConcurrentSkipListSet<>(Set.of(30, 10, 20));
        for (int ticket : open) {
            if (ticket == 10) open.remove(30);
        }
        System.out.println(open + " " + open.first());
    }
}
```
```text
1000 processed once
[10, 20] 10
```

### Remember
- Unsorted: `ConcurrentHashMap.newKeySet()`. Sorted: `ConcurrentSkipListSet`.
- `add` is check and insertion in one step.
- Iterators are weakly consistent.

### Common wrong answers
- "Use a TreeSet and only synchronize the writes." Readers can meet the tree in the middle of a rotation. Reading needs the same lock.
- "There is a class ConcurrentHashSet." The JDK has none with this name. Use `newKeySet()`.

### Follow-ups
- **What does the lock look like for iterating over a synchronized set?** `synchronized (set) { for (var e : set) ... }`, with the wrapper object itself as the lock.
- **Is a concurrent set enough for several servers?** No. Each server has its own memory. Use a unique key in a database or a shared store.

## What does this program print? BigDecimal in two kinds of sets
id: output-bigdecimal-sets
level: intermediate
type: output

```java
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        List<BigDecimal> prices = List.of(new BigDecimal("1.0"), new BigDecimal("1.00"), new BigDecimal("2"));
        Set<BigDecimal> hash = new HashSet<>(prices);
        Set<BigDecimal> tree = new TreeSet<>(prices);
        System.out.println(hash.size() + " " + tree.size());
        BigDecimal question = new BigDecimal("2.0");
        System.out.println(hash.contains(question) + " " + tree.contains(question));
        System.out.println(tree);
    }
}
```

### Short answer
It prints `3 2`, then `false true`, then `[1.0, 2]`. `BigDecimal.equals` compares value and scale, so 1.0 and 1.00 are different in a HashSet. `compareTo` compares only the value, so a TreeSet treats them as the same.

### Explanation
A `BigDecimal` consists of a whole number and a scale, the count of digits after the point. `1.0` is 10 with scale 1, and `1.00` is 100 with scale 2. For `equals`, both parts must match. This also influences `hashCode`.

`compareTo` answers the mathematical question. The documentation of the class says openly that its natural order is not consistent with `equals`.

In a `TreeSet`, the first element stays. That is why the output shows `1.0`. If the list started with `1.00`, the set would show `1.00`.

In a real system, this problem appears when amounts come from different sources. The database returns `10.00`, a JSON body contains `10`. A `HashSet` or a map with `BigDecimal` keys then has "duplicates". Bring all values to one scale when they enter the system. `stripTrailingZeros()` is another way to get a common form.

### Example
```java run
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        List<BigDecimal> prices = List.of(new BigDecimal("1.0"), new BigDecimal("1.00"), new BigDecimal("2"));
        Set<BigDecimal> hash = new HashSet<>(prices);
        Set<BigDecimal> tree = new TreeSet<>(prices);
        System.out.println(hash.size() + " " + tree.size());
        BigDecimal question = new BigDecimal("2.0");
        System.out.println(hash.contains(question) + " " + tree.contains(question));
        System.out.println(tree);
    }
}
```
```text
3 2
false true
[1.0, 2]
```

### Remember
- `equals`: value and scale. `compareTo`: value only.
- Same data, different set, different size.
- Set one scale at the border of the system.

### Common wrong answers
- "Both sets have two elements, because 1.0 is 1.00." Not for `equals`.
- "The TreeSet prints 1.00, because it is the last one added." The first element stays.

### Follow-ups
- **How do you compare two amounts in an `if`?** `a.compareTo(b) == 0`.
- **How does `stripTrailingZeros()` write 100?** Its `toString()` gives `1E+2`. Use `toPlainString()` for people.

## What does this program print? A set of Short and a removed int
id: output-short-set
level: intermediate
type: output

```java
import java.util.HashSet;
import java.util.Set;

public class Main {
    public static void main(String[] args) {
        Set<Short> ids = new HashSet<>();
        for (short i = 0; i < 5; i++) {
            ids.add(i);
            ids.remove(i - 1);
        }
        System.out.println(ids.size() + " " + ids.contains(3) + " " + ids.contains((short) 3));
    }
}
```

### Short answer
It prints `5 false true`. The expression `i - 1` has the type `int`, so `remove` receives an `Integer`. An `Integer` is never equal to a `Short`, so nothing is removed. For the same reason, `contains(3)` is false.

### Explanation
Two rules meet here:

1. Arithmetic with `short`, `byte` or `char` always gives an `int`.
2. `remove` and `contains` have the parameter type `Object`, not the element type. So the compiler accepts every argument.

`add` is different: its parameter has the element type. `ids.add(i - 1)` would not compile.

Why `Object`? These methods existed before generics. There is also a reason in the design: `equals` can be true for objects of different classes. An `ArrayList` is equal to a `LinkedList` with the same content. A strict type would forbid such questions.

In a `TreeSet<Short>`, the same call would throw a `ClassCastException`, because `Short.compareTo` cannot handle an `Integer`. The tree makes the error visible, the hash set hides it.

The same error happens often with `Set<Long>` and an `int` id. IDEs and tools for static analysis warn about it. Turn these warnings on.

### Example
```java run
import java.util.HashSet;
import java.util.Set;

public class Main {
    public static void main(String[] args) {
        Set<Short> ids = new HashSet<>();
        for (short i = 0; i < 5; i++) {
            ids.add(i);
            ids.remove(i - 1);
        }
        System.out.println(ids.size() + " " + ids.contains(3) + " " + ids.contains((short) 3));
    }
}
```
```text
5 false true
```

### Remember
- `short - int` is an `int`.
- `contains` and `remove` accept any object.
- `Integer`, `Long` and `Short` are never equal to each other.

### Common wrong answers
- "The size is 1, because each previous element is removed." This would need `ids.remove((short) (i - 1))`.
- "It does not compile, because the type is wrong." The parameter type is `Object`.

### Follow-ups
- **Does `Integer.valueOf(3).equals(3L)` return true?** No. 3L becomes a `Long`, and `Integer.equals` accepts only an `Integer`.
- **How would you make the search safe?** Use a small helper method with a typed parameter, or static analysis.

## What does this program print? A range view of a TreeSet
id: output-range-view
level: advanced
type: output

```java
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        TreeSet<Integer> hours = new TreeSet<>(List.of(8, 10, 14, 18));
        SortedSet<Integer> office = hours.subSet(9, 17);
        hours.add(12);
        hours.add(20);
        office.remove(14);
        System.out.println(office + " " + hours);
        try {
            office.add(17);
        } catch (IllegalArgumentException e) {
            System.out.println("not in range");
        }
        System.out.println(office.contains(18) + " " + hours.contains(18));
    }
}
```

### Short answer
It prints `[10, 12] [8, 10, 12, 18, 20]`, then `not in range`, then `false true`. The range is a live view from 9 up to but not including 17. New elements inside the range appear in it, and removing through the view changes the original set.

### Explanation
`subSet(9, 17)` creates a small object with two borders and a reference to the tree. The borders do not have to be elements of the set.

- `hours.add(12)` is inside the range, so the view shows it. 20 is outside.
- `office.remove(14)` goes to the shared tree. The value is gone from both.
- `office.add(17)` is refused, because the upper border is excluded. The view would otherwise contain an element that it cannot show.
- `office.contains(18)` is false, although 18 is in the original set.

Unlike `ArrayList.subList`, the view survives changes of the original set. It stores no positions, only the two borders.

This makes views useful for tasks such as "delete everything older than a week" with `headSet(limit).clear()`. But a view that you return from a method gives the caller write access to your data. Return `Collections.unmodifiableSortedSet(view)` or a copy.

### Example
```java run
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        TreeSet<Integer> hours = new TreeSet<>(List.of(8, 10, 14, 18));
        SortedSet<Integer> office = hours.subSet(9, 17);
        hours.add(12);
        hours.add(20);
        office.remove(14);
        System.out.println(office + " " + hours);
        try {
            office.add(17);
        } catch (IllegalArgumentException e) {
            System.out.println("not in range");
        }
        System.out.println(office.contains(18) + " " + hours.contains(18));
    }
}
```
```text
[10, 12] [8, 10, 12, 18, 20]
not in range
false true
```

### Remember
- Range = borders + shared tree.
- Start included, end excluded.
- `add` outside the range throws `IllegalArgumentException`.

### Common wrong answers
- "The view throws a ConcurrentModificationException after hours.add." Only an iterator that is already running does this.
- "office.add(17) adds to hours and is not shown in office." The view refuses the element.

### Follow-ups
- **How do you include the end?** `hours.subSet(9, true, 17, true)`.
- **What does `subSet(17, 9)` do?** It throws an `IllegalArgumentException`, because the start is greater than the end.

## Why does the iteration order of Set.of change between runs?
id: set-of-order
level: intermediate
type: concept

### Short answer
Because the JDK mixes a random number into the order when it starts. This is intentional. The order of such a set is not specified, and the random part makes sure that nobody depends on it by accident. If I need a stable order, I use LinkedHashSet, TreeSet or a sorted list.

### Explanation
The history explains the decision. `HashSet` also promises no order, but in practice the order is the same in every run for strings and numbers. Programs and tests began to depend on it. When a new JDK version changed the hashing, some of them broke. For the new sets and maps in Java 9, the designers made the order visibly unstable from the start.

Other properties of `Set.of`:

- It cannot be changed: `add` throws an `UnsupportedOperationException`.
- It rejects `null` and duplicates. `Set.of("a", "a")` throws an `IllegalArgumentException`. This is a difference to `Set.copyOf(list)`, which removes duplicates silently.
- It is compact. It stores the elements directly in one array, without entry objects.

The random part is constant during one run. So a local test can pass a hundred times inside one JVM and fail in the next one. If a test is unstable only on the build server, look for text or JSON made from such a set.

### Example
```java run
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        Set<String> units = Set.of("kg", "m", "s");
        System.out.println(units.equals(Set.of("s", "m", "kg")));
        System.out.println(new TreeSet<>(units));
        System.out.println(Set.copyOf(List.of("a", "a")).size());
        System.out.println(new LinkedHashSet<>(List.of("b", "a", "b")));
        try {
            Set.of("a", "a");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
true
[kg, m, s]
1
[b, a]
duplicate element: a
```

### Remember
- Order of `Set.of` and `Map.of`: unspecified and different between runs.
- `Set.of` rejects duplicates, `Set.copyOf` removes them.
- Compare sets with `equals`, not as text.

### Common wrong answers
- "Set.of keeps the order in which I wrote the elements." Only `List.of` does.
- "It is a HashSet that cannot be changed." It is a separate, more compact class.

### Follow-ups
- **How do you get an unmodifiable set with a stable order?** `Collections.unmodifiableSet(new LinkedHashSet<>(list))`. Since Java 21, `Collections.unmodifiableSequencedSet` also keeps methods such as `getFirst`.
- **What does `Collectors.toUnmodifiableSet()` return?** A set with the same rules as `Set.of`, but duplicates in the stream are allowed.

## Payments are missing in a sorted report. How do you find the cause?
id: scenario-missing-payments
level: intermediate
type: scenario

A report shows all payments of a day, sorted by amount. The sum in the report is sometimes lower than the sum in the database. The code collects the payments with `Collectors.toCollection(() -> new TreeSet<>(comparing(Payment::amount)))`. The team suspects the database.

### Short answer
The comparator uses only the amount, so a TreeSet treats two payments with the same amount as one. Of all payments of 9.99, only the first one stays. I prove it by comparing the counts before and after the set. The report should use a sorted list, because it does not need a set at all.

### Explanation
How I would proceed:

1. **Compare numbers step by step.** Rows from the query: 1,000. Elements in the set: 940. So the database is innocent, and the loss is inside the program.
2. **Find a pattern.** List the missing ids. All of them have an amount that appears more than once. This leads directly to the comparator.
3. **Choose the right repair.** Adding `thenComparing(Payment::id)` works. But the better question is: why a set? The ids are unique, so there are no duplicates to remove. A stream with `sorted(...)` and `toList()` says what is meant.
4. **Repair old reports.** Wrong sums may already be used. Tell the people who received them and create the reports again.
5. **Prevent it.** Add a test with two payments of the same amount. Add a check in the job: the number of rows read must equal the number of rows written.

The last point is the most valuable one. Such a check finds this whole class of errors, whatever the cause.

### Example
```java run
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class Main {
    record Payment(int id, long cents) {}

    static long sum(Iterable<Payment> payments) {
        long sum = 0;
        for (Payment p : payments) sum += p.cents();
        return sum;
    }

    public static void main(String[] args) {
        List<Payment> rows = List.of(new Payment(1, 999), new Payment(2, 250), new Payment(3, 999));
        Comparator<Payment> byAmount = Comparator.comparingLong(Payment::cents);

        var set = rows.stream().collect(Collectors.toCollection(() -> new TreeSet<>(byAmount)));
        List<Payment> list = rows.stream().sorted(byAmount.thenComparingInt(Payment::id)).toList();
        System.out.println(sum(rows) + " " + sum(set) + " " + sum(list));
        System.out.println(rows.stream().filter(p -> set.stream().noneMatch(p::equals)).toList());
    }
}
```
```text
2248 1249 2248
[Payment[id=3, cents=999]]
```

The search for missing payments uses `noneMatch` with `equals`. `set.contains` would answer true and hide the error.

### Remember
- Sorted output needs a sort, not a set.
- Count rows before and after each step.
- Test with equal sort values.

### Common wrong answers
- "Change the query, it returns duplicates." The rows are different payments with the same amount.
- "Use a HashSet." Then nothing is lost, but the report is no longer sorted.

### Follow-ups
- **Why did the tests not find it?** The test data had only different amounts. Choose test data that contains equal values on purpose.
- **Would a `TreeMap` from amount to payment have the same problem?** Yes. The later payment even replaces the earlier value. Use a map to a list if you must group by amount.

## A set of 200 million ids does not fit in memory. What are your options?
id: scenario-huge-id-set
level: advanced
type: scenario

A service must answer "was this customer id already contacted?". It loads all contacted ids into a `HashSet<Long>` at startup. The number grows to 200 million, and the service runs out of memory. What do you propose?

### Short answer
Each entry in a HashSet of `Long` costs more than 50 bytes, so this set needs about 11 GB. First I ask if the set must be in memory at all. If yes, I use a structure for primitive values: a sorted `long[]` needs 1.6 GB, a bit set even less if the ids are dense. A Bloom filter helps if rare wrong "yes" answers can be checked elsewhere.

### Explanation
Start with the calculation, for compressed references: an entry of 32 bytes, a `Long` of 16 bytes, and a table with 268 million slots of 4 bytes. For a heap above about 32 GB, references usually need 8 bytes, and the entries become larger.

Options, from simple to special:

- **Ask the database.** An index lookup for each request may be fast enough. No startup time, always up to date.
- **Sorted `long[]`.** 8 bytes for each id, search in O(log n), about 28 steps. Good if the data changes only once a day. New ids go into a small additional set.
- **`BitSet`.** One bit for each possible id. If the ids lie between 0 and 500 million, this is about 62 MB. It works only for dense ids that are not too large, because the index is an `int`. For ids with large gaps, compressed bitmaps from a library are better.
- **Library sets for primitive `long` values.** No objects, similar use as before.
- **Bloom filter.** A small bit structure that answers "surely not" or "maybe". Only "maybe" needs a check in the database. It never misses an id that was added.

Finally, name the operational side: startup time, several server instances with a copy each, and what happens during an update.

### Example
```java run
import java.util.Arrays;
import java.util.BitSet;

public class Main {
    public static void main(String[] args) {
        long n = 200_000_000L;
        long hashSetBytes = n * (32 + 16) + (1L << 28) * 4;
        System.out.println("HashSet<Long>: " + hashSetBytes / 100_000_000 / 10.0 + " GB");
        System.out.println("long[]: " + n * 8 / 1_000_000 + " MB");
        System.out.println("bits for 500 million ids: " + 500_000_000L / 8 / 1_000_000 + " MB");

        long[] contacted = {7, 42, 1_000_000_007L};
        System.out.println(Arrays.binarySearch(contacted, 42) >= 0);
        BitSet dense = new BitSet();
        dense.set(42);
        System.out.println(dense.get(42) + " " + dense.get(43));
    }
}
```
```text
HashSet<Long>: 10.6 GB
long[]: 1600 MB
bits for 500 million ids: 62 MB
true
true false
```

### Remember
- Boxed values and entries cost much more than the data.
- Know the shape of the ids: dense or with gaps, fixed or changing.
- Sometimes the best set is an index in the database.

### Common wrong answers
- "Give the JVM 32 GB and it is solved." It delays the problem, and above about 32 GB each reference gets larger.
- "Use a TreeSet to save memory." Its entries are larger, 40 bytes each.

### Follow-ups
- **What does a Bloom filter cost?** About 10 bits for each element give a wrong "maybe" in around 1% of the cases. For 200 million ids this is about 250 MB.
- **Can you remove an id from a simple Bloom filter?** No. A bit may belong to several ids. You must build it again or use a variant with counters.

## Find the longest run of consecutive numbers
id: coding-longest-run
level: advanced
type: coding

You get an unsorted array of day numbers on which a customer was active. Find the length of the longest run of days without a gap. The solution should take O(n) time.

- `[100, 4, 200, 1, 3, 2]` gives 4, because of the days 1, 2, 3 and 4
- `[5, 5, 6]` gives 2, duplicates do not count
- An empty array gives 0

Explain why your solution is linear although it contains a loop inside a loop.

### Short answer
I put all numbers into a HashSet. Then I look only at numbers that start a run, which means that `n - 1` is not in the set. From there I count upwards. Each number is visited at most twice, so the time is O(n) on average, with O(n) space.

### Explanation
The simple way is to sort first: O(n log n). It is short, needs less extra memory, and is often good enough. Mention it, then show the linear solution.

The check for the start is the important idea. Without it, the program would count from each number again. For 1 to n this would be n + (n - 1) + ... steps, so O(n²). With the check, the inner loop runs only for the first element of each run, and all runs together have at most n elements.

Go through the **set** and not through the array. If the start value appears many times in the array, the inner loop would be repeated for each copy, and the time would be O(n²) again.

A detail for senior candidates is overflow. For `Integer.MIN_VALUE`, `n - 1` becomes the largest `int`. For `Integer.MAX_VALUE`, counting up starts again at the smallest one. The solution uses `long` to be correct for all input.

### Solution
```java run
import java.util.HashSet;
import java.util.Set;

public class Main {
    static int longestRun(int... days) {
        Set<Long> all = HashSet.newHashSet(days.length);
        for (int day : days) all.add((long) day);

        int best = 0;
        for (long day : all) {
            if (all.contains(day - 1)) continue;
            long end = day;
            while (all.contains(end + 1)) end++;
            best = (int) Math.max(best, end - day + 1);
        }
        return best;
    }

    public static void main(String[] args) {
        System.out.println(longestRun(100, 4, 200, 1, 3, 2));
        System.out.println(longestRun(5, 5, 6));
        System.out.println(longestRun());
        System.out.println(longestRun(Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE + 1));
    }
}
```
```text
4
2
0
2
```

### Remember
- Count only from the start of a run.
- Go through the set, not through the array.
- Think about the borders of `int`.

### Common wrong answers
- "Two nested loops mean O(n²)." Count the total work: each number belongs to exactly one run.
- "Use a TreeSet, then it is sorted." Correct result, but O(n log n).

### Follow-ups
- **How do you return the run itself?** Remember the start value and the length of the best run.
- **What if the numbers arrive one by one?** Keep a map from the borders of each run to its length and join neighboring runs when a number arrives.

## Build a booking calendar that rejects overlapping times
id: coding-booking-calendar
level: advanced
type: coding

Write a class `Calendar` for one meeting room with a method `boolean book(int start, int end)`. The time is from `start` up to but not including `end`. The method stores the booking and returns `true` if it does not overlap with an existing one. Otherwise it returns `false`.

- `book(10, 20)` gives true
- `book(15, 25)` gives false, it overlaps
- `book(20, 30)` gives true, it starts when the first ends
- `book(5, 10)` gives true
- `start >= end` is an error

The room may have many thousands of bookings. Use a `TreeSet`.

### Short answer
I keep the bookings in a TreeSet sorted by start. A new booking can only overlap with its direct neighbors: the last one that starts before or at its start, and the next one. I find both with `floor` and `ceiling` and compare the times. Each call takes O(log n).

### Explanation
Why are two neighbors enough? The stored bookings do not overlap, so their ends are sorted in the same way as their starts. If the neighbor before ends in time, all earlier ones do as well.

The conditions are:

- before: `before.end() > start` means overlap;
- after: `after.start() < end` means overlap.

Because the end is excluded, `==` is allowed in both cases. This is the most common mistake in the task.

The comparator uses only the start. Normally I would warn about this. Here it is correct, because two stored bookings can never have the same start: they would overlap.

The simple solution compares with all bookings, O(n) for each call. For a few hundred bookings this is fine, and you should say so.

In a real system, bookings are stored in a database and several servers book at the same time. A check in memory cannot prevent double bookings there. The rule needs a transaction with a lock or a constraint in the database.

### Solution
```java run
import java.util.Comparator;
import java.util.TreeSet;

public class Main {
    record Booking(int start, int end) {
        Booking {
            if (start >= end) throw new IllegalArgumentException("start must be before end");
        }
    }

    static class Calendar {
        private final TreeSet<Booking> bookings = new TreeSet<>(Comparator.comparingInt(Booking::start));

        boolean book(int start, int end) {
            Booking wanted = new Booking(start, end);
            Booking before = bookings.floor(wanted);
            if (before != null && before.end() > start) return false;
            Booking after = bookings.ceiling(wanted);
            if (after != null && after.start() < end) return false;
            return bookings.add(wanted);
        }
    }

    public static void main(String[] args) {
        Calendar room = new Calendar();
        System.out.println(room.book(10, 20) + " " + room.book(15, 25) + " " + room.book(20, 30));
        System.out.println(room.book(5, 10) + " " + room.book(1, 50) + " " + room.book(10, 11));
        try {
            room.book(8, 8);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
true false true
true false false
start must be before end
```

### Remember
- Only the two neighbors can overlap.
- Excluded end: `>` and `<`, not `>=` and `<=`.
- Memory checks do not protect a shared database.

### Common wrong answers
- "Search with `contains`." It finds only bookings with the same start.
- "Check only the booking before." `book(1, 50)` would then be accepted.

### Follow-ups
- **How do you cancel a booking?** `bookings.remove(...)` with the same start, O(log n). Check that the end matches too, because the comparator ignores it.
- **What if up to three bookings may overlap?** Store the changes in a `TreeMap` from time to +1 or -1 and add them up in order. The sum must never pass three.

## Compare two product lists and report what changed
id: coding-snapshot-diff
level: intermediate
type: coding

A shop imports a product list each night. Write a method that compares the old and the new list and reports three sorted sets of product numbers: added, removed and changed. A product is changed if its number exists in both lists but its price is different.

- Old: `A=100, B=200, C=300`
- New: `B=250, C=300, D=400`
- Result: added `[D]`, removed `[A]`, changed `[B]`

The lists can contain 100,000 products. Do not change the input.

### Short answer
Both inputs are maps from number to price. Added is the new key set without the old one, and removed is the opposite. For changed, I go through the common keys and compare the values. With hash maps this takes O(n) on average, plus the sorting of the results.

### Explanation
The view `keySet()` supports `removeAll` and `retainAll`, but these calls would delete entries from the **input map**. This is the trap in the task. Copy the keys into a new set first.

A `TreeSet` for the result gives sorted output. The results are usually small compared to the input, so the extra cost is not important.

Compare the prices with `equals` and not with `!=`. The values are `Integer` objects. For larger numbers, `!=` compares references and reports changes that do not exist. This error is not visible with test prices up to 127, because small values are cached.

The three sets never overlap, so each product appears at most once in the report. A good test checks this and also the case of an empty old list: everything is added.

### Solution
```java run
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    record Diff(Set<String> added, Set<String> removed, Set<String> changed) {}

    static Diff compare(Map<String, Integer> before, Map<String, Integer> now) {
        Set<String> added = new TreeSet<>();
        Set<String> changed = new TreeSet<>();
        now.forEach((number, price) -> {
            Integer oldPrice = before.get(number);
            if (oldPrice == null) added.add(number);
            else if (!oldPrice.equals(price)) changed.add(number);
        });
        Set<String> removed = new TreeSet<>();
        for (String number : before.keySet()) {
            if (!now.containsKey(number)) removed.add(number);
        }
        return new Diff(added, removed, changed);
    }

    public static void main(String[] args) {
        Map<String, Integer> before = Map.of("A", 100, "B", 200, "C", 300);
        Map<String, Integer> now = Map.of("B", 250, "C", 300, "D", 400);
        System.out.println(compare(before, now));
        System.out.println(compare(Map.of(), before));
    }
}
```
```text
Diff[added=[D], removed=[A], changed=[B]]
Diff[added=[A, B, C], removed=[], changed=[]]
```

### Remember
- `keySet()` is a view. Changing it changes the map.
- Compare boxed numbers with `equals`.
- Look up in a hash structure, never in a list.

### Common wrong answers
- "Call `now.keySet().removeAll(before.keySet())`." This deletes the entries from the map `now`.
- "Compare each old product with each new one." For 100,000 products this means ten billion comparisons.

### Follow-ups
- **What if the price can be `null`?** Then `get` returning `null` does not mean "missing". Use `containsKey` and `Objects.equals`.
- **What if the lists have 500 million products?** Sort both files by number and go through both files together, line by line. Only one line of each file is in memory.
