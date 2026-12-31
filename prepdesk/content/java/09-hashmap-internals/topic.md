---
title: HashMap internals
day: 3
minutes: 50
summary: Explain how a HashMap finds a value, what happens on a collision and a resize, and which bugs this causes in production.
---
## In simple words

A `HashMap` stores pairs: a **key** and its **value**. You give it the key, and it returns the value almost at once, even with a million entries.

Think of a post office with numbered boxes. A clerk does not search all boxes for your letter. A fixed rule turns your name into a box number, and the clerk looks only there. If two names lead to the same box, the clerk checks the names on the few letters inside.

A `HashMap` works the same way:

1. A rule turns the key into a number. That is `hashCode()`.
2. The number selects one box, called a **bucket**.
3. Inside the bucket, `equals()` finds the exact key.

This is why the class of your keys needs correct `hashCode()` and `equals()` methods. The first finds the box, the second finds the letter.

## In detail

The map is an array. Each position is a bucket and holds nothing, one entry, or several entries. An entry (called `Node` in the source) keeps four things: the hash, the key, the value and a reference to the next entry.

| Operation | Average | Worst case since Java 8 |
|---|---|---|
| `get`, `put`, `remove`, `containsKey` | O(1) | O(log n) if keys are comparable |
| `containsValue` | O(n) | O(n) |
| Iterating | O(capacity + size) | O(capacity + size) |

Three numbers control the map:

- **Capacity** is the length of the array. It is always a power of two and starts at 16.
- **Load factor** says how full the map may become. The default is 0.75.
- **Threshold** is capacity × load factor. With the defaults it is 12, so adding the 13th entry makes the array grow.

A `HashMap` allows one `null` key, which always goes to bucket 0, and any number of `null` values. It promises no order, and the order can change after a resize. It is not safe for use by several threads.

## Internal working

### Finding the bucket

`put` and `get` start with the same steps:

```diagram flow From a key to its bucket
key.hashCode() -> mix in the high bits -> (n - 1) & hash -> bucket
```

The mixing step is one line in the JDK:

```java
static int hash(Object key) {
    int h;
    return (key == null) ? 0 : (h = key.hashCode()) ^ (h >>> 16);
}
```

**Why mix?** The index is `(n - 1) & hash`. With 16 buckets, `n - 1` is `1111` in binary, so only the lowest four bits matter. Keys that differ only in their high bits would all land in one bucket. The shift copies the influence of the high 16 bits into the low ones, at almost no cost.

**Why a power of two?** Then `(n - 1) & hash` gives the same result as a remainder for non-negative numbers, without a division. It also makes growing cheap, as you will see.

### Collisions

Two different keys can lead to the same bucket. Their hash codes may be equal, or only the bits used for the index are. The strings `"FB"` and `"Ea"` have the same hash code, 2236.

```diagram cells Two keys in one bucket, table with 16 buckets
bucket | 0 | … | 12 | … | 15
entries |  |  | *"FB" → "Ea"* |  | "x"
```

`put` walks through the bucket. For each entry it first compares the stored hash, which is a fast number comparison. Only if the hashes are equal does it check `==` and then `equals()`. If the key is found, the value is replaced and the old value is returned. If not, a new entry is added at the end.

### From list to tree

A long list makes `get` slow. When an entry is added to a bucket that already holds 8, the map reacts:

- If the table has fewer than 64 buckets, it **grows**, because the table is probably just too small.
- Otherwise the bucket becomes a **red-black tree**, where a search takes O(log n) steps.

When a resize leaves 6 or fewer entries in a tree bucket, it becomes a list again. The gap between 8 and 6 prevents a bucket from switching back and forth.

The tree orders entries by hash. For equal hashes it uses `compareTo` if the keys implement `Comparable`. Without that, a search among equal hashes may have to visit both branches. Trees are rare: with good hash codes, 8 entries in one bucket almost never happen.

### Growing

When the size passes the threshold, the array doubles. Each entry must move or stay, and one bit decides:

```diagram cells Growing from 16 to 32 buckets
hash (low bits) | 0 1100 | 1 1100
bucket of 16 | 12 | 12
bucket of 32 | *12, stays* | *28, moves by 16*
```

The new bucket is either the same index or the index plus the old capacity. No hash code is calculated again, because the entry stores it.

## Real-world examples

- **A cache for one request.** Prices already loaded for a cart are kept in a map from product number to price, so each price is read only once.
- **Counting.** `counts.merge(word, 1, Integer::sum)` counts words, error codes or logins for each user.
- **Joining two lists in memory.** Orders and customers come from different services. Put the customers in a map by id, then look up each order's customer. This turns O(n × m) into O(n + m).
- **Dispatch tables.** A map from message type to handler replaces a long `switch` and lets you register handlers at startup.

## Code walkthrough

This small program shows a collision, a replaced value and a lost key.

```java run
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class Main {
    static final class Point {
        int x;
        Point(int x) { this.x = x; }
        @Override public boolean equals(Object o) { return o instanceof Point p && p.x == x; }
        @Override public int hashCode() { return Objects.hash(x); }
    }

    public static void main(String[] args) {
        Map<String, Integer> stock = new HashMap<>();
        stock.put("FB", 1);
        stock.put("Ea", 2);
        System.out.println("FB".hashCode() == "Ea".hashCode());
        System.out.println(stock.get("FB") + " " + stock.get("Ea"));
        System.out.println(stock.put("FB", 5));

        Map<Point, String> names = new HashMap<>();
        Point p = new Point(1);
        names.put(p, "start");
        p.x = 2;
        System.out.println(names.get(p) + " " + names.get(new Point(1)) + " " + names.size());
    }
}
```

