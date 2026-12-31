## How is an array stored in memory, and why is access by index so fast?
id: array-memory
level: basic
type: concept

### Short answer
An array is one object on the heap. After a header and the length, its elements lie side by side. The position of an element is start plus index times element size, so reading any index takes the same time. Arrays of primitives hold the values, while arrays of objects hold references.

### Explanation
Three facts belong together:

- **Fixed element size.** Because every element has the same size, the address is a calculation, not a search. That is the reason for O(1).
- **Fixed length.** The memory after the array may belong to another object, so an array cannot grow. `ArrayList` hides this by creating a larger array and copying.
- **Safety.** The JVM checks every index against the length. An invalid index throws an exception and never reads foreign memory, as it could in C. The JIT compiler removes many of these checks in simple loops.

A senior answer adds the effect of the processor cache. Memory is loaded in blocks, so going through an `int[]` from start to end is very fast. In an `Integer[]` the neighbours are only references. Each value may be somewhere else on the heap, which costs an additional memory access.

The length is an `int`, so an array can have at most about 2.1 billion elements. HotSpot allows slightly less than `Integer.MAX_VALUE`.

### Example
```java
int[] amounts = new int[3];           // [0, 0, 0], values inside the array
Integer[] boxed = new Integer[3];     // [null, null, null], only references
amounts[1] = 250;
int length = amounts.length;          // a field, not a method
```

### Remember
- Address = start + index × element size.
- Primitives are stored directly, objects by reference.
- The length never changes.

### Common wrong answers
- "Local arrays live on the stack." The variable does. The array is an object on the heap, although the JIT compiler may avoid the allocation in some cases.
- "An array of 1,000 customers contains the customers." It contains 1,000 references, which start as `null`.

### Follow-ups
- **What does an array inherit from?** Its class extends `Object` and implements `Cloneable` and `Serializable`.
- **Can an array have length 0?** Yes. It is a good return value for "no results" and better than `null`.
- **Why does the index start at 0?** The index is the distance from the start, so the first element has the distance 0.

## Which ways are there to copy an array, and are the copies deep?
id: copy-array
level: basic
type: concept

### Short answer
The usual ways are `clone()`, `Arrays.copyOf`, `Arrays.copyOfRange` and `System.arraycopy`. All of them are shallow. For primitives that is a complete copy. For objects only the references are copied, so both arrays point to the same objects.

### Explanation
Choose by purpose:

- `a.clone()` is the shortest way to copy everything. For arrays it returns the right type, so no cast is needed.
- `Arrays.copyOf(a, n)` also changes the length. Extra positions get the default value.
- `Arrays.copyOfRange(a, from, to)` copies a part. The end is excluded.
- `System.arraycopy(src, i, dst, j, n)` copies into an existing array. It is right for moving elements inside one array, because overlapping ranges are handled.

The speed is similar, since all of them end in a block copy that the JVM optimizes. So readability should decide.

A deep copy needs your own code: copy the outer array, then copy each row or object. If the elements are immutable, such as `String` or `LocalDate`, a shallow copy is enough. This is one more practical benefit of immutable classes.

### Example
```java run
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] stock = {4, 7, 9};
        int[] longer = Arrays.copyOf(stock, 5);
        int[] part = Arrays.copyOfRange(stock, 1, 3);
        System.arraycopy(stock, 0, stock, 1, 2);
        System.out.println(Arrays.toString(longer));
        System.out.println(Arrays.toString(part));
        System.out.println(Arrays.toString(stock));

        StringBuilder[] notes = {new StringBuilder("paid")};
        StringBuilder[] copy = notes.clone();
        copy[0].append("!");
        System.out.println(notes[0]);
    }
}
```
```text
[4, 7, 9, 0, 0]
[7, 9]
[4, 4, 7]
paid!
```

### Remember
- All standard copies are shallow.
- For immutable elements, shallow is enough.
- `copyOf` can also make an array longer or shorter.

### Common wrong answers
- "`int[] b = a` copies the array." It copies the reference. Both names mean the same array.
- "`clone()` makes a deep copy." It copies one level only.

### Follow-ups
- **How do you copy an `int[][]` completely?** `Arrays.stream(a).map(int[]::clone).toArray(int[][]::new)`.
- **How do you make a read-only version?** Arrays cannot be read-only. Use `List.of(array)`, which copies the elements into an unmodifiable list.

## When do you use two pointers, a sliding window or prefix sums?
id: choose-pattern
level: intermediate
type: concept

### Short answer
Two pointers fit sorted data and tasks that compare both ends. A sliding window fits the longest or shortest connected part that meets a condition. Prefix sums fit many sum queries on data that does not change, or parts with an exact sum. All of them replace a double loop with one pass.

### Explanation
The important part is **why** each pattern may skip work.

**Two pointers.** In sorted data, if the sum of the two ends is too big, the largest value cannot be part of any solution, because it is too big even with the smallest remaining value. One comparison removes a complete row of pairs.

**Sliding window.** The right end moves forward. When the condition is broken, the left end moves until it holds again. Neither end moves back, so there are at most 2n steps. This needs a condition that behaves in one direction: making the window smaller must repair it. "Sum at most k" works for non-negative numbers only. With negative numbers, a longer window can have a smaller sum, and the argument breaks.

**Prefix sums.** The sum from i to j is `p[j + 1] - p[i]`. Together with a map of earlier sums, they also solve "how many parts have exactly the sum k", even with negative numbers.

In an interview, say which property of the input allows the pattern. This shows that you did not just memorize it.

### Example
```java
// Shortest part with a sum of at least target; all values are positive.
static int shortest(int[] a, int target) {
    int best = Integer.MAX_VALUE, left = 0;
    long sum = 0;
    for (int right = 0; right < a.length; right++) {
        sum += a[right];
        while (left <= right && sum >= target) {
            best = Math.min(best, right - left + 1);
            sum -= a[left++];
        }
    }
    return best == Integer.MAX_VALUE ? 0 : best;
}
```

### Remember
- Sorted data and pairs: two pointers.
- Best connected part, condition in one direction: sliding window.
- Many sums or an exact sum: prefix sums.

### Common wrong answers
- "The window has a loop inside a loop, so it is O(n²)." The left end moves at most n times in total, not for each step.
- "A sliding window works for every subarray question." With negative numbers and a sum condition it can miss solutions.

### Follow-ups
- **What if the data for two pointers is not sorted?** Sort it in O(n log n), or use a set of seen values for O(n) time and O(n) memory.
- **What if values change between sum queries?** A Fenwick tree or segment tree gives O(log n) for both updates and queries.

