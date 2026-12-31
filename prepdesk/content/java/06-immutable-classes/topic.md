---
title: Immutable classes
day: 2
minutes: 50
summary: Design classes whose objects never change, explain why they are safe to share between threads, and avoid the leaks that break immutability.
---
## In simple words

An object is **immutable** if nobody can change it after it was created. A `String` is the best-known example. `"mia".toUpperCase()` does not change the text. It creates a new one.

Think of a printed receipt. You cannot edit it. If the amount was wrong, the shop prints a new receipt, and the old one stays as it was. Everybody who holds a copy can trust it.

A mutable object is like a shared whiteboard. It is practical, but whenever you look at it, somebody may have changed it. You have to ask who writes, who reads, and when.

For code, the receipt has three benefits:

1. You can give the object to anybody without fear.
2. Several threads can read it at the same time without locks.
3. You check the content once, when the object is created. After that it stays valid.

## In detail

### The rules

1. **No method changes the state.** There are no setters.
2. **All fields are `private` and `final`.**
3. **No subclass can add mutable behavior.** Make the class `final`, or use a record. Private constructors with factory methods also work.
4. **Copy mutable input.** A list or array that comes in through the constructor is copied.
5. **Never give out mutable internals.** Return a copy or an unmodifiable collection.
6. **Do not let `this` escape** during construction. No other thread and no listener may see a half-built object.

```java
public final class Invoice {
    private final String number;
    private final LocalDate date;
    private final List<String> items;

    public Invoice(String number, LocalDate date, List<String> items) {
        this.number = Objects.requireNonNull(number);
        this.date = Objects.requireNonNull(date);
        this.items = List.copyOf(items);
    }

    public String number() { return number; }
    public LocalDate date() { return date; }
    public List<String> items() { return items; }
}
```

A record does most of this for you. Only the copy remains your job:

```java
public record Invoice(String number, LocalDate date, List<String> items) {
    public Invoice {
        Objects.requireNonNull(number);
        Objects.requireNonNull(date);
        items = List.copyOf(items);
    }
}
```

### final is not enough

`final` protects the **reference**, not the object behind it. A `final List` always points to the same list, but the content of that list can change. This is the most common misunderstanding about the topic.

### Shallow and deep

An object is deeply immutable if everything it can reach is also immutable. `List.copyOf` protects the list itself, not its elements. If the elements are mutable, the object can still change indirectly. Strings, numbers, enums, `java.time` types and records of those are safe elements.

### Changing without changing

An immutable object offers methods that return a changed copy. A common naming style is `withDate(newDate)` or `plusDays(3)`. For many optional values, a **builder** collects them in a mutable object first and creates the immutable one at the end.

## Internal working

### Defensive copies

Without a copy, the caller and your object share one list:

```diagram flow Without a copy, a change outside reaches the object
caller's list -[same object]-> Invoice.items -> total changes later
```

```diagram flow With a copy, both are independent
caller's list -[List.copyOf]-> new list -> Invoice.items
```

Copy **first** and check the copy after that. If you check the original and copy it later, another thread can change it between the two steps.

`List.copyOf` is smart. If the argument is already an immutable list made by `List.of` or `List.copyOf`, it returns the same object and copies nothing. So calling it again costs almost nothing.

### What final means for threads

Normally, a thread that sees a new object without synchronization may see its fields still with default values. The Java memory model makes an exception for `final` fields: when the constructor has finished and `this` did not escape, every thread that gets the reference sees the correct values of the final fields. This also covers what is reachable through them, as it was at the end of the constructor.

```diagram layers Who sees what without synchronization
Final fields: always the values from the constructor
Normal fields: maybe 0 or null, maybe the new values
The reference itself: maybe the old object, maybe the new one
```

The last line is important. Immutable objects are safe to read, but a thread may still hold an **old** version. The variable that points to the current version needs `volatile` or an `AtomicReference`.

### View or copy

| Call | Result | Shows later changes of the source |
|---|---|---|
| `Collections.unmodifiableList(list)` | Read-only view | Yes |
| `List.copyOf(list)` | Independent, unmodifiable list | No |
| `List.of(a, b)` | Unmodifiable list | There is no source |
| `stream.toList()` | Unmodifiable list, `null` allowed | No |

An unmodifiable view only blocks the way through itself. Anybody who has the original list can still change it.

### How deep the protection goes

Reflection can write a `final` instance field of a normal class after `setAccessible(true)`. It cannot do so for records, hidden classes or `static final` fields. So immutability in Java is a strong agreement, not a security barrier for hostile code in the same process.

## Real-world examples

- **`java.time`.** `LocalDate`, `Instant` and `Duration` are immutable. They replaced `Date` and `Calendar`, where a shared object could be changed by accident.
- **Money and other values.** An amount that changes after an invoice was sent would be a serious error.
- **Configuration.** Settings are loaded into an immutable object. A reload creates a new object and swaps one reference.
- **Messages and events.** An event describes something in the past, and the past does not change. Several consumers can read the same object.
- **Keys and cache entries.** A key with a stable hash code is never lost, and a cached value cannot be damaged by one of its users.

## Code walkthrough

The program shows a leaking class and a correct one with the same data.

