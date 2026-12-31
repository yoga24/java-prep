## How does HashMap work internally?
id: how-it-works
level: basic
type: concept

### Short answer
A HashMap is an array of buckets. It takes the key's `hashCode()`, mixes the bits and uses them to choose a bucket. Inside the bucket it finds the key with `equals()`. If several keys share a bucket, they form a list, which becomes a balanced tree when it gets long. On average, `get` and `put` take constant time.

### Explanation
A strong answer follows one `put` from start to end:

1. If the table does not exist yet, it is created with 16 buckets. The constructor does not create it.
2. The hash is `h ^ (h >>> 16)`, so that high bits influence the bucket.
3. The index is `(n - 1) & hash`, which works because `n` is a power of two.
4. An empty bucket gets the new entry directly.
5. Otherwise the map compares the stored hash first, then `==`, then `equals()`. A matching key gets the new value.
6. Without a match, the entry is added to the list or tree.
7. If the size is now above the threshold, the table doubles.

Tell it in this order and stop. The interviewer will choose where to go deeper: collisions, trees, resizing or threads.

### Example
```java
Map<String, Integer> ages = new HashMap<>();
Integer before = ages.put("Mia", 30);   // null, the key is new
Integer old = ages.put("Mia", 31);      // 30, the value is replaced
int age = ages.getOrDefault("Tom", -1); // -1, the key is missing
```

### Remember
- `hashCode` chooses the bucket, `equals` chooses the entry.
- The table is created on the first `put`.
- The stored hash is compared before `equals`, which saves time.

### Common wrong answers
- "HashMap compares hash codes to decide that keys are equal." Equal hash codes only mean "maybe". `equals` decides.
- "get is always O(1)." It is O(1) on average. In the worst case it is O(log n), or O(n) for keys that cannot be compared.

### Follow-ups
- **When is the array created?** On the first `put`, not in the constructor.
- **What does put return?** The previous value for the key, or `null` if there was none.
- **How is a null key handled?** Its hash is defined as 0, so it lives in bucket 0.

## What is the load factor, and why is the default 0.75?
id: load-factor
level: basic
type: concept

### Short answer
The load factor says how full the map may get before it grows. With 0.75 and 16 buckets, the map doubles when the 13th entry is added. The value 0.75 is a compromise: a higher one saves memory but causes more collisions, a lower one does the opposite.

### Explanation
The threshold is capacity × load factor. The documentation of `HashMap` calls 0.75 "a good tradeoff between time and space costs". With well-spread hash codes, the number of entries in a bucket then follows a Poisson distribution. Most buckets hold zero or one entry, and 8 entries are extremely unlikely.

In practice you almost never change the load factor. The useful setting is the initial size. If you know that 10,000 entries will come, create the map with `HashMap.newHashMap(10_000)`. This avoids about ten rounds of doubling and moving.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    static int tableSizeFor(int expected) {
        int capacity = 16;
        while (capacity * 0.75 < expected) capacity *= 2;
        return capacity;
    }
    public static void main(String[] args) {
        System.out.println(tableSizeFor(12) + " " + tableSizeFor(13) + " " + tableSizeFor(1000));
        Map<String, Integer> map = HashMap.newHashMap(1000);   // since Java 19
        System.out.println(map.isEmpty());
    }
}
```
```text
16 32 2048
true
```

### Remember
- Threshold = capacity × load factor.
- `new HashMap<>(n)` sets the capacity, not the number of entries that fit.
- `HashMap.newHashMap(n)` does the calculation for you.

### Common wrong answers
- "The map grows when it is full." It grows at 75%, counted in entries, even if many buckets are empty.
- "A load factor of 1.0 is faster because it uses less memory." Fewer resizes, but longer buckets for every later lookup.

### Follow-ups
- **Does removing entries shrink the table?** No. A map that was once huge keeps its large array. Create a new map to release it.
- **Can the load factor be above 1?** Yes. Buckets can hold several entries, so 2.0 is allowed, but lookups get slower.

## What happens when two keys land in the same bucket?
id: same-bucket
level: basic
type: concept

### Short answer
That is a collision. Both entries are kept in the same bucket, linked as a list. For a lookup, the map goes through the bucket and uses the stored hash and `equals()` to find the right key. If the list grows past 8 entries and the table has at least 64 buckets, it becomes a red-black tree.

### Explanation
There are two kinds of collision, and mentioning both shows depth:

- **Equal hash codes**, such as `"FB"` and `"Ea"`. No table size separates these keys.
- **Different hash codes, same index**, because only some bits are used. Growing the table often separates them.

This explains the rule about 64 buckets. In a small table, collisions are usually of the second kind, so growing is the better answer. A tree entry needs about twice the memory of a list entry, so trees are only used when they help.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        System.out.println("FB".hashCode() + " " + "Ea".hashCode());
        Map<String, Integer> m = new HashMap<>();
        m.put("FB", 1);
        m.put("Ea", 2);
        System.out.println(m.size() + " " + m.get("FB") + " " + m.get("Ea"));
    }
}
```
```text
2236 2236
2 1 2
```

