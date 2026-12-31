## What is a Java record, and what does the compiler generate for it?
id: what-is-a-record
level: basic
type: concept

### Short answer
A record is a final class for carrying data. From its header the compiler creates a private final field and a public accessor for each component, a constructor with all components, and `equals`, `hashCode` and `toString`. Records are a standard feature since Java 16.

### Explanation
The important idea is not "less typing". A record makes a promise: **its state is exactly what the header says**. Everything generated follows from that promise. The constructor takes the state, the accessors return it, and `equals` compares it.

Because the promise is fixed, tools can rely on it. Record patterns can take a record apart, deserialization can rebuild it through the constructor, and JSON libraries know the components without setters.

The accessor is called `customer()`, not `getCustomer()`. Records do not follow the old JavaBeans naming. Older libraries that search for `get` methods may not find any property.

You may write any of the generated methods yourself. The compiler then uses your version.

### Example
```java run
public class Main {
    record Customer(long id, String name) {}

    public static void main(String[] args) {
        Customer a = new Customer(7, "Mia");
        Customer b = new Customer(7, "Mia");
        System.out.println(a);
        System.out.println(a.name());
        System.out.println(a.equals(b) + " " + (a == b));
        System.out.println(a.hashCode() == b.hashCode());
    }
}
```
```text
Customer[id=7, name=Mia]
Mia
true false
true
```

### Remember
- Header = complete state.
- Accessors have no `get` in the name.
- A record is always final and extends `java.lang.Record`.

### Common wrong answers
- "A record is a struct that is stored without a reference." It is a normal object on the heap, with identity and a header. Value classes are a separate project.
- "Records replaced classes for all data objects." Entities, objects with hidden state and objects that must change still need classes.

### Follow-ups
- **Since which version can you use records?** Final in Java 16. They were preview features in 14 and 15.
- **Can a record have no components?** Yes. `record Ping() {}` is legal, and all its instances are equal.

## What is the difference between a compact and a canonical constructor in a record?
id: compact-constructor
level: basic
type: concept

### Short answer
The canonical constructor is the one that takes all components in header order. The compact form is a shorter way to write that same constructor. It has no parameter list and no field assignments: you check or change the parameters, and the compiler assigns the fields at the end.

### Explanation
So these are not two different constructors. A record has exactly one canonical constructor, and there are three ways to get it: let the compiler write it, write the compact form, or write the long form. You cannot write both forms in one record.

Rules that interviewers like to check:

- In the compact form you cannot write `this.cents = cents`, and you cannot use `return`.
- The canonical constructor cannot have a `throws` clause. Unchecked exceptions are fine.
- It must be at least as visible as the record. A public record needs a public canonical constructor.
- Other constructors must start the chain with `this(...)`. They can never skip the checks.

The last rule is why validation belongs here. Every way to create an instance goes through this code.

### Example
```java run
public class Main {
    record Email(String value) {
        Email {
            if (value == null || !value.contains("@")) {
                throw new IllegalArgumentException("not an email: " + value);
            }
            value = value.strip().toLowerCase();
        }
    }

    public static void main(String[] args) {
        System.out.println(new Email(" Mia@Shop.example "));
        System.out.println(new Email("a@b.c").equals(new Email("A@B.C")));
        try {
            new Email("mia");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
Email[value=mia@shop.example]
true
not an email: mia
```

### Remember
- Compact form: change the parameters, not the fields.
- The fields are assigned after your last line.
- One place validates all instances.

### Common wrong answers
- "The compact constructor runs before the canonical one." It is the canonical one.
- "Validation can be skipped with a second constructor." Every other constructor must finally call the canonical one.

### Follow-ups
- **Can the canonical constructor throw a checked exception?** No, a `throws` clause does not compile. Use a static factory that declares the exception.
- **Can code run before `this(...)` in another constructor?** Since Java 25, yes. Statements that do not use the new object may come first.

## What can a record not do that a normal class can?
id: record-limits
level: basic
type: concept

### Short answer
A record cannot extend a class, cannot be extended, and cannot have instance fields besides its components. Its fields are always final. It can still implement interfaces, be generic, and have static members and its own methods.

### Explanation
Each limit protects the promise that the header shows the complete state.

- **No superclass.** A parent could bring state that is not in the header. Besides, the record already extends `java.lang.Record`.
- **No subclass.** A subclass could add state and break `equals`.
- **No extra instance fields.** A hidden field would be missing in `equals`, in `toString` and in patterns.
- **No setters in practice.** The fields are final, so a method can only return a new record.

Even reflection respects this. `Field.set` on a record field throws `IllegalAccessException`, also after `setAccessible(true)`. For final instance fields of normal classes, that trick has worked for a long time.

If you need to share behavior between records, use an interface with default methods. The accessors can implement the interface's abstract methods.

### Example
```java run
public class Main {
    interface Priced {
        long cents();
        default String label() { return cents() / 100 + "." + String.format("%02d", cents() % 100); }
    }
    record Book(String title, long cents) implements Priced {}
    record Shipping(long cents) implements Priced {
        static final Shipping FREE = new Shipping(0);
    }

    public static void main(String[] args) {
        System.out.println(new Book("Atlas", 1905).label());
        System.out.println(Shipping.FREE.label());
    }
}
```
```text
19.05
0.00
```

This does not compile, because the extra field is not part of the header:

```java error
record Invoice(long id) {
    private String note;
}
```

### Remember
- Interfaces: yes. Superclass: no.
- Static fields: yes. Extra instance fields: no.
- An accessor can implement an interface method.

### Common wrong answers
- "Records cannot have methods." They can have static and instance methods.
- "A record can be abstract or sealed." It is implicitly final, so neither is allowed. It can implement a sealed interface.

### Follow-ups
- **How do you store a calculated value, such as a total?** Calculate it in a method. If that is too expensive, a record is probably the wrong choice.
- **Can records be nested in an interface?** Yes. This is a common form for sealed interfaces with their records.

## Are records really immutable?
id: shallow-immutability
level: intermediate
type: concept

### Short answer
Only on the surface. The fields are final, so a component always refers to the same object. But if that object can change, such as an `ArrayList` or a `Date`, the content of the record changes too. The usual repair is a copy in the compact constructor.

### Explanation
There are two ways in which outside code can reach the inner object:

1. The caller keeps the list that was passed to the constructor.
2. The caller gets the list from the accessor.

`lines = List.copyOf(lines)` closes both. The copy is separate from the original, and it is unmodifiable, so the accessor can return it safely. `Collections.unmodifiableList` closes only the second way, because it is a view of the original list.

`List.copyOf` is cheap when the argument is already an unmodifiable list from `List.of` or `List.copyOf`: it normally returns the same object. It rejects `null` elements with a `NullPointerException`.