## Why is going through a matrix by rows faster than by columns?
id: matrix-order
level: intermediate
type: tricky

### Short answer
A Java matrix is an array of row arrays. Each row is one block of memory. Reading by rows uses values that are already in the processor cache. Reading by columns jumps to another row object at every step, so for large matrices most reads must wait for memory.

### Explanation
Both loops do the same number of steps, O(rows × columns). The difference is the constant factor, and it can be large.

The processor loads whole cache lines, often 64 bytes, which is 16 `int` values. By rows, one load serves about 16 reads, and the processor recognizes the pattern and loads the next line early. By columns, each read touches a different line. When the matrix is larger than the cache, the line is gone before the loop returns to it.

By columns there is also one more step: the reference to the row must be read and its length checked for every element.

The effect disappears for small matrices, since everything fits into the cache. So measure before you change readable code. For heavy numeric work, many libraries use one flat array with the index `row * columns + column`. This removes the row references and keeps everything together.

### Example
```java
static long sumByRows(int[][] sales) {
    long sum = 0;
    for (int[] row : sales) {
        for (int value : row) sum += value;
    }
    return sum;
}

static long sumFlat(int[] sales, int columns, int column) {
    long sum = 0;   // one column of a flat matrix
    for (int i = column; i < sales.length; i += columns) sum += sales[i];
    return sum;
}
```

### Remember
- `int[][]` is an array of references to rows.
- Equal complexity does not mean equal speed.
- The effect grows with the size of the matrix.

### Common wrong answers
- "The compiler reorders the loops for you." You should not rely on that in Java. Write the loop in the right order.
- "Both are O(n²), so there is no difference." The notation ignores constant factors such as cache misses.

### Follow-ups
- **Can rows have different lengths?** Yes. `new int[3][]` creates only the outer array, and each row can be set alone.
- **How do you measure such a difference?** With JMH, a benchmark tool that handles warm-up and prevents the JIT compiler from removing unused results.

## Why can a String[] be assigned to Object[], but not List of String to List of Object?
id: covariance
level: advanced
type: tricky

### Short answer
Arrays are covariant: if `String` is an `Object`, then `String[]` is an `Object[]`. Generics are invariant. Arrays know their element type at run time, so the JVM can stop a wrong store with an `ArrayStoreException`. Generic lists lose that information, so the compiler must forbid the assignment.

### Explanation
Arrays existed before generics. Without covariance, a method such as `sort(Object[] a)` could not accept a `String[]`. The designers allowed it and added a check to stores into arrays of references. So a wrong store compiles and fails later.

Generic types are erased: at run time, `List<String>` and `List<Object>` are the same class. Nobody could check a wrong `add`. The error would appear much later as a `ClassCastException` in unrelated code. Therefore the assignment itself is illegal.

When you need this flexibility with generics, you ask for it: `List<? extends Object>` allows reading, `List<? super String>` allows adding strings.

The same difference explains why `new T[10]` and `new List<String>[10]` do not compile. An array must know its element type at run time, and a generic type cannot supply it.

### Example
```java run
public class Main {
    static void fillWithNumber(Object[] target) {
        target[0] = 42;
    }

    public static void main(String[] args) {
        Object[] mixed = new Object[1];
        fillWithNumber(mixed);
        System.out.println(mixed[0]);

        String[] names = {"Mia"};
        System.out.println(names instanceof Object[]);
        fillWithNumber(names);
    }
}
```
```text
42
true
Exception in thread "main" java.lang.ArrayStoreException: java.lang.Integer
```

The generic version is refused by the compiler:

```java error
List<String> names = new ArrayList<>();
List<Object> objects = names;
objects.add(42);
```

### Remember
- Arrays: covariant, checked at run time.
- Generics: invariant, checked by the compiler.
- Wildcards give controlled flexibility.

### Common wrong answers
- "int[] is also an Object[]." No. An `int[]` is an `Object`, but its elements are not objects.
- "ArrayStoreException is a compiler error." It is an unchecked exception at run time.

### Follow-ups
- **Does the check cost time?** A little on stores of references. The JIT compiler removes it when it knows the exact array type.
- **How do collections create a generic array?** They create an `Object[]` and cast when reading, or use `toArray(String[]::new)` to let the caller provide the type.
- **Why is a generic varargs parameter dangerous?** It creates an array of an erased type. `@SafeVarargs` states that the method does not misuse it.

## What does this program print? An array passed to a method
id: output-pass-array
level: basic
type: output

```java
import java.util.Arrays;

public class Main {
    static void change(int[] values) {
        values[0] = 99;
        values = new int[] {7, 7, 7};
        values[1] = 50;
    }

    public static void main(String[] args) {
        int[] prices = {1, 2, 3};
        change(prices);
        System.out.println(Arrays.toString(prices));
        int[] same = {99, 2, 3};
        System.out.println(prices == same);
        System.out.println(prices.equals(same));
        System.out.println(Arrays.equals(prices, same));
    }
}
```

### Short answer
It prints `[99, 2, 3]`, then `false`, `false` and `true`. The method receives a copy of the reference. It can change the shared array, but a new array assigned to the parameter is not visible outside. Only `Arrays.equals` compares the content.

### Explanation
Java always passes by value. For an array, the value is the reference. After the call starts, `prices` and `values` are two variables that point to one array:

1. `values[0] = 99` changes the shared array.
2. `values = new int[] {...}` lets only the local variable point to a new array.
3. `values[1] = 50` changes the new array, which disappears after the method ends.

Arrays do not override `equals`, so `prices.equals(same)` is the same as `prices == same`. Because `Arrays.equals` is a static method, it is easy to forget, and the wrong version compiles without a warning.

### Example
```java run
import java.util.Arrays;

public class Main {
    static void change(int[] values) {
        values[0] = 99;
        values = new int[] {7, 7, 7};
        values[1] = 50;
    }

    public static void main(String[] args) {
        int[] prices = {1, 2, 3};
        change(prices);
        System.out.println(Arrays.toString(prices));
        int[] same = {99, 2, 3};
        System.out.println(prices == same);
        System.out.println(prices.equals(same));
        System.out.println(Arrays.equals(prices, same));
    }
}
```
```text
[99, 2, 3]
false
false
true
```

### Remember
- The reference is copied, the array is not.
- Changing elements is visible to the caller, assigning a new array is not.
- Use `Arrays.equals` for content.

### Common wrong answers
- "Arrays are passed by reference, so prices becomes [7, 50, 7]." A true pass by reference would do that. Java copies the reference.
- "equals compares the elements." It does for lists, not for arrays.

