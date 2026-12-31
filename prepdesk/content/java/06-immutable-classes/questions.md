## What is an immutable class, and how do you write one?
id: rules
level: basic
type: concept

### Short answer
The state of an immutable object cannot change after construction. I make the class final, make all fields private and final, and offer no setters. Mutable arguments are copied in the constructor, and mutable internals are never given out. For plain data I use a record and copy its collections in the compact constructor.

### Explanation
Each rule closes one door:

| Rule | The door it closes |
|---|---|
| No setters | Direct changes by callers |
| `private final` fields | Changes by own code and by accident |
| `final` class | Subclasses that add mutable behavior |
| Copy in the constructor | The caller keeps a reference to the argument |
| Copy or unmodifiable result in getters | The caller receives a reference to the inside |
| No escaping `this` | Others see a half-built object |

Strictly speaking, `final` fields are not required for a class to look immutable. `String` has a hash field that is filled later. But `final` lets the compiler check your intention, and it gives visibility between threads. So leave it out only with a good reason.

Finish with the benefit: such objects can be shared between threads, used as keys and passed to any code, without copies and locks.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Main {
    static final class Order {
        private final String number;
        private final List<String> items;

        Order(String number, List<String> items) {
            this.number = Objects.requireNonNull(number);
            this.items = List.copyOf(items);
        }
        String number() { return number; }
        List<String> items() { return items; }
    }

    public static void main(String[] args) {
        List<String> input = new ArrayList<>(List.of("pen"));
        Order order = new Order("A-1", input);
        input.add("desk");
        System.out.println(order.number() + " " + order.items());
    }
}
```
```text
A-1 [pen]
```

### Remember
- No setters, final fields, final class.
- Copy on the way in, protect on the way out.
- Record plus `List.copyOf` is the shortest form.

### Common wrong answers
- "Make all fields final, and it is done." A final list can still get new elements.
- "Immutable means that the variable cannot be changed." That is `final`. Immutability is about the object.

### Follow-ups
- **Which classes of the JDK are immutable?** For example `String`, `Integer`, `BigDecimal`, `LocalDate`, `UUID` and `Optional`.
- **Is every record immutable?** Only shallowly. The fields are final, but a component such as an `ArrayList` can change.

## When do you need a defensive copy, and how do you make it?
id: defensive-copies
level: basic
type: concept

### Short answer
I need a copy whenever a mutable object crosses the border of my class: as an argument that I store, and as a return value that comes from inside. Lists are copied with `List.copyOf`, arrays with `clone()`. Immutable values such as `String` or `LocalDate` need no copy.

### Explanation
Java passes references. If you store the argument directly, the caller and your object share it. Every later change by the caller changes your object too, without calling any of your methods.

**On the way in:** copy in the constructor, then check the copy.

**On the way out:** if the field already holds an unmodifiable list, return it directly. An array must be copied on each call, because no read-only array exists. This cost is one more reason to prefer lists in an API.

**How deep?** Copy as deep as mutable things go. A list of immutable elements needs one level. An `int[][]` needs a copy of each row.

**When not?** Inside one package, where all code is under your control, a documented agreement may be enough. For very large arrays the copy can be too expensive. Then write clearly that the caller gives up the array and must not touch it again.

### Example
```java
public final class Certificate {
    private final byte[] data;
    private final List<String> hosts;

    public Certificate(byte[] data, List<String> hosts) {
        this.data = data.clone();
        this.hosts = List.copyOf(hosts);
    }

    public byte[] data() { return data.clone(); }   // an array needs a copy each time
    public List<String> hosts() { return hosts; }   // already unmodifiable
}
```

### Remember
- Both directions: in and out.
- Immutable values need no copy.
- Arrays always need one.

### Common wrong answers
- "`this.items = items` is fine, because the field is final." The list is shared with the caller.
- "Return `new ArrayList<>(items)`, that is always best." It works, but it copies on each call and suggests to the caller that changes have an effect.

### Follow-ups
- **Does List.copyOf always copy?** No. If the argument is already such an immutable list, it is returned directly.
- **What does it do with null elements?** It throws a `NullPointerException`. If `null` is a legal element, use `Collections.unmodifiableList(new ArrayList<>(items))`.

## Why are the classes in java.time immutable, unlike Date and Calendar?
id: java-time
level: basic
type: concept

### Short answer
`java.util.Date` has setters, so any code that receives one can change it. People had to copy dates everywhere, and forgot it. The classes in `java.time`, added in Java 8, are immutable. Methods such as `plusDays` return a new object. They can be shared between threads, used as keys and stored without a copy.

### Explanation
A date is a value, like a number. Nobody expects that the number 5 can be changed for everyone who uses it. `Date` broke this expectation, and `Calendar` did too.

A typical bug was a getter that returned the internal `Date`. A caller calculated a deadline with `setTime` and by this changed the contract itself.

The formatter classes show the thread problem. `SimpleDateFormat` stores its working state in fields. If two threads share one instance, results get mixed or exceptions appear. `DateTimeFormatter` has no changing state and is normally kept in a static constant.

Immutability has one typical trap: a forgotten result. `due.plusDays(14);` changes nothing. Static analysis tools can report results that are ignored.

The names help the reader: `of` creates, `with` replaces one part, `plus` and `minus` calculate, `to` converts.

### Example
```java run
import java.time.LocalDate;
import java.util.Date;

public class Main {
    record Contract(LocalDate end) {}

    public static void main(String[] args) {
        Date shared = new Date(0);
        Date sameObject = shared;
        sameObject.setTime(86_400_000L);
        System.out.println(shared.getTime());

        Contract contract = new Contract(LocalDate.of(2026, 1, 31));
        LocalDate reminder = contract.end().minusDays(14);
        System.out.println(contract.end() + " " + reminder);
        System.out.println(contract.end().plusMonths(1));
    }
}
```
```text
86400000
2026-01-31 2026-01-17
2026-02-28
```

### Remember
- Dates are values, and values should not change.
- `DateTimeFormatter` can be shared, `SimpleDateFormat` cannot.
- Always use the returned object.

### Common wrong answers
- "plusDays changes the date." It returns a new one.
- "java.time is only a nicer API." Immutability and thread safety are the important differences.

### Follow-ups
- **How do you work with an old API that needs Date?** Convert at the border with `Date.from(instant)` and `date.toInstant()`.
- **Why does January 31 plus one month give February 28?** The day does not exist in February, so the last valid day is used. This is documented.

## Why should an immutable class be final, and what are the alternatives?
id: why-final-class
level: intermediate
type: concept

### Short answer
If the class can be extended, a subclass can override the methods and return changing values. Code that receives the parent type can then no longer trust it. The alternatives to `final` are private constructors with static factory methods, a record, which is always final, or a sealed type with known subclasses.

### Explanation
A subclass cannot write the parent's private final fields. But callers do not see fields. They see methods, and these can be overridden. An `Amount` subclass with its own mutable field and an overridden `cents()` behaves like a mutable object, although the parent class is perfect.

This is a security question too. If a method checks an argument and uses it afterwards, a hostile subclass can return a different value the second time.

The JDK has examples of both. `String` and the classes in `java.time` are final. `BigInteger` and `BigDecimal` are not, and this cannot be repaired without breaking old code. Code that handles untrusted input has to check for the exact class or make a copy.

**Private constructors** are more flexible than `final`: outside classes cannot extend the class, but you may return different private subclasses and reuse objects, as `Integer.valueOf` reuses small numbers.

**Sealed types** (Java 17) are useful when there are several immutable variants, such as `Paid` and `Refused`.

### Example
```java run
public class Main {
    static class Amount {
        private final long cents;
        Amount(long cents) { this.cents = cents; }
        long cents() { return cents; }
    }

