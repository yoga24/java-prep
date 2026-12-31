---
title: SOLID principles
day: 1
minutes: 50
summary: Explain each SOLID principle with a violation and its repair, define subtyping with contracts, and recognize when a principle is applied too much.
---
## In simple words

SOLID is a list of five design principles. They help you to write classes that are easy to change.

| Letter | Name | In one sentence |
|---|---|---|
| S | Single Responsibility | A class should have one reason to change |
| O | Open/Closed | Add behavior with new code, not by changing tested code |
| L | Liskov Substitution | A subtype must work wherever its supertype is expected |
| I | Interface Segregation | Nobody should depend on methods they do not use |
| D | Dependency Inversion | Business rules should not depend on technical details |

Think of a kitchen in a restaurant. The cook does not also write the bills (S). A new dish gets a new recipe card, and the old cards stay as they are (O). A replacement cook must accept the same orders and deliver the same quality (L). The waiter gets the menu, not the list of suppliers (I). The recipe says "an oven", not one model with a serial number (D).

The principles are not laws. They are questions you ask when a change hurts.

## In detail

### Single Responsibility Principle

A responsibility is a **reason to change**, and reasons come from people. If the accounting team and the database team both ask for changes in the same class, it has two responsibilities. The number of methods is not important.

### Open/Closed Principle

Code should be open for extension but closed for modification. In practice, a kind of change that you expect often should need only a new class or a new entry in a table. You cannot be open for every change. You choose the direction in which the code is flexible.

### Liskov Substitution Principle

A subtype must keep the promises of its supertype. These promises are the **contract**:

- **Preconditions**, what a method demands from the caller, must not become stronger.
- **Postconditions**, what a method guarantees, must not become weaker.
- **Invariants**, what is always true, must stay true.
- **History:** a subtype must not allow state changes that the supertype excludes.

The compiler checks types, not promises. A program can compile and still break this principle.

### Interface Segregation Principle

Large interfaces force clients to depend on things they do not need, and force implementers to write methods that make no sense for them. Design interfaces from the view of the caller. Several small roles are better than one large list of everything a class can do.

### Dependency Inversion Principle

High-level code contains the business rules. Low-level code talks to databases, files and networks. Both should depend on abstractions, and the abstraction belongs to the high-level side.

Dependency **inversion** is the design principle. Dependency **injection** is a technique: an object receives its helpers instead of creating them. A framework such as Spring is a tool for injection. You can use injection without inversion, for example when you inject a concrete `MySqlOrderDao`.

## Internal working

### How a dependency is inverted

Without the principle, the business class knows the technical class:

```diagram flow Before: the business rule depends on a detail
OrderService -> MySqlOrderDao -> database
```

After the change, the business code owns an interface, and the technical class implements it:

```diagram layers After: the source code dependency points upward
Business: OrderService uses the interface OrderRepository
Interface: OrderRepository, in the same package as OrderService
Technical: JdbcOrderRepository implements OrderRepository
Start: Main creates both and connects them
```

At run time, the call still goes from the service to the database. Only the dependency in the **source code** has changed its direction. This is what "inversion" means. The business package can now be compiled and tested without any database class.

Something must still create the concrete classes. This place is called the composition root. It is the `main` method or the container of a framework.

### How contracts can be checked

A useful picture: the supertype publishes a contract, and a subtype may only make it more pleasant for the caller.

```diagram cells What a subtype may do with the contract
part of the contract | allowed | not allowed
accepted input | accept more | *accept less*
guaranteed result | promise more | *promise less*
checked exceptions | fewer or narrower | *new ones*
```

Java enforces some parts with the rules for overriding: the return type may only be narrower, and checked exceptions may only be fewer. For the rest you can write **contract tests**. An abstract test class describes the promises of the interface, and each implementation runs the same tests.

### How the principles work together

They are not five separate topics. Small interfaces (I) make it easier to keep every promise (L). Reliable subtypes (L) make extension by new classes possible (O). Extension needs a place that depends on an abstraction (D). And a class with one subject (S) has small interfaces almost automatically.

## Real-world examples

- **`Comparator` (O).** `List.sort` is never changed when you need a new order. You pass a new comparator.
- **JDBC drivers (D).** Applications depend on the interfaces in `java.sql`. The driver of the database implements them.
- **`AutoCloseable` (I).** It has one method. Files, database connections and sockets from many libraries can all be used in `try` with resources.
- **`java.util.Stack` (L).** It extends `Vector`, so a stack accepts `add(0, x)`. The promise "last in, first out" can be broken by any caller.
- **Servlet filters (S and O).** Logging, compression and access checks are separate classes. You add one without changing the others.

## Code walkthrough

The program calculates an order total. New discounts can be added, and the notification can be replaced in a test.