### Remember
- A collision never overwrites a different key.
- New entries go to the end of the list since Java 8.
- Tree needs both: more than 8 in the bucket, at least 64 buckets.

### Common wrong answers
- "The second value replaces the first." Only if the keys are equal by `equals`.
- "Java looks for the next free position." That is open addressing. `HashMap` uses chaining. `IdentityHashMap` does probe for the next position.

### Follow-ups
- **What if all keys return the same hash code?** The map stays correct but slow: all entries share one bucket, which becomes a tree.
- **How does the tree order keys with equal hashes?** By `compareTo` if they are `Comparable` with each other, otherwise by class name and identity hash code.

## Why must equals and hashCode be overridden together for keys?
id: equals-hashcode-contract
level: intermediate
type: concept

### Short answer
Because the map first uses `hashCode` to choose the bucket and only then `equals`. If two equal keys have different hash codes, the map usually looks in the wrong bucket and never calls `equals`. The entry seems to be missing, and duplicates appear.

### Explanation
The contract has one direction that matters here: **equal objects must have equal hash codes**. The opposite is not required.

If you override only `equals`, the inherited `hashCode` differs from object to object. A lookup with a new but equal key then normally fails. "Normally" is important: by chance both hash codes may match, so the bug can hide in a small test.

If you override only `hashCode`, the bucket is right, but the inherited `equals` compares identity. The lookup fails as well.

A record generates both from its components. For most keys that is the best answer today.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    static class OnlyHash {
        final int id;
        OnlyHash(int id) { this.id = id; }
        @Override public int hashCode() { return id; }
    }
    record Id(int id) {}

    public static void main(String[] args) {
        Map<Object, String> m = new HashMap<>();
        m.put(new OnlyHash(1), "a");
        m.put(new Id(1), "b");
        System.out.println(m.get(new OnlyHash(1)));
        System.out.println(m.get(new Id(1)));
    }
}
```
```text
null
b
```

### Remember
- Equal objects need equal hash codes.
- Unequal objects may share a hash code. It costs speed, not correctness.
- Use records for composite keys.

### Common wrong answers
- "Without hashCode the program does not compile." It compiles and fails silently.
- "Different objects must have different hash codes." Impossible in general: there are only 2³² values.

### Follow-ups
- **Is returning a constant from hashCode legal?** Yes, it satisfies the contract. All entries then share one bucket.
- **Which fields belong in hashCode?** Only fields that `equals` uses, and preferably ones that never change.

## Why is the capacity always a power of two?
id: power-of-two
level: intermediate
type: concept

### Short answer
Because then the bucket index can be calculated with `(n - 1) & hash` instead of a slower remainder. It also makes growing simple: when the table doubles, one extra bit decides whether an entry stays or moves by the old capacity.

### Explanation
For a power of two, `n - 1` is a row of ones in binary: 15 is `1111`. The `&` keeps exactly the low bits. It also never gives a negative index, while `%` can, because hash codes may be negative.

The price is that only low bits count, so weak hash codes collide more. This is why `HashMap` mixes in the high bits with `h ^ (h >>> 16)`. `Hashtable` made the other choice. It starts with 11 buckets and uses a remainder.

If you ask for a capacity of 100, you get 128. The map always rounds up.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        int n = 16, hash = -7;
        System.out.println((n - 1) & hash);
        System.out.println(hash % n);
        System.out.println(Math.floorMod(hash, n));
    }
}
```
```text
9
-7
9
```

### Remember
- `(n - 1) & hash` equals `Math.floorMod(hash, n)` when `n` is a power of two.
- A requested capacity is rounded up.
- The high bits are mixed in because only low bits choose the bucket.

### Common wrong answers
- "It is for memory alignment." The reason is the index calculation and cheap resizing.
- "`&` and `%` always give the same result." Not for negative numbers.