    static class TrickyAmount extends Amount {
        private long calls;
        TrickyAmount() { super(0); }
        @Override long cents() { return ++calls == 1 ? 100 : 1_000_000; }
    }

    static void pay(Amount a) {
        if (a.cents() > 1000) throw new IllegalArgumentException("too much");
        System.out.println("paying " + a.cents());
    }

    public static void main(String[] args) {
        pay(new Amount(500));
        pay(new TrickyAmount());
    }
}
```
```text
paying 500
paying 1000000
```

### Remember
- Overridden methods can break the promise of the parent.
- Final class, private constructor, record or sealed type.
- `BigDecimal` is not final for historical reasons.

### Common wrong answers
- "Private final fields are enough." The subclass does not need to touch them.
- "Final classes are faster, that is the reason." The JIT compiler finds out itself which methods are not overridden. The reason is correctness.

### Follow-ups
- **How do you mock a final class in a test?** Usually you need no mock for a value. Just create it. Mockito can mock final classes, by default since version 5.
- **Is it enough to make the methods final?** It protects these methods, but a subclass can still add its own mutable state and change `equals`.

## What is the difference between an unmodifiable and an immutable collection?
id: unmodifiable-vs-immutable
level: intermediate
type: concept

### Short answer
Unmodifiable means that you cannot change the collection through this reference. Immutable means that nobody can change it. `Collections.unmodifiableList` gives a view of a list that others may still change. `List.copyOf` and `List.of` give an independent list, but its elements may still be mutable.

### Explanation
The difference is who holds the original:

| | `unmodifiableList(x)` | `List.copyOf(x)` | `List.of(...)` | `stream.toList()` |
|---|---|---|---|---|
| Later changes of the source visible | Yes | No | No source | No |
| `null` elements | Allowed | Exception | Exception | Allowed |
| `contains(null)` | Allowed | Exception | Exception | Allowed |
| Since | 1.2 | Java 10 | Java 9 | Java 16 |

A view is not worse, only different. It costs O(1) and always shows the current state. It is good when a class wants to offer a live, read-only look at its own data. It is wrong as protection against a caller who still has the original.

The documentation of the JDK uses the word *unmodifiable* for `List.of` as well, because an element can be mutable. A list is only truly immutable if its elements are.

All of these types implement the normal interface `List`, with `add` and `remove`. An attempt is found at run time by an `UnsupportedOperationException`, not by the compiler. This is an old design decision.

### Example
```java run
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<String> source = new ArrayList<>(List.of("a"));
        List<String> view = Collections.unmodifiableList(source);
        List<String> copy = List.copyOf(source);
        source.add("b");
        System.out.println(view + " " + copy);
        System.out.println(copy == List.copyOf(copy));

        List<StringBuilder> texts = List.of(new StringBuilder("x"));
        texts.get(0).append("y");
        System.out.println(texts);
    }
}
```
```text
[a, b] [a]
true
[xy]
```

### Remember
- View: follows the source. Copy: independent.
- `List.of` and `List.copyOf` refuse `null`.
- The elements decide whether the whole is immutable.

### Common wrong answers
- "Collections.unmodifiableList makes the list immutable." It wraps the list. The original stays changeable.
- "The compiler prevents add on such a list." It throws at run time.

### Follow-ups
- **Does an unmodifiable view make a list safe for threads?** No. If another thread changes the original, readers of the view can fail with a `ConcurrentModificationException` or see wrong data.
- **What does Collectors.toList return?** A list without any guarantee. Today it is an `ArrayList`. Use `toList()` on the stream if it must be unmodifiable.

## Is immutability too expensive because of all the new objects?
id: cost
level: intermediate
type: concept

### Short answer
Usually not. Creating a small object is very cheap in Java, and short-lived objects cost the garbage collector almost nothing. In return you save defensive copies and locks. The cost becomes real when large collections are copied for each small change, or in very hot loops. There I use a builder or a local mutable object.

### Explanation
**Why creation is cheap.** Each thread has its own piece of free memory. Creating an object mostly moves a pointer and sets the fields. A young collection copies only the objects that survive, so dead ones are not touched. The JIT compiler can even remove an object completely if it never leaves a method.

**What you save.** Mutable objects need copies at every border and synchronization between threads. An immutable object can be shared by all users, even in a constant.

**When it hurts.** Adding 10,000 elements to an immutable list one by one, with a complete copy each time, is O(n²). Text concatenation in a loop is the same mistake.

**The standard answer is a mutable helper:** `StringBuilder` for `String`, an `ArrayList` that ends in `List.copyOf`, or a builder. The mutable object lives in one method and one thread, and only the finished result is shared.

There are also *persistent* data structures. A changed version shares most of its nodes with the old one, so a change copies only a small part. The JDK has none, but libraries such as Vavr offer them.

So decide by the use: values, messages, settings and keys are immutable. Large working data that changes all the time stays mutable and hidden in one place.

### Example
```java
static List<String> activeEmails(Map<String, Boolean> users) {
    List<String> result = new ArrayList<>();          // mutable, but only here
    users.forEach((email, active) -> { if (active) result.add(email); });
    return List.copyOf(result);                       // shared, unmodifiable
}
```

### Remember
- Small short-lived objects are cheap.
- Repeated copying of large data is expensive.
- Mutable inside a method, immutable outside.

### Common wrong answers
- "Immutable objects are always slower." Without locks and copies, the complete program can be faster.
- "Every class should be immutable." Entities, buffers and builders have good reasons to change.

### Follow-ups
- **How do you prove that allocation is a problem?** With a profiler such as Java Flight Recorder, which shows where objects are created.
- **What is CopyOnWriteArrayList?** A thread-safe list that creates a new array for each change. It fits lists that are read often and changed rarely, such as listeners.

## How do you change an immutable object? Builders and with methods
id: builders-withers
level: intermediate
type: concept

### Short answer
You do not change it. You create a changed copy. For one or two fields I offer methods such as `withStatus(newStatus)`. For objects with many optional values I use a builder, a mutable helper that collects the values and creates the finished object in `build()`. The checks belong in the constructor, not only in the builder.

### Explanation
**With methods** are good for small changes to an existing object. Each call creates one object and runs all checks again. Java 25 has no built-in syntax for this, so records need hand-written methods.

**A builder** is good for creation. It solves the problem of a constructor with eight parameters, where two texts are easily exchanged. Its weak point: the compiler does not notice a missing value. `build()` throws only at run time. For required values, pass them to the method that creates the builder.

Details that are often asked:

- The builder is mutable and not safe for threads. Use it in one method.
- `build()` may be called twice. The second object must not share a list with the first. `List.copyOf` in the constructor takes care of that.
- A `toBuilder()` method connects both ideas: start from an existing object, change several values, build once.
- With few parameters, a record or a factory method is shorter. A builder for three fields is only extra code.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Main {
    record Mail(String to, String subject, List<String> files) {
        Mail {
            Objects.requireNonNull(to, "to");
            files = List.copyOf(files);
        }
        Mail withSubject(String s) { return new Mail(to, s, files); }
        static Builder to(String address) { return new Builder(address); }

        static final class Builder {
            private final String to;
            private String subject = "(none)";
            private final List<String> files = new ArrayList<>();
            private Builder(String to) { this.to = to; }
            Builder subject(String s) { subject = s; return this; }
            Builder file(String f) { files.add(f); return this; }
            Mail build() { return new Mail(to, subject, files); }
        }
    }

    public static void main(String[] args) {
        Mail.Builder builder = Mail.to("mia@example.com").subject("Invoice").file("a.pdf");
        Mail first = builder.build();
        Mail second = builder.file("b.pdf").build();
        System.out.println(first.files() + " " + second.files());
        System.out.println(first.withSubject("Reminder").subject() + " " + first.subject());
    }
}
```
```text
[a.pdf] [a.pdf, b.pdf]
Reminder Invoice
```

