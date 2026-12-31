## What is the difference between Comparable and Comparator?
id: comparable-or-comparator
level: basic
type: concept

### Short answer
`Comparable` is implemented by the class itself and defines its natural order with `compareTo`. `Comparator` is a separate object that compares two elements with `compare`. A class has one natural order, but I can write any number of comparators, even for classes that I cannot change.

### Explanation
The difference is about responsibility. With `Comparable`, the order is part of the meaning of the type. `Integer`, `String`, `LocalDate` and all enums have it. Everything in the JDK that needs an order then works without further information: `Collections.sort`, `TreeMap`, `PriorityQueue`, `Stream.sorted()`.

With `Comparator`, the order belongs to the place of use. A table on the screen sorts by price today and by name after the next click. None of these is *the* order of a product.

My rule: implement `Comparable` only if every user of the class would expect the same order without asking. Otherwise provide named comparators, perhaps as constants in the class.

If a class has a natural order and you also pass a comparator, the comparator wins.

`Comparator` is a functional interface, so a lambda or a method reference is enough. `Comparable` has only one abstract method too, but a lambda makes no sense there, because an object must compare *itself*.

### Example
```java run
import java.util.*;

public class Main {
    record Product(String name, int cents) implements Comparable<Product> {
        static final Comparator<Product> BY_PRICE = Comparator.comparingInt(Product::cents);
        @Override public int compareTo(Product o) { return name.compareTo(o.name); }
        @Override public String toString() { return name; }
    }
    public static void main(String[] args) {
        List<Product> list = Arrays.asList(new Product("tea", 300), new Product("bread", 450),
                new Product("milk", 120));
        Collections.sort(list);
        System.out.println(list);
        list.sort(Product.BY_PRICE);
        System.out.println(list);
        System.out.println(Collections.max(list) + " " + Collections.max(list, Product.BY_PRICE));
    }
}
```
```text
[bread, milk, tea]
[milk, tea, bread]
tea bread
```

### Remember
- Inside the class: `Comparable`. Outside: `Comparator`.
- One natural order, many comparators.
- An explicit comparator has priority over the natural order.

### Common wrong answers
- "Comparable is old and Comparator replaced it." Both are current and have different purposes.
- "Records and all other classes are comparable by default." Enums are. Records must implement the interface themselves.

### Follow-ups
- **What happens when you sort objects without any order?** With a raw type or a stream, you get a `ClassCastException` at run time. `Collections.sort(list)` does not compile, because it requires `Comparable`.
- **In which order do enums compare?** In the order of their declaration. `compareTo` is final in `Enum`, so use a comparator for another order.

## Which rules must compareTo follow?
id: compareto-contract
level: basic
type: concept

### Short answer
The sign must be opposite when I swap the arguments. The order must be transitive: if a is before b and b is before c, a is before c. Elements that compare as 0 must behave the same towards all others. It is also strongly recommended that 0 means the same as `equals`, but this is not required.

### Explanation
Sorting algorithms save comparisons by **drawing conclusions**. If they know that a ≤ b and b ≤ c, they never ask about a and c. If the conclusions are wrong, the result is wrong too, and nobody can predict how.

Some more points of the contract:

- `compareTo(null)` should throw a `NullPointerException`. It should not return a number.
- Both directions must agree about exceptions: if `a.compareTo(b)` throws, `b.compareTo(a)` must throw as well.
- Only the sign is defined. `String.compareTo` returns the difference of two characters or lengths, so results such as -2 or 31 are normal.

Typical violations in real code:

| Code | Broken rule |
|---|---|
| `a > b ? 1 : -1` | Equal values: both say "I come later" |
| `a.x - b.x` | Overflow destroys the sign and the transitivity |
| "`null` is equal to everything" | Elements with result 0 behave differently |
| "equal if the difference is below 0.01" | 1.000 = 1.009 and 1.009 = 1.018, but 1.000 < 1.018 |

### Example
```java run
import java.util.Comparator;

public class Main {
    public static void main(String[] args) {
        Comparator<Double> nearly = (a, b) -> Math.abs(a - b) < 0.01 ? 0 : Double.compare(a, b);
        System.out.println(nearly.compare(1.000, 1.009));
        System.out.println(nearly.compare(1.009, 1.018));
        System.out.println(nearly.compare(1.000, 1.018));
        System.out.println("a".compareTo("c") + " " + "a".compareTo("abc"));
    }
}
```
```text
0
0
-1
-2 -2
```

### Remember
- Opposite signs, transitive, equal elements behave the same.
- Check the sign, never a specific number.
- Algorithms rely on conclusions from earlier comparisons.

### Common wrong answers
- "compareTo returns -1, 0 or 1." It can return any `int`.
- "The compiler or the JVM checks the contract." Nobody checks it. TimSort sometimes notices a violation.

### Follow-ups
- **How do you test a comparator?** Take a small set of interesting values and check the rules for all pairs and triples.
- **How do you compare amounts with a tolerance?** Not in a comparator. Round both values to the same unit first, and compare the rounded values.

## How do you sort objects by several fields?
id: sort-several-fields
level: basic
type: concept

### Short answer
With `Comparator.comparing` for the first field and `thenComparing` for each further field. The next part is asked only when the previous one returns 0. For a descending field, I wrap only this part, for example `thenComparing(Order::date, Comparator.reverseOrder())`.

### Explanation
The chain reads like the requirement: "by city, then by number of orders descending, then by name". Compared with nested `if` statements, there are fewer places for mistakes, and nobody forgets the case for equal values.

Useful details:

- `comparingInt`, `comparingLong` and `comparingDouble` avoid boxing.
- The second argument of `comparing` and `thenComparing` is a comparator for the **key**. This is the place for `reverseOrder()`, `nullsLast(...)` or `String.CASE_INSENSITIVE_ORDER`.
- End with a unique field. Then the result is completely defined, which makes tests and paging reliable.

Because sorting is stable, there is an older way: sort by the least important field first, then by the more important one. It works, but it sorts several times. The chain is better.

Do not concatenate the fields to one string and compare it. `"ab" + "c"` and `"a" + "bc"` are the same text, numbers sort wrong, and each comparison creates garbage.

### Example
```java run
import java.util.*;

public class Main {
    record Customer(String name, String city, int orders) {}

    public static void main(String[] args) {
        List<Customer> customers = new ArrayList<>(List.of(
                new Customer("Tom", "Bonn", 3), new Customer("Ali", "Bonn", 7),
                new Customer("Mia", "Aachen", 1), new Customer("Eva", "Bonn", 7)));
        customers.sort(Comparator.comparing(Customer::city)
                .thenComparing(Customer::orders, Comparator.reverseOrder())
                .thenComparing(Customer::name));
        for (Customer c : customers) System.out.println(c.city() + " " + c.orders() + " " + c.name());
    }
}
```
```text
Aachen 1 Mia
Bonn 7 Ali
Bonn 7 Eva
Bonn 3 Tom
```

### Remember
- `thenComparing` decides only ties.
- Put the direction and the `null` rule on the key.
- Last criterion: something unique.

### Common wrong answers
- "Call sort once for each field, the most important first." This gives the wrong result, because the last sort dominates. The order would have to be reversed.
- "thenComparing sorts the list a second time." There is one sort. The comparator has several steps.

### Follow-ups
- **How do you do this inside compareTo?** Keep the chain in a `private static final Comparator` and call it from `compareTo`.
- **How do you sort by a column that the user chooses?** Use a map from allowed column names to comparators. This also prevents sorting by unknown fields.

## Why should you never write a comparator with subtraction?
id: subtraction-overflow
level: intermediate
type: tricky

