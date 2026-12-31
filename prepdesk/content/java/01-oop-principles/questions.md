## What are the four principles of object-oriented programming?
id: four-principles
level: basic
type: concept

### Short answer
They are encapsulation, abstraction, inheritance and polymorphism. Encapsulation protects the state of an object behind methods. Abstraction shows what something does and hides how. Inheritance lets a class take over and extend another one. Polymorphism means that the same call runs different code, depending on the object.

### Explanation
Definitions alone sound learned by heart. It is better to connect all four with one example, such as a payment system:

- **Encapsulation:** `Payment` keeps its status private. Only `capture()` can change it, and only if the payment was authorized before.
- **Abstraction:** the order service knows only the interface `PaymentGateway`.
- **Inheritance:** `CardGateway` and `WalletGateway` share an abstract base class that writes the audit log.
- **Polymorphism:** `gateway.charge(...)` runs the right code without an `if` in the order service.

Then say why it matters. All four limit how far a change spreads. A new payment method becomes a new class, not a change in twenty places.

A senior answer also mentions limits. Inheritance is the principle that is misused most, and modern Java often combines objects with records and plain functions.

### Example
```java run
import java.util.List;

public class Main {
    interface Gateway { String charge(int cents); }

    static abstract class AuditedGateway implements Gateway {
        private int calls;                                   // encapsulated state
        @Override public final String charge(int cents) {
            calls++;
            return "#" + calls + " " + send(cents);
        }
        protected abstract String send(int cents);
    }
    static class CardGateway extends AuditedGateway {
        @Override protected String send(int cents) { return "card " + cents; }
    }
    static class WalletGateway extends AuditedGateway {
        @Override protected String send(int cents) { return "wallet " + cents; }
    }

    public static void main(String[] args) {
        for (Gateway g : List.of(new CardGateway(), new WalletGateway())) {
            System.out.println(g.charge(500));
        }
    }
}
```

```text
#1 card 500
#1 wallet 500
```

### Remember
- Use one connected example for all four principles.
- The goal is to limit the effect of a change.
- Polymorphism also works with interfaces alone, without inheriting any code.

### Common wrong answers
- "OOP means using classes." A class with public fields and only static methods uses none of the four ideas.
- "Encapsulation and abstraction are the same." One protects state, the other simplifies what the caller has to know.

### Follow-ups
- **Is Java a purely object-oriented language?** No. Primitive types are not objects, and static methods belong to no object.
- **Which principle can you do without?** Inheritance of classes. Interfaces and composition cover most needs.

## What is the difference between encapsulation and abstraction?
id: encapsulation-vs-abstraction
level: basic
type: concept

### Short answer
Encapsulation keeps data and its rules together and prevents direct access from outside. Abstraction gives the caller a simple view and leaves out how it works. Encapsulation is about protection inside a class. Abstraction is about the design of the interface that others see.

### Explanation
The two often appear together, but you can have one without the other:

- **Encapsulation without good abstraction:** a class has private fields, but its methods are called `writeRowToTableOrders2()`. The state is safe, but the caller must know the storage.
- **Abstraction without encapsulation:** a neat interface `Cart` has a method `List<Item> items()` that returns the internal list. The view is simple, but anybody can change the cart.

Many people think that private fields plus getters and setters are encapsulation. The real question is whether the object can enforce its rules. If `setStatus(anything)` is public, the rule "a shipped order cannot be cancelled" must be checked by every caller, and one of them will forget it.

### Example
```java run
public class Main {
    static final class Account {
        private long cents;                       // invariant: never negative
        void deposit(long amount) {
            if (amount <= 0) throw new IllegalArgumentException("amount must be positive");
            cents += amount;
        }
        boolean withdraw(long amount) {
            if (amount <= 0 || amount > cents) return false;
            cents -= amount;
            return true;
        }
        long balance() { return cents; }
    }

    public static void main(String[] args) {
        Account a = new Account();
        a.deposit(1000);
        System.out.println(a.withdraw(1500) + " " + a.balance());
        System.out.println(a.withdraw(400) + " " + a.balance());
    }
}
```

```text
false 1000
true 600
```

### Remember
- Encapsulation: who may change the state, and by which rules.
- Abstraction: what the caller has to know.
- A setter for every field removes most of the protection.

### Common wrong answers
- "Encapsulation means getters and setters." It means that the object controls its own state.
- "Abstraction only means abstract classes." A well-named method in a normal class is an abstraction too.

### Follow-ups
- **Does a record support encapsulation?** Partly. It can check values in its constructor, but its components are always visible.
- **Can reflection break encapsulation?** Yes, with `setAccessible(true)`. The module system can prevent this if the package is not opened.

## What is the difference between method overloading and overriding?
id: overloading-vs-overriding
level: basic
type: concept

### Short answer
Overloading means several methods with the same name but different parameters. The compiler chooses one from the declared types of the arguments. Overriding means that a subclass replaces an inherited method with the same signature. The JVM chooses it at run time from the real class of the object.

### Explanation
The key is **when** the decision is made. For `service.handle(event)`, two decisions follow each other:

1. The compiler looks at the declared types of `service` and `event` and fixes the signature, for example `handle(Event)`.
2. At run time, the JVM looks at the real class of `service` only, and runs its version of `handle(Event)`.

The real class of the argument `event` is never used for the choice. This is called single dispatch. If you need behavior for each event type, put the method into the event, use a visitor, or use a `switch` with patterns (since Java 21).

Overloads should do the same thing with different input, such as `println(int)` and `println(String)`. Overloads with different behavior and related parameter types lead to surprises.

### Example
```java run
public class Main {
    static class Event {}
    static class Refund extends Event {}

    static class Handler {
        String handle(Event e) { return "event"; }
        String handle(Refund r) { return "refund"; }
    }
    static class LoggingHandler extends Handler {
        @Override String handle(Event e) { return "logged event"; }
    }

    public static void main(String[] args) {
        Handler h = new LoggingHandler();
        Event e = new Refund();
        System.out.println(h.handle(e));
        System.out.println(h.handle(new Refund()));
    }
}
```

```text
logged event
refund
```

### Remember
- Overloading: compile time, declared types.
- Overriding: run time, real class of the receiver.
- Overloads cannot differ only in the return type.