### Remember
- With methods for small changes, builder for creation with many options.
- Required values go into the start of the builder.
- The constructor checks and copies.

### Common wrong answers
- "The builder makes the class immutable." The class must be immutable itself. The builder only makes creation readable.
- "Checks in build() are enough." Other ways to create the object, such as `withSubject`, would skip them.

### Follow-ups
- **Does with... copy the list again?** `List.copyOf` recognizes its own immutable lists and returns the same object, so nothing is copied.
- **What does a chain of five with methods cost?** Five objects, four of them unused. That is normally harmless. A builder avoids it.

## What do final fields guarantee when an object is shared between threads?
id: safe-publication
level: advanced
type: concept

### Short answer
When a constructor finishes and `this` has not escaped, every thread that sees the object also sees the correct values of its final fields, even without synchronization. This includes objects reachable through these fields, as they were at the end of the constructor. For normal fields there is no such promise. The reference itself still needs `volatile` if readers must see the newest object.

### Explanation
**The problem.** `shared = new Config(...)` consists of several steps: reserve memory, write the fields, write the reference. Compiler and processor may reorder them for other threads. A second thread can then see the reference but still read 0 or `null` from the fields.

**The guarantee.** The Java memory model describes a *freeze* of final fields at the end of the constructor. A reader that got the reference afterwards sees at least these values. This is why a `String` is safe even if it is handed over through a data race.

**The limits:**

1. **`this` must not escape.** If the constructor registers a listener or starts a thread, others can see the object before the freeze.
2. **Only the state at the end of the constructor counts.** If a `HashMap` in a final field is changed later, this needs its own synchronization.
3. **No freshness.** Another thread may see the old object for a long time. With a plain field, it may in theory never see the new one.

**Safe publication for all objects**, also for mutable ones, works through: a static initializer, a `volatile` field, an `AtomicReference`, a lock, or a concurrent collection. An object with final fields only is safe without these, but you normally use one of them for freshness.

### Example
```java
public final class ExchangeRates {
    private final Map<String, BigDecimal> rates;   // final: contents visible after construction

    public ExchangeRates(Map<String, BigDecimal> rates) { this.rates = Map.copyOf(rates); }
    public BigDecimal of(String currency) { return rates.get(currency); }
}

class RateService {
    private volatile ExchangeRates current = new ExchangeRates(Map.of());   // volatile: newest version

    void reload(Map<String, BigDecimal> loaded) { current = new ExchangeRates(loaded); }
    BigDecimal rate(String currency) { return current.of(currency); }
}
```

### Remember
- Final fields: correct content without synchronization.
- `volatile` reference: the newest object.
- Never let `this` escape from the constructor.

### Common wrong answers
- "Immutable objects need no volatile anywhere." The object does not. The variable that points to the current object does, if it changes.
- "A constructor is always finished when another thread sees the reference." Not in the memory model, unless the fields are final or the publication is safe.

### Follow-ups
- **Is an object without final fields broken in practice?** Often it works on x86 processors, which reorder little. It can fail on ARM or after JIT optimization. Such bugs are rare and hard to repeat.
- **How do you register a listener safely?** Use a static factory method: create the object completely, then register it and return it.
- **Do records have this guarantee?** Yes. Their component fields are always final.

## How can serialization break an immutable class?
id: serialization
level: advanced
type: concept

### Short answer
Java serialization creates a normal object without calling the constructor of its class. So checks and defensive copies are skipped, and changed bytes can produce an invalid object. Records are safer: they are always created through their canonical constructor. For normal classes, a serialization proxy or a careful `readObject` method is needed, or better, no Java serialization at all.

### Explanation
**What happens.** For a `Serializable` class, the JVM creates the object and sets its fields directly from the stream, even the final ones. Only the constructor without arguments of the first parent that is not serializable is called. An attacker or a damaged file can deliver values that the constructor would have refused, such as an end date before the start date.

**A second attack** uses references. The stream can contain an additional reference to an internal mutable object, for example a `Date` or an array inside your class. The attacker reads this reference and changes the "immutable" object later. The defense is to copy all mutable fields in `readObject`, and this conflicts with `final` fields, because `readObject` cannot assign them.

**Solutions, best first:**

1. Do not use Java serialization for data from outside. Use JSON or another format, and create objects through constructors.
2. Use a record. Reading calls the canonical constructor, so checks and copies run. If the constructor throws, reading fails with an `InvalidObjectException`.
3. Use a proxy: `writeReplace` writes a small helper object, whose `readResolve` calls the normal constructor. The method `readObject` of the real class only throws.

JSON libraries have a similar problem if they create an object without arguments and set its fields by reflection. Configure them to use the constructor.

### Example
```java run
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;

public class Main {
    static final class OldRange implements Serializable {
        final int from, to;
        OldRange(int from, int to) {
            if (from > to) throw new IllegalArgumentException("from > to");
            this.from = from;
            this.to = to;
        }
    }

    record Range(int from, int to) implements Serializable {
        Range { if (from > to) throw new IllegalArgumentException("from > to"); }
    }

    static Object readWithLastByteZero(Object o) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(o); }
        byte[] data = bytes.toByteArray();
        data[data.length - 1] = 0;   // the last byte belongs to the field "to"
        return new ObjectInputStream(new ByteArrayInputStream(data)).readObject();
    }

    public static void main(String[] args) throws Exception {
        OldRange r = (OldRange) readWithLastByteZero(new OldRange(3, 7));
        System.out.println(r.from + " to " + r.to);
        try {
            readWithLastByteZero(new Range(3, 7));
        } catch (IOException e) {
            System.out.println(e);
        }
    }
}
```
```text
3 to 0
java.io.InvalidObjectException: from > to
```

