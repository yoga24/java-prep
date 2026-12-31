## What is a design pattern, and which three groups exist?
id: what-is-a-pattern
level: basic
type: concept

### Short answer
A design pattern is a named, proven idea for a design problem that appears often. Creational patterns deal with creating objects, structural patterns with combining them, and behavioral patterns with how they work together. The name also helps a team: one word describes a whole design and its known side effects.

### Explanation
A pattern is not a class you can import. It describes a problem, a solution and the consequences. Two teams can implement the same pattern in very different code.

Give one example for each group and connect it to a problem you solved:

- **Creational:** a builder for a request with many optional fields.
- **Structural:** an adapter that hides the classes of a payment provider.
- **Behavioral:** a strategy for shipping costs that differ by country.

Patterns also depend on the language. Lambdas made several of them almost invisible, because a strategy with one method is now just a function. Sealed types with pattern matching replace many visitors. The problem still exists, but the language solves more of it.

### Example
```java
interface ShippingCost { long cents(int grams); }

ShippingCost domestic = grams -> grams <= 1000 ? 490 : 790;
ShippingCost express = grams -> 1290;
long price = domestic.cents(800);   // 490
```

### Remember
- Problem, solution, consequences: name all three.
- Creational, structural, behavioral.
- The common language is as useful as the code.

### Common wrong answers
- "Patterns are best practices that every program should use." Each one adds indirection, so it needs a reason.
- "MVC and microservices are classic design patterns." They describe the structure of an application or a system, which is a larger scale.

### Follow-ups
- **What is the difference between a pattern and an algorithm?** An algorithm gives exact steps to a result. A pattern describes roles and relations between classes.
- **What is an anti-pattern?** A common solution that looks helpful but usually creates more problems, such as one class that does everything.

## How do you write a thread-safe Singleton in Java?
id: singleton-ways
level: basic
type: concept

### Short answer
The simplest safe way is an enum with one constant. If I need lazy creation in a normal class, I use a private static holder class. Both rely on class initialization, which the JVM runs only once, even with many threads. In an application with dependency injection, I let the container create one object instead.

### Explanation
There are four usual forms:

1. **Static final field.** Safe and short. The object is created when the class is initialized.
2. **Holder class.** The nested class is initialized at the first call of `getInstance()`, so creation is lazy without any lock in your code.
3. **Enum.** Also protects against reflection and serialization. It cannot extend another class.
4. **Double-checked locking.** Correct only if the field is `volatile`. Without it, another thread may see the reference before the fields of the object are visible. It is useful for lazy **instance** fields, but too complicated for a singleton.

A `synchronized` method `getInstance()` is also correct. It takes the lock at every call, although only the first one needs it.

"One instance" means one for each class loader, not one for the whole machine. A service with five pods has five singletons.

### Example
```java run
public class Main {
    static final class RateTable {
        private RateTable() { System.out.println("created"); }
        private static final class Holder { static final RateTable INSTANCE = new RateTable(); }
        static RateTable getInstance() { return Holder.INSTANCE; }
        static void info() { System.out.println("info only"); }
    }
    enum IdGenerator {
        INSTANCE;
        private long last;
        synchronized long next() { return ++last; }
    }
    public static void main(String[] args) {
        RateTable.info();
        System.out.println(RateTable.getInstance() == RateTable.getInstance());
        IdGenerator.INSTANCE.next();
        System.out.println(IdGenerator.INSTANCE.next());
    }
}
```
```text
info only
created
true
2
```

### Remember
- Class initialization is lazy and thread-safe by definition of the language.
- The holder class is created at the first `getInstance()`, not when the outer class is used.
- Safe creation does not make the methods safe. The enum above still needs `synchronized`.

### Common wrong answers
- "An enum singleton is automatically thread-safe." Only its creation is. Its mutable fields are not protected.
- "A private constructor alone guarantees one instance." Reflection, serialization and careless static methods can still create more.

### Follow-ups
- **Why does double-checked locking need volatile?** Writing a volatile field makes everything written before it visible to a thread that reads the field. Without it, a half-built object can be seen.
- **Is a Spring singleton the same?** No. Spring keeps one object for each bean definition in each container. You can still create others with `new`.

## When is a Builder better than constructors or setters?
id: builder-when
level: basic
type: concept

### Short answer
A builder helps when an object has many values and several are optional. Each value gets a name at the call, `build()` can check all rules, and the result can be immutable. For two or three required values, a constructor or a record is clearer.

### Explanation
Without a builder, there are two weak alternatives:

- **Many constructors.** A call like `new Order("A1", 2, true, false, null)` is hard to read, and swapped arguments of the same type compile without a warning.
- **Setters.** The object exists in an incomplete state, and it can never be immutable.

A builder separates the time of collecting from the time of existing. `build()` is the one place for rules that involve several fields, for example "express delivery needs a phone number".

The builder has a cost: more code, and a forgotten required value is found only at run time. Put required values into the method that creates the builder. The compiler then checks them.

Java has no named or default parameters, which is why builders are so common here. The JDK uses them too, for example in `HttpRequest.newBuilder()`.

### Example
```java run
public class Main {
    record Delivery(String address, boolean express, String phone) {
        Delivery {
            if (express && phone == null) throw new IllegalArgumentException("express needs a phone");
        }
        static Builder to(String address) { return new Builder(address); }
        static final class Builder {
            private final String address;
            private boolean express;
            private String phone;
            private Builder(String address) { this.address = address; }
            Builder express() { express = true; return this; }
            Builder phone(String value) { phone = value; return this; }
            Delivery build() { return new Delivery(address, express, phone); }
        }
    }
    public static void main(String[] args) {
        System.out.println(Delivery.to("Main St 1").build());
        try {
            Delivery.to("Main St 1").express().build();
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
Delivery[address=Main St 1, express=false, phone=null]
express needs a phone
```

### Remember
- Required values go into the start method, optional ones into builder methods.
- Check the rules in the object's constructor, so that nobody can bypass them.
- A builder is mutable. Do not share it between threads.

### Common wrong answers
- "A builder makes the object thread-safe." Immutability does. The builder only makes it easier to reach.
- "Every class with more than two fields needs one." A record with named components is often readable enough.

### Follow-ups
- **What does Lombok's `@Builder` give you?** The same code, generated at compile time. A missing required value is still found only when the program runs.
- **How do you change one field of an immutable object?** Add a method such as `withPhone(...)` that returns a new object, or a `toBuilder()` method.

## What is the difference between Factory Method and Abstract Factory?
id: factory-method-vs-abstract-factory
level: intermediate
type: concept

### Short answer
A Factory Method is one method that a subclass overrides to decide which product is created. An Abstract Factory is an object with several creation methods that produce a family of matching products. The first uses inheritance for one product, the second uses composition for a set.

### Explanation
Many people call any method that returns a new object "a factory". It is useful to separate three things:

- **Static factory method**, such as `List.of` or `Optional.of`. It is a named alternative to a constructor. It is not one of the classic patterns, because nothing is overridden.
- **Factory Method.** A class contains an algorithm that needs an object, but leaves its creation to subclasses. `Collection.iterator()` shows the idea: each collection class decides which iterator it creates, and the for-each loop works with all of them.
- **Abstract Factory.** The caller receives a factory object and asks it for several products. All products fit together, because one factory made them.

The word "family" is the key. For a payment provider you need a client, a signature checker and an error translator. Mixing the client of one provider with the signature checker of another is a serious bug. One factory for each provider makes that mix impossible.

The weak point of Abstract Factory is a new **kind** of product. It changes the interface and every factory.

