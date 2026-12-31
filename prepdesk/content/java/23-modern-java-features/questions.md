## What did the LTS versions Java 11, 17, 21 and 25 add?
id: lts-overview
level: basic
type: concept

### Short answer
Java 11 brought modules, `var` and the new HTTP client. Java 17 brought records, sealed classes, text blocks, `switch` expressions and pattern matching for `instanceof`. Java 21 added patterns in `switch`, virtual threads and sequenced collections. Java 25 added scoped values, stream gatherers, flexible constructor bodies and simpler small programs.

### Explanation
Each LTS version also contains the features of the versions before it. Text blocks came in 15, but most teams first used them with 17.

Do not only recite a list. Say what a feature changes:

- **11:** the JDK became modular, and the old Java EE parts were removed. For many teams this was the hardest step.
- **17:** data can be modeled with records and sealed types. JDK internals are closed by default.
- **21:** the compiler checks a `switch` over types, and virtual threads make blocking code scale.
- **25:** scoped values can replace many uses of `ThreadLocal`. Virtual threads are almost never pinned by `synchronized` any more, a change from Java 24.

Between two LTS versions there are normal releases with six months of updates. They are not test versions. "LTS" is a promise about support by a vendor, not a different quality of the code.

### Example
```java
record Order(String id, long cents) {}                       // 16

List<Order> orders = List.of(new Order("A1", 900));          // List.of: 9
var last = orders.getLast();                                 // var: 10, getLast: 21
String text = """
        Order %s
        """.formatted(last.id());                            // 15
Object o = last;
if (o instanceof Order(var id, var cents) && cents > 500) {  // record pattern: 21
    System.out.println(id + text);
}
```

### Remember
- 8, 11, 17, 21, 25.
- Name one benefit for each version, not ten names.
- LTS describes support, not maturity.

### Common wrong answers
- "Java 21 introduced records." Records are final since Java 16. Java 21 added patterns that take them apart.
- "Only LTS versions are safe for production." The other versions are finished releases too. They only get updates for a shorter time.

### Follow-ups
- **How often does an LTS version appear?** Every two years since Java 17. Before that, the distance was three years.
- **Which feature would you miss most if you had to go back to Java 8?** Give a personal answer with a reason, for example sealed types, because the compiler finds forgotten cases.

## What is a functional interface, and how do lambdas use it?
id: functional-interface
level: basic
type: concept

### Short answer
A functional interface has exactly one abstract method. A lambda or a method reference is a short implementation of that method. Default and static methods do not count, and neither do public methods of `Object` such as `equals`. The annotation `@FunctionalInterface` is optional and lets the compiler check the rule.

### Explanation
A lambda has no type of its own. The compiler takes the type from the place where it stands: a variable, a parameter or a return value. The same lambda `s -> s.isEmpty()` can be a `Predicate<String>` or a `Function<String, Boolean>`.

The package `java.util.function` has the common shapes:

| Interface | Method | Use |
|---|---|---|
| `Supplier<T>` | `T get()` | Create or delay |
| `Consumer<T>` | `void accept(T)` | Do something with a value |
| `Function<T, R>` | `R apply(T)` | Convert |
| `Predicate<T>` | `boolean test(T)` | Decide |
| `UnaryOperator<T>` | `T apply(T)` | Change a value to the same type |

There are variants for `int`, `long` and `double`, which avoid boxing. None of the standard interfaces allows checked exceptions. If you need them, use `Callable` or write your own interface.

Write your own interface also when the name explains the role: `DiscountRule` says more than `Function<Order, Long>`.

### Example
```java run
import java.util.function.Function;
import java.util.function.Predicate;

public class Main {
    @FunctionalInterface
    interface DiscountRule {
        long apply(long cents);
        default DiscountRule then(DiscountRule next) { return c -> next.apply(apply(c)); }
    }
    public static void main(String[] args) {
        DiscountRule tenPercent = c -> c * 90 / 100;
        DiscountRule voucher = c -> Math.max(0, c - 500);
        System.out.println(tenPercent.then(voucher).apply(2000));
        System.out.println(voucher.then(tenPercent).apply(2000));

        Predicate<String> isCard = "CARD"::equals;
        Function<String, Integer> length = String::length;
        System.out.println(isCard.negate().test("CASH") + " " + length.apply("CASH"));
    }
}
```
```text
1300
1350
true 4
```

### Remember
- Exactly one **abstract** method.
- The target type decides what a lambda is.
- Standard interfaces do not allow checked exceptions.

### Common wrong answers
- "A functional interface can have only one method." It can have many default and static methods.
- "Without the annotation, a lambda does not work." The annotation only asks the compiler for a check.

### Follow-ups
- **Is `Comparator` functional although it declares `equals`?** Yes. `equals` is a public method of `Object`, so every implementation already has it.
- **Which four kinds of method references exist?** Static (`Integer::parseInt`), on a given object (`out::println`), on the first parameter (`String::length`) and constructor (`ArrayList::new`).

## What does var do, and when should you avoid it?
id: var-usage
level: basic
type: concept

### Short answer
Since Java 10, `var` lets the compiler find the type of a local variable from its initial value. The variable is still statically typed and can never change its type. I avoid `var` when the reader cannot see the type, for example with a method call that has an unclear name.

### Explanation
`var` works for local variables, loop variables, resources in `try` and, since Java 11, lambda parameters. It does not work for fields, method parameters or return types, because these are contracts that a reader should see.

The inferred type is the exact type on the right:

- `var list = new ArrayList<String>()` is an `ArrayList<String>`, not a `List<String>`.
- `var list = new ArrayList<>()` is an `ArrayList<Object>`. This is a common mistake.
- `var x = 1` is an `int`. If you wanted a `long`, write `1L`.

There is one thing that only `var` can do: hold a type that has no name, such as an anonymous class with additional members.

`var` is not a keyword but a reserved type name. Old code with a variable called `var` still compiles. A class with the name `var` does not.

A useful rule: the name of the variable or the right side must tell the reader enough.

### Example
```java
var ordersByCustomer = new HashMap<String, List<Integer>>();   // good: the type is visible
for (var entry : ordersByCustomer.entrySet()) {
    System.out.println(entry.getKey() + " " + entry.getValue().size());
}
```
```java error
void broken() {
    var nothing = null;           // no type to infer
    var later;                    // no initial value
    var rule = (int x) -> x + 1;  // a lambda needs a target type
}
```

### Remember
- Static typing, only shorter.
- Local variables only.
- `var` with the diamond operator gives `Object`.

### Common wrong answers
- "`var` is like JavaScript." In Java, the type is fixed by the compiler. Assigning another type is a compile error.
- "`var` costs time at run time." The bytecode is the same as with the written type.

### Follow-ups
- **Why does a lambda parameter with `var` make sense?** You can add an annotation, for example `(@NonNull var x) -> ...`, without writing the full type.
- **Does `var` break programming to an interface?** Only inside one method. Fields, parameters and return types still show the interface.

## Why do interfaces have default methods, and what happens in a conflict?
id: default-methods
level: intermediate
type: concept

### Short answer
Default methods were added in Java 8 so that interfaces can grow without breaking existing classes. `Collection.stream()` needed this. If a class inherits the same method several times, a class wins over an interface, and a more specific interface wins over a general one. Otherwise the class must override the method.

