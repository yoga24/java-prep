## What does SOLID stand for, and what problem does it solve?
id: solid-overview
level: basic
type: concept

### Short answer
SOLID stands for Single Responsibility, Open/Closed, Liskov Substitution, Interface Segregation and Dependency Inversion. The common goal is code that can be changed safely. A new requirement should touch few classes, and it should not break others.

### Explanation
A list of five names is not enough in an interview. Connect each one with the pain it prevents:

- **S:** two teams change the same class and break each other's work.
- **O:** every new variant changes the same long method.
- **L:** a new subclass makes old code fail.
- **I:** a change in a method you never use forces you to change or compile your code again.
- **D:** business rules cannot be tested without a database.

The principles were collected by Robert C. Martin around the year 2000. The Liskov principle goes back to Barbara Liskov in 1987, and the term Open/Closed to Bertrand Meyer in 1988.

A senior answer adds a limit. The principles help where code changes often. In stable or small code, extra classes and interfaces cost more than they give.

### Example
```java run
import java.util.Map;
import java.util.function.IntUnaryOperator;

public class Main {
    // Open for new countries, and the calculation itself stays closed
    static final Map<String, IntUnaryOperator> TAX = Map.of(
            "DE", cents -> cents * 19 / 100,
            "CH", cents -> cents * 81 / 1000);

    static int gross(String country, int cents) {
        IntUnaryOperator tax = TAX.get(country);
        if (tax == null) throw new IllegalArgumentException("no tax rule for " + country);
        return cents + tax.applyAsInt(cents);
    }

    public static void main(String[] args) {
        System.out.println(gross("DE", 10_000) + " " + gross("CH", 10_000));
    }
}
```

```text
11900 10810
```

### Remember
- Explain the pain, not only the name.
- All five principles limit the effect of a change.
- They are guidelines, not rules that a tool can check.

### Common wrong answers
- "SOLID makes the program faster." It has nothing to do with speed.
- "Good code must follow all five everywhere." Each abstraction has a price and needs a reason.

### Follow-ups
- **Which principle is the most important for you?** A good answer names one with a real case, for example dependency inversion because it made a pricing engine testable.
- **Do the principles apply to functional code?** The ideas do. A function with one task and behavior passed in as a parameter follows the same thinking.

## What does "one reason to change" mean in the Single Responsibility Principle?
id: srp-reason-to-change
level: basic
type: concept

### Short answer
A class should serve one group of people who ask for changes. If the finance team changes the calculation and the design team changes the layout in the same class, it has two reasons to change. Then a layout change can break the calculation. I separate the code along these reasons.

### Explanation
"Does one thing" is too vague, because the size of a thing is a matter of opinion. The better question is: **who** can request a change here?

A classic example is an `Invoice` class with `total()`, `toHtml()` and `save()`. The total belongs to finance, the page to marketing, and the storage to operations. The three parts also have different speeds of change and need different tests.

After the split, `Invoice` keeps the data and the calculation, because they belong together. Two other classes take an `Invoice` and print or store it.

The principle also works in the other direction. Things that change **for the same reason** should be together. If one new tax rule touches six classes, the responsibility has been spread too thin.

### Example
```java run
import java.util.List;

public class Main {
    record Line(String name, int cents) { }

    record Invoice(List<Line> lines) {                    // changes with the rules of finance
        int total() { return lines.stream().mapToInt(Line::cents).sum(); }
    }
    static class TextInvoicePrinter {                     // changes with the layout
        String print(Invoice invoice) {
            var out = new StringBuilder();
            for (Line l : invoice.lines()) out.append(l.name()).append(' ').append(l.cents()).append('\n');
            return out.append("total ").append(invoice.total()).toString();
        }
    }

    public static void main(String[] args) {
        var invoice = new Invoice(List.of(new Line("book", 2000), new Line("pen", 300)));
        System.out.println(new TextInvoicePrinter().print(invoice));
    }
}
```

```text
book 2000
pen 300
total 2300
```

### Remember
- A responsibility is a reason to change, and reasons come from people.
- Keep data together with the rules that protect it.
- Split layout, storage and calculation.

### Common wrong answers
- "Move all logic out of Invoice into services." Then the data has no protection. The calculation belongs to the invoice.
- "A class with many lines always violates the principle." Length is a hint, not a proof.

### Follow-ups
- **How do you find violations in an old project?** Look in the version history for classes that change often and for unrelated tickets.
- **Does the principle apply to methods?** Yes. A method that checks, calculates and stores is easier to test when each step is separate.

## What does the Open/Closed Principle mean in practice?
id: ocp-in-practice
level: basic
type: concept

### Short answer
I should be able to add behavior without changing code that already works. A common way is an interface with one implementation for each variant. A new shipping type is then a new class, and the class that uses it stays the same. I apply this only where I really expect new variants.

### Explanation
Every change of working code can break it and needs a new test of all variants. If the variants are separate, a new one can only break itself.

"Closed" does not mean that a file may never be edited. Errors are corrected, and requirements change. It means that the expected kind of extension does not require it.

Someone must still select the variant. Typical solutions are a `Map` from a key to a strategy, a list of handlers that are asked one after the other, `ServiceLoader`, or the injection of all implementations by a framework.

The hard part is choosing the right direction. If you prepare for new shipping types, but the business asks for new steps in every shipping type, your design does not help. For this reason many experienced developers wait for the second or third variant before they build the extension point.

### Example
```java run
import java.util.List;

public class Main {
    interface Shipping {
        boolean fits(int grams);
        int cost(int grams);
    }
    record Letter() implements Shipping {
        public boolean fits(int grams) { return grams <= 500; }
        public int cost(int grams) { return 150; }
    }
    record Parcel() implements Shipping {
        public boolean fits(int grams) { return grams <= 30_000; }
        public int cost(int grams) { return 500 + grams / 100; }
    }

    static int cheapest(List<Shipping> options, int grams) {       // never changes for a new option
        return options.stream().filter(s -> s.fits(grams)).mapToInt(s -> s.cost(grams)).min().orElseThrow();
    }

    public static void main(String[] args) {
        List<Shipping> options = List.of(new Letter(), new Parcel());
        System.out.println(cheapest(options, 200) + " " + cheapest(options, 2_000));
    }
}
```

```text
150 520
```

### Remember
- New variant, new class, no change in the user of the variants.
- You are open in one direction only, so choose it with care.
- Lambdas and maps are often enough. You do not need a class hierarchy.

### Common wrong answers
- "Open/Closed means using inheritance." Interfaces, functions and configuration work as well, and usually better.
- "You may never edit an existing class." The principle is about expected extensions, not about corrections.

### Follow-ups
- **Where does the `if` go?** To the one place that creates or selects the variants. It exists once and not in every method.
- **What does the JDK offer to find implementations?** `ServiceLoader` finds classes that are registered in a module or in `META-INF/services`.