### Short answer
Because `a - b` can overflow. If `a` is a large positive and `b` a large negative number, the result does not fit into an `int` and gets the wrong sign. The sort order is then silently wrong. `Integer.compare(a, b)` has no such problem and costs nothing extra.

### Explanation
An `int` holds values up to 2,147,483,647. The difference of two `int` values can be almost twice as large. On overflow Java throws no exception and simply keeps the low 32 bits.

As long as all values are small and not negative, subtraction works. That is why it survives reviews and tests. Ids, prices and ages are harmless, but hash codes, differences and measured values are not. A later change of the data can activate the bug.

With other types it is even worse:

- **`long`:** the result must be cast to `int`, which cuts off the upper 32 bits. `(int) (4_294_967_296L - 0)` is 0, so two different values seem equal.
- **`double`:** a cast rounds towards zero. The difference between 0.9 and 0.2 becomes 0, and small differences disappear.

The overflow also breaks transitivity, so it can lead to the exception "Comparison method violates its general contract!".

### Example
```java run
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<Integer> balances = Arrays.asList(2_000_000_000, -2_000_000_000, 0);
        balances.sort((a, b) -> a - b);
        System.out.println(balances);
        balances.sort(Integer::compare);
        System.out.println(balances);
        System.out.println(2_000_000_000 - (-2_000_000_000));
        System.out.println((int) (0.9 - 0.2) + " " + Double.compare(0.9, 0.2));
    }
}
```
```text
[2000000000, -2000000000, 0]
[-2000000000, 0, 2000000000]
-294967296
0 1
```

### Remember
- Overflow changes the sign without an exception.
- Casting `long` or `double` differences to `int` loses information.
- `Integer.compare`, `Long.compare`, `Double.compare`, or `comparingInt`.

### Common wrong answers
- "Subtraction is faster." The JIT compiler produces very short code for `Integer.compare`. There is no reason to accept the risk.
- "It is safe, because ids are positive." It is, until somebody uses the same pattern for other values. Reviewers should not have to think about it.

### Follow-ups
- **When is subtraction really safe?** When both values are guaranteed to be non-negative, because the difference then always fits.
- **Would Math.subtractExact help?** It throws an `ArithmeticException` on overflow. That is better than a wrong order, but `Integer.compare` simply works.

## What does "consistent with equals" mean, and what happens if it is violated?
id: consistent-with-equals
level: intermediate
type: concept

### Short answer
It means that `compareTo` returns 0 exactly when `equals` returns `true`. If it is violated, sorted and hash-based collections disagree about what a duplicate is. `BigDecimal` is the well-known example: 1.0 and 1.00 are not equal, but `compareTo` returns 0, so a `HashSet` keeps both and a `TreeSet` only one.

### Explanation
`TreeSet` and `TreeMap` ask only the comparison. For them, 0 means "the same key". The contract of the interface `Set`, on the other hand, is written in terms of `equals`. With an inconsistent order, the sorted set still behaves in a defined way, but it no longer follows the general contract of `Set`.

Three consequences:

- **Lost elements.** A `TreeSet<Employee>` that compares by salary keeps only one person for each salary.
- **Asymmetric equality.** With a case-insensitive `TreeSet` that contains "a", the call `treeSet.equals(Set.of("A"))` is `true`, but `Set.of("A").equals(treeSet)` is `false`.
- **Surprising removal.** `removeAll` in `AbstractSet` calls `contains` either on the set or on the argument, depending on which is larger. If both use different rules for equality, the result depends on the sizes.

For pure sorting, consistency is not needed. A comparator by price that returns 0 for different products with the same price is perfectly fine for `list.sort`.

### Example
```java run
import java.math.BigDecimal;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<BigDecimal> prices = List.of(new BigDecimal("1.0"), new BigDecimal("1.00"));
        System.out.println(new HashSet<>(prices).size() + " " + new TreeSet<>(prices).size());

        Set<String> codes = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        codes.add("a");
        System.out.println(codes.equals(Set.of("A")) + " " + Set.of("A").equals(codes));
    }
}
```
```text
2 1
true false
```

### Remember
- 0 means "duplicate" for `TreeSet` and `TreeMap`.
- Required for natural orders? No, but strongly recommended.
- Add a unique last criterion when you use a comparator for a sorted set.

### Common wrong answers
- "TreeSet calls equals after the comparison returns 0." It never calls `equals`.
- "A comparator must be consistent with equals, or sorting fails." Sorting only needs the other rules of the contract.

### Follow-ups
- **How do you compare BigDecimal values for equality?** Use `a.compareTo(b) == 0` if the scale does not matter.
- **How do you make BigDecimal safe as a hash key?** Bring all values to one scale with `setScale`, or call `stripTrailingZeros()`.

## How do you sort a list that contains null values?
id: sorting-nulls
level: intermediate
type: concept

### Short answer
I decide where `null` belongs and use `Comparator.nullsFirst` or `nullsLast`. If the elements can be `null`, I wrap the whole comparator. If only a field can be `null`, I wrap the comparator of the key: `comparing(Task::due, nullsLast(naturalOrder()))`. Without this, the sort throws a `NullPointerException`.

### Explanation
There are two different cases, and mixing them up is the usual mistake:

- **An element is `null`.** `comparing(Task::due)` calls `null.due()` and fails. Needed: `nullsLast(comparing(Task::due))`.
- **The key is `null`.** The element exists, but `due()` returns `null`. `nullsLast(comparing(Task::due))` does **not** help here, because it checks only the elements. Needed: `comparing(Task::due, nullsLast(naturalOrder()))`.

`nullsFirst` and `nullsLast` treat two `null` values as equal and any `null` as smaller or greater than all other values. That follows the contract. A handwritten "if one is null, return 0" does not.

One detail with `reversed()`: `comparing(Task::due, nullsLast(naturalOrder())).reversed()` moves the `null` values to the front, because everything is turned around. To sort descending with `null` at the end, write `nullsLast(reverseOrder())`.

A better idea is to avoid `null` in the first place. In SQL the same question has different defaults: databases disagree about where `NULL` belongs. Write `NULLS LAST` if your database supports it.

### Example
```java run
import java.time.LocalDate;
import java.util.*;
import static java.util.Comparator.*;

public class Main {
    record Task(String name, LocalDate due) {
        @Override public String toString() { return name; }
    }
    public static void main(String[] args) {
        List<Task> tasks = new ArrayList<>(List.of(
                new Task("clean up", null),
                new Task("invoice", LocalDate.of(2026, 3, 1)),
                new Task("report", LocalDate.of(2026, 1, 15))));
        tasks.sort(comparing(Task::due, nullsLast(naturalOrder())));
        System.out.println(tasks);
        tasks.sort(comparing(Task::due, nullsLast(naturalOrder())).reversed());
        System.out.println(tasks);
        tasks.sort(comparing(Task::due, nullsLast(reverseOrder())));
        System.out.println(tasks);
        try {
            tasks.sort(nullsLast(comparing(Task::due)));
        } catch (NullPointerException e) {
            System.out.println("null key");
        }
    }
}
```
```text
[report, invoice, clean up]
[clean up, invoice, report]
[invoice, report, clean up]
null key
```

### Remember
- Element `null`: wrap the whole comparator. Key `null`: wrap the key comparator.
- `reversed()` also moves the `null` values.
- Two `null` values are equal to each other.

### Common wrong answers
- "nullsLast around the comparator solves both cases." It never looks at the keys.
- "Return 0 if one value is null." This breaks the contract and can lead to an exception in large lists.