### Example
```java run
public class Main {
    interface Client { String send(String body); }
    interface Signer { String sign(String body); }
    interface ProviderFactory { Client client(); Signer signer(); }   // Abstract Factory

    static final class NorthPay implements ProviderFactory {
        public Client client() { return body -> "north <- " + body; }
        public Signer signer() { return body -> body + "#N"; }
    }
    static final class SouthPay implements ProviderFactory {
        public Client client() { return body -> "south <- " + body; }
        public Signer signer() { return body -> body + "#S"; }
    }
    static String pay(ProviderFactory f, String body) {
        return f.client().send(f.signer().sign(body));
    }

    static abstract class Exporter {
        abstract StringBuilder newTarget();                            // Factory Method
        final String export(String row) { return newTarget().append(row).toString(); }
    }
    public static void main(String[] args) {
        System.out.println(pay(new NorthPay(), "10 EUR"));
        System.out.println(pay(new SouthPay(), "10 EUR"));
        Exporter csv = new Exporter() { StringBuilder newTarget() { return new StringBuilder("id,"); } };
        System.out.println(csv.export("7"));
    }
}
```
```text
north <- 10 EUR#N
south <- 10 EUR#S
id,7
```

### Remember
- Factory Method: one product, chosen by overriding.
- Abstract Factory: a family of products that must match.
- `List.of` is a static factory method, not the Factory Method pattern.

### Common wrong answers
- "Abstract Factory is an abstract class with a factory method." The name means an abstract interface for creating a family.
- "Factories are needed so that new is never used." `new` is fine for values and simple objects. A factory helps when the choice of the class can change.

### Follow-ups
- **Can a lambda replace a factory?** Yes, for one product: `Supplier<Client>`, or `Function<Config, Client>` if it needs input.
- **How does Spring relate to this?** The container is a large factory. A `@Configuration` class with several matching beans for one profile acts like an abstract factory.

## Decorator, Proxy, Adapter and Facade: how do you tell them apart?
id: decorator-proxy-adapter-facade
level: intermediate
type: concept

### Short answer
All four put an object in front of another one, but for different reasons. An Adapter changes the interface. A Decorator keeps the interface and adds behavior. A Proxy keeps the interface and controls access. A Facade offers a new, simpler interface for several classes.

### Explanation
Ask two questions. **Is the interface the same?** If not, it is an Adapter (one existing interface must fit another) or a Facade (a simpler way into a whole subsystem). **If it is the same, what is the purpose?** Adding a feature points to Decorator, deciding whether, when or where the call happens points to Proxy.

Decorator and Proxy can have the same code. Two hints help:

- A decorator is usually **chosen by the caller**, and several can be stacked: buffering around compression around a file.
- A proxy usually **hides** itself. The caller believes that it has the real object. A lazy proxy may even create the real object itself, later.

Examples in the JDK: `InputStreamReader` adapts bytes to characters. `BufferedInputStream` and `GZIPOutputStream` decorate streams. Stubs in RMI are remote proxies. A Hibernate reference that loads itself at first use is a lazy proxy.

Do not fight over borderline cases such as `Collections.unmodifiableList`. Some call it a decorator, others a protection proxy. State the purpose, and your answer is good.

### Example
```java run
import java.util.function.Supplier;

public class Main {
    interface Report { String text(); }

    static Report upperCase(Report r) { return () -> r.text().toUpperCase(); }   // Decorator

    static final class LazyReport implements Report {                             // Proxy
        private final Supplier<Report> loader;
        private Report real;
        LazyReport(Supplier<Report> loader) { this.loader = loader; }
        public String text() {
            if (real == null) real = loader.get();
            return real.text();
        }
    }
    static final class LegacyPrinter { StringBuffer render() { return new StringBuffer("old report"); } }
    static Report adapt(LegacyPrinter p) { return () -> p.render().toString(); }  // Adapter

    public static void main(String[] args) {
        Report lazy = new LazyReport(() -> { System.out.println("loading"); return () -> "sales 2026"; });
        System.out.println("nothing loaded yet");
        System.out.println(upperCase(lazy).text());
        System.out.println(adapt(new LegacyPrinter()).text());
    }
}
```
```text
nothing loaded yet
loading
SALES 2026
old report
```

### Remember
- Adapter changes, Decorator adds, Proxy controls, Facade simplifies.
- Purpose decides, not the class diagram.
- Decorators can be stacked. Their order matters.

### Common wrong answers
- "A decorator is the same as inheritance." Inheritance fixes the behavior when the code is compiled, for a whole class. A decorator is added to one object at run time.
- "A facade must hide the subsystem completely." It offers an easy way. Direct access can stay possible for special cases.

### Follow-ups
- **What is a risk of decorators with equals?** The wrapper is not equal to the object inside, so sets and identity checks can surprise you.
- **When is a facade harmful?** When it collects business logic and becomes the class that everything depends on.

## Strategy or Template Method: which one do you choose?
id: strategy-vs-template
level: intermediate
type: concept

### Short answer
Both vary a part of an algorithm. Template Method uses inheritance: the base class fixes the steps, and subclasses override some of them. Strategy uses composition: the changing part is an object that you pass in. I prefer Strategy, because it can change at run time, is easy to test and often needs only a lambda.

### Explanation
Template Method is fine when the order of the steps is a strong rule and the variants are few. The base class can be `final` in its main method, so nobody breaks the order. `AbstractList` in the JDK is a good example: implement `get` and `size`, and the rest works.

Its problems come from inheritance:

- A class has only one superclass, so two varying steps create many combinations of subclasses.
- Subclasses depend on details of the base class. A change there can break all of them.
- A test of one step needs the whole class.

With Strategy, two varying steps are two parameters. Spring's `JdbcTemplate` has "template" in its name, but it takes callbacks for the varying parts. It fixes the steps like Template Method and passes the variations like Strategy.

### Example
```java run
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

public class Main {
    record Order(String id, long cents) {}

    static abstract class OrderExport {                       // Template Method
        final String run(List<Order> orders) {
            var out = new StringBuilder();
            for (Order o : orders) if (include(o)) out.append(line(o)).append(' ');
            return out.toString().strip();
        }
        boolean include(Order o) { return true; }             // hook with a default
        abstract String line(Order o);
    }
    static String export(List<Order> orders, Predicate<Order> include, Function<Order, String> line) {
        var out = new StringBuilder();                        // Strategy, two of them
        for (Order o : orders) if (include.test(o)) out.append(line.apply(o)).append(' ');
        return out.toString().strip();
    }
    public static void main(String[] args) {
        var orders = List.of(new Order("A", 500), new Order("B", 9000));
        System.out.println(new OrderExport() { String line(Order o) { return o.id(); } }.run(orders));
        System.out.println(export(orders, o -> o.cents() > 1000, o -> o.id() + "=" + o.cents()));
    }
}
```
```text
A B
B=9000
```

### Remember
- Template Method: "is a", fixed at compile time.
- Strategy: "has a", exchangeable at run time.
- Two varying steps are a strong reason for Strategy.

### Common wrong answers
- "Lambdas make the Strategy pattern obsolete." A lambda is a short way to write a strategy. The design decision is the same.
- "Template Method is an anti-pattern." It is a good fit for small base classes that are made for extension, as in `java.util`.

### Follow-ups
- **When do you write a strategy as a class and not as a lambda?** When it has dependencies, more than one method, or logic that deserves its own test and name.
- **How do you select a strategy by a key?** Collect the strategies in a map from key to object, and fail clearly for an unknown key.

## State pattern: how does it differ from Strategy, and when is an enum enough?
id: state-vs-strategy
level: intermediate
type: concept