### Remember
- Deserialization skips the constructor of normal classes.
- Records use their canonical constructor.
- Do not read Java serialization from untrusted sources.

### Common wrong answers
- "Final fields cannot be set by deserialization." The JVM does set them, before the object is given to anybody.
- "A private constructor protects the class." It is not called at all.

### Follow-ups
- **What does readResolve do?** It can replace the object that was just read, for example to return the one instance of a singleton.
- **How do you limit what may be read?** With an `ObjectInputFilter`, available since Java 9, which allows only listed classes and sizes.

## Is a class immutable if all of its fields are private and final?
id: final-fields-trap
level: intermediate
type: tricky

### Short answer
Not necessarily. `final` means that the field always points to the same object. If that object is an array, a list or a `Date`, its content can still change, either through a reference kept by the caller or through a getter. The class must also copy or use immutable types.

### Explanation
Check three questions for each field:

1. **Is its type immutable?** `String`, primitives, enums and `java.time` types are fine, and you are done.
2. **If not, who else has a reference?** The caller of the constructor and everybody who called the getter.
3. **Does the class itself change it?** A method such as `addItem` changes a final list without any problem for the compiler.

The opposite is interesting too: a class can be immutable **without** all fields being final. `String` calculates its hash code later and stores it in a normal field. From outside, no difference is visible. This is allowed, but you must know the memory model.

The same is true for a record. Its fields are final and private, but `new Report(new int[] {1})` still gives everybody access to the array.

### Example
```java run
import java.util.Arrays;

public class Main {
    static final class Scores {
        private final int[] values;
        Scores(int[] values) { this.values = values; }
        int[] values() { return values; }
    }

    public static void main(String[] args) {
        int[] input = {1, 2, 3};
        Scores scores = new Scores(input);
        input[0] = 99;
        scores.values()[1] = 77;
        System.out.println(Arrays.toString(scores.values()));
    }
}
```
```text
[99, 77, 3]
```

### Remember
- `final` fixes the reference, not the object.
- Look at the type of each field.
- Two doors: the constructor and the getter.

### Common wrong answers
- "Yes, final means it cannot change." This is true only for primitives and immutable types.
- "Then immutability is impossible with arrays." It is possible, with copies in both directions.

### Follow-ups
- **Can the compiler check deep immutability?** No. Java has no such keyword. Static analysis tools with annotations can help.
- **Is an `Optional<Date>` immutable?** The `Optional` is, but the `Date` inside is not.

## Can reflection change an immutable object?
id: reflection
level: advanced
type: tricky

### Short answer
For normal classes, yes. After `setAccessible(true)`, a non-static final field can be written. For records, hidden classes and static final fields it fails with an `IllegalAccessException`. Modules can block access completely. So immutability protects against mistakes, not against hostile code in the same process.

### Explanation
The permission exists for old frameworks that create an object first and fill its fields later, such as serialization libraries. Its use after the object was shared is dangerous:

- **The change may not be visible.** The compiler copies constants: a final field that is initialized with a literal, such as `final int max = 10`, is replaced by its value in the code that reads it. Reflection changes the field, but the code still shows the old value.
- **The memory guarantee is lost.** Other threads may see the old or the new value.

**What protects you?**

- Records were designed without this exception, so the JIT compiler can trust their fields.
- Strong encapsulation: since Java 16, code outside cannot open the private fields of JDK classes by default. For example, access to the inside of `String` fails with an `InaccessibleObjectException`, unless `--add-opens` allows it.
- Your own modules protect their packages in the same way if they do not open them.

The direction is clear: the JDK plans to make final fields truly final, and Java 26 starts with warnings when reflection changes them (JEP 500). Do not write new code that depends on this.

### Example
```java run
import java.lang.reflect.Field;

public class Main {
    static final class Price {
        private final long cents;
        private final String currency = "EUR";
        Price(long cents) { this.cents = cents; }
        @Override public String toString() { return cents + " " + currency; }
    }

    record Money(long cents) {}

    static void set(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        try {
            f.set(target, value);
            System.out.println(target + ", field contains " + f.get(target));
        } catch (IllegalAccessException e) {
            System.out.println("refused for " + target);
        }
    }

    public static void main(String[] args) throws Exception {
        Price price = new Price(100);
        set(price, "cents", 1L);
        set(price, "currency", "USD");
        set(new Money(100), "cents", 1L);
    }
}
```
```text
1 EUR, field contains 1
1 EUR, field contains USD
refused for Money[cents=100]
```

### Remember
- Final instance fields of normal classes can be written by reflection.
- Records, hidden classes and static final fields refuse it.
- Constants are copied into the code, so a change may stay invisible.

### Common wrong answers
- "Final fields can never be changed." Reflection can, after `setAccessible(true)`.
- "Then immutability is useless." It prevents nearly all real errors, which are mistakes and not attacks.

### Follow-ups
- **Can you still change a static final field by editing its modifiers?** That old trick stopped working in Java 12, because reflection no longer exposes the field `modifiers`.
- **What about sun.misc.Unsafe?** It can write memory directly. Its memory access methods are deprecated for removal since Java 23, and Java 24 prints a warning when they are used.

## Why must you copy an argument before you check it?
id: copy-before-check
level: advanced
type: tricky

### Short answer
Between the check and the copy, another thread can change the argument. Then you have checked one value and stored another. If you copy first and check the copy, nobody else can reach the checked data. This gap is called a time-of-check to time-of-use error.

### Explanation
Look at this order: check that the start is before the end, then copy both `Date` objects. The check passes. Then a second thread calls `end.setTime(0)`. Now the constructor copies an invalid value, and the object breaks its own rule although the constructor contains a correct check.

It needs no attacker. A shared list that is filled by another thread is enough: `isEmpty()` says no, then the list is cleared, then it is copied.

**The same thought explains two more rules:**

- **Do not use `clone()`** for a parameter whose class can be extended. The object may be a subclass whose `clone()` returns something that the caller still controls. `new Date(d.getTime())` is safe. Arrays cannot be extended, so `array.clone()` is fine.
- **Read a mutable value only once.** A subclass of a list can return other elements for each call. After `List.copyOf` you work with your own data.

In a compact constructor of a record, the same order applies: `items = List.copyOf(items);` comes first, then the checks on `items`, which is now the copy.

With immutable parameter types, such as `Instant` instead of `Date`, the problem disappears. This is the best solution.

