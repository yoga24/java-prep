---
title: Optional
day: 6
minutes: 40
summary: Explain what Optional is for, how its methods treat a missing value, and where it does not belong in an API.
---
## In simple words

An `Optional` is a box that holds **one value or nothing**. A method that returns an `Optional` tells the caller: "Maybe I have no result. Please decide what to do in that case."

Think of a parcel locker. You open your compartment. It contains your parcel, or it is empty. Both are normal. The important point is that you must open the compartment and look. You cannot pretend that you already hold the parcel.

Without `Optional`, a method such as `findCustomer(id)` often returns `null` when nothing is found. The type `Customer` does not show this. The caller forgets the check, and the program fails later with a `NullPointerException`.

With `Optional<Customer>`, the missing case is visible in the type. The caller has to take a step to reach the value:

1. Use another value: `orElse`, `orElseGet`.
2. Throw a clear exception: `orElseThrow`.
3. Do something only if a value exists: `ifPresent`.
4. Continue to calculate with it: `map`, `flatMap`, `filter`.

## In detail

### Creating one

| Call | Result | Use it when |
|---|---|---|
| `Optional.of(x)` | Box with `x`. Throws `NullPointerException` if `x` is `null` | `x` must exist, and `null` would be a bug |
| `Optional.ofNullable(x)` | Box with `x`, or empty if `x` is `null` | `x` comes from an API that may return `null` |
| `Optional.empty()` | The empty box | You know there is no result |

### Working with it

| Method | With a value | Empty | Since |
|---|---|---|---|
| `map(f)` | Box with `f(value)`, or empty if `f` returns `null` | Empty | 8 |
| `flatMap(f)` | The `Optional` that `f` returns | Empty | 8 |
| `filter(p)` | Same box if `p` is true, otherwise empty | Empty | 8 |
| `or(supplier)` | Same box | The `Optional` from the supplier | 9 |
| `stream()` | Stream with one element | Empty stream | 9 |

### Leaving it

| Method | With a value | Empty | Since |
|---|---|---|---|
| `orElse(other)` | The value | `other` | 8 |
| `orElseGet(supplier)` | The value | Result of the supplier | 8 |
| `orElseThrow(supplier)` | The value | Throws the supplied exception | 8 |
| `orElseThrow()` | The value | Throws `NoSuchElementException` | 10 |
| `ifPresent(action)` | Runs the action | Does nothing | 8 |
| `ifPresentOrElse(action, emptyAction)` | Runs the action | Runs the other action | 9 |

`isPresent()` and, since Java 11, `isEmpty()` answer a yes or no question. `get()` does the same as `orElseThrow()`, but its name hides that it can throw. Prefer `orElseThrow()`.

`OptionalInt`, `OptionalLong` and `OptionalDouble` hold primitive values. They avoid boxing, but they have no `map`, `flatMap` or `filter`.

## Internal working

The class is small. It has one final field, and `null` in this field means "empty". There is one shared empty object, which `Optional.empty()` returns.

```java
final class Box<T> {
    private static final Box<?> EMPTY = new Box<>(null);
    private final T value;                      // null means empty

    private Box(T value) { this.value = value; }

    @SuppressWarnings("unchecked")
    static <T> Box<T> ofNullable(T value) {
        return value == null ? (Box<T>) EMPTY : new Box<>(value);
    }

    <U> Box<U> map(Function<? super T, ? extends U> f) {
        return value == null ? ofNullable(null) : ofNullable(f.apply(value));
    }

    T orElse(T other) { return value != null ? value : other; }
}
```

This sketch explains most of the behavior:

- `map` wraps the result with `ofNullable`. So a function that returns `null` leads to an empty result, not to an exception.
- `orElse` is a normal method with a normal argument. Java evaluates arguments **before** the call. So the other value is calculated even if it is not needed.
- `orElseGet` receives a function and calls it only when the box is empty.

```diagram flow A chain over an Optional
findOrder(id) -> flatMap(customer) -> map(email) -> orElse("none")
flatMap(customer) -[empty]-> orElse("none")
```

