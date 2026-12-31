## What is a stream, and how is it different from a collection?
id: stream-vs-collection
level: basic
type: concept

### Short answer
A collection stores elements. A stream describes a calculation on elements that come from a source. A stream holds no data, does not change its source, runs only when a terminal operation is called, and can be used only once. You can create a new stream from the same collection as often as you like.

### Explanation
Four differences matter in practice:

1. **Storage.** A list with a million orders needs memory for a million references. A stream over that list needs a few small objects.
2. **Who loops.** With a collection you write the loop. With a stream the library loops, so it can stop early or split the work.
3. **Time.** Elements of a collection exist before you use them. Elements of a stream can be calculated when they are needed, so a stream may even be endless.
4. **Use.** You can go through a collection many times. A stream is used up after one terminal operation.

This leads to a design rule. Fields and method results are usually collections. A stream is a good return type only when the data is large, or when the caller normally needs just a part of it. If the stream holds a file or a database cursor, the documentation must say that the caller has to close it.

### Example
```java run
import java.util.List;
import java.util.stream.Stream;

public class Main {
    public static void main(String[] args) {
        List<String> skus = List.of("b-2", "a-1", "c-3");
        System.out.println(skus.stream().sorted().toList());
        System.out.println(skus);
        System.out.println(Stream.iterate(1, n -> n * 2).limit(6).toList());
    }
}
```
```text
[a-1, b-2, c-3]
[b-2, a-1, c-3]
[1, 2, 4, 8, 16, 32]
```

### Remember
- A stream has a source, but no storage of its own.
- `sorted()` on a stream does not sort the list.
- One stream, one terminal operation.

### Common wrong answers
- "A stream is a faster collection." It is not a collection, and it is not automatically faster than a loop.
- "Changes in the stream change the list." Operations create new values. Only a lambda that modifies the element objects themselves can be seen in the source.

### Follow-ups
- **Can a stream come from something other than a collection?** Yes: arrays, `Files.lines`, `IntStream.range`, `Pattern.splitAsStream`, `Stream.iterate` and `Stream.generate`.
- **Is it related to InputStream?** No. `InputStream` reads bytes from a file or network. The names are similar, the ideas are not.

## What is the difference between intermediate and terminal stream operations?
id: intermediate-vs-terminal
level: basic
type: concept

### Short answer
An intermediate operation, such as `filter` or `map`, returns a new stream and only describes a step. A terminal operation, such as `collect` or `count`, starts the work and returns a result. Without a terminal operation nothing runs.

### Explanation
The return type tells you which kind it is. If the method returns a `Stream`, it is intermediate. If it returns anything else, or `void`, it is terminal.

Laziness is not only an optimization. It makes three things possible:

- All steps are done in **one pass**. Two `map` calls do not create a list in between.
- The pipeline can **stop early**, for example at the first match.
- **Endless sources** are allowed.

Intermediate operations come in two groups. Stateless ones, such as `filter` and `map`, look at each element alone. Stateful ones, such as `sorted` and `distinct`, remember something. `sorted` has to keep all elements, which can be expensive for large sources.

`peek` is intermediate. A pipeline that ends with `peek` does nothing at all.

### Example
```java run
import java.util.List;
import java.util.stream.Stream;

public class Main {
    static int addTax(int cents) {
        System.out.println("tax for " + cents);
        return cents * 119 / 100;
    }
    public static void main(String[] args) {
        Stream<Integer> prices = List.of(100, 200).stream().map(Main::addTax);
        System.out.println("nothing calculated yet");
        System.out.println(prices.toList());
    }
}
```
```text
nothing calculated yet
tax for 100
tax for 200
[119, 238]
```

### Remember
- Returns a stream: intermediate. Returns something else: terminal.
- A pipeline has exactly one terminal operation.
- `sorted` and `distinct` keep state, `filter` and `map` do not.

### Common wrong answers
- "Each operation goes through the whole list." The elements pass through all steps in one go, except at a barrier such as `sorted`.
- "forEach is intermediate, because it handles each element." It returns `void` and ends the stream.

### Follow-ups
- **Which terminal operations can stop early?** `findFirst`, `findAny`, `anyMatch`, `allMatch` and `noneMatch`.
- **Is limit terminal?** No. It is a short-circuiting intermediate operation. It still returns a stream.

## When do you use map, flatMap and mapMulti?
id: map-flatmap-mapmulti
level: basic
type: concept

### Short answer
`map` turns each element into exactly one result. `flatMap` turns each element into a stream of results and joins them into one flat stream. `mapMulti`, since Java 16, also gives many results for one element, but you hand them to a consumer instead of creating a stream each time.

### Explanation
With `map`, orders that contain lists of items become a stream of lists. This is rarely what you want. With `flatMap(o -> o.items().stream())` you get a stream of items.

`mapMulti` is useful in two situations:

- Most elements give zero or one result. A new stream for each of them would be wasteful.
- The results come from a loop or a recursive method, which is easier to write with a consumer.

The price is readability. The compiler often cannot infer the result type, so you write `.<String>mapMulti(...)`. Use `flatMap` as the default.

One detail for experts: before Java 10, `flatMap` pushed a complete inner stream even when a later `findFirst` was already satisfied. With an endless inner stream, the program never ended. This was repaired in Java 10.

### Example
```java run
import java.util.List;

public class Main {
    record Order(int id, List<String> items) {}
    public static void main(String[] args) {
        List<Order> orders = List.of(new Order(1, List.of("Lamp", "Desk")), new Order(2, List.of()),
                new Order(3, List.of("Chair")));
        System.out.println(orders.stream().map(Order::items).toList());
        System.out.println(orders.stream().flatMap(o -> o.items().stream()).toList());
        System.out.println(orders.stream().<String>mapMulti((o, out) -> {
            for (String item : o.items()) out.accept(o.id() + ":" + item);
        }).toList());
    }
}
```
```text
[[Lamp, Desk], [], [Chair]]
[Lamp, Desk, Chair]
[1:Lamp, 1:Desk, 3:Chair]
```

### Remember
- One to one: `map`. One to many: `flatMap`.
- An empty inner stream simply disappears.
- `mapMulti` avoids many tiny streams.

### Common wrong answers
- "flatMap flattens every level." It removes one level. A list of lists of lists needs it twice.
- "flatMap may not return null." It may: a `null` stream is treated as empty. Returning `Stream.empty()` is clearer.

### Follow-ups
- **How do you turn a stream of Optional into its values?** `flatMap(Optional::stream)`, since Java 9.
- **Does Optional have flatMap too?** Yes. It is used when the function itself returns an `Optional`, so that you do not get an `Optional<Optional<T>>`.

## What does this program print? Order of filter and map calls
id: output-lazy-order
level: basic
type: output

```java
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<String> result = List.of("ann", "bob", "amy", "alf").stream()
                .filter(s -> { System.out.print("f:" + s + " "); return s.startsWith("a"); })
                .map(s -> { System.out.print("m:" + s + " "); return s.toUpperCase(); })
                .limit(2)
                .toList();
        System.out.println();
        System.out.println(result);
    }
}
```

### Short answer
The first line is `f:ann m:ann f:bob f:amy m:amy`, and the second is `[ANN, AMY]`. Each element goes through the whole pipeline before the next one starts. After two results `limit` stops the source, so `alf` is never tested.

