## What problem does Optional solve, and what does it not solve?
id: purpose
level: basic
type: concept

### Short answer
`Optional` lets a method say in its return type that there may be no result. The caller sees this and has to decide what to do: use a default, throw an exception or skip the step. It does not remove `null` from Java, and it does not explain why the value is missing.

### Explanation
A method `Customer findByEmail(String)` can return `null`, but nothing in the signature shows it. The information is in the documentation, or only in somebody's memory. `Optional<Customer>` moves it into the type, where the compiler and every reader can see it.

The JDK documentation describes the intended use quite narrowly: a **method return type** where there is a clear need to represent "no result", and where `null` is likely to cause errors.

It is important to know the limits:

- A variable of type `Optional` can itself be `null`.
- Old APIs still return `null`.
- The compiler does not force a check. `get()` on an empty `Optional` compiles and throws.
- There is no reason for the missing value. If the caller needs one, use an exception or a result type of your own.

### Example
```java run
import java.util.Map;
import java.util.Optional;

public class Main {
    static final Map<String, String> NAMES = Map.of("mia@shop.test", "Mia");

    static Optional<String> findName(String email) { return Optional.ofNullable(NAMES.get(email)); }

    public static void main(String[] args) {
        System.out.println(findName("mia@shop.test").orElse("guest"));
        System.out.println(findName("tom@shop.test").orElse("guest"));
    }
}
```
```text
Mia
guest
```

### Remember
- It is mainly a tool for communication in an API.
- The caller chooses the reaction, not the method.
- It is designed for return types.

### Common wrong answers
- "Optional prevents every NullPointerException." It helps only where methods use it, and the reference itself can be `null`.
- "All `null` values should be replaced by Optional." Fields, parameters and collections have better solutions.

### Follow-ups
- **Which JDK methods return an Optional?** For example `Stream.findFirst`, `Stream.max`, `ProcessHandle.of` and `Stream.reduce` without a start value.
- **Would you change Map.get to return Optional?** Not in place, because that breaks all callers and costs an object for each lookup. `getOrDefault` covers many cases.

## What is the difference between Optional.of, ofNullable and empty?
id: of-ofnullable-empty
level: basic
type: concept

### Short answer
`Optional.of(x)` needs a value and throws a `NullPointerException` for `null`. `Optional.ofNullable(x)` accepts `null` and then returns an empty `Optional`. `Optional.empty()` returns the empty one directly. I use `of` when `null` would be a bug, and `ofNullable` at the border to code that may return `null`.

### Explanation
The choice between `of` and `ofNullable` is a statement about your expectation. If a value must exist, `of` finds the bug at the place where it happens. If you write `ofNullable` everywhere, a programming error silently becomes "no result", and you search for the cause much later.

`ofNullable` belongs where a value enters from outside: `Map.get`, an old library, a nullable database column, `System.getenv`.

`Optional.empty()` returns one shared object in the current JDK. The documentation does not promise this, so never check for emptiness with `== Optional.empty()`. Use `isEmpty()`, available since Java 11, or `isPresent()`.

### Example
```java run
import java.util.Optional;

public class Main {
    public static void main(String[] args) {
        String coupon = null;
        System.out.println(Optional.ofNullable(coupon));
        System.out.println(Optional.ofNullable(coupon).equals(Optional.empty()));
        try {
            Optional.of(coupon);
        } catch (NullPointerException e) {
            System.out.println("of refuses null");
        }
    }
}
```
```text
Optional.empty
true
of refuses null
```

### Remember
- `of`: the value must exist.
- `ofNullable`: the value may be `null`.
- Test with `isEmpty()`, never with `==`.

### Common wrong answers
- "`of(null)` gives an empty Optional." It throws a `NullPointerException`.
- "Always use `ofNullable`, it is safer." It can hide a bug that `of` would report at once.

### Follow-ups
- **Can an Optional contain null?** No. `null` in the internal field means empty, so a present `null` cannot exist.
- **Is there a public constructor?** No. The class has only static factory methods, so it can reuse the empty object.

## Why is Optional.get discouraged, and what should you use instead?
id: get-or-else-throw
level: basic
type: concept

### Short answer
`get()` throws a `NoSuchElementException` when the `Optional` is empty, but its name sounds harmless. Since Java 10, `orElseThrow()` does the same and says so in its name. Better still is `orElseThrow` with your own exception, or `orElse`, `map` and `ifPresent`, which need no exception at all.

### Explanation
The pair `isPresent()` and `get()` has the same weakness as a `null` check: nothing connects the two calls. After some refactoring the check is gone, and `get()` remains.

Choose the method by the meaning of the missing value:

- **It is normal, and there is a default:** `orElse` or `orElseGet`.
- **It is normal, and nothing needs to be done:** `ifPresent`.
- **The request was wrong:** `orElseThrow(() -> new OrderNotFoundException(id))`. The message then contains the id.
- **It is impossible at this point:** `orElseThrow()` without an argument. It documents the assumption.

`get()` is not deprecated in Java 25. The documentation only recommends `orElseThrow()` as the preferred alternative.

### Example
```java run
import java.util.NoSuchElementException;
import java.util.Optional;

public class Main {
    public static void main(String[] args) {
        Optional<String> invoice = Optional.empty();
        try {
            invoice.get();
        } catch (NoSuchElementException e) {
            System.out.println(e.getMessage());
        }
        try {
            invoice.orElseThrow(() -> new IllegalStateException("Invoice 17 is missing"));
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
No value present
Invoice 17 is missing
```

### Remember
- `orElseThrow()` replaces `get()` since Java 10.
- Give the exception a message with the id of what was missing.
- `isPresent` followed by `get` is a sign that another method fits better.

### Common wrong answers
- "`get()` returns null when it is empty." It throws a `NoSuchElementException`.
- "`get()` was removed." It still exists and is not deprecated.

### Follow-ups
- **When is isPresent fine?** When you only need the boolean answer, for example `return findCoupon(code).isPresent();`.
- **Can orElseThrow throw a checked exception?** Yes. The exception type is a type parameter, so the compiler asks the caller to handle it.

## When do you use map and when flatMap on an Optional?
id: map-flatmap
level: intermediate
type: concept

