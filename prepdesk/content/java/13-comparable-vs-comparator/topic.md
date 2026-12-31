---
title: Comparable vs Comparator
day: 4
minutes: 50
summary: Define a correct order for your objects, combine comparators safely, and explain how Java sorts and why a wrong comparator can fail in production.
---
## In simple words

To sort things, you must be able to answer one question: which of these two comes first? Java can answer it for numbers and strings. For your own class, such as `Order`, you must give the answer.

There are two places where the answer can live:

- **`Comparable`** is inside the class. The object says: "I know how to compare myself with another one of my kind." This is called the *natural order*. There is only one.
- **`Comparator`** is outside the class. It is like a judge who looks at two objects and decides. You can have as many judges as you like: by date, by price, by name.

Think of books. Each book has a number on its back, and the library uses it as the standard order. That is `Comparable`. A visitor may still arrange the books on the table by size or by color. That is a `Comparator`.

## In detail

| | `Comparable<T>` | `Comparator<T>` |
|---|---|---|
| Method | `int compareTo(T other)` | `int compare(T a, T b)` |
| Package | `java.lang` | `java.util` |
| Where | In the class itself | In a separate object, often a lambda |
| How many | One for each class | Any number |

Both return an `int`, and only its sign matters:

- negative: the first object comes first
- zero: both have the same position
- positive: the first object comes later

The exact number has no meaning. `"a".compareTo("c")` returns -2, not -1, so never check for `== -1`.

### The contract

A comparison must follow these rules, or sorting and sorted collections do not work:

1. **Opposite signs.** If a comes before b, then b comes after a.
2. **Transitive.** If a comes before b and b before c, then a comes before c.
3. **Equal elements behave the same.** If a and b compare as 0, both must have the same relation to any c.
4. **Recommended: consistent with equals.** `compareTo` returns 0 exactly when `equals` returns `true`.

### Building comparators

Since Java 8, you rarely write `compare` yourself. You combine small parts:

```java
record Customer(String name, String city, int orders) {}

Comparator<Customer> byCityThenOrders = Comparator
        .comparing(Customer::city)
        .thenComparing(Comparator.comparingInt(Customer::orders).reversed())
        .thenComparing(Customer::name);
```

| Method | Purpose |
|---|---|
| `comparing(key)` | Order by a key with a natural order |
| `comparingInt`, `comparingLong`, `comparingDouble` | The same without boxing |
| `thenComparing(...)` | Decides when the previous part returns 0 |
| `reversed()` | Turns around the whole comparator built so far |
| `nullsFirst(c)`, `nullsLast(c)` | Defines the place of `null` |
| `naturalOrder()`, `reverseOrder()` | Uses `compareTo`, forward or backward |

## Internal working

### Who calls your comparison?

`List.sort`, `Collections.sort`, `Arrays.sort` for objects and `Stream.sorted` all use the same algorithm: **TimSort**. It is a merge sort that uses order that already exists in the data.

```diagram flow TimSort in four steps
find a run that is already sorted -> extend short runs to a minimum length -> merge neighboring runs -> sorted array
```

1. It looks for *runs*, parts that are already ascending. A strictly descending part is reversed in place.
2. A short run is extended with binary insertion sort. In the JDK, the minimum length is between 16 and 32 for larger arrays. Arrays with fewer than 32 elements are sorted by this step alone.
3. Neighboring runs are merged. When one run wins many times in a row, the algorithm jumps ahead with a search instead of comparing each element.

A sorted list with n elements needs only n - 1 comparisons. In general the cost is O(n log n), and up to n / 2 additional references are needed for merging.

TimSort is **stable**: elements that compare as 0 keep their order.

```diagram cells Stable sorting by city
before | *Bonn, Mia* | Aachen, Tom | *Bonn, Ali*
after | Aachen, Tom | *Bonn, Mia* | *Bonn, Ali*
```

### Primitive arrays are different

`Arrays.sort(int[])` uses a dual-pivot quicksort, combined with other methods for special cases. It is not stable. For primitive values nobody can see this, because two equal `int` values cannot be told apart. It works without boxing and without calling a comparison method, so it is much faster than sorting an `Integer[]`.

### Sorted collections

`TreeMap`, `TreeSet` and `PriorityQueue` also use the comparison. `TreeSet` and `TreeMap` never call `equals`. If the comparison returns 0, the two keys are the same key for them.

## Real-world examples

- **A price list.** Products are sorted by price, then by name, so that the order is the same after each reload.
- **Time events.** `Instant` and `LocalDate` implement `Comparable`, so events sort by time without extra code.
- **Version numbers.** "1.10" must come after "1.9". The natural order of strings gets this wrong, so a special comparator is needed.
- **Names in a phone book.** German users expect "Äpfel" next to "Apfel". A `Collator` knows such rules.
- **Task lists.** Sort by due date, with tasks without a date at the end: `nullsLast`.

## Code walkthrough

A shop sorts its orders in three ways.

```java run
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Main {
    record Order(int id, String customer, int cents, String coupon) implements Comparable<Order> {
        @Override public int compareTo(Order other) { return Integer.compare(id, other.id); }
        @Override public String toString() { return id + ":" + customer; }
    }

    public static void main(String[] args) {
        List<Order> orders = new ArrayList<>(List.of(
                new Order(3, "Mia", 5000, null),
                new Order(1, "Tom", 9900, "SPRING"),
                new Order(4, "Ali", 5000, "APRIL"),
                new Order(2, "Mia", 700, null)));

        orders.sort(null);
        System.out.println(orders);

        orders.sort(Comparator.comparingInt(Order::cents).reversed().thenComparing(Order::customer));
        System.out.println(orders);

        orders.sort(Comparator.comparing(Order::coupon, Comparator.nullsLast(Comparator.naturalOrder())));
        System.out.println(orders);
    }
}
```