### Follow-ups
- **How can a method give back a new array?** Return it, and assign the result: `prices = change(prices)`.
- **What compares nested arrays?** `Arrays.deepEquals`. `Arrays.equals` would compare the inner arrays by identity.

## What does this program print? Cloning a two-dimensional array
id: output-clone-2d
level: intermediate
type: output

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[][] seats = {{1, 1}, {1, 1}};
        int[][] copy = seats.clone();
        copy[0][0] = 9;
        copy[1] = new int[] {5, 5};
        System.out.println(Arrays.deepToString(seats));
        System.out.println(Arrays.deepToString(copy));

        int[][] rows = new int[2][];
        Arrays.fill(rows, new int[2]);
        rows[0][1] = 3;
        System.out.println(Arrays.deepToString(rows));
    }
}
```

### Short answer
It prints `[[9, 1], [1, 1]]`, then `[[9, 1], [5, 5]]`, then `[[0, 3], [0, 3]]`. `clone()` copies only the outer array, so both arrays share the rows. `Arrays.fill` puts the same row object into both positions.

### Explanation
After `clone()`, there are two outer arrays with the same row references:

- `copy[0][0] = 9` goes through the shared reference and changes a row that both arrays see.
- `copy[1] = ...` replaces a reference in the outer array of `copy` only. `seats[1]` still points to the old row.

`Arrays.fill(rows, new int[2])` evaluates `new int[2]` once, before the call. Both positions hold the same row, so one write appears twice. `Arrays.setAll(rows, i -> new int[2])` calls the function for each index and creates separate rows. The simple form `new int[2][2]` also creates separate rows.

### Example
```java run
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[][] seats = {{1, 1}, {1, 1}};
        int[][] copy = seats.clone();
        copy[0][0] = 9;
        copy[1] = new int[] {5, 5};
        System.out.println(Arrays.deepToString(seats));
        System.out.println(Arrays.deepToString(copy));

        int[][] rows = new int[2][];
        Arrays.fill(rows, new int[2]);
        rows[0][1] = 3;
        System.out.println(Arrays.deepToString(rows));
    }
}
```
```text
[[9, 1], [1, 1]]
[[9, 1], [5, 5]]
[[0, 3], [0, 3]]
```

### Remember
- A two-dimensional clone shares its rows.
- `fill` with an object stores one object many times.
- Use `setAll` to create a new object for each position.

### Common wrong answers
- "seats stays unchanged, because clone makes a copy." Only the outer level is copied.
- "rows prints [[0, 3], [0, 0]]." That would need two different row objects.

### Follow-ups
- **What does `new int[2][]` contain at first?** Two `null` references. Reading `rows[0][1]` before setting a row throws a `NullPointerException`.
- **How do you print a two-dimensional array?** With `Arrays.deepToString`. `Arrays.toString` shows only the type and hash code of each row.

## What does this program print? Binary search for a missing value
id: output-binary-search
level: intermediate
type: output

```java
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] limits = {100, 500, 1000};
        System.out.println(Arrays.binarySearch(limits, 500));
        int result = Arrays.binarySearch(limits, 600);
        System.out.println(result);
        System.out.println(-(result + 1));
        System.out.println(Arrays.binarySearch(limits, 50));
        System.out.println('a' + 1);
        System.out.println((char) ('a' + 1));
    }
}
```

### Short answer
It prints `1`, `-3`, `2`, `-1`, `98` and `b`. A missing value gives minus the insertion point, minus one. The value 600 belongs at index 2, so the result is -3. The last two lines show that `char` plus `int` is an `int`.

### Explanation
The method must tell the caller two things with one number: whether the value exists, and where it would belong. A result of 0 or more means "found". A plain negative insertion point would not work, because `-0` equals `0`: a missing value that belongs at index 0 would look like a hit. Therefore one more is subtracted. That gives -1 for 50.

To get the insertion point, calculate `-(result + 1)`. The operator `~result` gives the same number.

This is useful for bands: with the insertion point you know directly which discount level applies to an amount that is not exactly a limit.

In the last lines, `char` is promoted to `int` in arithmetic. `'a'` has the value 97. Text tasks use this often, for example `c - 'a'` for an index from 0 to 25.

### Example
```java run
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        int[] limits = {100, 500, 1000};
        System.out.println(Arrays.binarySearch(limits, 500));
        int result = Arrays.binarySearch(limits, 600);
        System.out.println(result);
        System.out.println(-(result + 1));
        System.out.println(Arrays.binarySearch(limits, 50));
        System.out.println('a' + 1);
        System.out.println((char) ('a' + 1));
    }
}
```
```text
1
-3
2
-1
98
b
```

### Remember
- Not found: `-(insertion point) - 1`.
- Test with `result >= 0`, never with `result != -1`.
- The array must be sorted in the same order as the search uses.

### Common wrong answers
- "A missing value gives -1." Only if it belongs before the first element.
- "The method throws an exception for unsorted data." It returns an undefined result.

### Follow-ups
- **Which index is returned for duplicates?** Any of them. The documentation gives no guarantee, so finding the first one needs your own search.
- **Can you search object arrays?** Yes, if the elements are comparable or you pass the comparator that was used for sorting.

## A dashboard needs the revenue between any two days and is too slow. What do you change?
id: scenario-range-sums
level: advanced
type: scenario

The service keeps the daily revenue of several years in a `long[]`. Each request asks for the total between two days. Under load, the processor is busy, and the profiler points to the loop that adds the days.

### Short answer
Each request adds up to n values, so the cost is O(n) for each query. I would prepare prefix sums once. Then each total is one subtraction, O(1). If past days can change often, I would use a Fenwick tree, which updates and answers in O(log n).

### Explanation
First confirm the pattern: many reads, few writes, sums over ranges. Then compare the choices:

| Structure | Build | Query | Change of one day |
|---|---|---|---|
| Plain array | none | O(n) | O(1) |
| Prefix sums | O(n) | O(1) | O(n) |
| Fenwick tree | O(n) | O(log n) | O(log n) |

A new day at the end is cheap for prefix sums as well: the new total is the old total plus one value. Only corrections of old days are expensive.

**Threads.** Build a complete new array and publish it through a `volatile` field. Readers then see either the old or the new version, never a mix. Changing the shared array in place would allow a request to subtract an old total from a new one.

**Numbers.** Store money in cents as `long`. Prefix sums of `double` values collect rounding errors, and subtracting two large totals makes them visible.

**Wider view.** Ask whether the database can do this. A table with daily totals or a window function may be enough. If the data has several dimensions, such as country and product, one array for each combination may need too much memory.

### Example
```java run
public class Main {
    static final class RevenueIndex {
        private final long[] prefix;