### Follow-ups
- **What does nullsLast(null) mean?** It is allowed: all non-null values are treated as equal.
- **Can a TreeMap have a null key?** Yes, if its comparator handles `null`, for example `new TreeMap<>(nullsFirst(naturalOrder()))`.

## Why does comparing(o -> o.total()).reversed() not compile?
id: reversed-type-inference
level: intermediate
type: tricky

### Short answer
Because the compiler cannot find out the type of `o`. Normally it learns the type from the target, for example the parameter of `sort`. When `.reversed()` is called on the result, `comparing(...)` stands alone and has no target type. So `o` becomes `Object`, which has no method `total`. A method reference `Order::total` solves it, because it names the class.

### Explanation
Java infers generic types for one expression with its target. In `orders.sort(comparing(o -> o.total()))`, the target is `Comparator<? super Order>`, so `o` is an `Order`. In a method chain, the first call is evaluated without looking at what follows.

There are four ways to help the compiler:

1. A method reference: `comparing(Order::total).reversed()`. This is the best choice.
2. An explicit parameter type: `comparing((Order o) -> o.total()).reversed()`.
3. Explicit type arguments: `Comparator.<Order, Integer>comparing(o -> o.total()).reversed()`.
4. No `reversed()`: `comparing(o -> o.total(), Comparator.reverseOrder())`. Here the call has a target type again.

The same rule explains why a `thenComparing` after a lambda fails. A method reference is not always enough: if the method is overloaded, the compiler may not be able to choose either.

### Example
```java error
record Order(int id, int total) {}

void sort(List<Order> orders) {
    orders.sort(Comparator.comparing(o -> o.total()).reversed());
}
```

These versions compile:

```java
record Order(int id, int total) {}

void sort(List<Order> orders) {
    orders.sort(Comparator.comparing(Order::total).reversed());
    orders.sort(Comparator.comparing((Order o) -> o.total()).reversed());
    orders.sort(Comparator.comparing(o -> o.total(), Comparator.reverseOrder()));
}
```

### Remember
- In a chain, the first call has no target type.
- Method references carry the type.
- Direction on the key avoids `reversed()`.

### Common wrong answers
- "Lambdas cannot be used with reversed." They can, with an explicit parameter type.
- "It is a bug in the compiler." The language specification defines inference this way, to keep it understandable and fast.

### Follow-ups
- **Does var help?** No. `var c = comparing(o -> o.total())` has no target type either and does not compile.
- **What does Collections.reverseOrder(comparator) do?** It turns around a given comparator, like `reversed()`. As a wrapping method, it does pass the target type to its argument.

## What causes "Comparison method violates its general contract!"?
id: general-contract-violation
level: advanced
type: concept

### Short answer
TimSort throws this `IllegalArgumentException` when, during a merge, the results of the comparator contradict each other. The cause is a comparator that breaks the contract: subtraction with overflow, treating `null` as equal to everything, or values that change during the sort. It depends on the data and appears only by chance, usually in lists with 32 or more elements.

### Explanation
The sort does not test the contract. That would need too many comparisons. But the merge step makes assumptions, for example that the last element of one run is greater than all elements that are left in the other. If a run is unexpectedly empty at the end, an earlier answer must have been wrong. The algorithm then throws, because continuing could destroy data.

This has practical consequences:

- **No exception does not mean a correct comparator.** Often the result is only in the wrong order.
- **Small lists never show it.** Below 32 elements, the JDK uses only binary insertion sort, without a merge.
- **It can start after years,** when the list gets longer or the first `null` appears.

My steps to find the cause:

1. Read the comparator and check each branch: equal values, `null`, both `null`, overflow, `NaN`.
2. Ask whether the sort key can change during the sort, for example because another thread updates it or because the comparator uses the current time.
3. If it is still unclear, take the failing data, and test all pairs for opposite signs and all triples for transitivity.

The system property `java.util.Arrays.useLegacyMergeSort=true` activates the old algorithm, which never complains. It hides the symptom, and the order stays wrong.

### Example
```java run
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Comparator<Integer> wrong = (a, b) -> a == null || b == null ? 0 : Integer.compare(a, b);
        Comparator<Integer> right = Comparator.nullsLast(Comparator.naturalOrder());

        List<Integer> few = Arrays.asList(3, null, 1);
        few.sort(wrong);
        System.out.println(few + " no exception, but not sorted");

        Random random = new Random(0);
        List<Integer> many = new ArrayList<>();
        for (int i = 0; i < 100; i++) many.add(random.nextInt(4) == 0 ? null : random.nextInt(1000));
        try {
            many.sort(wrong);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        many.sort(right);
        System.out.println(many.getLast());
    }
}
```
```text
[3, null, 1] no exception, but not sorted
Comparison method violates its general contract!
null
```

### Remember
- The comparator is wrong, not the sort.
- The check is a side effect of merging.
- Look for `null`, overflow, missing 0 and changing keys.

### Common wrong answers
- "Catch the exception and sort again." The comparator stays wrong, and the list may be left partly sorted.
- "It is a bug that came with Java 7." Java 7 introduced TimSort for objects and so made existing bugs visible.

### Follow-ups
- **What state is the list in after the exception?** Not defined. For `ArrayList`, the internal array is sorted directly, so elements can already be in new places.
- **Does parallelSort check it too?** It sorts its parts with TimSort, so the exception can occur there as well, but it is just as little guaranteed.

## How does TimSort work, and why does Java use it for objects?
id: timsort
level: advanced
type: concept

### Short answer
TimSort is a stable merge sort that uses parts which are already sorted. It finds these runs, extends short ones with binary insertion sort, and merges them. Sorted data needs only n - 1 comparisons, and the worst case is O(n log n). Java uses it for objects because it is stable and saves comparisons, which can be expensive calls.

### Explanation
Real data is rarely random. A list is sorted and then gets a few new rows at the end, or two sorted lists are joined. Classic merge sort takes the same time for all of these. TimSort becomes faster the more order it finds.

The main ideas:

1. **Runs.** From the current position it takes the longest ascending part, or a **strictly** descending part, which it reverses. "Strictly" matters: reversing equal elements would destroy the stability.
2. **Minimum length.** Short runs are extended to a minimum between 16 and 32 elements in the JDK. Insertion sort is efficient for such small parts.
3. **Balanced merging.** The run lengths are kept on a stack with rules that make sure that runs of similar length are merged.
4. **Galloping.** If one run wins several times in a row, the algorithm searches with growing steps for the position where the other run continues, and copies a whole block.

The merge copies only the shorter run to a temporary array, so it needs at most n / 2 additional references.

For primitives, stability has no visible meaning and a comparison is a single instruction. There a quicksort variant is faster, because it moves data inside one array and uses the cache well.

### Example
```java run
import java.util.*;

public class Main {
    static int comparisons(List<Integer> list) {
        int[] count = {0};
        new ArrayList<>(list).sort((a, b) -> { count[0]++; return a.compareTo(b); });
        return count[0];
    }
    public static void main(String[] args) {
        List<Integer> numbers = new ArrayList<>();
        for (int i = 0; i < 1_000; i++) numbers.add(i);
        System.out.println("sorted:     " + comparisons(numbers));
        System.out.println("descending: " + comparisons(numbers.reversed()));
        Collections.shuffle(numbers, new Random(1));
        System.out.println("shuffled, more than 8000: " + (comparisons(numbers) > 8_000));
    }
}
```
```text
sorted:     999
descending: 999
shuffled, more than 8000: true
```

### Remember
- Runs, minimum length, merging, galloping.
- Stable, O(n log n) in the worst case, O(n) for sorted data.
- Up to n / 2 additional references.

