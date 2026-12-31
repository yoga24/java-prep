---
title: OOP principles
day: 1
minutes: 55
summary: Explain the four OOP principles with real code, predict which method or field Java selects, and choose between inheritance, interfaces and composition.
---
## In simple words

Object-oriented programming (OOP) puts **data** and the **operations on this data** into one unit, the object. A class is the plan, and an object is one thing built from this plan.

Think of a coffee machine:

1. It has a few buttons. You do not touch the pump or the heater. The inside is protected. That is **encapsulation**.
2. You think in terms of "make an espresso", not in terms of water pressure. The unimportant details are left out. That is **abstraction**.
3. A model with a milk system is a coffee machine with one more ability. It takes over everything else. That is **inheritance**.
4. The same button "start" does something different on each model. That is **polymorphism**.

These four ideas have one common goal: you can change one part of a program without breaking the others.

## In detail

### Encapsulation

An object protects its own state. Fields are `private`, and every change goes through a method that checks the rules. A rule that must always be true, such as "the balance is never negative", is called an **invariant**.

Getters and setters for every field are not encapsulation. With `setBalance`, every caller can still break the rule. Offer operations such as `withdraw(amount)` instead.

Java has four access levels, from narrow to wide:

| Modifier | Same class | Same package | Subclass in another package | Everywhere |
|---|---|---|---|---|
| `private` | Yes | No | No | No |
| none (package-private) | Yes | Yes | No | No |
| `protected` | Yes | Yes | Yes | No |
| `public` | Yes | Yes | Yes | Yes, if the module exports the package |

### Abstraction

Abstraction shows **what** something does and hides **how**. A `PaymentGateway` interface with one method `charge` is an abstraction. The caller does not know whether a card network or a test double is behind it.

### Inheritance

`class CardPayment extends Payment` means two things at once: the subclass gets the code of the superclass, and it can be used wherever the superclass is expected. A class has exactly one direct superclass, but it can implement many interfaces.

```diagram tree Payment types
Payment (abstract class)
  CardPayment
    CreditCardPayment
    DebitCardPayment
  BankTransfer
```

### Polymorphism

One call can have different behavior. Java has two forms, and interviewers like to test the difference:

| | Overloading | Overriding |
|---|---|---|
| Meaning | Same name, different parameters | Same signature in a subclass |
| Chosen by | Compiler, from the declared types | JVM, from the real class of the object |
| Return type | Free | Same or a subtype |
| Works for static methods | Yes | No, they are hidden |

### Coupling and cohesion

**Coupling** describes how much one class depends on another. **Cohesion** describes how well the parts of one class belong together. Good design has low coupling and high cohesion. The four principles are tools to reach this, not goals of their own.

## Internal working

### How a method call finds its code

The work is shared between the compiler and the JVM:

```diagram flow From a call to the code that runs
payment.fee() -> compiler: choose the signature from the declared type -> JVM: read the real class of the object -> look up the method in that class -> run it
```

The compiler writes a bytecode instruction that names the method and its signature. The most common ones are:

| Instruction | Used for | Selected at run time |
|---|---|---|
| `invokevirtual` | Normal instance methods | Yes |
| `invokeinterface` | Calls through an interface type | Yes |
| `invokespecial` | Constructors and `super.method()` | No |
| `invokestatic` | Static methods | No |

HotSpot, the JVM in the JDK, keeps a **method table** (vtable) for each class. A subclass copies the table of its superclass and replaces the positions of the methods it overrides. A virtual call reads the class of the object and then one position in the table.

```diagram cells Method tables: a subclass replaces only what it overrides
position | 0: toString | 1: fee | 2: receipt
Payment | Object.toString | Payment.fee | Payment.receipt
CardPayment | Object.toString | *CardPayment.fee* | Payment.receipt
```

This is often even cheaper in practice. If the JIT compiler sees that only one implementation is loaded or used at a call, it can insert the method body directly. It adds a check or goes back to slower code when a new class breaks this assumption.

### Fields and static methods do not take part

Only instance methods are selected by the real class. For **fields** and **static methods**, the compiler decides from the declared type. If a subclass declares a field or a static method with the same name, it **hides** the one of the superclass. Both exist.

### The order of initialization

When `new Child()` runs for the first time, the steps are:

1. Static fields and static blocks of the parent, in text order. Once for each class loader.
2. Static fields and static blocks of the child.
3. Instance fields and instance blocks of the parent, then the parent's constructor body.
4. Instance fields and instance blocks of the child, then the child's constructor body.

Between steps 3 and 4, the child's fields still have their default values: `0`, `false` or `null`. If the parent's constructor calls a method that the child overrides, the child's method sees these empty fields.

Since Java 25, a constructor may contain statements before `super(...)`. They may check arguments and set fields of the class, but not read the unfinished object.

## Real-world examples

- **JDBC.** Your code uses `Connection` and `PreparedStatement`, which are interfaces. The driver of each database supplies the classes. This is abstraction and polymorphism together.
- **`InputStream`.** `FileInputStream` reads a file, `BufferedInputStream` wraps any other stream and adds a buffer. The wrapping is composition: streams can be combined freely.
- **`AbstractList`.** You implement `get` and `size`, and receive iteration, `equals` and `indexOf`. This is inheritance used well, because the class was designed and documented for it.
- **Proxies in frameworks.** Spring can create a subclass of your class at run time to start a transaction before your method. This depends on overriding, so it cannot work for `final` or `private` methods.

## Code walkthrough