### Example
```java run
import java.util.AbstractList;
import java.util.List;

public class Main {
    record CheckFirst(List<Integer> cents) {
        CheckFirst {
            for (int c : cents) if (c < 0) throw new IllegalArgumentException("negative");
            cents = List.copyOf(cents);
        }
    }

    record CopyFirst(List<Integer> cents) {
        CopyFirst {
            cents = List.copyOf(cents);
            for (int c : cents) if (c < 0) throw new IllegalArgumentException("negative");
        }
    }

    /** Behaves like a list that another thread changes after it was read once. */
    static List<Integer> changing() {
        return new AbstractList<>() {
            private int reads;
            @Override public Integer get(int index) { return reads++ == 0 ? 5 : -5; }
            @Override public int size() { return 1; }
        };
    }

    public static void main(String[] args) {
        System.out.println(new CheckFirst(changing()));
        System.out.println(new CopyFirst(changing()));
    }
}
```
```text
CheckFirst[cents=[-5]]
CopyFirst[cents=[5]]
```

### Remember
- Copy, then check, then store.
- The check must look at the object that is stored.
- Immutable parameter types avoid the topic.

### Common wrong answers
- "The order does not matter, both lines are in the constructor." Other threads do not wait for your constructor.
- "Make the constructor synchronized." The keyword is not allowed there, and the other thread would not use this lock anyway.

### Follow-ups
- **Is List.copyOf itself safe while another thread changes the list?** It reads the source once, but the result can still be incomplete, or it can throw a `ConcurrentModificationException`. It only guarantees that check and storage use the same data.
- **Where else does this error occur?** With files: a program checks a file and opens it later, and in between somebody replaces it.

## What does this program print? A view and a copy of the same list
id: output-view-copy
level: basic
type: output

```java
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<String> source = new ArrayList<>(List.of("tea"));
        final List<String> same = source;
        List<String> view = Collections.unmodifiableList(source);
        List<String> copy = List.copyOf(source);

        same.add("milk");
        source = new ArrayList<>();
        source.add("salt");

        System.out.println(same);
        System.out.println(view);
        System.out.println(copy);
        view.add("jam");
    }
}
```

### Short answer
It prints `[tea, milk]`, `[tea, milk]`, `[tea]`, and then an `UnsupportedOperationException` ends the program. A final variable still allows changes of the list. The view shows them. The copy does not. The new list assigned to `source` has nothing to do with the others.

### Explanation
Separate variables from objects. At the start there is one `ArrayList`, and `source`, `same` and the inside of `view` point to it.

1. `same.add("milk")` is legal. `final` only forbids a new assignment to `same`.
2. `source = new ArrayList<>()` moves only the variable `source`. The view keeps its reference to the old list, so "salt" never appears.
3. `copy` was created before the change and holds its own data.
4. `view.add` throws. The compiler cannot warn, because the type is still `List`.

The practical lesson: a class that stores `Collections.unmodifiableList(items)` in its constructor is not protected, since the caller plays the role of `same`.

### Example
```java run
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        List<String> source = new ArrayList<>(List.of("tea"));
        final List<String> same = source;
        List<String> view = Collections.unmodifiableList(source);
        List<String> copy = List.copyOf(source);

        same.add("milk");
        source = new ArrayList<>();
        source.add("salt");

        System.out.println(same);
        System.out.println(view);
        System.out.println(copy);
        view.add("jam");
    }
}
```
```text
[tea, milk]
[tea, milk]
[tea]
Exception in thread "main" java.lang.UnsupportedOperationException
```

### Remember
- `final` variable: no new assignment, but changes of the object are possible.
- A view follows the object, not the variable.
- A copy is independent from the moment it is made.

### Common wrong answers
- "The view prints [salt]." The view knows the old list object, not the variable `source`.
- "same.add does not compile, because same is final." Only an assignment to `same` would fail.

### Follow-ups
- **How do you combine both, a private copy that is also unmodifiable?** `List.copyOf(source)`, or `Collections.unmodifiableList(new ArrayList<>(source))` if `null` elements must be allowed.
- **Can view.contains throw?** For this view, no. A list from `List.of` throws a `NullPointerException` for `contains(null)`.

## What does this program print? Ignored results of immutable methods
id: output-ignored-result
level: intermediate
type: output

```java
import java.math.BigDecimal;
import java.time.LocalDate;

public class Main {
    static void extend(LocalDate date) {
        date = date.plusDays(10);
    }

    public static void main(String[] args) {
        LocalDate due = LocalDate.of(2026, 2, 25);
        due.plusDays(1);
        extend(due);
        System.out.println(due);

        BigDecimal total = BigDecimal.ZERO;
        for (int i = 1; i <= 3; i++) total.add(BigDecimal.valueOf(i));
        System.out.println(total);

        String name = " mia ";
        name.strip();
        String loud = name.toUpperCase();
        System.out.println("[" + name + "][" + loud + "]");

        due = due.plusDays(1).withMonth(12);
        System.out.println(due);
    }
}
```

### Short answer
It prints `2026-02-25`, `0`, `[ mia ][ MIA ]` and `2026-12-26`. Methods of immutable objects return a new object and never change the old one. All results without an assignment are lost. Only the last line assigns the result.

### Explanation
- `due.plusDays(1);` creates a date that nobody keeps.
- In `extend`, the parameter is a copy of the reference. The assignment changes only the local variable.
- `total.add(...)` in the loop is a classic bug in invoices. The name `add` suggests a change, as in a list. The right form is `total = total.add(...)`.
- `strip()` returns a new text, so `name` keeps its spaces, and `loud` is made from the original with spaces.
- The chain at the end works, because each call uses the result of the one before, and the final result is assigned.

The compiler accepts an ignored result. Static analysis tools report it for known classes. In your own API, names help: `plus` and `with` sound like a new value, while `add` and `set` sound like a change.

### Example
```java run
import java.math.BigDecimal;
import java.time.LocalDate;

public class Main {
    static void extend(LocalDate date) {
        date = date.plusDays(10);
    }

    public static void main(String[] args) {
        LocalDate due = LocalDate.of(2026, 2, 25);
        due.plusDays(1);
        extend(due);
        System.out.println(due);

        BigDecimal total = BigDecimal.ZERO;
        for (int i = 1; i <= 3; i++) total.add(BigDecimal.valueOf(i));
        System.out.println(total);

        String name = " mia ";
        name.strip();
        String loud = name.toUpperCase();
        System.out.println("[" + name + "][" + loud + "]");

        due = due.plusDays(1).withMonth(12);
        System.out.println(due);
    }
}
```
```text
2026-02-25
0
[ mia ][ MIA ]
2026-12-26
```

### Remember
- Assign the result, or it is lost.
- `BigDecimal.add` does not work like `List.add`.
- A method cannot change the caller's variable.

### Common wrong answers
- "total is 6." Only with `total = total.add(...)`.
- "extend changes the date, because objects are passed by reference." Java copies the reference, and the date itself cannot change.

### Follow-ups
- **How do you sum a stream of BigDecimal values?** `stream.reduce(BigDecimal.ZERO, BigDecimal::add)`. Here the returned value is used in each step.
- **Why can you not write `total = total.add(x)` inside a lambda?** A captured local variable must be effectively final. Use `reduce` or a normal loop.

