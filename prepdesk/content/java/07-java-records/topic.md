---
title: Java records
day: 2
minutes: 45
summary: Explain what a record generates, how to protect its data in the constructor, and where records fit or do not fit in a real application.
---
## In simple words

A **record** is a short way to write a class that only carries data. You list the parts once, and Java writes the usual code for you.

Think of a printed delivery note. It has fixed fields: order number, customer, date. Once it is printed, nobody changes it. Two notes with the same content say the same thing. If something changes, you print a new note.

A record works like this:

```java
record DeliveryNote(long orderId, String customer) {}
```

This one line gives you:

1. A constructor that takes both values.
2. A method to read each value: `orderId()` and `customer()`.
3. `equals()`, `hashCode()` and `toString()` that use all values.

Records are a normal part of Java since version 16. They were preview features in Java 14 and 15.

## In detail

The list in the parentheses is the **record header**. Each entry is a **component**. The compiler creates these members from the header:

| Member | What it looks like | Can you write it yourself? |
|---|---|---|
| Field | `private final` for each component | No |
| Accessor | `public`, named like the component: `customer()`, not `getCustomer()` | Yes |
| Canonical constructor | Takes all components in order | Yes, in long or compact form |
| `equals` and `hashCode` | Use all components | Yes |
| `toString` | `DeliveryNote[orderId=7, customer=Mia]` | Yes |

A record also has limits. They are intentional, because the header must describe the complete state:

- It is always `final` and always extends `java.lang.Record`. So it cannot extend another class, and no class can extend it.
- It cannot declare more instance fields and has no instance initializer blocks.
- It can implement interfaces and can have static fields, static methods, instance methods and nested types.
- It can be generic, and it can have annotations.

### Two forms of the canonical constructor

The **compact** form has no parameter list. You check or change the parameters, and Java assigns the fields at the end:

```java
record Payment(String currency, long cents) {
    Payment {
        if (cents < 0) throw new IllegalArgumentException("cents must not be negative");
        currency = currency.toUpperCase();
    }
}
```

The **long** form repeats the parameters and assigns each field with `this.cents = cents`. You rarely need it.

All other constructors must call another constructor of the record with `this(...)`. In the end, the canonical constructor always runs. This is a strong property: one place protects every instance.

### Reading the parts with patterns

Since Java 21, a **record pattern** tests the type and takes the record apart in one step:

```java
record Point(int x, int y) {}

static String describe(Object o) {
    return switch (o) {
        case Point(int x, int y) when x == y -> "diagonal " + x;
        case Point(var x, var y) -> x + "/" + y;
        default -> "no point";
    };
}
```

## Internal working

### What the compiler produces

```diagram flow From one line of source to a class
record Point(int x, int y) -> final class extends Record -> private final fields -> constructor and accessors -> equals, hashCode, toString
```

The class file also has a `Record` attribute. It stores the names, types and annotations of the components. Reflection reads it with `Class.isRecord()` and `Class.getRecordComponents()`. Libraries for JSON use this to find the components and their order.

### How equals, hashCode and toString work

The compiler does not write long method bodies for these three methods. It writes one `invokedynamic` instruction. On the first call, the class `java.lang.runtime.ObjectMethods` builds the comparison code. Later calls use it directly. The JDK can improve this code without a new compilation of your classes.

The comparison rule depends on the type of the component:

- Reference types are compared with `Objects.equals`.
- Primitive types are compared with the `compare` method of their wrapper, for example `Double.compare`. So `NaN` equals `NaN`, but `0.0` does not equal `-0.0`.

The exact formula of `hashCode` is not specified. Do not store the number or depend on it.

### The order inside a compact constructor

```diagram flow A compact constructor call
arguments -> your checks and changes -> fields are assigned -> object is ready
```

The fields are assigned **after** your code. During your code, the parameters have the new values, but the fields still hold default values. If you call an accessor such as `cents()` there, it returns 0. Use the parameter `cents`.

### Shallow immutability

```diagram layers What is fixed in record Order(long id, List<String> lines)
Fixed by the record: the value of id, the reference to the list
Not fixed by the record: the content of the list object
```

The fields are final, but the object behind a reference can still change. If a component is a list, copy it in the constructor.

## Real-world examples

- **Request and response bodies.** A record describes the JSON of a REST endpoint in a few lines. Jackson supports records since version 2.12.
- **Composite map keys.** `record PriceKey(String product, String country) {}` has a correct `equals` and `hashCode` at once.
- **Several return values.** A method returns `record Page(List<Order> orders, boolean hasMore) {}` instead of an `Object[]` or a map.
- **Steps in a stream.** A local record holds the order and its calculated total between `map` and `sorted`.
- **Messages and events.** A sealed interface with one record for each event type lets the compiler check that a `switch` handles all of them.
- **Query results.** A read-only query fills records directly and not full entities.

## Code walkthrough

The program defines an order with a check, a copy of the list and a method that "changes" a value.