The effect on threads is important. A record whose components are all immutable can be shared without locks, because final fields are safely visible after construction. With a mutable list inside, this guarantee does not cover later changes to the list.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    record Weak(List<String> tags) {}
    record Safe(List<String> tags) {
        Safe { tags = List.copyOf(tags); }
    }

    public static void main(String[] args) {
        List<String> tags = new ArrayList<>(List.of("new"));
        Weak weak = new Weak(tags);
        Safe safe = new Safe(tags);
        tags.add("sale");
        System.out.println(weak + " " + safe);
    }
}
```
```text
Weak[tags=[new, sale]] Safe[tags=[new]]
```

### Remember
- Final reference does not mean fixed content.
- `List.copyOf` protects the way in and the way out.
- `List.copyOf` does not copy the elements themselves.

### Common wrong answers
- "Records are immutable, so they are always safe for threads." Only if all components are immutable.
- "`Collections.unmodifiableList` is enough." The original owner can still change the list behind it.

### Follow-ups
- **What if `null` elements must be allowed?** Use `Collections.unmodifiableList(new ArrayList<>(tags))`.
- **What happens if such a record is a map key?** Its hash code changes with the list, and the entry can no longer be found.

## When do you use static factories or extra constructors in a record?
id: record-static-factories
level: intermediate
type: concept

### Short answer
I use an extra constructor for simple default values, and a static factory when the creation needs a name, parsing or a cached instance. Both end in the canonical constructor, so its checks always apply.

### Explanation
A constructor has no name of its own. `new Money(5)` does not say if 5 means euros or cents. `Money.ofEuros(5)` does. A factory can also return an existing instance, return an `Optional`, or declare a checked exception. The canonical constructor cannot declare one.

There is one limit. The canonical constructor cannot be less visible than the record. A public record therefore always has a public constructor, and you cannot force callers to use the factory. If this control matters, write a normal class with a private constructor, or publish an interface and keep the record private.

Java 25 has no built-in way to copy a record with one changed value. The usual solution is a method such as `withName(String name)`, which calls the constructor with all other components.

### Example
```java run
public class Main {
    record Money(long cents, String currency) {
        static final Money ZERO = new Money(0, "EUR");

        Money(long cents) { this(cents, "EUR"); }

        static Money parse(String text) {
            String[] parts = text.split(" ");
            long cents = new java.math.BigDecimal(parts[0]).movePointRight(2).longValueExact();
            return cents == 0 && parts[1].equals("EUR") ? ZERO : new Money(cents, parts[1]);
        }
        Money withCents(long newCents) { return new Money(newCents, currency); }
    }

    public static void main(String[] args) {
        System.out.println(new Money(250));
        System.out.println(Money.parse("12.50 USD"));
        System.out.println(Money.parse("12.50 USD").withCents(1));
        System.out.println(Money.parse("0 EUR") == Money.ZERO);
    }
}
```
```text
Money[cents=250, currency=EUR]
Money[cents=1250, currency=USD]
Money[cents=1, currency=USD]
true
```

### Remember
- Factories have names, can return cached instances and can declare checked exceptions.
- You cannot hide the canonical constructor of a public record.
- "With" methods are written by hand or generated by a library.

### Common wrong answers
- "Make the canonical constructor private to force the factory." This does not compile for a record that is more visible than private.
- "Records support `with` expressions." C# has them. In Java the idea is only a proposal, and it is not part of Java 25.

### Follow-ups
- **How do you handle a record with many optional values?** Group related values into smaller records, or add a builder. A builder can be generated by a library.
- **Are extra constructors used by JSON libraries?** By default they use the canonical one. Others need an annotation of the library.

## How do nested and local records behave?
id: nested-local-records
level: intermediate
type: concept

### Short answer
A record inside a class or a method is always static. It has no hidden reference to the outer object, and a local record cannot use the variables or parameters of its method. Local records are useful for intermediate results, for example in a stream.

### Explanation
An inner class that is not static keeps a reference to its outer object. For a data carrier this would be hidden state, so records do not allow it. It also avoids a memory leak: a cached nested record does not keep the outer object alive.

A lambda or a local class can use effectively final variables of the method. A local record cannot. Everything it needs must be a component. This keeps the promise that the header shows the complete state.

Java 16 introduced two more changes together with records: interfaces and enums can be local too, and inner classes can declare static members, including records.

The typical use is a stream that needs two values for each element. Before records, people used `Map.Entry` or an array, and the code spoke of `getKey()` and `getValue()`. A local record gives the values real names.

### Example
```java run
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class Main {
    static List<String> bestSellers(Map<String, List<Integer>> salesByProduct, int limit) {
        record Total(String product, int units) {}

        return salesByProduct.entrySet().stream()
                .map(e -> new Total(e.getKey(), e.getValue().stream().mapToInt(Integer::intValue).sum()))
                .sorted(Comparator.comparingInt(Total::units).reversed().thenComparing(Total::product))
                .limit(limit)
                .map(Total::product)
                .toList();
    }

    public static void main(String[] args) {
        var sales = Map.of("pen", List.of(5, 2), "book", List.of(9), "cup", List.of(7));
        System.out.println(bestSellers(sales, 2));
    }
}
```
```text
[book, cup]
```

### Remember
- Nested and local records are implicitly static.
- No access to variables of the surrounding method.
- Good names instead of `getKey()` and `getValue()`.

### Common wrong answers
- "A local record can use effectively final variables like a lambda." It cannot. Pass the value as a component.
- "You should write `static` before a nested record." It is allowed for a member record but changes nothing.

### Follow-ups
- **Is the local record created again for every call of the method?** No. The class is compiled and loaded once. Only its objects are created for each call.
- **When should a local record become a top-level one?** When a second method or class needs the same type.

## How do generic records work, and what does inference do in patterns?
id: generic-records
level: intermediate
type: concept

### Short answer
A record can have type parameters like any class, for example `record Page<T>(List<T> items, int total)`. The type parameter can have bounds, and the compiler can infer it in `new Page<>(...)` and in record patterns. At runtime the type argument is erased, as with all generics.

### Explanation
Generic records are a good fit for wrappers: a page of results, a pair, or a result with a warning. Bounds let the compact constructor use methods of the type. In the example, `T extends Comparable<T>` allows the constructor to put the two ends in order.

In a pattern you can write `Range(var from, var to)` without type arguments. Since Java 21 the compiler infers them from the type of the tested value. So `from` has the right type and needs no cast.

Erasure has the usual effects. `getClass()` is the same for `Page<Order>` and `Page<Customer>`. You cannot test `o instanceof Page<Order>` if `o` is an `Object`, because this cannot be checked at runtime. Libraries for JSON need the full type, usually through a type token class.

The erased type can still be found in the declaration: `RecordComponent.getGenericType()` returns `List<T>` for the component.

### Example
```java run
public class Main {
    record Range<T extends Comparable<T>>(T from, T to) {
        Range {
            if (from.compareTo(to) > 0) {
                T swap = from;
                from = to;
                to = swap;
            }
        }
        boolean contains(T value) { return from.compareTo(value) <= 0 && value.compareTo(to) <= 0; }
    }