```text
[1:Tom, 2:Mia, 3:Mia, 4:Ali]
[1:Tom, 4:Ali, 3:Mia, 2:Mia]
[4:Ali, 1:Tom, 3:Mia, 2:Mia]
```

1. `Order` implements `Comparable` and compares the ids with `Integer.compare`. This cannot overflow, unlike `id - other.id`.
2. `sort(null)` means "use the natural order". `Collections.sort(orders)` does the same.
3. The second sort starts with the highest amount. `reversed()` applies only to what stands **before** it, so the names are compared in normal order.
4. The orders 3 and 4 have the same amount. `thenComparing` puts "Ali" before "Mia".
5. The third sort uses a key that can be `null`. `nullsLast` wraps the comparator of the **key**, not that of the order.
6. The two orders without a coupon compare as 0. Because sorting is stable, 3 stays before 2, as in the line above.

## Advantages and disadvantages

| | Advantages | Disadvantages |
|---|---|---|
| `Comparable` | Works everywhere without extra code: `sort`, `TreeMap`, `Collections.max` | Only one order, and you must be able to change the class |
| `Comparator` | Many orders, also for classes that you cannot change | Must be passed each time, and people can forget it |

A comparator is also easier to test alone, and easier to read near the place where it is used. A natural order is right only if everybody would expect the same one. For a date it is obvious. For a customer it is not: by name, by number, or by revenue?

## Comparison

### Which one should you use?

| Situation | Choice |
|---|---|
| The class is a value with one obvious order, such as a version or an amount of money in one currency | `Comparable` |
| A list on the screen can be sorted by different columns | `Comparator` |
| You cannot change the class | `Comparator` |
| Elements can be `null` | `Comparator` with `nullsFirst` or `nullsLast` |
| The order depends on the language of the user | `Collator`, which is a `Comparator` |

### Ways to sort

| | `list.sort(c)` | `stream.sorted(c)` | `Arrays.sort(int[])` | `TreeSet` |
|---|---|---|---|---|
| Changes the source | Yes | No | Yes | Separate collection |
| Stable | Yes | Yes, for ordered streams | Not visible for primitives | Drops equal elements |
| Cost | O(n log n) | O(n log n) | O(n log n) | O(log n) for each insert |
| Good for | Lists you own | Part of a stream | Large amounts of numbers | Data that must always stay sorted |

## Common mistakes

- **Subtracting.** `return a.id - b.id;` overflows for large numbers with different signs and then returns the wrong sign.
- **Never returning 0.** `a > b ? 1 : -1` breaks the contract for equal values.
- **Comparing doubles with `<` and `>`.** `NaN` breaks this. Use `Double.compare`.
- **Forgetting `null`.** `comparing(Customer::city)` throws a `NullPointerException` if one city is `null`.
- **Expecting `reversed()` to affect only the last part.** It turns around everything before it.
- **Putting elements into a `TreeSet` with an incomplete comparator.** Elements that compare as 0 disappear.
- **Changing the data while it is being sorted.** Another thread that updates the sort key can break the sort.
- **Sorting numbers that are stored as text.** `"10"` comes before `"9"`.

## Best practices

1. Build comparators with `comparing` and `thenComparing`. Do not write `if` chains.
2. Use `Integer.compare`, `Long.compare` and `Double.compare`. Never subtract.
3. End with a unique field such as the id. Then the order is always the same, which matters for paging.
4. Store frequently used comparators as constants, for example `Order.BY_DATE`.
5. Keep `compareTo` consistent with `equals`, or document the difference.
6. Decide where `null` belongs, and write it down with `nullsFirst` or `nullsLast`.
7. Let the database sort if the data comes from there and you need only a part of it.
8. Test a comparator with equal elements, `null`, extreme values and swapped arguments.

## Production scenarios

### "Comparison method violates its general contract!"

A list that was sorted without problems for months suddenly throws an `IllegalArgumentException` with this message. The comparator treats `null` as equal to everything, and today's list is longer and contains more `null` values. TimSort checks the contract only by chance, while merging, so small lists never show the problem. Repair the comparator. Do not switch to the old merge sort with a system property, because that only hides the wrong order.

### Rows appear twice or are missing when users turn pages

The query sorts by date only. Many rows have the same date, and the database may return them in a different order for each page. Add the id as the last sort criterion.

### Sorting takes seconds for a few thousand rows

The comparator parses a date from text or loads a related object in each call. A sort of 10,000 elements can call it more than 100,000 times. Calculate the key once for each element, sort by the stored key, and the time drops.

## Quick revision

- `Comparable`: `compareTo`, natural order, one for each class. `Comparator`: `compare`, any number.
- Only the sign of the result counts.
- Contract: opposite signs, transitive, equal elements behave the same.
- Never subtract. Use `Integer.compare`.
- `comparing`, `thenComparing`, `reversed`, `nullsLast`.
- `reversed()` affects the whole chain before it.
- Objects: TimSort, stable, O(n log n), n - 1 comparisons for sorted data.
- Primitives: dual-pivot quicksort, no comparator possible.
- `TreeSet` and `TreeMap` use the comparison, not `equals`.
- `BigDecimal`: 1.0 and 1.00 compare as 0 but are not equal.
- `Collator` for text that people read.