### Explanation
Many people expect four `f:` outputs first and then the `m:` outputs. That would be true if each operation created a complete list. In reality the stages are connected, and each element is pushed through all of them.

`bob` fails the test, so `map` is never called for it. After `amy`, `limit(2)` is satisfied. The source asks before each element whether more is wanted, gets the answer no, and stops.

The picture changes with a barrier. If `sorted()` stood between `filter` and `map`, all four elements would be tested first, because sorting needs every element.

### Example
```java run
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<String> result = List.of("ann", "bob", "amy", "alf").stream()
                .filter(s -> { System.out.print("f:" + s + " "); return s.startsWith("a"); })
                .map(s -> { System.out.print("m:" + s + " "); return s.toUpperCase(); })
                .limit(2)
                .toList();
        System.out.println();
        System.out.println(result);
    }
}
```
```text
f:ann m:ann f:bob f:amy m:amy
[ANN, AMY]
```

### Remember
- Elements move one by one, not stage by stage.
- `limit` can stop the source.
- `sorted` forces all earlier work to finish first.

### Common wrong answers
- "All filter calls come first." This would need a list in between, which streams avoid.
- "alf is tested, but not used." The source is not asked again after the second result.

### Follow-ups
- **What changes if limit stands before filter?** Only `ann` and `bob` are read, and the result is `[ANN]`.
- **Would peek show the same order?** Yes, it is a normal stage. But a terminal `count()` may skip `peek` completely when the size is known, since Java 9.

## What is the difference between reduce and collect?
id: reduce-vs-collect
level: intermediate
type: concept

### Short answer
`reduce` combines immutable values and creates a new value in each step, for example for a sum or a maximum. `collect` fills a mutable container, such as a list or a `StringBuilder`, and changes it in place. Use `reduce` for numbers and `collect` for collections and text.

### Explanation
Building a list with `reduce` has two possible forms, and both are bad:

- If each step **copies** the list, the total work is O(n²).
- If each step **changes** the list and returns it, the result looks right in a sequential stream. In a parallel stream several threads change the same identity object, and data is lost.

`collect` solves this with a **supplier**. Every part of a parallel stream gets its own container, and a combiner joins the containers at the end.

`reduce` has rules that the compiler cannot check:

- The function must be **associative**: `(a + b) + c` equals `a + (b + c)`. Subtraction is not.
- The identity must be neutral: `identity + x` equals `x`. With an identity of 10 instead of 0, a parallel stream adds 10 once for each part.

The form with three arguments, `reduce(identity, accumulator, combiner)`, is needed when the result has another type than the elements. Often `mapToInt(...).sum()` says the same more clearly.

### Example
```java run
import java.util.List;
import java.util.stream.Collectors;

public class Main {
    public static void main(String[] args) {
        List<Integer> cents = List.of(500, 250, 1000);
        System.out.println(cents.stream().reduce(0, Integer::sum));
        System.out.println(cents.stream().reduce(Integer::max));
        System.out.println(cents.stream().map(String::valueOf).collect(Collectors.joining("+", "[", "]")));
    }
}
```
```text
1750
Optional[1000]
[500+250+1000]
```

### Remember
- `reduce`: new value each time. `collect`: one container that is changed.
- The function must be associative, the identity neutral.
- `reduce` without identity returns an `Optional`.

### Common wrong answers
- "collect is just reduce for lists." The mutable container and the supplier make the real difference, above all in parallel.
- "The combiner is always called." In a sequential stream it is normally never called. So a wrong combiner stays hidden until someone adds `parallel()`.

### Follow-ups
- **Why is joining strings with reduce slow?** Each step copies the complete text again, which is O(n²). `Collectors.joining` remembers the parts and copies the text once at the end.
- **Which operations are special forms of reduce?** `sum`, `min`, `max` and `count`.

## How do groupingBy and partitioningBy differ, and what is a downstream collector?
id: grouping-partitioning
level: intermediate
type: concept

### Short answer
`groupingBy` creates a map with one entry for each key that occurs. `partitioningBy` splits by a condition and always gives two entries, `false` and `true`, even if one is empty. A downstream collector says what to do inside each group, for example count, sum or collect only the names.

### Explanation
`groupingBy` has three forms:

1. `groupingBy(key)` gives `Map<K, List<T>>`.
2. `groupingBy(key, downstream)` gives `Map<K, D>`, where `D` is the result of the downstream collector.
3. `groupingBy(key, mapFactory, downstream)` also chooses the map, for example a `TreeMap` or an `EnumMap`.

A common question is the difference between a `filter` before the grouping and `filtering` inside it. With `filter` first, a group whose elements are all removed does not appear at all. With `Collectors.filtering` (Java 9), the group stays with an empty result. For a report that must list every country, this matters.

`groupingBy` throws a `NullPointerException` if the key function returns `null`. Choose a replacement such as `"unknown"` in the key function.

### Example
```java run
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class Main {
    record Payment(String country, long cents) {}
    public static void main(String[] args) {
        List<Payment> all = List.of(new Payment("DE", 900), new Payment("FR", 100), new Payment("DE", 300));
        Map<String, Long> before = all.stream().filter(p -> p.cents() > 200)
                .collect(Collectors.groupingBy(Payment::country, TreeMap::new, Collectors.counting()));
        Map<String, Long> inside = all.stream().collect(Collectors.groupingBy(Payment::country, TreeMap::new,
                Collectors.filtering(p -> p.cents() > 200, Collectors.counting())));
        System.out.println(before + " " + inside);
        System.out.println(all.stream().collect(Collectors.partitioningBy(p -> p.cents() > 5000)).keySet());
    }
}
```
```text
{DE=2} {DE=2, FR=0}
[false, true]
```

### Remember
- `groupingBy` has only the keys that occur.
- `partitioningBy` always has both keys.
- Downstream collectors can be nested: group, then map, then join.

### Common wrong answers
- "groupingBy returns a sorted map." The default is a `HashMap` without a useful order. Pass `TreeMap::new`.
- "partitioningBy is the same as groupingBy with a boolean." The empty side is missing with `groupingBy`, and `map.get(true)` returns `null`.

### Follow-ups
- **How do you get only the largest element for each group?** `groupingBy(key, collectingAndThen(maxBy(comparator), Optional::get))`, or `toMap(key, x -> x, BinaryOperator.maxBy(comparator))`.
- **What does groupingByConcurrent do?** It fills one `ConcurrentHashMap` from several threads. It avoids merging maps, but loses the order inside the groups.

## Why can Collectors.toMap throw exceptions, and how do you prevent it?
id: tomap-traps
level: intermediate
type: tricky

### Short answer
`toMap` throws an `IllegalStateException` when two elements have the same key and no merge function is given. It also throws a `NullPointerException` when a value is `null`, even with a merge function. Pass a merge function to decide what happens with duplicates, and replace or filter `null` values first.

### Explanation
The exception for duplicates is a good default. A silent replacement would hide data errors. The merge function makes the decision visible:

- `(a, b) -> a` keeps the first.
- `(a, b) -> b` keeps the last, like `Map.put`.
- `Long::sum` adds the values.
- If you want all of them, use `groupingBy` instead.