### Short answer
Both put changing behavior into separate objects. With Strategy, the caller selects the behavior, and the strategies do not know each other. With State, the object changes its behavior itself when it moves to another state, and the states define which moves are allowed. If only the allowed moves differ, an enum with a table is enough.

### Explanation
Take an order: it is new, then paid, then shipped. Without a design, every method starts with conditions such as `if (paid && !shipped && !cancelled)`. Three boolean fields allow eight combinations, and most of them make no sense. One field with the state makes the wrong combinations impossible.

There are three levels of effort:

1. **Enum with allowed moves.** Good when the states differ only in what may come next. The example shows it.
2. **Enum constants with their own method bodies.** Good when each state also has a little behavior.
3. **One class for each state**, the classic pattern. Good when states have their own data or much behavior. In modern Java, a sealed interface with records fits: `Shipped(String trackingNumber)` has a tracking number, `New` does not.

In a real system the state is stored in a database, and two requests can change it at the same time. Check the old state in the update itself, for example `UPDATE orders SET status = 'PAID' WHERE id = ? AND status = 'NEW'`, or use a version column. The check in memory is not enough.

### Example
```java run
import java.util.Set;

public class Main {
    enum Status {
        NEW, PAID, SHIPPED, CANCELLED;

        Set<Status> next() {
            return switch (this) {
                case NEW -> Set.of(PAID, CANCELLED);
                case PAID -> Set.of(SHIPPED, CANCELLED);
                case SHIPPED, CANCELLED -> Set.of();
            };
        }
    }
    static final class Order {
        private Status status = Status.NEW;
        void moveTo(Status target) {
            if (!status.next().contains(target))
                throw new IllegalStateException(status + " -> " + target + " is not allowed");
            status = target;
        }
    }
    public static void main(String[] args) {
        Order order = new Order();
        order.moveTo(Status.PAID);
        order.moveTo(Status.SHIPPED);
        System.out.println(order.status);
        try {
            order.moveTo(Status.CANCELLED);
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
SHIPPED
SHIPPED -> CANCELLED is not allowed
```

### Remember
- Strategy: selected from outside. State: changes from inside.
- One state field instead of several boolean fields.
- Protect the change in the database too.

### Common wrong answers
- "State and Strategy have different class diagrams." The diagrams are almost equal. The intention differs.
- "A state machine always needs a library." For a few states, a `switch` in an enum is clear and has no dependency.

### Follow-ups
- **Why is there no `default` in the switch?** If someone adds a new status, the compiler then demands a decision for it.
- **Where do you put actions such as sending an email?** After the state change has been saved, not inside the state object. Otherwise the email can be sent although the transaction is rolled back.

## What are the risks of the Observer pattern in Java?
id: observer-risks
level: intermediate
type: concept

### Short answer
The publisher does not know its listeners, which gives loose coupling. The risks are memory leaks from listeners that are never removed, a slow or failing listener that harms the publisher, and unclear order. For events that must not be lost, listeners in memory are not enough.

### Explanation
Four points show experience:

1. **Lifetime.** The publisher holds references to all listeners. If it lives longer than they do, they cannot be collected.
2. **Threads.** A simple loop runs listeners in the thread of the publisher. A slow listener makes the publisher slow. Spring's application events also work like this by default.
3. **Errors.** Without a `try` for each listener, one exception stops the rest and reaches the publisher.
4. **Changes during the loop.** If a listener removes itself while the loop runs, an `ArrayList` throws `ConcurrentModificationException`. `CopyOnWriteArrayList` avoids this and fits well, because reading is much more frequent than changing.

`java.util.Observer` and `Observable` are deprecated since Java 9. They have no useful event type and `Observable` is a class, so it takes the only superclass. Use your own functional interface, `Consumer<Event>`, or `java.util.concurrent.Flow` when the receiver must limit the speed.

Observer is not the same as a message broker. With a broker, publisher and receiver do not share a process, and messages can survive a restart.

### Example
```java run
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class Main {
    static final class OrderEvents {
        private final List<Consumer<String>> listeners = new CopyOnWriteArrayList<>();
        Runnable subscribe(Consumer<String> listener) {
            listeners.add(listener);
            return () -> listeners.remove(listener);          // the way out
        }
        void paid(String orderId) {
            for (Consumer<String> l : listeners) {
                try { l.accept(orderId); }
                catch (RuntimeException e) { System.out.println("listener failed: " + e.getMessage()); }
            }
        }
    }
    public static void main(String[] args) {
        var events = new OrderEvents();
        events.subscribe(id -> { throw new IllegalStateException("mail server down"); });
        Runnable cancel = events.subscribe(id -> System.out.println("ship " + id));
        events.paid("A1");
        cancel.run();
        events.paid("A2");
    }
}
```
```text
listener failed: mail server down
ship A1
listener failed: mail server down
```

### Remember
- Return a way to unsubscribe from `subscribe`.
- Isolate each listener with its own error handling.
- In memory means lost at a crash.

### Common wrong answers
- "Observer is asynchronous." In its basic form, everything runs in the caller's thread, one listener after the other.
- "Weak references solve the leak." They can also remove a listener that is still needed, because nobody else holds the lambda.

### Follow-ups
- **How do you make sure that an event is not lost after a database commit?** Write the event into an outbox table in the same transaction, and send it from there.
- **Why is the order of listeners a problem?** Code starts to depend on it by accident. If order matters, call the steps directly.

## Which design patterns do you know from the JDK and from Spring?
id: patterns-in-jdk-and-spring
level: intermediate
type: concept

### Short answer
In the JDK, `Comparator` is a Strategy, the `java.io` streams are Decorators, `InputStreamReader` is an Adapter and `HttpRequest.newBuilder()` is a Builder. In Spring, transactions and caching use Proxies, the container is a Factory, `JdbcTemplate` works with callbacks around fixed steps, and application events are an Observer.

### Explanation
A list of names is a weak answer. Say what the pattern makes possible.

| Pattern | JDK | Spring | What it gives you |
|---|---|---|---|
| Strategy | `Comparator`, `RejectedExecutionHandler` | `PasswordEncoder` | Exchange an algorithm |
| Decorator | `BufferedInputStream` | `BeanPostProcessor` can wrap beans | Add behavior in layers |
| Adapter | `InputStreamReader`, `Arrays.asList` | `HandlerAdapter` | Use different types in the same way |
| Proxy | `java.lang.reflect.Proxy` | `@Transactional`, `@Cacheable` | Behavior around calls |
| Observer | `Flow`, `PropertyChangeListener` | `ApplicationEventPublisher` | Loose coupling |
| Chain | Parent handlers of `java.util.logging` | Security filter chain | Independent steps |
| Command | `Runnable`, `Callable` | Jobs for a `TaskScheduler` | Separate creating work from running it |
| Visitor | `FileVisitor` | `BeanDefinitionVisitor` | Operations over a structure |

A good example to explain in detail is `ThreadPoolExecutor`. It receives commands (`Runnable`), a factory (`ThreadFactory`) and a strategy (`RejectedExecutionHandler`). Three patterns in one constructor, and each solves a clear problem.

### Example
```java run
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        var bytes = new ByteArrayInputStream("first\nsecond".getBytes(StandardCharsets.UTF_8));
        var adapter = new InputStreamReader(bytes, StandardCharsets.UTF_8);   // Adapter
        try (var decorated = new BufferedReader(adapter)) {                    // Decorator
            System.out.println(decorated.readLine());
        }
        Comparator<String> byLength = Comparator.comparingInt(String::length); // Strategy
        System.out.println(List.of("order", "tax", "item").stream().sorted(byLength).toList());
    }
}
```
```text
first
[tax, item, order]
```

