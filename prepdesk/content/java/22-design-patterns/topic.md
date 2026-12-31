---
title: Design patterns
day: X1
minutes: 60
summary: Choose the right pattern for a design problem, write it in modern Java, recognize it in the JDK and Spring, and say when plain code is better.
---
## In simple words

A design pattern is a **known solution to a design problem that appears again and again**. It is not a library and not code to copy. It is an idea with a name.

Think of building a house. "A room with a second door to the garden" is an idea that many architects use. Each house builds it differently, but the name is enough for two architects to understand each other.

Software teams use names in the same way. If a colleague says "put a decorator around the payment client", you know that:

1. there will be a new class with the same interface as the client,
2. the new class holds the original client inside,
3. it adds something, such as logging, and then calls the original.

One word replaced three sentences. This shared language is a large part of the value. The other part is that the known advantages and problems of a pattern come with its name.

## In detail

The classic patterns form three groups. Each group answers a different question.

| Group | Question | Patterns in this lesson |
|---|---|---|
| Creational | How are objects created? | Singleton, Factory Method, Abstract Factory, Builder, Prototype |
| Structural | How are objects put together? | Adapter, Decorator, Proxy, Facade, Composite |
| Behavioral | How do objects work together? | Strategy, Observer, Template Method, Chain of Responsibility, Command, State, Visitor |

### Creational patterns

- **Singleton:** one instance of a class, with one place to get it. In Java, an enum with one constant or a static holder class is the safe way.
- **Factory Method:** a method that subclasses override to decide which object is created.
- **Abstract Factory:** an object that creates a **family** of matching objects, for example a client and a signature checker for one payment provider.
- **Builder:** collects many values step by step, checks them, and then creates one finished object.
- **Prototype:** creates a new object by copying an existing one.

### Structural patterns

- **Adapter:** makes an existing class fit an interface that it does not implement.
- **Decorator:** same interface, more behavior. Several decorators can be put around each other.
- **Proxy:** same interface, but it controls access: later creation, permission checks, remote calls, transactions.
- **Facade:** one simple entry point in front of several complicated classes.
- **Composite:** a group is used exactly like a single item, for example a bundle of products that also has a price.

### Behavioral patterns

- **Strategy:** the algorithm is an object that you can exchange.
- **Observer:** one object reports events, and any number of listeners react.
- **Template Method:** a base class fixes the order of the steps, and subclasses fill in some steps.
- **Chain of Responsibility:** a request passes through a row of handlers. Each can handle it, change it, stop it or pass it on.
- **Command:** an action is stored as an object, so that you can queue it, log it or undo it.
- **State:** an object behaves differently in each state, and the states control which change is allowed.
- **Visitor:** adds a new operation to a fixed set of types without changing them.

## Internal working

Most patterns use only two mechanisms of the language: **composition** (an object holds another object) and **dynamic dispatch** (the class of the object decides at run time which method runs).

### One call through two decorators

Each decorator implements the interface and holds the next object. The caller sees only the interface.

```diagram flow A call passes through the wrappers and comes back
checkout -> metrics decorator -> retry decorator -> card gateway -> payment provider
```

The outer object runs first before the call, and last after it. The order is part of the behavior. With metrics outside, one measurement contains all attempts. With metrics inside, each attempt is measured alone.

### How a dynamic proxy works

Spring and many other frameworks create proxies at run time. The JDK can do this for interfaces with `java.lang.reflect.Proxy`: it generates a class that sends every method call to one `InvocationHandler`. For classes without an interface, libraries generate a subclass. This is why such a proxy cannot intercept a `final` method.

```diagram layers What a caller of a Spring service really holds
Caller: has a reference to the proxy, not to the service
Proxy: starts the transaction, calls the service, then commits or rolls back
Service object: your code. Calls on `this` stay here and never reach the proxy
```

### Lambdas replace small classes

A pattern whose interface has **one** method no longer needs a class for each variant. Strategy, Command, Factory and Observer often shrink to a lambda or a method reference:

```java
Map<String, UnaryOperator<BigDecimal>> discounts = Map.of(
        "NONE", price -> price,
        "SUMMER", price -> price.multiply(new BigDecimal("0.90")));
Supplier<List<String>> factory = ArrayList::new;
Runnable command = () -> System.out.println("send invoice");
```