### Common wrong answers
- "Collections.sort uses quicksort." Quicksort variants are used only for primitive arrays.
- "TimSort sorts in place." It needs temporary memory for merging.

### Follow-ups
- **Is there a faster method than O(n log n)?** Not with comparisons alone. Counting sort and radix sort are faster for small ranges of numbers, because they do not compare.
- **What does List.sort do for a LinkedList?** The default method copies the elements to an array, sorts it, and writes them back through the iterator.

## What is a stable sort, and when does stability matter?
id: sort-stability
level: intermediate
type: concept

### Short answer
A stable sort keeps the original order of elements that compare as equal. It matters when the elements have more information than the sort key. For example, if orders are already sorted by date and I sort them by customer, each customer's orders stay in date order. Sorting objects in Java is stable, and this is guaranteed.

### Explanation
Stability is guaranteed by the documentation of `List.sort`, `Collections.sort`, `Arrays.sort(Object[])` and `Arrays.parallelSort` for objects. For `Stream.sorted`, it is guaranteed for ordered streams. A stream from a `HashSet` has no order that could be kept.

Where it helps:

- **Tables on the screen.** The user clicks on "name", then on "city". People expect that names stay sorted inside each city.
- **Merging of data from sources with different priority.** Put the preferred source first, sort by key, and keep the first element of each group.

Where you should not rely on it: across system borders. SQL's `ORDER BY` promises nothing for equal values. A `PriorityQueue` is not stable either. So write all criteria into the comparator if the order matters. A reader cannot see that a line depends on the order of its input.

For `int[]`, the question has no meaning, because equal values cannot be distinguished. For `double[]`, `-0.0` and `0.0` can be distinguished, but the sort treats them as different values.

### Example
```java run
import java.util.*;

public class Main {
    record Order(String customer, int day) {
        @Override public String toString() { return customer + day; }
    }
    public static void main(String[] args) {
        List<Order> orders = new ArrayList<>(List.of(new Order("B", 1), new Order("A", 2),
                new Order("B", 3), new Order("A", 4)));
        orders.sort(Comparator.comparing(Order::customer));
        System.out.println(orders);
        orders.sort(Comparator.comparing(Order::customer).reversed());
        System.out.println(orders);
    }
}
```
```text
[A2, A4, B1, B3]
[B1, B3, A2, A4]
```

`reversed()` changes the order of the customers, but the days inside each customer stay ascending. A reversed comparator is still used by a stable sort.

### Remember
- Equal elements keep their order.
- Guaranteed for objects in the JDK, not in SQL.
- Explicit criteria are better than hidden stability.

### Common wrong answers
- "Stable means that the sort does not crash or has constant speed." It is only about the order of equal elements.
- "reversed() is the same as sorting and then reversing the list." Reversing the list also turns around equal elements: `[B3, B1, A4, A2]`.

### Follow-ups
- **How do you make an unstable sort stable?** Add the original position as the last criterion.
- **Is heapsort stable?** No. Moving elements between distant positions of the heap destroys the order.

## Why does Arrays.sort use a different algorithm for int arrays than for objects?
id: primitive-vs-object-sort
level: advanced
type: concept

### Short answer
Equal `int` values cannot be told apart, so stability is not needed, and comparing them is almost free. A dual-pivot quicksort fits that: it needs little extra memory and uses the cache well. For objects, stability is guaranteed and each comparison can be expensive, so Java uses TimSort. As a result, sorting an `int[]` is much faster than sorting an `Integer[]`.

### Explanation
An `int[]` is one block of memory with the values themselves. An `Integer[]` holds references. Each comparison must follow two of them, possibly to distant places in memory, and call a method.

The primitive sort is today a combination of methods. Small parts use insertion sort. Data with long sorted parts is merged. For `byte`, `short` and `char`, counting sort is used for larger arrays. Since Java 14, the algorithm switches to heapsort when the recursion gets too deep, which guarantees O(n log n). Before that, specially prepared input could lead to quadratic time.

There is no version of `Arrays.sort` for `int[]` with a comparator. If you need another order:

- **Descending:** sort ascending and read from the end, or reverse the array.
- **By another key:** box the values, or pack key and index into one `long`, sort the `long[]`, and unpack. The second way is fast and common in performance-critical code.

`Arrays.parallelSort` splits large arrays over the common fork-join pool. It is useful for very large arrays on a machine with free processors. In a web server that is already busy, it takes processor time away from other requests.

### Example
```java run
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] cents = {500, 120, 900, 120};
        // sort positions by value: value in the high half, position in the low half
        long[] packed = new long[cents.length];
        for (int i = 0; i < cents.length; i++) packed[i] = ((long) cents[i] << 32) | i;
        Arrays.sort(packed);
        int[] positions = Arrays.stream(packed).mapToInt(p -> (int) p).toArray();
        System.out.println(Arrays.toString(positions));

        Integer[] boxed = {0, 1, 2, 3};
        Arrays.sort(boxed, (a, b) -> Integer.compare(cents[a], cents[b]));
        System.out.println(Arrays.toString(boxed));
    }
}
```
```text
[1, 3, 0, 2]
[1, 3, 0, 2]
```

### Remember
- Primitives: quicksort family, no comparator. Objects: TimSort, stable.
- Boxing costs memory and speed.
- `parallelSort` uses the common pool.

### Common wrong answers
- "Quicksort is O(n²), so Arrays.sort(int[]) is dangerous." This was a real risk in older versions. Since Java 14, heapsort limits the worst case.
- "Arrays.sort(ints, Collections.reverseOrder()) sorts descending." It does not compile for `int[]`.

### Follow-ups
- **What is a dual-pivot quicksort?** It splits the array with two chosen elements into three parts: smaller, between and larger, and then sorts each part.
- **How are double arrays sorted?** Like with `Double.compare`: `-0.0` before `0.0`, and `NaN` at the end.

## How do you sort names correctly for users in different countries?
id: collator-text-order
level: advanced
type: concept

### Short answer
With a `Collator` for the user's locale. The natural order of `String` compares character codes: all uppercase letters come before lowercase ones, and letters such as "Ä" come after "z". A `Collator` is a `Comparator` that knows the rules of a language. For large lists, I use `CollationKey`, or let the database sort with the right collation.

### Explanation
There is no single correct alphabetical order. In German, "Ä" is sorted like "A". In Swedish, it is a separate letter after "Z". So the order depends on the reader, not on the data.

A `Collator` works with levels called *strength*:

- `PRIMARY`: only base letters count. "Äpfel" and "apfel" are the same in German.
- `SECONDARY`: accents count too.
- `TERTIARY`: upper and lower case count as well. This is the default.

Because different strings can compare as 0, do not use a weak collator as the comparator of a `TreeSet`. It would drop elements.

Practical advice:

- **Speed.** Comparing with a collator is much more work than `compareTo`. `collator.getCollationKey(name)` prepares a key once for each string, and keys compare quickly.
- **Threads.** `Collator.compare` is synchronized in the standard implementation, `RuleBasedCollator`. Give each thread its own instance with `clone()` if many threads sort.
- **Paging.** If the database selects the page, it must also sort. Two systems with different rules lead to missing or repeated rows.
- `String.CASE_INSENSITIVE_ORDER` ignores the case, but it knows nothing about a language.