    static int length(Range<String> range) {
        return switch (range) {
            case Range(var from, var to) -> from.length() + to.length();
        };
    }

    public static void main(String[] args) {
        Range<Integer> days = new Range<>(31, 1);
        System.out.println(days + " " + days.contains(15));
        System.out.println(length(new Range<>("aa", "bbb")));
    }
}
```
```text
Range[from=1, to=31] true
5
```

### Remember
- Type parameters and bounds work as in classes.
- Patterns infer the type arguments since Java 21.
- Erasure still applies at runtime.

### Common wrong answers
- "Records keep their type arguments at runtime because they are transparent." The arguments are erased.
- "A generic pair is a good public API type." `first()` and `second()` say nothing. Give the record and its components real names.

### Follow-ups
- **Does the `switch` in the example need a `default`?** No. The pattern matches every non-null `Range<String>`, so the `switch` is complete.
- **Can a static method of the record use `T`?** No. A static method must declare its own type parameter.

## How do record patterns work, and why do they matter for design?
id: record-patterns
level: intermediate
type: concept

### Short answer
A record pattern such as `Card(String number, int month)` checks the type and binds the components to variables in one step. Patterns can be nested and work in `instanceof` and `switch`. They are final since Java 21. Together with sealed interfaces, the compiler can check that a `switch` handles every case.

### Explanation
A pattern is matched from outside to inside. First the type is tested, then the accessor of each component is called, and then the inner pattern is tested against the result. `null` never matches a record pattern. Inside, `var` or a type that covers the component accepts `null` values.

The design effect is larger than the shorter code. With classes, adding an operation usually means one more method in every type. With sealed records you keep the data simple and write each operation as one `switch`. If someone adds a new payment type, every `switch` without a `default` stops compiling. The compiler then shows you all places to change.

The trade-off is the classic one. Many new types: prefer methods in the types. Many new operations over a fixed set of types: prefer sealed records and `switch`.

Since Java 22, `_` is a name for a part that you do not need.

### Example
```java run
public class Main {
    sealed interface Payment permits Card, Transfer, Voucher {}
    record Card(String network, long cents) implements Payment {}
    record Transfer(String iban, long cents) implements Payment {}
    record Voucher(String code) implements Payment {}
    record Order(long id, Payment payment) {}

    static long feeInCents(Order order) {
        return switch (order) {
            case Order(_, Card(var network, var cents)) when network.equals("PREMIUM") -> cents * 3 / 100;
            case Order(_, Card(_, var cents)) -> cents / 100;
            case Order(_, Transfer _) -> 25;
            case Order(_, Voucher _) -> 0;
        };
    }

    public static void main(String[] args) {
        System.out.println(feeInCents(new Order(1, new Card("PREMIUM", 10_000))));
        System.out.println(feeInCents(new Order(2, new Card("BASIC", 10_000))));
        System.out.println(feeInCents(new Order(3, new Transfer("DE00", 10_000))));
    }
}
```
```text
300
100
25
```

### Remember
- Type test, then accessors, then inner patterns.
- Sealed types plus records give a complete `switch` without `default`.
- `_` for unused parts since Java 22.

### Common wrong answers
- "Always add a `default` to be safe." With a sealed type this hides new cases from the compiler.
- "Patterns read the private fields." They call the accessors, so your own accessor code runs.

### Follow-ups
- **What if a new permitted record is added but the `switch` is not compiled again?** At runtime the `switch` throws a `MatchException` for the unknown type.
- **Can normal classes be taken apart like this?** Not in Java 25. Only records have such patterns.

## When do you choose a record, a Lombok class or a handwritten class?
id: record-vs-lombok
level: intermediate
type: concept

### Short answer
A record is my default for immutable data whose complete state may be public. Lombok helps when I need mutable objects, getters with the JavaBeans names, or builders for normal classes. I write a class by hand when the object has hidden state, inheritance or real behavior.

### Explanation
A record and `@Value` look similar, but the idea differs. Lombok generates code for a class that can still be anything. A record is a language feature with guarantees. The compiler, reflection, patterns and serialization all know its components.

Points for the comparison:

- **Tools.** Records need nothing. Lombok works inside the compiler and must be updated for new JDK versions. IDEs need support for it.
- **Names.** Records use `name()`. Some older frameworks expect `getName()`.
- **Encapsulation.** A record shows every component. A class can hide a field.
- **Parameters.** A record with twelve components has a constructor with twelve parameters. Lombok's `@Builder` can also be put on a record.

For existing code, a large automatic conversion is rarely worth it. Every `getName()` call changes. A better rule is: new DTOs are records, and old ones change when you touch them anyway.

### Example
```java run
import java.util.Objects;

public class Main {
    record Address(String city, String zip) {}

    static final class Account {
        private final String owner;
        private long cents;
        Account(String owner) { this.owner = Objects.requireNonNull(owner); }
        void deposit(long amount) {
            if (amount <= 0) throw new IllegalArgumentException("amount must be positive");
            cents += amount;
        }
        String owner() { return owner; }
        long balance() { return cents; }
    }

    public static void main(String[] args) {
        System.out.println(new Address("Oslo", "0150"));
        Account account = new Account("Mia");
        account.deposit(500);
        System.out.println(account.owner() + " " + account.balance());
    }
}
```
```text
Address[city=Oslo, zip=0150]
Mia 500
```

`Address` is only data. `Account` has a life: its balance changes under rules, so a class fits better.

### Remember
- Record: transparent, fixed data.
- Class: hidden state, changing state, inheritance.
- Lombok: less code for classes, with an extra tool in the build.

### Common wrong answers
- "Records make Lombok useless." Loggers, builders and mutable classes are still reasons to use it.
- "Records are faster than Lombok classes." Do not claim a general difference. Choose by meaning.

### Follow-ups
- **Can you use `@Builder` on a record?** Yes, Lombok supports it.
- **How would you change a class with public getters to a record safely?** Add methods with the old names to the record that call the new accessors, and remove them later.

## Can a record be a JPA entity, and where do records fit with JPA?
id: records-and-jpa
level: intermediate
type: concept

### Short answer
No, not an entity. An entity needs a constructor without arguments, state that can change, and a class that is not final. Records fit well for query results, and in newer versions also for embedded values.

### Explanation
A JPA provider creates an empty entity and fills its fields. It then watches the object for changes and writes them to the database. For lazy loading it may create a subclass as a proxy. A record blocks all three: no empty instance, no changes, no subclass. The identity rule is different as well. An entity is "the same" if its id is the same, while a record compares every component.

Where records work well:

- **Projections.** A query with a constructor expression, `select new shop.OrderRow(o.id, o.total) from ...`, fills records directly. You load only the needed columns, and nothing is watched for changes. This is a real gain for read-only pages.
- **Embedded values.** Jakarta Persistence 3.2 allows records as embeddables, and Hibernate has supported them since 6.2.
- **The border of the service.** Map the entity to a record before you leave the transaction. This also prevents errors from lazy loading in the JSON step.

### Example
```java fragment
@Entity
class CustomerOrder {
    @Id Long id;
    String status;
    long totalCents;
    protected CustomerOrder() {}      // required by JPA
}