The `null` rule surprises people, because a `HashMap` itself allows `null` values. The collector uses `putIfAbsent` or `merge` internally. These methods treat a `null` value as "not there", so the collector refuses it. A `null` **key** is accepted, because the result is a `HashMap`. Do not depend on that.

A fourth argument chooses the map: `toMap(k, v, merge, LinkedHashMap::new)` keeps the order of the stream.

### Example
```java run
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class Main {
    record Price(String sku, Integer cents) {}
    public static void main(String[] args) {
        List<Price> prices = List.of(new Price("b", 10), new Price("a", 20), new Price("b", 30));
        try {
            prices.stream().collect(Collectors.toMap(Price::sku, Price::cents));
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
        Map<String, Integer> newest = prices.stream().collect(
                Collectors.toMap(Price::sku, Price::cents, (first, last) -> last, LinkedHashMap::new));
        System.out.println(newest);
        try {
            List.of(new Price("x", null)).stream().collect(Collectors.toMap(Price::sku, Price::cents));
        } catch (NullPointerException e) {
            System.out.println("null value refused");
        }
    }
}
```
```text
Duplicate key b (attempted merging values 10 and 30)
{b=30, a=20}
null value refused
```

### Remember
- Two arguments: a duplicate key is an error.
- Three arguments: you decide.
- `null` values always fail.

### Common wrong answers
- "The last value wins, as with put." Only if you say so in a merge function.
- "A merge function also handles null values." `Map.merge` itself refuses a `null` value, before it looks at your function.

### Follow-ups
- **How do you build a map with null values from a stream?** Use a loop with `put`, or `collect(HashMap::new, (m, p) -> m.put(p.sku(), p.cents()), HashMap::putAll)`.
- **What is wrong with the message in production logs?** Keys and values are part of it. They may contain personal data, so check what gets logged.

## Is stream.toList() the same as collect(Collectors.toList())?
id: tolist-variants
level: intermediate
type: tricky

### Short answer
No. `Stream.toList()`, since Java 16, returns a list that cannot be modified. `Collectors.toList()` makes no promise, but today it returns a normal `ArrayList` that you can change. So a mechanical replacement can cause an `UnsupportedOperationException` later, in a different place.

### Explanation
The danger is the distance. The list is created in one method, returned, and somewhere else code calls `add` or `Collections.sort`. The compiler sees `List` in both cases.

There is also a third variant, `Collectors.toUnmodifiableList()` from Java 10. It rejects `null` elements. `Stream.toList()` accepts them.

If the caller must change the list, say it in the code: `collect(Collectors.toCollection(ArrayList::new))`. This is the only variant whose documentation promises a list you can change.

There is also a small difference in types. `Stream<Integer>.toList()` gives exactly `List<Integer>`. The collector can also produce a `List<Number>`, because its element type is inferred from the target.

### Example
```java run
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Main {
    static String tryAdd(List<String> list) {
        try {
            list.add("new");
            return "changed";
        } catch (UnsupportedOperationException e) {
            return "refused";
        }
    }
    public static void main(String[] args) {
        System.out.println(tryAdd(Stream.of("a").collect(Collectors.toList())));
        System.out.println(tryAdd(Stream.of("a").toList()));
        System.out.println(Arrays.asList("a", null).stream().toList());
        List<Number> numbers = Stream.of(1, 2).collect(Collectors.toList());
        System.out.println(numbers);
    }
}
```
```text
changed
refused
[a, null]
[1, 2]
```

### Remember
- `toList()`: unmodifiable, `null` allowed.
- `toUnmodifiableList()`: unmodifiable, `null` refused.
- `toCollection(ArrayList::new)`: a list you may change.

### Common wrong answers
- "toList() is only a shorter spelling." The result behaves differently.
- "Unmodifiable means the elements cannot change." Only the list is fixed. A mutable order inside it can still change.

### Follow-ups
- **Which one do you use by default?** `toList()`. Most results are only read, and nobody can change them by accident.
- **Why does Collectors.toList promise so little?** So that the JDK can change the implementation. Your code should not depend on `ArrayList`.

## What does this program print? sorted before findFirst
id: output-short-circuit
level: intermediate
type: output

```java
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

public class Main {
    public static void main(String[] args) {
        AtomicInteger seen = new AtomicInteger();
        System.out.print(Stream.of(7, 3, 9, 1).peek(n -> seen.incrementAndGet())
                .filter(n -> n > 2).findFirst().get());
        System.out.println(" after " + seen.getAndSet(0));
        System.out.print(Stream.of(7, 3, 9, 1).peek(n -> seen.incrementAndGet())
                .filter(n -> n > 2).sorted().findFirst().get());
        System.out.println(" after " + seen.getAndSet(0));
        System.out.println(Stream.of().allMatch(x -> false) + " " + Stream.of().anyMatch(x -> true));
    }
}
```

### Short answer
It prints `7 after 1`, then `3 after 4`, then `true false`. The first pipeline stops at the first match. In the second one, `sorted` needs all four elements before it can give the smallest. For an empty stream, `allMatch` is true and `anyMatch` is false.

### Explanation
Short-circuiting works only as far back as the last barrier. `findFirst` wants one element, but `sorted` cannot name the first one before it has seen all. So the source is read completely.

If you need only the smallest element, use `min(comparator)`. It still reads everything, but it keeps one element instead of sorting a whole buffer. That is O(n) instead of O(n log n).

The rule for empty streams comes from logic. "All elements fulfil the condition" is true if there is no element that breaks it. This is a source of real bugs: `approvals.stream().allMatch(Approval::granted)` is `true` when nobody has been asked. Check for an empty list as well.

An endless stream with `sorted()` never gives a result. It fills the memory.

### Example
```java run
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

public class Main {
    public static void main(String[] args) {
        AtomicInteger seen = new AtomicInteger();
        System.out.print(Stream.of(7, 3, 9, 1).peek(n -> seen.incrementAndGet())
                .filter(n -> n > 2).findFirst().get());
        System.out.println(" after " + seen.getAndSet(0));
        System.out.print(Stream.of(7, 3, 9, 1).peek(n -> seen.incrementAndGet())
                .filter(n -> n > 2).sorted().findFirst().get());
        System.out.println(" after " + seen.getAndSet(0));
        System.out.println(Stream.of().allMatch(x -> false) + " " + Stream.of().anyMatch(x -> true));
    }
}
```
```text
7 after 1
3 after 4
true false
```

### Remember
- `sorted` reads everything, even before `findFirst`.
- Use `min` or `max` instead of `sorted().findFirst()`.
- `allMatch` on an empty stream is `true`.

### Common wrong answers
- "sorted().findFirst() is optimized to min." The JDK does not do that.
- "allMatch on nothing is false." It is `true`, and `noneMatch` is `true` as well.

### Follow-ups
- **What is the difference between findFirst and findAny?** `findAny` may return any match. In a parallel stream this can be faster, because no thread has to wait for the first part.
- **Does findFirst accept a null element?** No. If the selected element is `null`, it throws a `NullPointerException`, because `Optional` cannot hold `null`.

## What does this program print? Using a stream twice
id: output-stream-reuse
level: intermediate
type: output