### Common wrong answers
- "The JVM selects the overload that fits the real argument best." The compiler has already decided.
- "Changing the return type overloads a method." Two methods with the same parameters and different return types do not compile.

### Follow-ups
- **Can constructors be overloaded or overridden?** Overloaded, yes. Overridden, no, because constructors are not inherited.
- **Can you overload main?** Yes, it is a normal static method. Only the entry point version is started by the launcher.

## What is the difference between association, aggregation and composition?
id: association-aggregation-composition
level: basic
type: concept

### Short answer
All three describe objects that know each other. Association is any such relationship. Aggregation is a "has a" where the part can live without the whole, such as a team and its employees. Composition is stronger: the part belongs to exactly one whole and ends with it, such as an order and its order lines.

### Explanation
Java has no keywords for this. All three are fields with references. The difference is visible in the design:

| | Who creates the part | Can others hold the part | Life of the part |
|---|---|---|---|
| Association | Anyone | Yes | Independent |
| Aggregation | Often outside, passed in | Yes | Independent |
| Composition | The whole itself | It should not | Ends with the whole |

This has practical consequences. A composed part should not leave the object as a mutable reference. In a relational database, a composition is usually deleted together with its owner, and an aggregation is not. In JPA you would use `cascade` and `orphanRemoval` for order lines, but never for the customer of an order.

Note that "composition over inheritance" uses the word in a wider sense. There it means building behavior from other objects, whether they are owned or passed in.

### Example
```java
class Employee { }

class Team {                                        // aggregation: members exist without the team
    private final List<Employee> members;
    Team(List<Employee> members) { this.members = List.copyOf(members); }
}

class Order {                                       // composition: lines are created and owned here
    private record Line(String sku, int quantity) { }
    private final List<Line> lines = new ArrayList<>();
    void add(String sku, int quantity) { lines.add(new Line(sku, quantity)); }
}
```

### Remember
- The code looks similar. Ownership and lifetime make the difference.
- Composition means that the owner controls every access to the part.
- The distinction guides cascading deletes in a database.

### Common wrong answers
- "Composition means using extends." That is inheritance.
- "Aggregation is a list, composition is a single field." The number of parts does not matter.

### Follow-ups
- **Is a customer part of an order?** No. The customer exists before and after the order, so it is an association.
- **What does the garbage collector do with composed parts?** Nothing special. They are freed when nothing refers to them, usually together with the owner.

## When do you use an abstract class and when an interface?
id: abstract-class-vs-interface
level: intermediate
type: concept

### Short answer
I use an interface to describe a role that different classes can fulfil. I use an abstract class when related classes share state or a fixed procedure with a few open steps. A class can implement many interfaces but extend only one class, so an interface is the safer default.

### Explanation
Since Java 8, interfaces can have `default` and `static` methods, and since Java 9 also `private` methods. So "interfaces have no code" is outdated. The differences that remain are:

- **State.** An interface cannot have instance fields. Its fields are always `public static final`.
- **Constructor.** Only an abstract class can force a valid start state.
- **Access.** Interface methods are `public` or `private`. An abstract class can have `protected` steps.
- **Final methods.** A `default` method can always be overridden. An abstract class can make its procedure `final`.
- **Number.** One superclass, many interfaces.

A common combination uses both: a public interface for callers, and an abstract class that helps implementers, as with `List` and `AbstractList`.

For public libraries, evolution matters. A new abstract method in an interface breaks the source code of all implementers. A `default` method avoids this, but only if a sensible general behavior exists.

### Example
```java run
public class Main {
    interface Exporter { String export(String data); }

    static abstract class TemplateExporter implements Exporter {
        private final String name;
        protected TemplateExporter(String name) { this.name = name; }
        @Override public final String export(String data) {
            return "<" + name + ">" + body(data) + "</" + name + ">";
        }
        protected abstract String body(String data);
    }
    static class UpperExporter extends TemplateExporter {
        UpperExporter() { super("upper"); }
        @Override protected String body(String data) { return data.toUpperCase(); }
    }

    public static void main(String[] args) {
        Exporter plain = data -> data;            // a lambda needs an interface
        Exporter upper = new UpperExporter();
        System.out.println(plain.export("invoice 7"));
        System.out.println(upper.export("invoice 7"));
    }
}
```

```text
invoice 7
<upper>INVOICE 7</upper>
```

### Remember
- State or a constructor needed: abstract class. Otherwise: interface.
- Only interfaces can be implemented by records, enums and lambdas.
- `default` methods exist mainly so that interfaces can grow.

### Common wrong answers
- "Interfaces can only have abstract methods." This was true before Java 8.
- "An abstract class must have an abstract method." It need not have one. `abstract` then only prevents `new`.

### Follow-ups
- **Can an abstract class have a constructor?** Yes. It runs when a subclass object is created.
- **Can an interface extend a class?** No, only other interfaces, but several of them.
- **Can an abstract class implement an interface without all its methods?** Yes. The first concrete subclass must supply the rest.

## Why is composition often preferred over inheritance?
id: composition-over-inheritance
level: intermediate
type: concept

### Short answer
Inheritance binds a subclass to the internal behavior of its superclass, and the whole public interface is inherited. Composition uses another object only through its public methods, so both sides can change more freely. It also allows several parts to be combined and exchanged at run time.

### Explanation
Inheritance has three costs:

1. **Weak encapsulation.** The subclass depends on which methods the superclass calls internally. This is the fragile base class problem.
2. **Everything is inherited.** `java.util.Stack` extends `Vector`, so anyone can insert an element in the middle of a stack. This design can no longer be corrected.
3. **Too many classes.** Three storage types and three formats need up to nine subclasses. With composition, six classes are enough, and every pair works.

Inheritance is still right when three conditions hold: the subclass really is a special case, it can be used everywhere the superclass is expected, and the superclass is designed for extension. Exception types and template classes in one module are good examples.

The price of composition is some code that only passes calls on. For large interfaces this is annoying, and IDEs can generate it.