### Explanation
Without default methods, adding `stream()` to `Collection` would have broken every collection class outside the JDK.

The three rules for conflicts, in this order:

1. **Classes win.** A method from a superclass is stronger than any default method.
2. **The more specific interface wins.** If `B extends A` and both have the method, `B` is used.
3. **Otherwise you decide.** The compiler demands an override. There you can call a specific version with `A.super.method()`.

Rule 1 explains why an interface cannot define a default for `equals`, `hashCode` or `toString`. The version from `Object` would always win, so the compiler forbids it.

An interface still has no instance fields. This is the difference from an abstract class: default methods can only use other methods. If you need state or a constructor, you need a class. Since Java 9, interfaces may also have private methods, which let default methods share code.

### Example
```java run
public class Main {
    interface Auditable { default String label() { return "audit"; } }
    interface Printable { default String label() { return "print"; } }
    static class Invoice implements Auditable, Printable {
        @Override public String label() { return Auditable.super.label() + "+" + Printable.super.label(); }
    }
    static class Base { public String label() { return "base"; } }
    static class Receipt extends Base implements Auditable {}

    public static void main(String[] args) {
        System.out.println(new Invoice().label());
        System.out.println(new Receipt().label());
    }
}
```
```text
audit+print
base
```

### Remember
- Class before interface, specific before general, then you must decide.
- `A.super.method()` selects a version.
- No fields, so no state.

### Common wrong answers
- "Default methods make abstract classes unnecessary." Abstract classes can have fields, constructors and protected members.
- "The interface that is named first wins." The order after `implements` has no meaning.

### Follow-ups
- **Can adding a default method break existing code?** Yes, in rare cases. A class may then inherit two versions, or an existing method with the same name may have another return type.
- **Are static interface methods inherited?** No. You call them only with the name of the interface, as in `Comparator.comparing`.

## What is the difference between a switch expression and a switch statement?
id: switch-expression
level: intermediate
type: concept

### Short answer
A `switch` expression gives a value and must cover every possible input. A statement only runs code. With the arrow form `->` there is no fall-through, so `break` is not needed. If a case needs several lines, `yield` returns the value. Switch expressions are final since Java 14.

### Explanation
Two things are often mixed up, although they are independent:

- **Expression or statement:** does it produce a value?
- **Arrow or colon:** `case X ->` runs only its own part. `case X:` falls through to the next case.

All four combinations exist. You can use arrows in a statement, and colons with `yield` in an expression.

**Completeness** is the real gain. An expression must have a result for every input. For an enum or a sealed type, naming all cases is enough. If a new constant is added later, the code does not compile until someone decides what to do. An old-style statement over an enum has no such check: a missing case is simply skipped. A statement must be complete only if it uses patterns or `case null`.

This is the reason to leave out `default` where the compiler can check the cases.

### Example
```java run
public class Main {
    enum Priority { LOW, NORMAL, HIGH }

    static int hours(Priority p, boolean weekend) {
        return switch (p) {
            case HIGH -> 4;
            case NORMAL, LOW -> {
                int base = p == Priority.LOW ? 72 : 24;
                yield weekend ? base * 2 : base;
            }
        };
    }
    static String oldStyle(Priority p) {
        String s = "";
        switch (p) {
            case LOW: s += "low ";
            case NORMAL: s += "normal ";
            case HIGH: s += "high";
        }
        return s;
    }
    public static void main(String[] args) {
        System.out.println(hours(Priority.HIGH, true) + " " + hours(Priority.LOW, true));
        System.out.println(oldStyle(Priority.NORMAL));
    }
}
```
```text
4 144
normal high
```

### Remember
- An expression must be complete, an old-style statement does not have to be.
- The arrow stops fall-through.
- `yield` gives the value of a block.

### Common wrong answers
- "`return` can be used inside a switch expression to give the value." `return` would leave the method, and the compiler forbids it. Use `yield`.
- "A switch expression always needs `default`." Not for an enum or sealed type when all cases are listed.

### Follow-ups
- **What happens with a new enum constant if only the enum is compiled again?** The old `switch` expression throws an exception at run time: `MatchException` for code compiled for Java 21 or later, and `IncompatibleClassChangeError` for older code.
- **Can one case have several constants?** Yes, `case SATURDAY, SUNDAY ->`. This is possible since Java 14 in both forms.

## What are sealed classes, and which problem do they solve?
id: sealed-types
level: intermediate
type: concept

### Short answer
A sealed class or interface names the types that may extend it directly. The compiler therefore knows the complete list and can check that a `switch` handles every case. This fits data with a few known forms, such as the result of a payment. Sealed types are final since Java 17.

### Explanation
Before, there were only two choices: `final` (nobody can extend) and open (everybody can). Package-private constructors helped a little, but the compiler could not use them for checks.

Rules:

- Each permitted subtype must say how it continues: `final`, `sealed` or `non-sealed`. Records and enums do not need the word.
- The subtypes must be in the same module, or in the same package if the code is not in a named module.
- `permits` can be left out if all subtypes are in the same source file.

Sealed types with records give Java **algebraic data types**: a value is one of several forms, and each form has its own data. This often replaces a class with many fields of which half are `null`, or an exception used for a normal result.

Do not seal a type that other teams should extend, for example a plugin interface. A mocking library also has problems with sealed types, because it cannot create a new subtype. Usually you do not need a mock there: create the real record.

### Example
```java run
public class Main {
    sealed interface PaymentResult permits Paid, Declined, Unavailable {}
    record Paid(String receipt) implements PaymentResult {}
    record Declined(String reason) implements PaymentResult {}
    record Unavailable(int retryAfterSeconds) implements PaymentResult {}

    static String message(PaymentResult result) {
        return switch (result) {
            case Paid p -> "Thank you. Receipt " + p.receipt();
            case Declined d -> "Not possible: " + d.reason();
            case Unavailable u -> "Try again in " + u.retryAfterSeconds() + " seconds";
        };
    }
    public static void main(String[] args) {
        System.out.println(message(new Paid("R-17")));
        System.out.println(message(new Unavailable(30)));
    }
}
```
```text
Thank you. Receipt R-17
Try again in 30 seconds
```

### Remember
- A closed list of direct subtypes, checked by the compiler and by the JVM.
- Subtypes are `final`, `sealed` or `non-sealed`.
- Records plus a sealed interface: one of several forms, each with its data.

### Common wrong answers
- "Sealed is the same as final." A final class has no subtypes. A sealed one has a named list.
- "Sealed types are about security." They describe a model. Access control is the task of modules and visibility.

### Follow-ups
- **What does `non-sealed` do to completeness?** Nothing bad. The case for the non-sealed type also covers all its subclasses.
- **Why not simply an enum?** Each enum constant exists once and all constants have the same fields. A sealed type can have many objects with different data.

## How does pattern matching with records work in switch?
id: pattern-matching-records
level: intermediate
type: concept

### Short answer
A pattern tests a value and binds variables in one step. A type pattern like `Card c` tests the type. A record pattern like `Card(var number, var limit)` also reads the components, and patterns can be nested. A `when` condition makes a case more precise. Both are final since Java 21.