record OrderRow(Long id, long totalCents) {}

List<OrderRow> open = em.createQuery("""
        select new shop.OrderRow(o.id, o.totalCents)
        from CustomerOrder o where o.status = 'OPEN'
        """, OrderRow.class).getResultList();
```

### Remember
- Entities: class. Query results and embedded values: record.
- Entity identity is the id, record identity is all components.
- Projections load less and are not watched for changes.

### Common wrong answers
- "Add a constructor without arguments to the record, then it works." The fields still cannot be filled later, and no proxy subclass is possible.
- "Records make lazy loading unnecessary." They only help you to load what you need. The entities still follow their own rules.

### Follow-ups
- **Why is the generated `equals` bad for an entity?** It would compare all values. The object would then no longer be equal to itself in the database after a change, and lazy fields might be loaded.
- **Can a record be a composite key?** Conceptually it is ideal, because it is immutable and has correct `equals`. Check that your JPA version supports it.

## How do records work with JSON libraries such as Jackson?
id: records-and-json
level: intermediate
type: concept

### Short answer
Jackson supports records since version 2.12. It reads the components from the `Record` attribute, writes each accessor as a property, and calls the canonical constructor for reading. So your checks in the constructor also protect data that comes from outside.

### Explanation
For writing, the property name is the component name: `{"id":7,"name":"Mia"}`. For reading, the library collects all values first and then calls the constructor once. No half-filled object ever exists, unlike with an empty constructor and setters.

Things to know in practice:

- **Missing values** become `null` for references. For primitives, Jackson 2 uses 0 or `false` by default, but a setting can turn this into an error. With the default, your constructor cannot distinguish a missing `int` from a sent 0. Use `Integer` if the difference matters.
- **Validation errors** thrown in the constructor are wrapped in an exception of the library. In a web application you want to turn this into a 400 response, not a 500.
- **Annotations** on a component are copied to the field, the accessor and the constructor parameter, if the annotation allows these targets. So `@JsonProperty("customer_name") String name` works.
- **Extra methods** without `get` in the name are not written as properties. A method called `getTotal()` normally is.

Frameworks with annotations such as `@NotNull` for validation work on components too. The framework runs these checks after the object exists. Rules in the constructor always run.

### Example
```java run
import java.lang.reflect.RecordComponent;

public class Main {
    record Customer(long id, String name, boolean active) {}

    static String toJson(Record r) throws ReflectiveOperationException {
        StringBuilder json = new StringBuilder("{");
        for (RecordComponent c : r.getClass().getRecordComponents()) {
            if (json.length() > 1) json.append(',');
            Object value = c.getAccessor().invoke(r);
            json.append('"').append(c.getName()).append("\":");
            json.append(value instanceof String s ? "\"" + s + "\"" : value);
        }
        return json.append('}').toString();
    }

    public static void main(String[] args) throws Exception {
        System.out.println(toJson(new Customer(7, "Mia", true)));
    }
}
```
```text
{"id":7,"name":"Mia","active":true}
```

The program shows the idea only. It ignores escaping, nested objects and many other cases.

### Remember
- Reading uses the canonical constructor, once, with all values.
- Primitives hide missing values.
- `getRecordComponents()` returns the components in header order.

### Common wrong answers
- "You need setters or an empty constructor for JSON." Not for records with a library that supports them.
- "The constructor check replaces all input validation." It gives one error at a time. For friendly forms you may want to collect all errors first.

### Follow-ups
- **How do you accept two names for one property during a migration?** With an annotation of the library, for example Jackson's `@JsonAlias`.
- **What if the client sends an unknown property?** That is a setting of the library, not of the record. Tolerating unknown properties makes later changes easier.

## What does this program print? An accessor inside a compact constructor
id: output-accessor-in-constructor
level: intermediate
type: output

```java
public class Main {
    record Discount(int percent) {
        Discount {
            if (percent() > 100) throw new IllegalArgumentException("too high");
            percent = Math.max(percent, 0);
            System.out.println("inside: " + percent() + " " + percent);
        }
    }

    public static void main(String[] args) {
        System.out.println(new Discount(150));
    }
}
```

### Short answer
It prints `inside: 0 150` and then `Discount[percent=150]`. The check calls the accessor `percent()`, which reads the field. The field is not assigned yet and holds 0, so the invalid discount is accepted.

### Explanation
In a compact constructor, the compiler adds the field assignments **after** your last statement. Until then, every field has its default value: 0, `false` or `null`.

The name `percent` means the parameter. The call `percent()` means the accessor, which returns the field. One pair of parentheses changes the meaning, and the compiler does not complain. If you write `this.percent` for reading, the compiler does complain, because it knows that the field has no value yet. It does not look into method calls.

The same trap exists for every instance method that you call from the constructor. A helper such as `isValid()` sees the empty fields. Make the helper static and pass the value.

### Example
```java run
public class Main {
    record Discount(int percent) {
        Discount {
            if (percent() > 100) throw new IllegalArgumentException("too high");
            percent = Math.max(percent, 0);
            System.out.println("inside: " + percent() + " " + percent);
        }
    }