### Example
```java run
import java.util.function.UnaryOperator;

public class Main {
    interface Storage { String save(String text); }
    record Disk() implements Storage { public String save(String t) { return "disk(" + t + ")"; } }
    record Cloud() implements Storage { public String save(String t) { return "cloud(" + t + ")"; } }

    record ReportWriter(UnaryOperator<String> format, Storage storage) {
        String write(String text) { return storage.save(format.apply(text)); }
    }

    public static void main(String[] args) {
        UnaryOperator<String> json = t -> "{" + t + "}";
        UnaryOperator<String> csv = t -> t + ";";
        System.out.println(new ReportWriter(json, new Disk()).write("total=5"));
        System.out.println(new ReportWriter(csv, new Cloud()).write("total=5"));
    }
}
```

```text
disk({total=5})
cloud(total=5;)
```

### Remember
- Inherit to be used as the supertype, not just to reuse code.
- Composition combines features without a class for each combination.
- Make classes `final` or `sealed` if they are not designed for extension.

### Common wrong answers
- "Never use inheritance." It fits closed families of types and documented extension points.
- "Composition is slower because of the extra call." The JIT compiler usually removes such small calls. Design is the relevant reason.

### Follow-ups
- **Which design patterns are based on composition?** Strategy, decorator, adapter, proxy and many others.
- **How do you replace an existing subclass by composition?** Extract an interface, keep the old class as a field, and pass on only the methods that callers need.

## What is the order of initialization when a Java object is created?
id: initialization-order
level: intermediate
type: concept

### Short answer
First the static parts, once for each class: superclass, then subclass. Then for each object: the superclass fields, blocks and constructor, and after that the fields, blocks and constructor of the subclass. Inside one class, field initializers and blocks run in the order in which they are written.

### Explanation
A class is initialized on first real use: creating an object, calling a static method, or reading a static field that is not a compile-time constant. The JVM guarantees that this happens once, even with several threads. A lazy singleton in a nested holder class relies on this guarantee.

For an object, all memory is set to default values first. Then the constructor of the subclass begins and calls `super(...)`, normally as its first action. Only after the superclass is complete do the field initializers of the subclass run, followed by the rest of its constructor.

If a static initializer throws an exception, the JVM reports an `ExceptionInInitializerError`. Every later use of this class then fails with a `NoClassDefFoundError`. In production, look for the **first** error in the log, because only it shows the real cause.

### Example
```java run
public class Main {
    static String log(String s) { System.out.println(s); return s; }

    static class Base {
        static String a = log("1 base static");
        String b = log("3 base field");
        { log("4 base block"); }
        Base() { log("5 base constructor"); }
    }
    static class Child extends Base {
        static String c = log("2 child static");
        String d = log("6 child field");
        Child() { log("7 child constructor"); }
    }

    public static void main(String[] args) {
        new Child();
        System.out.println("second object");
        new Child();
    }
}
```

```text
1 base static
2 child static
3 base field
4 base block
5 base constructor
6 child field
7 child constructor
second object
3 base field
4 base block
5 base constructor
6 child field
7 child constructor
```

### Remember
- Static parts once, instance parts for every object.
- Superclass before subclass in both phases.
- Text order inside a class.

### Common wrong answers
- "The child's fields are set before the parent's constructor runs." They still have default values at that time.
- "Static blocks run when the program starts." They run when their class is first used.

### Follow-ups
- **Does `Child[] a = new Child[3]` initialize the class Child?** No. Creating an array of a type does not initialize the type.
- **Why does a changed constant in a library JAR have no effect?** The compiler copies `static final` constants of primitive type or `String` into the calling class. Compile your code again.
- **Can static initialization cause a deadlock?** Yes. If two classes need each other and two threads start them in opposite order, both threads wait forever.

## Which rules must an overriding method follow?
id: overriding-rules
level: intermediate
type: concept

### Short answer
Same name and same parameter types. The return type must be the same or a subtype. The access must not become narrower. It must not declare new or broader checked exceptions. The inherited method must not be `final`, `static` or `private`.

### Explanation
All rules follow from one idea. A caller who knows only the superclass must not be surprised:

- **Return type:** a caller expects a `Document`. An `Invoice` is a `Document`, so it is fine. This is a covariant return type.
- **Access:** if the caller can call a `public` method, this must stay true for every subclass.
- **Checked exceptions:** the caller handles `IOException`. A subclass may throw `FileNotFoundException` or nothing, but not `Exception`.
- **Unchecked exceptions:** the compiler does not limit them. Documentation and good sense do.

Parameter types must match exactly (after erasure of generics). If you write a more general parameter type, the result is an overload. The `@Override` annotation makes the compiler check that you really override something.

The compiler checks only the form. A method that returns the wrong meaning still compiles. That is the subject of the Liskov substitution principle.

### Example
```java error
import java.io.IOException;

class ReportLoader {
    protected String load() throws IOException { return ""; }
}
class RemoteLoader extends ReportLoader {
    @Override protected String load() throws Exception { return ""; }   // broader checked exception
}
```

### Remember
- Return type narrower, access wider, checked exceptions fewer.
- Always write `@Override`.
- A synchronized method may be overridden without `synchronized`. The keyword is not inherited.

### Common wrong answers
- "The parameters may be subtypes." Then it is an overload, and callers with the supertype never reach it.
- "An overriding method cannot throw exceptions." It can throw any unchecked exception, and the same or narrower checked ones.

### Follow-ups
- **Can a protected method become public in the subclass?** Yes, access may become wider.
- **What if two interfaces declare the same method with different return types?** A class can implement both if one return type is a subtype of the other. Otherwise it does not compile.

## What do coupling and cohesion mean, and how do you recognize problems?
id: coupling-cohesion
level: intermediate
type: concept

### Short answer
Coupling is how strongly one class depends on others. Cohesion is how closely the parts of one class belong together. I want low coupling and high cohesion, because then a change stays in one place. Warning signs are long import lists, chains of getters, and classes named `Manager` or `Util` with unrelated methods.

### Explanation
Coupling has different strengths. From worst to best:

1. A class changes the public fields of another one.
2. A class creates a concrete class with `new` and knows its configuration.
3. A class uses a small interface that it receives.
4. Two parts only exchange data, for example a message.

Zero coupling is not possible, because classes must work together. The aim is to depend on things that rarely change.

