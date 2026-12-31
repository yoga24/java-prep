---
title: Streams and Collectors
day: 5
minutes: 60
summary: Explain how a lazy stream pipeline runs, choose the right collector, and decide when a loop or a parallel stream is the better tool.
---
## In simple words

A **stream** is a way to describe work on a sequence of elements. You say what you want: "take the paid orders, get their amounts, add them up". You do not write how to loop.

Think of a conveyor belt in a warehouse. Parcels come from a shelf. Along the belt there are stations: one removes damaged parcels, one puts a label on each parcel, and the last one packs them into a box. The belt does not store parcels. It only moves them past the stations.

A stream has the same three parts:

1. A **source**, for example a list, a file or a range of numbers.
2. Zero or more **intermediate operations**, such as `filter` and `map`. These are the stations.
3. One **terminal operation**, such as `toList`, `count` or `collect`. This one starts the belt.

Without a terminal operation nothing moves. That is called **laziness**, and it explains most of the surprising behavior of streams.

A **collector** is the box at the end. It describes how to gather the elements: into a list, a map, groups, or one text.

## In detail

A stream is not a data structure. It holds no elements, it does not change its source, and it can be used only once.

### The operations

| Kind | Examples | What it does |
|---|---|---|
| Intermediate, stateless | `filter`, `map`, `flatMap`, `mapMulti`, `peek` | Handles each element alone |
| Intermediate, stateful | `sorted`, `distinct`, `limit`, `skip`, `takeWhile`, `dropWhile` | Must remember something about other elements |
| Intermediate, custom | `gather` (final in Java 24) | Runs a `Gatherer`, for example a sliding window |
| Terminal | `forEach`, `reduce`, `collect`, `toList`, `count`, `min`, `max` | Starts the work and gives a result |
| Terminal, short-circuiting | `findFirst`, `findAny`, `anyMatch`, `allMatch`, `noneMatch` | May stop before the source ends |

An intermediate operation returns a new stream. A terminal operation returns something else, or nothing.

### One to one, one to many

- `map` turns each element into exactly one result.
- `flatMap` turns each element into a stream and joins all these streams into one.
- `mapMulti` (Java 16) gives you a consumer. For each element you call it zero, one or many times. It avoids creating a small stream for each element.

### Two ways to combine

- `reduce` combines **immutable** values: two numbers become a new number.
- `collect` fills a **mutable** container, such as an `ArrayList` or a `StringBuilder`. It creates one container and adds to it.

### The most useful collectors

| Collector | Result |
|---|---|
| `toList()`, `toSet()`, `toCollection(TreeSet::new)` | A collection |
| `joining(", ")` | One `String` |
| `toMap(key, value, merge)` | A map with one value for each key |
| `groupingBy(classifier, downstream)` | A map from group to the result for that group |
| `partitioningBy(predicate, downstream)` | A map that always has the keys `false` and `true` |
| `teeing(first, second, merger)` (Java 12) | Two collectors on the same elements, then one combined result |
| `counting()`, `summingLong(...)`, `averagingInt(...)` | Numbers, mostly as a downstream collector |

A **downstream collector** says what happens inside each group. `mapping`, `filtering`, `flatMapping` (both Java 9), `reducing` and `collectingAndThen` adapt another collector.

### Primitive streams

`IntStream`, `LongStream` and `DoubleStream` work without wrapper objects. They add `sum`, `average` and `summaryStatistics`. Change to them with `mapToInt`, `mapToLong` and `mapToDouble`, and go back with `boxed` or `mapToObj`.

## Internal working

### Building the pipeline

Each intermediate call creates a small object that points to the stage before it. No element is read. The stages form a linked chain:

```diagram flow A pipeline is a chain of stages
list.stream() -> filter(paid) -> map(amount) -> reduce(sum) -> result
```

The terminal operation walks back through the chain and wraps the stages into one object, called a `Sink` in the JDK source. The `accept` method of the filter's sink calls the `accept` method of the map's sink, and so on. Then the source pushes its elements into the first sink.

So the elements travel **one at a time through all stages**. The stream does not filter the whole list first and map it afterwards. Two stateless stages need one pass and no list in between.

```diagram cells The order of work for three elements, only A and C pass the filter
step | 1 | 2 | 3 | 4 | 5
element A | filter | *map* | | |
element B | | | filter | |
element C | | | | filter | *map*
```

### Barriers