### Short answer
Use `map` when the function returns a normal value. Use `flatMap` when the function itself returns an `Optional`. With `map` you would then get an `Optional` inside an `Optional`. Both skip the function if there is no value.

### Explanation
The signatures show it. `map` takes a function from `T` to `U` and wraps the result itself. `flatMap` takes a function from `T` to `Optional<U>` and returns this result without another box.

There is one difference that is asked less often. What happens if the function returns `null`?

- `map` treats `null` as "no value" and returns an empty `Optional`. This makes it a good fit for getters of old classes.
- `flatMap` throws a `NullPointerException`, because a method that promises an `Optional` must not return `null`.

The idea is the same as in streams: `flatMap` removes one level of nesting.

### Example
```java run
import java.util.Optional;

public class Main {
    record Customer(String name, String phone) {
        Optional<String> findPhone() { return Optional.ofNullable(phone); }
    }

    public static void main(String[] args) {
        Optional<Customer> mia = Optional.of(new Customer("Mia", "555-01"));
        System.out.println(mia.map(Customer::name));
        System.out.println(mia.map(Customer::findPhone));
        System.out.println(mia.flatMap(Customer::findPhone));
        System.out.println(Optional.of(new Customer("Tom", null)).map(Customer::phone));
    }
}
```
```text
Optional[Mia]
Optional[Optional[555-01]]
Optional[555-01]
Optional.empty
```

### Remember
- Function returns `U`: `map`. Function returns `Optional<U>`: `flatMap`.
- `map` accepts a `null` result, `flatMap` does not.
- An empty `Optional` never calls the function.

### Common wrong answers
- "flatMap is for lists inside an Optional." It is for functions that return an `Optional`.
- "map throws an exception if the Optional is empty." It returns an empty `Optional`.

### Follow-ups
- **Can map change the type?** Yes. `Optional<Order>` can become `Optional<BigDecimal>` with `map(Order::total)`.
- **How do you go from Optional<Order> to its list of items?** `map(Order::items).orElse(List.of())`, which gives a plain list.

## What is the difference between orElse and orElseGet?
id: orelse-orelseget
level: intermediate
type: concept

### Short answer
`orElse` takes a value, so Java calculates it before the call, even if the `Optional` is full. `orElseGet` takes a supplier and calls it only when the `Optional` is empty. For a constant the result is the same. For a database call or anything with a side effect, `orElseGet` is the correct choice.

### Explanation
This is not a special rule of `Optional`. Java always evaluates method arguments first. `orElse(loadDefault())` calls `loadDefault()` and then passes the result to `orElse`.

There are three grades of harm:

1. **A constant**, as in `orElse("guest")`: no harm. This is even slightly simpler than a lambda.
2. **An expensive calculation:** the result is right, but time is lost on every call.
3. **A side effect**, such as creating a record or sending a message: the program is wrong.

A lambda that uses no local variables is normally created once and reused. So there is no reason to avoid `orElseGet` for performance, except in very hot code that you have measured.

### Example
```java run
import java.util.Optional;

public class Main {
    static int calls = 0;
    static String loadDefault() { calls++; return "standard"; }

    public static void main(String[] args) {
        Optional<String> plan = Optional.of("premium");
        String a = plan.orElse(loadDefault());
        System.out.println(a + " " + calls);
        String b = plan.orElseGet(Main::loadDefault);
        System.out.println(b + " " + calls);
    }
}
```
```text
premium 1
premium 1
```

### Remember
- `orElse` for constants and values that already exist.
- `orElseGet` for method calls that cost time or change something.
- The rule comes from Java's argument evaluation, not from `Optional`.

### Common wrong answers
- "`orElse` is lazy, because it returns the first value." Returning is lazy, evaluating the argument is not.
- "`orElseGet` is always better." For a constant it only adds a lambda.

### Follow-ups
- **Does orElse accept null?** Yes, `orElse(null)` is allowed. It is useful when you call an old API that expects `null`.
- **What if the supplier of orElseGet returns null?** Then the result is `null`. There is no check.

## Which methods did later Java versions add to Optional, and why?
id: newer-methods
level: intermediate
type: concept

### Short answer
Java 9 added `or`, `ifPresentOrElse` and `stream`. Java 10 added `orElseThrow()` without an argument, and Java 11 added `isEmpty()`. Before that, a second source, an else branch and the use inside a stream all needed `isPresent()` with `get()`.

### Explanation
- **`or(supplier)`** returns this `Optional` if it has a value, otherwise the one from the supplier. The difference from `orElseGet` is the result: you stay inside an `Optional` and can add a third source.
- **`ifPresentOrElse(action, emptyAction)`** is an if and else for actions. It returns nothing. If you need a value, use `map(...).orElseGet(...)`.
- **`stream()`** gives a stream with one element or none. Its main use is `flatMap(Optional::stream)`, which removes empty results from a stream. In Java 8 this needed `filter(Optional::isPresent).map(Optional::get)`.
- **`orElseThrow()`** is a clear name for what `get()` does.
- **`isEmpty()`** avoids the easily missed `!` in `!o.isPresent()`.

### Example
```java run
import java.util.List;
import java.util.Optional;

public class Main {
    static Optional<String> fromArgs() { System.out.println("args"); return Optional.empty(); }
    static Optional<String> fromEnv() { System.out.println("env"); return Optional.of("eu-west"); }
    static Optional<String> fromFile() { System.out.println("file"); return Optional.of("us-east"); }

    public static void main(String[] args) {
        String region = fromArgs().or(Main::fromEnv).or(Main::fromFile).orElse("local");
        System.out.println(region);
        Optional.empty().ifPresentOrElse(v -> System.out.println(v), () -> System.out.println("nothing"));
        System.out.println(List.of(Optional.of(1), Optional.<Integer>empty(), Optional.of(3))
                .stream().flatMap(Optional::stream).toList());
    }
}
```
```text
args
env
eu-west
nothing
[1, 3]
```

### Remember
- `or` keeps the `Optional`, `orElseGet` leaves it.
- `flatMap(Optional::stream)` drops the empty results.
- `fromFile` was never called, because `or` is lazy.

### Common wrong answers
- "`or` takes an Optional as its argument." It takes a supplier of an `Optional`, so the second source is asked only when needed.
- "`ifPresentOrElse` returns a value." Both of its arguments are actions without a result.