A quick test for cohesion: write down which fields each method uses. If the methods fall into two groups with no common fields, the class is probably two classes.

Splitting too much is a problem as well. If one change always touches the same five tiny classes, these classes are coupled, only less visibly. The history in version control shows this: files that always change together belong together.

### Example
```java
interface Customer { Address address(); }
interface Address { String country(); }

class ShippingBefore {                                 // knows the inner structure of a customer
    int cost(Customer c) { return "DE".equals(c.address().country()) ? 5 : 15; }
}

class ShippingAfter {                                  // needs only what it uses
    int cost(String country) { return "DE".equals(country) ? 5 : 15; }
}
```

### Remember
- Low coupling: a change does not spread.
- High cohesion: a class has one clear subject.
- Files that always change together should be close together.

### Common wrong answers
- "Interfaces remove coupling." They move it to the interface. A badly designed interface still couples both sides.
- "Many small classes mean good cohesion." Cohesion is about belonging together, not about size.

### Follow-ups
- **What is the Law of Demeter?** Talk only to your direct partners. Calls such as `order.getCustomer().getAddress().getCity()` depend on three classes.
- **How do you measure coupling?** Count the types a class uses and the types that use it. Static analysis tools report both numbers.

## How does Java resolve a conflict between two default methods?
id: default-method-diamond
level: intermediate
type: tricky

### Short answer
There are three rules. A method from a class wins over a default method. If there is none, the most specific interface wins. If two unrelated interfaces remain, the class does not compile until it overrides the method. It can then call one of them with `Interface.super.method()`.

### Explanation
Java allows several interfaces but only one superclass, so the classic diamond problem with **state** cannot occur. Interfaces have no instance fields. With default methods since Java 8, a conflict of **behavior** is possible, and the rules above solve it.

The first rule has an important result: a default method can never replace a method of `Object`. An interface may not even declare a default `equals` or `toString`. It does not compile.

There is also a problem with library updates. If a library adds a default method to an interface, and your class implements a second interface with the same method, your source no longer compiles. An already compiled class may still run and fail with an `IncompatibleClassChangeError` when the method is called.

### Example
```java run
public class Main {
    interface Email { default String send(String m) { return "email:" + m; } }
    interface Sms { default String send(String m) { return "sms:" + m; } }
    static class Notifier implements Email, Sms {
        @Override public String send(String m) { return Email.super.send(m) + " " + Sms.super.send(m); }
    }

    static class Base { public String send(String m) { return "class:" + m; } }
    static class FromClass extends Base implements Email { }

    interface HtmlEmail extends Email { @Override default String send(String m) { return "html:" + m; } }
    static class Specific implements Email, HtmlEmail { }

    public static void main(String[] args) {
        System.out.println(new Notifier().send("hi"));
        System.out.println(new FromClass().send("hi"));
        System.out.println(new Specific().send("hi"));
    }
}
```

```text
email:hi sms:hi
class:hi
html:hi
```

### Remember
- Class before interface, specific before general, otherwise decide yourself.
- `Email.super.send(m)` calls a chosen default method.
- Static interface methods are not inherited by implementing classes, so they cannot conflict.

### Common wrong answers
- "The first interface after implements wins." The order has no meaning.
- "Java has multiple inheritance now." It has multiple inheritance of type and behavior, but not of state.

### Follow-ups
- **What if the superclass method is abstract?** The class still wins. The subclass must implement the method, and the default is ignored.
- **Can you call the default method of a grandparent interface?** No, `X.super` works only for direct superinterfaces.

## How does the JVM find the right method at run time?
id: dynamic-dispatch
level: advanced
type: concept

### Short answer
The compiler fixes the signature and writes an `invokevirtual` or `invokeinterface` instruction. At run time, the JVM reads the class of the object and looks up the method, in HotSpot through a method table with fixed positions. The JIT compiler can often avoid even this lookup and insert the method body directly.

### Explanation
For classes, every virtual method has a fixed position in the method table (vtable). A subclass uses the same position for its override. A call therefore needs only a few memory reads and a jump.

For interfaces, a fixed position is not possible, because unrelated classes implement the same interface. HotSpot uses separate interface tables that must be searched. The interpreter and compiled code avoid repeated searches with caches.

The JIT compiler does better with two sources of information:

- **Class hierarchy analysis.** If no loaded class overrides a method, the call has only one target and can be inlined. If such a class is loaded later, the compiled code is thrown away.
- **Profiles.** If a call has seen only one or two classes, the compiler inlines them behind a type check. A call that sees many classes stays a real virtual call and is called megamorphic.

So the question "is `final` faster?" has a clear answer: usually not. The JVM finds out by itself. Use `final` for design reasons. A hot loop with many implementations at the same call can be slower because inlining is lost, not because of the table lookup itself.

### Example
```java run
import java.util.List;

public class Main {
    static abstract class Payment {
        abstract double fee(double amount);
        double total(double amount) { return amount + fee(amount); }   // virtual call inside
    }
    static class Card extends Payment { double fee(double a) { return a * 0.02; } }
    static class Transfer extends Payment { double fee(double a) { return 1.5; } }

    public static void main(String[] args) {
        for (Payment p : List.of(new Card(), new Transfer())) {
            System.out.println(p.getClass().getSimpleName() + " " + p.total(100));
        }
    }
}
```

```text
Card 102.0
Transfer 101.5
```

### Remember
- Signature at compile time, implementation at run time.
- Method tables are a detail of HotSpot. The specification only describes the result.
- Loss of inlining is the real cost of many implementations.

### Common wrong answers
- "The JVM searches the class hierarchy upward at every call." The table already contains the result.
- "Virtual calls are slow, so avoid interfaces." For most calls the JIT compiler removes the difference. Measure first.

### Follow-ups
- **Which calls are not dynamic?** Static methods, constructors and `super` calls. Private methods also have only one possible target.
- **What is double dispatch?** A selection by two real types. In Java you get it with the visitor pattern: one virtual call for each type.
- **How do lambdas fit in?** A lambda becomes an object that implements the interface, so calling it is a normal `invokeinterface` call.

## What are covariant return types and bridge methods?
id: covariant-return-bridge
level: advanced
type: concept