### Example
```java run
import java.text.Collator;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> words = List.of("Zebra", "apple", "\u00C4pfel", "zoo", "Apfel");
        System.out.println(print(words.stream().sorted().toList()));
        Collator german = Collator.getInstance(Locale.GERMAN);
        System.out.println(print(words.stream().sorted(german).toList()));
        Collator swedish = Collator.getInstance(Locale.forLanguageTag("sv"));
        System.out.println(print(words.stream().sorted(swedish).toList()));
        german.setStrength(Collator.PRIMARY);
        System.out.println(german.compare("\u00C4pfel", "apfel"));
    }
    static String print(List<String> words) { return String.join(" ", words); }
}
```
```text
Apfel Zebra apple zoo Äpfel
Apfel Äpfel apple Zebra zoo
Apfel apple Zebra zoo Äpfel
0
```

### Remember
- `String.compareTo` is an order for machines, not for people.
- `Collator` depends on the locale and has a strength.
- Prepare `CollationKey` objects for long lists.

### Common wrong answers
- "Convert everything to lowercase before sorting." Accents and special letters are still in the wrong place.
- "Remove the accents with a normalizer." This is wrong for languages where such letters have a place of their own.

### Follow-ups
- **What else can go wrong with text comparison?** "é" can be stored as one character or as two. They look the same but are not equal. Bring text to one form with `java.text.Normalizer`.
- **Should technical keys use a Collator?** No. Ids and file names need the same order everywhere, so use the natural order.

## Can a subclass change the order of a Comparable class?
id: comparable-inheritance
level: advanced
type: concept

### Short answer
Not without breaking the contract. If `Manager` overrides `compareTo` from `Employee`, then `employee.compareTo(manager)` and `manager.compareTo(employee)` use different rules, and their signs may not be opposite. The order must be defined once, in the class that introduces it. I make `compareTo` final there, or use a comparator.

### Explanation
This is the same problem as with `equals` and inheritance. A subclass that adds a field and wants to include it in the comparison cannot do this correctly for mixed pairs.

A subclass also cannot implement `Comparable<Manager>` if the parent already implements `Comparable<Employee>`. The compiler refuses it, because a class cannot implement the same generic interface with two different type arguments. After type erasure, both would need the same method.

Solutions:

- Use composition: a `Manager` **has** an `Employee` record and gives access to it.
- Leave `Comparable` out and offer named comparators.
- In a sealed hierarchy, write one comparator at the top that knows all subtypes.

The topic also explains a strange signature: `static <T extends Comparable<? super T>> void sort(List<T> list)`. The part `? super T` allows T to inherit its order. `LocalDate` is an example: it implements `Comparable<ChronoLocalDate>` through an interface. With the simpler bound `T extends Comparable<T>`, a `List<LocalDate>` could not be sorted.

### Example
```java error
class Employee implements Comparable<Employee> {
    int id;
    public int compareTo(Employee o) { return Integer.compare(id, o.id); }
}
class Manager extends Employee implements Comparable<Manager> {
    public int compareTo(Manager o) { return 0; }
}
```

The wildcard makes this method usable for inherited orders:

```java
static <T extends Comparable<? super T>> T largest(List<T> list) {
    T best = list.getFirst();
    for (T t : list) if (t.compareTo(best) > 0) best = t;
    return best;
}
static LocalDate lastDay(List<LocalDate> days) { return largest(days); }
```

### Remember
- One order for the whole hierarchy.
- A class cannot implement `Comparable` twice.
- `Comparable<? super T>` accepts an inherited order.

### Common wrong answers
- "The subclass version is always used, so everything is consistent." Which version is used depends on the object on the left side.
- "Return 0 if the classes are different." This makes unrelated elements equal and breaks transitivity.

### Follow-ups
- **Why is compareTo final in Enum?** So that no enum can break the rule that the declaration order is the natural order.
- **Which bound does Collections.max use?** `T extends Object & Comparable<? super T>`. The additional `Object` keeps the erased return type compatible with old code.

## What does this program print? Sorting strings with letters and digits
id: output-string-order
level: basic
type: output

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> codes = Arrays.asList("b", "B", "a10", "a9");
        Collections.sort(codes);
        System.out.println(codes);
        codes.sort(String.CASE_INSENSITIVE_ORDER);
        System.out.println(codes);
        System.out.println("apple".compareTo("ape") + " " + "a".compareTo("abc"));
    }
}
```

### Short answer
It prints `[B, a10, a9, b]`, then `[a10, a9, B, b]`, then `11 -2`. Uppercase letters come before lowercase ones, and `a10` comes before `a9`, because `1` is smaller than `9`. The numbers at the end are the difference of two characters and the difference of two lengths.

### Explanation
`String.compareTo` looks for the first position where the characters differ and returns their difference. For `"apple"` and `"ape"`, position 2 holds `p` and `e`: 112 - 101 = 11. If one string is the beginning of the other, the result is the difference of the lengths: 1 - 3 = -2.

In the second sort, `"B"` and `"b"` compare as 0. The sort is stable, so they keep the order they had before. After the first sort, that was `B` before `b`.

Digits are characters too. The comparison does not know that `10` is a number. To sort `a9` before `a10`, split the text into parts and compare the numbers as numbers, or store them with leading zeros, such as `a09`.

### Example
```java run
import java.util.*;

public class Main {
    public static void main(String[] args) {
        List<String> codes = Arrays.asList("b", "B", "a10", "a9");
        Collections.sort(codes);
        System.out.println(codes);
        codes.sort(String.CASE_INSENSITIVE_ORDER);
        System.out.println(codes);
        System.out.println("apple".compareTo("ape") + " " + "a".compareTo("abc"));
    }
}
```
```text
[B, a10, a9, b]
[a10, a9, B, b]
11 -2
```

### Remember
- Digits come before uppercase, uppercase before lowercase.
- `compareTo` returns differences, not only -1, 0 and 1.
- Case-insensitive ties keep the previous order.

### Common wrong answers
- "a9 comes before a10, because 9 is smaller than 10." The comparison goes character by character.
- "The second line contains b before B, as in the original list." The list was already changed by the first sort.

### Follow-ups
- **What happens with a TreeSet and CASE_INSENSITIVE_ORDER?** It keeps only one of `b` and `B`, the one that was added first.
- **Is Arrays.asList needed here?** `List.of` would throw an `UnsupportedOperationException` when it is sorted. `Arrays.asList` allows replacing elements.

## What does this program print? reversed() at the end of a comparator chain
id: output-reversed-chain
level: intermediate
type: output

```java
import java.util.*;

public class Main {
    record Sale(String city, int amount) {
        @Override public String toString() { return city + amount; }
    }
    public static void main(String[] args) {
        List<Sale> sales = new ArrayList<>(List.of(
                new Sale("A", 1), new Sale("B", 1), new Sale("A", 2), new Sale("B", 2)));
        sales.sort(Comparator.comparing(Sale::city).thenComparingInt(Sale::amount).reversed());
        System.out.println(sales);
        sales.sort(Comparator.comparing(Sale::city)
                .thenComparing(Comparator.comparingInt(Sale::amount).reversed()));
        System.out.println(sales);
        sales.sort(Comparator.comparing(Sale::city).reversed().thenComparingInt(Sale::amount));
        System.out.println(sales);
    }
}
```

### Short answer
It prints `[B2, B1, A2, A1]`, then `[A2, A1, B2, B1]`, then `[B1, B2, A1, A2]`. `reversed()` turns around everything that was built before it. To reverse only one part, call it inside `thenComparing`, or directly after the first part.

### Explanation
Each method returns a new comparator that contains the previous one. `x.thenComparing(y).reversed()` therefore means "the opposite of (x, then y)".

1. In the first sort, both city and amount are descending.
2. In the second, `reversed()` belongs to the inner comparator, so only the amount is descending.
3. In the third, `reversed()` stands directly after the city, so only the city is descending. The amount is added afterwards.

SQL reads differently: in `ORDER BY city, amount DESC`, the word `DESC` belongs only to `amount`. People who translate SQL to Java often make this mistake.

The clearest style puts the direction on the key: `.thenComparing(Sale::amount, Comparator.reverseOrder())`.

### Example
```java run
import java.util.*;