If one step gives an empty result, the remaining `map`, `flatMap` and `filter` calls do nothing and pass the empty box on. No function of these later steps is called.

### A value-based class

The documentation calls `Optional` **value-based**. Two boxes with equal content are equal and should be treated as interchangeable. The identity of the object has no meaning. Do not compare optionals with `==`, do not lock on them, and do not use their identity hash code. The compiler warns about locking since Java 16.

`Optional` is also final, and it does **not** implement `Serializable`. The designers wanted a return type for methods, not a general container for data.

```diagram layers What belongs where
Return type of a method that searches: Optional fits
Field, parameter, element of a list: use other means
Many results: return an empty list
Failure with a reason: throw an exception
```

## Real-world examples

- **Search by key.** `Optional<Customer> findByEmail(String email)`. Spring Data repositories return `Optional` from `findById`.
- **Streams.** `findFirst`, `findAny`, `min`, `max` and `reduce` without a start value return an `Optional`, because the stream may have no elements.
- **Settings with several sources.** Look at the command line, then at the environment, then at a file, and finally use a default. `or` expresses this order, and later sources are read only when needed.
- **Data with gaps.** An order may have no customer account, and an account may have no address. A chain of `flatMap` and `map` replaces nested `if` statements.
- **JDK methods.** `ProcessHandle.of(pid)` returns an `Optional`, because the process may not exist.

## Code walkthrough

The program looks for the city of an order. Guest orders have no customer, and some customers have no address.

```java run
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class Main {
    record Address(String city) {}
    record Customer(String name, Address address) {
        Optional<Address> findAddress() { return Optional.ofNullable(address); }
    }
    record Order(int id, Customer customer) {
        Optional<Customer> findCustomer() { return Optional.ofNullable(customer); }
    }

    static final Map<Integer, Order> ORDERS = Map.of(
            1, new Order(1, new Customer("Mia", new Address("Oslo"))),
            2, new Order(2, new Customer("Tom", null)),
            3, new Order(3, null));

    static Optional<Order> findOrder(int id) { return Optional.ofNullable(ORDERS.get(id)); }

    static Optional<String> cityOf(int orderId) {
        return findOrder(orderId)
                .flatMap(Order::findCustomer)
                .flatMap(Customer::findAddress)
                .map(Address::city);
    }

    public static void main(String[] args) {
        for (int id = 1; id <= 4; id++) System.out.println(id + ": " + cityOf(id).orElse("unknown"));

        cityOf(1).filter(c -> c.startsWith("O"))
                .ifPresentOrElse(c -> System.out.println("ship to " + c), () -> System.out.println("ask"));

        List<String> cities = List.of(1, 2, 3, 4).stream()
                .map(Main::cityOf).flatMap(Optional::stream).toList();
        System.out.println(cities);

        try {
            findOrder(4).orElseThrow(() -> new IllegalArgumentException("No order 4"));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```

```text
1: Oslo
2: unknown
3: unknown
4: unknown
ship to Oslo
[Oslo]
No order 4
```

1. The records store plain values that may be `null`. The methods `findCustomer` and `findAddress` make the gap visible with an `Optional` return type.
2. `findOrder` uses `ofNullable`, because `Map.get` returns `null` for an unknown key.
3. `flatMap` is used where the function already returns an `Optional`. With `map`, the result would be `Optional<Optional<Customer>>`.
4. `map(Address::city)` fits, because `city()` returns a normal `String`.
5. Orders 2, 3 and 4 fail at three different steps. The caller handles all of them with one `orElse`.
6. `flatMap(Optional::stream)` turns a stream of optionals into a stream of the existing values.
7. `orElseThrow` creates the exception only when it is needed. The message names the missing id.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| The return type shows that a result may be missing | The variable itself can still be `null` if someone writes `return null` |
| Chains replace nested `null` checks | Long chains with lambdas are harder to debug |
| `orElse`, `orElseGet` and `orElseThrow` make the decision explicit | One more object for each result, which can matter in hot loops |
| Works together with streams | It gives no reason why the value is missing |

The main benefit is communication. `Optional` does not remove `null` from Java. It gives API authors a clear way to say "no result is possible here".