```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static final class LeakyCart {
        private final List<Integer> cents;
        LeakyCart(List<Integer> cents) { this.cents = cents; }
        List<Integer> cents() { return cents; }
        int total() { return cents.stream().mapToInt(Integer::intValue).sum(); }
    }

    record Cart(List<Integer> cents) {
        Cart { cents = List.copyOf(cents); }
        int total() { return cents.stream().mapToInt(Integer::intValue).sum(); }
        Cart with(int price) {
            List<Integer> next = new ArrayList<>(cents);
            next.add(price);
            return new Cart(next);
        }
    }

    public static void main(String[] args) {
        List<Integer> input = new ArrayList<>(List.of(500, 250));
        LeakyCart leaky = new LeakyCart(input);
        Cart cart = new Cart(input);

        input.add(9000);
        leaky.cents().add(1);
        System.out.println(leaky.total());
        System.out.println(cart.total());

        Cart bigger = cart.with(100);
        System.out.println(cart.total() + " " + bigger.total());

        try {
            cart.cents().add(1);
        } catch (UnsupportedOperationException e) {
            System.out.println("cannot be changed");
        }
    }
}
```

```text
9751
750
750 850
cannot be changed
```

1. `LeakyCart` has a `private final` field and no setter. It looks immutable, but it is not.
2. `input.add(9000)` changes the cart through the constructor argument. `leaky.cents().add(1)` changes it through the getter. Both doors must be closed.
3. `Cart` copies in the compact constructor. The assignment changes the parameter `cents`, and the record stores that value afterwards.
4. The accessor needs no copy, because `List.copyOf` already returns an unmodifiable list.
5. `with` creates a new cart. The old one still has the total 750.
6. An attempt to change the list fails at once with an exception. The error appears where it is made, not later somewhere else.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| Safe to share between threads without locks | Each change creates a new object |
| Can be used as a key or in a set without risk | Copying large collections takes time and memory |
| Checked once, valid forever | Objects that refer to each other in a cycle are hard to build |
| No defensive copies when passing it on | Some frameworks expect a constructor without arguments and setters |
| Easy to test and to understand | Deeply nested changes need more code |

New objects are cheap in Java. Short-lived objects are created quickly, and the garbage collector handles them well. The cost matters mainly in tight loops and for large collections. That is why `String` has the mutable helper `StringBuilder`.

## Comparison

| | Mutable class | Unmodifiable view | Immutable class |
|---|---|---|---|
| Can the holder change it? | Yes | No | No |
| Can somebody else change it? | Yes | Yes, through the original | No |
| Safe for threads | Only with synchronization | Only if the original never changes | Yes |
| Example | `ArrayList`, `Date` | `Collections.unmodifiableList` | `String`, `LocalDate` |

Ways to create an immutable object:

| Way | Good for | Weak point |
|---|---|---|
| Record | Plain data | All components are visible |
| Final class with constructor | Hidden internals, own checks | More code |
| Static factory method | Names such as `ofCents`, reuse of objects | Harder to find than a constructor |
| Builder | Many optional values | Missing values are found only at run time |

## Common mistakes

- **Trusting `final` alone.** The list behind a final field can still change.
- **Copying only on the way in.** An `ArrayList` returned by a getter opens the second door.
- **Taking a view for a copy.** `Collections.unmodifiableList(input)` still shows later changes of `input`.
- **Forgetting the result.** `date.plusDays(1);` alone does nothing. The new date must be assigned.
- **Keeping arrays or `java.util.Date` in fields** without copying them.
- **Checking before copying.** The checked data may not be the stored data.
- **Calling `clone()` on an untrusted parameter.** If the parameter's class can be extended, a subclass can return anything. Use a constructor or a copy method of a class you know.
- **Registering `this` in the constructor.** Others can see the object before its fields are set.

## Best practices

1. Start every value class as a record. Change it to a class only with a reason.
2. Copy collections with `List.copyOf`, `Set.copyOf` and `Map.copyOf` in the constructor. They also refuse `null` elements.
3. Prefer immutable field types, for example `Instant` instead of `Date`, and `List` instead of an array.
4. Check all arguments in the constructor, so that an invalid object cannot exist.
5. Offer `with` methods for the few changes that are really needed.
6. Publish a changing reference to an immutable object with `volatile` or `AtomicReference`.
7. Keep entities, builders and large buffers mutable. Not everything has to be immutable.
8. Write in the documentation whether a returned collection is a copy or a view.

## Production scenarios

### One customer sees another customer's discount

A cache returns the same `PriceList` object to all requests. One request applies a personal discount directly to the object. From then on everybody gets it, until the cache entry expires.

- **Sign:** the error disappears after a restart and comes back later.
- **Fix:** make the cached class immutable. The discount creates a new object.
- **Prevent:** cache only immutable values.

### Settings are inconsistent for a moment after a reload

A service updates host and port with two setter calls. A request between the two calls uses the new host with the old port. Put both values into one record and replace a single `volatile` reference. Each request reads the reference once and works with that version until the end.

### A report shows wrong dates only under load

A static `SimpleDateFormat` is used by many threads. It has an internal calendar that changes with each call, so results get mixed. `DateTimeFormatter` is immutable and can be shared.

## Quick revision

- Rules: no setters, private final fields, no subclasses, copy in, protect out, no escaping `this`.
- `final` protects the reference, not the content.
- `List.copyOf` copies, `Collections.unmodifiableList` is only a view.
- Copy first, then check.
- Final fields are visible to all threads after the constructor, if `this` did not escape.
- The variable that holds the current version needs `volatile`.
- A record is only shallowly immutable. Copy collections in the compact constructor.
- Changes return a new object: `with…`, `plus…`, or a builder.
- Reflection can change final instance fields of normal classes, but not of records.