public class Main {
    record Sale(String city, int amount) {
        @Override public String toString() { return city + amount; }
    }
    public static void main(String[] args) {
        List<Sale> sales = new ArrayList<>(List.of(
                new Sale("A", 1), new Sale("B", 1), new Sale("A", 2), new Sale("B", 2)));
        sales.sort(Comparator.comparing(Sale::city).thenComparingInt(Sale::amount).reversed());
        System.out.println(sales);
        sales.sort(Comparator.comparing(Sale::city)
                .thenComparing(Comparator.comparingInt(Sale::amount).reversed()));
        System.out.println(sales);
        sales.sort(Comparator.comparing(Sale::city).reversed().thenComparingInt(Sale::amount));
        System.out.println(sales);
    }
}
```
```text
[B2, B1, A2, A1]
[A2, A1, B2, B1]
[B1, B2, A1, A2]
```

### Remember
- `reversed()` affects the complete comparator before it.
- `DESC` in SQL affects only one column.
- Use the key comparator for a single direction.

### Common wrong answers
- "The first sort is by city ascending and amount descending." This is the SQL way of reading.
- "reversed() reverses the list." It creates a new comparator and does not touch any data.

### Follow-ups
- **What does c.reversed().reversed() give?** An order equal to the original `c`.
- **Does the order of the input matter here?** No. City and amount together are unique, so there are no ties.

## What does this program print? A TreeSet with a comparator by length
id: output-treeset-length
level: intermediate
type: output

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<String> names = new TreeSet<>(Comparator.comparingInt(String::length));
        System.out.println(names.add("Mia") + " " + names.add("Tom") + " " + names.add("Anna"));
        System.out.println(names + " " + names.contains("Eva"));
        names.remove("Bob");
        System.out.println(names);
    }
}
```

### Short answer
It prints `true false true`, then `[Mia, Anna] true`, then `[Anna]`. For this set, all names with three letters are the same element. "Tom" is not added, "Eva" seems to be contained, and removing "Bob" removes "Mia".

### Explanation
`TreeSet` uses only the comparator, for adding, searching and removing. `equals` is never called. A comparison of 0 means "this is the element".

`add` returns `false` for "Tom", but hardly anybody checks this value. In real code such a bug appears as "some records are missing". The amount of missing data depends on the number of ties, so a test with different values passes.

The repair is a complete comparator: `Comparator.comparingInt(String::length).thenComparing(Comparator.naturalOrder())`. If you only want sorted output, use a list and sort it. Then nothing can get lost.

`TreeMap` behaves in the same way: `put` with an "equal" key replaces the value and keeps the **old key**.

### Example
```java run
import java.util.*;

public class Main {
    public static void main(String[] args) {
        Set<String> names = new TreeSet<>(Comparator.comparingInt(String::length));
        System.out.println(names.add("Mia") + " " + names.add("Tom") + " " + names.add("Anna"));
        System.out.println(names + " " + names.contains("Eva"));
        names.remove("Bob");
        System.out.println(names);
    }
}
```
```text
true false true
[Mia, Anna] true
[Anna]
```

### Remember
- For a `TreeSet`, the comparator defines identity.
- Check the return value of `add` when you search for lost elements.
- Add a last criterion that makes elements unique.

### Common wrong answers
- "contains returns false, because Eva was never added." The set searches with the comparator, and Eva has three letters.
- "Tom replaces Mia." The existing element stays, and the new one is refused.

### Follow-ups
- **What would a PriorityQueue with this comparator do?** It would keep all names, because it allows ties.
- **Does Stream.sorted() lose elements with such a comparator?** No. Sorting only arranges the elements.

## What does this program print? Sorting doubles with NaN and negative zero
id: output-double-order
level: advanced
type: output

```java
import java.util.*;

public class Main {
    public static void main(String[] args) {
        double[] values = {Double.NaN, 0.0, -1.0, -0.0, Double.POSITIVE_INFINITY};
        Arrays.sort(values);
        System.out.println(Arrays.toString(values));
        System.out.println((0.0 == -0.0) + " " + Double.compare(0.0, -0.0));
        System.out.println((Double.NaN == Double.NaN) + " " + Double.compare(Double.NaN, Double.NaN));
        System.out.println(Double.NaN > 1.0);
    }
}
```

### Short answer
It prints `[-1.0, -0.0, 0.0, Infinity, NaN]`, then `true 1`, then `false 0`, then `false`. Sorting uses the order of `Double.compare`, where negative zero is smaller than zero and `NaN` is the largest value. The operators `==`, `<` and `>` follow other rules.

### Explanation
The operators follow the standard for floating-point numbers, IEEE 754. There, every comparison with `NaN` is `false`, even `NaN == NaN`, and both zeros are equal.

These rules are useless for sorting. If `NaN` is neither smaller, larger nor equal to anything, no transitive order exists. `Double.compare` therefore defines a complete order: `NaN` is equal to itself and larger than everything else, and `-0.0` comes before `0.0`. This is also consistent with `Double.equals`.

The practical danger is a handwritten comparator such as `(a, b) -> a < b ? -1 : a > b ? 1 : 0`. It treats `NaN` as equal to every number. One division `0.0 / 0.0` in the data, for example a conversion rate without visits, can then destroy the order of the whole list or cause the "general contract" exception.

Filter out `NaN` before sorting, or decide where it belongs.

### Example
```java run
import java.util.*;

public class Main {
    public static void main(String[] args) {
        double[] values = {Double.NaN, 0.0, -1.0, -0.0, Double.POSITIVE_INFINITY};
        Arrays.sort(values);
        System.out.println(Arrays.toString(values));
        System.out.println((0.0 == -0.0) + " " + Double.compare(0.0, -0.0));
        System.out.println((Double.NaN == Double.NaN) + " " + Double.compare(Double.NaN, Double.NaN));
        System.out.println(Double.NaN > 1.0);
    }
}
```
```text
[-1.0, -0.0, 0.0, Infinity, NaN]
true 1
false 0
false
```

### Remember
- `Double.compare` is a complete order, the operators are not.
- `NaN` is sorted to the end.
- Use `comparingDouble` or `Double.compare`.

### Common wrong answers
- "NaN causes an exception." Calculations and sorting accept it silently.
- "-0.0 and 0.0 keep their order, because they are equal." The sort treats them as different values.

### Follow-ups
- **What does Math.max(1.0, Double.NaN) return?** `NaN`. One `NaN` also makes every sum and average `NaN`.
- **What does a descending sort with reverseOrder do?** It puts `NaN` first, which looks strange in a "top 10" list.

## Sorting a live ranking fails now and then. What is wrong?
id: scenario-changing-sort-key
level: advanced
type: scenario

A game server shows a ranking every second. Other threads update the scores at the same time. A few times a day the log shows "Comparison method violates its general contract!". The comparator is correct:

```java
class Player {
    final AtomicLong score = new AtomicLong();
}
class Ranking {
    static final Comparator<Player> BY_SCORE =
            Comparator.comparingLong((Player p) -> p.score.get()).reversed();
}
```

### Short answer
The comparator reads values that change during the sort. The first comparison says A before B, and a moment later B is before A. Together these answers contradict each other. The solution is a snapshot: copy player and score into immutable records first, and then sort the copies.