### Follow-ups
- **How do you write or in Java 8?** `o.isPresent() ? o : other()`, or `o.map(Optional::of).orElseGet(() -> other())`.
- **Can the actions in ifPresentOrElse change a local variable?** No. Lambdas can use only effectively final local variables. Use `map` and `orElse` to produce a value.

## Should Optional be used for fields and method parameters?
id: fields-parameters
level: intermediate
type: concept

### Short answer
Normally not. An `Optional` parameter makes every caller wrap the value, and the parameter can still be `null`. Two overloaded methods or a nullable parameter with clear documentation are simpler. For a field, I store the plain value and return an `Optional` from the getter.

### Explanation
**Parameters.** `findOrders(Optional<Status> status)` has three possible inputs: a value, an empty `Optional` and `null`. The method has to handle all three. Callers write `findOrders(Optional.of(OPEN))`, which is noise. Better choices:

- An overload: `findOrders()` and `findOrders(Status status)`.
- For many filters, a parameter object or a builder.

**Fields.** Each field needs an extra object, `Optional` is not `Serializable`, and many frameworks expect the plain type. The class can control its own fields, so a private nullable field is not a danger.

**Record components.** The accessor must have the type of the component. That leaves two choices: use `Optional` as the component type and accept the disadvantages, or keep a nullable component and add a second method. Both are defensible. Explain the trade-off instead of naming a law.

This is a convention, not a rule of the language. Some teams use optional fields in immutable classes that are never serialized, and that works.

### Example
```java
public class Shipment {
    private final String id;
    private String trackingCode;          // null until the parcel is handed over

    public Shipment(String id) { this.id = Objects.requireNonNull(id); }

    public void handOver(String code) { trackingCode = Objects.requireNonNull(code); }

    public String id() { return id; }

    public Optional<String> trackingCode() { return Optional.ofNullable(trackingCode); }
}
```

### Remember
- Return types yes, parameters and fields normally no.
- An `Optional` parameter has three states.
- Nullable field plus `Optional` getter is the usual pattern.

### Common wrong answers
- "The compiler forbids Optional fields." It allows them. Only static analysis tools warn.
- "An Optional parameter protects against null." The caller can pass `null` for the `Optional` itself.

### Follow-ups
- **What about a setter with an Optional?** Avoid it. Offer `setNote(String)` and `clearNote()`, which are easier to read at the call.
- **What about local variables?** They are fine when the value comes from a method that returns an `Optional`. Do not wrap a local value only to avoid an `if`.

## Why do OptionalInt, OptionalLong and OptionalDouble exist?
id: primitive-optionals
level: intermediate
type: concept

### Short answer
They hold a primitive value without boxing. `IntStream.max()` returns an `OptionalInt`, and `average()` returns an `OptionalDouble`. Their API is smaller: there is no `map`, `flatMap`, `filter` or `or`. They are also not related to `Optional` by inheritance.

### Explanation
`Optional<Integer>` needs the box and, for values outside the cache of small integers, an `Integer` object. `OptionalInt` stores an `int` and a flag that says whether a value exists.

The missing methods are the practical problem. If you want to continue with `map`, you have two ways:

- Do the calculation in the stream before you call `max()`.
- Convert with `mapToObj` or `boxed()` before the terminal operation, and work with a normal `Optional`.

An `OptionalInt` also cannot be passed to a method that expects `Optional<Integer>`. For public APIs, `Optional<Integer>` is often easier to use, unless you measured that boxing matters.

`average()` returns an `OptionalDouble`, because the average of no numbers is not defined. `sum()` returns a plain number, because the sum of nothing is 0.

### Example
```java run
import java.util.OptionalInt;
import java.util.stream.IntStream;

public class Main {
    public static void main(String[] args) {
        OptionalInt max = IntStream.of(12, 40, 7).max();
        System.out.println(max + " " + max.getAsInt());
        System.out.println(IntStream.empty().average());
        System.out.println(IntStream.empty().sum());
        String text = IntStream.of(12, 40, 7).boxed().max(Integer::compare)
                .map(m -> "max " + m).orElse("none");
        System.out.println(text);
    }
}
```
```text
OptionalInt[40] 40
OptionalDouble.empty
0
max 40
```

### Remember
- No boxing, but no `map`, `flatMap`, `filter` or `or`.
- Read the value with `getAsInt()` or `orElseThrow()`.
- `sum()` has a natural empty result, `max()` and `average()` do not.

### Common wrong answers
- "OptionalInt extends Optional<Integer>." Both classes are final and unrelated.
- "OptionalInt uses 0 or -1 for empty." A separate boolean marks it, so every `int` is a possible value.

### Follow-ups
- **Is there an OptionalBoolean?** No. The JDK has only the versions for `int`, `long` and `double`, like the primitive streams.
- **What does OptionalInt.empty().equals(Optional.empty()) return?** `false`. They are different classes.

## What does it mean that Optional is a value-based class?
id: value-based
level: advanced
type: concept

### Short answer
It means that only the content counts, not the identity of the object. Code should compare with `equals`, and it must not use `==`, `synchronized` or the identity hash code. This gives the JDK freedom to share or create instances as it likes, and it prepares the class for value classes from Project Valhalla.

### Explanation
Value-based classes are final and immutable, have no public constructor, and define `equals`, `hashCode` and `toString` from their content. Other examples are `LocalDate`, `Duration` and, since Java 16, the wrapper classes such as `Integer`.

The practical effects are:

- `Optional.of("a") == Optional.of("a")` may be `true` or `false`. Do not write code that depends on it.
- `synchronized (optional)` produces a compiler warning since Java 16. In Java 25 the warning belongs to the lint category `identity`, and the older name `synchronization` is an alias.
- `IdentityHashMap`, `WeakReference` and `WeakHashMap` make no sense with such objects, because all of them rely on identity.

The background is a future where the JVM can store such objects without a header and without a reference, directly inside a field or array. That is possible only if nobody depends on identity. Value classes are not a final feature in Java 25, so today you still pay for a normal object.

### Example
```java run
import java.util.Optional;

public class Main {
    public static void main(String[] args) {
        Optional<String> a = Optional.of("EUR"), b = Optional.of("EUR");
        System.out.println(a.equals(b));
        System.out.println(a.hashCode() == "EUR".hashCode());
        System.out.println(Optional.empty().hashCode());
    }
}
```
```text
true
true
0
```