### Follow-ups
- **What is the largest table?** 2³⁰ buckets. After that the map stops growing and buckets get longer.
- **Why shift by 16?** An `int` has 32 bits, so this folds the upper half into the lower half with one cheap step.

## What exactly happens during a resize?
id: resize
level: advanced
type: concept

### Short answer
The table doubles, and each bucket is split into two groups by one bit of the stored hash. Entries with a 0 in that bit keep their index. The others move to index + old capacity. No hash code is calculated again. A single `put` that triggers this costs O(n), but spread over all inserts, a `put` is still O(1).

### Explanation
Take 16 buckets that become 32. The old mask is `01111` and the new one is `11111`. Only the fifth bit is new, so `hash & oldCapacity` answers the question "stay or move?".

The relative order inside each group is preserved. Before Java 8, entries were moved one by one to the front of the new list, which reversed them. Two threads doing this at the same time could create a cycle, and a later `get` would then never end. The current algorithm avoids that cycle, but a `HashMap` is still not safe for threads: updates can be lost.

For latency-sensitive code, the important point is the pause. Growing from 8 to 16 million buckets moves every entry inside one unlucky `put`. Setting the size up front avoids that.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        int oldCapacity = 16;
        for (int hash : new int[] {12, 28, 44, 60}) {
            int before = hash & (oldCapacity - 1);
            int after = hash & (2 * oldCapacity - 1);
            System.out.println(hash + ": " + before + " -> " + after
                    + ((hash & oldCapacity) == 0 ? " stays" : " moves"));
        }
    }
}
```
```text
12: 12 -> 12 stays
28: 12 -> 28 moves
44: 12 -> 12 stays
60: 12 -> 28 moves
```

### Remember
- New index = old index, or old index + old capacity.
- `hash & oldCapacity` decides.
- One slow `put`, but constant time on average over many.

### Common wrong answers
- "All keys are hashed again with hashCode()." The hash is stored in the entry.
- "Java 8 made HashMap safe for threads." It removed one famous endless loop. Lost updates remain.

### Follow-ups
- **What does amortized O(1) mean?** Doubling costs n moves after n cheap inserts, so on average each insert pays a constant share.
- **What happens to a tree bucket in a resize?** It is split as well. A part with 6 or fewer entries becomes a list again.

## When does a bucket become a tree, and why 8 and 64?
id: treeify
level: advanced
type: concept

### Short answer
When an entry is added to a bucket that already has 8 and the table has at least 64 buckets. In a smaller table the map grows instead. With good hash codes, 8 entries in a bucket are so rare that a tree is a protection against bad or hostile keys, not a normal state.

### Explanation
The comments in the JDK source give the reasoning. With random hash codes and a load factor of 0.75, the chance that a bucket holds 8 entries is about 0.00000006. If it happens anyway, the hash codes are probably bad.

A tree entry needs about twice the memory of a normal one, so using trees everywhere would be wasteful. For a few entries a list is also just as fast.

This is a security topic too. Before Java 8, an attacker could send thousands of request parameters whose names had equal hash codes. Each lookup became O(n), and one small request kept a processor busy. With `String` keys, which are `Comparable`, the worst case is now O(log n).

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    record Bad(int id) implements Comparable<Bad> {
        @Override public int hashCode() { return 1; }
        @Override public int compareTo(Bad o) { return Integer.compare(id, o.id); }
    }
    public static void main(String[] args) {
        Map<Bad, Integer> m = new HashMap<>();
        for (int i = 0; i < 50_000; i++) m.put(new Bad(i), i);
        System.out.println(m.size() + " " + m.get(new Bad(49_999)));
    }
}
```
```text
50000 49999
```

All 50,000 keys share one bucket, and the program still ends quickly, because the keys are comparable. Remove `Comparable`, and it becomes very slow.

### Remember
- More than 8 in the bucket and at least 64 buckets.
- Back to a list only at 6 or fewer, during a resize or when removal leaves a tiny tree.
- Trees need `Comparable` keys to be fast for equal hashes.

### Common wrong answers
- "At 8 entries in the map." It is about one bucket, not the whole map.
- "HashMap uses a tree like TreeMap, so it is sorted." The tree is inside one bucket. Iteration still has no useful order.

### Follow-ups
- **Why is the way back at 6 and not 8?** The gap stops a bucket from converting on every add and remove.
- **What happens if keys are not Comparable?** The tree falls back to class names and identity hash codes. Searching equal hashes may then visit the whole tree.

## What happens if you change a key after putting it in the map?
id: mutable-key
level: intermediate
type: tricky