    public static void main(String[] args) {
        System.out.println(new Discount(150));
    }
}
```
```text
inside: 0 150
Discount[percent=150]
```

### Remember
- In the compact constructor use `percent`, not `percent()`.
- Fields are assigned at the end.
- Helper methods for checks should be static.

### Common wrong answers
- "It throws IllegalArgumentException." It would, if the check used the parameter.
- "It does not compile, because the field is not assigned." The compiler checks direct field access, not method calls.

### Follow-ups
- **Would the long form of the constructor behave the same?** Only before the assignment. After `this.percent = percent` the accessor returns the real value.
- **How would you find this bug?** With a test that tries to create an invalid record. Test the rejection, not only the valid case.

## Why are two records with equal arrays not equal?
id: arrays-in-records
level: advanced
type: tricky

### Short answer
Because the generated `equals` uses `Objects.equals` for each reference component, and an array inherits `equals` from `Object`, which compares identity. Two arrays with the same content are different objects. Use a `List`, or write `equals`, `hashCode`, `toString` and copies yourself.

### Explanation
An array component causes four problems at once:

1. `equals` and `hashCode` use identity.
2. `toString` prints something like `[B@1b6d3586`.
3. The caller can change the array after the constructor.
4. The caller can change the array that the accessor returns.

A `List` with `List.copyOf` solves all four. For large primitive data such as `byte[]`, a list of boxed values costs too much memory. Then the handwritten version in the example is right.

There is a rule behind this in the documentation of `Record`. If you take a record apart with its accessors and build a new one from the values, the copy must be equal to the original. If the accessor returns a clone and you keep the generated `equals`, you break this rule. So a copying accessor needs a content-based `equals`.

A varargs component, `record Tags(String... values)`, is also an array and has the same problems.

### Example
```java run
import java.util.Arrays;

public class Main {
    record Plain(byte[] data) {}

    record Checksum(byte[] data) {
        Checksum { data = data.clone(); }
        @Override public byte[] data() { return data.clone(); }
        @Override public boolean equals(Object o) {
            return o instanceof Checksum other && Arrays.equals(data, other.data);
        }
        @Override public int hashCode() { return Arrays.hashCode(data); }
        @Override public String toString() { return "Checksum" + Arrays.toString(data); }
    }

    public static void main(String[] args) {
        byte[] bytes = {1, 2};
        System.out.println(new Plain(bytes).equals(new Plain(bytes.clone())));
        Checksum sum = new Checksum(bytes);
        bytes[0] = 9;
        sum.data()[1] = 9;
        System.out.println(sum + " " + sum.equals(new Checksum(new byte[] {1, 2})));
    }
}
```
```text
false
Checksum[1, 2] true
```

### Remember
- Arrays compare by identity, also inside records.
- Copy in the constructor and in the accessor.
- A copy built from the accessors must be equal to the original.

### Common wrong answers
- "Records do a deep comparison." They call `equals` of each component. Arrays have no content-based `equals`.
- "Cloning in the constructor is enough." The accessor still gives the inner array away.

### Follow-ups
- **Would the first line print `true` if both records got the same array object?** Yes, because the references are identical.
- **What is a good alternative for binary data?** A small final class or this record, with a hash or hex text in `toString`, so that logs stay short.

## Is it allowed to change what a record accessor returns?
id: overriding-accessors
level: advanced
type: tricky

### Short answer
Yes, you can write the accessor yourself, but it must respect a contract. If you create a new record from the results of all accessors, it must be equal to the original. An accessor that rounds, translates or hides the value usually breaks this.

### Explanation
The compiler checks only the form: the accessor must be public, have the component's type, take no parameters and have no `throws` clause. It does not check the meaning.

The generated `equals` and `toString` read the **fields**, not your accessor. Record patterns and most libraries call the **accessor**. If both views differ, you get strange effects. The log shows one value, the JSON contains another, and a copy made through the accessors is not equal to its source.

There are good reasons for an own accessor: returning a defensive copy of an array, or adding documentation or annotations. For a different view of the data, add a method with another name, such as `maskedNumber()`.

If a value must be normalized, do it once in the compact constructor. Then field, accessor, `equals` and `toString` agree.

### Example
```java run
public class Main {
    record BadPrice(double amount) {
        @Override public double amount() { return Math.round(amount); }
    }
    record Card(String number) {
        String masked() { return "**** " + number.substring(number.length() - 4); }
    }

    public static void main(String[] args) {
        BadPrice price = new BadPrice(9.4);
        BadPrice copy = new BadPrice(price.amount());
        System.out.println(price + " " + copy + " " + price.equals(copy));
        if (price instanceof BadPrice(double amount)) System.out.println(amount);
        System.out.println(new Card("4000123412341234").masked());
    }
}
```
```text
BadPrice[amount=9.4] BadPrice[amount=9.0] false
9.0
**** 1234
```

### Remember
- Accessor results must rebuild an equal record.
- `equals` and `toString` read fields, patterns call accessors.
- Normalize in the constructor, not in the accessor.

### Common wrong answers
- "Accessors of records cannot be overridden." They can. `@Override` on them is allowed.
- "The generated toString uses my accessor." It reads the field directly.

### Follow-ups
- **What happens if an accessor throws during pattern matching?** The exception is wrapped in a `MatchException`.
- **Should an accessor return `Optional` for a nullable component?** It cannot, because the return type must be the component's type. Make the component itself match the API you want, or add a second method.

## How does serialization of records differ from normal classes?
id: record-serialization
level: advanced
type: concept

### Short answer
A record that implements `Serializable` is rebuilt through its canonical constructor. For a normal class, Java creates the object without running that class's constructor and fills the fields directly. So the checks of a record also run for data from a stream, and an invalid object cannot appear.

### Explanation
For normal serializable classes, a manipulated stream can create objects that no constructor would allow. You need `readObject` methods with a second copy of all checks. Records close this gap by design.

The other rules:

- `writeObject`, `readObject` and similar hooks are ignored for records. You cannot customize the stream format.
- `writeReplace` and `readResolve` still work.
- The `serialVersionUID` is 0 if you do not declare one, and it does not need to match when a record is read.
- Components are matched **by name**. A component that is missing in the stream gets its default value: `null`, 0 or `false`. An unknown value in the stream is ignored.

The last rule makes adding a component possible, but the constructor must accept the default value. If a new component `currency` must not be null, old data fails. Replacing `null` with a default in the constructor solves this.

Records do not make Java serialization a good idea for untrusted data. The stream can still name other classes. Prefer JSON or another data format, and use filters where the old mechanism stays.

### Example
```java run
import java.io.*;

public class Main {
    static class OldRange implements Serializable {
        final int from, to;
        OldRange(int from, int to) {
            System.out.println("class constructor");
            this.from = from;
            this.to = to;
        }
    }
    record Range(int from, int to) implements Serializable {
        Range { System.out.println("record constructor"); }
    }

    static Object copy(Object o) throws Exception {
        var bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) { out.writeObject(o); }
        try (var in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return in.readObject();
        }
    }

    public static void main(String[] args) throws Exception {
        copy(new OldRange(1, 2));
        System.out.println("--");
        System.out.println(copy(new Range(1, 2)));
    }
}
```
```text
class constructor
--
record constructor
record constructor
Range[from=1, to=2]
```

The class constructor runs once, only for the original. The record constructor runs again for the copy.

### Remember
- Reading a record calls the canonical constructor.
- Values are matched by component name.
- Missing components get default values, so the constructor must handle them.

### Common wrong answers
- "Records are serializable automatically." The record must implement `Serializable`, and so must its component values.
- "Add readObject to validate." It is ignored for records. The constructor does this work.

### Follow-ups
- **Does this protect against all deserialization attacks?** No. It protects the rules of this record. Dangerous classes elsewhere in the stream remain a risk.
- **Can old streams of a class be read after you change the class to a record?** Often, if the class name and the field names and types match and no custom format was used. Test this with real old data.

## What breaks when you add or remove a component in a published record?
id: record-evolution
level: advanced
type: concept

### Short answer
The header is part of the public API, so a change is visible everywhere. Adding a component removes the old canonical constructor, and old record patterns no longer compile. You can keep a second constructor with the old parameters, but patterns have no such solution. Removing or renaming a component also removes its accessor.

### Explanation
Distinguish three kinds of compatibility:

- **Binary.** Already compiled callers of the old constructor fail with `NoSuchMethodError`. An extra constructor with the old signature prevents it. Callers of the remaining accessors continue to work.
- **Source.** New compilation fails at each constructor call without the extra constructor, and at each record pattern, because the number of components must match.
- **Data.** Old JSON or old streams do not contain the new component. It arrives as `null` or 0.

There is also a silent change. `equals` and `hashCode` now include the new component. Two values that were equal before may be different now. This affects sets, map keys and tests.

Changing the **order** of two components with the same type is the most dangerous change. Everything compiles, and the values are swapped.

For types inside one application, this is not a problem: the compiler shows every place. For a library with many users, a normal class with a builder, or an interface with factories, gives you more freedom.

### Example
```java run
public class Main {
    // Version 1 was: record Customer(long id, String name)
    record Customer(long id, String name, String country) {
        Customer {
            if (country == null) country = "unknown";   // old data has no country
        }
        /** Keeps old callers working. */
        Customer(long id, String name) { this(id, name, null); }
    }