### Remember
- Say the class, the pattern and the benefit.
- `ThreadPoolExecutor` contains Command, Factory and Strategy.
- Spring's annotations around methods are proxies.

### Common wrong answers
- "`StringBuilder` shows the Builder pattern with an immutable result and checks." It is the simplest form only: it collects parts and gives a `String`. `HttpRequest.newBuilder()` is the better example.
- "Spring singletons are the Singleton pattern." The class does not control its own creation. The container does, which is exactly why such beans stay testable.

### Follow-ups
- **Which pattern is `Integer.valueOf`?** Flyweight: it returns shared objects for the values from -128 to 127.
- **Which pattern does Spring MVC use for requests?** Front Controller: `DispatcherServlet` receives every request and passes it to the right handler.

## Why does a Spring proxy ignore a method called through this?
id: proxy-self-call
level: advanced
type: tricky

### Short answer
The proxy is a separate object in front of the service. A call from outside goes through the proxy, which starts the transaction or reads the cache. A call through `this` goes directly to the service object, so the annotation on that method has no effect. The usual fix is to move the method into another bean.

### Explanation
With annotations such as `@Transactional`, `@Cacheable` and `@Async`, Spring puts a proxy in the container instead of your object. Inside your method, `this` is your object, not the proxy.

The bug is silent. The code runs, the tests with one happy path pass, and only a rollback that does not happen shows the problem. Typical cases are `REQUIRES_NEW` for an audit log inside the same class, or a cached method called from a loop in the same class.

Solutions, from good to weak:

1. **Move the method to its own bean.** Often it was a second responsibility anyway.
2. **Use `TransactionTemplate`.** The boundary is then visible in the code.
3. **Inject the bean into itself.** It works, but surprises readers.
4. **Weave with AspectJ.** It changes the bytecode of the class, so there is no proxy. This makes the build more complex.

The same reason explains why a class-based proxy cannot intercept `private` and `final` methods: a generated subclass cannot override them.

### Example
```java run
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;

public class Main {
    interface OrderService { void importAll(); void saveOne(String id); }

    static final class RealService implements OrderService {
        public void importAll() { saveOne("A1"); }
        public void saveOne(String id) { System.out.println("save " + id); }
    }
    static OrderService transactional(OrderService target) {
        InvocationHandler handler = (proxy, method, args) -> {
            System.out.println("begin " + method.getName());
            Object result = method.invoke(target, args);
            System.out.println("commit " + method.getName());
            return result;
        };
        return (OrderService) Proxy.newProxyInstance(Main.class.getClassLoader(),
                new Class<?>[] {OrderService.class}, handler);
    }
    public static void main(String[] args) {
        OrderService service = transactional(new RealService());
        service.saveOne("B2");
        service.importAll();
    }
}
```
```text
begin saveOne
save B2
commit saveOne
begin importAll
save A1
commit importAll
```

Inside `importAll`, no second `begin saveOne` appears. The inner call never reached the proxy.

### Remember
- Only calls that enter from outside pass the proxy.
- The failure is silent, so test the rollback.
- Another bean is the cleanest solution.

### Common wrong answers
- "The inner method joins the outer transaction, so nothing is ever wrong." That is true for the default propagation. It is wrong for `REQUIRES_NEW`, or when the outer method has no annotation.
- "Making the method public repairs it." Visibility is a different condition. The call still does not pass the proxy.

### Follow-ups
- **How does the JDK proxy differ from a generated subclass?** The JDK proxy needs an interface. The subclass works with a class, but not with a `final` one.
- **How can you see the proxy in a debugger?** Look at the class name of the injected object. It has a generated name, for example with `$Proxy` or `$$` in it.

## Visitor or a sealed interface with switch: what do you use today?
id: visitor-vs-sealed
level: advanced
type: concept

### Short answer
Both add operations to a fixed set of types without changing them. A sealed interface with a pattern `switch` does it with much less code, and the compiler reports a missing type. I use it from Java 21 on. A visitor is still useful in older versions, for walking large structures, and for libraries whose users add operations and need stable methods to override.

### Explanation
The basic trade-off is known as the expression problem:

- **Methods in the types** (normal polymorphism): a new type is easy, a new operation changes all types.
- **Visitor or switch over a sealed type:** a new operation is easy, a new type changes all operations.

Neither is better in general. Ask what will change more often. For payment events with many reports over them, operations change. For plugins from other teams, types change, and a sealed type is the wrong choice because it forbids unknown types.

Visitor needs **double dispatch**, because Java selects an overloaded method by the static type. `accept` is the first dispatch, `visit(this)` the second. With pattern matching, the test is written directly in the `switch`, so the `accept` methods disappear.

Leave out `default` in such a switch. With `default`, the compiler can no longer warn you about a new type.

### Example
```java run
import java.util.List;

public class Main {
    sealed interface Item permits Product, Bundle {}
    record Product(String name, long cents) implements Item {}
    record Bundle(List<Item> items, int percentOff) implements Item {}

    static long price(Item item) {
        return switch (item) {
            case Product p -> p.cents();
            case Bundle(var items, var off) ->
                    items.stream().mapToLong(Main::price).sum() * (100 - off) / 100;
        };
    }
    static int count(Item item) {                 // a new operation, no type was changed
        return switch (item) {
            case Product p -> 1;
            case Bundle b -> b.items().stream().mapToInt(Main::count).sum();
        };
    }
    public static void main(String[] args) {
        Item set = new Bundle(List.of(new Product("mouse", 2000), new Product("keyboard", 6000)), 10);
        System.out.println(price(set) + " " + count(set));
    }
}
```
```text
7200 2
```

### Remember
- New operations often: sealed plus `switch`, or Visitor. New types often: polymorphism.
- Double dispatch exists because overloads are chosen at compile time.
- No `default` when you switch over a sealed type.

### Common wrong answers
- "Switching over types is always bad object-oriented design." It was risky when the compiler could not check completeness. For sealed types it can.
- "Visitor makes adding types easy." It is the opposite: every visitor must get a new method.

### Follow-ups
- **What happens at run time if a new subtype appears that the switch does not know?** If the classes were compiled separately and the switch is old, a `MatchException` is thrown.
- **Where does the JDK use visitors?** `Files.walkFileTree` with `FileVisitor`, and the annotation processing API with `ElementVisitor`.

## How can a Singleton be broken, and why does an enum resist?
id: singleton-broken
level: advanced
type: tricky

### Short answer
Reflection can call the private constructor, and Java serialization creates a second object when it reads one back. Two class loaders also give two instances. An enum resists the first two: the reflection API refuses to create enum objects, and serialization writes only the constant's name. Nothing prevents one instance for each class loader.

### Explanation
**Reflection.** `setAccessible(true)` opens a private constructor if the module rules allow it. You can throw an exception in the constructor when an instance already exists. This protects only if the regular instance was created first.

**Serialization.** `readObject` does not call the constructor of the serializable class. It builds a new object from the bytes. The repair is a `readResolve` method that returns the existing instance. All other instance fields should then be `transient`.

**Cloning.** Only a problem if a superclass implements `Cloneable`. Override `clone` and throw.

**Class loaders.** A class is identified by its name **and** its loader. In application servers and plugin systems, the same class loaded twice has two sets of static fields.

In practice, few singletons need all these protections. The interviewer wants to see that you know the mechanisms, and that you can say which attack is realistic for your code.

