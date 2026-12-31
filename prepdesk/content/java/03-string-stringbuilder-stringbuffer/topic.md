---
title: String, StringBuilder and StringBuffer
day: 1
minutes: 50
summary: Explain why strings are immutable, how the pool and concatenation work, and how to avoid slow loops, wrong comparisons and broken characters.
---
## In simple words

A `String` is a text that never changes. A `StringBuilder` is a text under construction.

Think of a printed page and a whiteboard:

1. A **`String`** is a printed page. You cannot change a word on it. If you want another text, you print a new page. Everybody can read the same page safely, because nobody can change it.
2. A **`StringBuilder`** is a whiteboard. You write, erase and insert. When you are finished, you print the result with `toString()`.
3. A **`StringBuffer`** is a whiteboard in a room with a lock. Only one person can enter at a time. This is safe but slower, and rarely needed.

So `name.toUpperCase()` does not change `name`. It returns a new string. If you ignore the result, nothing has happened.

## In detail

### String

A string is a sequence of `char` values, and each `char` is a UTF-16 unit of 16 bits. The class is `final`, and no method changes the content.

Immutability has several advantages:

- **Sharing.** Equal literals can use one object.
- **Safety.** A checked file name cannot be changed after the check.
- **Threads.** No lock is needed.
- **Hashing.** The hash code is calculated once and stored. This makes strings very good map keys.

### Comparing

`==` asks whether two variables refer to the same object. `equals()` compares the content. Since equal literals are shared, `==` often seems to work in tests and then fails with text from a file or a request.

### Building text

| Situation | Use |
|---|---|
| A few parts in one expression | `+` |
| Many parts in a loop | `StringBuilder` |
| A list with separators | `String.join` or `Collectors.joining` |
| A text with numbers in a special format | `String.format` or `formatted` |
| Several lines in the source code | A text block (`"""`), since Java 15 |

`StringBuilder` and `StringBuffer` have the same methods. The methods of `StringBuffer` are `synchronized`. `StringBuilder` has been the normal choice since Java 5.

### Characters are more difficult than they look

A letter such as `a` or `ü` needs one `char`. Most emoji need two, called a **surrogate pair**. One visible symbol can even consist of several characters. Therefore `length()` counts UTF-16 units, not visible symbols.

| Text | `length()` | Code points | Visible symbols |
|---|---|---|---|
| `Tom` | 3 | 3 | 3 |
| `😀` | 2 | 1 | 1 |
| `é` written as `e` + accent | 2 | 2 | 1 |

## Internal working

### The string pool

The JVM keeps a table of strings, the **pool**. Every literal is stored there once, when it is first used. `intern()` returns the pool's object for a content.

```diagram cells Which variable refers to which object
code | String a = "pay" | String b = "pay" | new String("pay") | new String("pay").intern()
object | *pool object* | *pool object* | separate object | *pool object*
```

Since Java 7, the pooled strings are normal objects on the heap. The garbage collector can remove them when nothing uses them any more. Before that, they were in the permanent generation, a small area that was easily full.

The compiler also joins constants. `"pay" + "ment"` becomes the single literal `"payment"` in the class file. With a variable that is not a constant, the text is built at run time, and the result is a new object outside the pool.

### Compact strings

Since Java 9, a string stores its text in a `byte[]` together with a small mark, the coder. If all characters fit into Latin-1, one byte for each character is enough. Otherwise, two bytes are used for **every** character of this string.

```diagram layers What a String object contains since Java 9
value: byte[] with the characters
coder: 0 for Latin-1, 1 for UTF-16
hash: the stored hash code, calculated at the first call
```

One `€` sign in a long text doubles the memory for its characters, because `€` is not part of Latin-1. The methods hide this completely.

### What the compiler does with +

Until Java 8, the compiler translated `a + b + c` into calls of a `StringBuilder`. Since Java 9, it writes one `invokedynamic` instruction. At the first execution, the JVM creates suitable code that calculates the length and fills one array.

This works for **one expression**. In a loop, each step is its own expression and copies the complete text again:

```diagram flow Concatenation in a loop copies everything again
"" -> copy 0 + new part -> copy 1 part + new part -> copy 2 parts + new part -> n parts copied n times
```

For n parts, the work grows with n². A `StringBuilder` needs time proportional to the length of the result.

### How a StringBuilder grows

The builder has an array that is larger than the text. `new StringBuilder()` has room for 16 characters. If the space is not enough, a new array with twice the old capacity plus 2 is created, or more if one large part needs it. The sequence is 16, 34, 70 and so on. Because the size doubles, `append` takes constant time on average.

`toString()` copies the characters into a new `String`. Later changes to the builder do not affect it.

## Real-world examples

- **Log messages.** `log.debug("order {}", id)` builds the text only if the level is active. With `+`, the text is always built first.
- **SQL with parameters.** A text block holds the readable statement with `?` marks. Values are never added with `+`, because this makes SQL injection possible.
- **Map keys and `switch`.** Both use `hashCode` and `equals` of strings. The stored hash makes repeated lookups cheap.
- **Large exports.** A CSV file with a million lines should be written line by line to a `Writer`, and not collected in one builder first.

## Code walkthrough

The program shows sharing, comparison, immutability and the growth of a builder.

