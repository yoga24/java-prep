---
title: Arrays and string programming
day: 1
minutes: 55
summary: Explain how arrays behave in memory, use the Arrays class safely, and solve typical array and text problems with the right pattern.
---
## In simple words

An **array** is a row of numbered boxes. All boxes have the same type, the numbers start at 0, and the length never changes after creation.

Think of a street with houses of equal width. If you know where the street starts, you can calculate where house 57 stands. You do not need to walk past the other 56 houses. This is why reading `prices[57]` takes the same time as reading `prices[0]`.

The price of this speed is that nothing can be squeezed in. To insert a house in the middle, all later houses must move.

A text is very similar: a row of characters. `text.charAt(i)` reads one box. This is why interviewers mix array and text questions, and why the same few patterns solve most of them:

1. **Two pointers**: two positions move towards each other or in the same direction.
2. **Sliding window**: a range moves over the data, growing on the right and shrinking on the left.
3. **Prefix sums**: totals are prepared once, so each later question is a subtraction.
4. **Binary search**: each step halves the range that can hold the answer.

## In detail

### Creating arrays

An array is an object. The variable holds a reference to it. New boxes always have a default value: `0`, `0.0`, `false`, `'\0'` or `null`.

```java
int[] stock = new int[3];                 // [0, 0, 0]
String[] names = {"Mia", "Tom"};          // length 2
int[][] seats = new int[4][10];           // 4 rows with 10 places each
int[][] steps = {{1}, {1, 2}, {1, 2, 3}}; // rows may have different lengths
int last = steps[2][steps[2].length - 1]; // 3
```

`length` is a field of an array, while `length()` is a method of `String`. An index below 0 or from `length` upwards throws an `ArrayIndexOutOfBoundsException`.

### The Arrays class

| Method | What it does | Watch out |
|---|---|---|
| `Arrays.toString`, `deepToString` | Readable text | Printing the array itself shows only type and hash code |
| `Arrays.equals`, `deepEquals` | Compares content | `a.equals(b)` compares identity |
| `Arrays.sort` | Sorts in place | Changes the original array |
| `Arrays.binarySearch` | Finds an index in a sorted array | The result is meaningless if the array is not sorted |
| `Arrays.fill` | Sets every box | With an object, all boxes share the same object |
| `Arrays.copyOf`, `copyOfRange` | New array, longer or shorter | Copies references, not objects |
| `Arrays.asList` | A list view of the array | Fixed size, and changes go through to the array |
| `Arrays.mismatch`, `compare` | First difference, dictionary order | Since Java 9 |

### Cost of common operations

| Operation | Time |
|---|---|
| Read or write by index | O(1) |
| Search in an unsorted array | O(n) |
| Search in a sorted array | O(log n) |
| Insert or delete in the middle | O(n), because later elements move |
| Sort | O(n log n) |
| Copy | O(n), but very fast for each element |

### Covariance

`String[]` is a subtype of `Object[]`. This is called covariance. It is convenient, but it moves a type check from the compiler to run time:

```java
Object[] values = new String[2];
values[0] = "ok";
// values[1] = 42;   would compile and throw ArrayStoreException
```

Generics are stricter: a `List<String>` is not a `List<Object>`, so the same error is found by the compiler.

## Internal working

### Memory layout

An array object has a header with its type, then its length, then the elements side by side. The address of an element is a simple calculation: start + index × element size. The JVM checks the index first. The JIT compiler can remove this check in many loops when it can prove that the index is valid.

```diagram cells An int array with four elements
part | header | length | [0] | [1] | [2] | [3]
content | type, lock and GC bits | 4 | 10 | 20 | *30* | 40
```

An `int[]` holds the numbers themselves. An `Integer[]` or `String[]` holds only references, and the objects live elsewhere on the heap. Reading an `Integer[]` therefore needs one more memory access for each element.

Processors load memory in blocks, called cache lines, that are often 64 bytes long. When a loop reads an `int[]` from start to end, most values are already in the cache. This often matters more than the number of instructions.

### Two dimensions

Java has no true two-dimensional arrays. An `int[][]` is an array of references to `int[]` rows.

```diagram tree int[][] seats = new int[3][4]
seats (3 references)
  seats[0]: int[4]
  seats[1]: int[4]
  seats[2]: int[4]
```

Two rules follow from this. Copying `seats` with `clone()` copies three references, so both arrays share the rows. And going through the data row by row is faster for large arrays than column by column, because each row is one block in memory.