### Short answer
Since Java 5, an overriding method may return a subtype of the original return type. The JVM, however, identifies methods by name, parameters and return type. So the compiler adds a hidden bridge method with the old signature that calls the new one. Generic overrides need bridge methods for the same reason.

### Explanation
Suppose `Document copy()` is overridden by `Invoice copy()`. For the JVM these are two different methods. Old callers were compiled against `copy()` returning `Document`. The compiler therefore generates a second method in `Invoice` that returns `Document` and passes the call on.

With generics, the parameter types can differ too. `Comparable<Order>` declares `compareTo(T)`, which is `compareTo(Object)` after erasure. Your `compareTo(Order)` gets a bridge `compareTo(Object)` that casts and passes the call on. This explains why a raw call with the wrong type throws a `ClassCastException` in a line you never wrote.

Where this matters in practice:

- Tools that use reflection see the method twice. Filter with `isBridge()`.
- Annotation processing in frameworks must find the original method for a bridge.
- Fluent builders use covariant returns, so that a subclass method returns the subclass type.

### Example
```java run
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Comparator;

public class Main {
    static class Document { Document copy() { return new Document(); } }
    static class Invoice extends Document {
        @Override Invoice copy() { return new Invoice(); }
        void send() { }
    }

    public static void main(String[] args) {
        new Invoice().copy().send();                 // no cast needed
        Method[] methods = Invoice.class.getDeclaredMethods();
        Arrays.sort(methods, Comparator.comparing((Method m) -> m.getName() + m.isBridge()));
        for (Method m : methods) {
            String type = m.getReturnType().getSimpleName();
            System.out.println(type + " " + m.getName() + " bridge=" + m.isBridge());
        }
    }
}
```

```text
Invoice copy bridge=false
Document copy bridge=true
void send bridge=false
```

### Remember
- The return type may become more specific in an override.
- Primitive return types must stay exactly the same.
- Bridge methods are created by the compiler, not by you.

### Common wrong answers
- "Covariant returns are overloading." The parameters are the same, so it is overriding.
- "`long` may be overridden with `int`." Primitives have no subtype relationship here. It does not compile.

### Follow-ups
- **Can parameter types be covariant as well?** No. A changed parameter type creates an overload.
- **Which JDK method benefits from covariant returns?** `clone()`. Arrays and many classes return their own type instead of `Object`.

## Can static methods be overridden in Java?
id: static-method-hiding
level: intermediate
type: tricky

### Short answer
No. A static method with the same signature in a subclass hides the method of the superclass. The compiler selects it from the declared type, not from the object. You can even call it through a `null` variable, because the object is never used.

### Explanation
Static methods belong to a class, so there is no object whose class could decide. `invokestatic` contains the class name, and the target is fixed.

The rules for hiding look like the rules for overriding, which causes confusion: the return type must fit, the access must not be narrower, and `final` prevents hiding too. But `@Override` on a hiding method does not compile, which is the best proof of the difference.

A static method cannot hide an instance method, and an instance method cannot override a static one. Both are compile errors.

For interfaces, static methods are not inherited at all. You must write `Exporter.create()`, and calling it through a class that implements `Exporter` does not compile.

### Example
```java run
public class Main {
    static class Discount {
        static String name() { return "none"; }
        String show() { return name(); }
    }
    static class VipDiscount extends Discount {
        static String name() { return "vip"; }
    }

    public static void main(String[] args) {
        Discount d = new VipDiscount();
        System.out.println(d.show());
        System.out.println(VipDiscount.name());
        Discount nothing = null;
        System.out.println(nothing.name());
    }
}
```

```text
none
vip
none
```

### Remember
- Static methods are hidden, never overridden.
- Call static methods through the class name, not through a variable.
- `@Override` shows the mistake at once.

### Common wrong answers
- "Yes, it compiles, so it is overriding." It compiles as hiding. The program above shows that no selection at run time takes place.
- "Calling a static method on null throws a NullPointerException." The reference is not used, so nothing is thrown.

### Follow-ups
- **What happens with a private method of the same name in a subclass?** It is a new, independent method. Private methods are not inherited.
- **Why are static methods hard to replace in tests?** There is no object to exchange. Pass the behavior in as an interface instead.

## What does this program print? Overloads with null and boxing
id: output-overload-resolution
level: advanced
type: output

```java
public class Main {
    static String f(Object o) { return "Object"; }
    static String f(String s) { return "String"; }
    static String f(long n) { return "long"; }
    static String f(Integer n) { return "Integer"; }
    static String f(int... n) { return "int..."; }

    public static void main(String[] args) {
        byte b = 1;
        Object text = "hello";
        System.out.println(f(5));
        System.out.println(f(b));
        System.out.println(f(text));
        System.out.println(f('a'));
        System.out.println(f(5.0));
        System.out.println(f());
    }
}
```

### Short answer
It prints `long`, `long`, `Object`, `long`, `Object` and `int...`. The compiler first tries to match without boxing, so the `int` is widened to `long`. Boxing comes second, and variable arguments come last. The variable `text` is declared as `Object`, so its real type does not matter.

### Explanation
The compiler works in three phases and stops at the first phase that finds a match:

1. Subtyping and primitive widening only.
2. Boxing and unboxing are allowed as well.
3. Methods with variable arguments are allowed as well.

`f(5)`: in phase 1, `int` fits `long`. `Integer` would need boxing, so it is not even considered. `byte` and `char` can also be widened to `long`.

`f(5.0)`: a `double` cannot be widened to `long`. In phase 2 it is boxed to `Double`, which is an `Object`.

If several methods match in the same phase, the most specific one wins. A call `f(null)` would match `Object`, `String`, `Integer` and `int...` (an array). `String` and `Integer` are not related, so the call is ambiguous and does not compile.

The reason for the phases is history. Boxing and variable arguments came in Java 5, and old code had to keep its meaning.

### Example
```java run
public class Main {
    static String f(Object o) { return "Object"; }
    static String f(String s) { return "String"; }
    static String f(long n) { return "long"; }
    static String f(Integer n) { return "Integer"; }
    static String f(int... n) { return "int..."; }

    public static void main(String[] args) {
        byte b = 1;
        Object text = "hello";
        System.out.println(f(5));
        System.out.println(f(b));
        System.out.println(f(text));
        System.out.println(f('a'));
        System.out.println(f(5.0));
        System.out.println(f());
    }
}
```

