## Why is String immutable in Java?
id: why-immutable
level: basic
type: concept

### Short answer
Because strings are shared everywhere. Immutability makes it safe to share literals in the pool, to use strings in several threads without locks, and to use them as map keys. It is also important for security: a file name or class name cannot be changed after it was checked.

### Explanation
The four reasons are worth explaining with an example each:

- **Pool.** Two classes use the literal `"admin"`. If one could change it, the other would see the change.
- **Hash code.** A string stores its hash after the first calculation. This is correct only because the content cannot change.
- **Threads.** Immutable objects have no race conditions. The fields for the content are `final`, so other threads always see a complete string.
- **Security.** A method checks the path `/tmp/report` and then opens it. With changeable strings, another thread could exchange the path between both steps.

How is it achieved? The class is `final`, the array inside is private and never given out, and constructors copy the arrays they receive. `toCharArray()` returns a copy.

The price is garbage. Many small changes create many objects. For this case, Java offers `StringBuilder`.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        char[] letters = {'p', 'a', 'y'};
        String text = new String(letters);
        letters[0] = 'X';                        // the string has its own copy
        text.toCharArray()[0] = 'Y';             // this changes only another copy
        String upper = text.toUpperCase();
        System.out.println(text + " " + upper);
    }
}
```

```text
pay PAY
```

### Remember
- Sharing, hashing, threads and security are the four reasons.
- Methods such as `trim` and `replace` return a new string.
- Constructors and `toCharArray` make copies.

### Common wrong answers
- "Because the class is final." `final` only prevents subclasses. Private data without changing methods makes it immutable.
- "Because the variable cannot change." The variable can refer to another string. The object cannot change.

### Follow-ups
- **Can reflection change a string?** Not in current versions without special options. The module system blocks access to the private fields of `java.lang.String`.
- **Is the stored hash a problem for threads?** No. Two threads may calculate it twice, but they always get the same value.

## What is the difference between String, StringBuilder and StringBuffer?
id: string-vs-builder-vs-buffer
level: basic
type: concept

### Short answer
`String` is immutable, so every change gives a new object. `StringBuilder` can be changed and is made for building text step by step in one thread. `StringBuffer` has the same methods, but they are synchronized. I use `String` for values, `StringBuilder` for loops, and `StringBuffer` practically never.

### Explanation
`StringBuffer` is the older class from Java 1.0. In Java 5, `StringBuilder` was added as a replacement without locks. Both extend the same internal class, so their behavior is the same except for `synchronized`.

A builder is almost always a local variable. No other thread can see it, so locks bring nothing. If several threads really write a common text, single synchronized calls are usually not enough either, because the parts would be mixed.

Two details show experience:

- `StringBuilder` does not override `equals` and `hashCode`. Compare the results of `toString()`, or use `compareTo` (since Java 11).
- `String`, `StringBuilder` and `StringBuffer` all implement `CharSequence`. A method that only reads can accept this type.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        String s = "order";
        s.concat("-7");
        StringBuilder sb = new StringBuilder("order");
        sb.append("-7").insert(0, "#").reverse();
        System.out.println(s + " " + sb);

        StringBuilder x = new StringBuilder("a");
        StringBuilder y = new StringBuilder("a");
        System.out.println(x.equals(y) + " " + (x.compareTo(y) == 0) + " " + "a".contentEquals(x));
    }
}
```

```text
order 7-redro#
false true true
```

### Remember
- Value: `String`. Construction: `StringBuilder`. Old interfaces: `StringBuffer`.
- Changing methods of the builder return the same builder, so calls can be chained.
- Builders have no equality by content.

### Common wrong answers
- "StringBuffer is better because it is safe." The safety covers single calls only and is not needed for local variables.
- "Always use StringBuilder instead of +." In a single expression, `+` is just as good and easier to read.

### Follow-ups
- **Does any JDK class still need StringBuffer?** Some old interfaces such as `java.text.Format` use it. `Matcher.appendReplacement` accepts a `StringBuilder` since Java 9.
- **How do you empty a builder for reuse?** `setLength(0)`. The capacity stays, so a builder that was once huge keeps its memory.

## What is the difference between == and equals for strings?
id: string-equality
level: basic
type: concept

### Short answer
`==` checks whether two variables refer to the same object. `equals()` checks whether the texts have the same characters. Equal literals are often the same object, so `==` can seem correct. For text from a file, a request or a calculation, it is usually `false`. I always use `equals`.

### Explanation
The dangerous part is that `==` works sometimes. A unit test with literals passes, because both sides come from the pool. In production, the text is read from the network and is a new object.

`equals` is fast enough. It first checks for the same object. Then it compares the coder and the length, and only then the content. In most cases, unequal strings are recognized very early or have different lengths.

Useful variants:

- `"OPEN".equals(status)` avoids a `NullPointerException` if `status` is `null`. But it can also hide that the value is missing.
- `Objects.equals(a, b)` treats two `null` values as equal.
- `equalsIgnoreCase` compares without upper and lower case, independent of the language settings.
- For values from a fixed set, an enum is better. Then `==` is right and the compiler finds spelling mistakes.

### Example
```java run
import java.util.Objects;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        String expected = "open";
        String input = new Scanner("open").next();        // like text from a request
        System.out.println(expected == input);
        System.out.println(expected.equals(input));
        System.out.println("OPEN".equalsIgnoreCase(input) + " " + Objects.equals(null, input));
    }
}
```

```text
false
true
true false
```

### Remember
- `==` for identity, `equals` for content.
- Tests with literals do not find this mistake.
- Fixed values should be enums.

### Common wrong answers
- "`==` compares hash codes." It compares references only.
- "`==` works for strings because of the pool." Only for strings that are really in the pool.

### Follow-ups
- **Can two different strings have the same hash code?** Yes, for example `"FB"` and `"Ea"`. That is why a hash code never proves equality.
- **How should secret values be compared?** With `MessageDigest.isEqual`. It does not stop at the first difference, so the time does not reveal how much was correct.

## What are text blocks, and how do they handle spaces?
id: text-blocks
level: basic
type: concept

### Short answer
Text blocks are string literals over several lines, written between three double quotes. They are final since Java 15. The compiler removes the common indentation and the spaces at the end of each line. The result is a normal `String` and is treated like every other literal.

### Explanation
The common indentation is measured over all lines with content **and the line with the closing quotes**. So the position of the closing quotes decides how much space remains. If they stand directly behind the last character, the text has no line break at the end.

Rules that matter in practice:

- Line ends are always `\n`, also if the source file was saved on Windows. If a protocol needs `\r\n`, you must convert it.
- A `\` at the end of a line joins it with the next one.
- `\s` is a space and keeps the spaces before it.
- Double quotes need no escape, which makes JSON and HTML readable.

Text blocks have no placeholders. Use `formatted(...)`. String templates were a preview feature in Java 21 and 22 and were then removed. For SQL, use parameters of a `PreparedStatement` and never insert values into the text.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        String json = """
                {
                  "customer": "%s",
                  "note": "one \
                line"
                }""".formatted("Mia");
        System.out.println(json);
        String two = """
            a
            b
            """;
        System.out.println(two.length() + " " + two.equals("a\nb\n"));
    }
}
```

```text
{
  "customer": "Mia",
  "note": "one line"
}
4 true
```

### Remember
- The closing quotes take part in the calculation of the indentation.
- Line ends are always `\n`.
- `"""` must be followed by a line break.

### Common wrong answers
- "A text block is a special type." It is a `String`, also in the pool.
- "All spaces are kept exactly as in the source." Common indentation and spaces at the line end are removed.

### Follow-ups
- **How do you write three double quotes inside a text block?** Escape at least one of them: `\"""`.
- **How can the same indentation rule be applied at run time?** With `String.stripIndent()`, since Java 15.

## How does the string pool work, and where is it stored?
id: string-pool
level: intermediate
type: concept

### Short answer
The pool is a hash table inside the JVM with one string object for each content. Literals and constant expressions are added when they are first used. `intern()` looks up a content and adds it if it is missing. Since Java 7, the strings themselves are on the normal heap and can be collected.

### Explanation
The class file contains the text of a literal in its constant pool. When the code first uses it, the JVM looks into the string table and creates the object if necessary. All classes share this table, so the literal `"EUR"` in two different classes is the same object.

Until Java 6, the pooled strings were in the permanent generation. This area had a fixed size, and heavy use of `intern()` ended with `OutOfMemoryError: PermGen space`. Since Java 7 they are on the heap.

The table holds its entries weakly. A string that nothing else refers to can be collected. Literals normally live as long as the class that uses them.

The table starts with 65,536 buckets in current versions, and `-XX:StringTableSize` changes this start size. Current HotSpot versions can enlarge the table while the program runs. With `-XX:+PrintStringTableStatistics`, the JVM prints its state when it ends.

### Example
```java run
public class Main {
    static class Shop { static final String CURRENCY = "EUR"; }
    static class Bank { static String currency() { return "EUR"; } }

    public static void main(String[] args) {
        System.out.println(Shop.CURRENCY == Bank.currency());
        String built = new StringBuilder("RUE").reverse().toString();
        System.out.println(built == Bank.currency());
        System.out.println(built.intern() == Bank.currency());
    }
}
```

```text
true
false
true
```

### Remember
- One table for the whole JVM.
- On the heap since Java 7, and entries can be collected.
- Text that is built at run time is not in the pool.

### Common wrong answers
- "The pool is in the Metaspace." The strings are on the heap. Metaspace holds class data.
- "All strings are pooled automatically." Only literals, constant expressions and strings on which `intern()` was called.

### Follow-ups
- **Is the pool the same as the constant pool of a class?** No. The constant pool is a part of each class file. The string pool is one table at run time.
- **Why should you not lock on a literal?** Other code, even in a library, may use the same literal and therefore the same lock.

## Why is string concatenation in a loop slow?
id: concat-in-loop
level: intermediate
type: concept

### Short answer
Strings cannot grow. Each `+=` creates a new string and copies all characters collected so far. For n parts, the copied amount grows with n². A `StringBuilder` has spare room and copies only when it must grow, so the total work is proportional to the length of the text.

### Explanation
A calculation is convincing. Take 10,000 parts with 10 characters each. The final text has 100,000 characters. With `+=`, the program copies about 500 million characters in total. A builder copies the text only a small number of times.

The compiler does not repair this. It translates each expression on its own. One iteration of the loop is one expression, and the next one starts again with a complete string.

When does it matter? For five parts it does not. For a few thousand it does. A code review should not demand a builder for `"id=" + id`.

Good alternatives to a manual loop are `String.join(", ", names)` and `Collectors.joining(", ")`. They use suitable code inside and solve the problem of the last separator.

If the text goes to a file or a response anyway, write the parts directly to a `Writer`. Then the complete text is never in memory.

### Example
```java run
import java.util.List;

public class Main {
    static long copiedByPlus(int parts, int length) {
        long copied = 0;
        for (int i = 1; i <= parts; i++) copied += (long) i * length;   // whole text in every step
        return copied;
    }
    static long copiedByBuilder(int parts, int length) {
        long copied = 0, capacity = 16, size = 0;
        for (int i = 0; i < parts; i++) {
            if (size + length > capacity) {
                copied += size;
                capacity = Math.max(capacity * 2 + 2, size + length);
            }
            size += length;
            copied += length;
        }
        return copied;
    }

    public static void main(String[] args) {
        System.out.println(copiedByPlus(10_000, 10));
        System.out.println(copiedByBuilder(10_000, 10));
        System.out.println(String.join(", ", List.of("Mia", "Tom")));
    }
}
```

```text
500050000
247370
Mia, Tom
```

### Remember
- `+=` in a loop is O(n²).
- The compiler optimizes expressions, not loops.
- `String.join` and `Collectors.joining` are often the shortest solution.

### Common wrong answers
- "Since Java 9 this problem is solved." `invokedynamic` improves one expression. The loop still copies everything each time.
- "Create the builder inside the loop." Then nothing is gained. It must be created before the loop.

### Follow-ups
- **Is `sb.append(a + b)` in a loop bad?** It creates a short temporary string. `sb.append(a).append(b)` avoids it, but this matters only in very hot code.
- **Does parallel processing help?** `Collectors.joining` works with a parallel stream, but the combining step copies again. It rarely pays off.

## How does a StringBuilder grow, and when should you set the capacity?
id: builder-capacity
level: intermediate
type: concept

### Short answer
It starts with room for 16 characters, or 16 plus the length of the given text. When the room is not enough, it creates an array with twice the capacity plus 2, or larger if a single part needs more, and copies the content. Set the capacity if you can estimate a large final length.

### Explanation
Doubling makes the average cost of `append` constant. For a text with 1,000 characters, the builder grows from 16 to 34, 70, 142, 286, 574 and 1,150, so six times.

With `new StringBuilder(1_000)`, nothing is copied while building. The effect is small for a single text. It becomes measurable when a method is called millions of times or when texts have several megabytes. While growing, the old and the new array exist at the same time, so the peak memory is much higher than the text.

Two traps:

- `new StringBuilder('x')` selects the constructor with an `int` and creates an empty builder with capacity 120.
- A builder that is kept and reused for years holds the largest array it ever needed. `setLength(0)` does not shrink it. `trimToSize()` or a new builder does.

`toString()` copies again. A builder with 100 MB of text therefore needs memory for a second copy at the end.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        StringBuilder sb = new StringBuilder();
        int last = sb.capacity();
        StringBuilder steps = new StringBuilder().append(last);
        for (int i = 0; i < 1_000; i++) {
            sb.append('.');
            if (sb.capacity() != last) steps.append(" -> ").append(last = sb.capacity());
        }
        System.out.println(steps);
        System.out.println(new StringBuilder("order").capacity() + " " + new StringBuilder('x').length());
        sb.setLength(0);
        System.out.println(sb.length() + " " + sb.capacity());
    }
}
```

```text
16 -> 34 -> 70 -> 142 -> 286 -> 574 -> 1150
21 0
0 1150
```

### Remember
- 16 at the start, then old capacity × 2 + 2.
- A capacity is useful for large or very frequent texts.
- `setLength(0)` keeps the array.

### Common wrong answers
- "The capacity is the maximum length." It is only the current room. The builder grows when needed.
- "It grows by 50% like ArrayList." The builder doubles.

### Follow-ups
- **What is the maximum length?** An array cannot have more than about 2³¹ elements. A text with UTF-16 content reaches this limit at about half as many characters.
- **What does insert(0, x) cost?** O(n), because all characters move. To build a text from the back, append and call `reverse()` once at the end.

## Why should passwords be kept in a char array instead of a String?
id: password-char-array
level: intermediate
type: concept

### Short answer
A string cannot be erased. It stays in memory until the garbage collector removes it, and may appear in a heap dump. A `char[]` can be overwritten right after use. An array is also not printed by accident in a log. It reduces the risk but does not remove it.

### Explanation
The advice comes from the documentation of the Java cryptography classes. `Console.readPassword()`, `JPasswordField.getPassword()` and `PBEKeySpec` all work with `char[]` for this reason.

An honest answer also names the limits:

- The garbage collector moves objects. An old copy of the array may stay in memory for some time.
- In a web application, the password usually arrives as a string from the HTTP request or a JSON parser. Converting it to an array afterwards does not remove the first string.
- Whoever can read the memory of the process can often do worse things.

More important in practice: never log passwords, restrict access to heap dumps, and store only a hash made with a slow algorithm such as Argon2, bcrypt or PBKDF2. An encrypted or simply hashed password (SHA-256) is not enough.

The array should be cleared in a `finally` block, so that it is also erased after an error.

### Example
```java run
import java.util.Arrays;