`sorted` cannot pass on anything until it has seen the last element, because the last one might be the smallest. It collects everything in a buffer. This makes it a **barrier**: the stages before it finish completely, then the stages after it start.

`distinct` keeps a set of the elements seen so far. In a sequential stream it still passes on each new element at once.

### Short-circuiting

For a normal pipeline, the source uses one simple loop for all elements. If the pipeline contains a short-circuiting operation such as `limit` or `findFirst`, the source asks before each element whether anyone still wants more. This is why `Stream.iterate(1, n -> n * 2).limit(5)` ends, although the source is endless.

### Flags

The source tells the pipeline what it knows: whether it has an exact size, an order, sorted or distinct elements. The pipeline uses this knowledge. A `sorted()` on a stream that is already in natural order does nothing. `toArray` creates an array of the right size when the size is known. Since Java 9, `count()` may skip the pipeline completely if the size is known.

### Parallel streams

A `Spliterator` can split the source into two parts. A parallel stream splits again and again, and runs the parts as tasks in the **common fork/join pool**. The partial results are then combined.

```diagram flow A parallel reduction
source -[split]-> left half
source -[split]-> right half
left half -> partial result 1
right half -> partial result 2
partial result 1 -> combiner
partial result 2 -> combiner
combiner -> final result
```

By default the pool has one worker less than the number of processors, because the calling thread works too. All parallel streams of the application share this pool.

## Real-world examples

- **Reports.** Group orders by country and sum the amounts: `groupingBy(Order::country, summingLong(Order::cents))`.
- **Lookup maps.** Turn a list of customers into a map by id with `toMap(Customer::id, c -> c)`, then join it with a second list.
- **Export.** Map each row to a text and connect them with `joining("\n")`.
- **Validation.** `lines.stream().anyMatch(l -> l.quantity() <= 0)` stops at the first bad line.
- **Batches.** `ids.stream().gather(Gatherers.windowFixed(500))` cuts a long list into groups of 500 for a bulk request.

## Code walkthrough

This program builds a small sales report from orders with several lines.

```java run
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class Main {
    record Line(String product, int quantity, long priceCents) {
        long total() { return quantity * priceCents; }
    }
    record Order(int id, String country, boolean paid, List<Line> lines) {}

    public static void main(String[] args) {
        List<Order> orders = List.of(
                new Order(1, "DE", true, List.of(new Line("Lamp", 2, 3000), new Line("Desk", 1, 20000))),
                new Order(2, "FR", true, List.of(new Line("Lamp", 1, 3000))),
                new Order(3, "DE", false, List.of(new Line("Chair", 4, 9000))),
                new Order(4, "DE", true, List.of(new Line("Chair", 1, 9000))));

        Map<String, Long> byProduct = orders.stream()
                .filter(Order::paid)
                .flatMap(o -> o.lines().stream())
                .collect(Collectors.groupingBy(Line::product, TreeMap::new,
                        Collectors.summingLong(Line::total)));
        System.out.println(byProduct);

        Map<String, List<Integer>> idsByCountry = orders.stream()
                .collect(Collectors.groupingBy(Order::country, TreeMap::new,
                        Collectors.mapping(Order::id, Collectors.toList())));
        System.out.println(idsByCountry);

        Map<Boolean, Long> paidOrNot = orders.stream()
                .collect(Collectors.partitioningBy(Order::paid, Collectors.counting()));
        System.out.println(paidOrNot);

        String best = byProduct.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("none");
        System.out.println(best);
    }
}
```

```text
{Chair=9000, Desk=20000, Lamp=9000}
{DE=[1, 3, 4], FR=[2]}
{false=1, true=3}
Desk
```

1. `filter` removes the unpaid order 3, so its chairs do not count.
2. `flatMap` replaces each order with its lines. From here on the stream contains lines, not orders.
3. `groupingBy` gets three arguments: how to find the group, which map to create, and what to do inside a group. `TreeMap::new` gives a sorted and therefore stable output.
4. `summingLong` is the downstream collector. Without it, each group would be a `List<Line>`.
5. `mapping` changes the element before it goes into the inner list. The result holds ids instead of complete orders.
6. `partitioningBy` always gives both keys, even if one side is empty.
7. `max` returns an `Optional`, because the map could be empty. `orElse` decides what happens then.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| The code states the intention, not the loop | Stack traces are longer, and stepping through is harder |
| No temporary lists between stateless steps | Checked exceptions do not fit into the standard lambdas |
| Works on endless or very large sources | A stream can be used only once |
| Grouping and joining need one expression | Very long pipelines are hard to read |
| Parallel execution with one call | Parallel execution is often slower and shares one pool |