```text
long
long
Object
long
Object
int...
```

### Remember
- Widening before boxing before variable arguments.
- The declared type counts, never the content.
- Avoid overloads whose parameter types can be confused.

### Common wrong answers
- "`f(5)` prints Integer because it fits better." Boxing is tried only if nothing matches without it.
- "`f(text)` prints String." The variable is declared as `Object`.

### Follow-ups
- **Where does the JDK have this trap?** `List<Integer>.remove(int index)` and `remove(Object o)`. `list.remove(1)` removes by position.
- **How do you call the String version with null?** Cast the argument: `f((String) null)`.

## What does this program print? Field hiding and super
id: output-field-hiding
level: basic
type: output

```java
public class Main {
    static class Product {
        String name = "product";
        String getName() { return name; }
    }
    static class Book extends Product {
        String name = "book";
        @Override String getName() { return name; }
        String both() { return super.name + "/" + name + "/" + super.getName(); }
    }

    public static void main(String[] args) {
        Product p = new Book();
        System.out.println(p.name);
        System.out.println(p.getName());
        System.out.println(((Book) p).both());
    }
}
```

### Short answer
It prints `product`, then `book`, then `product/book/product`. Fields are selected by the declared type of the variable. Methods are selected by the real class of the object. A `Book` object contains both fields.

### Explanation
`p.name` is translated by the compiler into an access to the field of `Product`, because `p` is declared as `Product`. There is no run-time selection for fields.

`p.getName()` is a virtual call. The object is a `Book`, so the override runs. Inside `Book`, the simple name `name` means the field of `Book`.

`super.getName()` runs the method of `Product`, and this code was compiled inside `Product`. It reads the `Product` field, although the object is a `Book`.

Hidden fields are almost always a mistake. A typical case is a subclass that declares `private String id` again. A framework or a base method then fills one field, and the subclass reads the other one, which stays `null`.

### Example
```java run
public class Main {
    static class Product {
        String name = "product";
        String getName() { return name; }
    }
    static class Book extends Product {
        String name = "book";
        @Override String getName() { return name; }
        String both() { return super.name + "/" + name + "/" + super.getName(); }
    }

    public static void main(String[] args) {
        Product p = new Book();
        System.out.println(p.name);
        System.out.println(p.getName());
        System.out.println(((Book) p).both());
    }
}
```

```text
product
book
product/book/product
```

### Remember
- Fields are hidden, methods are overridden.
- The object has a separate place in memory for each of both fields.
- Private fields with methods avoid the problem completely.

### Common wrong answers
- "`p.name` prints book, because the object is a Book." This would be true for a method only.
- "The second declaration replaces the first field." Both exist at the same time.

### Follow-ups
- **How do you read the hidden field from outside?** Cast to the superclass: `((Product) book).name`.
- **Does Java have a warning for this?** The compiler has none by default. IDEs and static analysis tools report hidden fields.

## What does this program print? An overridden method called in a constructor
id: output-constructor-override
level: intermediate
type: output

```java
import java.util.ArrayList;
import java.util.List;

public class Main {
    static class Cart {
        Cart() { init(); }
        void init() { System.out.println("cart"); }
    }
    static class GiftCart extends Cart {
        private int limit = 3;
        private String note = null;
        private List<String> items;
        @Override void init() {
            System.out.println("limit " + limit);
            limit = 10;
            note = "gift";
            items = new ArrayList<>(List.of("card"));
        }
    }

    public static void main(String[] args) {
        GiftCart c = new GiftCart();
        System.out.println(c.limit + " " + c.note + " " + c.items);
    }
}
```

### Short answer
It prints `limit 0`, then `3 null [card]`. The constructor of `Cart` calls the overridden `init()` before the fields of `GiftCart` are initialized. After that, the initializers run and overwrite `limit` and `note`. `items` has no initializer, so its value stays.

### Explanation
The steps are:

1. All fields get default values: `0`, `null`, `null`.
2. `Cart()` calls `init()`. The call is virtual, so the version of `GiftCart` runs. It reads 0 and then sets all three fields.
3. `Cart()` ends. Now the field initializers of `GiftCart` run: `limit = 3` and `note = null`.
4. `items` has no initializer. The value from step 2 survives.

The line `note = null` shows the surprise. Many developers think that `= null` changes nothing. In fact it is a real assignment that deletes the earlier value.