## Comparison

| | `null` | `Optional` | Exception | Empty collection |
|---|---|---|---|---|
| Visible in the signature | No | Yes | Only checked exceptions | Yes, by the type |
| Caller can forget it | Easily | Hardly | Unchecked ones, yes | Harmless |
| Explains the reason | No | No | Yes | No |
| Cost | None | One small object | A stack trace | None for `List.of()` |
| Use it for | Private fields and local code | Search for one result | Broken rules and failures | Zero to many results |

| | `Optional<Integer>` | `OptionalInt` |
|---|---|---|
| Boxing | Yes | No |
| `map`, `flatMap`, `filter`, `or` | Yes | No |
| Read the value | `orElseThrow()`, `get()` | `orElseThrow()`, `getAsInt()` |
| Typical source | `Stream<Integer>.max(...)` | `IntStream.max()` |

## Common mistakes

- **Calling `get()` without knowing that a value exists.** This only replaces `NullPointerException` with `NoSuchElementException`.
- **Writing `if (o.isPresent()) use(o.get())` everywhere.** It is a `null` check with more text. Use `ifPresent`, `map` or `orElse`.
- **Using `orElse` with an expensive or changing call.** `orElse(createCustomer())` creates a customer every time. Use `orElseGet(() -> createCustomer())`.
- **Using `Optional.of` for a value that may be `null`.** It throws. `ofNullable` is correct there.
- **Returning `null` from a method with an `Optional` return type.** The caller does not expect it and fails at the first call.
- **Wrapping collections.** `Optional<List<Order>>` has two ways to say "nothing". Return an empty list.
- **Fields and parameters of type `Optional`.** They add a third state, `null`, and cause trouble with serialization.

## Best practices

1. Use `Optional` as a **return type** for a method that may have no result.
2. Never return `null` instead of an empty `Optional`.
3. Prefer `orElseThrow` with a useful message to `get`.
4. Use `orElse` only for constants and values that already exist. Use `orElseGet` for everything else.
5. Unwrap early. Do not pass an `Optional` through many layers.
6. For a simple local check, `if (x != null)` is fine. Do not create an `Optional` only to call `ifPresent` on it.
7. Use `OptionalInt`, `OptionalLong` or `OptionalDouble` when the value comes from a primitive stream.
8. Keep a chain to a few steps, and use method references with clear names.

## Production scenarios

### Each login creates an audit record for a new customer

The code is `repository.findByEmail(mail).orElse(registerCustomer(mail))`. The argument of `orElse` is evaluated in every case, so registration runs for existing customers too.

- **Sign:** database writes on a path that should only read.
- **Fix:** `orElseGet(() -> registerCustomer(mail))`.
- **Prevention:** search the code for `orElse(` followed by a method call, and use a static analysis rule for it.

### Saving a session fails with NotSerializableException

A class with an `Optional<String>` field is stored in a distributed session with Java serialization. `Optional` is not serializable, so writing fails. Store the plain value, which may be `null`, and return `Optional.ofNullable(value)` from the getter.

### The log contains "No value present" and nothing else

`get()` or `orElseThrow()` failed. The message does not say which order or customer was missing. Replace the call with `orElseThrow(() -> new OrderNotFoundException(id))`. The next failure then names the id, and a web layer can turn the exception into status 404.

## Quick revision

- `Optional` holds one value or nothing. It is meant for return types.
- `of` refuses `null`, `ofNullable` accepts it, `empty` is the empty box.
- `map` for a normal result, `flatMap` when the function already returns an `Optional`.
- `orElse` always evaluates its argument. `orElseGet` calls the supplier only when the box is empty.
- Java 9: `or`, `ifPresentOrElse`, `stream`. Java 10: `orElseThrow()`. Java 11: `isEmpty`.
- A `null` result inside `map` gives an empty `Optional`.
- Value-based: compare with `equals`, never with `==`, never lock on it.
- Not `Serializable`. Avoid it for fields, parameters and list elements.
- Primitive optionals have no `map`, `flatMap` or `filter`.