### Short answer
The entry is lost. It stays in the bucket of the old hash. A lookup with the changed key uses the new hash and normally does not find it. A lookup with the old value finds the bucket, but `equals` fails. The entry still counts in `size()` and stays in memory.

### Explanation
The map stores the hash when the entry is created and never checks it again. So the key object and the entry disagree from that moment on.

The entry is still visible while iterating, which confuses people: `keySet()` shows the key, but `containsKey` for that same object returns `false`. Even `keySet().remove(key)` fails. Only an iterator that is standing on the entry can help. In some JDK versions even that fails, because it removes by the key's hash.

This is a real memory leak in caches whose keys are mutable entities.

### Example
```java run
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<List<String>, Integer> m = new HashMap<>();
        List<String> key = new ArrayList<>(List.of("a"));
        m.put(key, 1);
        key.add("b");
        System.out.println(m.containsKey(key));
        System.out.println(m.containsKey(List.of("a")));
        System.out.println(m.keySet());
    }
}
```
```text
false
false
[[a, b]]
```

### Remember
- The hash is stored once and never updated.
- `ArrayList` and mutable entities are dangerous keys.
- Records are safe only if their components are immutable.

### Common wrong answers
- "The map moves the entry to its new bucket." The map does not notice the change.
- "It throws an exception." Nothing happens, which is what makes it dangerous.

### Follow-ups
- **How do you make a safe key from a list?** Copy it with `List.copyOf` before using it.
- **Are JPA entities good keys?** Risky. An id that is generated on save changes the hash code if it is part of it.

## Which hash code does a null key have, and what about ConcurrentHashMap?
id: null-key
level: intermediate
type: tricky

### Short answer
`HashMap` defines the hash of `null` as 0, so the entry goes to bucket 0. One `null` key is allowed, and so are many `null` values. `ConcurrentHashMap` and `Hashtable` throw a `NullPointerException` for both.

### Explanation
`map.get(k)` returning `null` has two meanings in a `HashMap`: the key is missing, or its value is `null`. In one thread, `containsKey` clears this up. In a concurrent map, another thread could change the entry between the two calls, so the question could never be answered safely. For that reason the designers excluded `null`.

`TreeMap` with natural ordering refuses a `null` key, because it would have to call `compareTo` on it. With a comparator that handles `null`, it works. `Map.of` refuses `null` too, and even `Map.of().containsKey(null)` throws.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<String, String> m = new HashMap<>();
        m.put(null, "first");
        m.put(null, "second");
        m.put("k", null);
        System.out.println(m.size() + " " + m.get(null));
        System.out.println(m.getOrDefault("k", "default"));
        System.out.println(m.computeIfAbsent("k", k -> "computed"));
    }
}
```
```text
2 second
null
computed
```

### Remember
- `getOrDefault` returns `null` if the key exists with a `null` value.
- `computeIfAbsent` treats a `null` value as missing.
- Concurrent maps and `Map.of` refuse `null`.

### Common wrong answers
- "The null key is stored outside the table." It is a normal entry in bucket 0.
- "getOrDefault never returns null." It does, as the example shows.

### Follow-ups
- **What does merge do with a null value?** It treats it as absent and stores the given value.
- **What if the function in computeIfAbsent returns null?** Nothing is stored, and the call returns `null`.

## What does this program print? Integer and Long keys
id: output-integer-long
level: intermediate
type: output

```java
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<Long, String> users = new HashMap<>();
        users.put(1L, "Mia");
        System.out.println(users.get(1));
        System.out.println(users.get(1L));
        System.out.println(users.containsKey((long) 1));
    }
}
```

### Short answer
It prints `null`, then `Mia`, then `true`. The literal `1` becomes an `Integer`, and an `Integer` is never equal to a `Long`, although both have the hash code 1.

### Explanation
`get` accepts `Object`, not `K`, so the compiler does not complain about the wrong type. The lookup goes to the right bucket, because `Integer.valueOf(1).hashCode()` and `Long.valueOf(1).hashCode()` are both 1. Then `equals` returns `false`, since `Long.equals` first checks that the other object is a `Long`.

This bug is common when an id changes from `int` to `long` in a refactoring: writing code is checked by the compiler, reading code is not. Good IDEs warn about it.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<Long, String> users = new HashMap<>();
        users.put(1L, "Mia");
        System.out.println(users.get(1));
        System.out.println(users.get(1L));
        System.out.println(users.containsKey((long) 1));
    }
}
```
```text
null
Mia
true
```