There is a second danger. If the superclass constructor publishes `this`, for example by registering a listener, other threads can see the unfinished object.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static class Cart {
        Cart() { init(); }
        void init() { System.out.println("cart"); }
    }
    static class GiftCart extends Cart {
        private int limit = 3;
        private String note = null;
        private List<String> items;
        @Override void init() {
            System.out.println("limit " + limit);
            limit = 10;
            note = "gift";
            items = new ArrayList<>(List.of("card"));
        }
    }

    public static void main(String[] args) {
        GiftCart c = new GiftCart();
        System.out.println(c.limit + " " + c.note + " " + c.items);
    }
}
```

```text
limit 0
3 null [card]
```

### Remember
- An overridable method in a constructor sees default values.
- `private String note = null;` is an assignment.
- Call only `private`, `final` or `static` methods in constructors.

### Common wrong answers
- "limit 3, because the field has an initial value." The initializer runs only after the superclass constructor.
- "The superclass constructor calls its own init()." Virtual calls also work during construction.

### Follow-ups
- **What would a final field with a constant show?** `private final int limit = 3` is a compile-time constant. The compiler inserts 3 directly, so `init()` prints 3. Assigning 10 would no longer compile.
- **How would you design this instead?** Pass the values to the constructor, or use a static factory method that creates the object first and then calls `init()`.

## A subclass of HashSet counts added elements twice. What is wrong?
id: scenario-fragile-base-class
level: advanced
type: scenario

A team wants to know how many elements were ever added to a set. The class `CountingSet extends HashSet` overrides `add` and `addAll`. Both increase a counter and call `super`. After `addAll` with three elements, the counter is 6. What is the cause, and how do you repair the design?

### Short answer
`HashSet` inherits `addAll` from `AbstractCollection`, and this method calls `add` for each element. The calls are virtual and reach the overridden `add`, so every element is counted twice. The real problem is dependence on an internal detail. I would wrap a `Set` instead of extending `HashSet`.

### Explanation
A quick repair is to remove the override of `addAll`. Then the count is right, but only as long as `addAll` calls `add`. A later version may implement it in a different way for speed. Then the count is silently too low.

This is the fragile base class problem: a superclass can break subclasses without changing its public behavior. A new method in the superclass can also cause trouble. If the superclass gets another way to add elements, the subclass does not count it.

With composition, `CountingSet` holds a `Set` and implements the interface. Calls from `HashSet` to itself stay inside `HashSet` and never reach the wrapper. This also works for `TreeSet` and any other set.

One limit is good to know. The wrapped object does not know its wrapper. If it passes `this` to others, for example when it registers a listener, these calls go around the wrapper.

### Example
```java run
import java.util.AbstractSet;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    static class BrokenSet<E> extends HashSet<E> {
        int added;
        @Override public boolean add(E e) { added++; return super.add(e); }
        @Override public boolean addAll(Collection<? extends E> c) {
            added += c.size();
            return super.addAll(c);
        }
    }
    static class CountingSet<E> extends AbstractSet<E> {
        private final Set<E> target;
        int added;
        CountingSet(Set<E> target) { this.target = target; }
        @Override public boolean add(E e) { added++; return target.add(e); }
        @Override public boolean addAll(Collection<? extends E> c) {
            added += c.size();
            return target.addAll(c);
        }
        @Override public Iterator<E> iterator() { return target.iterator(); }
        @Override public int size() { return target.size(); }
    }

    public static void main(String[] args) {
        var broken = new BrokenSet<String>();
        broken.addAll(List.of("a", "b", "c"));
        var fixed = new CountingSet<String>(new TreeSet<>());
        fixed.addAll(List.of("a", "b", "c"));
        System.out.println(broken.added + " " + fixed.added + " " + fixed);
    }
}
```

```text
6 3 [a, b, c]
```

### Remember
- Calls of a superclass to its own methods are virtual too.
- Extend only classes that document how their methods use each other.
- A wrapper depends on the interface, not on the implementation.

### Common wrong answers
- "Remove the count in addAll and finish." This works today but still depends on an undocumented detail.
- "It is a bug in HashSet." `HashSet` fulfils its contract. The subclass assumed something that was never promised.

### Follow-ups
- **Why is extending AbstractSet acceptable here?** It is designed for extension and documents which methods you must implement and how the others use them.
- **How do you protect your own classes from this?** Make them `final`, or document which overridable methods are called by which others.

## A growing switch over payment types appears in ten classes. How do you improve it?
id: scenario-type-switch
level: intermediate
type: scenario

A shop supports card, invoice and wallet payments. Fees, receipts, refunds and reports each contain a `switch` over a string with the payment type. Adding a fourth type took two weeks, and one forgotten `switch` caused wrong fees. What do you change?

### Short answer
I first ask what changes more often. If new payment types are added, I put the behavior behind an interface with one class for each type. If the types are stable and new operations are added, I use a sealed interface with a `switch` over patterns. In both cases the compiler helps me to find missing cases.

### Explanation
This is known as the expression problem. Each style makes one direction easy:

| | New type | New operation |
|---|---|---|
| Method in each class | One new class | Change all classes |
| Sealed type and `switch` | Change all switches, the compiler lists them | One new method |

The actual fault in the story is the string with a silent `default` branch. Nobody notices a missing case. A `switch` expression over a sealed type (Java 21) without `default` must be complete, otherwise it does not compile.

For the migration I would go step by step. First collect the behavior in tests. Then convert the string to a type at the edge of the system, in exactly one place. Then replace one `switch` after another.

Not every operation belongs in the payment class. Fees are business logic and fit well. The layout of a PDF report does not, so a separate class with a `switch` is better there.

### Example
```java run
import java.util.List;

public class Main {
    sealed interface Payment permits Card, Invoice, Wallet { }
    record Card(int cents, boolean foreign) implements Payment { }
    record Invoice(int cents) implements Payment { }
    record Wallet(int cents) implements Payment { }

    static int fee(Payment p) {
        return switch (p) {                       // complete without default
            case Card c when c.foreign() -> c.cents() * 3 / 100;
            case Card c -> c.cents() / 100;
            case Invoice i -> 150;
            case Wallet w -> 0;
        };
    }