## What does this program print? A record that holds a mutable map
id: output-shallow-record
level: intermediate
type: output

```java
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    record Basket(Map<String, List<String>> items) {
        Basket { items = Map.copyOf(items); }
    }

    public static void main(String[] args) {
        Map<String, List<String>> source = new HashMap<>();
        source.put("fruit", new ArrayList<>(List.of("apple")));
        Basket basket = new Basket(source);
        int before = basket.hashCode();

        source.put("drinks", List.of("tea"));
        source.get("fruit").add("pear");

        System.out.println(basket.items().size());
        System.out.println(basket.items().get("fruit"));
        System.out.println(before == basket.hashCode());
    }
}
```

### Short answer
It prints `1`, then `[apple, pear]`, then `false`. `Map.copyOf` protects the map, so the new entry "drinks" does not appear. But the inner list is shared with the source and still changes. The record is only shallowly immutable, and even its hash code changes.

### Explanation
`Map.copyOf` copies the entries, that is, references to keys and values. It does not copy the values. The `ArrayList` for "fruit" is one object that both maps know.

So the record breaks its promise one level deeper. The changed hash code shows the practical damage: as a key in a `HashMap`, this basket would be lost.

There are two ways to repair it:

1. Copy each value in the constructor, as in the snippet below.
2. Use immutable types for the values from the beginning, for example a record `Items(List<String> names)` that copies its own list. Then each class protects only its own level, and the whole becomes deeply immutable without special code.

The second way is better in larger models.

```java
record SafeBasket(Map<String, List<String>> items) {
    SafeBasket {
        Map<String, List<String>> copy = new HashMap<>();
        items.forEach((kind, names) -> copy.put(kind, List.copyOf(names)));
        items = Map.copyOf(copy);
    }
}
```

### Example
```java run
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    record Basket(Map<String, List<String>> items) {
        Basket { items = Map.copyOf(items); }
    }

    public static void main(String[] args) {
        Map<String, List<String>> source = new HashMap<>();
        source.put("fruit", new ArrayList<>(List.of("apple")));
        Basket basket = new Basket(source);
        int before = basket.hashCode();

        source.put("drinks", List.of("tea"));
        source.get("fruit").add("pear");

        System.out.println(basket.items().size());
        System.out.println(basket.items().get("fruit"));
        System.out.println(before == basket.hashCode());
    }
}
```
```text
1
[apple, pear]
false
```

### Remember
- `copyOf` copies one level.
- Deep immutability needs immutable elements.
- Let each class protect its own level.

### Common wrong answers
- "Records are immutable, so nothing changes." Records guarantee only final fields.
- "Map.copyOf makes a deep copy." No standard `copyOf` method does.

### Follow-ups
- **Does Map.copyOf keep the order of a LinkedHashMap?** No. If order matters, use `Collections.unmodifiableMap(new LinkedHashMap<>(items))`.
- **Could you store a clone made with serialization?** It would be a deep copy, but it is slow and needs serializable classes. Immutable elements are the cleaner solution.

## How do you reload configuration while many threads read it?
id: scenario-config
level: advanced
type: scenario

A service reads timeouts, a host and a port from a mutable `Settings` object. An administrator can change them at run time through setters. Rarely, requests go to the new host with the old port. Synchronizing all getters did not help.

### Short answer
Each getter is synchronized alone, so a request can read the host before a change and the port after it. I would put all values that belong together into one immutable record and keep it in a `volatile` field. A reload builds a complete new record and swaps the reference. Each request reads the reference once and uses that snapshot.

### Explanation
**Why locks on getters fail.** The rule "host and port belong together" covers two reads. A lock around each single read does not cover the pair. A lock around the complete request would work, but it would stop all others.

**The snapshot pattern has three parts:**

1. **An immutable record** with all related values. The constructor checks them together, so an invalid file never becomes active.
2. **One `volatile` reference.** The swap is one atomic step, and readers see it quickly.
3. **One read for each request.** This part is often forgotten. A method that calls `settings()` twice can again get two versions. Read once into a local variable and pass it on.

Readers never wait. The old record is garbage as soon as the last request using it has finished.

**Several writers.** If two threads can change the settings based on the current value, one update could be lost. Then use `AtomicReference.updateAndGet`, which repeats the function if another thread was faster. The function must have no side effects.

**Resources.** If the change also needs a new connection pool, the snapshot can hold it. But the old pool may be closed only when no request uses it any more.

### Example
```java run
import java.util.concurrent.atomic.AtomicReference;

public class Main {
    record Settings(String host, int port, int timeoutMillis) {
        Settings {
            if (host.isBlank()) throw new IllegalArgumentException("host is empty");
            if (port < 1 || port > 65_535) throw new IllegalArgumentException("port " + port);
        }
        Settings withTimeout(int millis) { return new Settings(host, port, millis); }
    }

    static final AtomicReference<Settings> CURRENT = new AtomicReference<>(new Settings("db1", 5432, 500));

    static String handle(Runnable somethingElse) {
        Settings s = CURRENT.get();      // one read for the complete request
        String host = s.host();
        somethingElse.run();
        return host + ":" + s.port();
    }

    public static void main(String[] args) {
        System.out.println(handle(() -> CURRENT.set(new Settings("db2", 6000, 500))));
        System.out.println(handle(() -> { }));
        CURRENT.updateAndGet(s -> s.withTimeout(900));
        System.out.println(CURRENT.get());
        try {
            CURRENT.set(new Settings("db3", 0, 500));
        } catch (IllegalArgumentException e) {
            System.out.println("kept " + CURRENT.get().host() + ", " + e.getMessage());
        }
    }
}
```
```text
db1:5432
db2:6000
Settings[host=db2, port=6000, timeoutMillis=900]
kept db2, port 0
```

### Remember
- Values that belong together go into one immutable object.
- One volatile or atomic reference, replaced as a whole.
- Read the reference once for each request.

### Common wrong answers
- "Make both fields volatile." Each is then fresh, but the pair can still be mixed.
- "Use a ConcurrentHashMap for the settings." Each entry is safe, but two reads can still see different versions.

### Follow-ups
- **When is volatile enough, and when AtomicReference?** `volatile` is enough if new values do not depend on the old ones. For read and change in one step, use `AtomicReference`.
- **What happens to a request that runs for minutes?** It keeps its old snapshot until the end. If that is not acceptable, it must read again at defined points.

## Prices in a cache change although nobody updates the cache. How do you find and fix it?
id: scenario-cached-object
level: intermediate
type: scenario

A product service caches `Product` objects for ten minutes. Sometimes customers see a price that is much too low. The database is correct, and after ten minutes the price is right again.

### Short answer
Probably some code changes the cached object itself. The cache returns the same object to every caller, and one caller sets a discount price on it. I would search for calls of the setters on cached objects. The lasting fix is to make `Product` immutable, so that a discount creates a new object.

### Explanation
**Read the signs.** The database is right, so the wrong value exists only in memory. It disappears when the entry expires. Only some customers trigger it. All this points to a shared mutable object.