    public static void main(String[] args) {
        Customer old = new Customer(7, "Mia");
        Customer now = new Customer(7, "Mia", "NO");
        System.out.println(old);
        System.out.println(old.equals(now));
    }
}
```
```text
Customer[id=7, name=Mia, country=unknown]
false
```

### Remember
- Header = public API: constructor, accessors, patterns, `equals`.
- Keep the old constructor with `this(...)`.
- Never reorder components of the same type.

### Common wrong answers
- "Adding a component at the end is always compatible." The old constructor is gone, and patterns break.
- "With named JSON properties nothing can go wrong." The missing value still arrives as `null` or 0 in your constructor.

### Follow-ups
- **How do you roll out such a change between two services?** First deploy readers that accept both forms, then writers that send the new value, and only then require it.
- **Can you mark a component as deprecated?** Yes, annotations such as `@Deprecated` are allowed on a component. Users then get a warning at the accessor.

## What does this program print? Special double values in records
id: output-double-components
level: advanced
type: output

```java
public class Main {
    record Reading(double value) {}

    public static void main(String[] args) {
        double nan = Double.NaN;
        System.out.println((nan == nan) + " " + new Reading(nan).equals(new Reading(nan)));
        System.out.println((0.0 == -0.0) + " " + new Reading(0.0).equals(new Reading(-0.0)));
        System.out.println(new Reading(0.1 + 0.2).equals(new Reading(0.3)));
    }
}
```

### Short answer
It prints `false true`, then `true false`, then `false`. The generated `equals` compares primitive components as `Double.compare` does and not with `==`. For `NaN` and for the two zeros, both ways give opposite results.

### Explanation
With `==`, `NaN` is not equal to anything, not even to itself. This would break the contract of `equals`: a record must be equal to itself and must be found again in a `HashSet`. So records use the comparison of the wrapper class. There, all `NaN` values are equal, and `0.0` and `-0.0` are different.

The surprise in practice is `-0.0`. It appears, for example, after `-1 * 0.0` or after rounding a small negative number. Two readings look like zero but are not equal, and grouping creates two groups.

The last line is a different topic. `0.1 + 0.2` is not exactly `0.3` in binary. The record compares the exact values, so the result is `false`. Money should be stored as `long` cents or as `BigDecimal`.

If negative zero matters, normalize in the compact constructor: `value = value + 0.0` turns `-0.0` into `0.0`.

### Example
```java run
public class Main {
    record Reading(double value) {}

    public static void main(String[] args) {
        double nan = Double.NaN;
        System.out.println((nan == nan) + " " + new Reading(nan).equals(new Reading(nan)));
        System.out.println((0.0 == -0.0) + " " + new Reading(0.0).equals(new Reading(-0.0)));
        System.out.println(new Reading(0.1 + 0.2).equals(new Reading(0.3)));
    }
}
```
```text
false true
true false
false
```

### Remember
- Primitive components: comparison as in the wrapper's `compare` method.
- `NaN` equals `NaN` in records, `0.0` does not equal `-0.0`.
- Do not use `double` for money or for keys.

### Common wrong answers
- "Primitives are compared with `==`, so NaN readings are never equal." This is true for handwritten code with `==`, not for records.
- "Records allow a small difference between doubles." The comparison is exact.

### Follow-ups
- **What about a `BigDecimal` component?** It uses `BigDecimal.equals`, which also compares the scale. So 1.0 and 1.00 are not equal. Normalize the scale in the constructor.
- **Which rule does `List<Double>` use?** `Double.equals`, which treats `NaN` and the zeros in the same way as records do.

## What does this program print? Record patterns and null
id: output-pattern-null
level: advanced
type: output

```java
public class Main {
    record Address(String city) {}
    record Customer(String name, Address address) {}

    static String city(Object o) {
        return switch (o) {
            case Customer(var name, Address(var city)) -> name + " in " + city;
            case Customer(var name, var address) -> name + " with " + address;
            case null -> "nothing";
            default -> "other";
        };
    }

    public static void main(String[] args) {
        System.out.println(city(new Customer("Mia", new Address(null))));
        System.out.println(city(new Customer("Tom", null)));
        System.out.println(city(null));
    }
}
```

### Short answer
It prints `Mia in null`, `Tom with null` and `nothing`. A record pattern never matches `null`, so Tom's missing address does not match `Address(var city)`. But `var` accepts every value, including `null`.

### Explanation
Go through the cases:

1. Mia has an address object. The inner record pattern matches it. Its component is `null`, and `var city` accepts this.
2. Tom's address is `null`. The nested pattern `Address(var city)` would have to call an accessor on `null`, so it does not match. The `switch` continues with the next case, where `var address` accepts `null`.
3. The whole value is `null`. Only `case null` handles it. Without that case, the `switch` would throw a `NullPointerException`.

So a nested pattern is also a safe `null` check. No `NullPointerException` occurs inside the pattern.

A type pattern such as `String city` for a component of type `String` behaves like `var`. It covers all possible values of the component and accepts `null` too. This surprises people, because `x instanceof String s` at the top level is false for `null`.

### Example
```java run
public class Main {
    record Address(String city) {}
    record Customer(String name, Address address) {}

    static String city(Object o) {
        return switch (o) {
            case Customer(var name, Address(var city)) -> name + " in " + city;
            case Customer(var name, var address) -> name + " with " + address;
            case null -> "nothing";
            default -> "other";
        };
    }