### Sorting

`Arrays.sort` contains two families of algorithms:

- For **primitives** such as `int[]`, a quicksort with two pivots. It uses insertion sort for small parts. Since Java 14 it changes to heap sort when the recursion gets too deep, so the worst case is O(n log n).
- For **objects**, a merge sort variant called TimSort. It is **stable**: equal elements keep their order. It is very fast for data that is already partly sorted.

Stability cannot be seen with `int` values, since two equal numbers cannot be told apart. For customers sorted by city it matters.

### Copying

`System.arraycopy`, `Arrays.copyOf` and `clone()` all copy a whole block of memory and are faster to run and easier to read than a loop of your own. `System.arraycopy` also handles overlapping ranges in the same array correctly, as if it used a temporary copy.

### Text

Since Java 9 a `String` stores its characters in a `byte[]`: one byte for each character if all fit into Latin-1, otherwise two. `charAt(i)` is still O(1). `toCharArray()` creates a new array, so you can change it freely without touching the text.

## Real-world examples

- **Rate limiting.** Allow at most 100 requests in 60 seconds: a sliding window over request times.
- **Dashboards.** Revenue between any two days: prefix sums answer each query with one subtraction.
- **Merging sorted files.** Transactions from two banks, each sorted by time, are merged with two pointers.
- **Finding a price band.** Discount limits such as 0, 100, 500 and 1,000 are kept in a sorted array. Binary search finds the band of an order.
- **Compact images and logs.** Run-length encoding stores "20 white pixels" instead of 20 equal values.

## Code walkthrough

One day's sales are analyzed with three patterns: two pointers, a sliding window and prefix sums.

```java run
import java.util.Arrays;

public class Main {
    /** Two pointers on sorted data: indices of two prices with the given sum. */
    static int[] pairWithSum(int[] sorted, int target) {
        int left = 0, right = sorted.length - 1;
        while (left < right) {
            long sum = (long) sorted[left] + sorted[right];
            if (sum == target) return new int[] {left, right};
            if (sum < target) left++; else right--;
        }
        return new int[0];
    }

    /** Sliding window: the best total of k neighbouring hours. */
    static long bestWindow(int[] sales, int k) {
        long sum = 0;
        for (int i = 0; i < k; i++) sum += sales[i];
        long best = sum;
        for (int i = k; i < sales.length; i++) {
            sum += sales[i] - sales[i - k];
            best = Math.max(best, sum);
        }
        return best;
    }

    /** Prefix sums: prefix[i] is the total of the first i values. */
    static long[] prefix(int[] sales) {
        long[] p = new long[sales.length + 1];
        for (int i = 0; i < sales.length; i++) p[i + 1] = p[i] + sales[i];
        return p;
    }

    public static void main(String[] args) {
        int[] prices = {5, 12, 19, 25, 40};
        System.out.println(Arrays.toString(pairWithSum(prices, 44)));

        int[] sales = {3, 8, 2, 9, 7, 1};
        System.out.println(bestWindow(sales, 3));

        long[] p = prefix(sales);
        System.out.println(Arrays.toString(p));
        System.out.println(p[5] - p[2]);
    }
}
```

```text
[2, 3]
19
[0, 3, 11, 13, 22, 29, 30]
18
```

1. `pairWithSum` starts with the smallest and the largest price. `5 + 40 = 45` is too big. No other partner of 40 can be smaller than 5, so 40 is finished and `right` moves.
2. Each step removes one price for good, so the loop needs at most n steps. A double loop would need O(n²).
3. The sum uses `long`, because two large `int` values could overflow.
4. `bestWindow` calculates the first window once. After that, each move adds one value and removes one. The range `8 + 2 + 9` wins with 19, just before `2 + 9 + 7` with 18.
5. `prefix` has one more element than the data. `p[0] = 0` means "nothing yet" and avoids a special case.
6. Hours 2 to 4 have the total `p[5] - p[2]`, which is `29 - 11 = 18`.

## Advantages and disadvantages

| Advantages of arrays | Disadvantages of arrays |
|---|---|
| Fastest access by index | The length is fixed at creation |
| No boxing: an `int[]` stores plain numbers | No methods for adding, removing or searching |
| Little memory and good use of the processor cache | `equals`, `hashCode` and `toString` work by identity |
| Length and element type are known at run time | Always mutable, so they need defensive copies in an API |
| Useful for algorithms and low-level input and output | Covariance allows errors that appear only at run time |