```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    record Order(String customer, int cents, boolean firstOrder) { }

    interface Discount { int amount(Order order); }              // small role
    interface Notifier { void send(String customer, String text); }

    static final class Checkout {                                // business rule only
        private final List<Discount> discounts;
        private final Notifier notifier;

        Checkout(List<Discount> discounts, Notifier notifier) {
            this.discounts = List.copyOf(discounts);
            this.notifier = notifier;
        }
        int complete(Order order) {
            int best = discounts.stream().mapToInt(d -> d.amount(order)).max().orElse(0);
            int total = Math.max(0, order.cents() - best);
            notifier.send(order.customer(), "total " + total);
            return total;
        }
    }

    public static void main(String[] args) {
        Discount welcome = o -> o.firstOrder() ? 500 : 0;
        Discount large = o -> o.cents() >= 10_000 ? o.cents() / 10 : 0;
        List<String> sent = new ArrayList<>();

        Checkout checkout = new Checkout(List.of(welcome, large), (c, t) -> sent.add(c + ": " + t));
        System.out.println(checkout.complete(new Order("Mia", 3_000, true)));
        System.out.println(checkout.complete(new Order("Tom", 20_000, true)));
        System.out.println(sent);
    }
}
```

```text
2500
18000
[Mia: total 2500, Tom: total 18000]
```

1. `Checkout` has one subject: the rule that the best discount counts. It does not know how a message is sent.
2. A new discount is a new object in the list. `Checkout` stays unchanged.
3. Every `Discount` promises to return an amount that is not negative. An implementation that returns -1 for "not possible" would break the contract.
4. Both interfaces have one method, so a lambda can implement them.
5. `Checkout` receives its helpers in the constructor. The `main` method is the composition root that connects the parts.
6. The list `sent` replaces a real mail server. This is why the code is easy to test.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| A change touches few files | More files and more names to learn |
| Business rules can be tested without infrastructure | The way through the code is harder to follow with many interfaces |
| Teams can work on different parts at the same time | Wrong abstractions are expensive to remove |
| Technical parts can be replaced | Flexibility that is never used still costs time |

The benefit depends on change. A script that runs once does not need these principles. The core of a billing system that lives for fifteen years does.

## Comparison

| Principle | Typical sign of a violation | Typical repair |
|---|---|---|
| Single Responsibility | Different teams change the same class | Split by reason to change |
| Open/Closed | Each new variant changes the same `if` chain | Strategy, a table of functions, or a sealed type |
| Liskov Substitution | `instanceof` checks and `UnsupportedOperationException` | Weaker supertype, or composition |
| Interface Segregation | Empty methods in implementing classes | Split the interface into roles |
| Dependency Inversion | `new SmtpClient()` inside a business class | Interface owned by the business, injected from outside |

| | Dependency inversion | Dependency injection | Inversion of control |
|---|---|---|---|
| What it is | A design principle | A technique | A general idea |
| Says | Depend on abstractions owned by the business | Receive helpers from outside | A framework calls your code |
| Example | `OrderRepository` in the business package | A constructor parameter | A servlet container calls `doGet` |

## Common mistakes

- **"One class, one method."** This is a wrong reading of the first principle and scatters related code.
- **An interface for every class.** `UserService` and `UserServiceImpl` with one implementation, one user and no boundary add no flexibility.
- **Interfaces that repeat the technology.** `OrderRepository.findBySql(String sql)` is an interface, but it still ties the business code to SQL.
- **Throwing `UnsupportedOperationException`** in a subtype, although the supertype never mentions this possibility.
- **Preparing for changes that nobody has asked for.** The guess is often wrong, and the wrong abstraction is then in the way.
- **Confusing a framework with the principle.** `@Autowired` on a concrete class is injection, not inversion.

## Best practices

1. Start simple. Introduce an abstraction when the second or third real variant appears.
2. Put abstractions at boundaries first: database, network, clock, external services.
3. Name an interface after the role for the caller, such as `PriceSource`, not after the technology.
4. Write down promises that types cannot express, and test them for all implementations.
5. Prefer constructor injection. The object is complete after creation, and its fields can be `final`.
6. Look at the version history. Files that often change together or for different reasons show where to cut.
7. Prefer `final` or `sealed` types, so that subtypes are a decision and not an accident.

## Production scenarios

### A new payment provider breaks refunds

A new class implements `PaymentProvider`. Its method `refund` throws `UnsupportedOperationException`, because the provider has no refunds. At night, a batch job stops at the first such payment and leaves the rest unprocessed.

- **Cause:** the interface promised that every provider can refund. The new class broke this promise.
- **Fix:** split the role. `Refundable` is a separate interface, and the batch job asks for it explicitly. Payments without it go to a list for manual work.

### Tests take 40 minutes and fail at random

Every test of the pricing rules starts a database, because `PricingService` creates its own connection. The rules themselves are pure calculations. Move them into a class without technical dependencies, and pass in the data. Most tests then need no database, and a few integration tests cover the rest.

### A small change needs eleven files

A new field for an address passes through a controller, three mappers, four interfaces and their implementations. Each layer only copies the data. Here the principles were applied without a reason. Remove the layers that make no decision, and keep the boundaries that protect something.

## Quick revision

- S: one reason to change, seen from the people who ask for changes.
- O: new behavior through new code in the direction you expect to change.
- L: do not demand more, do not promise less, keep invariants and history.
- I: small interfaces, designed for the caller.
- D: details depend on business abstractions. The business owns the interface.
- Injection is a technique, inversion is a design principle.
- The compiler checks signatures. Contract tests check promises.
- An abstraction without a real second use or a real boundary is a cost.