## What does the Liskov Substitution Principle require?
id: lsp-contracts
level: intermediate
type: concept

### Short answer
Code that works with a supertype must also work with every subtype, without knowing it. A subtype must not demand more from the caller, must not guarantee less, and must keep the invariants. It is about behavior, not only about signatures.

### Explanation
A supertype is a promise. Take `interface Storage` with the documentation "`read` returns the last value written with `save`". A subtype can break this in several ways:

- **Stronger precondition:** `save` accepts only names with up to 8 characters. Callers with longer names now fail.
- **Weaker postcondition:** `read` may return an old value for some seconds. A caller that reads after writing gets wrong data.
- **Broken history:** a subtype of an immutable type adds a setter.
- **Unexpected exceptions:** `save` throws `UnsupportedOperationException`.

You recognize violations in the calling code. When callers contain `if (storage instanceof SlowStorage)`, the subtype was not a real replacement.

There are three repairs. Weaken the promise of the supertype, so that all subtypes can keep it. Split the type, so that only some promise the extra ability. Or do not make it a subtype and use composition.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    interface Storage {
        void save(String name, String value);
        /** Returns the last value saved under this name. */
        String read(String name);
    }
    static class MemoryStorage implements Storage {
        final Map<String, String> data = new HashMap<>();
        public void save(String name, String value) { data.put(name, value); }
        public String read(String name) { return data.get(name); }
    }
    static class ShortNameStorage extends MemoryStorage {          // breaks the contract silently
        @Override public void save(String name, String value) {
            super.save(name.substring(0, Math.min(8, name.length())), value);
        }
    }

    static boolean keepsContract(Storage s) {                       // a small contract test
        s.save("invoice-2026-01", "a");
        s.save("invoice-2026-02", "b");
        return "a".equals(s.read("invoice-2026-01"));
    }

    public static void main(String[] args) {
        System.out.println(keepsContract(new MemoryStorage()));
        System.out.println(keepsContract(new ShortNameStorage()));
    }
}
```

```text
true
false
```

### Remember
- Do not demand more, do not promise less.
- `instanceof` in callers is a warning sign.
- The documentation of a type is part of its contract.

### Common wrong answers
- "If it compiles, the principle holds." The compiler does not know the documentation.
- "The subclass must behave exactly the same." It may behave differently inside the limits of the contract.

### Follow-ups
- **How do you test it?** Write the tests against the interface once, and run them for each implementation.
- **Is a faster or slower implementation a violation?** Only if the contract says something about time. Callers may still depend on it, so document it.

## What is the Interface Segregation Principle?
id: isp
level: intermediate
type: concept

### Short answer
Clients should not depend on methods they do not use. Instead of one large interface, I define small interfaces for the roles that callers need. A class may implement several of them. Each caller then sees only its part.

### Explanation
A large interface creates problems on both sides:

- **Implementers** must write methods that make no sense for them. They leave them empty or throw an exception, which also breaks the Liskov principle.
- **Callers** depend on more than they need. A change for one caller affects all others. In tests, a hand-written replacement must implement twenty methods.

The best starting point is the caller. Ask what this class needs, and give the interface a name for this role. `ReportJob` needs `OrderReader`, not the complete `OrderRepository`.

An important detail: one class with many methods is not a problem in itself. `ArrayList` has many methods, but callers can receive it as `Iterable`, `Collection` or `List`.

The limit is common sense. One interface for each method makes signatures hard to read. Methods that are always used together, such as `lock` and `unlock`, belong in one interface.

### Example
```java
interface OrderReader { Optional<String> find(long id); }
interface OrderWriter { void save(long id, String order); }

class OrderStore implements OrderReader, OrderWriter {         // one class, two roles
    private final Map<Long, String> orders = new HashMap<>();
    @Override public Optional<String> find(long id) { return Optional.ofNullable(orders.get(id)); }
    @Override public void save(long id, String order) { orders.put(id, order); }
}

class ReportJob {
    private final OrderReader orders;                          // cannot change any order
    ReportJob(OrderReader orders) { this.orders = orders; }
    String line(long id) { return orders.find(id).orElse("missing"); }
}
```

### Remember
- Design interfaces from the view of the caller.
- One class can fulfil several roles.
- A read-only role also protects against accidental changes.

### Common wrong answers
- "Every interface should have exactly one method." It should have the methods that one role needs together.
- "Default methods solve the problem." They hide missing abilities. The caller still cannot see what is supported.

### Follow-ups
- **How does this differ from Single Responsibility?** Single Responsibility looks at the reasons to change a class. Interface Segregation looks at what each caller must know.
- **How can a method demand two roles?** With a type parameter that has two bounds: `<T extends OrderReader & OrderWriter>`.

## What is the difference between dependency inversion, dependency injection and inversion of control?
id: dip-vs-di-vs-ioc
level: intermediate
type: concept

### Short answer
Dependency inversion is a design principle: business code and technical code both depend on an abstraction, and the business side owns it. Dependency injection is a technique: an object receives its helpers from outside. Inversion of control is the general idea that a framework calls your code and not the other way around.

### Explanation
The terms are independent, and examples show this best:

- **Injection without inversion:** the constructor takes a `MySqlOrderDao`. It is injected, but the business class still depends on MySQL.
- **Inversion without a framework:** `main` creates `new OrderService(new JdbcOrders(dataSource))`. The service knows only its own interface.
- **Inversion of control without injection:** a servlet container calls `doGet`. A template method in a superclass calls your step.

Constructor injection is usually preferred. Required helpers are visible, fields can be `final`, and an object without its helpers cannot exist. It also shows problems: a constructor with nine parameters says that the class does too much. Field injection hides this and makes tests depend on a container or reflection.

A service locator, where the class asks a global registry for its helpers, is the opposite style. The dependencies are hidden inside the methods and missing ones are found only at run time.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    interface Receipts { void deliver(String customer, int cents); }      // owned by the business code

    static final class PaymentService {
        private final Receipts receipts;
        PaymentService(Receipts receipts) { this.receipts = receipts; }   // injection
        void pay(String customer, int cents) { receipts.deliver(customer, cents); }
    }

    static final class ConsoleReceipts implements Receipts {              // technical detail
        @Override public void deliver(String c, int cents) { System.out.println(c + " paid " + cents); }
    }

    public static void main(String[] args) {
        new PaymentService(new ConsoleReceipts()).pay("Mia", 990);         // composition root

        List<String> recorded = new ArrayList<>();
        new PaymentService((c, cents) -> recorded.add(c)).pay("Tom", 100); // test without a framework
        System.out.println(recorded);
    }
}
```

```text
Mia paid 990
[Tom]
```

### Remember
- Inversion: which way the source code dependency points.
- Injection: how the object gets its helpers.
- You need no framework for either of them.