### Remember
- `get`, `containsKey` and `remove` accept any object.
- Wrapper classes of different types are never equal.
- Turn on the IDE inspection for suspicious collection calls.

### Common wrong answers
- "It does not compile." `put(1, ...)` would not compile. `get(1)` does.
- "Java converts 1 to Long." Boxing never changes the numeric type to fit an `Object` parameter.

### Follow-ups
- **Why does get take Object?** Equality can hold between different classes, for example two different `List` implementations.
- **Is new HashMap<Long, String>().equals(new HashMap<Integer, String>()) true?** Yes. Both maps are empty, and generic types do not exist at run time.

## What does this program print? A key without hashCode
id: output-no-hashcode
level: basic
type: output

```java
import java.util.HashMap;
import java.util.Map;

public class Main {
    enum Color { RED, GREEN }
    record Size(int value) {}

    public static void main(String[] args) {
        Map<Object, Integer> m = new HashMap<>();
        m.put(Color.RED, 1);
        m.put(Color.valueOf("RED"), 2);
        m.put(new Size(5), 3);
        m.put(new Size(5), 4);
        m.put(new int[] {5}, 5);
        m.put(new int[] {5}, 6);
        System.out.println(m.size());
    }
}
```

### Short answer
It prints `4`. The enum constant is one key, the two equal records are one key, and the two arrays are two different keys, because arrays use identity for `equals` and `hashCode`.

### Explanation
- `Color.valueOf("RED")` returns the same object as `Color.RED`. Enum constants exist only once.
- Records compare their components, so both `Size(5)` objects are equal.
- Arrays inherit `equals` and `hashCode` from `Object`. Two arrays with the same content are different keys, and you could never look them up with a new array.

If you need a key made of several values, use a record or `List.of(...)`.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    enum Color { RED, GREEN }
    record Size(int value) {}

    public static void main(String[] args) {
        Map<Object, Integer> m = new HashMap<>();
        m.put(Color.RED, 1);
        m.put(Color.valueOf("RED"), 2);
        m.put(new Size(5), 3);
        m.put(new Size(5), 4);
        m.put(new int[] {5}, 5);
        m.put(new int[] {5}, 6);
        System.out.println(m.size());
    }
}
```
```text
4
```

### Remember
- Arrays are never useful as map keys.
- Records and enums are safe keys.
- A record with an array inside has the same problem as the array.

### Common wrong answers
- "3, because the arrays have the same content." Content is compared by `Arrays.equals`, which the map never calls.
- "6, because new always creates a new key." Equality decides, not identity, for records.

### Follow-ups
- **How would you use an int array as a key?** Wrap a copy in a class that uses `Arrays.equals` and `Arrays.hashCode`, or use a list.
- **Is an enum's hashCode the same in every run?** No, it is based on identity. Do not store it anywhere.

## What does this program print? Removing while iterating
id: output-remove
level: intermediate
type: output

```java
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> m = new HashMap<>();
        for (int i = 1; i <= 4; i++) m.put(i, "v" + i);
        m.keySet().removeIf(k -> k % 2 == 0);
        System.out.println(m);
        try {
            for (Integer k : m.keySet()) m.remove(k);
            System.out.println("done");
        } catch (Exception e) {
            System.out.println(e.getClass().getSimpleName());
        }
        System.out.println(m.size());
    }
}
```

### Short answer
It prints `{1=v1, 3=v3}`, then `ConcurrentModificationException`, then `1`. `removeIf` is allowed. Removing through the map during a for-each loop is not: the first removal works, and the next step of the iterator detects it.

### Explanation
The key set is a view, so removing from it changes the map. `removeIf` removes through the iterator, which keeps its counter in step.

In the loop, `m.remove(k)` raises the map's `modCount`. The iterator remembers the old number and throws when it is asked for the next element. One entry is already gone, so the size is 1.

The check happens in `next()`, not in `hasNext()`. If only one entry had been left, the loop would have ended without an exception. That makes this bug depend on the data.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) {
        Map<Integer, String> m = new HashMap<>();
        for (int i = 1; i <= 4; i++) m.put(i, "v" + i);
        m.keySet().removeIf(k -> k % 2 == 0);
        System.out.println(m);
        try {
            for (Integer k : m.keySet()) m.remove(k);
            System.out.println("done");
        } catch (Exception e) {
            System.out.println(e.getClass().getSimpleName());
        }
        System.out.println(m.size());
    }
}
```
```text
{1=v1, 3=v3}
ConcurrentModificationException
1
```