### Remember
- Compare with `equals`, never with `==`.
- Never lock on an `Optional`, a `LocalDate` or an `Integer`.
- The rule exists so that the JVM can optimize later.

### Common wrong answers
- "Value-based means that Optional is stored on the stack." It is a normal object. The compiler may remove the allocation in some cases.
- "`==` works for empty optionals, so it is safe." It works in the current implementation, but the documentation does not promise it.

### Follow-ups
- **Is a record automatically value-based?** No. Records compare by content, but they have identity, and you can lock on them.
- **Can an Optional be used as a map key?** Technically yes, because `equals` and `hashCode` use the content. A plain key is nearly always clearer.

## Why is Optional not Serializable, and what does that mean for DTOs and entities?
id: serialization
level: advanced
type: concept

### Short answer
The designers saw it as a return type, not as a container for stored data, and they did not want to fix a serial form forever. So Java serialization of an object with a non-null `Optional` field fails with `NotSerializableException`. In DTOs and entities I keep the plain value and expose an `Optional` in the getter only where it helps.

### Explanation
The failure is unpleasant because it appears late. The code compiles, unit tests pass, and the error comes when a session is replicated or an object is put into a distributed cache.

Other forms of serialization behave differently:

- **JSON with Jackson 2:** without the module for JDK 8 types, Jackson does not handle an `Optional` as "value or nothing". The module `jackson-datatype-jdk8` adds this. Jackson 3 has the support built in.
- **JPA:** `Optional` is not a basic attribute type of the specification. The common solution is a plain field with field access and a getter that returns `Optional`.
- **PATCH requests:** some teams use `Optional` fields to tell "field missing" (`null`), "field set to null" (empty) and "field has a value" apart. This gives `null` a meaning, and what arrives for a missing field depends on the library version and its settings. A dedicated type is clearer.

Marking the `Optional` field as `transient` stops the exception, but the value is then lost after reading. Store the raw value instead.

### Example
```java run
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Optional;

public class Main {
    record Bad(Optional<String> note) implements Serializable {}
    record Good(String rawNote) implements Serializable {
        Optional<String> note() { return Optional.ofNullable(rawNote); }
    }

    static String write(Object o) {
        try (var out = new ObjectOutputStream(new ByteArrayOutputStream())) {
            out.writeObject(o);
            return "written";
        } catch (IOException e) {
            return e.toString();
        }
    }

    public static void main(String[] args) {
        System.out.println(write(new Bad(Optional.of("gift"))));
        System.out.println(write(new Good("gift")));
    }
}
```
```text
java.io.NotSerializableException: java.util.Optional
written
```

### Remember
- The error appears at run time, not at compile time.
- Store the raw value, return the `Optional`.
- Check how your JSON library treats `Optional` before you use it in a DTO.

### Common wrong answers
- "It works if the content is serializable." The `Optional` object itself is refused.
- "A field of type Optional is needed to express that a database column can be null." A nullable field does that, and mapping tools understand it.

### Follow-ups
- **Does an Optional field that is null serialize?** Yes, a `null` reference can always be written. This makes the bug depend on the data.
- **How do you find such fields early?** With a test that serializes each session class, or with a static analysis rule against `Optional` fields.

## When should an API return Optional, throw an exception or return an empty list?
id: api-design
level: advanced
type: concept

### Short answer
I return `Optional` when the search for one thing may normally find nothing. I throw when the caller broke a rule or cannot continue in a sensible way. For zero to many results I return an empty collection. The question is always whether "missing" is an ordinary answer for this caller.

### Explanation
Often an API offers both forms, and the name tells which one it is:

- `Optional<Order> findOrder(OrderId id)`: missing is an ordinary answer.
- `Order getOrder(OrderId id)`: the order must exist, otherwise `OrderNotFoundException`.

The second is usually one line on top of the first.

Points a senior developer should raise:

- **The reason is lost.** If a payment lookup is empty, was it not found, not permitted, or did the network fail? Never turn a technical error into an empty `Optional`. The caller would treat an outage as "customer has no account".
- **More than one failure:** use a sealed result type, for example `Paid`, `Declined(reason)` and `Unknown`. A `switch` over a sealed type makes the compiler check all cases.
- **Compatibility:** changing a return type from `T` to `Optional<T>` breaks all callers in source and binary form. Add a new method instead.
- **Hot paths:** a low-level library may return `null` or a sentinel value to save allocations. Document it, and do it only after measuring.

### Example
```java run
import java.util.Map;
import java.util.Optional;

public class Main {
    record Order(int id, String status) {}
    static class OrderNotFoundException extends RuntimeException {
        OrderNotFoundException(int id) { super("Order " + id + " does not exist"); }
    }
    static final Map<Integer, Order> STORE = Map.of(7, new Order(7, "PAID"));

    static Optional<Order> findOrder(int id) { return Optional.ofNullable(STORE.get(id)); }
    static Order getOrder(int id) { return findOrder(id).orElseThrow(() -> new OrderNotFoundException(id)); }

    public static void main(String[] args) {
        System.out.println(findOrder(8).map(Order::status).orElse("not found"));
        System.out.println(getOrder(7).status());
        try {
            getOrder(8);
        } catch (OrderNotFoundException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
not found
PAID
Order 8 does not exist
```

### Remember
- `find…` returns `Optional`, `get…` returns the value or throws.
- Never hide a technical failure in an empty `Optional`.
- Several outcomes need their own type, not an `Optional`.

### Common wrong answers
- "Exceptions are slow, so always return Optional." The meaning decides. Exceptions are fine for rare cases.
- "Return Optional<List<T>> to show that nothing was found." The empty list already shows it.

### Follow-ups
- **What do you return if loading fails with an IOException?** Let an exception go to the caller. An empty result would be a false statement.
- **Is Optional<Boolean> a good return type?** Rarely. It has three states without names. An enum with three constants is clearer.

## What does Optional cost at run time, and when does it matter?
id: performance
level: advanced
type: concept

### Short answer
Each present result is one more small object and one more step to the value. In business code that calls a database or a network, this cost does not matter. In a loop with millions of calls it can, and then I measure first. The JIT compiler often removes the allocation when the `Optional` does not leave the compiled method.