### Common wrong answers
- "Using Spring means that I follow dependency inversion." Spring injects whatever you ask for, including concrete classes.
- "Inversion means that the database calls the service." The calls stay the same. Only the source code dependency changes its direction.

### Follow-ups
- **Must every dependency be an interface?** No. Stable value types and pure calculations such as `BigDecimal` or your own `TaxTable` can be used directly.
- **Who creates the objects at the end?** The composition root, which is `main` or the container. It is the only place that knows all concrete classes.

## Why can a Square not simply extend a Rectangle?
id: square-rectangle
level: intermediate
type: tricky

### Short answer
In mathematics a square is a rectangle. But a mutable `Rectangle` promises that width and height can be changed independently. A `Square` cannot keep this promise, so code that works with rectangles gives wrong results. The problem is the mutability. With immutable shapes it disappears.

### Explanation
The example teaches that "is a" in real life is not the same as "can replace" in code. The question is what the type promises.

`Rectangle.setWidth(w)` has the postcondition "the width is w **and the height is unchanged**". The second half is rarely written down, but callers rely on it. `Square` must change both sides and breaks it.

Possible repairs:

1. **Immutable types.** `withWidth(w)` returns a new `Rectangle`. For a square, the result is just no longer a square, and nothing is broken.
2. **A smaller common type.** `Shape` with `area()` promises nothing about sides.
3. **No subtype.** A factory method `Rectangle.square(5)` is enough if a square has no behavior of its own.

The same pattern exists in business code. A `FixedPriceContract` extends `Contract`, but cannot support `changePrice`. A `ReadOnlyAccount` extends `Account`, but refuses `deposit`.

### Example
```java run
public class Main {
    sealed interface Shape permits Rectangle, Square { int area(); }
    record Rectangle(int width, int height) implements Shape {
        public int area() { return width * height; }
        Rectangle withWidth(int newWidth) { return new Rectangle(newWidth, height); }
    }
    record Square(int side) implements Shape {
        public int area() { return side * side; }
        Rectangle withWidth(int newWidth) { return new Rectangle(newWidth, side); }
    }

    public static void main(String[] args) {
        System.out.println(new Rectangle(2, 5).withWidth(4).area());
        System.out.println(new Square(5).withWidth(4).area());
        System.out.println(new Square(5).area());
    }
}
```

```text
20
20
25
```

### Remember
- Ask "can it replace?", not "is it a?".
- Setters create promises that subtypes often cannot keep.
- Immutability removes many substitution problems.

### Common wrong answers
- "Let setWidth in Square throw an exception." This breaks the contract even more visibly.
- "Override both setters to change both sides." This is exactly the version that surprises the caller.

### Follow-ups
- **Would it be right the other way around, Rectangle extends Square?** No. A square promises equal sides, and a rectangle does not keep that.
- **Where have you seen this in business code?** Typical cases are read-only versions of a changeable type, or special contracts that refuse some operations.

## Does the Single Responsibility Principle mean that a class has only one method?
id: srp-one-method-myth
level: basic
type: tricky

### Short answer
No. A class can have many methods, as long as they serve the same subject and change for the same reason. `String` has dozens of methods and one responsibility. Splitting every method into its own class destroys cohesion and makes the code harder to follow.

### Explanation
The misunderstanding comes from the phrase "a class should do one thing". The principle is about the reasons for a change, not about counting.

A useful example is a bank account with `deposit`, `withdraw`, `balance` and `history`. All four work with the same data and protect the same rule. Four classes such as `AccountDepositor` and `AccountWithdrawer` would need access to the internal balance. The data would have to be public, and encapsulation would be lost.

Signs that a split went too far:

- Classes are named after verbs and have one method, and each has only one caller.
- To understand one use case, you must open ten files.
- One change request always touches the same group of classes.

Signs that a split is missing:

- Groups of methods use different fields.
- The constructor needs many helpers, and most methods use only one of them.
- The name contains "And", or is as general as `Manager`.

### Example
```java run
public class Main {
    static final class Account {                     // several methods, one responsibility
        private long cents;
        private int bookings;
        void deposit(long amount) { change(amount); }
        void withdraw(long amount) { change(-amount); }
        long balance() { return cents; }
        int bookings() { return bookings; }
        private void change(long amount) {
            if (cents + amount < 0) throw new IllegalStateException("not enough money");
            cents += amount;
            bookings++;
        }
    }

    public static void main(String[] args) {
        Account a = new Account();
        a.deposit(500);
        a.withdraw(200);
        System.out.println(a.balance() + " after " + a.bookings() + " bookings");
    }
}
```

```text
300 after 2 bookings
```

### Remember
- Count reasons to change, not methods.
- Methods that share data and a rule belong together.
- Too much splitting is a design problem as well.

### Common wrong answers
- "A class should have at most 100 lines." There is no such number in the principle.
- "Every service method should become its own class." This can be a useful style for large use cases, but the principle does not demand it.

### Follow-ups
- **What do you do with a utility class?** Check whether its methods have a common subject. `DateFormats` is fine, while `Utils` usually collects unrelated code.
- **Can one class with one method violate the principle?** Yes. One method can check input, calculate, store and send mail.

## Do sealed types and pattern matching violate the Open/Closed Principle?
id: ocp-sealed-types
level: advanced
type: concept

### Short answer
Not in general. They are open in a different direction. With an interface and polymorphic methods, new types are easy and new operations are hard. With a sealed type and a `switch`, new operations are easy, and a new type makes the compiler show all places to change. The right choice depends on which change you expect.

### Explanation
Open/Closed is often read as "never use `switch`". This was a good rule when a missing case was found only at run time. Since Java 21, a `switch` over a sealed type is checked for completeness, so a new subtype leads to compile errors and not to silent failures.

Use the polymorphic style when:

- Others outside your module add types, for example plugins or payment providers.
- The operations are few and stable.

Use the sealed style when:

- The set of types is part of the business domain and closed, for example the results of a payment.
- Many operations exist that do not belong to the types, such as JSON output, audit texts or statistics.

The compiler helps only if you avoid `default`. A `default` branch hides new types again.

There is a run-time risk. If a new subtype comes from a newer JAR and the class with the `switch` was not compiled again, an expression without a matching case throws a `MatchException`. So keep sealed types and their switches in modules that are released together.

### Example
```java run
public class Main {
    sealed interface PaymentResult permits Paid, Declined, Pending { }
    record Paid(String reference) implements PaymentResult { }
    record Declined(String reason) implements PaymentResult { }
    record Pending() implements PaymentResult { }

    static String message(PaymentResult r) {
        return switch (r) {
            case Paid(String reference) -> "Thank you, reference " + reference;
            case Declined(String reason) -> "Payment declined: " + reason;
            case Pending() -> "We are waiting for your bank";
        };
    }
    static boolean canRetry(PaymentResult r) {                 // a new operation, no type changed
        return switch (r) {
            case Declined d -> !d.reason().equals("card blocked");
            case Paid p -> false;
            case Pending p -> false;
        };
    }

    public static void main(String[] args) {
        PaymentResult r = new Declined("limit reached");
        System.out.println(message(r) + ", retry " + canRetry(r));
    }
}
```