### Explanation
The cases are checked from top to bottom, and the first match wins. The compiler refuses a case that can never be reached because an earlier one covers it. This is called **dominance**: `case Card c` before `case Card c when c.limit() > 0` is an error.

Three details are often asked:

- **Guards and completeness.** A case with `when` does not count as covering its type, because the compiler does not evaluate the condition. You still need a case without a condition. The only exception is a condition that is constantly `true`.
- **Scope.** With `instanceof`, the variable exists where the test is certainly true. So `if (!(o instanceof Card c)) return;` makes `c` usable in the lines after it.
- **`null`.** A record pattern never matches `null`. But a nested `var x` or a type pattern that covers the whole component type accepts a component that is `null`.

Since Java 22, `_` marks parts that you do not need: `case Card(_, var limit)`.

Pattern matching is best for data whose structure is public. If behavior belongs to an object, a normal method is still better.

### Example
```java run
public class Main {
    record Customer(String name, String country) {}
    record Order(Customer customer, long cents) {}

    static String shipping(Object o) {
        return switch (o) {
            case Order(Customer(var name, var country), var cents)
                    when "DE".equals(country) && cents > 5000 ->
                    "free for " + name;
            case Order(Customer(_, String country), _) -> "standard to " + country;
            case Order(var customer, _) -> "no customer data: " + customer;
            default -> "not an order";
        };
    }
    public static void main(String[] args) {
        System.out.println(shipping(new Order(new Customer("Mia", "DE"), 9900)));
        System.out.println(shipping(new Order(new Customer("Tom", null), 100)));
        System.out.println(shipping(new Order(null, 100)));
        System.out.println(shipping("text"));
    }
}
```
```text
free for Mia
standard to null
no customer data: null
not an order
```

### Remember
- First match wins, and special cases stand first.
- A case with `when` does not make the switch complete.
- A nested pattern that covers the full component type also accepts `null`.

### Common wrong answers
- "A record pattern reads the private fields directly." It calls the accessor methods. An accessor with an error in it breaks the match.
- "Pattern matching is only a shorter cast." The compiler also checks order and completeness.

### Follow-ups
- **Can normal classes be taken apart by patterns?** Not in Java 25. Only records support this.
- **Does the compiler infer type arguments in record patterns?** Yes, since Java 21. For a `Box<String>`, you can write `case Box(var s)`, and `s` is a `String`.

## Is a lambda just a short form of an anonymous class?
id: lambda-vs-anonymous
level: intermediate
type: tricky

### Short answer
No. In a lambda, `this` is the surrounding object, while an anonymous class is a new object with its own `this`. A lambda has no own class file: it uses `invokedynamic`, and the JVM creates the object at run time. An anonymous class can have fields and several methods, a lambda cannot.

### Explanation
Differences with practical effects:

- **`this` and names.** An anonymous class opens its own scope, so it can hide a field or variable. A lambda cannot declare a variable that already exists in the method.
- **Memory.** A lambda holds the surrounding object only if it uses it. An anonymous class in an instance method traditionally always held it. Since Java 18, `javac` leaves out this reference if it is not used and the class is not serializable.
- **Object identity.** A lambda without captured values is usually created once and reused. This is an implementation detail. Never use a lambda with `==` or as a lock. For the same reason, removing a listener with a second, equal-looking lambda fails.
- **Stack traces.** A lambda appears as `lambda$method$0`. A named method and a method reference are easier to read there.

Both can use local variables only if they are **effectively final**. The value is copied, and a changing copy would confuse.

### Example
```java run
public class Main {
    private final String name = "service";

    void show() {
        Runnable anonymous = new Runnable() {
            private final String name = "anonymous";
            @Override public void run() { System.out.println(this.name); }
        };
        Runnable lambda = () -> System.out.println(this.name);
        anonymous.run();
        lambda.run();
        System.out.println(anonymous.getClass().isAnonymousClass());
        System.out.println(lambda.getClass().isAnonymousClass());
    }
    public static void main(String[] args) {
        new Main().show();
    }
}
```
```text
anonymous
service
true
false
```

### Remember
- `this` in a lambda is the surrounding object.
- The identity of a lambda object is not defined.
- State or several methods: use a class.

### Common wrong answers
- "The compiler translates a lambda into an anonymous class." It writes a private method and an `invokedynamic` instruction.
- "Lambdas can change local variables if they are declared outside." Captured local variables must not change. Fields can.

### Follow-ups
- **Why did the designers choose `invokedynamic`?** The strategy for creating the object can improve in newer JVMs without compiling the code again. It also avoids one class file for each lambda.
- **Can a lambda be recursive?** Not through its own local variable, because it is not yet assigned. Use a field or a normal method.

## What does the module system change for a normal application?
id: module-system
level: intermediate
type: concept

### Short answer
Since Java 9, the JDK is split into modules. A module says which packages it exports and which modules it needs. Most applications still run on the class path and do not write a `module-info.java`. They notice modules mainly because internal JDK packages are closed.

### Explanation
Modules solve two old problems. On the class path, every public class of every library was visible, so internal classes were used by outsiders. And a missing library was found only when a class was needed. With modules, the JVM checks the required modules at startup.

The important words in a `module-info.java`:

- `requires`: this module needs another one.
- `exports`: others may use the public types of this package.
- `opens`: others may use reflection on this package, including private members. Frameworks such as Hibernate or Jackson can need this.
- `uses` and `provides`: services for `ServiceLoader`.

Everything on the class path belongs to the **unnamed module**. A normal JAR on the module path becomes an **automatic module**, which exports everything. This makes a step-by-step change possible.

Is it worth it? For a library, exports are a clear public API. For a service in a container, the main gain is `jlink`, which builds a small runtime with only the needed modules. `jlink` can also be used without making your own code modular. Many teams therefore use build modules and architecture tests for their own structure and leave the module system to the JDK.

### Example
```java fragment
// module-info.java
module shop.orders {
    requires java.sql;
    requires transitive java.net.http;   // readers of this module also read java.net.http
    exports shop.orders.api;
    opens shop.orders.model;             // reflection for a mapping library
}
```

### Remember
- `exports` for code, `opens` for reflection.
- The class path still works.
- `jlink` builds a smaller runtime.

### Common wrong answers
- "Since Java 9 every project needs a module-info file." It is optional.
- "Modules replace Maven or Gradle." Modules have no versions and download nothing. The build tool still selects the libraries.

### Follow-ups
- **What is a split package?** The same package in two modules. The module system does not allow this on the module path, and it is a common obstacle in a migration.
- **How do you find the JDK modules that your application needs?** `jdeps --print-module-deps app.jar` prints a list that you can give to `jlink`.

## What are the advantages of the Java 11 HttpClient over HttpURLConnection?
id: http-client
level: intermediate
type: concept

### Short answer
`java.net.http.HttpClient` has a clear builder API, supports HTTP/2 and WebSocket, and works both blocking and asynchronously. The client is immutable and can be shared, so connections are reused. The most important detail in practice: there is no default timeout, so I always set one.

### Explanation
Three classes are enough to understand it: `HttpClient` (settings and connection pool), `HttpRequest` (one call) and `HttpResponse<T>`. A `BodyHandler` decides what the answer becomes: a string, a file, a stream or nothing.

What experienced developers check:

- **Two timeouts.** `connectTimeout` on the client limits the connection setup. `timeout` on the request limits the wait until the response headers arrive. A slow body needs its own limit. Without them, a silent server can block a thread for a very long time.
- **One client for the application.** A new client for each call loses the pool and creates threads each time.
- **Status codes are not exceptions.** A 500 is a normal response. Check `statusCode()`.
- **Redirects** are not followed by default. Set `followRedirects` if you want them.
- **Closing.** Since Java 21, the client implements `AutoCloseable`.

With virtual threads, the blocking `send` is usually the better choice than `sendAsync`. The code stays simple, and waiting costs little.

The client has no built-in retries for your business errors, no JSON mapping and no metrics. Frameworks add these around it.

### Example
```java
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(2))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build();

HttpRequest request = HttpRequest.newBuilder(URI.create("https://rates.example.com/usd"))
        .timeout(Duration.ofSeconds(3))
        .header("Accept", "application/json")
        .GET()
        .build();

HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
if (response.statusCode() != 200) throw new IOException("Unexpected status " + response.statusCode());
```

### Remember
- Set the connect timeout and the request timeout.
- Share one client.
- Check the status code yourself.

### Common wrong answers
- "`sendAsync` is always faster." It frees the calling thread. The remote server does not answer earlier.
- "A 404 throws an exception." Only connection problems and timeouts do.

### Follow-ups
- **What does `sendAsync` return?** A `CompletableFuture<HttpResponse<T>>`, which you can combine with other futures.
- **How do you download a large file?** With `BodyHandlers.ofFile(path)`. The content goes to the disk and not into the heap.

## When do you use ScopedValue instead of ThreadLocal?
id: scoped-value
level: advanced
type: concept

### Short answer
I use a `ScopedValue` for data that goes one way, from a caller down to the methods it calls, such as the user or a trace id. The value exists only during one call and cannot be changed by the called code. `ThreadLocal` has no such limits, which leads to leaks and unclear changes. Scoped values are final since Java 25.

### Explanation
A `ThreadLocal` in a thread pool has a well-known bug: someone forgets `remove()`, and the next request on the same thread sees the user of the previous one. With `ScopedValue.where(USER, user).run(...)`, the binding ends with the block, also after an exception. You cannot forget it.

Further differences:

- **No `set`.** Code further down can only bind a new value for its own nested call. Afterwards the old value is back.
- **Inheritance.** Threads that are started with `StructuredTaskScope.fork` see the values of the parent without copying. This API is still a preview in Java 25. Threads of a normal executor do not see them.
- **Virtual threads.** With a very large number of threads, a `ThreadLocal` that holds an expensive object in each thread costs much memory. A scoped value shares one object.

`ThreadLocal` is still right for a mutable object that belongs to one thread for a long time, and many frameworks still use it for transactions or logging contexts.

Do not hide normal parameters in scoped values. An order id that a method needs for its work belongs in the parameter list. Context that crosses many layers is the right use.

### Example
```java run
public class Main {
    static final ScopedValue<String> USER = ScopedValue.newInstance();

    static String audit(String action) {
        return (USER.isBound() ? USER.get() : "nobody") + " " + action;
    }
    public static void main(String[] args) throws Exception {
        ScopedValue.where(USER, "mia").run(() -> {
            System.out.println(audit("reads"));
            ScopedValue.where(USER, "system").run(() -> System.out.println(audit("cleans up")));
            System.out.println(audit("writes"));
        });
        System.out.println(audit("waits"));
        int length = ScopedValue.where(USER, "tom").call(() -> USER.get().length());
        System.out.println(length);
    }
}
```
```text
mia reads
system cleans up
mia writes
nobody waits
3
```

### Remember
- The binding ends with the block, always.
- Rebinding instead of changing.
- The object inside should be immutable, because threads may share it.

### Common wrong answers
- "Scoped values are global variables." The value is visible only during the call that bound it, and only for code that can access the `ScopedValue` object.
- "They work automatically in every executor." Only structured child threads inherit them.

### Follow-ups
- **What does `get()` do without a binding?** It throws `NoSuchElementException`. Use `isBound()` or `orElse(other)`.
- **Can a scoped value replace the `ThreadLocal` in a date formatter cache?** There is no need. `DateTimeFormatter` is immutable, so one shared object is enough.

## What do flexible constructor bodies in Java 25 allow?
id: flexible-constructors
level: advanced
type: concept

### Short answer
Before Java 25, `super(...)` or `this(...)` had to be the first statement. Now code may stand before it. It can check arguments, calculate values and assign fields of its own class. It must not read or use the unfinished object. This avoids useless work and closes an old bug with overridden methods.

### Explanation
The part before `super()` is called the **prologue**, the part after it the **epilogue**. Three uses:

1. **Fail early.** Check a parameter before an expensive superclass constructor runs. Earlier, this needed a static helper method inside the argument list.
2. **Calculate once.** Create one value and pass it to `super` twice. Earlier, an additional private constructor was needed.
3. **Set fields first.** If the superclass constructor calls an overridden method, that method now sees the value and not `null`.

The third point is more than comfort. For a `final` field, it makes sure that no code can see the default value.

The limits protect the object. In the prologue you may not call instance methods, read fields or pass `this` to other code. You may only assign fields that are declared in the same class and have no initializer.

The JVM allowed this order for a long time. Only the rules of the language were stricter. The feature was a preview from Java 22 to 24. In Java 22, assigning fields was not yet part of it.

### Example
```java run
public class Main {
    static class Importer {
        Importer(int batchSize) {
            System.out.println("batch " + batchSize + " from " + source());
        }
        String source() { return "unknown"; }
    }
    static class CsvImporter extends Importer {
        private final String file;
        CsvImporter(String file, int megabytes) {
            if (megabytes <= 0) throw new IllegalArgumentException("megabytes must be positive");
            this.file = file;                      // before super()
            int batch = Math.min(1000, megabytes * 10);
            super(batch);
        }
        @Override String source() { return file; }
    }
    public static void main(String[] args) {
        new CsvImporter("orders.csv", 5);
        try {
            new CsvImporter("orders.csv", 0);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
batch 50 from orders.csv
megabytes must be positive
```

### Remember
- Prologue: parameters yes, unfinished object no.
- Assigning a field before `super()` is allowed, reading it is not.
- Final since Java 25.

### Common wrong answers
- "Now the subclass is built before the superclass." The superclass constructor still runs before the epilogue and the field initializers.
- "It is now fine to call overridable methods in constructors." It is less dangerous for your own class, but other subclasses may not set their fields early.

### Follow-ups
- **When do field initializers run now?** Directly after `super(...)` returns, as before. So a field with an initializer cannot be assigned in the prologue.
- **Does this work for records?** A record constructor that is not canonical must call another constructor with `this(...)`. Statements before that call are now allowed.

## What are compact source files and module imports in Java 25?
id: compact-source-files
level: intermediate
type: concept

### Short answer
A compact source file is a program without a class declaration: a `main` method alone is enough. That method may be an instance method without parameters. `import module java.base` imports all public packages of a module with one line. Both are final since Java 25 and help with learning, scripts and small tools.

### Explanation
For a file without a class, the compiler creates a final class with the name of the file. You cannot use this class by name in other files. Such a file imports the module `java.base` automatically, so `List`, `Map` or `Path` need no import.