    public static void main(String[] args) {
        System.out.println(city(new Customer("Mia", new Address(null))));
        System.out.println(city(new Customer("Tom", null)));
        System.out.println(city(null));
    }
}
```
```text
Mia in null
Tom with null
nothing
```

### Remember
- A record pattern does not match `null`.
- `var` and a covering type accept `null` components.
- A `switch` without `case null` throws for `null`.

### Common wrong answers
- "The second call throws NullPointerException." The nested pattern simply does not match.
- "`default` handles null." It does not. Only `case null` does. `case null, default` handles both.

### Follow-ups
- **What if the second case is removed?** Tom goes to `default` and the result is `other`.
- **What if the two `Customer` cases change places?** The code does not compile. The general case would come first and cover the special one.

## A new record DTO leaks personal data into the logs. What do you do?
id: scenario-tostring-leak
level: intermediate
type: scenario

A team replaced its request classes with records. After the release, the log platform contains phone numbers and access tokens in plain text. Nobody changed the logging code. Explain the cause and your steps.

### Short answer
The old classes had no `toString`, so the logs showed only something like `LoginRequest@1a2b`. A record prints all components. I stop the leak first, replace the exposed tokens, clean the logs, and then make sensitive values safe by type, so that no log line can print them.

### Explanation
I would order the work by damage:

1. **Stop it.** Turn off the log statement or raise its level. This is faster than a release.
2. **Limit the damage.** Treat the tokens as stolen: revoke and replace them. Find out who can read the logs and how long they are kept. Inform the people responsible for data protection.
3. **Repair the code.** Overriding `toString` in one record helps now. But the next record has the same problem.
4. **Repair the design.** Wrap secrets in a small type whose `toString` returns a mask. Each record that contains it is then safe automatically. The real value needs an explicit call, which is easy to find in a review.
5. **Prevent it.** Do not log complete request objects. Add masking in the log pipeline as a second layer, and a test for the text of sensitive records.

The lesson for the team: `toString` of a record is a feature for debugging, and it changes what old code writes.

### Example
```java run
public class Main {
    static final class Secret {
        private final String value;
        Secret(String value) { this.value = value; }
        String reveal() { return value; }
        @Override public String toString() { return "***"; }
    }
    record LoginRequest(String user, Secret token) {}

    public static void main(String[] args) {
        LoginRequest request = new LoginRequest("mia", new Secret("abc-123"));
        System.out.println("received " + request);
        System.out.println(request.token().reveal().length());
    }
}
```
```text
received LoginRequest[user=mia, token=***]
7
```

`Secret` is a class and not a record, because a record cannot hide its component.

### Remember
- The generated `toString` prints every component.
- Protect the value by its type, not at each log line.
- Exposed credentials must be replaced, not only hidden.

### Common wrong answers
- "Remove the lines from the log, then it is solved." Copies may exist, and the tokens still work.
- "Go back to classes." The cause is logging whole objects with secrets. A class with a generated `toString` has the same problem.

### Follow-ups
- **What does the missing `equals` in `Secret` mean for the record?** Two requests with the same token text are not equal. Add `equals` and `hashCode` if you need this.
- **Does the mask also affect JSON?** No. A JSON library does not use `toString` for such objects. Configure it separately.

## Money was sent to the wrong account because two record arguments were swapped. How do you prevent it?
id: scenario-swapped-arguments
level: advanced
type: scenario

The code has `record Transfer(String fromAccount, String toAccount, long amount, long fee)`. A developer wrote `new Transfer(target, source, fee, amount)`. It compiled, and the tests used equal values. What do you change?

### Short answer
The compiler could not help, because the two texts and the two numbers have the same types. I give each concept its own small record, such as `AccountId` and `Money`, and check rules between values in the constructor. For wide records I add a builder or split them into parts.

### Explanation
Java has no named arguments, so the position alone gives the meaning. This is a real weakness of records with many components of the same type.

Measures, from strong to weak:

- **Small types.** `record AccountId(String value)` can validate the format once. Mixing up `AccountId` with a customer name no longer compiles.
- **Different roles.** Source and target are both accounts, so even `AccountId` does not prevent this swap. Give the roles types too, `Source` and `Target`, or build the transfer in steps: `Transfer.from(a).to(b)`. Use this where a mistake is expensive.
- **Checks between components.** A fee larger than the amount is suspicious. The constructor can reject it.
- **Tests with different values.** A test with `"A"`, `"A"`, 1, 1 cannot find a swap. Use values that are all different.

The cost of small types is an extra object each and some more code when reading data. In business code this is normally not important. In a tight loop over millions of values, measure first.

### Example
```java run
public class Main {
    record AccountId(String value) {
        AccountId {
            if (!value.matches("[A-Z]{2}\\d{4}")) throw new IllegalArgumentException("bad account " + value);
        }
    }
    record Source(AccountId id) {}
    record Target(AccountId id) {}
    record Cents(long value) {}

    record Transfer(Source source, Target target, Cents amount, Cents fee) {
        Transfer {
            if (source.id().equals(target.id())) throw new IllegalArgumentException("same account");
            if (fee.value() >= amount.value()) throw new IllegalArgumentException("fee is not below amount");
        }
    }