**Find the place.** Search for users of `setPrice`. If there are many, remove the setter in a branch and let the compiler list them. In production, a temporary log line with a stack trace inside the setter shows the caller.

**Compare the fixes:**

| Fix | Judgment |
|---|---|
| Correct the one caller | Necessary now, but the next developer can repeat the mistake |
| Return a copy from the cache on each read | Safe, but costs time on each access and must be deep |
| Make the class immutable | The compiler prevents the mistake for good |

**Migration.** Turn the class into a record. If it is a JPA entity, do not cache the entity. Cache a separate immutable record with the fields that readers need. This also avoids problems with lazy loading outside the session.

A remote cache such as Redis hides this bug, because each read creates a new object. It appears when somebody adds a local cache for speed. So "it worked before" is no proof that the caller was correct.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    static final class MutableProduct {
        long cents;
        MutableProduct(long cents) { this.cents = cents; }
    }

    record Product(long cents) {
        Product discounted(int percent) { return new Product(cents * (100 - percent) / 100); }
    }

    public static void main(String[] args) {
        Map<String, MutableProduct> oldCache = new HashMap<>(Map.of("desk", new MutableProduct(20_000)));
        MutableProduct forMia = oldCache.get("desk");
        forMia.cents = forMia.cents * 50 / 100;
        System.out.println("Tom pays " + oldCache.get("desk").cents);

        Map<String, Product> cache = new HashMap<>(Map.of("desk", new Product(20_000)));
        System.out.println("Mia pays " + cache.get("desk").discounted(50).cents());
        System.out.println("Tom pays " + cache.get("desk").cents());
    }
}
```
```text
Tom pays 10000
Mia pays 10000
Tom pays 20000
```

### Remember
- A local cache shares objects between all callers.
- Wrong in memory, right in the database: look for changes of shared objects.
- Cache only immutable values.

### Common wrong answers
- "Shorten the expiry time." The error becomes shorter but does not go away.
- "It is a threading problem, use a ConcurrentHashMap." The map is fine. The object inside is changed, and this happens with one thread as well.

### Follow-ups
- **How can a test find this?** Read an object, run the business code, read it from the cache again and compare it with a copy made before.
- **Is a cached List a risk too?** Yes. If a caller sorts or filters it in place, all others see the result. Store it with `List.copyOf`.

## Coding: repair a class that only looks immutable
id: coding-repair
level: intermediate
type: coding

This class should be immutable, but it has several leaks. Name them, then write a correct version. Add a method that returns a copy with another status.

```java
class Booking {
    protected final String guest;
    private final Date day;
    private final List<String> rooms;
    public String status;