```java run
public class Main {
    public static void main(String[] args) {
        String a = "payment";
        String b = "pay" + "ment";
        String part = "pay";
        String c = part + "ment";
        System.out.println((a == b) + " " + (a == c) + " " + a.equals(c) + " " + (a == c.intern()));

        String name = "mia";
        name.toUpperCase();
        System.out.println(name);
        name = name.toUpperCase();
        System.out.println(name);

        StringBuilder sb = new StringBuilder();
        System.out.print(sb.capacity());
        sb.append("12345678901234567");
        System.out.println(" " + sb.capacity() + " " + sb.length());

        String text = sb.toString();
        sb.setLength(3);
        System.out.println(sb + " " + text.length());
    }
}
```

```text
true false true true
mia
MIA
16 34 17
123 17
```

1. `"pay" + "ment"` consists of constants. The compiler makes one literal, so `a == b` is `true`.
2. `part` is a normal variable. `c` is built at run time and is a different object with equal content.
3. `intern()` returns the object from the pool, which is the same as `a`.
4. The first `toUpperCase()` returns a new string that is ignored. `name` is unchanged.
5. The builder starts with room for 16 characters. The 17th makes it grow to 16 × 2 + 2 = 34.
6. `toString()` made a copy. Shortening the builder does not change `text`.

## Advantages and disadvantages

| Type | Advantages | Disadvantages |
|---|---|---|
| `String` | Safe to share, good map key, simple | Every change creates a new object |
| `StringBuilder` | Fast for many changes, few objects | Not safe for several threads, `equals` compares identity |
| `StringBuffer` | Each single method is safe for threads | Cost of locking, and a sequence of calls is still not protected |

## Comparison

| | `String` | `StringBuilder` | `StringBuffer` |
|---|---|---|---|
| Changeable | No | Yes | Yes |
| Safe for threads | Yes, because it is immutable | No | Each method alone |
| Since | Java 1.0 | Java 5 | Java 1.0 |
| `equals` | Compares content | Compares identity | Compares identity |
| Good as map key | Yes | No | No |
| Use it for | Almost everything | Building text step by step | Old interfaces that require it |

| Method | Pattern is a regular expression | Replaces |
|---|---|---|
| `replace(a, b)` | No | All occurrences |
| `replaceAll(regex, b)` | Yes, and `$` and `\` are special in `b` | All matches |
| `replaceFirst(regex, b)` | Yes, and `$` and `\` are special in `b` | The first match |
| `split(regex)` | Yes | Nothing, it returns an array |

## Common mistakes

- **Comparing with `==`.** It compares objects, not text.
- **Ignoring the result.** `text.trim();` alone does nothing.
- **`+=` in a loop over many elements.** The time grows with the square of the number of parts.
- **`split(".")` or `split("|")`.** Both are special in regular expressions. Use `split("\\.")` or `Pattern.quote`.
- **Lost empty fields.** `"a,b,,".split(",")` has only two elements. Use `split(",", -1)`.
- **`new StringBuilder('a')`.** The `char` is converted to an `int` and becomes the capacity 97. The builder is empty.
- **`toLowerCase()` for technical text.** The result depends on the language of the system. Use `toLowerCase(Locale.ROOT)`.
- **`getBytes()` without a charset in code for Java 17 or older.** The result depends on the machine.

## Best practices

1. Compare with `equals`, or with `Objects.equals` if a value may be `null`.
2. Use `+` for simple expressions. It is readable and fast.
3. Use a `StringBuilder` in loops, and give it a capacity if you know the approximate length.
4. Use `String.join` for separators, not a manual check for the last element.
5. Always name the charset: `StandardCharsets.UTF_8`.
6. Prefer `strip()` and `isBlank()` (Java 11) to `trim()`, because they know Unicode spaces.
7. Return `String` from methods, not a `StringBuilder`.
8. Do not lock on strings. A literal is shared by the whole program.

## Production scenarios

### An export takes minutes instead of seconds

A job builds a text with `result += line` for 200,000 lines. A profiler shows most time in copying arrays, and the garbage collector is busy. A `StringBuilder` repairs the time. Writing directly to the output also repairs the memory.

### Names arrive as "MÃ¼ller"

The sender writes UTF-8, and the receiver reads the bytes as Latin-1 or Windows-1252. The two bytes of `ü` become two characters. Do not replace the wrong characters in the text. Find the place where bytes become text and name the right charset there.

### An outage because of one long text

A field for comments is not limited. One request sends 80 MB, and the server creates several copies while it trims, replaces and logs the text. Limit the size at the entrance, and do not log complete inputs.

## Quick revision

- `String` is immutable and `final`. Every changing method returns a new object.
- `==` compares references, `equals` compares content.
- Literals and constant expressions are in the pool, on the heap since Java 7.
- Since Java 9: `byte[]` with Latin-1 or UTF-16, and `+` uses `invokedynamic`.
- `+=` in a loop is O(n²). `StringBuilder` is O(n).
- Builder: 16 characters at the start, then old × 2 + 2.
- `StringBuilder` is not synchronized, `StringBuffer` is.
- `length()` counts UTF-16 units. Use `codePoints()` for characters outside the basic range.
- `split` takes a regular expression and drops empty parts at the end.
- Default charset is UTF-8 since Java 18.