        RevenueIndex(long[] dailyCents) {
            prefix = new long[dailyCents.length + 1];
            for (int i = 0; i < dailyCents.length; i++) prefix[i + 1] = prefix[i] + dailyCents[i];
        }

        /** Total from the first to the last day, both included. */
        long between(int first, int last) {
            return prefix[last + 1] - prefix[first];
        }
    }

    public static void main(String[] args) {
        RevenueIndex index = new RevenueIndex(new long[] {1000, 2500, 0, 4000, 500});
        System.out.println(index.between(0, 4));
        System.out.println(index.between(1, 3));
        System.out.println(index.between(2, 2));
    }
}
```
```text
8000
6500
0
```

### Remember
- Prepare once, answer many times.
- One extra element at the start removes the special case.
- Publish a finished array. Do not change it while others read.

### Common wrong answers
- "Use parallel streams for the sum." This spreads the same unnecessary work over more cores and slows down other requests.
- "Cache each answer." There are about n² / 2 possible ranges, so the hit rate may be low.

### Follow-ups
- **How do prefix sums work in two dimensions?** Store the total of each rectangle from the corner. Any rectangle is then a combination of four values.
- **Is there a library method?** `Arrays.parallelPrefix(array, Long::sum)` turns an array into running totals in place.

## A job fails when it reads a large file into a byte array. How do you redesign it?
id: scenario-large-file
level: advanced
type: scenario

A nightly job calls `Files.readAllBytes` on a file with transactions. It worked for years. Since the file has grown to about 3 GB, the job ends with an `OutOfMemoryError`, although the heap was increased to 16 GB.

### Short answer
An array index is an `int`, so one `byte[]` can hold only about 2 GB. More heap cannot help here. The job should not load the complete file at all. I would read it as a stream, process one record at a time, and keep only the totals or a small batch in memory.

### Explanation
**Read the message of the error.** It tells which problem you have:

- `Required array size too large` or `Requested array size exceeds VM limit` means the array itself is impossible.
- `Java heap space` means there was not enough free memory for it.

**Even below 2 GB it is a bad design.** An array needs one connected block of memory. In the G1 collector, objects of at least half a region are stored specially as humongous objects, which can cause additional garbage collection work. Converting the bytes to a `String` needs even more memory on top.

**The new design:**

1. Read with `Files.newBufferedReader` or `Files.lines`, and close it with try-with-resources.
2. Process each line and save in batches, for example 1,000 rows in one database transaction.
3. Store the position of the last finished batch, so that a restart does not begin at zero.
4. Name the character set. Do not depend on a default.
5. Test with a generated large file and a small heap, such as `-Xmx256m`. This proves that memory use is constant.

For random access inside a big file, a memory-mapped file is an option. A classic mapping through `ByteBuffer` has the same 2 GB limit for each mapping. A `MemorySegment` from the Foreign Function and Memory API, final since Java 22, uses `long` positions.

### Example
```java run
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    static long totalCents(Path file) throws IOException {
        long total = 0;
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            for (String line; (line = in.readLine()) != null; ) {
                total += Long.parseLong(line.substring(line.indexOf(';') + 1));
            }
        }
        return total;
    }

    public static void main(String[] args) throws IOException {
        Path file = Files.createTempFile("payments", ".csv");
        Files.writeString(file, "p1;1250\np2;300\np3;4999\n");
        System.out.println(totalCents(file));
        Files.delete(file);
    }
}
```
```text
6549
```

### Remember
- An array has at most about 2.1 billion elements.
- The error message separates an impossible size from a full heap.
- Memory use should not depend on the size of the file.

### Common wrong answers
- "Increase the heap further." The limit is the `int` length, not the heap.
- "Use a `List<Byte>`." Its size is also an `int`, and each element is a reference of at least 4 bytes.

### Follow-ups
- **What if records must be sorted?** Sort parts that fit in memory, write them to files, and merge the files. This is an external merge sort.
- **What if a file has no line breaks?** Read fixed blocks into a reused buffer, or use a streaming parser for JSON or XML.

## Coding: check whether a text is a palindrome
id: coding-palindrome
level: basic
type: coding

A palindrome reads the same forwards and backwards. Ignore everything except letters and digits, and ignore upper and lower case. An empty text counts as a palindrome. Do not create a reversed copy.

- `"Never odd or even"` gives `true`
- `"Order 101 redrO"` gives `true`
- `"invoice"` gives `false`
- `"?!"` gives `true`, because nothing remains

### Short answer
I use two pointers, one at each end. Each skips characters that do not count. If two characters differ in lower case, the answer is `false`. When the pointers meet, it is `true`. This takes O(n) time and O(1) extra memory.

### Explanation
The short version `new StringBuilder(s).reverse().toString().equals(s)` is fine for clean input, and you may mention it first. It needs O(n) memory and still requires cleaning the text.

The typical mistake is in the skipping loops. They need `left < right` as well, or a text such as `"?!"` runs out of bounds.

Each pointer moves in one direction only. Together they make at most n steps, although there are loops inside a loop.

Comparing `char` values is correct for most languages. A complete solution for all of Unicode would go through code points, because some letters and most emoji need two `char` values.

### Solution
```java run
public class Main {
    static boolean isPalindrome(String text) {
        int left = 0, right = text.length() - 1;
        while (left < right) {
            char a = text.charAt(left), b = text.charAt(right);
            if (!Character.isLetterOrDigit(a)) left++;
            else if (!Character.isLetterOrDigit(b)) right--;
            else if (Character.toLowerCase(a) != Character.toLowerCase(b)) return false;
            else { left++; right--; }
        }
        return true;
    }