```text
Payment declined: limit reached, retry true
```

### Remember
- Decide first: more new types or more new operations?
- No `default` in a `switch` over a sealed type.
- Release sealed types together with the code that switches over them.

### Common wrong answers
- "Any switch over types is a design error." It is a safe design for closed sets of types.
- "Sealed classes cannot be extended at all." They can be extended by the types in the `permits` list, and a `non-sealed` subtype opens the hierarchy again.

### Follow-ups
- **How did people solve this before Java 21?** With the visitor pattern. It also makes new operations easy, but needs much more code.
- **Can a public library use sealed types?** Yes, but adding a subtype later breaks the source code of clients with a complete `switch`.

## Which Liskov rules does the Java compiler check, and which not?
id: lsp-compiler-limits
level: advanced
type: concept

### Short answer
The compiler checks signatures: the return type may only be narrower, access only wider, and checked exceptions only fewer. It does not check meaning. Stronger preconditions, weaker guarantees, broken invariants, unchecked exceptions and different behavior with threads all compile without a warning.

### Explanation
In theory, a subtype may accept **more general** parameters (contravariance) and return **more specific** results (covariance). Java supports only the second for overriding. A more general parameter type creates an overload.

Two places in the language are weaker than the principle:

- **Arrays are covariant.** `String[]` is a subtype of `Object[]`, although it cannot store every object. The JVM must check each write and may throw an `ArrayStoreException`. Generics are invariant for this reason: a `List<String>` is not a `List<Object>`.
- **Optional operations.** The documentation of `Collection` allows `add` to throw `UnsupportedOperationException`. Formally, `List.of` therefore keeps the contract. In practice, the contract is so weak that a caller cannot rely on `add`.

This gives an important insight: you can satisfy the principle by weakening the contract, but the caller pays for it.

For things the compiler cannot see, use contract tests, precise documentation, and immutable types. For thread safety, say explicitly in the supertype what implementations must guarantee.

### Example
```java run
import java.util.List;

public class Main {
    static void fill(Object[] target) { target[0] = 42; }          // compiles for every array

    public static void main(String[] args) {
        fill(new Object[1]);
        try {
            fill(new String[1]);
        } catch (ArrayStoreException e) {
            System.out.println("ArrayStoreException " + e.getMessage());
        }
        List<? extends Number> prices = List.of(1, 2.5);           // reading is safe, adding is forbidden
        double sum = 0;
        for (Number n : prices) sum += n.doubleValue();
        System.out.println(sum);
    }
}
```

```text
ArrayStoreException java.lang.Integer
3.5
```

### Remember
- Signatures are checked, promises are not.
- Arrays are covariant and checked at run time. Generics are invariant and checked at compile time.
- An optional operation moves the problem to the caller.

### Common wrong answers
- "`List.of` violates its interface because add fails." The documentation marks `add` as optional. The interface is weak, not the class.
- "Unchecked exceptions are never part of the contract." They are, if the documentation says when they occur.

### Follow-ups
- **What do wildcards have to do with this?** `? extends T` allows safe reading and `? super T` safe writing. The caller chooses the variance at the place of use.
- **How would you document thread safety for an interface?** State in the Javadoc of the type whether implementations must be safe for concurrent calls, and test it.

## Which classes in the JDK break SOLID principles, and what can we learn?
id: jdk-violations
level: advanced
type: concept

### Short answer
`Stack` extends `Vector` and `Properties` extends `Hashtable<Object, Object>`. Both inherit methods that break their own rules. The large `Collection` interface contains optional methods that many implementations refuse. The lesson is that a public design mistake stays for decades, because of compatibility.

### Explanation
- **`Stack`** promises last in, first out, but callers can use `add(0, x)` or `remove(0)`. The documentation itself recommends `Deque`. Composition would have prevented this.
- **`Properties`** should hold only strings. The inherited `put(Object, Object)` accepts everything. A value that is not a `String` is invisible for `getProperty`, and `store` fails with a `ClassCastException`.
- **`java.sql.Date`** extends `java.util.Date` but throws an `IllegalArgumentException` from `getHours()`. The supertype never prepared callers for that.
- **`Collection`** combines reading and changing in one interface. A read-only collection must therefore refuse methods at run time. Separate interfaces would have needed many more types, and the designers explain in their FAQ that they decided against this on purpose.

The last point is worth mentioning. Not every violation is an accident. The designers accepted a weaker contract to keep the number of interfaces small. A good engineer can name both sides.

For your own public types, start with a small interface and `final` classes. You can always open something later. Closing it breaks users.

### Example
```java run
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Stack;

public class Main {
    public static void main(String[] args) {
        Stack<String> steps = new Stack<>();
        steps.push("open");
        steps.push("pay");
        steps.add(0, "hack");                    // allowed, because Stack is a Vector
        System.out.println(steps + " " + steps.firstElement());

        Deque<String> better = new ArrayDeque<>();
        better.push("open");
        better.push("pay");
        System.out.println(better.pop() + " " + better.pop());
    }
}
```

```text
[hack, open, pay] hack
pay open
```

### Remember
- Inheriting to reuse code publishes the complete superclass.
- Public design mistakes can hardly be corrected later.
- Weak contracts can be a conscious decision.

### Common wrong answers
- "These classes are deprecated." `Stack` and `Properties` are not. `Stack` is only discouraged.
- "The JDK is bad code." Most of these classes date from Java 1.0. Later parts such as `java.time` are immutable and final.

### Follow-ups
- **What would you use instead of Stack?** `ArrayDeque`. It is not synchronized and has no access by index.
- **How would you design Properties today?** As a class that contains a `Map<String, String>` and offers only methods for strings.

## When does applying SOLID become over-engineering?
id: solid-over-engineering
level: advanced
type: concept

### Short answer
When the abstraction costs more than the change it prepares for. Signs are interfaces with one implementation and no boundary, factories for one product, and layers that only pass data on. I start with simple code and add an abstraction when a second real variant, a boundary or a testing need appears.

### Explanation
Every abstraction has a price. Readers must follow one more step, the IDE jumps to an interface and not to the code, and each change of a signature touches several files. The return comes only if the expected change really happens.

Good reasons for an interface with a **single** implementation:

- It is a boundary to a slow or external system, and tests need a replacement.
- It separates modules that are built or released by different teams.
- The implementation must be hidden from users of a library.

Weak reasons are "we always do it this way" and "maybe we will change the database one day".

Repetition is often cheaper than the wrong abstraction. Two similar pieces of code may be similar only by accident. If you join them, every later difference becomes a new flag. When you find such a method with five boolean parameters, the best repair is often to go back: copy the code into the callers and look for the real structure again.