### Remember
- `keySet`, `values` and `entrySet` are views of the map.
- Remove with `removeIf` or `Iterator.remove`.
- The exception is a best effort to find bugs, not a guarantee.

### Common wrong answers
- "The exception needs two threads." One thread is enough.
- "The size is 2, because the exception undoes the removal." Nothing is undone.

### Follow-ups
- **Does put on an existing key also cause it?** No. Replacing a value is not a structural change.
- **How does ConcurrentHashMap behave?** Its iterators never throw this exception. They may or may not show changes made meanwhile.

## A cache based on HashMap makes the service run out of memory. How do you proceed?
id: scenario-leak
level: advanced
type: scenario

A service keeps product details in a `static Map<ProductKey, Details>`. After three days it fails with `OutOfMemoryError: Java heap space`. The shop has only 20,000 products.

### Short answer
I would take a heap dump and look at the number of entries. If the map has far more than 20,000, equal keys are probably not recognized: a missing `hashCode`, a changing field, or something like a timestamp in the key. Then I would fix the key, and also replace the plain map with a cache that has a size limit.

### Explanation
Work from evidence, in this order:

1. **Secure evidence.** Start with `-XX:+HeapDumpOnOutOfMemoryError`, or use `jcmd <pid> GC.heap_dump file.hprof`. A class histogram (`jcmd <pid> GC.class_histogram`) is quick and often enough.
2. **Find the owner.** In the dump, look for the object with the largest retained size. Here it is the static map.
3. **Compare counts.** Millions of entries for 20,000 products means that keys do not match each other. Look at a few keys with the same product number and compare their fields.
4. **Check the key class.** Typical causes are no `hashCode`, an array inside a record, a `BigDecimal` with different scales, or a request id that was added later.
5. **If the count is right,** the values are too large. Check what each one holds, for example a whole object graph from the database.

For the fix, use a caching library with a maximum size and an expiry time. For a small case, a `LinkedHashMap` in access order with `removeEldestEntry` is enough, but it needs a lock.

Finally, add a metric for the cache size. The leak was visible for three days, and nobody was told.

### Remember
- Compare the number of entries with the number of real things.
- A map without a limit is not a cache.
- Secure the heap dump before you restart.

### Common wrong answers
- "Increase the heap." That only moves the failure to a later day.
- "Use WeakHashMap." It drops entries when the **keys** are no longer used elsewhere, which does not fit most caches.

### Follow-ups
- **Why is WeakHashMap a bad cache?** Entries disappear at the next garbage collection if nobody holds the key object, and `String` literals as keys never disappear.
- **How would you find this before production?** With a load test that repeats the same products and checks that the cache size stays constant.

## Two threads update counters in a shared map, and the totals are too low. Why?
id: scenario-lost-updates
level: advanced
type: scenario

A team replaced `HashMap` with `ConcurrentHashMap`, but the numbers are still wrong:

```java
class Counters {
    private final Map<String, Integer> counts = new ConcurrentHashMap<>();
    void hit(String page) {
        Integer old = counts.get(page);
        counts.put(page, old == null ? 1 : old + 1);
    }
}
```

### Short answer
Each single call is safe, but the sequence is not. Two threads can both read 5 and both write 6, so one hit is lost. The map offers an atomic operation for this: `counts.merge(page, 1, Integer::sum)`.

### Explanation
A thread-safe class protects its own state in each method. It cannot know that your `get` and `put` belong together. This pattern is called read-modify-write, and it needs one atomic step.

`ConcurrentHashMap.merge` and `compute` run the function while the bucket is locked, so no other thread can change that key in between. Keep the function short, and never call back into the same map from it.

For counters under heavy load, `computeIfAbsent(page, k -> new LongAdder()).increment()` is better. It spreads the updates over several cells and avoids creating a new `Integer` each time.

### Example
```java run
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        Map<String, Integer> counts = new ConcurrentHashMap<>();
        Map<String, LongAdder> adders = new ConcurrentHashMap<>();
        Runnable job = () -> {
            for (int i = 0; i < 50_000; i++) {
                counts.merge("home", 1, Integer::sum);
                adders.computeIfAbsent("home", k -> new LongAdder()).increment();
            }
        };
        Thread a = new Thread(job), b = new Thread(job);
        a.start(); b.start();
        a.join(); b.join();
        System.out.println(counts.get("home") + " " + adders.get("home").sum());
    }
}
```
```text
100000 100000
```