    public static void main(String[] args) {
        Source source = new Source(new AccountId("NO1111"));
        Target target = new Target(new AccountId("NO2222"));
        System.out.println(new Transfer(source, target, new Cents(5000), new Cents(20)).amount());
        try {
            new Transfer(source, target, new Cents(20), new Cents(5000));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
Cents[value=5000]
fee is not below amount
```

Swapping `source` and `target` in this version does not compile.

### Remember
- The same type twice in a header is a risk.
- Small records are cheap to write and move errors to the compiler.
- Test with values that are all different.

### Common wrong answers
- "Better code reviews solve it." A swap of similar names is hard to see. Let the compiler find it.
- "Use a builder, then swaps are impossible." A builder makes them less likely, because the names are visible. It does not check meaning.

### Follow-ups
- **Will value classes remove the cost of small types?** That is a goal of the project Valhalla. It is not part of Java 25.
- **How do you keep the JSON simple with such types?** Let the library write the small record as a plain value, for example with Jackson's `@JsonValue`.

## Write a Money record that is safe to add and compare
id: coding-money-record
level: intermediate
type: coding

Create a record `Money` with an amount and a currency code. Requirements:

- The amount always has two decimal places. More than two real decimal places are an error.
- `new Money("5", "eur")` equals `new Money("5.00", "EUR")`
- `plus` works only for the same currency
- Amounts of the same currency can be sorted

Explain where each rule belongs.

### Short answer
All rules for a single value belong in the compact constructor: set the scale, change the currency to upper case and reject bad input. After that, the generated `equals` is correct. The rule about two values, the same currency, belongs in `plus` and `compareTo`.

### Explanation
The main trap is `BigDecimal.equals`. It compares the scale too, so 5 and 5.00 are not equal. By setting the scale to 2 in the constructor, all instances have the same form, and the generated `equals` and `hashCode` work.

`RoundingMode.UNNECESSARY` means "this must fit exactly". If rounding would be needed, `setScale` throws an `ArithmeticException`. For money this is better than silent rounding.

`toUpperCase(Locale.ROOT)` avoids surprises with the default language of the server. In a Turkish locale, the letter `i` has a different upper case form.

`compareTo` is consistent with `equals` here, because the scale is always equal. So `Money` behaves the same in a `HashSet` and in a `TreeSet`.

Every operation takes constant time for normal amounts.

### Solution
```java run
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

public class Main {
    record Money(BigDecimal amount, String currency) implements Comparable<Money> {
        Money {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
            currency = currency.toUpperCase(Locale.ROOT);
            if (!currency.matches("[A-Z]{3}")) throw new IllegalArgumentException("currency " + currency);
        }
        Money(String amount, String currency) { this(new BigDecimal(amount), currency); }

        Money plus(Money other) {
            requireSameCurrency(other);
            return new Money(amount.add(other.amount), currency);
        }
        @Override public int compareTo(Money other) {
            requireSameCurrency(other);
            return amount.compareTo(other.amount);
        }
        private void requireSameCurrency(Money other) {
            if (!currency.equals(other.currency)) {
                throw new IllegalArgumentException(currency + " and " + other.currency);
            }
        }
        @Override public String toString() { return amount + " " + currency; }
    }

    public static void main(String[] args) {
        System.out.println(new Money("5", "eur").equals(new Money("5.00", "EUR")));
        System.out.println(new Money("0.10", "EUR").plus(new Money("0.20", "EUR")));
        List<Money> prices = List.of(new Money("9", "EUR"), new Money("1.5", "EUR"));
        System.out.println(prices.stream().sorted().toList());
        try {
            new Money("1", "EUR").plus(new Money("1", "USD"));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
        try {
            new Money("1.005", "EUR");
        } catch (ArithmeticException e) {
            System.out.println("not exact");
        }
    }
}
```
```text
true
0.30 EUR
[1.50 EUR, 9.00 EUR]
EUR and USD
not exact
```

### Remember
- Normalize in the constructor, so that the generated `equals` is right.
- `BigDecimal.equals` compares the scale.
- Rules between two values belong in the methods.

### Common wrong answers
- "Use double and round for display." Errors add up, and `equals` becomes unreliable.
- "Override equals with compareTo and leave the rest." Then `hashCode` no longer fits. Normalizing avoids both problems.

### Follow-ups
- **What about currencies without two decimal places, such as the yen?** Use `java.util.Currency` and its `getDefaultFractionDigits()` for the scale.
- **How do you divide money between three people?** Work in cents, give each person the integer part, and distribute the remaining cents one by one. The sum then stays exact.

## Build a small expression evaluator with sealed records
id: coding-expression-evaluator
level: advanced
type: coding

A price rule is an expression, for example `(quantity * 3) + 5`. Model it with records and write two operations:

- `eval(expression, variables)` calculates the value. With `quantity = 4` the example gives 17.
- `simplify(expression)` removes useless parts: `x * 1` becomes `x`, `x * 0` becomes `0`, `x + 0` becomes `x`.

An unknown variable must give a clear error.

### Short answer
I define a sealed interface `Expr` with the records `Num`, `Var`, `Add` and `Mul`. Each operation is one recursive `switch` with record patterns. The compiler checks that all types are handled. Both operations visit each part once, so they take O(n) time, and the stack depth equals the depth of the expression.

### Explanation
Records fit very well, because an expression is pure, immutable data. `equals` comes for free, so tests can compare whole trees.

In `simplify`, work from the bottom to the top. First simplify the children, then look at the result. If you test the parent first, `(x * 1) * 1` is only partly simplified.

A record pattern cannot contain a constant: you cannot write `Mul(var x, Num(1))` in Java 25. You bind the value and test it in a `when` clause, as the solution does.

Compare this with the visitor pattern. Before Java 21, each new operation needed a visitor class, and each type needed an `accept` method. The `switch` replaces both. The other direction is still more work: a new type such as `Div` must be added to every `switch`. The compiler finds these places.

### Solution
```java run
import java.util.Map;

public class Main {
    sealed interface Expr permits Num, Var, Add, Mul {}
    record Num(long value) implements Expr {}
    record Var(String name) implements Expr {}
    record Add(Expr left, Expr right) implements Expr {}
    record Mul(Expr left, Expr right) implements Expr {}

    static long eval(Expr e, Map<String, Long> variables) {
        return switch (e) {
            case Num(long value) -> value;
            case Var(String name) -> {
                Long value = variables.get(name);
                if (value == null) throw new IllegalArgumentException("unknown variable " + name);
                yield value;
            }
            case Add(Expr l, Expr r) -> Math.addExact(eval(l, variables), eval(r, variables));
            case Mul(Expr l, Expr r) -> Math.multiplyExact(eval(l, variables), eval(r, variables));
        };
    }

    static Expr simplify(Expr e) {
        return switch (e) {
            case Num n -> n;
            case Var v -> v;
            case Add(Expr l, Expr r) -> simplifyAdd(new Add(simplify(l), simplify(r)));
            case Mul(Expr l, Expr r) -> simplifyMul(new Mul(simplify(l), simplify(r)));
        };
    }

    private static Expr simplifyAdd(Add add) {
        return switch (add) {
            case Add(Num(long a), Expr r) when a == 0 -> r;
            case Add(Expr l, Num(long b)) when b == 0 -> l;
            default -> add;
        };
    }

    private static Expr simplifyMul(Mul mul) {
        return switch (mul) {
            case Mul(Num(long a), Expr r) when a == 0 || a == 1 -> a == 0 ? new Num(0) : r;
            case Mul(Expr l, Num(long b)) when b == 0 || b == 1 -> b == 0 ? new Num(0) : l;
            default -> mul;
        };
    }

    public static void main(String[] args) {
        Expr quantity = new Var("quantity");
        Expr price = new Add(new Mul(quantity, new Num(3)), new Num(5));
        System.out.println(eval(price, Map.of("quantity", 4L)));
        System.out.println(simplify(new Mul(new Mul(quantity, new Num(1)), new Num(1))));
        System.out.println(simplify(new Add(new Mul(quantity, new Num(0)), new Num(7))).equals(new Num(7)));
        try {
            eval(price, Map.of());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
17
Var[name=quantity]
true
unknown variable quantity
```

### Remember
- Sealed interface plus records plus `switch` for tree-shaped data.
- Simplify the children first.
- Without `default` in the main `switch`, new types cause a compile error.

### Common wrong answers
- "Put `eval` as a method in each record." This works well too. It is better when types change often, and worse when operations are added often. Name the trade-off.
- "Use strings and parse them each time." Parsing is a separate step. Evaluate a tree, not text.

### Follow-ups
- **What happens with a very deep expression?** The recursion can end with a `StackOverflowError`. Limit the depth when you parse input from users, or use an explicit stack.
- **Is `x * 0 = 0` always right?** For `long` values yes. If `x` contains an unknown variable or an overflow, the simplified form hides that error. With `double`, `NaN` would also be a problem.