In a review, ask one question: "Which concrete change does this make easier, and how likely is it?" If nobody can name it, remove the abstraction.

### Example
```java run
import java.util.function.IntBinaryOperator;

public class Main {
    // Too much: three types for one multiplication
    interface PriceCalculator { int calculate(int cents, int quantity); }
    static class PriceCalculatorImpl implements PriceCalculator {
        @Override public int calculate(int cents, int quantity) { return cents * quantity; }
    }
    static class PriceCalculatorFactory {
        static PriceCalculator create() { return new PriceCalculatorImpl(); }
    }

    // Enough for today, and easy to change later
    static int price(int cents, int quantity) { return cents * quantity; }

    public static void main(String[] args) {
        System.out.println(PriceCalculatorFactory.create().calculate(250, 4) + " " + price(250, 4));
        IntBinaryOperator replaceable = Main::price;       // a method can still become a strategy
        System.out.println(replaceable.applyAsInt(100, 3));
    }
}
```

```text
1000 1000
300
```

### Remember
- An abstraction needs a named, likely change or a real boundary.
- Refactoring tools make it cheap to add an interface later.
- The wrong abstraction is harder to remove than repeated code.

### Common wrong answers
- "More interfaces are always more flexible." Unused flexibility is only extra code.
- "Mocking tools need interfaces." Common mocking libraries can also replace normal classes. The design should not depend on this point.

### Follow-ups
- **When is it right to prepare in advance?** For things that are expensive to change later: public interfaces, database schemas and message formats.
- **How do you remove a needless layer safely?** Let the callers use the concrete class, run the tests, and delete the interface in small steps.

## In which package should the interface live according to Dependency Inversion?
id: dip-interface-ownership
level: advanced
type: concept

### Short answer
With the code that uses it, not with the code that implements it. If `OrderRepository` lives in the business package, the database package depends on the business package. If it lives next to the JDBC class, the business code still depends on the database package, and nothing has been inverted.

### Explanation
This detail separates real inversion from an interface that only looks like it. Ownership has two effects.

**Direction of the dependency.** The compiler and the build tool see which module needs which. The business module should compile alone. You can enforce this with separate Maven modules, with Java modules, or with an architecture test that checks package dependencies.

**Language of the interface.** The owner decides on the words. An interface owned by the business says `findOpenOrders(CustomerId id)`. An interface owned by the technical side tends to say `executeQuery(String sql)` or to return framework types. A business method that must catch `SQLException` shows that a detail has leaked.

This is the core of hexagonal architecture, also called ports and adapters. A port is an interface of the business code, and an adapter connects it to a technology.

There is an exception: general interfaces that belong to nobody, such as `java.sql.DataSource` or a logging interface. They are stable, so depending on them does little harm.

The price is mapping. Database rows must be converted to business objects. For simple data entry screens, this may not be worth it.

### Example
```java
// package shop.order : business code, no technical import
interface OrderRepository {
    List<Order> findOpenOrders(String customerId);
}
record Order(String id, int cents) { }

class ReminderService {
    private final OrderRepository orders;
    ReminderService(OrderRepository orders) { this.orders = orders; }
    int openAmount(String customerId) {
        return orders.findOpenOrders(customerId).stream().mapToInt(Order::cents).sum();
    }
}

// package shop.jdbc : depends on shop.order, not the other way around
class JdbcOrderRepository implements OrderRepository {
    @Override public List<Order> findOpenOrders(String customerId) {
        return List.of();                    // here: SQL, and conversion of technical exceptions
    }
}
```

### Remember
- The user of an interface owns it.
- The interface speaks the language of the business.
- Enforce the direction with modules or architecture tests.

### Common wrong answers
- "An interface alone inverts the dependency." Its place and its language decide.
- "All interfaces belong in a common package `interfaces`." Then every module depends on one large package without a clear owner.

### Follow-ups
- **How do you treat SQLException?** Catch it in the adapter and throw an unchecked exception that has a meaning for the business code, with the original as its cause.
- **Who connects the parts?** A start module that knows both sides, for example the module with `main` or the framework configuration.

## What does this program print? A Square passed as a Rectangle
id: output-lsp-square
level: intermediate
type: output

```java
public class Main {
    static class Rectangle {
        protected int width, height;
        void setWidth(int w) { width = w; }
        void setHeight(int h) { height = h; }
        int area() { return width * height; }
    }
    static class Square extends Rectangle {
        @Override void setWidth(int w) { width = w; height = w; }
        @Override void setHeight(int h) { setWidth(h); }
    }

    static int doubledWidth(Rectangle r) {
        r.setWidth(3);
        r.setHeight(4);
        int before = r.area();
        r.setWidth(6);
        return r.area() - before;
    }

    public static void main(String[] args) {
        System.out.println(doubledWidth(new Rectangle()));
        System.out.println(doubledWidth(new Square()));
    }
}
```

### Short answer
It prints `12` and then `20`. For the rectangle, the area grows from 12 to 24. For the square, `setHeight(4)` also changes the width, so the area is 16, and `setWidth(6)` makes it 36.

### Explanation
The method `doubledWidth` was written by someone who knows only `Rectangle`. The expectation "double the width, and the area doubles" is correct for this type. With a `Square`, the start value is not 3 × 4 but 4 × 4, and the second change affects both sides.

No exception is thrown and no warning appears. The result is a wrong number. This is typical for substitution errors: the fault is in the subtype, but the symptom appears in distant code that never changed.

Note also the call of `setWidth(h)` inside `setHeight`. It is a virtual call. A further subclass that overrides `setWidth` would change `setHeight` as well.

### Example
```java run
public class Main {
    static class Rectangle {
        protected int width, height;
        void setWidth(int w) { width = w; }
        void setHeight(int h) { height = h; }
        int area() { return width * height; }
    }
    static class Square extends Rectangle {
        @Override void setWidth(int w) { width = w; height = w; }
        @Override void setHeight(int h) { setWidth(h); }
    }

    static int doubledWidth(Rectangle r) {
        r.setWidth(3);
        r.setHeight(4);
        int before = r.area();
        r.setWidth(6);
        return r.area() - before;
    }

    public static void main(String[] args) {
        System.out.println(doubledWidth(new Rectangle()));
        System.out.println(doubledWidth(new Square()));
    }
}
```

```text
12
20
```

### Remember
- A subtype can produce wrong results without any error message.
- Look for unwritten promises, such as "the other side stays the same".
- Immutable shapes make this mistake impossible.

### Common wrong answers
- "12 and 12, because area() is inherited." The inherited method uses fields that the setters changed differently.
- "The method doubledWidth is wrong." It is correct for the contract of `Rectangle`.

### Follow-ups
- **How would a contract test find this?** It sets the width and checks that the height is unchanged. The test runs for every subtype and fails for `Square`.
- **Would final setters help?** Yes, `Square` could not override them, and the developer would notice that inheritance does not fit.