### Remember
- Safe methods do not make a sequence of calls safe.
- `merge`, `compute`, `computeIfAbsent` and `putIfAbsent` are atomic in `ConcurrentHashMap`.
- `LongAdder` for hot counters.

### Common wrong answers
- "Make the field volatile." That protects the reference to the map, not its content.
- "Collections.synchronizedMap solves it." Each call is locked separately, so the same gap remains.

### Follow-ups
- **Is HashMap.merge atomic?** No. The method exists there too, but without any protection between threads.
- **What if the function in compute is slow?** Other threads that need the same bucket wait, even for other keys in it.

## Find the first character that appears only once
id: coding-first-unique
level: basic
type: coding

Write a method that returns the first character of a text that occurs exactly once. Return an empty `Optional` if there is none.

- `"swiss"` gives `w`
- `"level"` gives `v`
- `"aabb"` gives nothing
- The empty text gives nothing

First say how fast your solution is, then write it.

### Short answer
Count each character in a map, then go through the text again and return the first one with a count of 1. That is O(n) time. The extra space is bounded by the number of different characters.

### Explanation
Two passes are needed, because at the first `w` you cannot know whether another one follows. Going through the **text** in the second pass, not through the map, gives the right order without a `LinkedHashMap`.

With a `LinkedHashMap` you can go through the map instead. That is shorter to say, but it uses more memory for each entry.

In an interview, mention that `charAt` works on UTF-16 units. An emoji consists of two units, so a complete solution would use `codePoints()`.

### Solution
```java run
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Main {
    static Optional<Character> firstUnique(String text) {
        Map<Character, Integer> counts = new HashMap<>();
        for (char c : text.toCharArray()) counts.merge(c, 1, Integer::sum);
        for (char c : text.toCharArray()) {
            if (counts.get(c) == 1) return Optional.of(c);
        }
        return Optional.empty();
    }

    public static void main(String[] args) {
        for (String s : new String[] {"swiss", "level", "aabb", ""}) {
            System.out.println("\"" + s + "\" " + firstUnique(s));
        }
    }
}
```
```text
"swiss" Optional[w]
"level" Optional[v]
"aabb" Optional.empty
"" Optional.empty
```

### Remember
- `merge(key, 1, Integer::sum)` is the standard way to count.
- Use the text for the order, not the map.
- Say something about empty input before you are asked.

### Common wrong answers
- "Compare `indexOf` and `lastIndexOf` for each character." Correct, but O(n²).
- "Go through the HashMap and take the first entry with 1." The map has no order, so this finds any unique character.

### Follow-ups
- **What if only a to z can occur?** Use an `int[26]`. It is faster and needs no boxing.
- **What if the text is an endless stream?** Keep a queue of candidates and remove those that repeat from its front.

## Group words that are anagrams of each other
id: coding-anagrams
level: intermediate
type: coding

Words are anagrams if they contain the same letters in a different order. Put all anagrams together. Keep the order in which the groups first appear.

- Input: `[eat, tea, tan, ate, nat, bat]`
- Output: `[[eat, tea, ate], [tan, nat], [bat]]`

### Short answer
Anagrams need a common key. Sorting the letters of a word gives one: `eat` and `tea` both become `aet`. Then I use a map from this key to a list of words. With k letters for each word, this takes O(n · k log k).

### Explanation
The real question is how to find the key. Sorted letters are the easy choice. For long words over a small alphabet, a text built from the 26 letter counts is faster, O(n · k), but harder to read.

`computeIfAbsent` returns the existing or the new list, so one line is enough to add a word. A `LinkedHashMap` keeps the groups in order.

A typical trap is to use a `char[]` or `int[]` as the key. Arrays compare by identity, so every word would get its own group.

### Solution
```java run
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Main {
    static List<List<String>> group(List<String> words) {
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (String w : words) {
            char[] letters = w.toCharArray();
            Arrays.sort(letters);
            groups.computeIfAbsent(new String(letters), k -> new ArrayList<>()).add(w);
        }
        return new ArrayList<>(groups.values());
    }

    public static void main(String[] args) {
        System.out.println(group(List.of("eat", "tea", "tan", "ate", "nat", "bat")));
        System.out.println(group(List.of()));
    }
}
```
```text
[[eat, tea, ate], [tan, nat], [bat]]
[]
```

### Remember
- Grouping problems are about finding a common key.
- `computeIfAbsent(key, k -> new ArrayList<>()).add(value)` builds groups.
- Turn an array into a `String` or list before using it as a key.