The program shows overriding, field hiding, overloading and static hiding in one place.

```java run
public class Main {
    static class Payment {
        String label = "payment";
        static String channel() { return "any"; }
        double fee() { return 1.0; }
        String receipt() { return label + " fee " + fee(); }
    }

    static class CardPayment extends Payment {
        String label = "card";
        static String channel() { return "terminal"; }
        @Override double fee() { return 2.5; }
    }

    static String route(Payment p) { return "general queue"; }
    static String route(CardPayment p) { return "card queue"; }

    public static void main(String[] args) {
        Payment p = new CardPayment();
        System.out.println(p.fee());
        System.out.println(p.label);
        System.out.println(((CardPayment) p).label);
        System.out.println(p.receipt());
        System.out.println(route(p));
        System.out.println(Payment.channel() + " " + CardPayment.channel());
    }
}
```

```text
2.5
payment
card
payment fee 2.5
general queue
any terminal
```

1. The variable `p` has the declared type `Payment`, but the object is a `CardPayment`.
2. `p.fee()` is an instance method. The JVM uses the real class and returns 2.5.
3. `p.label` is a field. The compiler uses the declared type, so it reads the field of `Payment`.
4. After the cast, the declared type is `CardPayment`, and the other field is read. The object contains both fields.
5. `receipt()` was written in `Payment`. Its `label` is therefore the field of `Payment`. But its call to `fee()` is virtual and reaches `CardPayment`.
6. `route(p)` is overloaded. The compiler selects the version for `Payment`, because it only knows the declared type.
7. Static methods belong to their class. Nothing is overridden here.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| Rules about data live in one place | Many small classes can make the flow hard to follow |
| New implementations can be added without touching callers | Deep class hierarchies are hard to change |
| Parts can be replaced in tests | A wrong abstraction costs more than repeated code |
| The code can use the words of the business | Objects with changing state are difficult with several threads |

OOP is not the only good style. In modern Java, many teams use records for plain data, small functions for calculations, and classes with behavior where an invariant must be protected.

## Comparison

| | Interface | Abstract class | Concrete class |
|---|---|---|---|
| Can be instantiated | No | No | Yes |
| Instance fields | No, only constants | Yes | Yes |
| Constructor | No | Yes | Yes |
| Methods with a body | `default`, `static` (Java 8), `private` (Java 9) | Yes | Yes |
| How many can a class use | Many | One | One |
| Use it for | A role or an ability | Shared state and a fixed procedure | A complete thing |

| | Inheritance | Composition |
|---|---|---|
| Relationship | "is a" | "has a" |
| Fixed | When the code is compiled | Can be chosen at run time |
| Access to details | Subclass depends on how the superclass works | Only the public methods are used |
| Combining features | One superclass only | Any number of parts |
| Cost | Little code | Some methods that only pass the call on |

## Common mistakes

- **Getters that return internal lists.** The caller can then change the object without any check. Return `List.copyOf(items)` or an unmodifiable view.
- **Inheriting only to reuse code.** A class `OrderList extends ArrayList<Order>` offers dozens of public methods that nobody wanted.
- **Forgetting `@Override`.** `equals(Order other)` is an overload and not an override. Collections never call it. With `@Override`, the compiler reports the mistake.
- **Calling overridable methods in a constructor.** The subclass method runs before the fields of the subclass are set.
- **Expecting fields to be polymorphic.** `parent.name` always reads the field of the declared type.
- **Creating an interface for every class.** An interface with one implementation and no boundary behind it only adds a file.

## Best practices

1. Make fields `private` and, if possible, `final`.
2. Check arguments in the constructor, so that an invalid object can never exist.
3. Name methods after business actions: `cancel()`, not `setStatus(CANCELLED)`.
4. Prefer composition. Use inheritance only for a true "is a" relationship inside code that you control.
5. Make classes `final` or `sealed` unless they are designed for extension.
6. Always write `@Override`.
7. Declare variables, parameters and return types with the most general type that is sufficient, such as `List`.
8. Use records for data without hidden state.

## Production scenarios

### A NullPointerException inside a constructor

After an update of a base class, some subclasses fail with a `NullPointerException` at startup, although their field has an initial value. The stack trace shows the subclass method below the constructor of the superclass.

- **Cause:** the base constructor now calls a method that subclasses override. The fields of the subclass are not set yet.
- **Fix:** do not call overridable methods in constructors. Pass the needed value to `super(...)`, or do the work in a separate step after construction.

### An order changes after it was approved

An audit finds approved orders with items that nobody approved. `order.getItems()` returns the internal `ArrayList`, and a price calculation adds a gift item to this list. Return an unmodifiable copy and add an `addItem` method that refuses changes after approval.

### A library update changes totals

Your class extends a class of a library and overrides `add` and `addAll` to count calls. After an update, the library's `addAll` no longer calls `add` internally, and the count is wrong. Your class depended on a detail that was never promised. Wrap the library class and implement only its interface.

## Quick revision

- Encapsulation protects invariants. Abstraction hides how something works.
- Overloading: compiler, declared types. Overriding: JVM, real class.
- Fields, static methods and private methods are never overridden.
- An overriding method may return a subtype, may widen access, and may not throw new checked exceptions.
- Initialization: parent static, child static, parent instance and constructor, child instance and constructor.
- Interface: a role, many for each class, no instance state. Abstract class: shared state, only one.
- Prefer "has a" over "is a" when you only want to reuse code.
- Low coupling, high cohesion.