```text
true
1 2
1
null null 1
```

1. `"FB"` and `"Ea"` have equal hash codes, so both go to the same bucket.
2. Both values are still found, because `equals()` tells the keys apart.
3. `put` on an existing key replaces the value and returns the **old** one, 1.
4. The key object `p` is changed after it was stored. Its hash code changes, but the entry stays in its old bucket with the old stored hash.
5. `names.get(p)` uses the new hash and does not find the entry. `names.get(new Point(1))` has the right hash, but `equals()` compares 1 with the changed 2 and fails.
6. The size is still 1. The entry exists, uses memory, and cannot be reached by any lookup.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| Constant time on average for reading and writing | No order, and iteration order may change after a resize |
| Works with any key that has correct `equals` and `hashCode` | Wrong or changing keys fail silently |
| Allows `null` as key and value | Not safe for several threads |
| Protected against very bad hash codes by trees | Uses more memory than an array or a sorted array of pairs |

Memory is easy to forget. Each entry is its own object with a header, a hash and three references: often 32 bytes, plus the boxed key and value. For a map with millions of `Integer` pairs, a plain array or a library with primitive maps needs only a fraction of that.

## Comparison

| | `HashMap` | `LinkedHashMap` | `TreeMap` | `ConcurrentHashMap` | `Hashtable` |
|---|---|---|---|---|---|
| Order | None | Insertion or access | Sorted by key | None | None |
| `get` and `put` | O(1) average | O(1) average | O(log n) | O(1) average | O(1) average |
| `null` key | One | One | Not with natural order | No | No |
| `null` value | Yes | Yes | Yes | No | No |
| Several threads | No | No | No | Yes | Yes, with one lock for everything |
| Use it for | The default | LRU caches, stable output | Ranges and nearest keys | Shared maps | Nothing new |

`ConcurrentHashMap` forbids `null` for a reason: `get` returning `null` could mean "missing" or "stored as null". In a single thread you can ask `containsKey` afterwards. With several threads the answer may change in between.

## Common mistakes

- **Overriding `equals` without `hashCode`.** Equal keys then land in different buckets, and lookups fail.
- **Using mutable keys.** A key changed after `put` is lost, as the program above shows.
- **Sharing a `HashMap` between threads.** Updates disappear, and the size becomes wrong. Before Java 8, two threads resizing at the same time could even create a cycle and an endless loop.
- **Setting the capacity to the expected size.** `new HashMap<>(1000)` gets 1,024 buckets and a threshold of 768, so it still grows once. Use `HashMap.newHashMap(1000)` since Java 19.
- **Calling `containsKey` and then `get`.** That is two searches. Use `getOrDefault`, `computeIfAbsent` or one `get` with a `null` check.
- **Changing the map inside its own `computeIfAbsent` function.** `HashMap` detects many cases and throws `ConcurrentModificationException`.

## Best practices

1. Use immutable keys: `String`, `Integer`, enums, or a record of such values.
2. Declare the variable as `Map`, not `HashMap`, so that you can change the implementation.
3. Give a size when you know it, with `HashMap.newHashMap(expected)`.
4. Use `EnumMap` for enum keys. It is an array inside, smaller and faster.
5. Use `merge` for counting and `computeIfAbsent` for groups.
6. Use `Map.of` or `Map.copyOf` for data that must not change.
7. Never rely on iteration order. If tests or output need order, use `LinkedHashMap` or `TreeMap`.

## Production scenarios

### Memory grows until the service restarts

A static map serves as a cache, and nothing removes entries. A heap dump shows one `HashMap$Node[]` holding most of the heap.

- **First check:** does the key have correct `equals` and `hashCode`? Without them, each `put` adds a new entry, even for the "same" key.
- **Then:** is there a limit? A map is not a cache. A cache needs a maximum size or an expiry time.
- **Fix:** a caching library with a size limit, or a bounded `LinkedHashMap` for simple cases.

### One request type is slow, and the processor is busy

Thread dumps show many threads inside `HashMap.getNode` or `TreeNode.find`. The key class returns the same `hashCode()` for many objects, for example because it uses only a country code. The map still works, but each lookup searches a huge bucket. Include the fields that really differ.

### A count is sometimes too low

Several threads call `counts.put(k, counts.get(k) + 1)` on a shared `HashMap`. Changing only the type to `ConcurrentHashMap` does not repair this, because reading and writing remain two steps. Use `counts.merge(k, 1, Integer::sum)` on a `ConcurrentHashMap`, which is atomic for the key.

## Quick revision

- Array of buckets. Index = `(n - 1) & (h ^ (h >>> 16))`.
- `hashCode` finds the bucket, `equals` finds the key.
- Start 16 buckets, load factor 0.75, grows at the 13th entry, always doubles.
- Tree when a bucket passes 8 entries **and** the table has at least 64 buckets. Back to a list at 6 or fewer during a resize.
- After growing, an entry stays at its index or moves by the old capacity.
- One `null` key, in bucket 0. No order. Not safe for threads.
- `put` returns the previous value or `null`.
- Keys must not change while they are in the map.