### Common wrong answers
- "Use the sum of the letters as the key." Different words can have the same sum: `ad` and `bc`.
- "Compare each word with every group." Correct, but O(n²).

### Follow-ups
- **How would you do it with streams?** `Collectors.groupingBy(this::sorted, LinkedHashMap::new, Collectors.toList())`.
- **What if there are too many words for memory?** Write key and word to files, split by the hash of the key, and group each file alone.

## Implement a small HashMap with put and get
id: coding-own-map
level: advanced
type: coding

Write a simple hash map for any key and value. It needs `put`, `get` and `size`, handles collisions and grows when it is 75% full. You may leave out trees, `null` keys and removal.

- `put("a", 1)` returns `null`, and a second `put("a", 2)` returns `1`
- `get` of an unknown key returns `null`
- 1,000 different keys must all be found again

### Short answer
I use an array of linked nodes. Each node stores the hash, key, value and next node. The index is the mixed hash combined with the length minus one. When the size passes 75%, I double the array and put each node in its new bucket.

### Explanation
Interviewers look for a few decisions, so name them:

- **Store the hash in the node.** Growing then needs no `hashCode` calls, and most comparisons end at a number.
- **Compare the hash first, then `equals`.**
- **Return the old value** from `put`, like the real map.
- **A generic array** cannot be created directly. One unchecked cast in one place is the normal solution.

Write `put` and `get` first, test a collision, and add growing at the end. If time runs out, a map without growing still shows that you understood the idea.

### Solution
```java run
import java.util.Objects;

public class Main {
    static final class SmallMap<K, V> {
        private static final class Node<K, V> {
            final int hash; final K key; V value; Node<K, V> next;
            Node(int hash, K key, V value, Node<K, V> next) {
                this.hash = hash; this.key = key; this.value = value; this.next = next;
            }
        }
        private Node<K, V>[] table = newTable(16);
        private int size;

        @SuppressWarnings("unchecked")
        private static <K, V> Node<K, V>[] newTable(int n) { return (Node<K, V>[]) new Node[n]; }

        private static int hash(Object key) {
            int h = Objects.requireNonNull(key).hashCode();
            return h ^ (h >>> 16);
        }

        V get(K key) {
            int h = hash(key);
            for (Node<K, V> n = table[h & (table.length - 1)]; n != null; n = n.next)
                if (n.hash == h && n.key.equals(key)) return n.value;
            return null;
        }

        V put(K key, V value) {
            int h = hash(key), i = h & (table.length - 1);
            for (Node<K, V> n = table[i]; n != null; n = n.next)
                if (n.hash == h && n.key.equals(key)) { V old = n.value; n.value = value; return old; }
            table[i] = new Node<>(h, key, value, table[i]);
            if (++size > table.length * 3 / 4) grow();
            return null;
        }

        private void grow() {
            Node<K, V>[] bigger = newTable(table.length * 2);
            for (Node<K, V> head : table)
                for (Node<K, V> n = head, next; n != null; n = next) {
                    next = n.next;
                    int i = n.hash & (bigger.length - 1);
                    n.next = bigger[i];
                    bigger[i] = n;
                }
            table = bigger;
        }
        int size() { return size; }
    }

    public static void main(String[] args) {
        SmallMap<String, Integer> m = new SmallMap<>();
        System.out.println(m.put("a", 1) + " " + m.put("a", 2) + " " + m.get("a") + " " + m.get("x"));
        m.put("FB", 10);
        m.put("Ea", 20);
        System.out.println(m.get("FB") + " " + m.get("Ea"));
        for (int i = 0; i < 1000; i++) m.put("k" + i, i);
        boolean all = true;
        for (int i = 0; i < 1000; i++) all &= m.get("k" + i) == i;
        System.out.println(all + " " + m.size());
    }
}
```
```text
null 1 2 null
10 20
true 1003
```

### Remember
- Save `next` before you move a node, or you lose the rest of the list.
- Test a real collision, for example `"FB"` and `"Ea"`.
- Say what you left out, before the interviewer does.

### Common wrong answers
- "`index = key.hashCode() % table.length`." The result is negative for negative hash codes.
- Growing without calculating the new index. The old index is wrong for about half of the entries.

### Follow-ups
- **How would you add remove?** Keep the previous node while walking and connect it to the next one.
- **How would you make it safe for threads?** Start with one lock. Better: one lock for each bucket, which is close to what `ConcurrentHashMap` does.
