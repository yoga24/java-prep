---
title: Modern Java features
day: X2
minutes: 60
summary: Explain what each long-term release from Java 8 to 25 added, use the new language features well, and plan a migration from Java 8.
---
## In simple words

Java gets a new version every six months, in March and September. Most companies do not follow each one. They use the versions with **long-term support** (LTS): 8, 11, 17, 21 and 25. These receive updates for years.

Think of a tool box. Each version adds some tools, and old ones stay usable. Your Java 8 code normally still works, but newer tools do the same work with less effort and fewer mistakes.

Most language features since Java 8 follow one idea: **say what you mean, and let the compiler do the rest**.

1. You want to pass behavior? Write a lambda.
2. You want a multi-line text? Write a text block.
3. You want a type with a fixed list of subtypes? Write `sealed`.
4. You want to look at the shape of a value and take it apart? Write a pattern.

An interviewer rarely asks for a list of versions. The real question is: which feature would you use here, and what does it give you?

## In detail

### What each LTS version brought

This table includes the releases between two LTS versions. "Java 17" means everything from 12 to 17.

| LTS | Language | Library and runtime |
|---|---|---|
| 8 (2014) | Lambdas, method references, default and static interface methods | Streams, `Optional`, `java.time`, `CompletableFuture`, Metaspace instead of PermGen |
| 11 (2018) | `var`, private interface methods | Modules, `List.of`, HTTP client, `Files.readString`, G1 as the default collector on server machines, start a source file directly |
| 17 (2021) | `switch` expressions, text blocks, records, pattern matching for `instanceof`, sealed classes | `Stream.toList`, helpful `NullPointerException` messages, ZGC and Shenandoah ready for production, JDK internals closed |
| 21 (2023) | Pattern matching for `switch`, record patterns | Virtual threads, sequenced collections, UTF-8 as the default charset, generational ZGC |
| 25 (2025) | Unnamed variables `_`, flexible constructor bodies, module imports, compact source files | Stream gatherers, scoped values, foreign function and memory API, `synchronized` no longer pins virtual threads, ahead-of-time cache, compact object headers as an option |

### The features that change daily code

- **`var`** (10) lets the compiler find the type of a local variable.
- **`switch` expressions** (14) return a value, have no fall-through with `->`, and must cover all cases.
- **Text blocks** (15) keep the layout of SQL, JSON or HTML.
- **Sealed types** (17) name their permitted subtypes. The compiler then knows the complete list.
- **Patterns** (16 and 21) test a type, take a record apart and add a condition with `when`.
- **Sequenced collections** (21) give every ordered collection the methods `getFirst`, `getLast` and `reversed`.
- **Scoped values** (25) pass data such as the current user down a call, without parameters and without the problems of `ThreadLocal`.

### Final, preview and incubator

A **preview** feature is complete but may still change. It works only with `--enable-preview`, and the class files run only on exactly that version. An **incubator** module does the same for an API that is less mature. Both are for trying, not for production.

Still in preview in Java 25: structured concurrency, primitive types in patterns, stable values, and the API for PEM encodings of keys and certificates. The Vector API is still in an incubator module.

## Internal working

### Lambdas are not hidden classes in your source

An anonymous class becomes its own class file, such as `Main$1.class`. A lambda does not. The compiler moves its body into a private method and writes an `invokedynamic` instruction. At the first execution, the JVM links this instruction to an object that implements the interface.

```diagram flow What happens with a lambda
lambda in source -> private method lambda$main$0 -> invokedynamic -> LambdaMetafactory -> object of the interface
```

This gives the JVM freedom. A lambda that captures nothing can be created once and reused.

### How the compiler checks a switch over a sealed type

The `permits` list is stored in the class file. For a `switch` without `default`, the compiler checks that the cases cover every permitted type.

```diagram tree A sealed type gives the compiler the full list
Payment (sealed)
  Card (record)
  Transfer (record)
  Voucher (non-sealed class, may have more subclasses)
```