public class Main {
    static boolean login(char[] password) {
        try {
            return password.length >= 12;                 // stands for the real check
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public static void main(String[] args) {
        char[] input = "correct horse".toCharArray();     // only for the demo: this literal is a String
        System.out.println(login(input));
        System.out.println(input[0] == '\0');
        System.out.println(("" + input).startsWith("[C@"));
    }
}
```

```text
true
true
true
```

### Remember
- An array can be erased, a string cannot.
- The benefit is a shorter time in memory, not full protection.
- Slow password hashes and clean logs matter more.

### Common wrong answers
- "A char array is encrypted." It is plain text in memory until you overwrite it.
- "Passwords as strings are stored in the pool." Only literals and interned strings are. The real problem is that strings cannot be erased.

### Follow-ups
- **Does String.valueOf(password) spoil the effect?** Yes. It creates a string that you cannot erase.
- **What about tokens and API keys?** The same idea applies. They usually exist as strings in libraries, so short lifetimes and rotation are more effective.

## How does the compiler translate string concatenation since Java 9?
id: concat-invokedynamic
level: advanced
type: concept

### Short answer
Before Java 9, `javac` generated a chain of `StringBuilder.append` calls. Since Java 9, it generates one `invokedynamic` instruction with a recipe that describes constants and arguments. At the first execution, `StringConcatFactory` links code for it. So the JDK can improve concatenation without compiling the program again.

### Explanation
The old way fixed one strategy in every class file. The JIT compiler had to recognize the pattern to optimize it, and the pattern was fragile.

With the new way (JEP 280), the class file contains only **what** should be joined. The run-time library knows the types, can calculate the exact length and the coder, creates one array of the right size and fills it. No growing and no additional copy are needed.

Consequences in practice:

- Code compiled for Java 8 keeps the old instructions, also on Java 25. Compiling again with a newer target is enough to change this.
- The first execution of each concatenation costs some linking time. For very short programs and fast starts, this can be visible. The option `-XDstringConcat=inline` of `javac` brings back the old translation. The JDK uses it for its own base module, because this code runs before `invokedynamic` is ready.
- Constant expressions never reach this step. The compiler joins them itself.

In a loop, each iteration is still one execution with a complete copy.

### Example
```java run
public class Main {
    static final String PREFIX = "order-";                 // constant

    static String key(int id, String country) {
        return PREFIX + id + "/" + country;                // one invokedynamic instruction
    }

    public static void main(String[] args) {
        System.out.println(key(7, "DE"));
        System.out.println(PREFIX + "x" == "order-x");     // joined by the compiler
    }
}
```

```text
order-7/DE
true
```

### Remember
- Java 8: `StringBuilder` in the class file. Java 9 and later: `invokedynamic`.
- The strategy is chosen by the JDK at run time.
- `javap -c` shows the difference.

### Common wrong answers
- "`+` always creates a StringBuilder." This describes Java 5 to 8.
- "A manual StringBuilder in one expression is faster." The JDK already knows the types and the exact length, so there is normally nothing to gain, and the code is harder to read.

### Follow-ups
- **What happens with null?** It is converted to the text `null`. Concatenation itself never throws a `NullPointerException`.
- **Was there a change in the order of evaluation?** Yes. Since Java 19, each argument is converted to text immediately, from left to right. Before, a changeable argument could be converted too late.

## What are compact strings, and what do they change?
id: compact-strings
level: advanced
type: concept

### Short answer
Since Java 9, a string stores its characters in a `byte[]` and not in a `char[]`. If all characters are in Latin-1, each needs one byte. Otherwise every character of this string takes two bytes. The public methods did not change. Applications with much western text need noticeably less heap.

### Explanation
Many applications hold mostly ASCII text: names of fields, URLs, JSON, numbers. With `char[]`, half of these bytes were zero. JEP 254 removed this waste. Besides memory, it also reduces the work of the garbage collector and uses the processor caches better.

A field named `coder` says which form is used. The decision applies to the **whole string**. A text with 10,000 letters and one `€` needs about 20,000 bytes, because `€` (U+20AC) is outside Latin-1. The letters `ä`, `é` and `ñ` are inside.

Java always uses the short form if it is possible. So two equal strings always have the same coder, and `equals` can compare the coder first.

A size estimate for a 64-bit JVM with compressed references: the `String` object has 24 bytes. The array has a header of 16 bytes and its content, rounded up to 8. The text `hello` therefore needs 24 + 24 = 48 bytes. For many short strings, the overhead is larger than the text.

The option `-XX:-CompactStrings` turns the feature off. This can help only in applications that work almost completely with non-Latin text, and should be measured.

### Example
```java run
import java.nio.charset.StandardCharsets;

public class Main {
    static int contentBytes(String s) {              // the same rule that the JDK uses
        boolean latin1 = s.chars().allMatch(c -> c <= 0xFF);
        return latin1 ? s.length() : 2 * s.length();
    }

    public static void main(String[] args) {
        String price = "price 100";
        System.out.println(contentBytes(price) + " " + contentBytes(price + "\u20AC"));
        System.out.println(contentBytes("M\u00FCller"));
        System.out.println("M\u00FCller".getBytes(StandardCharsets.UTF_8).length);
    }
}
```

```text
9 20
6
7
```

### Remember
- One byte for each character if everything is Latin-1, otherwise two for all.
- It is not UTF-8. `Müller` needs 6 bytes here and 7 in UTF-8.
- `length()` and `charAt()` work as before.

### Common wrong answers
- "Java strings are stored as UTF-8 now." They are Latin-1 or UTF-16 inside.
- "Only the special characters take two bytes." The whole string changes to two bytes for each character.

### Follow-ups
- **Why not UTF-8 inside?** Its characters have different lengths, so `charAt(i)` would need to search from the start.
- **What happens when a builder with Latin-1 text receives an emoji?** It converts its complete content to UTF-16 once and continues.

## Why does length() of an emoji return 2, and how do you count characters correctly?
id: code-points
level: advanced
type: concept

### Short answer
`length()` counts UTF-16 units. Characters above U+FFFF, such as most emoji, need two units, a surrogate pair. `codePointCount` or `codePoints()` counts Unicode characters. For symbols as a user sees them, I need grapheme clusters, for example with the regular expression `\X`.

### Explanation
When Java was designed, Unicode was expected to fit into 16 bits. Later it became larger, and Java 5 added code points as `int` values.

There are three levels, and the right one depends on the question:

- **UTF-16 units:** positions for `charAt` and `substring`. Fast, but `substring` can cut a pair in half and leave an invalid character.
- **Code points:** right for checking letters or digits, with `Character.isLetter(int)`.
- **Grapheme clusters:** right for "at most 20 symbols" in a user interface or for moving the cursor. A family emoji consists of several emoji with invisible joiners. An `é` may be one code point or two.

A fourth measure is important for databases and protocols: **bytes** in UTF-8. A column with 100 bytes cannot hold 100 emoji, because each needs at least four bytes.

Text with accents should be brought into one form before comparing or storing. `Normalizer.normalize(text, Normalizer.Form.NFC)` joins letter and accent where possible.

### Example
```java run
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

public class Main {
    static void show(String name, String s) {
        long symbols = Pattern.compile("\\X").matcher(s).results().count();
        System.out.println(name + ": " + s.length() + " " + s.codePointCount(0, s.length()) + " " + symbols
                + " " + s.getBytes(StandardCharsets.UTF_8).length);
    }

    public static void main(String[] args) {
        show("letter", "a");
        show("smile", "\uD83D\uDE00");
        show("e + accent", "e\u0301");
        show("family", "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67");
    }
}
```

```text
letter: 1 1 1 1
smile: 2 1 1 4
e + accent: 2 2 1 3
family: 8 5 1 18
```

### Remember
- Units, code points, visible symbols and bytes are four different counts.
- `substring` can destroy a surrogate pair.
- Use `offsetByCodePoints` to find a safe position.

### Common wrong answers
- "A char is a character." It is a UTF-16 unit and can be half of a character.
- "Code points are what the user sees." Accents, flags and family emoji consist of several code points.

### Follow-ups
- **How do you shorten a text safely to 20 code points?** `s.substring(0, s.offsetByCodePoints(0, 20))`, after checking that it has at least 20.
- **Does StringBuilder.reverse() handle emoji?** It keeps surrogate pairs together. Combined symbols and accents are still broken.

## How many objects does new String("abc") create?
id: new-string-objects
level: intermediate
type: tricky

### Short answer
One or two string objects. `new` always creates one. The literal `"abc"` needs an object in the pool, which is created only if it does not exist yet. So the first execution can create two, and every later one creates exactly one.

### Explanation
The interviewer wants to see that you separate the literal from the constructor call.

1. When the code first uses the literal, the JVM looks into the pool and creates the string if it is missing.
2. `new String(...)` creates a further object with its own identity. Both can share the internal array, because it never changes. The JDK really does this for `new String(String)`.

So `new String("abc") == "abc"` is always `false`, and `equals` is `true`.

There is almost no reason to call this constructor. Old code used it after `substring`. Until Java 7 update 6, `substring` shared the array of the original. A tiny part could keep a huge text in memory, and `new String(part)` made a real copy. Since then, `substring` copies the characters, and the trick is no longer needed.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        String literal = "abc";
        String first = new String("abc");
        String second = new String("abc");
        System.out.println((literal == first) + " " + (first == second));
        System.out.println(literal == first.intern());
        System.out.println(literal.equals(first) && first.equals(second));
    }
}
```

```text
false false
true
true
```

### Remember
- `new` always gives a new object.
- The literal is in the pool once.
- `new String("...")` is useless in normal code.

### Common wrong answers
- "Always two." Only if the literal was not in the pool before.
- "One, because Java finds the existing string." `new` never returns an existing object.

### Follow-ups
- **How many does `String s = "a" + "b" + "c"` create?** At most one, `abc`. The compiler joins the constants, and `a` or `ab` never exist at run time.
- **What does substring cost today?** Time and memory for the copied part. `substring(0, length())` returns the same object.

## Is code with a StringBuffer automatically safe for several threads?
id: stringbuffer-thread-safety
level: advanced
type: tricky

### Short answer
No. Every single method of `StringBuffer` is synchronized, but a sequence of calls is not. Another thread can write between two `append` calls, so lines get mixed. For a check followed by a change, I need my own lock around both, or a better design in which each thread builds its own text.

### Explanation
A class is often called "thread-safe" when each method is atomic. The invariants of **your** code usually need several calls:

- `buffer.append(name).append('=').append(value)` consists of three separate calls. Two threads can produce `a=b=12`.
- `if (buffer.length() > 0) buffer.setLength(buffer.length() - 1)` can fail, because the length may change in between.

You can put `synchronized (buffer) { ... }` around the sequence. This works, because the methods of `StringBuffer` use the lock of the object itself. But then a `StringBuilder` with your own lock does the same.

Better designs avoid the shared text. Each thread creates a complete line as a `String` and gives it to a queue or to a logger. One consumer writes the lines.

With a `StringBuilder`, sharing is worse. Parts can be lost, the content can be damaged, and an `ArrayIndexOutOfBoundsException` is possible.

### Example
```java run
public class Main {
    public static void main(String[] args) throws InterruptedException {
        StringBuffer log = new StringBuffer();
        Runnable writer = () -> {
            for (int i = 0; i < 5_000; i++) {
                synchronized (log) {                      // makes the two calls one unit
                    log.append('[').append(']');
                }
            }
        };
        Thread a = new Thread(writer), b = new Thread(writer);
        a.start(); b.start();
        a.join(); b.join();
        System.out.println(log.length() + " " + log.toString().replace("[]", "").isEmpty());
    }
}
```

```text
20000 true
```

### Remember
- Atomic methods do not make a sequence atomic.
- Shared text is usually a design problem.
- Local builders need no protection.

### Common wrong answers
- "StringBuffer solves all thread problems with text." It protects its own state, not the order of your parts.
- "Use StringBuffer in every web application, because it has many threads." A local variable is used by one thread only.

### Follow-ups
- **Without the synchronized block, what would still be guaranteed?** The length of 20,000. No character is lost, but the brackets may be mixed.
- **Which other classes have the same trap?** `Vector`, `Collections.synchronizedList` and `ConcurrentHashMap` with `get` followed by `put`.

## Why can toLowerCase break a program on a Turkish system?
id: turkish-locale
level: intermediate
type: tricky

### Short answer
`toLowerCase()` without an argument uses the default locale. In Turkish, the capital `I` becomes `ı` without a dot, and the small `i` becomes `İ` with a dot. So `"TITLE".toLowerCase()` is not `"title"`. For technical text, I use `toLowerCase(Locale.ROOT)` or `equalsIgnoreCase`.

### Explanation
This error appears with keys, file extensions, HTTP headers and enum names. The program works on all machines of the developers and fails for one customer, because the default locale comes from the system.

A typical line is `Status.valueOf(input.toUpperCase())`. With the input `paid`, the result in Turkish is `PAİD`, and `valueOf` throws an `IllegalArgumentException`.

The rule is simple. Ask for whom the text is:

- **For machines:** always `Locale.ROOT`.
- **For people:** the locale of the user, given explicitly, not the default of the server.

The same applies to `String.format("%.2f", x)`, which prints a comma in German, and to date formats.

Case conversion has another surprise: the length can change. `"ß".toUpperCase()` gives `"SS"`. A comparison that converts both sides to upper case is therefore not the same as `equalsIgnoreCase`, which compares character by character.

### Example
```java run
import java.util.Locale;

public class Main {
    public static void main(String[] args) {
        Locale turkish = Locale.forLanguageTag("tr");
        String key = "TITLE";
        System.out.println(key.toLowerCase(turkish).equals("title"));
        System.out.println(key.toLowerCase(Locale.ROOT).equals("title"));
        System.out.println(key.equalsIgnoreCase("title"));
        System.out.println("stra\u00DFe".toUpperCase(Locale.ROOT));
        System.out.println(String.format(Locale.GERMANY, "%.2f", 1.5));
    }
}
```

```text
false
true
true
STRASSE
1,50
```

### Remember
- Machines: `Locale.ROOT`. People: their own locale.
- Default locale, default time zone and default charset are hidden inputs.
- Upper case can change the length of a text.

### Common wrong answers
- "Java strings do not depend on the language." Several methods use the default locale if you give none.
- "Set the default locale in main." This also changes the behavior of all libraries and of texts for users.

### Follow-ups
- **How do you test for this?** Run the tests once with `-Duser.language=tr`.
- **How do you sort names correctly for a language?** With `Collator.getInstance(locale)`. The natural order of strings compares UTF-16 values, so `Z` comes before `a`.

## What does this program print? Constants and == with strings
id: output-string-constants
level: intermediate
type: output

```java
public class Main {
    static final String A = "pay";
    static final String B = new String("pay").trim();

    public static void main(String[] args) {
        String full = "payment";
        final String c = "pay";
        String d = "pay";
        System.out.println(full == A + "ment");
        System.out.println(full == B + "ment");
        System.out.println(full == c + "ment");
        System.out.println(full == d + "ment");
        System.out.println(full == (d + "ment").intern());
        System.out.println("same: " + full == "same: payment");
    }
}
```

### Short answer
It prints `true`, `false`, `true`, `false`, `true` and `false`. `A` and the final local variable `c` are compile-time constants, so the compiler joins them. `B` and `d` are not. The last line first joins the text and then compares two different objects, so it prints only `false`.

### Explanation
A **constant variable** needs three things: it is `final`, it has a primitive type or `String`, and its value is a constant expression.

- `A`: all three are true. `A + "ment"` becomes the literal `"payment"`.
- `B`: `final`, but the value comes from method calls at run time.
- `c`: a local `final` variable can be a constant too.
- `d`: never changed, so it is "effectively final". This is not enough for a constant. The word `final` really makes a difference here.

The last line is a trap with operator order. `+` is evaluated before `==`. The expression means `("same: " + full) == "same: payment"`. The variable `full` is not final, so the left side is created at run time.

This is a good example for the rule: do not reason about `==` in real code, use `equals`.

### Example
```java run
public class Main {
    static final String A = "pay";
    static final String B = new String("pay").trim();

    public static void main(String[] args) {
        String full = "payment";
        final String c = "pay";
        String d = "pay";
        System.out.println(full == A + "ment");
        System.out.println(full == B + "ment");
        System.out.println(full == c + "ment");
        System.out.println(full == d + "ment");
        System.out.println(full == (d + "ment").intern());
        System.out.println("same: " + full == "same: payment");
    }
}
```

```text
true
false
true
false
true
false
```

### Remember
- Constant = `final`, primitive or `String`, and a constant expression.
- Effectively final variables are not constants.
- `+` comes before `==`.

### Common wrong answers
- "The fourth line is true, because d never changes." The compiler uses only declared `final` variables as constants.
- "The last line prints `same: true`." The comparison is made after the texts have been joined.

### Follow-ups
- **Why does it matter that A is a constant for other classes?** Its value is copied into them. If `A` changes, these classes must be compiled again.
- **Can constants be used in a switch?** Yes. `case` labels for strings must be constant expressions, so `A` is allowed and `B` is not.

## What does this program print? Splitting text
id: output-split
level: intermediate
type: output

```java
import java.util.Arrays;

public class Main {
    static void show(String text, String regex) {
        String[] parts = text.split(regex);
        System.out.println(parts.length + " " + Arrays.toString(parts));
    }

    public static void main(String[] args) {
        show("a,b,,", ",");
        show(",a", ",");
        show("", ",");
        show(",", ",");
        show("10.5", ".");
        show("a|b", "|");
        System.out.println("a,b,,".split(",", -1).length);
    }
}
```

### Short answer
It prints `2 [a, b]`, `2 [, a]`, `1 []`, `0 []`, `0 []`, `3 [a, |, b]` and `4`. Empty parts at the end are removed, but not at the start. The dot and the bar have a special meaning, because the argument is a regular expression.

### Explanation
Line by line:

1. `"a,b,,"` gives `a`, `b` and two empty parts. Empty parts at the **end** are dropped.
2. An empty part at the start stays.
3. If the separator is not found, the result is an array with the original text. Here this is one empty string. It is printed as `[]`, but the length is 1.
4. `","` gives two empty parts. Both are at the end, so nothing remains.
5. `.` matches every character. All parts are empty and are dropped.
6. `|` means "empty or empty" and matches between all characters.
7. A negative limit keeps all parts: `a`, `b` and two empty texts.

Line 1 is the most expensive mistake in practice. A CSV line with empty last fields has fewer columns than expected, and `parts[3]` throws an `ArrayIndexOutOfBoundsException` only for some data.

For a fixed separator, use `Pattern.quote(separator)`. For real CSV files, use a parser, because fields may contain quotes and separators.

### Example
```java run
import java.util.Arrays;

public class Main {
    static void show(String text, String regex) {
        String[] parts = text.split(regex);
        System.out.println(parts.length + " " + Arrays.toString(parts));
    }

    public static void main(String[] args) {
        show("a,b,,", ",");
        show(",a", ",");
        show("", ",");
        show(",", ",");
        show("10.5", ".");
        show("a|b", "|");
        System.out.println("a,b,,".split(",", -1).length);
    }
}
```

```text
2 [a, b]
2 [, a]
1 []
0 []
0 []
3 [a, |, b]
4
```

### Remember
- `split(regex, -1)` keeps all fields.
- Escape `.`, `|`, `*`, `+`, `$`, `^`, `?`, brackets and `\`.
- Splitting an empty text gives one empty part.

### Common wrong answers
- "`"10.5".split(".")` gives 10 and 5." The dot must be escaped: `split("\\.")`.
- "`"".split(",")` has length 0." It has length 1.

### Follow-ups
- **Is a compiled Pattern faster?** For a single normal character, `split` has a fast way without a regular expression. For other expressions in hot code, keep a `static final Pattern`.
- **How do you keep the separators?** With `splitWithDelimiters`, since Java 21.

## What does this program print? A builder and a string as parameters
id: output-builder-parameter
level: basic
type: output

```java
public class Main {
    static void addTax(String text, StringBuilder builder) {
        text += " + tax";
        text.toUpperCase();
        builder.append(" + tax");
        builder = new StringBuilder("replaced");
        builder.append("!");
    }

    public static void main(String[] args) {
        String text = "price";
        StringBuilder builder = new StringBuilder("price");
        StringBuilder same = builder;
        addTax(text, builder);
        same.insert(0, "total ");
        System.out.println(text);
        System.out.println(builder);
        System.out.println(builder == same);
    }
}
```

### Short answer
It prints `price`, then `total price + tax`, then `true`. The string cannot be changed, and assigning the parameter affects only the method. The builder is one shared object, so `append` and `insert` are visible to everybody. The new builder in the method stays local.

### Explanation
Java always passes parameters **by value**. For objects, this value is the reference. The method receives its own copy of the reference to the same object.

- `text += " + tax"` creates a new string and stores it in the local parameter.
- `text.toUpperCase()` creates another string that nobody keeps.
- `builder.append(...)` follows the reference and changes the common object.
- `builder = new ...` changes only the local copy of the reference. From here on, the method works with a different object.

`same` and `builder` in `main` refer to one object. Therefore `insert` through `same` is visible through `builder`.

The practical lesson: a method that receives a builder can change it, and the signature does not say so. Private helper methods may do this. For public methods, return a `String`.

### Example
```java run
public class Main {
    static void addTax(String text, StringBuilder builder) {
        text += " + tax";
        text.toUpperCase();
        builder.append(" + tax");
        builder = new StringBuilder("replaced");
        builder.append("!");
    }

    public static void main(String[] args) {
        String text = "price";
        StringBuilder builder = new StringBuilder("price");
        StringBuilder same = builder;
        addTax(text, builder);
        same.insert(0, "total ");
        System.out.println(text);
        System.out.println(builder);
        System.out.println(builder == same);
    }
}
```

```text
price
total price + tax
true
```

### Remember
- Java copies the reference, not the object.
- Assigning a parameter has no effect outside.
- Changing the object has an effect outside.

### Common wrong answers
- "Objects are passed by reference, so builder is replaced." Then the output would be `replaced!`. The reference is passed by value.
- "The string changes, because it is an object too." No method can change a string.

### Follow-ups
- **How can a method give back a changed string?** By returning it: `text = addTax(text)`.
- **Would a final parameter help?** It prevents the new assignment in the method, but `append` is still possible.

## What does this program print? Mixing numbers, characters and strings
id: output-concat-order
level: intermediate
type: output

```java
public class Main {
    public static void main(String[] args) {
        System.out.println(1 + 2 + "3" + 4 + 5);
        System.out.println('a' + 'b' + "c");
        System.out.println("" + 'a' + 'b');
        System.out.println('a' + 1);
        System.out.println(new StringBuilder("x").append('a' + 1).append((char) ('a' + 1)));
        String missing = null;
        System.out.println(missing + "!" + (missing + "").length());
        char[] letters = {'o', 'k'};
        System.out.println(letters);
    }
}
```

### Short answer
It prints `3345`, `195c`, `ab`, `98`, `x98b`, `null!4` and `ok`. Java evaluates `+` from left to right. Numbers and characters are added until a string takes part. After that, everything is joined as text.

### Explanation
- `1 + 2` is 3. Then the string takes part, and 4 and 5 are added as text.
- `'a' + 'b'` is an addition of two numbers, 97 + 98 = 195.
- With an empty string at the start, both characters are treated as text.
- `'a' + 1` has the type `int`. Only the cast back to `char` gives `b`. `append` has different overloads for `int` and `char`, so the type decides the output.
- `null` becomes the text `null` with four characters.
- `println(char[])` is a special overload that prints the characters. `"" + letters` would print a type and hash code, such as `[C@...`.

A typical error in real code is `"Total: " + a + b` with two numbers. For 5 and 7 it shows `Total: 57`. Brackets repair it: `"Total: " + (a + b)`.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        System.out.println(1 + 2 + "3" + 4 + 5);
        System.out.println('a' + 'b' + "c");
        System.out.println("" + 'a' + 'b');
        System.out.println('a' + 1);
        System.out.println(new StringBuilder("x").append('a' + 1).append((char) ('a' + 1)));
        String missing = null;
        System.out.println(missing + "!" + (missing + "").length());
        char[] letters = {'o', 'k'};
        System.out.println(letters);
    }
}
```

```text
3345
195c
ab
98
x98b
null!4
ok
```

### Remember
- Left to right. The first string changes the meaning of all following `+`.
- `char` is a number type in calculations.
- Put calculations inside a text in brackets.

### Common wrong answers
- "`'a' + 'b' + "c"` is abc." The first `+` adds two numbers.
- "`null + "!"` throws a NullPointerException." Concatenation converts `null` to text.

### Follow-ups
- **What is the type of `c += 1` for a char c?** The result is a `char`, because compound assignment contains a hidden cast. `c = c + 1` does not compile for a variable `c`.
- **Why does String.valueOf(null) fail?** The compiler selects the overload with `char[]`, which throws a `NullPointerException`.

## A heap dump shows millions of equal strings. What do you do?
id: scenario-duplicate-strings
level: advanced
type: scenario

A service loads 20 million product records into memory. A heap dump shows that strings and their byte arrays use most of the heap. The texts are mostly currencies, countries and category names, which repeat all the time. The team proposes `intern()` everywhere. What do you think?

### Short answer
First I would measure which fields repeat. For a small, fixed set of values, enums are the best solution. For other repeated values, I would use my own map while loading, so that equal texts share one object. As a quick step without code changes, string deduplication of the garbage collector helps. I would use `intern()` only with care.

### Explanation
**Compare the options:**

| Option | Shares | Cost |
|---|---|---|
| Enum | The whole object | Values must be known when compiling |
| Own map while loading | The whole object | A lookup for each value, and the map can be dropped afterwards |
| `intern()` | The whole object | A global table that is shared with everything in the JVM |
| `-XX:+UseStringDeduplication` | Only the internal array | Some work in the background, the `String` objects remain |

String deduplication was introduced for the G1 collector in Java 8 update 20. Since Java 18, the Serial, Parallel and ZGC collectors support it too. It is turned off by default. For short texts, the effect is limited, because the 24 bytes of each `String` object stay.

**Why not `intern()` everywhere?** Every call searches a global table, and every new value adds an entry. The garbage collector must also look after these entries. Values such as order numbers do not repeat, so interning them costs time and memory and saves nothing.

**Also ask the bigger question:** must all 20 million records be in memory? A compact form with an `int` index for each category, or a cache with a limit, may save much more.

Measure again after the change, with the same data.

### Example
```java run
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

public class Main {
    static final class Sharing {                         // lives only while loading
        private final Map<String, String> known = new HashMap<>();
        String share(String s) { return known.computeIfAbsent(s, k -> k); }
    }

    public static void main(String[] args) {
        String[] input = {"EUR", "USD", "EUR", "EUR", "USD"};
        var before = new IdentityHashMap<String, Boolean>();
        var after = new IdentityHashMap<String, Boolean>();
        Sharing sharing = new Sharing();
        for (String s : input) {
            String loaded = new String(s);               // like a value from a file
            before.put(loaded, true);
            after.put(sharing.share(loaded), true);
        }
        System.out.println(before.size() + " objects before, " + after.size() + " after");
    }
}
```

```text
5 objects before, 2 after
```

### Remember
- Measure which values repeat before you choose a solution.
- Deduplication by the collector shares arrays, not `String` objects.
- Do not intern values that are mostly unique.

### Common wrong answers
- "Give the JVM more heap." This moves the limit and makes the problem more expensive.
- "Java already shares all equal strings." Only literals are shared automatically.

### Follow-ups
- **How do you find duplicates in a heap dump?** Tools such as Eclipse Memory Analyzer can group strings by value.
- **Is a memory leak possible with your own map?** Yes, if it is static and unlimited. Let it live only during loading.

## Customer names arrive with wrong characters such as MÃ¼ller. How do you find the cause?
id: scenario-wrong-encoding
level: intermediate
type: scenario

A new interface receives customer data from a partner. `Müller` is stored as `MÃ¼ller`. On the laptop of the developer everything works, on the server it does not. The server runs Java 11 and the laptop Java 21. What is your analysis?

### Short answer
The text was written as UTF-8 and read with a different charset, such as Latin-1. Somewhere, code converts bytes to text without naming the charset. Before Java 18, the default came from the operating system. Since Java 18, it is always UTF-8. This explains the difference between the two machines.

### Explanation
**Read the pattern.** The wrong characters tell the story. `Ã¼` for `ü` means UTF-8 bytes were read as Latin-1 or Windows-1252. A `�` means bytes were not valid in the expected charset, or information was already lost. A `?` often means that text was written to a charset without this character.

**Follow the path.** At every step, look at the raw bytes and not at the picture on the screen: HTTP body, file, database, log. In UTF-8, `ü` is `C3 BC`. The first step with wrong bytes or wrong text contains the error.

**Search the code** for conversions without a charset: `new String(bytes)`, `getBytes()`, `new FileReader(file)`, `new InputStreamReader(in)`, `new Scanner(in)`. Note that `Files.readString` and `Files.newBufferedReader` have always used UTF-8.

**Repair** by naming `StandardCharsets.UTF_8` everywhere, or the charset from the `Content-Type` header. On Java 11, `-Dfile.encoding=UTF-8` is widely used as a quick help, but code should not depend on it.

**Stored data** must be corrected as well. As long as nothing was lost, the way can be reversed, as the example shows. Do this once in a controlled way, and only for affected rows.

### Example
```java run
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public class Main {
    public static void main(String[] args) {
        String name = "M\u00FCller";
        byte[] sent = name.getBytes(StandardCharsets.UTF_8);
        System.out.println(HexFormat.ofDelimiter(" ").formatHex(sent));

        String wrong = new String(sent, StandardCharsets.ISO_8859_1);
        System.out.println(wrong + " " + wrong.length());

        String repaired = new String(wrong.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8);
        System.out.println(repaired.equals(name));
    }
}
```

```text
4d c3 bc 6c 6c 65 72
MÃ¼ller 7
true
```

### Remember
- A charset is needed whenever bytes become text or text becomes bytes.
- Look at the bytes, not at the display.
- The default charset is UTF-8 since Java 18 (JEP 400).

### Common wrong answers
- "Replace `Ã¼` with `ü` in the text." This hides one symptom and fails for the next character.
- "Java strings have the wrong encoding." A string has no wrong encoding. The mistake happens at the conversion.

### Follow-ups
- **Why can the repair fail?** If invalid bytes were replaced by `�`, the original bytes are gone.
- **Which charset does System.out use?** Since Java 19 it follows `stdout.encoding`, which comes from the terminal. It can differ from the default charset.

## Build a CSV line with correct quotes
id: coding-csv-line
level: intermediate
type: coding

Write a method that creates one CSV line from a list of values. The rules are:

- Values are separated by a comma.
- A value that contains a comma, a double quote or a line break is put into double quotes.
- A double quote inside such a value is doubled.
- `null` becomes an empty field.

Examples:

- `[7, Miller, Tom]` with the second value `Miller, Tom` gives `7,"Miller, Tom"`
- `6" pipe` gives `"6"" pipe"`
- `[a, null, b]` gives `a,,b`

### Short answer
I go through the values with a `StringBuilder`. Before every value except the first one, I append a comma. If a value has a special character, I write quotes around it and double the inner quotes. The time and the memory are proportional to the length of the output.

### Explanation
The builder is passed to the helper method, so no temporary strings are created for each field. For a normal application, `Collectors.joining(",")` with a method `escape(String)` would be just as good and shorter. Explain this choice.

`StringJoiner` or `joining` removes the need for the comma logic. In the manual version, the check `i > 0` is safer than deleting the last comma at the end. That fails for an empty list.

A subtle point is an empty line. A list with one empty value and an empty list both give an empty text. If the difference matters, write `""` for an empty value.

When the file will be opened in a spreadsheet, there is also a security topic. A value that starts with `=` can be executed as a formula. Values from users should be checked for this.

### Solution
```java run
import java.util.Arrays;
import java.util.List;

public class Main {
    static String csvLine(List<String> values) {
        StringBuilder out = new StringBuilder(values.size() * 16);
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) out.append(',');
            appendField(out, values.get(i));
        }
        return out.toString();
    }

    private static void appendField(StringBuilder out, String value) {
        if (value == null) return;
        if (value.chars().noneMatch(c -> c == ',' || c == '"' || c == '\n' || c == '\r')) {
            out.append(value);
            return;
        }
        out.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"') out.append('"');
            out.append(c);
        }
        out.append('"');
    }

    public static void main(String[] args) {
        System.out.println(csvLine(List.of("7", "Miller, Tom")));
        System.out.println(csvLine(List.of("6\" pipe", "2.50")));
        System.out.println(csvLine(Arrays.asList("a", null, "b")));
        System.out.println("[" + csvLine(List.of()) + "]");
    }
}
```

```text
7,"Miller, Tom"
"6"" pipe",2.50
a,,b
[]
```

### Remember
- Write the separator before each element except the first one.
- Pass the builder to helper methods inside a class.
- Use a library for reading CSV. Writing is much easier than reading.

### Common wrong answers
- "`String.join(\",\", values)` is enough." It breaks as soon as a value contains a comma, and it writes `null` as text.
- "Put a backslash before quotes." The usual CSV rule (RFC 4180) doubles the quote.

### Follow-ups
- **Is it safe here to work with char and emoji?** Yes. All special characters are single units and never appear inside a surrogate pair.
- **How do you write a million lines?** Append each line to a `BufferedWriter`, so that only one line is in memory.

## Reverse a text without breaking emoji and accents
id: coding-reverse-graphemes
level: advanced
type: coding

Reverse a text so that every visible symbol stays complete. Compare your solution with the simple approaches.

- `abc` gives `cba`
- `a😀b` gives `b😀a`
- `e` + accent + `x` gives `x` + `e` + accent. The accent must stay on the `e`.
- The empty text gives the empty text.

First explain what "character" means in this task.

### Short answer
Reversing `char` values destroys emoji. `StringBuilder.reverse()` keeps surrogate pairs together, but moves accents to the wrong letter. A correct solution splits the text into grapheme clusters, which are the visible symbols, and joins them in reverse order. The regular expression `\X` matches one cluster.

### Explanation
There are three levels of quality:

1. **Loop over `charAt`.** Right only for simple text.
2. **`new StringBuilder(s).reverse()`.** Treats surrogate pairs correctly. Enough for most interviews, if you name the limit.
3. **Grapheme clusters.** Right for accents, flags and combined emoji.

`Matcher.results()` (Java 9) gives a stream of matches. I collect the clusters in a list and then append them from the end. This takes O(n) time and memory.

`\X` exists since Java 9. Its rules follow the Unicode version of the JDK, so very new emoji may be split on an old Java version. An alternative is `BreakIterator.getCharacterInstance()`, which follows the grapheme cluster rules since Java 20.

A remark that interviewers like: reversing text has almost no use in business code. But the same thinking is needed for shortening names or limiting comments.

### Solution
```java run
import java.util.List;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

public class Main {
    private static final Pattern SYMBOL = Pattern.compile("\\X");

    static String reverse(String text) {
        List<String> symbols = SYMBOL.matcher(text).results().map(MatchResult::group).toList();
        StringBuilder out = new StringBuilder(text.length());
        for (int i = symbols.size() - 1; i >= 0; i--) out.append(symbols.get(i));
        return out.toString();
    }

    public static void main(String[] args) {
        String smile = "a\uD83D\uDE00b";
        String accent = "e\u0301x";
        System.out.println(reverse("abc") + " " + reverse(smile) + " [" + reverse("") + "]");
        System.out.println(reverse(accent).equals("xe\u0301"));
        System.out.println(new StringBuilder(accent).reverse().toString().equals("x\u0301e"));
    }
}
```

```text
cba b😀a []
true
true
```

### Remember
- Ask what "character" means before you write code.
- `StringBuilder.reverse()` handles surrogate pairs, not combined symbols.
- `\X` matches one visible symbol.

### Common wrong answers
- "Swap the elements of toCharArray()." This splits surrogate pairs and creates invalid text.
- "codePoints() solves everything." It keeps emoji together, but separates accents from their letters.

### Follow-ups
- **Can you avoid the problem with normalization?** Partly. The form NFC joins letter and accent if a combined character exists. This is not the case for all combinations.
- **How do you check for a palindrome in such text?** Split into the same clusters and compare the list from both ends.