### Explanation
On a 64-bit JVM with default settings an `Optional` takes 16 bytes: a 12-byte header and a 4-byte reference. `Optional.empty()` costs nothing extra, because it is shared.

**Escape analysis** can remove the object. If the JIT compiler puts `findOrder` and the following `map` and `orElse` calls into one compiled unit, it sees that the box never leaves this unit. It then keeps the content in registers. This is not guaranteed. It fails when a method is too large to be inlined or when a call site sees many different implementations.

So the honest rule is:

- **As a return type in services:** do not think about the cost.
- **As a field in millions of objects:** the memory is real, because stored objects cannot be removed by the compiler.
- **In parsers, codecs and inner loops:** measure with JMH and an allocation profiler, then decide.

Java Flight Recorder shows allocation by class. If `Optional` is not near the top, there is nothing to gain.

### Example
```java
class PriceIndex {
    private final Map<String, Long> cents = new HashMap<>();

    // Clear for callers, and cheap enough for nearly all code
    Optional<Long> findCents(String product) { return Optional.ofNullable(cents.get(product)); }

    // For an inner loop that was measured: no box, and the default is explicit
    long centsOr(String product, long fallback) {
        Long c = cents.get(product);
        return c == null ? fallback : c;
    }
}
```

### Remember
- One small object for each present result, none for an empty one.
- Escape analysis may remove it, but only for short-lived objects.
- Optional fields cost memory for as long as the object lives.

### Common wrong answers
- "Optional is too slow for production." It is widely used there. The surrounding work is normally far more expensive.
- "The JIT always removes it." Only when inlining and escape analysis succeed.

### Follow-ups
- **Why can a wrong benchmark show no cost at all?** The JIT compiler may remove unused results completely. JMH consumes results to prevent that.
- **Would OptionalLong be better in this example?** It would avoid a boxed result, but the map already stores `Long` objects. The gain would be small.

## Can a variable of type Optional itself be null?
id: null-optional
level: basic
type: tricky

### Short answer
Yes. `Optional` is a normal class, so a variable of this type can be `null`, and a method can return `null` instead of an empty `Optional`. The caller then gets a `NullPointerException` at the first method call. This breaks the promise of the API and should be treated as a bug in the method.

### Explanation
The compiler does not check it. Typical sources are:

- An `Optional` field that was never set.
- A mock in a test. Mockito returns an empty `Optional` for unstubbed methods by default since version 2, but other tools may return `null`.
- A refactoring that changed only the return type and left `return null` in one branch.

Do not defend against it at each call with `if (o != null && o.isPresent())`. That would bring back the problem `Optional` was made for. Repair the method that returns `null`. Static analysis tools find `return null` in such methods reliably.

A related detail: `flatMap` and `or` throw a `NullPointerException` if your function returns `null` instead of an `Optional`.

### Example
```java run
import java.util.Optional;

public class Main {
    static Optional<String> findCoupon(String code) {
        if (code.isBlank()) return null;                 // bug
        return Optional.of(code.toUpperCase());
    }

    public static void main(String[] args) {
        System.out.println(findCoupon("may10").orElse("none"));
        try {
            findCoupon(" ").orElse("none");
        } catch (NullPointerException e) {
            System.out.println("the Optional itself was null");
        }
    }
}
```
```text
MAY10
the Optional itself was null
```

### Remember
- `Optional` gives a convention, not a guarantee by the compiler.
- `return null` in such a method is always a bug.
- Fix the source, not every caller.

### Common wrong answers
- "The compiler turns null into Optional.empty()." There is no such conversion.
- "Wrap it again with Optional.ofNullable(findCoupon(code))." That gives a nested `Optional` and hides the bug.

### Follow-ups
- **How do you enforce it in a team?** With an inspection in the IDE and a rule in the build that forbids `return null` in methods with this return type.
- **What about annotations such as @Nullable?** They work well together: tools check annotated fields and parameters, while `Optional` is used for results.

## Can Optional.map tell a missing value from a value that is null?
id: map-null-lost
level: intermediate
type: tricky

### Short answer
No. `map` turns a `null` result into an empty `Optional`. After that, "the customer does not exist" and "the customer has no phone number" look the same. If the difference matters, I have to handle the first case before I call `map`.

### Explanation
This is convenient in most chains, because the caller wants a phone number and does not care why there is none. It becomes a bug when the two cases need different reactions, for example status 404 for an unknown customer, but an empty field for a missing phone number.

The same effect breaks a rule from functional programming. Applying `map(f)` and then `map(g)` should equal one `map` with both functions combined. If `f` returns `null` and `g` can handle `null`, the results differ: the chain skips `g`, the combined function calls it. In practice this matters when you refactor two steps into one.

### Example
```java run
import java.util.Optional;

public class Main {
    record Customer(String phone) {}
    static String show(String phone) { return phone == null ? "no phone" : phone; }

    public static void main(String[] args) {
        Optional<Customer> known = Optional.of(new Customer(null));
        System.out.println(known.map(Customer::phone).map(Main::show));
        System.out.println(known.map(c -> show(c.phone())));

        Customer c = known.orElseThrow(() -> new IllegalArgumentException("unknown customer"));
        System.out.println(show(c.phone()));
    }
}
```
```text
Optional.empty
Optional[no phone]
no phone
```

### Remember
- A `null` result and a missing input give the same empty result.
- Separate the cases with `orElseThrow` before you continue.
- Combining two `map` calls into one can change the result when `null` is involved.

### Common wrong answers
- "map throws a NullPointerException for a null result." That is `flatMap`. `map` uses `ofNullable`.
- "The result is Optional[null]." An `Optional` can never contain `null`.

### Follow-ups
- **Does Stream.map behave the same way?** No. A stream can contain `null` elements, so `map` keeps them.
- **How does findFirst treat a null element?** `Stream.findFirst` throws a `NullPointerException` if the selected element is `null`.

## What does this program print? Optional with orElse and side effects
id: output-orelse
level: basic
type: output

```java
import java.util.Optional;

public class Main {
    static String create(String name) {
        System.out.println("create " + name);
        return name;
    }

    public static void main(String[] args) {
        Optional<String> found = Optional.of("Mia");
        System.out.println(found.orElse(create("A")));
        System.out.println(found.orElseGet(() -> create("B")));
        System.out.println(found.filter(n -> n.length() > 5).orElseGet(() -> create("C")));
    }
}
```