The pattern is still there. Only the ceremony is gone. Use a named class when the variant has state, needs several methods, or deserves its own test.

### Which pattern for which change?

A pattern helps when one thing changes often and the rest does not. First find what changes:

```diagram tree What changes in your design?
What changes?
  The algorithm
    Strategy: the caller selects it
    Template Method: a subclass selects it
  The behavior around a call
    Decorator: adds a feature
    Proxy: controls access
  The set of operations on fixed types
    Visitor, or a sealed interface with switch
  The number of receivers of an event
    Observer
  The interface of a foreign class
    Adapter
```

## Real-world examples

- **Payment methods (Strategy).** Card, invoice and wallet have the same interface. The checkout looks up the right one by a key.
- **A provider's library (Adapter).** Your code depends on your own `PaymentGateway`. One adapter class translates to the provider's types. When you change the provider, you change one class.
- **Request handling (Chain of Responsibility).** Authentication, rate limits and logging are filters. Each filter calls the next one, or stops the request.
- **Product bundles (Composite).** A bundle contains products and other bundles. `price()` works on both.
- **Order events (Observer).** When an order is paid, the warehouse, the invoice and the email module react. The order module does not know them.
- **In the JDK.** `Comparator` is a strategy, `BufferedReader` a decorator, `InputStreamReader` an adapter from bytes to characters, `HttpRequest.newBuilder()` a builder, and `Files.walkFileTree` uses a visitor.

## Code walkthrough

A small checkout uses three patterns together: Strategy for the price, Decorator for logging and Observer for events.

```java run
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongUnaryOperator;

public class Main {
    interface PaymentGateway { String pay(String orderId, long cents); }

    static final class CardGateway implements PaymentGateway {
        @Override public String pay(String orderId, long cents) { return "card-" + orderId + "-" + cents; }
    }

    static final class LoggingGateway implements PaymentGateway {
        private final PaymentGateway next;
        LoggingGateway(PaymentGateway next) { this.next = next; }
        @Override public String pay(String orderId, long cents) {
            System.out.println("before " + orderId);
            String receipt = next.pay(orderId, cents);
            System.out.println("after " + receipt);
            return receipt;
        }
    }

    static final class Checkout {
        private final LongUnaryOperator discount;
        private final PaymentGateway gateway;
        private final List<Consumer<String>> listeners = new ArrayList<>();

        Checkout(LongUnaryOperator discount, PaymentGateway gateway) {
            this.discount = discount;
            this.gateway = gateway;
        }
        void onPaid(Consumer<String> listener) { listeners.add(listener); }
        void checkout(String orderId, long cents) {
            String receipt = gateway.pay(orderId, discount.applyAsLong(cents));
            listeners.forEach(l -> l.accept(receipt));
        }
    }

    public static void main(String[] args) {
        LongUnaryOperator tenPercentOff = cents -> cents * 90 / 100;
        Checkout shop = new Checkout(tenPercentOff, new LoggingGateway(new CardGateway()));
        shop.onPaid(r -> System.out.println("invoice for " + r));
        shop.onPaid(r -> System.out.println("ship " + r));
        shop.checkout("A7", 2000);
    }
}
```

```text
before A7
after card-A7-1800
invoice for card-A7-1800
ship card-A7-1800
```

1. `discount` is a **Strategy**. It has one method, so a lambda is enough.
2. `LoggingGateway` is a **Decorator**. It implements `PaymentGateway` and holds another one.
3. `Checkout` knows only the interface. It cannot tell whether logging is switched on.
4. `onPaid` registers an **Observer**. `Checkout` does not know what an invoice is.
5. The main method connects the parts. This place is often called the composition root. In a Spring application, the container does this work.
6. For a test, you give `Checkout` a gateway that only records its calls. No mocking tool is needed.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| A shared language for reviews and design talks | More classes and more jumps while reading |
| Known solutions with known side effects | Easy to use without a real need |
| Changes often stay in one new class | A wrong abstraction is harder to remove than a repeated line |
| Parts can be tested alone | Wrappers and events make the real flow harder to follow in a debugger |