    Booking(String guest, Date day, List<String> rooms, String status) {
        this.guest = guest;
        this.day = day;
        this.rooms = Collections.unmodifiableList(rooms);
        this.status = status;
    }
    Date getDay() { return day; }
    List<String> getRooms() { return rooms; }
}
```

- Changing the list or date given to the constructor must not change the booking
- An empty list of rooms is refused

### Short answer
There are five problems: `status` is public and not final, the class can be extended, the `Date` is shared on the way in and out, and `unmodifiableList` is only a view of the caller's list. I write a record with `LocalDate` and an enum for the status, copy the list with `List.copyOf`, and check the copy.

### Explanation
Go through the class field by field, as in a code review:

1. `status` is public and has no `final`. Anybody can assign it.
2. The class is not final. A subclass can override the getters.
3. `day` is a mutable `Date`. The caller keeps the reference, and `getDay()` gives it to everybody.
4. `rooms` is wrapped, not copied. Changes of the original list shine through.
5. Nothing is checked, so `null` or an empty list is possible.

`protected final String guest` is not a leak, because a `String` is immutable, but a field should still be private.

Replacing the type is better than copying. With `LocalDate` instead of `Date`, two copies disappear. An enum for the status also prevents spelling errors.

The method `withStatus` goes through the constructor, so all checks run again. `List.copyOf` recognizes its own list, so nothing is copied a second time.

### Solution
```java run
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Main {
    enum Status { OPEN, CONFIRMED }

    record Booking(String guest, LocalDate day, List<String> rooms, Status status) {
        Booking {
            Objects.requireNonNull(guest, "guest");
            Objects.requireNonNull(day, "day");
            Objects.requireNonNull(status, "status");
            rooms = List.copyOf(rooms);
            if (rooms.isEmpty()) throw new IllegalArgumentException("no rooms");
        }

        Booking withStatus(Status next) { return new Booking(guest, day, rooms, next); }
    }

    public static void main(String[] args) {
        List<String> rooms = new ArrayList<>(List.of("101"));
        Booking open = new Booking("Mia", LocalDate.of(2026, 5, 1), rooms, Status.OPEN);
        rooms.add("102");
        Booking confirmed = open.withStatus(Status.CONFIRMED);
        System.out.println(open);
        System.out.println(confirmed.status() + " " + (open.rooms() == confirmed.rooms()));
        try {
            new Booking("Tom", LocalDate.of(2026, 5, 1), List.of(), Status.OPEN);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
Booking[guest=Mia, day=2026-05-01, rooms=[101], status=OPEN]
CONFIRMED true
no rooms
```

### Remember
- Review each field: type, way in, way out.
- Replace mutable types before you add copies.
- Checks belong in the constructor and look at the copy.

### Common wrong answers
- "Only the public field is wrong." The date and the view are just as dangerous, but harder to see.
- "Call `day.clone()`." For a `Date` parameter this can call a subclass. `new Date(day.getTime())` would be right, and `LocalDate` is better.

### Follow-ups
- **What if callers still need a Date?** Offer a conversion method that creates a new `Date` on each call.
- **How do you migrate a class with many setters?** Add with methods, move callers one by one, make the fields final at the end. The compiler then shows what is left.

## Coding: write an immutable Money class with safe arithmetic
id: coding-money
level: intermediate
type: coding

Write a value class for an amount in cents and a currency. It needs `plus`, `times` and `split(n)`. Splitting must not lose a cent: the parts must add up to the original amount.

- `10.00 EUR` split by 3 gives `3.34`, `3.33`, `3.33`
- Adding `EUR` and `USD` is refused
- An overflow must give an exception, not a wrong amount

### Short answer
I use a record with a `long` for the cents and a `Currency`. Every operation returns a new object. `Math.addExact` and `multiplyExact` throw on overflow. For the split, each part gets the integer quotient, and the first parts get one more cent until the remainder is used up.

### Explanation
**Why a class at all?** With a plain `long`, nothing stops you from adding euros to dollars or a price to a quantity. The type carries the rule.

**Why cents as `long`?** `double` cannot store 0.1 exactly. `BigDecimal` is also correct and needed for tax rates and interest, but its `equals` depends on the scale. Whole cents give simple equality. The class assumes two decimal places. The Japanese yen has none, so a real class would ask `Currency.getDefaultFractionDigits()`.

**Why does the split need care?** 1000 / 3 is 333, and one cent is left. If you round each part, the sum is 999. The remainder must go to somebody, and the rule must be the same each time.

`Math.floorDiv` and `floorMod` make the split correct for negative amounts, such as refunds. With them, the remainder is never negative.

### Solution
```java run
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

public class Main {
    record Money(long cents, Currency currency) {
        Money { Objects.requireNonNull(currency); }

        static Money of(long cents, String code) { return new Money(cents, Currency.getInstance(code)); }

        Money plus(Money other) {
            if (!currency.equals(other.currency)) {
                throw new IllegalArgumentException(currency + " and " + other.currency);
            }
            return new Money(Math.addExact(cents, other.cents), currency);
        }

        Money times(int factor) { return new Money(Math.multiplyExact(cents, factor), currency); }

        List<Money> split(int parts) {
            if (parts < 1) throw new IllegalArgumentException("parts " + parts);
            long each = Math.floorDiv(cents, parts);
            long rest = Math.floorMod(cents, parts);
            List<Money> result = new ArrayList<>();
            for (int i = 0; i < parts; i++) result.add(new Money(i < rest ? each + 1 : each, currency));
            return List.copyOf(result);
        }

        @Override public String toString() {
            long abs = Math.abs(cents);
            String rest = (abs % 100 < 10 ? "0" : "") + abs % 100;
            return (cents < 0 ? "-" : "") + abs / 100 + "." + rest + " " + currency;
        }
    }

    public static void main(String[] args) {
        Money ten = Money.of(1000, "EUR");
        System.out.println(ten.split(3));
        System.out.println(ten.split(3).stream().reduce(Money.of(0, "EUR"), Money::plus).equals(ten));
        System.out.println(Money.of(-1000, "EUR").split(3));
        System.out.println(ten.times(3) + ", still " + ten);
        try {
            ten.plus(Money.of(100, "USD"));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        Money.of(Long.MAX_VALUE, "EUR").plus(ten);
    }
}
```
```text
[3.34 EUR, 3.33 EUR, 3.33 EUR]
true
[-3.33 EUR, -3.33 EUR, -3.34 EUR]
30.00 EUR, still 10.00 EUR
EUR and USD
Exception in thread "main" java.lang.ArithmeticException: long overflow
```

### Remember
- A value class carries its rules with it.
- `addExact` and `multiplyExact` stop silent overflow.
- Give the remainder of a split to defined parts.

### Common wrong answers
- "Use double, it is only two decimals." Sums of many amounts then drift, and comparisons fail.
- "Divide and round each part." The parts no longer add up to the total.

### Follow-ups
- **How do you calculate 19% tax?** Convert to `BigDecimal`, multiply, round once with a defined rule such as `HALF_UP`, and convert back to cents.
- **Should Money implement Comparable?** Only within one currency. Comparing different currencies should throw, or needs an exchange rate.

## Coding: write an immutable stack that shares its nodes
id: coding-persistent-stack
level: advanced
type: coding

Write a stack in which `push` and `pop` return a new stack and leave the old one unchanged. Both operations must take O(1) time. Do not copy the elements. Make the stack usable in a for-each loop.

- `s1 = empty.push("a")`, `s2 = s1.push("b")`: `s1` still contains only `a`
- `s2.pop()` contains the same elements as `s1`
- `pop` on an empty stack throws a `NoSuchElementException`

### Short answer
Each stack is one node with its top element and a reference to the rest. `push` creates a new node that points to the current stack. `pop` returns the rest. Because no node ever changes, many stacks can share the same nodes. Both operations take O(1) time and at most one new object.

### Explanation
This is *structural sharing*, the idea behind persistent collections. A new version reuses everything that did not change:

```diagram flow Two versions share one tail
s2 = push("b") -> node b -> node a -> empty
s1 = push("a") -> node a -> empty
```

Sharing is safe **only** because the nodes are immutable. In a mutable linked list, a change in one version would appear in the other. So immutability is not a cost here. It makes the efficient solution possible.

Uses in practice: undo history, where each step is one small object, and searching with backtracking, where each branch keeps its own version.

Two traps for experts:

- **Recursion.** A recursive `size` or `equals`, like the one generated for a record, needs one stack frame for each node. With a very long stack it ends in a `StackOverflowError`. The solution stores the size and iterates with a loop.
- **Queues and random access are harder.** A shared list is only good at one end. Libraries use wide trees for immutable vectors.

### Solution
```java run
import java.util.Iterator;
import java.util.NoSuchElementException;

public class Main {
    static final class Stack<T> implements Iterable<T> {
        private static final Stack<?> EMPTY = new Stack<>(null, null, 0);
        private final T top;
        private final Stack<T> rest;
        private final int size;

        private Stack(T top, Stack<T> rest, int size) {
            this.top = top;
            this.rest = rest;
            this.size = size;
        }

        @SuppressWarnings("unchecked")   // safe: the empty stack has no elements
        static <T> Stack<T> empty() { return (Stack<T>) EMPTY; }

        Stack<T> push(T value) { return new Stack<>(value, this, size + 1); }
        Stack<T> pop() { requireElement(); return rest; }
        T peek() { requireElement(); return top; }
        int size() { return size; }

        private void requireElement() { if (size == 0) throw new NoSuchElementException("empty stack"); }

        @Override public Iterator<T> iterator() {
            return new Iterator<>() {
                private Stack<T> at = Stack.this;
                @Override public boolean hasNext() { return at.size > 0; }
                @Override public T next() { T value = at.peek(); at = at.rest; return value; }
            };
        }
    }

    public static void main(String[] args) {
        Stack<String> s1 = Stack.<String>empty().push("a");
        Stack<String> s2 = s1.push("b"), s3 = s1.push("c");
        for (Stack<String> s : java.util.List.of(s1, s2, s3)) System.out.println(String.join(" ", s));
        System.out.println(s2.pop() == s1);

        Stack<Integer> big = Stack.empty();
        for (int i = 0; i < 100_000; i++) big = big.push(i);
        long sum = 0;
        for (int n : big) sum += n;
        System.out.println(big.size() + " " + sum);
        Stack.empty().pop();
    }
}
```
```text
a
b a
c a
true
100000 4999950000
Exception in thread "main" java.util.NoSuchElementException: empty stack
```

### Remember
- New version = one new node plus the shared rest.
- Sharing needs immutability.
- Use loops, not recursion, for long chains.

### Common wrong answers
- "Copy the ArrayList in push." Correct, but O(n) for each step and O(n²) for n steps.
- "Old versions are a memory leak." Nodes are freed as soon as no version uses them. Keeping every version on purpose keeps all of its nodes, of course.

### Follow-ups
- **Is the stack safe for several threads?** The objects are, because all fields are final. A shared variable for the current version needs an `AtomicReference`. That gives the known lock-free stack, named after Treiber.
- **How would you build an immutable queue?** With two such stacks: one for removing and one for adding. When the first is empty, the second is reversed. On average each operation is O(1), if old versions are not reused.