In business code, a `List` is normally the better choice for parameters and return values. Use an array for primitive numbers in large amounts, for bytes, and inside a class that hides it.

## Comparison

| | `int[]` | `Integer[]` | `ArrayList<Integer>` | `List.of(...)` |
|---|---|---|---|---|
| Size can change | No | No | Yes | No |
| Elements can change | Yes | Yes | Yes | No |
| Stores | Values | References | References | References |
| `null` element | No | Yes | Yes | No |
| `equals` compares | Identity | Identity | Content | Content |
| Sorting | Not stable, not visible | Stable | Stable | Not possible |

Which pattern fits which question?

| The question says | Try | Typical time |
|---|---|---|
| "Sorted array", "find a pair" | Two pointers or binary search | O(n) or O(log n) |
| "Longest" or "shortest" part with a condition | Sliding window | O(n) |
| "Sum between i and j", many times | Prefix sums | O(n) to prepare, O(1) for each query |
| "Largest sum" of a connected part | Kadane | O(n) |
| "Without extra memory" | Swap or reverse in place | O(n) |
| "Seen before?", "how many?" | A map, a set or a counting array | O(n) |

## Common mistakes

- **Comparing arrays with `==` or `equals`.** Both compare identity. Use `Arrays.equals`, or `Arrays.deepEquals` for nested arrays.
- **Off by one.** The last index is `length - 1`. Decide once whether the end of a range is included, and keep to it. The JDK excludes it: `substring(2, 5)` has three characters.
- **Overflow in sums.** `int` totals of large values become negative without a warning. Use `long`.
- **`(low + high) / 2` in a binary search.** For very large indices the sum overflows. Write `low + (high - low) / 2` or `(low + high) >>> 1`.
- **Building text with `+=` in a loop.** Each step copies everything so far, which gives O(n²). Use a `StringBuilder`.
- **Filling with one shared object.** `Arrays.fill(rows, new int[3])` puts the same row into every position. Use `Arrays.setAll(rows, i -> new int[3])`.
- **Forgetting empty input.** Many solutions read element 0 before checking that it exists.

## Best practices

1. Ask about empty input, `null`, duplicates, negative numbers and size before you write code.
2. State the simple solution and its cost first, then improve it.
3. Return an empty array instead of `null`, so callers need no special case.
4. Copy arrays that enter or leave your class with `clone()` or `Arrays.copyOf`.
5. Use library methods in production: `Arrays.sort`, `Arrays.binarySearch`, `System.arraycopy`.
6. Use a counting array such as `new int[26]` only if the range of characters is truly limited.
7. For names and messages from users, think about `codePoints()`. Most emoji take two `char` positions or more.
8. Name positions by meaning, such as `left`, `right` or `windowStart`, not `i`, `j` and `k`.

## Production scenarios

### A nightly export runs for hours

The export builds one large text with `result += line`. Each step copies the complete text so far, so twice the data takes four times as long.

- **First check:** a profiler shows most of the time in array copying and garbage collection.
- **Fix:** write each line directly to a buffered writer. Memory then stays constant. If the text is really needed in memory, use a `StringBuilder`.

### Orders are assigned to the wrong discount band

`Arrays.binarySearch` is called on limits that came from a database in no fixed order. The method does not check the order. It returns some index or a negative number, without an exception. Sort the limits when they are loaded, and test that they are sorted.

### Customer data changes without any call to a setter

A class returns its internal `byte[]` or `String[]` from a getter. A caller sorts or clears it, and the object inside the service changes too. Return a copy, or offer a read-only list built with `List.of(array)`.

## Quick revision

- An array is an object with a fixed length. Address = start + index × size, so access is O(1).
- `int[]` stores values, `Integer[]` stores references.
- `int[][]` is an array of rows. `clone()` copies only the outer level.
- Arrays are covariant: a wrong store fails at run time with `ArrayStoreException`.
- `Arrays.sort`: quicksort with two pivots for primitives, stable TimSort for objects.
- `binarySearch` needs sorted data. Not found gives `-(insertion point) - 1`.
- Two pointers, sliding window and prefix sums turn many O(n²) solutions into O(n).
- Rotate by reversing three times. Kadane: extend the range or start again.
- Use `long` for sums and `StringBuilder` for text in loops.