## What does this program print? A number stored in Properties
id: output-properties
level: intermediate
type: output

```java
import java.util.Properties;

public class Main {
    public static void main(String[] args) {
        Properties config = new Properties();
        config.setProperty("host", "db1");
        config.put("port", 5432);
        System.out.println(config.size());
        System.out.println(config.getProperty("port"));
        System.out.println(config.getProperty("port", "3306"));
        System.out.println(config.get("port"));
        System.out.println(config.stringPropertyNames());
    }
}
```

### Short answer
It prints `2`, `null`, `3306`, `5432` and `[host]`. The inherited `put` accepts an `Integer`, but `getProperty` returns only values of type `String`. The number is stored and yet invisible for the normal methods.

### Explanation
`Properties` extends `Hashtable<Object, Object>`. It inherited `put(Object, Object)` and cannot refuse other types without breaking old code.

`getProperty` checks whether the value is a `String`. If not, it behaves as if the key were missing and returns the default value. In production this is dangerous: the program silently connects to port 3306, although 5432 was configured.

From the view of SOLID, the subtype wants a **stronger** rule than its supertype, "only strings". A caller who sees a `Hashtable` may store anything. The rule cannot be kept, so this should never have been inheritance. A `Properties` class that **contains** a map would offer only the methods for strings.

### Example
```java run
import java.util.Properties;

public class Main {
    public static void main(String[] args) {
        Properties config = new Properties();
        config.setProperty("host", "db1");
        config.put("port", 5432);
        System.out.println(config.size());
        System.out.println(config.getProperty("port"));
        System.out.println(config.getProperty("port", "3306"));
        System.out.println(config.get("port"));
        System.out.println(config.stringPropertyNames());
    }
}
```

```text
2
null
3306
5432
[host]
```

### Remember
- Use `setProperty`, never `put`.
- A subclass cannot take inherited methods away.
- Silent default values hide configuration errors.

### Common wrong answers
- "`put` does not compile with a number." The parameter type is `Object`.
- "`getProperty` converts the number to a string." It does not convert anything.

### Follow-ups
- **What happens in config.store(...) now?** It fails with a `ClassCastException`, because it expects only strings.
- **How do you read a number correctly?** Store it as text, read it with `getProperty`, and convert it with `Integer.parseInt` and a clear error message.

## What does this program print? A helper method that adds to a list
id: output-unsupported-add
level: basic
type: output

```java
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Main {
    static String addFee(List<String> items) {
        try {
            items.add("fee");
            return "added " + items.size();
        } catch (UnsupportedOperationException e) {
            return "refused " + items.size();
        }
    }

    public static void main(String[] args) {
        System.out.println(addFee(new ArrayList<>(List.of("book"))));
        System.out.println(addFee(List.of("book")));
        List<String> fixed = Arrays.asList("book", "pen");
        System.out.println(addFee(fixed) + " " + fixed.set(0, "map") + " " + fixed);
    }
}
```

### Short answer
It prints `added 2`, `refused 1` and `refused 2 book [map, pen]`. All three objects are a `List`, but `List.of` refuses every change. `Arrays.asList` refuses a change of the size, but allows `set`, because it writes to the array behind it.

### Explanation
The method `addFee` depends on more than the type `List` guarantees. The documentation calls `add` an optional operation, so the compiler and the type cannot help.

What does this teach about the Liskov principle? The contract of `List` is weak: "add may be refused". All three classes keep it. The method makes a stronger assumption, and this is the actual error.

Better designs for `addFee`:

- Do not change the argument. Create and return a new list.
- If a change is needed, say so in the documentation, or accept a special type such as your own `Cart`.

The behavior of `null` also differs. `List.of` refuses `null` elements, and `Arrays.asList` accepts them.

### Example
```java run
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Main {
    static String addFee(List<String> items) {
        try {
            items.add("fee");
            return "added " + items.size();
        } catch (UnsupportedOperationException e) {
            return "refused " + items.size();
        }
    }

    public static void main(String[] args) {
        System.out.println(addFee(new ArrayList<>(List.of("book"))));
        System.out.println(addFee(List.of("book")));
        List<String> fixed = Arrays.asList("book", "pen");
        System.out.println(addFee(fixed) + " " + fixed.set(0, "map") + " " + fixed);
    }
}
```

```text
added 2
refused 1
refused 2 book [map, pen]
```

### Remember
- `List` does not promise that it can be changed.
- `Arrays.asList` has a fixed size but changeable elements.
- Do not change collections that you receive as parameters.

### Common wrong answers
- "List.of returns an ArrayList." It returns a special immutable class.
- "Arrays.asList is immutable." `set` works and also changes the original array.

### Follow-ups
- **What does stream().toList() return?** Since Java 16, an unmodifiable list that may contain `null`.
- **Is there a type in the JDK for unmodifiable lists?** No. The type `List` does not tell you. You must know the source or make a copy.

## An OrderService with 3,000 lines is changed by every team. How do you split it?
id: scenario-god-class
level: advanced
type: scenario

`OrderService` contains validation, prices, stock, payment, mail and reports. It has 25 constructor parameters. Four teams change it every week, merge conflicts are common, and test coverage is low. A complete rewrite has been refused. What is your plan?

### Short answer
I split it in small steps while it stays in use. First I find the reasons to change from the version history and secure the behavior with tests. Then I move one responsibility after another into its own class, and the old service passes the calls on. I start with the part that changes most and has the fewest connections.

### Explanation
**1. Look at the facts.** Which methods change together, and for which team? Which fields does each method use? A table of methods and fields often shows the groups directly.

**2. Secure the behavior.** Write characterization tests. They record what the code does today, even if it looks wrong.

**3. Move the easy parts first.** Pure calculations such as prices have no side effects. Move them to `PriceCalculator`. This gives quick success and good tests.

**4. Separate the side effects.** Mail and reports do not have to happen inside the order transaction. They can react to an event such as `OrderPlaced`. Be careful: this changes the behavior when an error occurs. If a mail must never be lost, store the event in the same transaction as the order (outbox pattern).

**5. Keep a thin coordinator.** `OrderService` remains and describes the order of the steps. It contains no details. Callers are not affected.

**6. Assign owners.** Each new package belongs to one team. Without this, the pieces will grow together again.

What to avoid: splitting by technical layers only, such as `OrderValidatorHelper` and `OrderServiceUtils`. Every change would still touch all pieces.