```java
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class Main {
    public static void main(String[] args) {
        List<Integer> stock = new ArrayList<>(List.of(4, 0, 6));
        Stream<Integer> available = stock.stream().filter(n -> n > 0);
        stock.add(8);
        System.out.println(available.count());
        try {
            System.out.println(available.toList());
        } catch (IllegalStateException e) {
            System.out.println("used up");
        }
        Supplier<Stream<Integer>> again = () -> stock.stream().filter(n -> n > 0);
        System.out.println(again.get().count() + " " + again.get().toList());
    }
}
```

### Short answer
It prints `3`, then `used up`, then `3 [4, 6, 8]`. The list is read only when `count` starts, so the added 8 is included. The second terminal operation fails, because a stream can be used once. A `Supplier` creates a fresh stream for each use.

### Explanation
Two facts meet here.

**Late binding.** The stream of an `ArrayList` does not take a copy. It looks at the list when the terminal operation begins. Adding an element before that is allowed. Adding one **during** the terminal operation, from inside a lambda, leads to a `ConcurrentModificationException` in most cases.

**One use.** Each stage remembers that it is already connected. This is also true for intermediate operations. If you call `available.map(...)` and later `available.filter(...)`, the second call throws, even though no terminal operation ran.

The message is `stream has already been operated upon or closed`. When you see it, look for a stream stored in a field or a variable. Store the collection or a `Supplier` instead.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class Main {
    public static void main(String[] args) {
        List<Integer> stock = new ArrayList<>(List.of(4, 0, 6));
        Stream<Integer> available = stock.stream().filter(n -> n > 0);
        stock.add(8);
        System.out.println(available.count());
        try {
            System.out.println(available.toList());
        } catch (IllegalStateException e) {
            System.out.println("used up");
        }
        Supplier<Stream<Integer>> again = () -> stock.stream().filter(n -> n > 0);
        System.out.println(again.get().count() + " " + again.get().toList());
    }
}
```
```text
3
used up
3 [4, 6, 8]
```

### Remember
- A stream reads its source at the terminal operation.
- Each stream object may be linked or consumed once.
- Keep collections in fields, never streams.

### Common wrong answers
- "2, because the stream was created before the add." No element is read when the stream is created.
- "The stream starts again from the beginning." There is no way to reset it.

### Follow-ups
- **Why did the designers not allow reuse?** Some sources, such as a network connection or an iterator, cannot be read twice. One rule for all sources is simpler.
- **Is late binding true for every source?** The JDK collections do it, or they are safe against changes. The documentation of `Spliterator` describes the rules for your own sources.

## Why do primitive streams such as IntStream exist?
id: primitive-streams
level: intermediate
type: concept

### Short answer
Generics do not work with primitive types, so a `Stream<Integer>` holds objects. `IntStream`, `LongStream` and `DoubleStream` work with plain numbers. They avoid boxing and add methods such as `sum`, `average` and `summaryStatistics`.

### Explanation
Boxing costs an object for most values. The JDK caches `Integer` objects only from -128 to 127 by default. In a sum over millions of values, this creates garbage and spreads the data in memory.

The typical path is: start with objects, go to a primitive stream for the calculation, and return with `boxed()` or `mapToObj()` if needed.

Traps that interviewers like:

- `IntStream.sum()` returns an `int` and **overflows silently**. Use `mapToLong` for amounts.
- `average()` returns an `OptionalDouble`, because an empty stream has no average. `sum()` returns 0 in that case.
- `List.of(1, 2).stream().sum()` does not compile, because `Stream` has no `sum`.
- `Arrays.asList(new int[] {1, 2})` is a list with **one** array. Use `Arrays.stream(array)`.
- `range(0, 5)` excludes 5, `rangeClosed(0, 5)` includes it.

Money should not become a `DoubleStream`. Use a `long` with cents, or `reduce(BigDecimal.ZERO, BigDecimal::add)`.

### Example
```java run
import java.util.List;
import java.util.stream.IntStream;

public class Main {
    record Item(String name, int cents) {}
    public static void main(String[] args) {
        List<Item> items = List.of(new Item("Yacht", 2_000_000_000), new Item("Pier", 1_000_000_000));
        System.out.println(items.stream().mapToInt(Item::cents).sum());
        System.out.println(items.stream().mapToLong(Item::cents).sum());
        System.out.println(IntStream.empty().average() + " " + IntStream.empty().sum());
        System.out.println(IntStream.rangeClosed(1, 4).summaryStatistics());
    }
}
```
```text
-1294967296
3000000000
OptionalDouble.empty 0
IntSummaryStatistics{count=4, sum=10, min=1, average=2.500000, max=4}
```

### Remember
- Primitive streams avoid boxing and add number methods.
- Sum amounts as `long`.
- `boxed()` and `mapToObj()` lead back to objects.

### Common wrong answers
- "The JIT compiler removes all boxing anyway." Sometimes it can, but not reliably across a pipeline.
- "There is also a CharStream." There is not. `"text".chars()` gives an `IntStream` with numbers.

### Follow-ups
- **Does summaryStatistics overflow?** `IntSummaryStatistics` keeps the sum as a `long`, so it is much safer than `sum()`.
- **How do you go through a list with an index?** `IntStream.range(0, list.size())`. If the body does several things, a normal `for` loop is easier to read.

## Why should lambdas in a stream not have side effects?
id: side-effects
level: intermediate
type: concept

### Short answer
Because the library decides how often, in which order and in which thread your lambda runs. It may skip calls, stop early or run them in parallel. If the lambda changes a list or a counter outside, the result can be wrong. Return the data with a collector instead.

### Explanation
The API documentation asks for lambdas that are **non-interfering** and mostly **stateless**. Non-interfering means that the lambda does not modify the source. Stateless means that the result does not depend on something that changes during the run.

Typical violations:

- `forEach(x -> result.add(x))` with an `ArrayList`. In a parallel stream, elements are lost or an `ArrayIndexOutOfBoundsException` appears.
- A counter in `map` to number the elements. In a parallel stream the numbers are given in any order.
- Real work in `peek`. Since Java 9, `count()` may skip the pipeline when the size is known.

A synchronized list does not make it a good solution. Nothing is lost then, but the order is random and the threads wait for each other. `collect` needs no locks, because each thread fills its own container.

Side effects are accepted in `forEach` as the **last** step, for example for sending or printing. In that case a normal for-each loop is often just as good.

### Example
```java run
import java.util.List;
import java.util.stream.IntStream;