The compiler also adds a hidden default branch. If the classes were compiled separately and an unknown type arrives at run time, this branch throws a `MatchException`.

### Modules

Since Java 9, the JDK consists of modules such as `java.base` and `java.sql`. A package is usable outside its module only if it is **exported**, and private members can be reached by reflection only if the package is **open**.

```diagram layers Access to a class in another module
Exported package: public types are usable in code and by reflection
Open package: reflection also reaches private members
Everything else: closed, even for public types
```

Your code on the class path belongs to the **unnamed module**. It reads all modules on the module path and works without a `module-info.java`. But it is also stopped by packages that the JDK does not open.

## Real-world examples

- **Results of a service call.** `sealed interface PaymentResult permits Paid, Declined, Failed`. The caller must handle all three cases, and the compiler checks this.
- **SQL and JSON in tests.** Text blocks make them readable, and you can copy them into a database tool without removing quotes.
- **A request with many blocking calls.** Virtual threads let you write simple sequential code for many requests at the same time.
- **User and trace id for a request.** A scoped value binds them at the start of the request, and every called method can read them.
- **Fixed-size batches.** `stream.gather(Gatherers.windowFixed(500))` splits rows into groups for a batch insert.
- **Small scripts.** A compact source file with `void main()` replaces a shell script that became too long.

## Code walkthrough

A small order report uses a sealed type, records, a pattern `switch`, a text block and a sequenced collection.

```java run
import java.util.List;

public class Main {
    sealed interface Event permits Paid, Refunded, Shipped {}
    record Money(long cents, String currency) {}
    record Paid(String orderId, Money amount) implements Event {}
    record Refunded(String orderId, Money amount) implements Event {}
    record Shipped(String orderId) implements Event {}

    static String describe(Event event) {
        return switch (event) {
            case Paid(var id, Money(var cents, var currency)) when cents >= 100_000 ->
                    id + " large payment, check " + currency;
            case Paid(var id, var amount) -> id + " paid " + amount.cents();
            case Refunded r -> r.orderId() + " refunded " + r.amount().cents();
            case Shipped _ -> "shipped";
        };
    }

    public static void main(String[] args) {
        List<Event> events = List.of(
                new Paid("A1", new Money(2_500, "EUR")),
                new Paid("A2", new Money(250_000, "USD")),
                new Refunded("A1", new Money(500, "EUR")),
                new Shipped("A2"));
        for (var event : events.reversed()) System.out.println(describe(event));

        String report = """
                {
                  "events": %d,
                  "last": "%s"
                }""".formatted(events.size(), describe(events.getLast()));
        System.out.println(report);
    }
}
```

```text
shipped
A1 refunded 500
A2 large payment, check USD
A1 paid 2500
{
  "events": 4,
  "last": "shipped"
}
```

1. `Event` is sealed, so the four cases of the `switch` are complete without `default`. A new event type would make the method stop compiling until you handle it.
2. `Paid(var id, Money(var cents, var currency))` is a nested **record pattern**. It tests the type and reads the parts in one step.
3. `when` adds a condition. The case with the condition must stand before the general `Paid` case. The other order does not compile.
4. `Shipped _` uses the unnamed variable of Java 22: the type matters, the object does not.
5. `reversed()` returns a view in the opposite order. It does not copy the list.
6. The text block removes the common indentation. The closing quotes stand directly after `}`, so there is no line break at the end.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| Less code for data, texts and decisions | Mixed styles in one project until old code is changed |
| The compiler finds missing cases | Sealed types cannot be extended by other teams |
| New runtimes often improve memory use and speed without code changes | An upgrade needs current versions of libraries and build tools |
| LTS versions every two years give a clear plan | Closed JDK internals break old libraries that depended on them |

The greatest advantage of an upgrade is often not the language. It is the runtime: better garbage collectors, correct limits in containers, security updates and better tools for diagnosis.

## Comparison

Three ways to express "one of several kinds":