### Explanation
The sort relies on the fact that an answer stays valid. `AtomicLong` makes a single read safe, but it does not make a thousand reads belong to the same moment.

Even when no exception appears, the ranking can be wrong. The exception is the lucky case, because it makes the problem visible.

The snapshot has costs: n small objects each second. For a few thousand players this is nothing. It has a second advantage: the displayed scores fit the displayed order. If the page read the scores again after sorting, users could see 90 above 95.

The snapshot is still not taken at a single moment, because the scores are read one after another. For a ranking this is acceptable. For a bank balance it would not be, and a lock or a database transaction would be needed.

The same mistake has other forms: a comparator that uses `Instant.now()`, one that uses random numbers to shuffle a list, or one that reads lazily loaded entity fields. For shuffling, use `Collections.shuffle`.

If the ranking is large and changes rarely, it can be kept sorted permanently: on each update, remove the player from a `ConcurrentSkipListSet`, and add a new immutable entry.

### Example
```java run
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class Main {
    static final class Player {
        final String name;
        final AtomicLong score;
        Player(String name, long score) { this.name = name; this.score = new AtomicLong(score); }
    }
    record Row(String name, long score) {}

    static List<Row> ranking(Collection<Player> players) {
        return players.stream()
                .map(p -> new Row(p.name, p.score.get()))      // read each score exactly once
                .sorted(Comparator.comparingLong(Row::score).reversed().thenComparing(Row::name))
                .toList();
    }
    public static void main(String[] args) {
        List<Player> players = List.of(new Player("Mia", 90), new Player("Tom", 95), new Player("Ali", 90));
        List<Row> rows = ranking(players);
        players.getFirst().score.set(500);
        for (Row r : rows) System.out.println(r.name() + " " + r.score());
    }
}
```
```text
Tom 95
Ali 90
Mia 90
```

### Remember
- The sort key must not change during the sort.
- Thread-safe fields do not make a sort safe.
- Snapshot first, then sort.

### Common wrong answers
- "Make the list a CopyOnWriteArrayList." The list does not change. The scores inside the players do.
- "Catch the exception and try again." The frequent case, a wrong order without an exception, stays.

### Follow-ups
- **Why does the error appear only a few times a day?** The change must happen in a critical moment of a merge, and the contradiction must lead to an impossible state.
- **Would a synchronized score method help?** No. The lock protects one read, not the whole sort.

## Sorting 20,000 rows takes several seconds. How do you find and fix the cause?
id: scenario-slow-comparator
level: intermediate
type: scenario

An export sorts invoices with `invoices.sort(Comparator.comparing(i -> parseDate(i.dateText())))`. With 200 invoices nobody noticed anything. With 20,000 the sort takes several seconds.

### Short answer
The sort algorithm is not the problem. The key function is called twice for each comparison, and there are several hundred thousand comparisons. So the date of each invoice is parsed again and again. I would calculate each key once, best when the data is loaded, and sort by the finished value.

### Explanation
First, confirm it. A profiler or a few thread dumps show the time in `parseDate`, not in `TimSort`.

Then calculate: sorting n elements in random order needs roughly n × log₂ n comparisons. For 20,000 elements, that is a bit less than 20,000 × 14.3 = 286,000. Each comparison calls the key function for both sides, so there are more than 500,000 calls instead of 20,000.

Solutions, best first:

1. **Correct type.** The invoice should contain a `LocalDate`, parsed once when the data is read. This also finds invalid dates early.
2. **Calculate the key first.** Create a small record of key and invoice, sort these records, and take the invoices out. The pattern is known as "decorate, sort, undecorate".
3. **Let the database sort,** if the data comes from there, with a suitable index.

A cache inside the comparator, such as a `HashMap` from invoice to date, also works, but it hides the problem and needs memory and correct `hashCode` methods.

The case is worse if the key function loads something: with lazily loaded entities, each access can start a database query.

### Example
```java run
import java.util.*;

public class Main {
    static int calls;
    record Keyed(int key, String text) {}

    static int expensiveKey(String text) {
        calls++;
        return Integer.parseInt(text.substring(4));
    }
    public static void main(String[] args) {
        List<String> invoices = new ArrayList<>();
        for (int i = 0; i < 1_000; i++) invoices.add("INV-" + i);
        Collections.shuffle(invoices, new Random(1));

        List<String> direct = new ArrayList<>(invoices);
        direct.sort(Comparator.comparingInt(Main::expensiveKey));
        System.out.println("in the comparator: more than 16000 calls " + (calls > 16_000));

        calls = 0;
        List<String> keyed = invoices.stream()
                .map(t -> new Keyed(expensiveKey(t), t))
                .sorted(Comparator.comparingInt(Keyed::key))
                .map(Keyed::text).toList();
        System.out.println("calculated first: " + calls + " calls, same result " + keyed.equals(direct));
    }
}
```
```text
in the comparator: more than 16000 calls true
calculated first: 1000 calls, same result true
```

### Remember
- `comparing` calls the key function for each comparison.
- Keep key functions as cheap as reading a field.
- Convert text to the right type when loading.

### Common wrong answers
- "Comparator.comparing remembers the keys." It does not store anything.
- "Use parallelSort." It spreads the same useless work over more processors.

### Follow-ups
- **How many comparisons are needed if the list is already sorted?** Only n - 1, which is why the problem may not appear with test data that is sorted.
- **What if you need only the first 10 invoices?** Use a heap with ten elements, or `ORDER BY` with a limit in the database.

## Merge all overlapping time intervals
id: coding-merge-intervals
level: intermediate
type: coding

A room has a list of bookings, each with a start and an end minute. Join all bookings that overlap or touch, and return the result sorted by start.

- Input: `[1-3], [8-10], [2-6]`. Output: `[1-6], [8-10]`
- Input: `[1-4], [4-5]`. Output: `[1-5]`, because they touch
- Input: `[1-10], [2-3]`. Output: `[1-10]`

The input has no particular order and must not be changed.

### Short answer
I sort the bookings by start. Then I go through them and keep the current interval. If the next one starts before or at the end of the current one, I extend the end to the larger of both ends. Otherwise the current interval is finished and a new one begins. The sort dominates the cost: O(n log n).

### Explanation
Sorting is the key idea. Without it, each interval could overlap with any other, and you would have to compare all pairs. After sorting by start, an interval can only overlap with the group directly before it. One pass is enough.

The most frequent mistake is to set the end to the end of the next interval. For `1-10` and `2-3`, this would shorten the result to `1-3`. Take the **maximum** of both ends.

Ask about the border case: do `1-4` and `4-5` belong together? In this task they do, so the check is `<=`. For bookings with an exclusive end, touching intervals may be kept apart. An interviewer likes to hear this question.

The second sort criterion does not matter here, because the maximum handles all intervals with the same start.

### Solution
```java run
import java.util.*;

public class Main {
    record Interval(int start, int end) {
        Interval {
            if (start > end) throw new IllegalArgumentException("start after end");
        }
        @Override public String toString() { return start + "-" + end; }
    }

    static List<Interval> merge(List<Interval> bookings) {
        List<Interval> sorted = new ArrayList<>(bookings);
        sorted.sort(Comparator.comparingInt(Interval::start));
        List<Interval> result = new ArrayList<>();
        for (Interval next : sorted) {
            if (!result.isEmpty() && next.start() <= result.getLast().end()) {
                Interval current = result.removeLast();
                result.add(new Interval(current.start(), Math.max(current.end(), next.end())));
            } else {
                result.add(next);
            }
        }
        return result;
    }

    public static void main(String[] args) {
        System.out.println(merge(List.of(new Interval(1, 3), new Interval(8, 10), new Interval(2, 6))));
        System.out.println(merge(List.of(new Interval(1, 4), new Interval(4, 5))));
        System.out.println(merge(List.of(new Interval(1, 10), new Interval(2, 3))));
        System.out.println(merge(List.of()));
    }
}
```
```text
[1-6, 8-10]
[1-5]
[1-10]
[]
```