public class Main {
    public static void main(String[] args) {
        long n = List.of("a", "b", "c").stream()
                .peek(s -> System.out.println("audit " + s))
                .count();
        System.out.println(n);
        List<Integer> squares = IntStream.range(0, 10_000).parallel().map(i -> i % 100).boxed().toList();
        System.out.println(squares.size() + " " + squares.get(9_999));
    }
}
```
```text
3
10000 99
```

The audit lines never appear, because the JDK knows the size of the list and does not run `peek`.

### Remember
- Collect results, do not add them to an outside list.
- `peek` is for debugging only.
- `collect` and `toList` keep the order, even in parallel.

### Common wrong answers
- "Lambdas can only read final variables, so side effects are impossible." The variable is fixed, but the object behind it can still be changed.
- "It is fine because our stream is sequential." It works until someone adds `parallel()` or moves the code.

### Follow-ups
- **What is the difference between forEach and forEachOrdered?** In a parallel stream, `forEach` has no order. `forEachOrdered` keeps the order of the source and gives up part of the speed.
- **Is an AtomicInteger inside map acceptable?** It is safe for threads, but the lambda is still stateful. The assignment of numbers to elements is random in parallel.

## When do you prefer a for loop over a stream?
id: streams-vs-loops
level: intermediate
type: concept

### Short answer
I use a stream when the task is a clear chain of filter, transform and collect. I use a loop when I need checked exceptions, several results at once, an early exit with complex conditions, or an index. In very hot code with small lists I measure, because a loop has less overhead.

### Explanation
Good reasons for each side:

| Task | Better choice |
|---|---|
| Filter, map, group, join | Stream |
| Read a neighbor element or an index | Loop, or a gatherer with a window |
| Call a method with a checked exception | Loop |
| Change several local variables | Loop |
| Search for the first match | Both are fine |
| Work with a database call for each step | Loop, or better one bulk query |

About speed: a pipeline creates stage objects and calls lambdas through interfaces. For large inputs the JIT compiler removes much of that cost. For tiny inputs in hot code the setup dominates. General statements such as "streams are slow" are not useful. A JMH benchmark with your data is.

About readability: a chain with five clear steps is easy to read. A chain with nested collectors of three levels and a block lambda is not. Then split it into named methods, or write a loop. A senior developer shows judgment here, not a preference for one style.

### Example
```java run
import java.util.List;

public class Main {
    record Slot(String name, int free) {}
    public static void main(String[] args) {
        List<Slot> slots = List.of(new Slot("A", 3), new Slot("B", 5), new Slot("C", 9));
        int open = 7;
        StringBuilder plan = new StringBuilder();
        for (Slot s : slots) {
            int used = Math.min(open, s.free());
            plan.append(s.name()).append('=').append(used).append(' ');
            open -= used;
            if (open == 0) break;
        }
        System.out.println(plan.toString().strip());
    }
}
```
```text
A=3 B=4
```

Each step depends on the one before, and the loop stops early. A stream version would need changing outside state.

### Remember
- Independent steps: stream. Dependent steps: loop.
- Measure before you argue about speed.
- Split a long pipeline into named methods.

### Common wrong answers
- "Streams are always slower." It depends on size, work for each element and the JIT compiler.
- "Modern Java means no loops." Loops are normal and often the clearest solution.

### Follow-ups
- **Can you leave a forEach early?** Not with `break`. `return` ends only the current call. Use `takeWhile`, `anyMatch` or a loop.
- **How do streams affect debugging?** Stack traces contain many library frames. Good IDEs can show the elements after each stage.

## When does a parallel stream really help?
id: parallel-when
level: advanced
type: concept

### Short answer
When there is a lot of work on the processor, the source can be split cheaply, the elements are independent, and combining the results is cheap. An array of a million numbers with an expensive calculation is a good case. A short list, a linked list or a network call is a bad one.

### Explanation
The gain must pay for splitting the source, starting tasks and combining results. Check these points:

1. **Amount of work.** Number of elements times cost of each. A simple sum of a thousand numbers finishes before the tasks are distributed.
2. **Source.** Arrays, `ArrayList` and `IntStream.range` split into exact halves. `LinkedList`, `Stream.iterate` and `BufferedReader.lines` split badly.
3. **Order.** `limit`, `skip`, `findFirst` and `distinct` are expensive in parallel if the order must be kept. `unordered()` can help when order does not matter.
4. **Combining.** Adding numbers is cheap. Merging large maps from `groupingBy` can cost more than the work itself. `groupingByConcurrent` avoids it.
5. **Blocking.** Waiting threads occupy the common pool.
6. **Environment.** In a container with one processor there is nothing to gain. In a busy server, all processors already have work from other requests.

`parallel()` and `sequential()` are not local switches. They set a flag for the **whole** pipeline, and the last call wins.

The result of a correct pipeline is the same in both modes. `toList` and `collect` keep the order of the source.

### Example
```java run
import java.util.stream.LongStream;

public class Main {
    static boolean isPrime(long n) {
        if (n < 2) return false;
        for (long d = 2; d * d <= n; d++) if (n % d == 0) return false;
        return true;
    }
    public static void main(String[] args) {
        long a = LongStream.rangeClosed(1, 200_000).filter(Main::isPrime).count();
        long b = LongStream.rangeClosed(1, 200_000).parallel().filter(Main::isPrime).count();
        System.out.println(a + " " + (a == b));
        System.out.println(LongStream.range(0, 9).parallel().map(n -> n + 1).sequential().isParallel());
    }
}
```
```text
17984 true
false
```

### Remember
- Much processor work, cheap splitting, independent elements, cheap combining.
- One flag for the whole pipeline, and the last call wins.
- Measure on hardware like production, under real load.

### Common wrong answers
- "More cores always make it faster." Overhead and shared processors can make it slower.
- "Parallel streams mix up the list order." `toList` keeps the order. Only `forEach` and `findAny` do not.

### Follow-ups
- **How many threads are used?** The common pool has one worker less than the available processors by default, plus the calling thread. `java.util.concurrent.ForkJoinPool.common.parallelism` changes it.
- **Can a parallel stream run in another pool?** If you start it inside a task of your own `ForkJoinPool`, it uses that pool in practice. This is not documented behavior, so do not build on it.

## Checkout became slow after someone added parallelStream around HTTP calls. What do you do?
id: scenario-common-pool
level: advanced
type: scenario

A checkout service loads prices for each cart line like this. It was fast in the test. In production, response times jump whenever the price service is slow, and even an unrelated report becomes slow.

```java
interface PriceClient { long load(String sku); }
record Cart(PriceClient client) {
    List<Long> prices(List<String> skus) {
        return skus.parallelStream().map(client::load).toList();
    }
}
```

### Short answer
All parallel streams share the common fork/join pool, which has only about as many threads as processors. The HTTP calls block these threads, so requests and the report wait for each other. I would remove the parallel stream and use concurrency that is made for waiting: virtual threads with a limit, or `Gatherers.mapConcurrent` since Java 24. Even better is one bulk request for all prices.

### Explanation
**Confirm it first.** Take a few thread dumps during the problem. You would see `ForkJoinPool.commonPool-worker` threads in socket reads, and request threads helping or waiting for their tasks.

**Why the test looked good.** One user on a laptop with ten cores gets ten parallel calls. With 200 users, all of them share the same few workers.

**Possible fixes, best first:**

1. Ask the price service for all products in **one** request. This removes the problem.
2. Run the calls on virtual threads. Waiting is cheap there, but you need a limit, or you overload the price service.
3. Use a separate, bounded thread pool with `CompletableFuture`.

`Gatherers.mapConcurrent(max, function)` does the second option inside a stream. It starts virtual threads, has a fixed limit and keeps the order.

**Also add timeouts.** Without them, a slow partner blocks any kind of thread for too long. Decide what the checkout shows when a price is missing.

### Example
```java run
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Gatherers;
import java.util.stream.IntStream;

public class Main {
    static final AtomicInteger running = new AtomicInteger(), most = new AtomicInteger();