### Example
```java run
import java.io.*;
import java.lang.reflect.Constructor;

public class Main {
    static final class Config implements Serializable {
        static final Config INSTANCE = new Config();
        private Config() {}
    }
    enum Safe { INSTANCE }

    static Object copy(Object o) throws IOException, ClassNotFoundException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) { out.writeObject(o); }
        try (var in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return in.readObject();
        }
    }
    public static void main(String[] args) throws Exception {
        System.out.println(copy(Config.INSTANCE) == Config.INSTANCE);
        System.out.println(copy(Safe.INSTANCE) == Safe.INSTANCE);
        Constructor<Config> c = Config.class.getDeclaredConstructor();
        c.setAccessible(true);
        System.out.println(c.newInstance() == Config.INSTANCE);
        try {
            Constructor<?> e = Safe.class.getDeclaredConstructors()[0];
            e.setAccessible(true);
            e.newInstance("SECOND", 1);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
false
true
false
Cannot reflectively create enum objects
```

### Remember
- Reflection, serialization, cloning, class loaders.
- `readResolve` repairs serialization for a normal class.
- An enum handles reflection and serialization without extra code.

### Common wrong answers
- "A private constructor cannot be called from outside." Reflection can call it.
- "Final on the class prevents a second instance." It only prevents subclasses.

### Follow-ups
- **What is the disadvantage of an enum singleton?** It cannot extend a class, it cannot take constructor arguments at run time, and it is hard to replace in a test.
- **How do you get exactly one active instance in a cluster?** Not with a class. You need coordination outside the JVM, such as a database lock or a leader election.

## When do design patterns make code worse?
id: when-not-to-use
level: advanced
type: concept

### Short answer
When the change they prepare for never comes. Then the team pays for extra classes and indirect calls without a benefit. I start with simple code and add a pattern when a second or third variant is real. I also remove a pattern when only one variant is left.

### Explanation
Some signs in a code review:

- **One interface, one implementation, one factory.** Only a real boundary justifies this, for example to replace a remote system in tests.
- **Singletons as global variables.** Dependencies are hidden, and every test sees the changes of the test before.
- **Service locator.** Classes ask a central registry for what they need. The constructor no longer shows the dependencies, and a missing one is found only at run time.
- **God object.** One manager class with many reasons to change. A facade can grow into this.
- **Deep decorator or template chains.** Nobody knows which layer changed the value.

The deciding question is the price of being wrong. Adding a strategy later takes an hour if the code is simple and has tests. Removing a wrong abstraction that forty classes use can take weeks. So the default should be the simple version.

There are exceptions. At a public API or a boundary to a foreign system, a change later is expensive, so an adapter from the first day is often right.

### Example
```java
// Too much: a strategy hierarchy, a factory and a registry for a rule that has never changed.
interface VatStrategy { long vat(long cents); }
final class StandardVatStrategy implements VatStrategy {
    public long vat(long cents) { return cents * 19 / 100; }
}
final class VatStrategyFactory {
    VatStrategy create() { return new StandardVatStrategy(); }
}

// Enough, until a second rule exists.
final class Vat {
    static long of(long cents) { return cents * 19 / 100; }
}
```

### Remember
- The cost of a pattern is immediate, the benefit only possible.
- Second or third real variant: time to refactor.
- Boundaries to other systems are the exception.

### Common wrong answers
- "More patterns mean better architecture." Reviewers should count problems solved, not patterns used.
- "Every service needs an interface, because dependency inversion says so." The principle is about the direction of dependencies at important boundaries, not about a file for each class.

### Follow-ups
- **How do you react if a colleague adds an unneeded factory?** Ask which change it prepares for and how likely it is. If there is no concrete answer, suggest the direct version.
- **How do you remove a pattern safely?** With tests around the behavior, in small steps: make callers use the only implementation, then delete the interface and the factory.

## A payment method if-else chain keeps growing. How do you restructure it?
id: scenario-payment-ifs
level: intermediate
type: scenario

A checkout class contains `if (type.equals("CARD")) ... else if (type.equals("INVOICE")) ...` with nine branches. The same condition appears again for refunds and for fees. Each new payment method breaks something.

### Short answer
I would write tests for the current behavior first. Then I would create one interface with `pay`, `refund` and `fee`, and one class for each payment method. A map from the type to the object replaces the conditions. A new method is then one new class, and the checkout does not change.

### Explanation
The important sign is not the length of the chain. It is the **repeated** condition in several places. One `if` chain in one place can be fine.

Steps:

1. **Characterize.** Write tests that record what each branch does today, including strange cases.
2. **Extract** each branch into its own class, one at a time. The chain stays and calls the class.
3. **Replace the chain** by a lookup in a map.
4. **Fail early.** Check at startup that every type has an implementation. An unknown type should give a clear error, not a `NullPointerException`.

In Spring, you can inject a `List<PaymentMethod>` and build the map in the constructor.

If the set of methods is small, closed and has only data as a difference, an enum with fields or a `switch` over the enum is simpler. Say this in the interview: it shows that you compare options.

### Example
```java run
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class Main {
    enum Type { CARD, INVOICE, WALLET }
    interface PaymentMethod {
        Type type();
        long fee(long cents);
    }
    record Card() implements PaymentMethod {
        public Type type() { return Type.CARD; }
        public long fee(long cents) { return cents * 2 / 100; }
    }
    record Invoice() implements PaymentMethod {
        public Type type() { return Type.INVOICE; }
        public long fee(long cents) { return 150; }
    }
    static final class Payments {
        private final Map<Type, PaymentMethod> methods;
        Payments(List<PaymentMethod> all) {
            methods = all.stream().collect(Collectors.toMap(PaymentMethod::type, Function.identity()));
            for (Type t : Type.values())
                if (!methods.containsKey(t)) throw new IllegalStateException("no payment method for " + t);
        }
    }
    public static void main(String[] args) {
        System.out.println(new Card().fee(5000) + " " + new Invoice().fee(5000));
        try {
            new Payments(List.of(new Card(), new Invoice()));
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
100 150
no payment method for WALLET
```

### Remember
- The repeated condition is the real problem.
- Tests first, then small steps.
- Check the map at startup.

### Common wrong answers
- "Replace every if with a strategy." A simple condition in one place is easier to read as it is.
- "Load the class by its name with reflection." This loses compile-time checks, and with outside input it is a security risk.

### Follow-ups
- **What does `Collectors.toMap` do if two classes report the same type?** It throws `IllegalStateException`. That is useful here, because it finds the mistake at startup.
- **Where do you keep the data that all methods share?** Pass it as a parameter, for example a `PaymentRequest` record. Avoid a common base class only for shared fields.

## Legacy code calls static singletons everywhere, and nobody can test it. What do you do?
id: scenario-untestable-singletons
level: advanced
type: scenario

A pricing class calls `ExchangeRates.getInstance().rate("USD")` and `Clock.systemUTC()` inside its methods. Tests need the network, and their results depend on the day. A complete rewrite is not possible.

### Short answer
I would create a seam in small steps. The class gets its dependencies through the constructor. The old constructor stays and passes the singleton, so that no caller must change. Tests then pass a simple fake. Over time, the callers move to the new constructor and the singleton loses its importance.

### Explanation
The singleton mixes two things: "there is one object" and "everybody can reach it from everywhere". The first is often fine. The second hides dependencies and harms tests.

A practical path:

1. **Define a small interface** with only what this class needs, here one method `rate(currency)`. A method reference to the singleton can implement it.
2. **Add a constructor** with this interface and a `java.time.Clock`.
3. **Keep the old constructor** for existing callers. It delegates to the new one with the real objects.
4. **Write tests** with a lambda as the fake rate source and `Clock.fixed`.
5. **Repeat** for the classes that change most often. Code that never changes can wait.

Tools that mock static methods exist. They help to get a first test around old code, but they leave the design as it is.