`void main()` also works in a normal class. The JVM creates the object with a constructor without parameters. If there is a `main` with a `String[]` parameter, it is preferred.

The class `java.lang.IO` was added for simple input and output: `IO.println("...")` and `IO.readln("...")`. In the preview versions, `println` could be called without `IO.`. In the final version, the name of the class is needed.

A module import can cause **ambiguous names**: `java.util.List` and `java.awt.List` if you import `java.base` and `java.desktop`. A single import such as `import java.util.List;` solves it, because it has priority.

In a large codebase, normal classes and single imports remain the usual style. Reviewers want to see where a type comes from.

### Example
```java run
record Sale(String region, int amount) {}

void main() {
    var sales = List.of(new Sale("north", 5), new Sale("south", 7), new Sale("north", 1));
    var totals = sales.stream()
            .collect(Collectors.groupingBy(Sale::region, TreeMap::new, Collectors.summingInt(Sale::amount)));
    IO.println(totals);
}
```
```text
{north=6, south=7}
```

### Remember
- Start a file directly with `java Sales.java`.
- `java.base` is imported automatically only in compact source files.
- A single import wins over a module import.

### Common wrong answers
- "Java now has functions outside of classes." The compiler still puts them into a class. They are methods of that hidden class.
- "Module imports need a module-info file." They also work in normal code on the class path.

### Follow-ups
- **Does a module import make the program larger or slower?** No. Like every import, it only helps the compiler to find names.
- **Can a program of several files be started without compiling it first?** Yes, since Java 22. The launcher compiles other needed source files automatically.

## What is a preview feature, and which ones are in Java 25?
id: preview-features
level: advanced
type: concept

### Short answer
A preview feature is completely specified and implemented, but it may still change or disappear. It needs `--enable-preview` at compile time and at run time. In Java 25, structured concurrency and primitive types in patterns are the best-known ones. I try them in experiments, not in production.

### Explanation
The preview phase collects experience before a feature becomes permanent. This works: string templates were a preview in 21 and 22 and were then removed completely.

Class files compiled with previews are marked. They run only on **exactly the same** feature version. A program built with previews of 25 does not start on 26. This makes them unsuitable for libraries and for services that should be upgraded easily.

The two important ones in Java 25:

- **Structured concurrency** (fifth preview). Subtasks belong to a block. If one fails, the others are cancelled, and no subtask lives longer than the block. In Java 25, the API was changed: a scope is opened with `StructuredTaskScope.open(...)` and a `Joiner` defines when it is finished.
- **Primitive types in patterns** (third preview). `case int i when i > 100` becomes possible, and `instanceof int` tests whether a conversion loses information.

Also in preview are stable values, which are lazy constants, and an API for PEM texts of keys and certificates. The Vector API is an **incubator** module, a different state for APIs in development.

### Example
```java fragment
// Java 25 with --enable-preview. Not final.
Response load(String customerId) throws InterruptedException {
    try (var scope = StructuredTaskScope.open()) {
        Subtask<Customer> customer = scope.fork(() -> customers.find(customerId));
        Subtask<List<Order>> orders = scope.fork(() -> orderClient.list(customerId));
        scope.join();   // waits for both, throws if one failed
        return new Response(customer.get(), orders.get());
    }
}
```

### Remember
- `--enable-preview` for `javac` and `java`.
- Class files are tied to one version.
- A preview can be removed. String templates are the example.

### Common wrong answers
- "Preview means unstable or buggy." The implementation has full quality. The **design** is not final.
- "Structured concurrency came with virtual threads in 21 as a final feature." Virtual threads are final since 21. Structured concurrency is still a preview in 25.

### Follow-ups
- **What do you use in production instead of structured concurrency?** An `ExecutorService` in a `try` block, with futures that you cancel yourself after an error.
- **How do you find out the state of a feature?** Look at its JEP, the proposal document of the OpenJDK project. It names the version and the state.

## Can a complete switch over a sealed type still fail at run time?
id: match-exception
level: advanced
type: tricky

### Short answer
Yes. If the sealed type got a new subtype and only that part was compiled again, the old `switch` meets a type that it does not know and throws a `MatchException`. The same exception appears if an accessor of a record fails while a pattern reads it. And `null` gives a `NullPointerException` without `case null`.

### Explanation
The compiler checks completeness with the classes that it sees **at that moment**. At run time, another version of a library may be on the class path. The compiler therefore adds a hidden branch that throws. The program stops with a clear error and does not continue with a wrong value.

This gives a rule for library authors. Adding a permitted subtype to a public sealed type is a **breaking change** for users with a complete `switch`: their source no longer compiles, and old class files can fail. The same is true for a new constant in an enum.

Should you add `default` as protection? It depends on where the type comes from:

- **Own code, compiled together:** no `default`. A compile error is the best message.
- **Type from a library or a protocol with its own versions:** a `default` with a sensible reaction can be right, for example logging and skipping an unknown event.

### Example
```java run
public class Main {
    record Price(long cents, int quantity) {
        public long cents() {
            if (quantity == 0) throw new IllegalStateException("no quantity");
            return cents;
        }
    }
    static String show(Object o) {
        return switch (o) {
            case Price(long cents, int quantity) -> cents + " x " + quantity;
            default -> "other";
        };
    }
    public static void main(String[] args) {
        System.out.println(show(new Price(5, 2)));
        try {
            show(new Price(5, 0));
        } catch (MatchException e) {
            System.out.println(e.getCause().getMessage());
        }
    }
}
```
```text
5 x 2
no quantity
```

### Remember
- Completeness is checked when the code is compiled.
- `MatchException` means an unknown type or a failed accessor.
- A new subtype in a public sealed type breaks users.

### Common wrong answers
- "The switch returns null if nothing matches." A `switch` expression never does this silently.
- "MatchException is a checked exception, so the compiler warns me." It is a `RuntimeException`.

### Follow-ups
- **Why are failures in accessors wrapped?** So that an error during matching can be separated from an error in the code of the case.
- **How do you avoid the problem with several services?** Do not share the sealed Java type as a contract. Read the message into your own type and map unknown kinds to an `Unknown` record.

## You must move a large service from Java 8 to 21 or 25. What is your plan?
id: scenario-migration-plan
level: advanced
type: scenario

A service with 400,000 lines runs on Java 8. It uses an old Spring version, JAXB, some annotation processors and a start script with many JVM flags. Management asks for a plan with low risk.

### Short answer
I separate the runtime from the language. First I update build tools and libraries while still on Java 8, as far as possible. Then I run the tests on the new JDK and repair removed modules, reflection and flags. Only when the service runs stably in production do I raise the language level and use new features step by step.

### Explanation
**1. Take stock.** `jdeps --jdk-internals` shows the use of internal classes. `jdeprscan` finds deprecated and removed APIs. List all JVM flags, agents and native libraries.

**2. Update dependencies.** Libraries that generate or read bytecode are the usual obstacles: Lombok, Mockito, ByteBuddy, ASM, Hibernate, and coverage tools. Each of them must support the class file version of the target.

**3. Repair the known breaks.**