### Short answer
It prints `create A`, `Mia`, `Mia`, `create C`, `C`, each on its own line. `create("A")` runs although its result is not used. `create("B")` never runs. The filter empties the `Optional`, so `create("C")` is really needed.

### Explanation
In the first line, Java evaluates `create("A")` before it can call `orElse`. This prints the text, and then `orElse` returns the existing value.

In the second line, the lambda is only an object that is passed on. `orElseGet` finds a value and does not call it.

In the third line, `"Mia"` has three characters and does not pass the filter. `filter` returns an empty `Optional`. The original object is unchanged, because an `Optional` is immutable.

### Example
```java run
import java.util.Optional;

public class Main {
    static String create(String name) {
        System.out.println("create " + name);
        return name;
    }

    public static void main(String[] args) {
        Optional<String> found = Optional.of("Mia");
        System.out.println(found.orElse(create("A")));
        System.out.println(found.orElseGet(() -> create("B")));
        System.out.println(found.filter(n -> n.length() > 5).orElseGet(() -> create("C")));
    }
}
```
```text
create A
Mia
Mia
create C
C
```

### Remember
- Arguments are evaluated before the method runs.
- A lambda is evaluated only when somebody calls it.
- `filter` never changes the original `Optional`.

### Common wrong answers
- "create A is not printed, because a value exists." The decision happens inside `orElse`, after the argument was calculated.
- "filter throws if the condition is false." It returns an empty `Optional`.

### Follow-ups
- **How would you notice this bug in a real system?** By unexpected writes or slow reads. A test can count the calls of the creating method with a mock.
- **Is Objects.requireNonNullElse better here?** No. It evaluates its second argument too. `requireNonNullElseGet` takes a supplier.

## What does this program print? Optional chains with or and map
id: output-or-map
level: intermediate
type: output

```java
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Main {
    public static void main(String[] args) {
        Map<String, String> main = new HashMap<>();
        Map<String, String> backup = Map.of("EUR", "1.08");
        main.put("EUR", null);

        Optional<String> rate = Optional.of("EUR")
                .map(main::get)
                .or(() -> Optional.of("EUR").map(backup::get));
        System.out.println(rate);
        System.out.println(rate.map(Double::valueOf).filter(r -> r > 2).isPresent());
        System.out.println(Optional.of("USD").map(backup::get).map(String::length).orElse(-1));
    }
}
```

### Short answer
It prints `Optional[1.08]`, then `false`, then `-1`. The stored `null` in the first map makes the first `map` result empty, so `or` asks the backup. The rate is not above 2. For `USD` the backup has no entry, so `length` is never called.

### Explanation
1. `main.get("EUR")` returns `null`. The key exists, but `map` sees only the `null` result and returns an empty `Optional`.
2. `or` calls its supplier because the `Optional` is empty. The result is the second `Optional`, not a nested one.
3. `Double::valueOf` gives 1.08, the filter removes it, and `isPresent()` is `false`.
4. `backup.get("USD")` returns `null`, so the result is empty. The method reference `String::length` is skipped, and there is no `NullPointerException`.

### Example
```java run
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Main {
    public static void main(String[] args) {
        Map<String, String> main = new HashMap<>();
        Map<String, String> backup = Map.of("EUR", "1.08");
        main.put("EUR", null);

        Optional<String> rate = Optional.of("EUR")
                .map(main::get)
                .or(() -> Optional.of("EUR").map(backup::get));
        System.out.println(rate);
        System.out.println(rate.map(Double::valueOf).filter(r -> r > 2).isPresent());
        System.out.println(Optional.of("USD").map(backup::get).map(String::length).orElse(-1));
    }
}
```
```text
Optional[1.08]
false
-1
```

### Remember
- A `null` from a map lookup becomes an empty `Optional`.
- `or` returns an `Optional`, so you can continue the chain.
- Steps after an empty result are skipped.

### Common wrong answers
- "String::length throws a NullPointerException." The function is not called on an empty `Optional`.
- "The first line prints Optional[Optional[1.08]]." `or` returns the supplied `Optional` directly.

### Follow-ups
- **What would backup.get(null) do?** `Map.of` maps refuse `null` keys, so it throws a `NullPointerException`.
- **Why can the last orElse take an int?** The type at that point is `Optional<Integer>`, and `-1` is boxed to an `Integer`.

## What does this program print? Comparing and nesting Optional objects
id: output-equality
level: advanced
type: output

```java
import java.util.Optional;
import java.util.OptionalInt;

public class Main {
    public static void main(String[] args) {
        Optional<Integer> a = Optional.of(500);
        Optional<Integer> b = Optional.of(499).map(x -> x + 1);
        System.out.println(a.equals(b));
        System.out.println(a.equals(Optional.of(500L)));
        System.out.println(OptionalInt.of(500).equals(a));

        Optional<Optional<String>> nested = Optional.of(Optional.empty());
        System.out.println(nested + " " + nested.isPresent());
        System.out.println(nested.flatMap(x -> x).isPresent());
    }
}
```

### Short answer
It prints `true`, `false`, `false`, then `Optional[Optional.empty] true`, then `false`. `equals` compares the contents, and an `Integer` is never equal to a `Long`. `OptionalInt` is a different class. The outer box is full, because it contains another box, although that one is empty.

### Explanation
`Optional.equals` first checks that the other object is an `Optional`, then compares the contents with `Objects.equals`. So `500` and `499 + 1` are equal, although they are different `Integer` objects. `Integer.equals(Long)` is `false` because the types differ.

The compiler accepts all three comparisons, because `equals` takes `Object`. This makes a wrong comparison easy to miss.

For the nested case, `flatMap(x -> x)` returns the inner `Optional`. This is the standard way to remove one level.

### Example
```java run
import java.util.Optional;
import java.util.OptionalInt;

public class Main {
    public static void main(String[] args) {
        Optional<Integer> a = Optional.of(500);
        Optional<Integer> b = Optional.of(499).map(x -> x + 1);
        System.out.println(a.equals(b));
        System.out.println(a.equals(Optional.of(500L)));
        System.out.println(OptionalInt.of(500).equals(a));

        Optional<Optional<String>> nested = Optional.of(Optional.empty());
        System.out.println(nested + " " + nested.isPresent());
        System.out.println(nested.flatMap(x -> x).isPresent());
    }
}
```
```text
true
false
false
Optional[Optional.empty] true
false
```