### Example
```java run
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.function.ToLongFunction;

public class Main {
    enum ExchangeRates {
        INSTANCE;
        long centsPerUnit(String currency) { throw new IllegalStateException("needs the network"); }
    }
    static final class Pricing {
        private final ToLongFunction<String> rates;
        private final Clock clock;
        Pricing() { this(ExchangeRates.INSTANCE::centsPerUnit, Clock.systemUTC()); }   // old callers
        Pricing(ToLongFunction<String> rates, Clock clock) { this.rates = rates; this.clock = clock; }

        String quote(long units, String currency) {
            return LocalDate.now(clock) + ": " + units * rates.applyAsLong(currency) + " cents";
        }
    }
    public static void main(String[] args) {
        Clock fixed = Clock.fixed(Instant.parse("2026-03-01T10:00:00Z"), ZoneOffset.UTC);
        System.out.println(new Pricing(currency -> 92, fixed).quote(10, "USD"));
    }
}
```
```text
2026-03-01: 920 cents
```

### Remember
- One instance is fine, global access is the problem.
- Constructor injection with a delegating old constructor changes no caller.
- `Clock` is the standard way to make time testable.

### Common wrong answers
- "Add a `setInstanceForTest` method to the singleton." Tests then share state, and parallel tests disturb each other.
- "Rewrite everything with a dependency injection framework first." The technique needs no framework, and a large step without tests is the greatest risk.

### Follow-ups
- **Why use a fake and not a mock here?** A lambda that returns 92 is shorter, and the test does not depend on how often the method is called.
- **What if the singleton is created in a static initializer that opens a connection?** Move the opening into a method that runs at the first use, so that loading the class has no side effect.

## Retry, cache, metrics and timeout as decorators: in which order?
id: scenario-decorator-order
level: advanced
type: scenario

A client for product data has the interface `ProductClient`. The team wants to add caching, retries, metrics and a timeout, and asks you for the right order.

### Short answer
From outside to inside, I would start with metrics, cache, retry, timeout and then the real client. A cache hit then needs no retry, and each attempt has its own time limit. The order is a decision about meaning: metrics outside measure what the caller experiences, metrics inside measure the remote system.

### Explanation
Go through the pairs:

- **Cache outside retry.** A hit returns at once. The other way, every retry would ask the cache first, which is only extra work.
- **Retry outside timeout.** Each attempt gets, for example, 500 ms. With the timeout outside, all attempts together share one limit. Both can be useful, so many systems have a limit for each attempt **and** a total limit.
- **Metrics.** Outside the cache, the average time looks good because of the hits, and problems of the remote system are hidden. Often you need two measurements with different names.
- **Circuit breaker**, if there is one. Inside the retry, each failed attempt counts, and the retry should stop when the breaker is open. Outside, only the final result counts.

Retry only errors that can pass, such as a timeout, and only for operations that are safe to repeat. Add a growing, partly random wait time. Otherwise all clients repeat at the same moment and make an overloaded system worse.

Build the chain in one place, so that the order is visible and has a test.

### Example
```java run
import java.util.HashMap;
import java.util.Map;

public class Main {
    interface ProductClient { String load(String id); }

    static ProductClient metrics(ProductClient next) {
        return id -> { String r = next.load(id); System.out.println("measured " + id); return r; };
    }
    static ProductClient cached(ProductClient next) {
        Map<String, String> cache = new HashMap<>();              // one thread only, for the demo
        return id -> cache.computeIfAbsent(id, next::load);
    }
    static ProductClient retry(int attempts, ProductClient next) {
        return id -> {
            for (int i = 1; ; i++) {
                try { return next.load(id); }
                catch (IllegalStateException e) {
                    System.out.println("attempt " + i + " failed");
                    if (i == attempts) throw e;
                }
            }
        };
    }
    public static void main(String[] args) {
        int[] calls = {0};
        ProductClient remote = id -> {
            if (++calls[0] == 1) throw new IllegalStateException("timeout");
            return "product " + id;
        };
        ProductClient client = metrics(cached(retry(3, remote)));
        System.out.println(client.load("7"));
        System.out.println(client.load("7"));
        System.out.println("remote calls: " + calls[0]);
    }
}
```
```text
attempt 1 failed
measured 7
product 7
measured 7
product 7
remote calls: 2
```

### Remember
- The outermost layer sees every call, the innermost only real ones.
- Timeout for each attempt goes inside the retry.
- Retries need idempotent operations and a waiting time.

### Common wrong answers
- "The order does not matter, because each decorator is independent." The code is independent, the behavior is not.
- "Retry every exception." A validation error will fail each time, and repeating it only costs time.

### Follow-ups
- **How do you set the order with Spring annotations?** Each aspect has an order value that you can configure. Test it, because the default order is easy to misunderstand.
- **Should the cache store errors?** Usually not. If many calls ask for missing products, a short lifetime for "not found" can protect the remote system.

## What does this program print? A Prototype with clone
id: output-prototype-clone
level: basic
type: output

```java
import java.util.ArrayList;
import java.util.List;

public class Main {
    static class Cart implements Cloneable {
        String customer;
        List<String> items = new ArrayList<>();
        Cart(String customer) { this.customer = customer; }
        @Override public Cart clone() {
            try { return (Cart) super.clone(); }
            catch (CloneNotSupportedException e) { throw new AssertionError(e); }
        }
    }
    public static void main(String[] args) {
        Cart template = new Cart("Mia");
        template.items.add("book");
        Cart copy = template.clone();
        copy.customer = "Tom";
        copy.items.add("pen");
        System.out.println(template.customer + " " + template.items);
        System.out.println(copy.customer + " " + copy.items);
    }
}
```

### Short answer
It prints `Mia [book, pen]` and `Tom [book, pen]`. `Object.clone` makes a shallow copy. The field `customer` is separate in both carts, but both fields `items` refer to the same list.

### Explanation
`super.clone()` copies the value of each field. For a reference, the value is the reference itself, so the list is shared. The assignment `copy.customer = "Tom"` changes only the field of the copy. `copy.items.add` changes the shared list.

To repair it, copy the list in `clone()`: `c.items = new ArrayList<>(items)`. The field can then not be `final`, which is one more weakness of `clone`.