    public static void main(String[] args) {
        for (Payment p : List.of(new Card(10_000, true), new Card(10_000, false), new Invoice(10_000))) {
            System.out.println(fee(p));
        }
    }
}
```

```text
300
100
150
```

### Remember
- Many new types: polymorphic methods. Many new operations: sealed types and `switch`.
- Avoid `default` when you want the compiler to report missing cases.
- Convert external strings to types once, at the edge.

### Common wrong answers
- "Every switch is bad OOP." A complete `switch` over a closed set of types is safe and readable.
- "Use an abstract class with instanceof checks." This keeps the problem and only hides the strings.

### Follow-ups
- **What if other teams should add payment types?** Then the type cannot be sealed. Use an open interface and register the implementations.
- **Where does the mapping from the database column belong?** Into one factory that throws a clear exception for unknown values.

## Design an Order class that protects its own rules
id: coding-order-invariants
level: intermediate
type: coding

Write a class `Order` with these rules:

- An order starts as open. Items have a name and a positive quantity.
- Items can be added only while the order is open.
- An order can be submitted only if it has at least one item.
- No code outside the class can change the items in any other way.

Examples: submitting an empty order fails. Adding an item after `submit()` fails. Changing the list returned by `items()` fails.

### Short answer
I keep the list and the status private and offer only `addItem` and `submit`. Both check the rules first and then change the state. `items()` returns an unmodifiable copy. The item itself is a record that checks its values in the constructor.

### Explanation
The design uses two levels. `Item` can never exist with a wrong quantity, so `Order` does not have to check it again. `Order` protects the rules that concern several fields.

`List.copyOf` gives the caller a snapshot. `Collections.unmodifiableList` would give a view that still shows later changes. Both are correct, but you should choose on purpose. A shallow copy is enough here because the items are immutable.

There is no `setStatus`. A status change is always the result of a business action, so its rule has exactly one place.

Exceptions are used because breaking these rules is a programming error. If an empty cart is a normal situation for the user, the caller can check `items().isEmpty()` before.

All operations are O(1) except `items()`, which copies n elements. The class is not safe for several threads.

### Solution
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    record Item(String name, int quantity) {
        Item {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("name is missing");
            if (quantity < 1) throw new IllegalArgumentException("quantity must be positive");
        }
    }

    static final class Order {
        private enum Status { OPEN, SUBMITTED }
        private final List<Item> items = new ArrayList<>();
        private Status status = Status.OPEN;

        void addItem(String name, int quantity) {
            requireOpen();
            items.add(new Item(name, quantity));
        }
        void submit() {
            requireOpen();
            if (items.isEmpty()) throw new IllegalStateException("order is empty");
            status = Status.SUBMITTED;
        }
        List<Item> items() { return List.copyOf(items); }
        private void requireOpen() {
            if (status != Status.OPEN) throw new IllegalStateException("order is " + status);
        }
    }

    static void attempt(String what, Runnable action) {
        try {
            action.run();
            System.out.println(what + ": ok");
        } catch (RuntimeException e) {
            System.out.println(what + ": " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        Order order = new Order();
        attempt("submit empty", order::submit);
        attempt("bad quantity", () -> order.addItem("pen", 0));
        attempt("add pen", () -> order.addItem("pen", 2));
        attempt("change list", () -> order.items().clear());
        attempt("submit", order::submit);
        attempt("add late", () -> order.addItem("ink", 1));
        System.out.println(order.items());
    }
}
```

```text
submit empty: IllegalStateException order is empty
bad quantity: IllegalArgumentException quantity must be positive
add pen: ok
change list: UnsupportedOperationException null
submit: ok
add late: IllegalStateException order is SUBMITTED
[Item[name=pen, quantity=2]]
```

### Remember
- Check first, then change the state.
- Never return the internal collection.
- Method names describe actions, not fields.

### Common wrong answers
- "Private fields with getters and setters are enough." The setters let every caller break the rules.
- "Make the list final, then it cannot change." `final` fixes the reference, not the content.

### Follow-ups
- **How would you make it safe for several threads?** Guard all methods with one lock, or make `Order` immutable and return a new object for every change.
- **How does a JPA entity change this design?** JPA needs a constructor without arguments. Make it `protected` and keep the business methods.

## Add retry and logging to a payment gateway without inheritance
id: coding-gateway-decorator
level: advanced
type: coding

Given is an interface `Gateway` with the method `String charge(int cents)`. Write two wrappers:

- `Retrying` repeats a failed call up to a maximum number of attempts, then throws the last exception.
- `Logging` records each call and its result.

Both must work with every gateway and in every combination.

Example: a gateway fails twice and then succeeds. `new Logging(new Retrying(gateway, 3))` logs one call with a success. `new Retrying(new Logging(gateway), 3)` logs three calls.

### Short answer
Both classes implement `Gateway` and also contain a `Gateway`. They do their own work and pass the call on. This is the decorator pattern. With inheritance I would need a separate class for each combination and each gateway.

### Explanation
Because every wrapper is a `Gateway`, the caller does not notice how many layers exist. The order of the layers has a meaning, as the output shows. Outside, logging sees the business result. Inside, it sees every attempt.

The solution adds each attempt in a simple loop. A production version needs more care:

- Retry only errors that can disappear, such as a timeout. A rejected card will be rejected again.
- Wait longer between attempts and add a random part, so that many clients do not retry at the same moment.
- Charging money is not naturally safe to repeat. After a timeout, the first call may have succeeded. Send an idempotency key, so that the provider can recognize the repetition.

The cost is O(k) calls for k attempts and constant extra memory, apart from the log.

### Solution
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    interface Gateway { String charge(int cents); }

    record Retrying(Gateway next, int maxAttempts) implements Gateway {
        Retrying {
            if (maxAttempts < 1) throw new IllegalArgumentException("maxAttempts must be positive");
        }
        @Override public String charge(int cents) {
            for (int attempt = 1; ; attempt++) {
                try {
                    return next.charge(cents);
                } catch (IllegalStateException e) {
                    if (attempt == maxAttempts) throw e;
                }
            }
        }
    }

    record Logging(Gateway next, List<String> log) implements Gateway {
        @Override public String charge(int cents) {
            try {
                String result = next.charge(cents);
                log.add("ok");
                return result;
            } catch (RuntimeException e) {
                log.add("failed: " + e.getMessage());
                throw e;
            }
        }
    }

    static Gateway failing(int times) {
        int[] left = {times};
        return cents -> {
            if (left[0]-- > 0) throw new IllegalStateException("timeout");
            return "paid " + cents;
        };
    }

    public static void main(String[] args) {
        List<String> outside = new ArrayList<>();
        System.out.println(new Logging(new Retrying(failing(2), 3), outside).charge(500) + " " + outside);

        List<String> inside = new ArrayList<>();
        System.out.println(new Retrying(new Logging(failing(2), inside), 3).charge(500) + " " + inside);

        try {
            new Retrying(failing(5), 3).charge(500);
        } catch (IllegalStateException e) {
            System.out.println("gave up: " + e.getMessage());
        }
    }
}
```

```text
paid 500 [ok]
paid 500 [failed: timeout, failed: timeout, ok]
gave up: timeout
```

### Remember
- A decorator implements and contains the same interface.
- The order of the layers changes the behavior.
- Repeating a payment needs an idempotency key.

### Common wrong answers
- "Add the retry to an abstract base class." Then every gateway has it, and the order of features is fixed.
- "Catch Exception and always try again." This repeats permanent errors and hides programming mistakes.

### Follow-ups
- **What is the difference between a decorator and a proxy?** The structure is the same. A decorator adds a feature, while a proxy controls access, for example to a remote object.
- **How does Spring do this with annotations?** It places a proxy around the object. Calls from the object to its own methods go around the proxy, so the feature is missing there.