### Remember
- Two optionals are equal if their contents are equal.
- `Optional<Integer>`, `Optional<Long>` and `OptionalInt` never equal each other when a value is present.
- `flatMap(x -> x)` flattens a nested `Optional`.

### Common wrong answers
- "The first line is false, because 500 is outside the Integer cache." The cache matters for `==`, not for `equals`.
- "nested.isPresent() is false, because there is no text." It only looks at the outer box.

### Follow-ups
- **Is Optional.<Integer>empty().equals(Optional.<Long>empty()) true?** Yes. Both are empty, and the type parameters do not exist at run time.
- **How do you check for a certain content in one step?** With `o.equals(Optional.of(x))`, or with `o.filter(x::equals).isPresent()`.

## A nightly import creates duplicate customers although they already exist. The code uses Optional. What is wrong?
id: scenario-duplicates
level: intermediate
type: scenario

An import reads customers from a file. After each run the database contains new rows for customers that were already there:

```java
class Importer {
    interface Repository {
        Optional<String> findIdByEmail(String email);
        String insert(String email);
    }
    private final Repository repository;
    Importer(Repository repository) { this.repository = repository; }

    String customerId(String email) {
        return repository.findIdByEmail(email).orElse(repository.insert(email));
    }
}
```

### Short answer
The argument of `orElse` is evaluated on every call, so `insert` runs even when the customer was found. The method returns the correct old id, which hides the problem. I would change it to `orElseGet(() -> repository.insert(email))`, clean up the duplicates and add a unique constraint on the email column.

### Explanation
A good answer covers four parts.

1. **Cause.** Java evaluates arguments before the call. The insert is a side effect, so it happens each time. The returned id is right, and a test that checks only the return value passes.
2. **Fix.** `orElseGet` with a lambda. The insert then happens only for an empty result.
3. **A race remains.** Two threads or two servers can both find nothing and both insert. Only the database can prevent this reliably, with a **unique constraint**. The code handles the violation by reading the row again, or it uses the upsert statement of the database.
4. **Data repair.** Find rows with the same email, decide which one stays, move orders to it, and only then add the constraint.

For prevention, add a test that imports the same file twice and expects the same number of rows. Imports should be **idempotent**: running them again must not change the result.

### Example
```java run
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class Main {
    static final Map<String, String> TABLE = new HashMap<>(Map.of("mia@shop.test", "C1"));
    static int inserts = 0;
    static Optional<String> find(String email) { return Optional.ofNullable(TABLE.get(email)); }
    static String insert(String email) {
        inserts++;
        TABLE.putIfAbsent(email, "C" + (TABLE.size() + 1));
        return TABLE.get(email);
    }

    public static void main(String[] args) {
        String mia = "mia@shop.test", tom = "tom@shop.test";
        System.out.println(find(mia).orElse(insert(mia)) + ", inserts " + inserts);
        inserts = 0;
        System.out.println(find(mia).orElseGet(() -> insert(mia)) + ", inserts " + inserts);
        System.out.println(find(tom).orElseGet(() -> insert(tom)) + ", inserts " + inserts);
    }
}
```
```text
C1, inserts 1
C1, inserts 0
C2, inserts 1
```

### Remember
- Never put a method with a side effect into `orElse`.
- "Find or create" also needs a unique constraint.
- Test imports by running them twice.

### Common wrong answers
- "Make the method synchronized." The bug happens in one thread, and several servers do not share the lock.
- "Check isPresent first and then call orElse." The argument would still be evaluated.

### Follow-ups
- **How do you find other places with this bug?** Search for `orElse(` followed by a call, or use the rule that IDEs and static analysis tools offer for it.
- **What if the insert throws an exception?** With `orElse`, even lookups of existing customers would fail, for example on a read-only replica.

## How would you move an old API that returns null to Optional without breaking its callers?
id: scenario-migration
level: advanced
type: scenario

A shared library has `Customer findCustomer(String id)`, which returns `null` for unknown ids. Forty services use it. Several outages came from missing checks. You want to improve it, but you cannot change all services at once.

### Short answer
I would not change the return type, because that breaks every caller. I would add a new method such as `lookupCustomer` that returns `Optional`, let the old one delegate to it, and mark the old one as deprecated. Then the services move one by one, starting with those that had outages. The old method goes away in a major version.

### Explanation
Changing the return type breaks **source** compatibility, because the code no longer compiles. It also breaks **binary** compatibility: an already compiled service looks for a method with the old return type and fails with `NoSuchMethodError`. The second is worse, since it appears at run time when only the library is updated.

A plan that works:

1. **Add** the new method and put the logic there. The old one becomes `return lookupCustomer(id).orElse(null);`.
2. **Deprecate** the old one with `@Deprecated(since = "4.2", forRemoval = true)`, and name the replacement in the Javadoc.
3. **Move callers** service by service. Look at each one: is a default, an exception or a skipped step correct? A mechanical change to `.get()` gains nothing.
4. **Protect new code:** a rule in the build forbids new uses of the old method, and `return null` in methods with an `Optional` result.
5. **Measure** the remaining uses, and remove the method in the next major version.

If the interface is implemented by other teams, add the new method as a `default` method that wraps the old one. Their classes then keep working.

### Example
```java
interface CustomerDirectory {
    record Customer(String id, String name) {}

    /** Use lookupCustomer. This method returns null for an unknown id. */
    @Deprecated(since = "4.2", forRemoval = true)
    Customer findCustomer(String id);

    default Optional<Customer> lookupCustomer(String id) {
        return Optional.ofNullable(findCustomer(id));
    }
}
```

### Remember
- A new return type is a breaking change, also for compiled code.
- Add, delegate, deprecate, move, remove.
- Every caller needs a decision about the missing case.

### Common wrong answers
- "Overload the method with the same name and parameters." Java does not allow two methods that differ only in the return type.
- "Replace all calls with lookupCustomer(id).get()." The outages stay, only the exception has a new name.