    public static void main(String[] args) {
        for (String s : new String[] {"Never odd or even", "Order 101 redrO", "invoice", "?!", ""}) {
            System.out.println("\"" + s + "\" " + isPalindrome(s));
        }
    }
}
```
```text
"Never odd or even" true
"Order 101 redrO" true
"invoice" false
"?!" true
"" true
```

### Remember
- One `if` chain in a single loop avoids bounds errors in inner loops.
- Ask which characters count before you start.
- O(n) time, O(1) extra memory.

### Common wrong answers
- "Compare until the end of the text." Half is enough. After the middle, every pair repeats.
- "Clean the text with a regular expression first." Correct, but it needs a copy and is slower.

### Follow-ups
- **How do you allow one wrong character?** At the first difference, skip either the left or the right character and check both remaining ranges. It is still O(n).
- **How do you check a number without text?** Reverse its second half with `% 10` and `/ 10` and compare it with the first half.

## Coding: check whether two texts are anagrams
id: coding-is-anagram
level: basic
type: coding

Two texts are anagrams if they contain the same characters equally often. The input has only the lower-case letters a to z. Do it without sorting.

- `"listen"`, `"silent"` gives `true`
- `"paid"`, `"paddi"` gives `false`, because the lengths differ
- `"aab"`, `"abb"` gives `false`

### Short answer
If the lengths differ, the answer is `false`. Otherwise I use one array of 26 counters: add one for each letter of the first text and subtract one for each letter of the second. If all counters are 0, the texts are anagrams. This is O(n) time and constant memory.

### Explanation
The alphabet is small and known, so an `int[26]` is simpler and faster than a map. The index is `c - 'a'`.

Because the lengths are equal, you can stop early: if a counter falls below zero, the second text has a letter too many. Without the length check this shortcut would be wrong, since leftover letters of the first text would go unnoticed.

Sorting both texts and comparing them takes O(n log n) and two copies. It is a good first answer, because it works for every alphabet and takes two lines.

For real text, first decide what "same" means. Upper case, accents and spaces need rules. The letter `é` can be stored as one or two code points, so `java.text.Normalizer` may be needed.

### Solution
```java run
public class Main {
    static boolean areAnagrams(String a, String b) {
        if (a.length() != b.length()) return false;
        int[] counts = new int[26];
        for (int i = 0; i < a.length(); i++) counts[a.charAt(i) - 'a']++;
        for (int i = 0; i < b.length(); i++) {
            if (--counts[b.charAt(i) - 'a'] < 0) return false;
        }
        return true;
    }

    public static void main(String[] args) {
        System.out.println(areAnagrams("listen", "silent"));
        System.out.println(areAnagrams("paid", "paddi"));
        System.out.println(areAnagrams("aab", "abb"));
        System.out.println(areAnagrams("", ""));
    }
}
```
```text
true
false
false
true
```

### Remember
- Compare the lengths first.
- A small known alphabet allows a counting array.
- O(n) time, 26 counters.

### Common wrong answers
- "Compare the sets of letters." Sets forget how often a letter occurs: `aab` and `abb` would match.
- "Add the character codes and compare the sums." `ad` and `bc` have the same sum.

### Follow-ups
- **What if any Unicode character can occur?** Use a `Map<Integer, Integer>` over `codePoints()`, or sort the code points.
- **How do you find all anagrams of a short word in a long text?** Move a window of the word's length and update the counters by one letter in and one out.

## Coding: compress a text with run-length encoding
id: coding-run-length
level: intermediate
type: coding

Replace each run of equal characters with the character and its count. If the result is not shorter than the input, return the input. Also write the decoder. The input contains no digits.

- `"aaabccdddd"` gives `"a3b1c2d4"`
- `"abc"` stays `"abc"`, because `"a1b1c1"` would be longer
- `""` stays `""`

### Short answer
I go through the text with a start position for the current run and move to its end. Then I append the character and the length to a `StringBuilder`. Encoding is O(n). The decoder reads a character, then all digits after it, because a count may have several digits.

### Explanation
Two mistakes are common. The first is losing the last run: solutions that write a run only when the character changes forget the final one. Jumping from run to run avoids that problem.

The second is in the decoder. A count of 12 has two digits, so reading only one character after the letter is wrong.

A subtle point is the rule "return the input if it is not shorter". The decoder cannot know whether it received encoded or plain text. Here digits decide, since the input has none. A real format needs a marker, such as a first byte. Interviewers like it when you notice this.

Run-length encoding helps with long runs, such as simple images. It makes normal text longer.

### Solution
```java run
public class Main {
    static String encode(String text) {
        StringBuilder out = new StringBuilder();
        for (int start = 0; start < text.length(); ) {
            int end = start;
            while (end < text.length() && text.charAt(end) == text.charAt(start)) end++;
            out.append(text.charAt(start)).append(end - start);
            start = end;
        }
        return out.length() < text.length() ? out.toString() : text;
    }

    static String decode(String code) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < code.length(); ) {
            char c = code.charAt(i++);
            int count = 0;
            while (i < code.length() && Character.isDigit(code.charAt(i))) {
                count = count * 10 + (code.charAt(i++) - '0');
            }
            out.repeat(c, count == 0 ? 1 : count);
        }
        return out.toString();
    }

    public static void main(String[] args) {
        for (String s : new String[] {"aaabccdddd", "abc", "", "x".repeat(12)}) {
            String code = encode(s);
            System.out.println("[" + code + "] " + decode(code).equals(s));
        }
    }
}
```
```text
[a3b1c2d4] true
[abc] true
[] true
[x12] true
```

### Remember
- Move from run to run, then the last run needs no special case.
- Counts can have more than one digit.
- Test the pair: `decode(encode(x))` must equal `x`.

### Common wrong answers
- "Use `result += c + count` in the loop." With a `char` and an `int` this even adds numbers, and the repeated copying costs O(n²).
- "The encoded text is always shorter." Without repeated characters it is twice as long.

### Follow-ups
- **Which Java version does `StringBuilder.repeat` need?** Java 21. Before that, append `String.valueOf(c).repeat(count)`, which exists since Java 11.
- **Can you encode a `char[]` in place?** Yes, with a read and a write position, if runs of length one are written without a count. Then the output never passes the read position.

## Coding: rotate an array to the right in place
id: coding-rotate
level: intermediate
type: coding

Move every element k positions to the right. Elements that leave on the right come back on the left. Use O(1) extra memory. The number k can be larger than the array.

- `[1, 2, 3, 4, 5]`, k = 2 gives `[4, 5, 1, 2, 3]`
- `[1, 2, 3]`, k = 4 gives `[3, 1, 2]`
- An empty array stays empty

### Short answer
I reverse the whole array, then the first k elements, then the rest. That is O(n) time without a second array. Before that I take k modulo the length, so that large values work, and I return early for an empty array.

### Explanation
Why do three reversals work? After the first one, the last k elements are at the front, but in reversed order. The other elements are at the back, also reversed. Reversing each part alone repairs its order.

For `[1, 2, 3, 4, 5]` and k = 2:

```diagram flow Rotation by three reversals
1 2 3 4 5 -[reverse all]-> 5 4 3 2 1 -[first 2]-> 4 5 3 2 1 -[the rest]-> 4 5 1 2 3
```

Other solutions are worth a sentence. A second array is the simplest: `b[(i + k) % n] = a[i]`. Moving everything by one position, k times, is O(n × k). The third way follows cycles of positions. It writes each element once, but it is easy to get wrong.

In production, `Collections.rotate(list, k)` does this for lists. It works for object arrays through `Arrays.asList(array)`.

### Solution
```java run
import java.util.Arrays;