### Example
```java
interface Prices { int total(List<String> skus); }
interface Payments { String charge(String customer, int cents); }
interface Orders { void save(String customer, String paymentId); }
interface Events { void publish(String event); }

/** Describes the steps. The details live in classes with one owner each. */
class PlaceOrder {
    private final Prices prices;
    private final Payments payments;
    private final Orders orders;
    private final Events events;

    PlaceOrder(Prices prices, Payments payments, Orders orders, Events events) {
        this.prices = prices;
        this.payments = payments;
        this.orders = orders;
        this.events = events;
    }
    void place(String customer, List<String> skus) {
        String paymentId = payments.charge(customer, prices.total(skus));
        orders.save(customer, paymentId);
        events.publish("OrderPlaced:" + customer);
    }
}
```

### Remember
- Split by reason to change, not by technical layer.
- Tests first, then small moves, with a release after each one.
- Moving side effects to events changes what happens on errors.

### Common wrong answers
- "Rewrite the class in a new branch." Four teams keep changing the old one, so the branch never catches up.
- "Turn it into six microservices." Unclear boundaries inside one program become unclear boundaries over a network.

### Follow-ups
- **How do you measure progress?** Fewer merge conflicts, fewer teams for each file, and a shorter time from a change request to its release.
- **What if payment succeeds but saving fails?** Save the order as pending first, then charge with an idempotency key, and repair open cases with a regular job.

## A business class cannot be tested because it creates its own mail client and reads the clock. What do you do?
id: scenario-untestable-class
level: intermediate
type: scenario

`ReminderService` sends a mail for invoices that are more than 14 days late. It calls `new SmtpClient("mail.internal")` and `LocalDate.now()` inside the method. Tests send real mails and fail at the end of a month. How do you change the code?

### Short answer
The class depends directly on two details: the mail server and the current time. I pass both in through the constructor. For the mail I define a small interface in the business code. For the time I use `java.time.Clock` from the JDK. Tests then use a list of messages and a fixed clock.

### Explanation
Time is a dependency that many developers overlook. `LocalDate.now()` is a hidden input, and the result of the method changes from day to day. `Clock` was added in Java 8 exactly for this case. `Clock.fixed(...)` always returns the same moment.

If the code cannot be changed at once, go step by step:

1. Add a second constructor that takes both helpers.
2. Let the old constructor call it with the real objects. Existing callers keep working.
3. Write the tests with the new constructor.
4. Later, remove the old constructor and create the real objects at the start of the program.

An even simpler design separates the decision from the action. A pure method `overdue(invoices, today)` returns the invoices to remind. It needs no replacement objects at all. Only a thin class sends the mails.

Static mocking tools could also replace `LocalDate.now()`. This makes the test pass but leaves the design problem in place.

### Example
```java run
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

public class Main {
    record Invoice(String customer, LocalDate due) { }
    interface Mailer { void send(String customer, String text); }

    static final class ReminderService {
        private final Mailer mailer;
        private final Clock clock;
        ReminderService(Mailer mailer, Clock clock) { this.mailer = mailer; this.clock = clock; }

        void remind(List<Invoice> invoices) {
            LocalDate limit = LocalDate.now(clock).minusDays(14);
            for (Invoice i : invoices) {
                if (i.due().isBefore(limit)) mailer.send(i.customer(), "Invoice due since " + i.due());
            }
        }
    }

    public static void main(String[] args) {
        Clock fixed = Clock.fixed(Instant.parse("2026-03-31T10:00:00Z"), ZoneOffset.UTC);
        List<String> sent = new ArrayList<>();
        new ReminderService((c, t) -> sent.add(c + ": " + t), fixed).remind(List.of(
                new Invoice("Mia", LocalDate.of(2026, 3, 16)),
                new Invoice("Tom", LocalDate.of(2026, 3, 17))));
        System.out.println(sent);
    }
}
```

```text
[Mia: Invoice due since 2026-03-16]
```

### Remember
- `new` for technical objects and `now()` are hidden dependencies.
- `Clock` makes time testable.
- Separate the decision from the side effect.

### Common wrong answers
- "Use a test mail server and wait for the right date." The tests stay slow and depend on the calendar.
- "Make the mail client a static field that tests overwrite." Tests then influence each other, especially when they run in parallel.

### Follow-ups
- **Which other hidden inputs exist?** Random numbers, environment variables, system properties, the default time zone and the default locale.
- **Should every class receive a Clock?** Only classes that make decisions based on time. Others can receive the date as a parameter.

## Twelve teams use one interface with 20 methods. How do you split it without breaking them?
id: scenario-split-interface
level: advanced
type: scenario

A shared library contains `CustomerApi` with 20 methods for reading, changing, exporting and deleting customers. Every new method breaks the test replacements of all teams. Six implementations exist, and some throw exceptions for half of the methods. How do you get to smaller interfaces?

### Short answer
I extract small role interfaces and let `CustomerApi` extend all of them. Existing callers and implementers still compile. Then callers change to the small role that they need, one team after the other. When nobody uses the large interface any more, it is deprecated and removed in a new major version.

### Explanation
**Find the roles from usage.** Search which methods each team calls. Usually three to five groups appear, for example "look up", "change" and "data protection".

**Extract upward.** Moving a method from `CustomerApi` to a parent interface keeps source and binary compatibility, because the large interface still has the method by inheritance. Already compiled callers continue to work.

**Move callers first, implementers second.** A caller that needs only `CustomerLookup` changes its parameter type. Its test replacement shrinks from 20 methods to 2 and can be a lambda if one method remains.

**Clean the implementers.** A class that threw exceptions for changes now implements only `CustomerLookup`. The missing ability is visible in the type.

**Protect the result.** New methods go into a role, not into the old interface. Mark the old one with `@Deprecated(since = "5.0", forRemoval = true)`.

Default methods can help for a short time to add a method without breaking implementers. They do not solve the problem of too many methods.

### Example
```java
interface CustomerLookup { Optional<String> findName(long id); }
interface CustomerEditor { void rename(long id, String name); }
interface CustomerPrivacy { void erase(long id); }

/** Remains during the migration, so that nobody breaks. */
@Deprecated(since = "5.0", forRemoval = true)
interface CustomerApi extends CustomerLookup, CustomerEditor, CustomerPrivacy { }

class Greeting {
    private final CustomerLookup customers;                 // needs one method, not twenty
    Greeting(CustomerLookup customers) { this.customers = customers; }
    String text(long id) { return "Hello " + customers.findName(id).orElse("guest"); }
}

class GreetingTest {
    String greetingForKnownCustomer() { return new Greeting(id -> Optional.of("Mia")).text(1); }
}
```

### Remember
- Extract parent interfaces, and let the old interface extend them.
- Moving a method to a parent interface does not break existing code.
- Let real usage define the roles.

### Common wrong answers
- "Create version 2 and let all teams change at once." Twelve teams never have time in the same week.
- "Add default methods that throw exceptions." The compiler can then no longer show what is missing.

### Follow-ups
- **How do you find out who uses which method?** Search the source code of all teams, or use a static analysis tool on the compiled classes.
- **Does this also apply to REST interfaces?** The idea does. Give each client group a small, stable set of endpoints or fields, and remove old ones only after usage has stopped.