| | `enum` | Sealed interface with records | Open interface |
|---|---|---|---|
| Set of kinds | Fixed values | Fixed types | Anyone can add one |
| Data | The same fields for each constant | Different fields for each type | Free |
| Number of objects | One for each constant | Any number | Any number |
| `switch` checked for completeness | Yes | Yes | No, needs `default` |
| Use it for | Status, currency, weekday | Results, events, commands | Plugins and extension points |

Old and new code for common tasks:

| Task | Java 8 | Now | Since |
|---|---|---|---|
| Last element of a list | `list.get(list.size() - 1)` | `list.getLast()` | 21 |
| Small fixed list | `Arrays.asList(1, 2)` | `List.of(1, 2)` | 9 |
| Type test and cast | `instanceof`, then a cast | `if (o instanceof Card c)` | 16 |
| Read a file | `new String(Files.readAllBytes(p), UTF_8)` | `Files.readString(p)` | 11 |
| Stream to list | `collect(Collectors.toList())` | `toList()`, unmodifiable | 16 |
| HTTP call | `HttpURLConnection` | `HttpClient` | 11 |

## Common mistakes

- **Using `var` when the type is not visible.** `var data = service.load()` tells the reader nothing.
- **Adding `default` to a `switch` over a sealed type.** The compiler can no longer report a missing case.
- **Expecting that a pattern `switch` handles `null`.** Without `case null` it throws a `NullPointerException`.
- **Treating `reversed()` as a copy.** Changes go through to the original list.
- **Replacing `Collectors.toList()` with `toList()` without a check.** The new list cannot be modified.
- **Building with `-source` and `-target` for an old version.** Methods that exist only in the new JDK still compile, and then fail at run time. `--release` prevents this.
- **Opening packages with `--add-opens` and forgetting it.** It is a temporary help. The library needs an update.
- **Using a preview feature in production.** The next Java version may not run the class files.

## Best practices

1. Plan the way from one LTS version to the next. Do not wait for ten years of changes.
2. Run the old application on the new runtime first. Start to use new language features after that.
3. Use sealed types and records for results, events and messages inside your own code.
4. Use `var` where the right side shows the type, for example `var orders = new ArrayList<Order>()`.
5. Compile with `--release`, so that code and library match.
6. Check dependencies with `jdeps --jdk-internals` and `jdeprscan` before a migration.
7. Read about preview features, try them in a branch, and use them after they are final.
8. Agree on a team style. A codebase with three ways to write a `switch` is harder to read than one with an older style.

## Production scenarios

### The service does not start after the upgrade from Java 8

The log says `Unrecognized VM option 'PrintGCDateStamps'`. The start script still has flags for the old garbage collection log and for the CMS collector, which was removed in Java 14.

- **Fix:** remove old flags and use `-Xlog:gc*` for logging. Start with few flags. Most of the tuning was made for a different collector.

### `NoClassDefFoundError: javax/xml/bind/JAXBContext`

Java 11 removed the Java EE modules, such as JAXB and JAX-WS, from the JDK. They live on as normal libraries. Add the API and an implementation as dependencies. Newer versions use the package name `jakarta` instead of `javax`.

### Text with special characters is broken after the move to Java 21

The service read files with `new FileReader(file)` and used the charset of a Windows server. Since Java 18, the default charset is UTF-8 on every system. Name the charset in the code. As a temporary step, `-Dfile.encoding=COMPAT` brings back the old behavior.

## Quick revision

- LTS: 8, 11, 17, 21, 25. New versions every six months.
- 8: lambdas, streams. 11: modules, `var`, HTTP client. 17: records, sealed types, text blocks. 21: patterns in `switch`, virtual threads. 25: scoped values, gatherers.
- Sealed types with records and `switch`: the compiler checks completeness.
- `MatchException`: a value arrived that no case covers at run time, or an accessor failed during matching.
- A lambda uses `invokedynamic`. Its `this` is the surrounding object.
- `var` is static typing. It works only for local variables.
- Preview needs `--enable-preview` and runs on exactly one version.
- Preview in 25: structured concurrency and primitive patterns.
- Migration: runtime first, dependencies second, language last.