public class Main {
    static void rotate(int[] a, int k) {
        if (a.length < 2) return;
        k = Math.floorMod(k, a.length);
        reverse(a, 0, a.length - 1);
        reverse(a, 0, k - 1);
        reverse(a, k, a.length - 1);
    }

    static void reverse(int[] a, int from, int to) {
        while (from < to) {
            int saved = a[from];
            a[from++] = a[to];
            a[to--] = saved;
        }
    }

    public static void main(String[] args) {
        int[][] inputs = {{1, 2, 3, 4, 5}, {1, 2, 3}, {}, {1, 2, 3, 4}};
        int[] steps = {2, 4, 3, -1};
        for (int i = 0; i < inputs.length; i++) {
            rotate(inputs[i], steps[i]);
            System.out.println(Arrays.toString(inputs[i]));
        }
    }
}
```
```text
[4, 5, 1, 2, 3]
[3, 1, 2]
[]
[2, 3, 4, 1]
```

### Remember
- Reverse all, then the first k, then the rest.
- Reduce k with the length first.
- `Math.floorMod` also handles a negative k, which rotates to the left.

### Common wrong answers
- "Use `k % a.length` without a check." An empty array then causes an `ArithmeticException`.
- "Swap `a[i]` with `a[(i + k) % n]` in one loop." This overwrites or moves elements more than once and gives a wrong order.

### Follow-ups
- **How do you reverse the words of a sentence in place?** The same idea on a `char[]`: reverse everything, then reverse each word.
- **Can you avoid moving data at all?** Keep a start offset and calculate `(start + i) % n` when reading. Ring buffers such as `ArrayDeque` work this way.

## Coding: find the connected part with the largest sum (Kadane)
id: coding-kadane
level: intermediate
type: coding

An array holds the daily profit, which can be negative. Find the connected range of days with the largest total. Return the total, the first and the last index. The array has at least one element.

- `[4, -6, 5, -1, 3, -8, 2]` gives total 7 for days 2 to 4
- `[-5, -2, -9]` gives total -2 for day 1

### Short answer
This is Kadane's algorithm. For each day I ask: is it better to extend the current range or to start again here? If the sum so far is negative, it can only hurt, so I start again. I remember the best range seen. One pass, O(n) time and O(1) memory.

### Explanation
Let `current` be the best sum of a range that **ends** at day i. Such a range is either day i alone or the best range that ends at day i - 1, extended by day i. So `current = max(a[i], current + a[i])`. The best range overall ends somewhere, so the maximum of all these values is the answer.

This is dynamic programming in which only the previous value is needed, so no table is stored.

Start with the first element, not with 0. With 0, an array of negative numbers would give 0, which means "no days at all". Ask the interviewer whether an empty range is allowed, because this changes the answer.

The simple solution tries all pairs of start and end in O(n²). State it, then explain which work Kadane saves: a start with a negative sum before it can never be part of the best range.

### Solution
```java run
public class Main {
    record Range(long total, int first, int last) {}

    static Range best(int[] profit) {
        long current = profit[0];
        int start = 0;
        Range best = new Range(current, 0, 0);
        for (int i = 1; i < profit.length; i++) {
            if (current < 0) {
                current = profit[i];
                start = i;
            } else {
                current += profit[i];
            }
            if (current > best.total()) best = new Range(current, start, i);
        }
        return best;
    }

    public static void main(String[] args) {
        System.out.println(best(new int[] {4, -6, 5, -1, 3, -8, 2}));
        System.out.println(best(new int[] {-5, -2, -9}));
        System.out.println(best(new int[] {Integer.MAX_VALUE, 1}));
    }
}
```
```text
Range[total=7, first=2, last=4]
Range[total=-2, first=1, last=1]
Range[total=2147483648, first=0, last=1]
```

### Remember
- Extend, or start again if the sum so far is negative.
- Start with the first element, so negative input works.
- Use `long` for the sum.

### Common wrong answers
- "Add up all positive numbers." The days must be connected.
- "Reset the sum to 0 and start the best value at 0." This gives 0 for input with only negative numbers.

### Follow-ups
- **What if the array is circular?** The answer is the larger of the normal result and the total minus the smallest range. If all values are negative, use the normal result.
- **How does this relate to buying and selling a share once?** The best profit is the largest connected sum of the daily price differences, or 0 if you may do nothing.

## Coding: find the longest substring without repeated characters
id: coding-longest-unique
level: intermediate
type: coding

Return the longest connected part of a text in which no character occurs twice. If several have the same length, return the first.

- `"abcabcbb"` gives `"abc"`
- `"tmmzuxt"` gives `"mzuxt"`
- `"aaaa"` gives `"a"`
- `""` gives `""`

### Short answer
I use a sliding window and remember the last position of each character. When the next character is already inside the window, the left end jumps behind its last position. The window never contains a duplicate, and I keep the longest one. Time is O(n). Memory depends on the number of different characters.

### Explanation
The important line is the jump: `left = max(left, last + 1)`. The `max` is where many solutions fail. In `"tmmzuxt"`, the last `t` was seen at index 0. By then the window starts at index 2. Without `max`, the left end would move **back** to 1, and the window would contain `m` twice.

A version with a `Set` removes characters from the left until the duplicate is gone. That is also O(n), since each character enters and leaves once. The version with positions jumps directly.

The simple solution tests every start and every end. With a set for each start it is O(n²). The window saves this work: if a range contains a duplicate, every longer range around it does too.

If the input is known to be ASCII, an `int[128]` with positions can replace the map.

### Solution
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    static String longestUnique(String text) {
        Map<Character, Integer> lastSeen = new HashMap<>();
        int left = 0, bestStart = 0, bestLength = 0;
        for (int right = 0; right < text.length(); right++) {
            Integer last = lastSeen.put(text.charAt(right), right);
            if (last != null) left = Math.max(left, last + 1);
            int length = right - left + 1;
            if (length > bestLength) {
                bestLength = length;
                bestStart = left;
            }
        }
        return text.substring(bestStart, bestStart + bestLength);
    }

    public static void main(String[] args) {
        for (String s : new String[] {"abcabcbb", "tmmzuxt", "aaaa", ""}) {
            System.out.println("\"" + longestUnique(s) + "\"");
        }
    }
}
```
```text
"abc"
"mzuxt"
"a"
""
```