Time O(n log n), memory O(n) for the sorted copy and the result.

### Remember
- Sort by start, then one pass.
- New end = maximum of both ends.
- Ask whether touching intervals count as overlapping.

### Common wrong answers
- "Sort by the end." The current group could then be extended to the front by a later interval, and one pass is not enough.
- "Compare only neighbors in the input." Without sorting, overlapping intervals can be far apart.

### Follow-ups
- **How many rooms are needed at the same time?** Sort the starts and use a min-heap of end times. The largest size of the heap is the answer.
- **How do you insert one booking into a list that is already merged?** One pass in O(n): copy those before it, merge those that overlap, and copy the rest.

## Write a comparator for version numbers such as 1.9 and 1.10
id: coding-version-comparator
level: intermediate
type: coding

Write a `Comparator<String>` that orders version numbers. The parts are separated by dots, contain only digits, and are compared as numbers. Missing parts count as 0.

- `1.9` comes before `1.10`
- `1.0` and `1` are the same
- `2.0.1` comes after `2`
- `1.01` and `1.1` are the same

Parts can be longer than 9 digits.

### Short answer
I split both strings at the dots and compare part by part up to the length of the longer one, with "0" for missing parts. The first difference decides. Because parts can be long, I compare them as `BigInteger`, or as strings without leading zeros. With the natural order of `String`, "1.10" would come before "1.9".

### Explanation
Points where mistakes happen:

- **`split(".")`** treats the dot as a regular expression for "any character" and returns an empty array. Use `split("\\.")`.
- **Different lengths.** Comparing only the common parts makes `2` and `2.0.1` equal.
- **Large parts.** `Integer.parseInt` fails for values above 2,147,483,647, for example for a timestamp as a build number.
- **Trailing dots.** `split` drops empty strings at the end. Decide whether `1.` is valid, and check the input.

The comparator is not consistent with `equals`: `1.0` and `1` compare as 0, but they are different strings. That is fine for sorting. In a `TreeMap`, both would be the same key.

In a real program I would create a record `Version` that parses the text once and implements `Comparable<Version>`. It would also define `equals` and `hashCode` to match. The JDK has `java.lang.module.ModuleDescriptor.Version` and `Runtime.Version`, each with its own rules. For Maven or semantic versions, use a library that knows the rules for texts such as "beta".

### Solution
```java run
import java.math.BigInteger;
import java.util.*;

public class Main {
    static final Comparator<String> BY_VERSION = (a, b) -> {
        String[] left = a.split("\\."), right = b.split("\\.");
        for (int i = 0; i < Math.max(left.length, right.length); i++) {
            BigInteger x = i < left.length ? new BigInteger(left[i]) : BigInteger.ZERO;
            BigInteger y = i < right.length ? new BigInteger(right[i]) : BigInteger.ZERO;
            int result = x.compareTo(y);
            if (result != 0) return result;
        }
        return 0;
    };

    public static void main(String[] args) {
        List<String> versions = Arrays.asList("1.10", "2.0.1", "1.9", "2", "1.9.20261231120000");
        versions.sort(null);
        System.out.println(versions);
        versions.sort(BY_VERSION);
        System.out.println(versions);
        System.out.println(BY_VERSION.compare("1.0", "1") + " " + BY_VERSION.compare("1.01", "1.1"));
    }
}
```
```text
[1.10, 1.9, 1.9.20261231120000, 2, 2.0.1]
[1.9, 1.9.20261231120000, 1.10, 2, 2.0.1]
0 0
```

For strings with up to m characters, one comparison takes O(m) time and memory for parts of normal length.

### Remember
- Escape the dot in `split`.
- Fill missing parts with 0.
- Think about the size of the numbers.

### Common wrong answers
- "Remove the dots and compare the numbers." Then 1.10 becomes 110 and 1.9 becomes 19, and 2.0 becomes 20, which is smaller than 110.
- "Convert to double." 1.10 becomes 1.1, and versions with three parts are not numbers.

### Follow-ups
- **How do you save time when sorting many versions?** Parse each string once into a `Version` record, and sort the records.
- **Where does 1.0-beta belong?** In semantic versioning before 1.0. It needs an additional rule for the part after the hyphen.

## Arrange numbers so that they form the largest possible number
id: coding-largest-number
level: advanced
type: coding

Given a list of non-negative integers, write them one after another in an order that gives the largest possible number. Return a string.

- Input: `[10, 2]`. Output: `"210"`
- Input: `[3, 30, 34, 5, 9]`. Output: `"9534330"`
- Input: `[0, 0]`. Output: `"0"`

Explain why your order is a valid one for sorting.

### Short answer
I compare two numbers by trying both orders: a comes first if the text `a + b` is larger than `b + a`. I sort with this comparator and join the parts. Both combined texts have the same length, so comparing them as strings is the same as comparing them as numbers. The special case is a list of zeros, which must give "0".

### Explanation
Two obvious ideas are wrong. Descending numeric order gives 10 before 2. Descending text order gives "30" before "3", but 330 is larger than 303.

The comparison "which order of these two is better" seems to look only at pairs. For sorting, it must be **transitive**, and a good candidate shows why. Take a as a number with p digits and b with q digits. Then `ab > ba` means `a × 10^q + b > b × 10^p + a`. Rearranged: `a / (10^p - 1) > b / (10^q - 1)`. So each number has a fixed value of its own, and the comparator simply compares these values. An order by fixed values is always transitive.

This also shows why the result is the best one. If two neighbors were in the wrong order, exchanging them would make the total larger. In the sorted order, no such exchange exists.

Different elements can compare as 0, for example 3 and 33. Their order does not matter, because `333` is the result in both cases.

Building strings in each comparison is slow for long lists, but it is clear. Convert the numbers to strings once before sorting.

### Solution
```java run
import java.util.*;
import java.util.stream.Collectors;

public class Main {
    static String largest(List<Integer> numbers) {
        String joined = numbers.stream()
                .map(String::valueOf)
                .sorted((a, b) -> (b + a).compareTo(a + b))
                .collect(Collectors.joining());
        return joined.startsWith("0") ? "0" : joined;
    }

    public static void main(String[] args) {
        System.out.println(largest(List.of(10, 2)));
        System.out.println(largest(List.of(3, 30, 34, 5, 9)));
        System.out.println(largest(List.of(0, 0)));
        System.out.println(largest(List.of(33, 3, 0)));
    }
}
```
```text
210
9534330
0
3330
```

With n numbers of at most d digits, the time is O(n log n × d) and the memory O(n × d). For an empty list, the method returns an empty string.

### Remember
- Compare `a + b` with `b + a`.
- Equal lengths allow the comparison as strings.
- For an unusual comparator, be ready to explain transitivity.

### Common wrong answers
- "Compare the first digits." This does not decide between 3, 30 and 34.
- "Convert a + b to int." Two large numbers together do not fit into an `int`.

### Follow-ups
- **Why is checking the first character enough for zeros?** The numbers are sorted from the best to the worst. If "0" is first, all others are 0 too.
- **How do you form the smallest number?** Turn the comparator around, and then put the smallest number that is not 0 in front if a leading zero is not allowed.