- Java EE modules such as JAXB and JAX-WS were removed in 11. Add them as dependencies.
- JDK internals are closed since 16 and 17.
- `rt.jar`, `tools.jar` and the extension directory are gone since 9.
- CMS was removed in 14, the Nashorn engine in 15. The Security Manager can no longer be switched on since 24.
- Since JDK 23, `javac` does not automatically run annotation processors that it finds on the class path. Configure them explicitly.
- The default charset is UTF-8 since 18. Localized dates and numbers can look different since 9.

**4. Separate the large framework step.** Spring Boot 3 needs at least Java 17 and moves from `javax` to `jakarta`. Do not combine this with the JDK step in one release. A version that runs on both sides, such as Spring Boot 2.7 on Java 17, can be the bridge.

**5. Roll out carefully.** Send a small part of the traffic to the new version, and compare latency, memory and error rate. Go back if needed. This is easy as long as you still compile for Java 8.

Should you stop at 11 and 17? In production, not necessarily. As steps in a test branch they help to separate the problems.

### Example
```java
// Checks the runtime at startup, without parsing a text such as "1.8.0" or "21". Since Java 10.
int version = Runtime.version().feature();
if (version < 21) {
    throw new IllegalStateException("This service needs Java 21 or newer, found " + version);
}
```

### Remember
- Runtime first, language second, framework as its own step.
- Bytecode tools are the first dependencies to update.
- Remove old JVM flags before you compare the performance.

### Common wrong answers
- "Java is backward compatible, so we only change the version number." Public APIs mostly are. Internal classes, removed modules and flags are not.
- "We rewrite the code with records and streams during the migration." This mixes two kinds of risk, and nobody knows afterwards what caused a problem.

### Follow-ups
- **How do you convince management?** Show the end of free or paid updates, security, fewer servers if your own load test proves it, and libraries that no longer support Java 8.
- **What does `--release 8` do on a new JDK?** It compiles for Java 8 and hides newer library methods. JDK 25 still accepts it and prints a warning that it is obsolete.

## After an upgrade, a library fails with InaccessibleObjectException. What do you do?
id: scenario-inaccessible-object
level: advanced
type: scenario

The service ran on Java 11. On Java 21 it stops with: `Unable to make field private final byte[] java.lang.String.value accessible: module java.base does not "opens java.lang" to unnamed module`.

### Short answer
A library uses reflection on a private field of the JDK. Java 9 to 15 only warned about this by default, Java 16 denies it, and since 17 the general permission is gone. I would find the library in the stack trace and update it. Until then, `--add-opens java.base/java.lang=ALL-UNNAMED` keeps the service running.

### Explanation
The strong encapsulation has a purpose. Libraries that depend on private fields stop the JDK from changing them. The field `value` in `String` is a good example: it was a `char[]` until Java 8 and is a `byte[]` since 9.

How to proceed:

1. **Read the message.** It names the module, the package and the member. The stack trace names the library.
2. **Update the library.** Most active projects solved this years ago.
3. **Open only what is needed** if there is no update yet: one package for each option. Write a comment with the reason and a ticket for removal.
4. **Think about all places** where a JVM starts: the container, the test plugin of the build, and scheduled jobs. A missing option in one of them is a typical second failure. For an executable JAR, the manifest entry `Add-Opens` also works.
5. **Check your own code** for `setAccessible(true)` on JDK classes.

`--add-exports` is a different option. It opens public types of an internal package for normal code. For private members you need `--add-opens`.

Similar warnings will come for `sun.misc.Unsafe`. Its memory access methods are deprecated for removal, and Java 24 and later print a warning at the first use.

### Example
```java run
import java.lang.reflect.Field;
import java.lang.reflect.InaccessibleObjectException;

public class Main {
    static class Order { private String id = "A1"; }

    public static void main(String[] args) throws Exception {
        Field own = Order.class.getDeclaredField("id");
        own.setAccessible(true);                       // own code: same module, allowed
        System.out.println(own.get(new Order()));

        Field internal = String.class.getDeclaredField("value");
        try {
            internal.setAccessible(true);
        } catch (InaccessibleObjectException e) {
            System.out.println("closed: " + Object.class.getModule().getName());
        }
        System.out.println(Object.class.getModule().isOpen("java.lang", Main.class.getModule()));
    }
}
```
```text
A1
closed: java.base
false
```

### Remember
- Warning until 15, denied by default in 16, no general switch since 17.
- `--add-opens` for private members, `--add-exports` for public types.
- The option must be set for every JVM, also for tests.

### Common wrong answers
- "Use `--illegal-access=permit`." Since Java 17 this option is ignored and only prints a warning.
- "Go back to Java 11." It moves the problem to a later date and keeps an old library in the system.

### Follow-ups
- **How can a library avoid reflection on private fields?** With public APIs, `MethodHandles.Lookup` objects given by the owner, or code generated during the build.
- **Why does it work for your own classes without options?** Code on the class path is in the unnamed module, and all its packages are open.

## What does this program print? A text block with escapes
id: output-text-block
level: basic
type: output

```java
public class Main {
    public static void main(String[] args) {
        String letter = """
                Dear:\s
                  Mia \
                Berg
                "Order" ready""";
        System.out.println(letter.replace(' ', '.'));
        System.out.println(letter.lines().count());
        System.out.println(letter.endsWith("\n"));
    }
}
```