    static long load(String sku) {
        most.accumulateAndGet(running.incrementAndGet(), Math::max);
        try { Thread.sleep(20); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        running.decrementAndGet();
        return sku.length() * 100L;
    }
    public static void main(String[] args) {
        List<String> skus = IntStream.range(0, 20).mapToObj(i -> "sku" + i).toList();
        List<Long> prices = skus.stream().gather(Gatherers.mapConcurrent(5, Main::load)).toList();
        System.out.println(prices.size() + " " + prices.getFirst() + " " + prices.getLast());
        System.out.println(most.get() <= 5);
    }
}
```
```text
20 400 500
true
```

### Remember
- The common pool is for short work on the processor.
- Blocking work needs its own threads, a limit and a timeout.
- One bulk request beats twenty parallel ones.

### Common wrong answers
- "Increase the parallelism of the common pool." It hides the problem and changes the behavior of all other code in the JVM.
- "Virtual threads need no limit." They are cheap for you, but the called service still has a capacity.

### Follow-ups
- **Does CompletableFuture.supplyAsync have the same problem?** Yes, without an executor argument it normally uses the common pool too. Pass your own executor.
- **What if one of the calls fails in mapConcurrent?** The exception ends the stream, and the gatherer tries to cancel the calls that are still running.

## What are Gatherers, and which problem do they solve?
id: gatherers
level: advanced
type: concept

### Short answer
A `Gatherer` is a custom intermediate operation, used with `stream.gather(...)`. It is final since Java 24. Before that you could write your own collectors for the end of a pipeline, but not your own steps in the middle. Gatherers can keep state, give several results for one element, and stop the stream early. Windows of elements are the typical example.

### Explanation
A `Gatherer<T, A, R>` has up to four functions:

1. **Initializer** creates the private state.
2. **Integrator** gets the state, the next element and a `Downstream`. It pushes zero or more results. It returns `false` to say that no more elements are needed.
3. **Combiner** joins two states for parallel execution. Without it, this step runs sequentially, even in a parallel stream.
4. **Finisher** may push remaining results at the end, for example the last incomplete window.

The class `Gatherers` offers five ready ones: `windowFixed`, `windowSliding`, `scan` (a running result), `fold` (one ordered result at the end) and `mapConcurrent`.

Compare the two extension points: a collector ends the pipeline and gives one result. A gatherer stays in the middle and gives a stream.

Gatherers were a preview feature in Java 22 and 23. In Java 21 and earlier, people used loops, a third-party library or a hand-written `Spliterator`.

### Example
```java run
import java.util.List;
import java.util.stream.Gatherer;
import java.util.stream.Gatherers;
import java.util.stream.Stream;

public class Main {
    static <T> Gatherer<T, ?, T> withoutRepeats() {
        class Last { T value; boolean set; }
        return Gatherer.ofSequential(Last::new, (last, element, downstream) -> {
            if (last.set && element.equals(last.value)) return true;
            last.value = element;
            last.set = true;
            return downstream.push(element);
        });
    }
    public static void main(String[] args) {
        System.out.println(Stream.of(1, 2, 3, 4, 5).gather(Gatherers.windowFixed(2)).toList());
        System.out.println(Stream.of(1, 2, 3, 4).gather(Gatherers.windowSliding(3)).toList());
        System.out.println(Stream.of(5, 5, 7).gather(Gatherers.scan(() -> 0, Integer::sum)).toList());
        System.out.println(List.of("NEW", "NEW", "PAID", "NEW").stream().gather(withoutRepeats()).toList());
    }
}
```
```text
[[1, 2], [3, 4], [5]]
[[1, 2, 3], [2, 3, 4]]
[5, 10, 17]
[NEW, PAID, NEW]
```

### Remember
- Collector: custom end. Gatherer: custom middle.
- Pass on the result of `downstream.push`, so that the stream can stop early.
- Final in Java 24, preview in 22 and 23.

### Common wrong answers
- "distinct does the same as withoutRepeats." `distinct` removes all duplicates and must remember every element. The gatherer removes only repeated neighbors and remembers one.
- "Gatherers replace collectors." They solve another task. Often you use both in one pipeline.

### Follow-ups
- **What does windowFixed do with leftover elements?** It gives a last, smaller window.
- **Can gatherers be combined?** Yes, `a.andThen(b)` gives one gatherer that runs both.

## A nightly job that reads files with streams fails after some hours. How do you find the reason?
id: scenario-files-lines
level: intermediate
type: scenario

The job counts error lines in thousands of log files. After some hours it fails with `Too many open files`. The code looks harmless:

```java
static long errors(Path file) throws IOException {
    return Files.lines(file).filter(l -> l.contains("ERROR")).count();
}
```

### Short answer
`Files.lines` keeps the file open until the stream is closed. A terminal operation does not close a stream. So each call leaves one open file behind. The fix is try-with-resources around the stream. The same applies to `Files.list`, `Files.walk` and streams from a database.

### Explanation
Most streams need no `close`, because they come from memory. Therefore people forget the exceptions. `Stream` extends `BaseStream`, which extends `AutoCloseable`, so the compiler allows try-with-resources for all of them, but it does not force you.

How to confirm the cause: count the open files of the process with `lsof -p <pid>` and look for a list of log files that grows. Some IDEs and static analysis tools also report unclosed resources of this kind.

Why does it not fail at once? The operating system allows a certain number of open files. Sometimes the garbage collector releases some of them, because the internal channel is cleaned up when it becomes unreachable. So the failure depends on load and memory settings.

`flatMap` helps here: it closes each inner stream after its elements have been used. So `paths.flatMap(p -> lines(p))` does not leak the inner streams.

One more trap: `Files.lines` reads UTF-8 by default. A file with another encoding causes an `UncheckedIOException` in the middle of the stream.

### Example
```java run
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public class Main {
    static long errors(Path file) throws IOException {
        try (Stream<String> lines = Files.lines(file)) {
            return lines.filter(l -> l.contains("ERROR")).count();
        }
    }
    public static void main(String[] args) throws IOException {
        Path file = Files.createTempFile("job", ".log");
        Files.write(file, List.of("INFO start", "ERROR payment 17", "ERROR payment 21"));
        System.out.println(errors(file));
        Files.delete(file);
        Stream<Integer> s = Stream.of(1, 2).onClose(() -> System.out.println("closed"));
        System.out.println(s.count());
        s.close();
    }
}
```
```text
2
2
closed
```

### Remember
- A terminal operation does not close the stream.
- `Files.lines`, `Files.list` and `Files.walk` need try-with-resources.
- `flatMap` closes its inner streams.

### Common wrong answers
- "Raise the limit of open files." The leak remains, and the job fails later.
- "The garbage collector closes it." It may, at an unknown time. You cannot depend on it.

### Follow-ups
- **When is Files.readAllLines better?** For small files. It returns a list and closes the file itself.
- **Must streams of a list be closed?** No. Closing them does nothing useful, unless you registered an `onClose` action.

## Find the most frequent words in a text
id: coding-top-words
level: basic
type: coding

Write a method that returns the `n` most frequent words of a text. Upper and lower case do not matter. Words with the same count are sorted alphabetically.

- Text: `"The cat and the dog and the bird"`, `n = 2`
- Output: `[the=3, and=2]`
- With `n = 4` the output is `[the=3, and=2, bird=1, cat=1]`
- An empty text gives an empty list

### Short answer
I split the text into words, count them with `groupingBy` and `counting`, sort the entries by count from high to low and then by word, and take the first `n`. With w words and u different words, this is O(w + u log u).

### Explanation
There are two pipelines, because the counts must be complete before you can sort them.

The comparator is the part where candidates struggle. `Map.Entry.comparingByValue(Comparator.reverseOrder())` sorts by count. Then `thenComparing(Map.Entry.comparingByKey())` makes the result stable for equal counts. The compiler needs help with the types here, so the first call is written as `Map.Entry.<String, Long>comparingByValue(...)`.

`split("\\W+")` is enough for simple English. It breaks words with accents or other alphabets. `split("[^\\p{L}]+")` accepts letters of all languages. Splitting can produce an empty first word, so filter it out.

If u is huge and n is small, a priority queue with n entries is better: O(u log n).

### Solution
```java run
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class Main {
    static List<Map.Entry<String, Long>> topWords(String text, int n) {
        Map<String, Long> counts = Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}]+"))
                .filter(w -> !w.isEmpty())
                .collect(Collectors.groupingBy(w -> w, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(n)
                .toList();
    }
    public static void main(String[] args) {
        String text = "The cat and the dog and the bird";
        System.out.println(topWords(text, 2));
        System.out.println(topWords(text, 4));
        System.out.println(topWords("", 3));
    }
}
```
```text
[the=3, and=2]
[the=3, and=2, bird=1, cat=1]
[]
```

### Remember
- Count first, then start a second stream on the entries.
- Define what happens with equal counts.
- `counting()` gives a `Long`, not an `Integer`.

### Common wrong answers
- "Sort the map." A `HashMap` cannot be sorted. You sort a stream or list of its entries.
- "Call `comparingByValue().reversed()`." The compiler loses the types in this chain. Use the form with `reverseOrder()`.

### Follow-ups
- **Why Locale.ROOT?** `toLowerCase` depends on the language of the machine. In Turkish, a capital I becomes a letter without a dot.
- **What if the text is a file of 50 GB?** Read it with `Files.lines`. Memory then depends only on the number of different words.

## Find the highest-paid employee of each department
id: coding-top-earner
level: intermediate
type: coding

Given a list of employees, return a map from department to the **name** of the employee with the highest salary. Departments are sorted by name. If two employees earn the same, the one that comes first in the list wins.

- Input: `Mia (IT, 7000)`, `Tom (IT, 6500)`, `Eva (HR, 5000)`, `Ben (HR, 5000)`
- Output: `{HR=Eva, IT=Mia}`
- An empty list gives an empty map

### Short answer
I use `toMap` with the department as key, the employee as value, and a merge function that keeps the higher salary. Then I convert the values to names. It is one pass over the employees with O(n) comparisons.

### Explanation
The known textbook answer is `groupingBy(dept, maxBy(comparingLong(salary)))`. It works, but each value is an `Optional<Employee>`, although a group can never be empty. You then need `collectingAndThen(..., o -> o.get().name())`.

`toMap` with a merge function avoids the `Optional`. Think of it as "one winner for each key".

Pay attention to the rule for equal salaries. `BinaryOperator.maxBy` returns the first argument if both are equal, so the earlier employee wins. In the merge function of `toMap`, the first argument is the value already in the map. Say this in the interview, because it shows that you thought about ties.

The variant "second highest salary" is also popular: map to the salary, then `distinct()`, sort in reverse order, `skip(1)`, `findFirst()`. Without `distinct` two people with the top salary give a wrong answer.

### Solution
```java run
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Main {
    record Employee(String name, String dept, long salary) {}

    static Map<String, String> topEarners(List<Employee> staff) {
        Map<String, Employee> best = staff.stream().collect(Collectors.toMap(Employee::dept,
                Function.identity(), BinaryOperator.maxBy(Comparator.comparingLong(Employee::salary))));
        Map<String, String> names = new TreeMap<>();
        best.forEach((dept, e) -> names.put(dept, e.name()));
        return names;
    }
    static Optional<Long> secondSalary(List<Employee> staff) {
        return staff.stream().map(Employee::salary).distinct()
                .sorted(Comparator.reverseOrder()).skip(1).findFirst();
    }
    public static void main(String[] args) {
        List<Employee> staff = List.of(new Employee("Mia", "IT", 7000), new Employee("Tom", "IT", 6500),
                new Employee("Eva", "HR", 5000), new Employee("Ben", "HR", 5000));
        System.out.println(topEarners(staff) + " " + topEarners(List.of()));
        System.out.println(secondSalary(staff) + " " + secondSalary(List.of()));
    }
}
```
```text
{HR=Eva, IT=Mia} {}
Optional[6500] Optional.empty
```

### Remember
- One winner for each key: `toMap` with a merge function.
- Ask what should happen with equal salaries.
- "Second highest" needs `distinct`.

### Common wrong answers
- "Sort by salary and then groupingBy, take the first." It works, but sorts all employees without need.
- "`maxBy` gives the employee." As a collector it gives an `Optional`.

### Follow-ups
- **How do you get all employees with the top salary?** Group by department, find the maximum in each group, then filter the group by that value.
- **How would you do this in SQL?** With a window function such as `RANK() OVER (PARTITION BY dept ORDER BY salary DESC)` and a filter on rank 1.

## Calculate revenue and average order value in one pass
id: coding-teeing
level: intermediate
type: coding

Write a method that gets a stream of order amounts in cents and returns the number of orders, the total and the average, rounded to the nearest cent. The stream can be read only once, so two separate pipelines are not possible.

- Input: `1000, 2500, 4001`
- Output: `Summary[orders=3, total=7501, average=2500]`
- An empty stream gives `Summary[orders=0, total=0, average=0]`

### Short answer
I use `Collectors.teeing`, since Java 12. It sends each element to two collectors, here `counting` and `summingLong`, and then calls a function with both results. The function creates the summary and handles the case of zero orders. Time is O(n), memory is O(1).

### Explanation
The important word in the task is "stream". With a list you could simply start two pipelines. A stream can be used only once, and its source may be a file or a database cursor.

For exactly this pair of numbers, `summarizingLong` also works. It gives count, sum, minimum, maximum and average in one object. `teeing` is the general tool: the two sides can be any collectors, for example a list of failures and a sum of the successes.

Handle the empty case explicitly. A division by zero with `long` throws an `ArithmeticException`. With `double` it silently gives `NaN`, which then travels into a report.

For non-negative amounts, `(total + count / 2) / count` rounds half up without floating point.

### Solution
```java run
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Main {
    record Summary(long orders, long total, long average) {
        static Summary of(long count, long total) {
            return new Summary(count, total, count == 0 ? 0 : (total + count / 2) / count);
        }
    }
    static Summary summarize(Stream<Long> cents) {
        return cents.collect(Collectors.teeing(
                Collectors.counting(),
                Collectors.summingLong(c -> c),
                Summary::of));
    }
    public static void main(String[] args) {
        System.out.println(summarize(Stream.of(1000L, 2500L, 4001L)));
        System.out.println(summarize(Stream.of(1L, 2L)));
        System.out.println(summarize(Stream.empty()));
    }
}
```
```text
Summary[orders=3, total=7501, average=2500]
Summary[orders=2, total=3, average=2]
Summary[orders=0, total=0, average=0]
```

### Remember
- `teeing` runs two collectors in one pass.
- `summarizingLong` is enough for the standard numbers.
- Think of the empty stream before you divide.

### Common wrong answers
- "Call `count()` and then `sum()` on the same stream." The second call throws `IllegalStateException`.
- "Collect everything into a list first." It works, but needs memory for all orders.

### Follow-ups
- **How do you handle three results?** Nest one `teeing` inside another, or write a small collector with `Collector.of`.
- **Why not use double for the total?** A `double` cannot represent most decimal fractions exactly. Whole cents in a `long` stay exact.

## Write a collector that keeps only the N largest elements
id: coding-top-n-collector
level: advanced
type: coding

Write a collector `topN(n, comparator)` that returns the `n` largest elements, largest first. It must not keep all elements in memory, and it must give correct results in a parallel stream.

- `Stream.of(5, 1, 9, 7, 3)` with `n = 3` gives `[9, 7, 5]`
- If there are fewer than `n` elements, return all of them
- `n = 0` gives an empty list

### Short answer
The container is a priority queue with at most `n` elements, whose head is the smallest one. For each new element I add it and remove the head if the queue is too large. The combiner adds one queue to the other with the same rule. The finisher sorts the queue in descending order. This takes O(m log n) time and O(n) memory for m elements.

### Explanation
`Collector.of` needs four functions:

1. **Supplier**: a new empty container. It must be new each time, because each part of a parallel stream needs its own.
2. **Accumulator**: put one element into the container.
3. **Combiner**: join two containers. It is used only in parallel streams.
4. **Finisher**: turn the container into the result.

Why a queue with the **smallest** element at the head? The head is the candidate that has to leave when a better element comes. Many candidates choose the wrong direction.

Do not declare the characteristic `IDENTITY_FINISH`, because the container is not the result. Do not declare `CONCURRENT` either, since a `PriorityQueue` is not safe for threads. `UNORDERED` would be wrong if you promise which of several equal elements survives.

Test a collector in parallel too. Otherwise a mistake in the combiner stays hidden.

### Solution
```java run
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.stream.Collector;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Main {
    static <T> Collector<T, ?, List<T>> topN(int n, Comparator<? super T> order) {
        return Collector.of(
                () -> new PriorityQueue<T>(order),
                (queue, element) -> offer(queue, element, n),
                (left, right) -> { right.forEach(e -> offer(left, e, n)); return left; },
                queue -> {
                    List<T> result = new ArrayList<>(queue);
                    result.sort(order.reversed());
                    return result;
                });
    }
    private static <T> void offer(PriorityQueue<T> queue, T element, int n) {
        queue.add(element);
        if (queue.size() > n) queue.poll();
    }
    public static void main(String[] args) {
        Comparator<Integer> natural = Comparator.naturalOrder();
        System.out.println(Stream.of(5, 1, 9, 7, 3).collect(topN(3, natural)));
        System.out.println(Stream.of(2, 4).collect(topN(3, natural)));
        System.out.println(Stream.of(1).collect(topN(0, natural)));
        System.out.println(IntStream.range(0, 100_000).boxed().parallel().collect(topN(3, natural)));
    }
}
```
```text
[9, 7, 5]
[4, 2]
[]
[99999, 99998, 99997]
```

### Remember
- Supplier, accumulator, combiner, finisher.
- For the largest N, the head of the queue is the smallest.
- Test the collector with a parallel stream.

### Common wrong answers
- "`sorted(reverse).limit(n)` is the same." The result is, but the memory is not. `sorted` keeps all elements.
- "The combiner can return null, because my stream is sequential." The next person who adds `parallel()` gets a crash.

### Follow-ups
- **How can you save work for elements that are too small?** Compare with `peek()` first. Add the element only if the queue is not full or the element is larger than the head.
- **Would a Gatherer also work?** Yes, with the queue as state and pushing the result in the finisher. A collector fits better, because there is one final result.

## Find sudden price jumps between neighboring values
id: coding-price-jumps
level: intermediate
type: coding

You get the daily prices of a product in cents, in order. Return a text for each day on which the price rose by more than 20 percent compared with the day before.

- Input: `[100, 110, 150, 150, 200]`
- Output: `[110 -> 150, 150 -> 200]`
- A list with one price or none gives an empty list
- The method gets a list. Say what would change if it got a stream

### Short answer
Each result depends on two neighbors, so a simple `filter` on single elements is not enough. With a list, I go over the indexes with `IntStream.range(1, size)` and compare each element with the one before. With a stream, I use `Gatherers.windowSliding(2)`, final since Java 24. Both need O(n) time.

### Explanation
Streams handle elements one by one, so tasks about neighbors are a known weak point. There are three honest solutions:

1. **Indexes.** `IntStream.range` works in every version since Java 8. It needs a list with fast access by index. With a `LinkedList`, `get(i)` makes it O(n²).
2. **A window.** `windowSliding(2)` gives lists of two neighbors. It works for any stream, also for one that reads a file, and keeps only the current window.
3. **A loop** with a variable `previous`. It is short and clear, and a perfectly good answer.

There is one trap in the window solution. If the stream has fewer elements than the window, `windowSliding` still gives **one smaller window**. So a list with one price creates a window with one element, and `w.get(1)` fails. Filter by size first.

Compare percentages without floating point: `new * 100 > old * 120`. Use `long`, so that the multiplication does not overflow for normal prices.

### Solution
```java run
import java.util.List;
import java.util.stream.Gatherers;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Main {
    static boolean jump(long before, long after) { return after * 100 > before * 120; }

    static List<String> jumps(List<Long> prices) {
        return IntStream.range(1, prices.size())
                .filter(i -> jump(prices.get(i - 1), prices.get(i)))
                .mapToObj(i -> prices.get(i - 1) + " -> " + prices.get(i))
                .toList();
    }
    static List<String> jumps(Stream<Long> prices) {
        return prices.gather(Gatherers.windowSliding(2))
                .filter(w -> w.size() == 2 && jump(w.get(0), w.get(1)))
                .map(w -> w.get(0) + " -> " + w.get(1))
                .toList();
    }
    public static void main(String[] args) {
        List<Long> prices = List.of(100L, 110L, 150L, 150L, 200L);
        System.out.println(jumps(prices));
        System.out.println(jumps(prices.stream()));
        System.out.println(jumps(List.of(100L)) + " " + jumps(Stream.of(100L)) + " " + jumps(List.of()));
    }
}
```
```text
[110 -> 150, 150 -> 200]
[110 -> 150, 150 -> 200]
[] [] []
```

### Remember
- Neighbors need an index, a window or a loop.
- `windowSliding` gives one smaller window for a very short stream.
- Compare percentages with whole numbers.

### Common wrong answers
- "Keep the previous price in a field and use `filter`." The lambda is then stateful and wrong in a parallel stream.
- "Use reduce with the pair of neighbors." `reduce` needs an associative function. Comparing with the element before is not one.

### Follow-ups
- **How do you find the longest period of rising prices?** A loop with the current length and the best length is the clearest solution, with O(n) time and O(1) memory.
- **What if a day is missing in the data?** Then neighbors are not consecutive days. Keep the date with each price and check the distance.