The setup of a pipeline creates a few objects. For a list of five elements inside a very hot method, a loop can be clearly faster. For normal business code the difference rarely matters, so choose the version that is easier to read.

## Comparison

| | Collection | Stream | Loop |
|---|---|---|---|
| Purpose | Stores elements | Describes a calculation | Controls each step |
| Can be used again | Yes | No | Yes, written again |
| When it runs | Already there | At the terminal operation | At once |
| Endless source | No | Yes, with short-circuiting | Yes, with `break` |
| Checked exceptions | Not relevant | Must be wrapped | Simple |
| Changes local variables | Not relevant | Not allowed | Allowed |

And the three ways to get a list:

| | `Stream.toList()` | `Collectors.toList()` | `Collectors.toUnmodifiableList()` |
|---|---|---|---|
| Since | Java 16 | Java 8 | Java 10 |
| Can be changed | No | Not promised, today an `ArrayList` | No |
| `null` elements | Allowed | Allowed | `NullPointerException` |

## Common mistakes

- **Forgetting the terminal operation.** `orders.stream().map(this::save);` saves nothing.
- **Using a stream twice.** The second use throws `IllegalStateException`.
- **Using `toMap` without a merge function** when keys can repeat. It throws `IllegalStateException` for the first duplicate.
- **Adding to an outside list in `forEach`.** It is unnecessary in a sequential stream and wrong in a parallel one. Use a collector.
- **Doing real work in `peek`.** The JDK may skip it. It is meant for debugging.
- **Putting `limit` before `filter`** when you want ten matching elements. The order of operations is part of the meaning.
- **Not closing a stream from `Files.lines`.** The file stays open.
- **Adding `parallel()` without measuring.** For small lists and for blocking calls it makes things worse.

## Best practices

1. Keep lambdas short. Move longer logic into a method with a good name and use a method reference.
2. Do not change outside state inside a pipeline.
3. Filter early, so that later stages have less work.
4. Use `mapToInt` and `mapToLong` for sums. This avoids boxing.
5. Always give `toMap` a merge function, unless a duplicate is really an error.
6. Give `groupingBy` a map such as `TreeMap::new` when the order matters.
7. Return `List` from public methods, not `Stream`, unless the caller really gains from laziness.
8. Put streams that hold resources into try-with-resources.
9. Use a loop when you need `break` with several conditions, an index, or checked exceptions.

## Production scenarios

### Every request became slow after one small change

A developer wrote `ids.parallelStream().map(client::load).toList()` to load prices faster. In a test it was faster. In production, 200 request threads use the same common pool, which has only a few workers. The HTTP calls block these workers, and other parallel streams in the application wait as well.

- **Evidence:** thread dumps show `ForkJoinPool.commonPool-worker` threads waiting in socket reads.
- **Fix:** use an executor made for blocking calls, for example virtual threads with a limit, or `Gatherers.mapConcurrent` since Java 24.

### The service fails with "Too many open files"

A job reads files with `Files.lines(path)` and never closes the stream. A terminal operation does not close it. The number of open files grows until the operating system refuses. Wrap the stream in try-with-resources.

### An import stops with "Duplicate key"

A nightly import builds a map with `toMap(Customer::email, c -> c)`. It worked for years. Then two customers shared one address, and the whole job failed. Decide with the business what a duplicate means: keep the newest, keep both with `groupingBy`, or reject the file with a clear message.

### A report needs too much memory

`groupingBy(Order::customer)` keeps all orders in memory, although the report shows only totals. With `summingLong` as downstream collector, only one number for each customer stays in memory. Often the better place for such a sum is the database query.

## Quick revision

- Source, intermediate operations, one terminal operation. Nothing runs before the terminal one.
- Elements go one by one through all stages. `sorted` is a barrier.
- A stream can be used once and does not change its source.
- `map` one to one, `flatMap` and `mapMulti` one to many.
- `reduce` for immutable values, `collect` for mutable containers.
- `toMap` throws for duplicate keys without a merge function, and for `null` values always.
- `groupingBy` has only keys that occur. `partitioningBy` always has `true` and `false`.
- `Stream.toList()` is unmodifiable and allows `null`.
- `teeing` since Java 12, `mapMulti` and `toList` since Java 16, `Gatherers` final in Java 24.
- Parallel streams need much data, cheap splitting, work on the processor, and no shared state.