## Refactor a discount method so that new rules need no change
id: coding-discount-rules
level: intermediate
type: coding

The shop has this rule for the discount on an order:

- Members get 5%.
- Orders of 100 euros or more get 10 euros.
- The coupon `SPRING` gives 15%.

Only the best discount counts, and it can never be larger than the order. Today, everything is in one long `if` chain. Rewrite it so that a new rule can be added without changing the calculation. The result must also contain the name of the rule that was used.

Example: a member with an order of 200 euros and no coupon gets 10 euros. With `SPRING` it is 30 euros.

### Short answer
Each rule becomes an object with a name and a function from order to amount. The calculation goes through the list of rules, takes the largest amount and limits it to the order value. A new rule is a new entry in the list.

### Explanation
I use a record with a function, because each rule is one expression. A class for each rule would be right if the rules needed their own data or helpers.

Decisions worth saying aloud:

- **Money in cents as `long`.** `double` cannot represent 0.10 exactly.
- **Order of the rules.** With equal amounts, the first rule wins, because the comparison uses `>`. This makes the result predictable.
- **Where is the limit?** The limit to the order value is a rule of the calculation, so no single discount can forget it.

For n rules, the calculation needs O(n) time and constant memory.

What this design cannot do: rules that depend on each other, such as "SPRING cannot be used by members". For that, the calculation itself must change. No design is open for every requirement.

### Solution
```java run
import java.util.List;
import java.util.function.ToLongFunction;

public class Main {
    record Order(long cents, boolean member, String coupon) { }
    record Rule(String name, ToLongFunction<Order> amount) { }
    record Discount(String name, long cents) { }

    static final List<Rule> RULES = List.of(
            new Rule("member", o -> o.member() ? o.cents() * 5 / 100 : 0),
            new Rule("large order", o -> o.cents() >= 100_00 ? 10_00 : 0),
            new Rule("SPRING", o -> "SPRING".equals(o.coupon()) ? o.cents() * 15 / 100 : 0));

    static Discount best(Order order, List<Rule> rules) {
        Discount best = new Discount("none", 0);
        for (Rule rule : rules) {
            long amount = Math.min(rule.amount().applyAsLong(order), order.cents());
            if (amount > best.cents()) best = new Discount(rule.name(), amount);
        }
        return best;
    }

    public static void main(String[] args) {
        System.out.println(best(new Order(200_00, true, null), RULES));
        System.out.println(best(new Order(200_00, true, "SPRING"), RULES));
        System.out.println(best(new Order(20_00, false, null), RULES));
        List<Rule> gift = List.of(new Rule("gift card", o -> 50_00));      // new rule, same calculation
        System.out.println(best(new Order(20_00, false, null), gift));
    }
}
```

```text
Discount[name=member, cents=1000]
Discount[name=SPRING, cents=3000]
Discount[name=none, cents=0]
Discount[name=gift card, cents=2000]
```

### Remember
- Separate the rules from the way they are combined.
- Pass the list in, so that tests can use their own rules.
- Say which changes your design does not cover.

### Common wrong answers
- "Create an abstract class Discount and five subclasses." It works, but it is a lot of code for single expressions.
- "Read the rules from the database from the beginning." A small language for rules is a big step. Take it only if non-developers must change rules.

### Follow-ups
- **How do you allow several discounts at once?** Replace `best` with a different strategy that adds the amounts, and keep the rules unchanged.
- **How do you test a rule?** Call its function with one order. No other object is needed.

## Refactor a report class that reads, calculates and prints
id: coding-report-refactoring
level: intermediate
type: coding

A class `SalesReport` reads lines such as `books;1200` from a file, adds the cents for each category, builds a text and prints it. Split it so that the calculation can be tested without a file, and so that a second output format needs no change in the existing classes.

Example input: `books;1200`, `toys;500`, `books;300`. Text output: `books=1500` and `toys=500`. CSV output: `category,cents`, then one line for each category. A line with a wrong format must give an error with its line number.

### Short answer
I separate three reasons to change: the source, the calculation and the format. The source is a small interface that returns lines. The calculation is a pure function from lines to totals. The format is a function from totals to text. A short coordinator connects the three.

### Explanation
The calculation gets a `List<String>` and returns a `Map`. It has no side effects, so a test needs no file.

`TreeMap` gives a sorted, stable output. With a `HashMap`, the order of the lines would not be guaranteed, and tests that compare text would be unreliable.

An error message with the line number costs one line of code and saves hours in production.

For the format I use `Function<Map<String, Long>, String>`. A named interface `ReportFormat` would be better if the formats need more than one method, or if the type appears in many signatures.

Time is O(n log k) for n lines and k categories, because of the sorted map. Memory is O(n) for the list of lines. For very large files, use a `Stream<String>` from `Files.lines` and close it after use.

### Solution
```java run
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Main {
    interface SalesSource { List<String> lines(); }

    static Map<String, Long> totals(List<String> lines) {
        Map<String, Long> totals = new TreeMap<>();
        for (int i = 0; i < lines.size(); i++) {
            String[] parts = lines.get(i).split(";", -1);
            if (parts.length != 2 || !parts[1].matches("\\d{1,15}")) {
                throw new IllegalArgumentException("line " + (i + 1) + " is wrong: " + lines.get(i));
            }
            totals.merge(parts[0], Long.parseLong(parts[1]), Long::sum);
        }
        return totals;
    }

    static String text(Map<String, Long> totals) {
        return totals.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue())
                .collect(Collectors.joining("\n"));
    }
    static String csv(Map<String, Long> totals) {
        return "category,cents\n" + totals.entrySet().stream().map(e -> e.getKey() + "," + e.getValue())
                .collect(Collectors.joining("\n"));
    }

    static String report(SalesSource source, Function<Map<String, Long>, String> format) {
        return format.apply(totals(source.lines()));
    }

    public static void main(String[] args) {
        SalesSource memory = () -> List.of("books;1200", "toys;500", "books;300");
        System.out.println(report(memory, Main::text));
        System.out.println(report(memory, Main::csv));
        try {
            report(() -> List.of("books;1200", "toys"), Main::text);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```

```text
books=1500
toys=500
category,cents
books,1500
toys,500
line 2 is wrong: toys
```

### Remember
- Input and output at the edges, pure calculation in the middle.
- Functions are enough for simple extension points.
- Use a sorted or insertion-ordered map for stable output.

### Common wrong answers
- "Make the methods protected and override them in tests." The test then depends on the internal structure of the class.
- "Create an interface for the calculation too." There is only one way to add numbers. A static method is easier.

### Follow-ups
- **How do you connect a real file?** With an adapter: `() -> Files.readAllLines(path)`, wrapped so that the `IOException` becomes an `UncheckedIOException`.
- **What if a category name contains a semicolon?** Then `split` is not enough, and you need a real CSV parser that understands quotes.