`Cloneable` is a badly designed part of Java. It has no `clone` method, it only changes how `Object.clone` behaves. No constructor runs for the copy. A copy constructor `new Cart(other)` or a static method `Cart.copyOf(other)` is clearer. If the object is immutable, you do not need a copy.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static class Cart implements Cloneable {
        String customer;
        List<String> items = new ArrayList<>();
        Cart(String customer) { this.customer = customer; }
        @Override public Cart clone() {
            try { return (Cart) super.clone(); }
            catch (CloneNotSupportedException e) { throw new AssertionError(e); }
        }
    }
    public static void main(String[] args) {
        Cart template = new Cart("Mia");
        template.items.add("book");
        Cart copy = template.clone();
        copy.customer = "Tom";
        copy.items.add("pen");
        System.out.println(template.customer + " " + template.items);
        System.out.println(copy.customer + " " + copy.items);
    }
}
```
```text
Mia [book, pen]
Tom [book, pen]
```

### Remember
- `clone` is shallow: references are copied, objects are not.
- A copy constructor is the better Prototype in Java.
- For immutable parts, a shallow copy is enough.

### Common wrong answers
- "The template keeps only `book`, because clone creates a new object." It creates a new cart, not a new list.
- "It throws CloneNotSupportedException." That happens only if the class does not implement `Cloneable`.

### Follow-ups
- **Why does the reassigned String not affect the template?** The field of the copy gets a new reference. The `String` object itself is never changed.
- **Which copies are safe for `clone()` on arrays?** Arrays of primitives and of immutable objects. For arrays of arrays, the inner ones are shared.

## What does this program print? Template Method called from a constructor
id: output-template-constructor
level: intermediate
type: output

```java
public class Main {
    static abstract class Importer {
        Importer() { System.out.println("importing " + source()); }
        abstract String source();
    }
    static class CsvImporter extends Importer {
        private final String file;
        private String mode = "strict";
        CsvImporter(String file) {
            super();
            this.file = file;
        }
        @Override String source() { return file + " " + mode; }
    }
    public static void main(String[] args) {
        Importer importer = new CsvImporter("orders.csv");
        System.out.println(importer.source());
    }
}
```

### Short answer
It prints `importing null null` and then `orders.csv strict`. The base constructor runs before the fields of the subclass are set. The overridden method already runs in the subclass and sees the default values.

### Explanation
The order for `new CsvImporter(...)` is:

1. Memory is reserved and all fields get default values, here `null`.
2. The constructor of `Importer` runs. It calls `source()`, and dynamic dispatch selects the version of `CsvImporter`.
3. Only then does the field initializer `mode = "strict"` run, followed by the rest of the subclass constructor.

Even a `final` field is visible with its default value here. This is why a template method should never be called from a constructor. Offer a separate method such as `run()`, or a static factory that creates the object and then starts it.

Java 25 gives a second solution. With flexible constructor bodies, `this.file = file` may stand **before** `super()`, and the overridden method then sees the value. The field `mode` would still be `null`, because its initializer runs after `super()`.

### Example
```java run
public class Main {
    static abstract class Importer {
        Importer() { System.out.println("importing " + source()); }
        abstract String source();
    }
    static class CsvImporter extends Importer {
        private final String file;
        private String mode = "strict";
        CsvImporter(String file) {
            super();
            this.file = file;
        }
        @Override String source() { return file + " " + mode; }
    }
    public static void main(String[] args) {
        Importer importer = new CsvImporter("orders.csv");
        System.out.println(importer.source());
    }
}
```
```text
importing null null
orders.csv strict
```

### Remember
- Superclass constructor first, then field initializers, then the rest of the constructor.
- Dynamic dispatch works in constructors too.
- Do not call overridable methods from a constructor.

### Common wrong answers
- "The base constructor calls the base version of the method." Java has no such rule. C++ behaves differently.
- "A final field can never be seen without its value." It can, during construction.

### Follow-ups
- **What if `file` were a `static final` constant?** Then the value would be visible, because it belongs to the class and is set before any object is created.
- **How can the compiler help?** Make the called method `private` or `final`. `javac -Xlint:this-escape`, since Java 21, also warns about some of these cases.

## What does this program print? Visitor and overloaded methods
id: output-visitor-overload
level: advanced
type: output

```java
public class Main {
    static class Payment {
        String accept(Fees f) { return f.of(this); }
    }
    static class CardPayment extends Payment {
        @Override String accept(Fees f) { return f.of(this); }
    }
    static class GiftCard extends Payment {}

    static class Fees {
        String of(Payment p) { return "general"; }
        String of(CardPayment p) { return "card"; }
        String of(GiftCard p) { return "gift"; }
    }
    public static void main(String[] args) {
        Fees fees = new Fees();
        Payment card = new CardPayment();
        Payment gift = new GiftCard();
        System.out.println(fees.of(card));
        System.out.println(card.accept(fees));
        System.out.println(gift.accept(fees));
    }
}
```

### Short answer
It prints `general`, `card` and `general`. The compiler selects an overload by the declared type of the argument. `CardPayment` overrides `accept`, so `this` has the type `CardPayment` there. `GiftCard` inherits `accept`, where `this` is only a `Payment`.

### Explanation
Two decisions happen at different times:

- **Overload:** which signature? Decided by the compiler with static types.
- **Override:** which implementation? Decided at run time by the class of the object.

In the first line, `card` has the static type `Payment`, so the compiler writes a call to `of(Payment)` into the class file. The real class does not matter any more.

The visitor pattern uses both decisions. `card.accept(fees)` selects the method of `CardPayment` at run time. Inside it, the compiler had already selected `of(CardPayment)`.

`GiftCard` forgot to override `accept`. This compiles and gives a wrong result without an error. For this reason, `accept` should be abstract in the base type. A sealed type with a pattern `switch` avoids the problem completely, because the test looks at the class at run time.

### Example
```java run
public class Main {
    static class Payment {
        String accept(Fees f) { return f.of(this); }
    }
    static class CardPayment extends Payment {
        @Override String accept(Fees f) { return f.of(this); }
    }
    static class GiftCard extends Payment {}

    static class Fees {
        String of(Payment p) { return "general"; }
        String of(CardPayment p) { return "card"; }
        String of(GiftCard p) { return "gift"; }
    }
    public static void main(String[] args) {
        Fees fees = new Fees();
        Payment card = new CardPayment();
        Payment gift = new GiftCard();
        System.out.println(fees.of(card));
        System.out.println(card.accept(fees));
        System.out.println(gift.accept(fees));
    }
}
```
```text
general
card
general
```

### Remember
- Overloads: compile time. Overrides: run time.
- Every concrete class needs its own `accept`.
- The body `f.of(this)` looks equal in each class, but the type of `this` differs.

### Common wrong answers
- "The first line prints card, because the object is a CardPayment." Overloads do not look at the object.
- "The identical accept method in CardPayment is useless duplication." It is the reason why the pattern works.

### Follow-ups
- **What is double dispatch?** The method that runs depends on the run-time types of two objects, here the payment and the visitor.
- **Do other languages need this trick?** Languages with multiple dispatch do not. In Java, a pattern `switch` now covers most of these cases.

## Coding: price nested product bundles with Composite
id: coding-composite-bundle
level: basic
type: coding

A shop sells products and bundles. A bundle contains products or other bundles and gives a discount in percent on its content. Write types with a method `long cents()` that works for both. Round down to full cents.

- Product `cable` costs 1000
- Bundle with `cable` and `mouse` (3000) and 10% off costs 3600
- A bundle with that bundle and a product for 400, and 50% off, costs 2000
- An empty bundle costs 0

### Short answer
I create one interface `Item` with `cents()`. `Product` returns its price. `Bundle` holds a list of `Item`, adds their prices and applies the discount. The caller does not need to know which one it has. The time is O(n) for all items in the tree.

### Explanation
This is Composite: the group and the single element share one interface. The recursion comes from the structure, so the code needs no type checks.

Points to mention:

- **`List.copyOf`** in the constructor makes the bundle immutable. This also makes a cycle impossible: a bundle can contain only items that already exist, so it can never contain itself.
- **Money** is stored in cents as `long`, not as `double`.
- **Rounding** happens at each level here. Ask the interviewer whether this is wanted, because rounding once at the end can give another result.

Do not add `add` and `remove` to the common interface. A product could not support them, and callers would get exceptions at run time.

### Solution
```java run
import java.util.List;

public class Main {
    interface Item { long cents(); }

    record Product(String name, long cents) implements Item {}