### Short answer
It prints `Dear:.`, then `..Mia.Berg`, then `"Order".ready`, then `3` and `false`. The common indentation is removed, `\s` keeps a space at the end of a line, and `\` at the end of a line joins it with the next one.

### Explanation
The compiler works in three steps:

1. Line ends become `\n` on every operating system.
2. The common indentation is removed, together with **all spaces at the end of each line**. The line with the closing quotes counts for the indentation if the quotes stand alone on it.
3. Escapes are translated **last**. For this reason, the space from `\s` survives step 2.

The line with `Mia` has two spaces more than the others, and these stay. The space before the `\` also stays, because the line ends with the backslash and not with the space.

The closing quotes stand directly after `ready`, so there is no line break at the end. Simple quotes need no escape. Three quotes in a row need one: `\"""`.

A text block is a normal `String` constant. For SQL, never insert user input with `formatted`. Use parameters of a prepared statement.

### Example
```java run
public class Main {
    public static void main(String[] args) {
        String letter = """
                Dear:\s
                  Mia \
                Berg
                "Order" ready""";
        System.out.println(letter.replace(' ', '.'));
        System.out.println(letter.lines().count());
        System.out.println(letter.endsWith("\n"));
    }
}
```
```text
Dear:.
..Mia.Berg
"Order".ready
3
false
```

### Remember
- First remove indentation, then translate escapes.
- The position of the closing quotes decides the indentation and the last line break.
- `\s` protects spaces at the end, `\` joins lines.

### Common wrong answers
- "The indentation of the source code is part of the string." Only the part beyond the common indentation is.
- "Text blocks replace placeholders with variables." Java has no string interpolation. Use `formatted`.

### Follow-ups
- **What happens if you mix tabs and spaces?** Each counts as one character, so the common indentation can be smaller than it looks. Use only one kind.
- **Is a text block equal to the same normal literal?** Yes, even with `==`, because both are constants in the string pool.

## What does this program print? switch with null and guards
id: output-switch-null
level: intermediate
type: output

```java
public class Main {
    static String kind(Object o) {
        return switch (o) {
            case null -> "nothing";
            case String s when s.isBlank() -> "blank";
            case String s -> "text " + s.length();
            case Integer i when i > 100 -> "large";
            case Integer _ -> "number";
            default -> o.getClass().getSimpleName();
        };
    }
    public static void main(String[] args) {
        System.out.println(kind(null) + ", " + kind("  ") + ", " + kind(100) + ", " + kind(500L));
        String status = null;
        try {
            switch (status) {
                case "PAID" -> System.out.println("paid");
                default -> System.out.println("default");
            }
        } catch (NullPointerException e) {
            System.out.println("NPE");
        }
    }
}
```

### Short answer
It prints `nothing, blank, number, Long` and then `NPE`. In the first `switch`, `case null` handles `null`. In the second one, there is no `case null`, and `default` does not match `null`, so a `NullPointerException` is thrown.

### Explanation
- `100` is not greater than 100, so the condition fails and the next case `Integer _` matches.
- `500L` is a `Long`. No conversion to `Integer` happens in type patterns, so `default` runs.
- For compatibility, a `switch` without `case null` still throws for `null`, as it did before Java 21. This is true for old and new forms, and also with `default`.

If `null` should be treated like an unknown value, write `case null, default ->`. This is the only combination in which `null` can share a case.

Think about whether `null` should arrive at this place at all. Often it is better to reject it at the entry of the method. An exception is then a useful signal, not a problem to hide.

### Example
```java run
public class Main {
    static String kind(Object o) {
        return switch (o) {
            case null -> "nothing";
            case String s when s.isBlank() -> "blank";
            case String s -> "text " + s.length();
            case Integer i when i > 100 -> "large";
            case Integer _ -> "number";
            default -> o.getClass().getSimpleName();
        };
    }
    public static void main(String[] args) {
        System.out.println(kind(null) + ", " + kind("  ") + ", " + kind(100) + ", " + kind(500L));
        String status = null;
        try {
            switch (status) {
                case "PAID" -> System.out.println("paid");
                default -> System.out.println("default");
            }
        } catch (NullPointerException e) {
            System.out.println("NPE");
        }
    }
}
```
```text
nothing, blank, number, Long
NPE
```

### Remember
- `default` does not include `null`.
- `case null, default` handles both.
- Type patterns do not convert numbers.

### Common wrong answers
- "The second switch prints default." This is the most common wrong expectation about `switch` and `null`.
- "`kind(500L)` prints large." A `Long` is not an `Integer`, although the value would fit.

### Follow-ups
- **Does `case String s` match a null value?** Not at the top level of a `switch`. Only `case null` does.
- **Does `null instanceof String s` throw?** No, it is simply `false`, and `s` is not available.

## What does this program print? Sequenced collections and reversed views
id: output-sequenced
level: intermediate
type: output

```java
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        var steps = new LinkedHashSet<>(List.of("pay", "pack", "ship"));
        steps.addFirst("ship");
        System.out.println(steps + " " + steps.getLast());

        List<Integer> amounts = new ArrayList<>(List.of(3, 1, 2));
        List<Integer> back = amounts.reversed();
        amounts.add(9);
        System.out.println(back);
        back.removeFirst();
        System.out.println(amounts);

        try {
            new TreeSet<>(amounts).addFirst(0);
        } catch (UnsupportedOperationException e) {
            System.out.println("not possible");
        }
    }
}
```

### Short answer
It prints `[ship, pay, pack] pack`, then `[9, 2, 1, 3]`, then `[3, 1, 2]`, and finally `not possible`. `addFirst` moves an existing element of a `LinkedHashSet` to the front. `reversed()` is a live view, so both lists show each other's changes. A `TreeSet` decides positions itself and refuses `addFirst`.

### Explanation
Java 21 added three interfaces: `SequencedCollection`, `SequencedSet` and `SequencedMap`. They give one common name to operations that had a different form in each class: `list.get(0)`, `deque.getFirst()`, `sortedSet.first()`. For a `LinkedHashSet`, there was no direct way to get the last element.

Details for the discussion:

- `reversed()` costs O(1), because nothing is copied. You can use it in a loop or a stream.
- `getFirst` on an empty collection throws `NoSuchElementException`, not `IndexOutOfBoundsException`.
- `HashSet` and `HashMap` are not sequenced, because they have no defined order.
- For a `LinkedHashMap` there are `putFirst`, `firstEntry`, `pollFirstEntry` and `sequencedKeySet`.

There is a trap when you compile. With JDK 21 and `-target 17`, a call of `list.getFirst()` compiles, and then fails on Java 17 with `NoSuchMethodError`. `--release 17` reports it at compile time.

### Example
```java run
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        var steps = new LinkedHashSet<>(List.of("pay", "pack", "ship"));
        steps.addFirst("ship");
        System.out.println(steps + " " + steps.getLast());

        List<Integer> amounts = new ArrayList<>(List.of(3, 1, 2));
        List<Integer> back = amounts.reversed();
        amounts.add(9);
        System.out.println(back);
        back.removeFirst();
        System.out.println(amounts);

        try {
            new TreeSet<>(amounts).addFirst(0);
        } catch (UnsupportedOperationException e) {
            System.out.println("not possible");
        }
    }
}
```
```text
[ship, pay, pack] pack
[9, 2, 1, 3]
[3, 1, 2]
not possible
```

### Remember
- `reversed()` is a view in both directions.
- `addFirst` on a `LinkedHashSet` moves an existing element.
- Sorted sets refuse `addFirst` and `addLast`.

### Common wrong answers
- "`addFirst` does nothing, because `ship` is already in the set." `add` would do nothing. `addFirst` and `addLast` change the position.
- "`back` still has three elements." It would be so for a copy, for example `List.copyOf(amounts.reversed())`.

### Follow-ups
- **How do you reverse a list for a caller who must not see later changes?** Return `List.copyOf(list.reversed())`.
- **Did sequenced collections break existing code?** In rare cases. A class of your own that implements both `List` and `Deque` must now override `reversed()`, because it inherits two versions.

## Coding: evaluate and simplify an expression with sealed types
id: coding-expression
level: intermediate
type: coding

Model arithmetic expressions for a price formula: a number, a variable, a sum and a product. Write three methods.

- `eval(expr, values)` calculates the result with a map of variable values
- `simplify(expr)` applies the rules `x + 0 = x`, `x * 1 = x` and `x * 0 = 0`, for both orders and at all levels
- `show(expr)` prints it with brackets, for example `((price * 2) + 5)`

An unknown variable must give a clear error. The compiler should report a missing case when someone adds a new kind of expression.

### Short answer
I use a sealed interface with four records. Each operation is one method with a pattern `switch` without `default`. For `simplify`, I first simplify both sides and then match the new record with nested patterns. Each method visits every node once, so the time is O(n).

### Explanation
The order inside `simplify` is the difficult part. If you apply the rules **before** simplifying the children, `(x * 0) + 5` becomes `0 + 5` and is not reduced further. Working from the leaves to the root solves this in one pass.

A nested pattern such as `Product(Num(var n), var other) when n == 1` reads almost like the rule in the task. Primitive constants cannot stand inside a record pattern in Java 25, so a condition with `when` is needed.

`eval`, `simplify` and `show` are separate methods, not methods of the records. This is a good fit, because the kinds of expressions are fixed and the operations grow. If you expect many new kinds, a method in the interface would be better.

### Solution
```java run
import java.util.Map;

public class Main {
    sealed interface Expr permits Num, Var, Sum, Product {}
    record Num(long value) implements Expr {}
    record Var(String name) implements Expr {}
    record Sum(Expr left, Expr right) implements Expr {}
    record Product(Expr left, Expr right) implements Expr {}

    static long eval(Expr e, Map<String, Long> values) {
        return switch (e) {
            case Num(var n) -> n;
            case Var(var name) -> {
                Long v = values.get(name);
                if (v == null) throw new IllegalArgumentException("unknown variable " + name);
                yield v;
            }
            case Sum(var l, var r) -> eval(l, values) + eval(r, values);
            case Product(var l, var r) -> eval(l, values) * eval(r, values);
        };
    }
    static Expr simplify(Expr e) {
        return switch (e) {
            case Num n -> n;
            case Var v -> v;
            case Sum(var l, var r) -> switch (new Sum(simplify(l), simplify(r))) {
                case Sum(Num(var n), var x) when n == 0 -> x;
                case Sum(var x, Num(var n)) when n == 0 -> x;
                case Sum s -> s;
            };
            case Product(var l, var r) -> switch (new Product(simplify(l), simplify(r))) {
                case Product(Num(var n), _) when n == 0 -> new Num(0);
                case Product(_, Num(var n)) when n == 0 -> new Num(0);
                case Product(Num(var n), var x) when n == 1 -> x;
                case Product(var x, Num(var n)) when n == 1 -> x;
                case Product p -> p;
            };
        };
    }
    static String show(Expr e) {
        return switch (e) {
            case Num(var n) -> Long.toString(n);
            case Var(var name) -> name;
            case Sum(var l, var r) -> "(" + show(l) + " + " + show(r) + ")";
            case Product(var l, var r) -> "(" + show(l) + " * " + show(r) + ")";
        };
    }
    public static void main(String[] args) {
        Expr price = new Var("price");
        Expr formula = new Sum(new Product(price, new Num(2)), new Num(5));
        System.out.println(show(formula) + " = " + eval(formula, Map.of("price", 10L)));
        Expr complicated = new Sum(new Product(new Num(1), price), new Product(new Var("tax"), new Num(0)));
        System.out.println(show(complicated) + " -> " + show(simplify(complicated)));
        try {
            eval(formula, Map.of());
        } catch (IllegalArgumentException ex) {
            System.out.println(ex.getMessage());
        }
    }
}
```
```text
((price * 2) + 5) = 25
((1 * price) + (tax * 0)) -> price
unknown variable price
```

### Remember
- Simplify the children first, then apply the rule.
- Records and a sealed interface describe the data, `switch` describes the operation.
- Leave out `default`, and the compiler guards new kinds.

### Common wrong answers
- "`case Product(Num(1), var x)` is possible." Constants are not allowed inside record patterns in Java 25.
- "Adding `default -> throw ...` makes it safer." It turns a compile error into an error at run time.

### Follow-ups
- **Is `x * 0 = 0` always correct?** Not for `double`, where `NaN * 0` is `NaN`. And a formula with an unknown variable no longer reports it after simplifying.
- **What if expressions are nested very deeply?** The recursion can end in a `StackOverflowError`. An explicit stack avoids it, at the price of harder code.

## Coding: split a stream into sessions with a Gatherer
id: coding-gatherer-sessions
level: advanced
type: coding

A stream has the minutes at which a customer clicked, in rising order. Clicks belong to the same session if the pause between two neighbors is at most 30 minutes. Return a `Stream<List<Integer>>` with one list for each session.

- `[0, 10, 45, 50, 200]` gives `[0, 10]`, `[45, 50]`, `[200]`
- `[5]` gives `[5]`
- An empty stream gives an empty stream
- It must also work for a stream without an end, if only the first sessions are needed

### Short answer
I write a sequential `Gatherer` with a list as its state. For each click, I check the pause to the last one. If it is too long, I send the finished list to the next stage and start a new one. At the end, the finisher sends the last list. This takes O(n) time and memory for only one session.

### Explanation
`Stream.gather` is final since Java 24. It is for **intermediate** steps what `Collector` is for the last step. A gatherer has up to four parts:

1. **Initializer:** creates the state.
2. **Integrator:** receives the state, one element and the next stage. It returns `false` if no more elements are wanted.
3. **Combiner:** joins two states in parallel streams. A sequential gatherer has none.
4. **Finisher:** sends what is left at the end.

A collector could build the sessions too, but it must read the whole stream first. That is impossible for an endless stream. The gatherer sends each session as soon as it is complete.

Two mistakes are typical. Without the finisher, the last session is lost. And sending the state list itself without a copy is wrong, because the next `clear()` empties the list that was already delivered.

First check whether a ready gatherer fits: `windowFixed`, `windowSliding`, `fold`, `scan` and `mapConcurrent` are in the class `Gatherers`. Sessions depend on the values, so they need their own.

### Solution
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Gatherer;
import java.util.stream.Gatherers;
import java.util.stream.Stream;

public class Main {
    static Gatherer<Integer, ?, List<Integer>> sessions(int maxPause) {
        return Gatherer.<Integer, ArrayList<Integer>, List<Integer>>ofSequential(
                ArrayList::new,
                (open, minute, next) -> {
                    boolean more = true;
                    if (!open.isEmpty() && minute - open.getLast() > maxPause) {
                        more = next.push(List.copyOf(open));
                        open.clear();
                    }
                    open.add(minute);
                    return more;
                },
                (open, next) -> {
                    if (!open.isEmpty()) next.push(List.copyOf(open));
                });
    }
    public static void main(String[] args) {
        System.out.println(Stream.of(0, 10, 45, 50, 200).gather(sessions(30)).toList());
        System.out.println(Stream.of(5).gather(sessions(30)).toList());
        System.out.println(Stream.<Integer>empty().gather(sessions(30)).toList());
        System.out.println(Stream.iterate(0, m -> m + 20).map(m -> m % 60 == 0 ? m * 10 : m * 10 + 1)
                .gather(sessions(30)).limit(2).toList());
        System.out.println(Stream.of(1, 2, 3, 4, 5).gather(Gatherers.windowFixed(2)).toList());
    }
}
```
```text
[[0, 10], [45, 50], [200]]
[[5]]
[]
[[0], [201]]
[[1, 2], [3, 4], [5]]
```

### Remember
- The finisher delivers the last group.
- Copy the state before you send it.
- Return the result of `push`, so that the stream can stop early.

### Common wrong answers
- "Use `map` with a list outside the stream." Side effects like this break with parallel streams, and nobody sends the last group.
- "`Collectors.groupingBy` solves it." It needs a key for each element alone. Here the group depends on the element before.

### Follow-ups
- **What happens in a parallel stream?** A sequential gatherer still processes the elements in order, so the result is right. Other stages may run in parallel.
- **What does `Gatherers.mapConcurrent` do?** It runs a function in virtual threads with a limit on how many run at the same time, and it keeps the order of the elements.