```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    record Line(String product, int quantity, long cents) {
        long total() { return quantity * cents; }
    }

    record Order(long id, List<Line> lines) {
        Order {
            if (id <= 0) throw new IllegalArgumentException("id must be positive");
            lines = List.copyOf(lines);
        }
        static Order empty(long id) { return new Order(id, List.of()); }

        Order with(Line line) {
            List<Line> more = new ArrayList<>(lines);
            more.add(line);
            return new Order(id, more);
        }
        long total() { return lines.stream().mapToLong(Line::total).sum(); }
    }

    public static void main(String[] args) {
        Order first = Order.empty(7);
        Order second = first.with(new Line("pen", 3, 120));
        System.out.println(first);
        System.out.println(second);
        System.out.println(second.total());
        System.out.println(second.equals(new Order(7, List.of(new Line("pen", 3, 120)))));
        try {
            second.lines().clear();
        } catch (UnsupportedOperationException e) {
            System.out.println("lines are protected");
        }
        try {
            Order.empty(0);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```

```text
Order[id=7, lines=[]]
Order[id=7, lines=[Line[product=pen, quantity=3, cents=120]]]
360
true
lines are protected
id must be positive
```

1. The compact constructor of `Order` checks the id and replaces the parameter `lines` with an unmodifiable copy.
2. `empty` is a static factory. Its name says more than a constructor with one argument.
3. `with` creates a new order. The first order stays empty, as the first line of the output shows.
4. `total` is a normal method. A calculated value does not belong in the header.
5. `equals` compares the id and the list. The list compares its lines, and each `Line` is a record too.
6. The accessor returns the protected copy, so `clear()` fails.
7. The factory uses the same constructor, so the check works there too.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| Very little code, and the header shows the complete state | Every component is public through its accessor |
| `equals` and `hashCode` stay correct when a component is added | Adding a component changes the constructor and breaks callers |
| One constructor protects all instances, even after deserialization | No inheritance from a class and no hidden instance fields |
| Works with patterns in `switch` and `instanceof` | Immutability is only shallow |
| Good map keys and safe to share, if all components are immutable | No built-in way to copy with one changed value in Java 25 |

## Comparison

| | Record | Normal class | Lombok `@Value` | Lombok `@Data` |
|---|---|---|---|---|
| Part of the language | Yes, since 16 | Yes | No, needs a tool at compile time | No, needs a tool at compile time |
| Can fields change? | No | You decide | No | Yes |
| Reading a value | `name()` | Usually `getName()` | `getName()` | `getName()` |
| Can extend a class | No | Yes | Yes | Yes |
| Hidden or calculated fields | No | Yes | Yes | Yes |
| Record patterns | Yes | No | No | No |
| Builder | Write it, or use a library | Write it | `@Builder` | `@Builder` |
| JPA entity | No | Yes | No | Possible, but the generated `equals` causes trouble |

A record and Lombok do not exclude each other. Lombok's `@Builder` also works on records.

## Common mistakes

- **Storing a mutable list without a copy.** The caller keeps the list and can change your record later. Use `List.copyOf`.
- **Using arrays as components.** The generated `equals` compares array references, not content. Use a `List`, or write `equals` and `hashCode`.
- **Calling an accessor inside the compact constructor.** The fields are not assigned yet, so you read 0 or `null`.
- **Writing `this.name = name` in a compact constructor.** This does not compile. Assign the parameter: `name = name.strip()`.
- **Making a JPA entity from a record.** Entities need a constructor without arguments, changeable state and often a subclass as proxy.
- **Putting secrets in a record and logging it.** The generated `toString` prints all components.
- **Using a record for an object with behavior and hidden state.** A connection pool or a service is not data.

## Best practices

1. Check and normalize in the compact constructor. Then no invalid instance can exist.
2. Copy collections with `List.copyOf`, `Set.copyOf` or `Map.copyOf`.
3. Prefer small records. If several components have the same type, use small types such as `CustomerId`.
4. Add named static factories for common cases, and keep the canonical constructor for the complete data.
5. Add methods for calculated values and not extra components.
6. Use local records for steps inside one method.
7. In a public library, think before you publish a record. Its header becomes part of your API.

## Production scenarios

### A password appears in the log files

A login request became a record `LoginRequest(String user, String password)`. A filter logs each request object. The old class had no `toString`, so the log showed only a class name. The record prints everything.

- **First:** remove the log line or mask the value, treat the passwords as exposed, and clean the logs.
- **Then:** override `toString` in the record, or wrap the secret in a type whose `toString` prints `***`.
- **Prevent:** add a test that checks the text of such records.

### A cache returns wrong prices after a while

A record `PriceList(List<Price> prices)` lives in a cache. One caller sorts and filters the returned list and by this changes the cached object. The record gave a false feeling of safety. `prices = List.copyOf(prices)` in the constructor repairs it, and the wrong caller now fails with an `UnsupportedOperationException`.

### A new version of a library breaks other services

A shared library added a component to `CustomerEvent`. Services compiled with the old version fail with `NoSuchMethodError`, because the old constructor no longer exists. The library should keep a second constructor with the old parameters. This keeps constructor calls working, but source code that uses a record pattern with the old number of components no longer compiles.

## Quick revision

- Final since Java 16. Record patterns since Java 21.
- Generated: private final fields, accessors without `get`, canonical constructor, `equals`, `hashCode`, `toString`.
- Always `final`, extends `java.lang.Record`, no extra instance fields. Interfaces are allowed.
- Compact constructor: work with the parameters. Fields are assigned at the end.
- Every other constructor must lead to the canonical one through `this(...)`.
- Immutability is shallow. Copy collections. Avoid arrays.
- Nested and local records are static. They cannot use variables of the method around them.
- Deserialization calls the canonical constructor.
- Not for JPA entities. Good for DTOs, keys, events and query results.