The cost is real. An interface with one implementation, a factory for it and a builder for two fields add nothing for the reader. A pattern pays only when the change it prepares for really happens.

## Comparison

Four structural patterns look almost the same in code: one object holds another. Their **purpose** is different.

| | Adapter | Decorator | Proxy | Facade |
|---|---|---|---|---|
| Interface | Changes it | Keeps it | Keeps it | Creates a new, simpler one |
| Purpose | Make things fit | Add behavior | Control access | Hide complexity |
| Objects inside | One | One, and often several layers | One, sometimes created later | Several |
| Who connects it | The developer | The caller, who selects the layers | Often a framework | The developer |
| Example | `InputStreamReader` | `BufferedInputStream` | Spring `@Transactional` | An `OrderFacade` over stock, payment and shipping |

Three behavioral patterns are also mixed up often:

| | Strategy | State | Template Method |
|---|---|---|---|
| Built with | Composition | Composition | Inheritance |
| Who selects | The caller or configuration | The current state itself | The subclass, at compile time |
| Do variants know each other? | No | Often, they name the next state | No |
| Change at run time | Yes | Yes, this is its purpose | No |

## Common mistakes

- **Starting with the pattern.** "We need an abstract factory" is not a requirement. Start with the change that hurts.
- **Singletons that hold changing state.** Every class can change them, tests influence each other, and access from several threads needs protection.
- **Double-checked locking without `volatile`.** Another thread may then see an object that is not completely built.
- **Observers that are never removed.** A long-living publisher keeps all listeners in memory.
- **A decorator that forgets a method.** If the interface has ten methods, each must call the inner object. A default method in the interface can hide the missing one.
- **Calling a Spring proxy method through `this`.** The call does not pass the proxy, so the annotation has no effect.
- **A visitor for types that change often.** Each new type forces a change in every visitor.

## Best practices

1. Write the simple version first. Introduce the pattern at the second or third real variant.
2. Prefer composition to inheritance. Strategy is usually easier to test than Template Method.
3. Use a lambda when a role has one method and no state.
4. Let dependency injection manage single instances instead of writing `getInstance()`.
5. Name classes after their job in the business: `InvoicePayment`, not `PaymentStrategyImpl2`.
6. Use a sealed interface with a pattern `switch` instead of a visitor when you own all the types and use Java 21 or newer.
7. Keep decorators small, with one task each, and decide their order in one place.
8. Use records and `List.copyOf` instead of the Prototype pattern where possible. Immutable objects need no copies.

## Production scenarios

### Payments are charged twice

A retry decorator was put around the payment client. A timeout happened **after** the provider had taken the money, and the decorator sent the payment again.

- **Cause:** the decorator repeats an operation that is not idempotent. The pattern is correct, but the use is not.
- **Fix:** create an idempotency key **outside** the retry layer, so that each attempt sends the same key and the provider can detect the repetition.

### Memory grows with every login

Each user session registers a listener at a static event bus, and nobody removes it. The heap dump shows a list of listeners that holds old sessions.

- **Fix:** remove the listener when the session ends. Let `subscribe` return a handle that implements `AutoCloseable`, so that forgetting it is easier to see in a review.

### One slow listener stops the checkout

An email listener waits 20 seconds for a mail server. The events are delivered in the thread of the caller, so the customer waits too. Move slow work out of the request: a queue, or an outbox table if the event must not be lost. Also catch exceptions for each listener, so that one failure does not stop the others.

## Quick revision

- Creational: how to create. Structural: how to combine. Behavioral: how to work together.
- Singleton: enum or holder class. Better: one object managed by the container.
- Factory Method creates one product by overriding. Abstract Factory creates a family.
- Adapter changes the interface, Decorator adds, Proxy controls, Facade simplifies.
- Strategy: the caller selects. State: the object changes itself. Template Method: the subclass fills in steps.
- Visitor makes new operations easy and new types hard. A sealed type with `switch` has the same balance with less code.
- One method in the interface: a lambda is often enough.
- Spring proxies do not see calls through `this`.
- No pattern without a change that needs it.