### Remember
- The left end must never move back.
- `Map.put` returns the previous position, so one call reads and writes.
- Store start and length, and create the substring once at the end.

### Common wrong answers
- "Clear the set at a duplicate and continue." For `"dvdf"` this misses `"vdf"`, because the part after the first `d` is still useful.
- "Sort the characters first." The order of the text is part of the task.

### Follow-ups
- **What if at most two different characters are allowed?** Keep counts for the window and move the left end while the map has more than two keys.
- **Does it work for emoji?** Not reliably with `char`, because most emoji take two. Convert the text with `codePoints().toArray()` and use the same algorithm on the `int[]`.

## Coding: find the first and last position of a value in a sorted array
id: coding-first-last
level: intermediate
type: coding

A sorted array of order dates (as day numbers) may contain duplicates. Return the first and last index of a value, or `[-1, -1]` if it does not occur. The time must be O(log n), even if all values are equal.

- `[3, 5, 5, 5, 8]`, 5 gives `[1, 3]`
- `[3, 5, 5, 5, 8]`, 6 gives `[-1, -1]`
- `[]`, 1 gives `[-1, -1]`

### Short answer
I write one helper that finds the first index whose value is at least x. The first position is the helper's result for the value. The last position is the result for value plus one, minus one. Two binary searches give O(log n).

### Explanation
A normal binary search stops at any match. Walking left and right from there is O(n) if many values are equal, which breaks the requirement.

The helper, often called *lower bound*, never stops early. It keeps one fact true: everything before `low` is too small, and everything from `high` on is large enough. When both meet, that is the answer. The range is half open, `[low, high)`, so `high` starts at the length and the loop condition is `low < high`.

Three details decide whether the loop is correct:

- `mid = (low + high) >>> 1` is safe even if the sum overflows `int`.
- `low = mid + 1`, because `mid` is known to be too small.
- `high = mid`, without minus one, because `mid` may be the answer.

`value + 1` would overflow for `Integer.MAX_VALUE`. The solution passes a `long` to stay correct.

### Solution
```java run
import java.util.Arrays;

public class Main {
    /** First index with a value of at least x, or the length if there is none. */
    static int lowerBound(int[] a, long x) {
        int low = 0, high = a.length;
        while (low < high) {
            int mid = (low + high) >>> 1;
            if (a[mid] < x) low = mid + 1; else high = mid;
        }
        return low;
    }

    static int[] range(int[] a, int value) {
        int first = lowerBound(a, value);
        if (first == a.length || a[first] != value) return new int[] {-1, -1};
        return new int[] {first, lowerBound(a, value + 1L) - 1};
    }

    public static void main(String[] args) {
        int[] days = {3, 5, 5, 5, 8};
        System.out.println(Arrays.toString(range(days, 5)));
        System.out.println(Arrays.toString(range(days, 6)));
        System.out.println(Arrays.toString(range(days, 8)));
        System.out.println(Arrays.toString(range(new int[0], 1)));
        System.out.println(Arrays.toString(range(new int[] {Integer.MAX_VALUE}, Integer.MAX_VALUE)));
    }
}
```
```text
[1, 3]
[-1, -1]
[4, 4]
[-1, -1]
[0, 0]
```

### Remember
- One helper, lower bound, solves many search tasks.
- Half-open range: `high = length`, `low < high`, `high = mid`.
- The number of matches is last minus first plus one.

### Common wrong answers
- "Find one match and walk in both directions." This is O(n) for an array of equal values.
- "Arrays.binarySearch returns the first match." It may return any of them.

### Follow-ups
- **Where else does this search work?** Everywhere a yes-or-no test changes only once, such as finding the first broken version or the smallest capacity that is enough.
- **How do you search in a sorted array that was rotated?** At least one half around the middle is still sorted. Check whether the value lies in it, and continue there or in the other half.

## Coding: rotate a square matrix by 90 degrees in place
id: coding-rotate-matrix
level: intermediate
type: coding

Turn a matrix with n rows and n columns by 90 degrees clockwise. Do not create a second matrix.

- `[[1, 2], [3, 4]]` gives `[[3, 1], [4, 2]]`
- `[[1, 2, 3], [4, 5, 6], [7, 8, 9]]` gives `[[7, 4, 1], [8, 5, 2], [9, 6, 3]]`

### Short answer
I do it in two simple steps. First I mirror the matrix at the diagonal, so rows become columns. Then I reverse each row. Every element is moved a constant number of times, so the time is O(n²), which is the size of the input. The extra memory is O(1).

### Explanation
A clockwise turn moves the element from `(row, col)` to `(col, n - 1 - row)`. Mirroring gives `(col, row)`, and reversing the row then turns `row` into `n - 1 - row`. Together that is the turn we want.

```diagram cells A clockwise turn of a 3 by 3 matrix
step | row 0 | row 1 | row 2
start | 1 2 3 | 4 5 6 | 7 8 9
mirrored | 1 4 7 | 2 5 8 | 3 6 9
rows reversed | *7 4 1* | *8 5 2* | *9 6 3*
```

The inner loop of the first step starts at `row + 1`. If it starts at 0, each pair is swapped twice, and the matrix does not change.

The other known solution moves four elements at once, ring by ring. It touches each element once, but the index calculations are easy to get wrong under pressure. Two steps are easier to explain and to test.

A matrix that is not square cannot be turned in place in Java, since the shape of the arrays changes. Then create a new one with `new int[cols][rows]`.

### Solution
```java run
import java.util.Arrays;

public class Main {
    static void rotate(int[][] m) {
        int n = m.length;
        for (int row = 0; row < n; row++) {
            for (int col = row + 1; col < n; col++) {
                int saved = m[row][col];
                m[row][col] = m[col][row];
                m[col][row] = saved;
            }
        }
        for (int[] row : m) {
            for (int left = 0, right = n - 1; left < right; left++, right--) {
                int saved = row[left];
                row[left] = row[right];
                row[right] = saved;
            }
        }
    }

    public static void main(String[] args) {
        int[][] small = {{1, 2}, {3, 4}};
        int[][] big = {{1, 2, 3}, {4, 5, 6}, {7, 8, 9}};
        rotate(small);
        rotate(big);
        System.out.println(Arrays.deepToString(small));
        System.out.println(Arrays.deepToString(big));
    }
}
```
```text
[[3, 1], [4, 2]]
[[7, 4, 1], [8, 5, 2], [9, 6, 3]]
```