    record Bundle(List<Item> items, int percentOff) implements Item {
        Bundle {
            if (percentOff < 0 || percentOff > 100) throw new IllegalArgumentException("percentOff");
            items = List.copyOf(items);
        }
        @Override public long cents() {
            long sum = 0;
            for (Item item : items) sum += item.cents();
            return sum * (100 - percentOff) / 100;
        }
    }
    public static void main(String[] args) {
        Item cable = new Product("cable", 1000);
        Item desk = new Bundle(List.of(cable, new Product("mouse", 3000)), 10);
        Item office = new Bundle(List.of(desk, new Product("pad", 400)), 50);
        System.out.println(cable.cents() + " " + desk.cents() + " " + office.cents());
        System.out.println(new Bundle(List.of(), 20).cents());
    }
}
```
```text
1000 3600 2000
0
```

### Remember
- One interface for the part and the whole.
- The recursion follows the tree, without `instanceof`.
- Immutable children exclude cycles.

### Common wrong answers
- "Use `instanceof` in the caller to separate products and bundles." Every caller would then repeat the rule for nested bundles.
- "Store prices as `double`." Decimal amounts such as 0.10 have no exact representation in `double`.

### Follow-ups
- **What if the tree is very deep?** The recursion can cause a `StackOverflowError`. Use an explicit stack, or limit the depth when bundles are created.
- **How would you avoid adding up the price again and again?** The bundle is immutable, so its price can be calculated once in the constructor and stored.

## Coding: approve expenses with a Chain of Responsibility
id: coding-approval-chain
level: intermediate
type: coding

Expenses need an approval. Build the chain from small, separate rules. Each rule returns a decision or passes the expense to the next one.

- Amounts below 0 are rejected: `rejected: invalid amount`
- Up to 100 euros: `approved: automatic`
- Up to 1000 euros: `approved: team lead`
- Everything else reaches the end of the chain: `open: needs the board`

The order of the rules must be visible in one place, and a rule must not know the others.

### Short answer
I write each rule as a function from an expense to an `Optional` decision. The chain goes through the list, asks one rule after the other and stops at the first answer. If no rule answers, a default is returned. This takes O(r) time for r rules.

### Explanation
The classic form gives each handler a `next` field. That is needed when a handler must run code **before and after** the rest, as a servlet filter does. Here a rule only answers or stays silent, so a list and a loop are enough and easier to test.

Say clearly what happens at the end. A chain in which nobody answers is a typical source of silent errors. The default here makes that case visible.

`flatMap(Optional::stream)` together with `findFirst` keeps the evaluation lazy. Rules after the first answer are not called. This matters if a rule asks a database.

### Solution
```java run
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public class Main {
    record Expense(String purpose, long euros) {}
    interface Rule extends Function<Expense, Optional<String>> {}

    static Rule rejectInvalid() {
        return e -> e.euros() < 0 ? Optional.of("rejected: invalid amount") : Optional.empty();
    }
    static Rule approveUpTo(long limit, String who) {
        return e -> e.euros() <= limit ? Optional.of("approved: " + who) : Optional.empty();
    }
    static final List<Rule> CHAIN = List.of(
            rejectInvalid(),
            approveUpTo(100, "automatic"),
            approveUpTo(1000, "team lead"));

    static String decide(Expense expense) {
        return CHAIN.stream()
                .map(rule -> rule.apply(expense))
                .flatMap(Optional::stream)
                .findFirst()
                .orElse("open: needs the board");
    }
    public static void main(String[] args) {
        for (long euros : new long[] {-5, 100, 101, 5000})
            System.out.println(euros + " " + decide(new Expense("travel", euros)));
    }
}
```
```text
-5 rejected: invalid amount
100 approved: automatic
101 approved: team lead
5000 open: needs the board
```

### Remember
- A list with a loop is enough if handlers only answer.
- Use a `next` reference if a handler must also work after the call.
- Define the end of the chain.

### Common wrong answers
- "Each rule creates the next rule itself." The rules then know each other, and the order is spread over many classes.
- "The order is not important." If the rule for amounts up to 100 came first, a negative amount would be approved.

### Follow-ups
- **How does a servlet filter differ from this chain?** A filter receives the chain as a parameter. It can stop the request, or call the rest and then change the response.
- **How would you explain a decision to the user later?** Return a record with the name of the rule and the decision, and write both to a log.

## Coding: undo and redo with the Command pattern
id: coding-undo-redo
level: advanced
type: coding

Write a small editor for the text of an invoice note. It has the operations `append(text)`, `deleteLast(n)`, `undo()` and `redo()`.

- `append("Pay ")`, `append("now")` gives `Pay now`
- `deleteLast(3)` gives `Pay `, and `undo()` brings `now` back
- After an `undo()`, a **new** operation deletes everything that could be redone
- `undo()` and `redo()` return `false` if there is nothing to do

### Short answer
Each operation becomes a command with `run` and `undo`. I keep two stacks. A new command runs, goes on the undo stack and clears the redo stack. `undo` moves the top command to the redo stack, and `redo` moves it back. Moving a command between the stacks is O(1), and the text change itself depends on its length.

### Explanation
The difficult command is `deleteLast`. Its `undo` needs the deleted text, so the command must **save** it when it runs. If you forget this, there is no way back. The command also deletes at most as many characters as exist.

There are two ways to undo:

- **Opposite operation**, as here. It uses little memory, but every command needs a correct reverse action.
- **Snapshot** (the Memento pattern). Store the complete old state. This is simple and safe, but uses more memory. With immutable data structures it is often the better choice.

Why does a new command clear the redo stack? The saved commands belong to a history that no longer exists. Applying them to a different text would give wrong results.

`ArrayDeque` is the right stack. `java.util.Stack` is an old class that synchronizes every call.

### Solution
```java run
import java.util.ArrayDeque;
import java.util.Deque;

public class Main {
    interface Command { void run(); void undo(); }

    static final class NoteEditor {
        private final StringBuilder text = new StringBuilder();
        private final Deque<Command> undo = new ArrayDeque<>();
        private final Deque<Command> redo = new ArrayDeque<>();

        void append(String s) {
            execute(new Command() {
                public void run() { text.append(s); }
                public void undo() { text.setLength(text.length() - s.length()); }
            });
        }
        void deleteLast(int n) {
            if (n < 0) throw new IllegalArgumentException("n must not be negative");
            execute(new Command() {
                private String deleted = "";
                public void run() {
                    int start = Math.max(0, text.length() - n);
                    deleted = text.substring(start);
                    text.setLength(start);
                }
                public void undo() { text.append(deleted); }
            });
        }
        private void execute(Command c) {
            c.run();
            undo.push(c);
            redo.clear();
        }
        boolean undo() {
            if (undo.isEmpty()) return false;
            Command c = undo.pop();
            c.undo();
            redo.push(c);
            return true;
        }
        boolean redo() {
            if (redo.isEmpty()) return false;
            Command c = redo.pop();
            c.run();
            undo.push(c);
            return true;
        }
        @Override public String toString() { return "[" + text + "]"; }
    }
    public static void main(String[] args) {
        var note = new NoteEditor();
        note.append("Pay ");
        note.append("now");
        note.deleteLast(3);
        System.out.println(note);
        System.out.println(note.undo() + " " + note);
        System.out.println(note.undo() + " " + note);
        System.out.println(note.redo() + " " + note);
        note.undo();
        note.append("later");
        System.out.println(note.redo() + " " + note);
        note.deleteLast(99);
        System.out.println(note + " " + note.undo() + " " + note);
    }
}
```
```text
[Pay ]
true [Pay now]
true [Pay ]
true [Pay now]
false [Pay later]
[] true [Pay later]
```

### Remember
- A command stores everything that its `undo` needs.
- A new command clears the redo stack.
- Opposite operation saves memory, snapshot saves thinking.

### Common wrong answers
- "`undo` of `deleteLast(n)` appends n characters." Which ones? The deleted text must be saved.
- "One stack is enough." With one stack, an undone command is lost, and redo is impossible.

### Follow-ups
- **How do you limit the memory?** Limit the undo stack, for example to 100 commands, and remove the oldest one from the other end of the deque.
- **Why is Command useful outside of editors?** A stored action can be queued, repeated after an error, written to an audit log or sent to another process.