### Follow-ups
- **What would you do about parameters that may be null?** Reject them early with `Objects.requireNonNull`, and document nullable ones, for example with JSpecify annotations.
- **When is it not worth it?** For a private method with two callers, or for a method that never returned `null` in practice.

## Replace nested null checks with an Optional chain
id: coding-null-checks
level: intermediate
type: coding

An old method finds the discount code for an order. Rewrite it with `Optional` and keep the behavior. The data classes stay as they are and may return `null` everywhere.

- Order with a customer in the group `gold ` gives `GOLD`
- Order with a customer without a group gives `STANDARD`
- Order without a customer gives `STANDARD`
- A blank group also gives `STANDARD`
- `null` as the order gives `STANDARD`

### Short answer
I start with `Optional.ofNullable(order)`, call `map` for each getter, and end with `orElse`. `map` handles a `null` from each getter. The check for a blank text becomes a `filter`. The default `STANDARD` then appears only once.

### Explanation
The old version repeats the default in several places or needs a mutable variable. The chain has one straight path and one exit.

Important details:

- `map` is enough here, because the getters return plain values. `flatMap` would be needed for getters that return an `Optional`.
- `strip()` comes before the `filter`, so that a text of spaces counts as blank.
- `toUpperCase(Locale.ROOT)` avoids surprises with the default locale. In Turkish, the small `i` becomes a different capital letter.

Say also when you would **not** do this. For a single check, `if (order == null)` is easier to read and to debug than a chain.

### Solution
```java run
import java.util.Locale;
import java.util.Optional;

public class Main {
    record Group(String name) {}
    record Customer(Group group) {}
    record Order(Customer customer) {}

    static String oldCode(Order order) {
        if (order != null) {
            Customer c = order.customer();
            if (c != null && c.group() != null && c.group().name() != null) {
                String name = c.group().name().strip();
                if (!name.isEmpty()) return name.toUpperCase(Locale.ROOT);
            }
        }
        return "STANDARD";
    }

    static String code(Order order) {
        return Optional.ofNullable(order)
                .map(Order::customer)
                .map(Customer::group)
                .map(Group::name)
                .map(String::strip)
                .filter(n -> !n.isEmpty())
                .map(n -> n.toUpperCase(Locale.ROOT))
                .orElse("STANDARD");
    }

    public static void main(String[] args) {
        Order[] orders = {
            new Order(new Customer(new Group("gold "))), new Order(new Customer(null)),
            new Order(null), new Order(new Customer(new Group("  "))), null
        };
        for (Order o : orders) System.out.println(code(o) + " " + code(o).equals(oldCode(o)));
    }
}
```
```text
GOLD true
STANDARD true
STANDARD true
STANDARD true
STANDARD true
```

Time and extra space are both O(1), apart from the length of the name.

### Remember
- `ofNullable`, then `map` for each getter that may return `null`.
- A condition in the middle becomes a `filter`.
- Compare old and new code with the same inputs before you replace anything.

### Common wrong answers
- "Use Optional.of(order)." It throws for a `null` order.
- "Catch the NullPointerException instead." That also hides real bugs inside the getters.

### Follow-ups
- **How would you log which step was missing?** The chain cannot tell you. Use plain checks, or split the chain at the step that matters.
- **Would you leave the chain in one method?** Yes, up to about this length. A longer one should be split into methods with names from the business domain.

## Return the first available price from several sources, using Optional
id: coding-first-source
level: advanced
type: coding

A shop asks several price sources in a fixed order: contract, campaign, list price. Write a generic method that returns the first result. A source must be asked only if all earlier ones had no result.

- Contract empty, campaign 80, list 100: result 80, and the list price is not asked
- All empty: the result is an empty `Optional`
- No sources at all: also empty

### Short answer
I pass the sources as suppliers of `Optional`, so that nothing runs before it is needed. A loop asks them one by one and returns the first full result. With streams it is `sources.stream().map(Supplier::get).flatMap(Optional::stream).findFirst()`, which is lazy as well.

### Explanation
The central idea is the parameter type. With `firstOf(Optional<T>... results)`, all sources would already have been asked before the method starts. With `Supplier<Optional<T>>`, the method controls the evaluation.

The stream version works because `findFirst` pulls elements one at a time. `map` and `flatMap` run only for as many sources as needed. A `sorted()` in the middle would destroy this, because it needs all elements first.

For two or three fixed sources, `contract().or(this::campaign).or(this::list)` is the shortest form.

The wildcard `Supplier<? extends Optional<? extends T>>` would accept more types. It makes the method harder to read, so add it only if callers need it.

In the worst case all n sources are asked: O(n) calls and O(1) extra space.

### Solution
```java run
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class Main {
    static <T> Optional<T> firstOf(List<Supplier<Optional<T>>> sources) {
        for (Supplier<Optional<T>> source : sources) {
            Optional<T> result = source.get();
            if (result.isPresent()) return result;
        }
        return Optional.empty();
    }

    static <T> Optional<T> firstWithStream(List<Supplier<Optional<T>>> sources) {
        return sources.stream().map(Supplier::get).flatMap(Optional::stream).findFirst();
    }

    static Supplier<Optional<Integer>> source(String name, Integer price) {
        return () -> {
            System.out.println("ask " + name);
            return Optional.ofNullable(price);
        };
    }

    public static void main(String[] args) {
        var sources = List.of(source("contract", null), source("campaign", 80), source("list", 100));
        System.out.println(firstOf(sources));
        System.out.println(firstWithStream(sources));
        System.out.println(firstOf(List.of(source("contract", null))));
        System.out.println(Main.<Integer>firstOf(List.of()));
    }
}
```
```text
ask contract
ask campaign
Optional[80]
ask contract
ask campaign
Optional[80]
ask contract
Optional.empty
Optional.empty
```

### Remember
- Pass suppliers when the work should be lazy.
- `findFirst` on a stream stops early, `sorted` does not.
- The output proves that the list price was not asked.

### Common wrong answers
- "Collect all results and take the first one." It asks every source, although that may be slow or cost money.
- "Use findAny, it is the same." In a parallel stream `findAny` may ignore the order of the sources.

### Follow-ups
- **What if one source throws an exception?** Decide explicitly. For a price it is usually better to fail than to use the wrong source silently.
- **How would you ask all sources at the same time and still respect the order?** Start a task for each source, then read the results in the given order. This costs more calls but less waiting.