### Remember
- Clockwise: mirror at the diagonal, then reverse each row.
- Mirror only the elements above the diagonal.
- O(n²) is linear here, because the matrix has n² elements.

### Common wrong answers
- "Swap all pairs with both loops from 0." Every pair is swapped twice, and nothing changes.
- "The solution is slow because it is O(n²)." No solution can be faster, since every element may have to move.

### Follow-ups
- **How do you turn it counterclockwise?** Mirror at the diagonal, then reverse the order of the rows.
- **How do you turn by 180 degrees?** Reverse the order of the rows, then reverse each row.

## Coding: count the subarrays with a given sum
id: coding-subarray-sum
level: advanced
type: coding

Count how many connected parts of an array have exactly the sum k. Values can be negative, for example refunds in a list of payments.

- `[1, 1, 1]`, k = 2 gives `2`
- `[3, 4, -7, 1, 3, 3]`, k = 7 gives `3`: `3 4`, `1 3 3` and `3 4 -7 1 3 3`
- `[0, 0]`, k = 0 gives `3`

### Short answer
I go through the array with a running sum. A part that ends here has the sum k exactly when an earlier running sum was `sum - k`. So I keep a map of how often each running sum occurred and add that count. Time and memory are O(n).

### Explanation
The sum of a part from i to j is `prefix[j + 1] - prefix[i]`. We need this difference to be k, so `prefix[i]` must be `prefix[j + 1] - k`. The question "which start fits?" becomes a map lookup.

Two details matter:

- **The map starts with sum 0, seen once.** This stands for the empty beginning. Without it, all parts that start at index 0 are missing.
- **Look up first, then store.** If the current sum is stored first and k is 0, the empty part would be counted.

A sliding window is not possible because of the negative values: making the window longer may lower the sum, so there is no clear moment to move the left end.

Trying all pairs of start and end with a running sum takes O(n²) and O(1) memory. For small arrays that is acceptable.

### Solution
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    static long countWithSum(int[] a, long k) {
        Map<Long, Integer> seen = new HashMap<>();
        seen.put(0L, 1);
        long sum = 0, count = 0;
        for (int value : a) {
            sum += value;
            count += seen.getOrDefault(sum - k, 0);
            seen.merge(sum, 1, Integer::sum);
        }
        return count;
    }

    public static void main(String[] args) {
        System.out.println(countWithSum(new int[] {1, 1, 1}, 2));
        System.out.println(countWithSum(new int[] {3, 4, -7, 1, 3, 3}, 7));
        System.out.println(countWithSum(new int[] {0, 0}, 0));
        System.out.println(countWithSum(new int[] {}, 5));
    }
}
```
```text
2
3
3
0
```

### Remember
- Exact sum with negative values: prefix sums and a map.
- Put the sum 0 into the map before the loop.
- The number of results can be larger than `int` allows, so use `long`.

### Common wrong answers
- "Move a window until the sum fits." This works only if all values are positive.
- "Store running sums in a set." A sum can occur several times, and each occurrence is a different start.

### Follow-ups
- **How do you find the longest part with sum k?** Store the first index of each running sum instead of the count, and compare lengths.
- **How do you count parts whose sum is divisible by k?** Use `Math.floorMod(sum, k)` as the map key. Two equal remainders mark one part.

## Coding: find the smallest window that contains all required characters
id: coding-min-window
level: advanced
type: coding

Given a text and a list of required characters, find the shortest connected part of the text that contains all of them. A character that is required twice must occur twice. Return an empty text if there is no such part. If several have the same length, return the first.

- `"ADOBECODEBANC"`, `"ABC"` gives `"BANC"`
- `"aa"`, `"aa"` gives `"aa"`
- `"a"`, `"aa"` gives `""`

### Short answer
I use a sliding window with counters. The right end moves until everything required is inside. Then the left end moves as long as the window stays complete, and I remember the shortest one. A single number of missing characters tells me at once whether the window is complete. Time is O(n + m).

### Explanation
The simple check "are all counters satisfied?" would cost one pass over the alphabet at every step. The variable `missing` avoids this.

`need[c]` means how many more of `c` the window needs. It becomes negative when there are more than required:

1. The right character enters. If `need[c]` was above 0, it was really needed, so `missing` falls. `need[c]` falls in every case.
2. While `missing` is 0, the window is complete. Compare its length with the best one.
3. The left character leaves, so `need[c]` rises. If it is now above 0, a required character was lost, and `missing` rises. The window is incomplete again.

Characters that are not required only become negative and return to 0. They never influence `missing`. This makes a separate check unnecessary.

Each character enters once and leaves at most once, so the total is linear, despite the inner loop.

### Solution
```java run
public class Main {
    static String minWindow(String text, String required) {
        if (required.isEmpty()) return "";
        int[] need = new int[128];   // the input is ASCII
        for (char c : required.toCharArray()) need[c]++;
        int missing = required.length(), left = 0, bestStart = 0, bestLength = Integer.MAX_VALUE;
        for (int right = 0; right < text.length(); right++) {
            if (need[text.charAt(right)]-- > 0) missing--;
            while (missing == 0) {
                if (right - left + 1 < bestLength) {
                    bestLength = right - left + 1;
                    bestStart = left;
                }
                if (++need[text.charAt(left++)] > 0) missing++;
            }
        }
        return bestLength == Integer.MAX_VALUE ? "" : text.substring(bestStart, bestStart + bestLength);
    }

    public static void main(String[] args) {
        System.out.println("[" + minWindow("ADOBECODEBANC", "ABC") + "]");
        System.out.println("[" + minWindow("aa", "aa") + "]");
        System.out.println("[" + minWindow("a", "aa") + "]");
        System.out.println("[" + minWindow("xxabyyba", "ba") + "]");
    }
}
```
```text
[BANC]
[aa]
[]
[ab]
```

### Remember
- Grow until complete, then shrink while complete.
- One counter of missing characters replaces a check of all letters.
- Say which character set you assume. Here it is ASCII.

### Common wrong answers
- "Use sets for the comparison." Sets cannot express that a character is needed twice.
- "Shrink only once for each step to the right." Several characters may be removable, so a loop is needed.

### Follow-ups
- **What if any character can occur?** Replace the array with a `HashMap`. The algorithm stays the same.
- **What if the text is huge and only a few characters are required?** First collect the positions of the required characters, and move the window over this shorter list.
