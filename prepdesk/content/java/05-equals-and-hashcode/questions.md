## Which rules must an equals method follow?
id: equals-contract
level: basic
type: concept

### Short answer
`equals` must be reflexive, symmetric, transitive and consistent, and it must return `false` for `null`. In plain words: an object equals itself, both sides agree, equality passes on through a chain, and the answer does not change without a reason. Collections rely on these rules, so breaking one gives results that nobody can explain.

### Explanation
Connect each rule with something that breaks:

- **Reflexive.** If an object is not equal to itself, a list may contain it and still say that it does not. In practice this happens with fields of type `double` that hold `NaN` and are compared with `==`.
- **Symmetric.** `list.contains(x)` calls `equals` on one of the two objects. Which one is a detail of the implementation. If both sides do not agree, the result depends on that detail.
- **Transitive.** This breaks when a subclass adds a field and tries to stay equal to its parent class. It also breaks with tolerant comparisons such as "differs by less than 0.01".
- **Consistent.** The result must not depend on things outside the object, such as the network or the clock.
- **Null.** `x.equals(null)` returns `false`. It must not throw. `instanceof` handles this without a separate check.

The contract is written in the documentation of `Object`. The compiler does not check it, so only tests can find a violation.

### Example
```java run
public class Main {
    record Price(double value) {
        // Wrong: tolerant equality is not transitive.
        boolean almostEquals(Price other) { return Math.abs(value - other.value) < 0.01; }
    }

    public static void main(String[] args) {
        Price a = new Price(1.000), b = new Price(1.006), c = new Price(1.012);
        System.out.println(a.almostEquals(b));
        System.out.println(b.almostEquals(c));
        System.out.println(a.almostEquals(c));
    }
}
```
```text
true
true
false
```

### Remember
- Five rules: reflexive, symmetric, transitive, consistent, `null` gives `false`.
- Tolerance does not belong in `equals`. Give it a method of its own.
- Collections do not check the rules. They only behave strangely.

### Common wrong answers
- "equals should throw a NullPointerException for null." It must return `false`.
- "Objects with the same hash code are equal." That is not part of the contract and is not true.

### Follow-ups
- **Which rule is broken most often?** Symmetry and transitivity, nearly always through inheritance or by accepting other types.
- **How do you test the contract?** With a library such as EqualsVerifier, which creates many variants of the class and checks all rules.

## What is the difference between == and equals()?
id: identity-vs-equality
level: basic
type: concept

### Short answer
`==` compares two primitive values, or for objects it checks whether both references point to the same object. `equals()` is a method that a class can override to compare the meaning. If a class does not override it, `equals()` gives the same answer as `==`.

### Explanation
For primitives there is only `==`. For objects you choose:

- **Meaning:** `equals()` for texts, numbers in wrapper objects, dates, records and collections.
- **Identity:** `==` for enums, for `null` checks and for the rare case that you really need the same object.

The dangerous part is that `==` often seems to work. Text literals come from the string pool, so two equal literals are the same object. `Integer.valueOf` caches values from -128 to 127, so small numbers are the same object too. A test with small values passes, and production fails with order number 1,000.

Not every class should override `equals`. A service, a thread or a socket is only equal to itself. Overriding makes sense for values, where nobody cares which copy you hold.

When one side may be `null`, use `Objects.equals(a, b)`. For a comparison with a constant, `"PAID".equals(status)` is also safe.

### Example
```java run
import java.util.Objects;

public class Main {
    public static void main(String[] args) {
        Integer a = 127, b = 127, c = 1000, d = 1000;
        System.out.println((a == b) + " " + (c == d) + " " + c.equals(d));

        String typed = new String("PAID");
        System.out.println((typed == "PAID") + " " + "PAID".equals(typed));

        String missing = null;
        System.out.println(Objects.equals(missing, "PAID") + " " + Objects.equals(missing, null));
    }
}
```
```text
true false true
false true
false true
```

### Remember
- `==`: same object. `equals`: same meaning.
- Small `Integer` values and literals hide the mistake.
- `Objects.equals` accepts `null` on both sides.

### Common wrong answers
- "equals always compares the content." Only if the class overrides it. Arrays and `StringBuilder` do not.
- "== compares hash codes." It compares references and never calls a method.

### Follow-ups
- **Why is == right for enums?** Each constant exists once in a class loader. In addition, `==` is safe for `null` and the compiler checks the types.
- **Does `1000 == integerObject` work?** Yes. If one side is a primitive number, the object is unboxed and the values are compared.

## How do you write equals and hashCode correctly?
id: recipe
level: basic
type: concept

### Short answer
In `equals` I check the type with `instanceof`, which also excludes `null`, and then compare every field that belongs to the identity. In `hashCode` I combine the same fields. Both methods get `@Override`. For a plain value I use a record, because the compiler then writes both methods.

### Explanation
Go through the steps aloud:

1. `if (this == o) return true;` is only an optimization for large objects. You may leave it out.
2. `o instanceof Money other` checks the type and `null`, and declares the variable. The pattern form is final since Java 16.
3. Compare primitives with `==`, except `float` and `double`. Compare references with `Objects.equals` if they may be `null`.
4. Combine the same fields in `hashCode`.

**Which fields?** Use the ones that define what the object means. Leave out caches, counters, loggers and values that are calculated from other fields. This decision matters more than the technique.

**Order.** Put cheap comparisons and fields that usually differ first. The result is the same, but unequal objects are found faster.

**Mutability.** If the fields can change, objects must not be used in a `HashSet` or as map keys. The best solution is to make the class immutable.

### Example
```java
public final class Money {
    private final long cents;
    private final String currency;

    public Money(long cents, String currency) {
        this.cents = cents;
        this.currency = Objects.requireNonNull(currency);
    }

    @Override public boolean equals(Object o) {
        return o instanceof Money other && cents == other.cents && currency.equals(other.currency);
    }

    @Override public int hashCode() {
        return 31 * Long.hashCode(cents) + currency.hashCode();
    }
}
```

### Remember
- Type check, then fields.
- Same fields in both methods.
- A record is the shortest correct solution.

### Common wrong answers
- "Compare the hash codes inside equals." Different objects can have the same hash code, so this returns `true` for unequal objects.
- "Compare the results of toString." It is slow, and it breaks when somebody changes the text for a log.

### Follow-ups
- **May hashCode use fewer fields than equals?** Yes. It stays correct but gives more collisions.
- **May hashCode use more fields than equals?** No. Two equal objects could then have different hash codes.
- **Is the id of a database row part of a value class?** Normally not. If there is an id, the class is an entity and follows other rules.

## Should equals use getClass() or instanceof?
id: getclass-vs-instanceof
level: intermediate
type: concept

### Short answer
`getClass() != o.getClass()` accepts only the exact same class. `instanceof` also accepts subclasses. With `getClass`, a subclass object never equals a parent object, which is safe for the contract but breaks proxies and simple subclasses. My default is a `final` class or a record, where the question does not come up.

### Explanation
Both have a cost:

| | `getClass()` | `instanceof` |
|---|---|---|
| Subclass adds a compared field | Contract holds | Symmetry breaks if the subclass overrides `equals` |
| Subclass adds only behavior | Never equal to the parent, often surprising | Works |
| Hibernate proxy, which is a generated subclass | Compares as not equal | Works, if you read through getters |

The argument against `getClass` is the substitution principle: code that works with a parent object should also work with a subclass object. If a set of `Money` contains five euros, a `Money` object of a subclass with only one additional method should be found.

The argument for `getClass` is simple: it always follows the contract, no matter what others do in subclasses.

If you choose `instanceof` in a class that can be extended, declare `equals` and `hashCode` as `final`. The JDK does something similar with interfaces: `List`, `Set` and `Map` define equality for all implementations, so an `ArrayList` can equal a `LinkedList`.

### Example
```java run
public class Main {
    static class ById {
        final int id;
        ById(int id) { this.id = id; }
        @Override public boolean equals(Object o) { return o instanceof ById other && id == other.id; }
        @Override public int hashCode() { return id; }
    }

    static class Strict {
        final int id;
        Strict(int id) { this.id = id; }
        @Override public boolean equals(Object o) {
            return o != null && getClass() == o.getClass() && id == ((Strict) o).id;
        }
        @Override public int hashCode() { return id; }
    }

    public static void main(String[] args) {
        // The braces create an anonymous subclass.
        System.out.println(new ById(1).equals(new ById(1) { }));
        System.out.println(new Strict(1).equals(new Strict(1) { }));
    }
}
```
```text
true
false
```

### Remember
- `getClass`: exact class. `instanceof`: subclasses too.
- `final` classes and records avoid the decision.
- With `instanceof` in an open class, make `equals` final.

### Common wrong answers
- "instanceof needs a null check before it." `null instanceof X` is always `false`.
- "getClass is always better, because it is stricter." It fails with proxies and with subclasses that change no data.

### Follow-ups
- **What does an IDE generate?** Most offer both. Know which one your team has chosen.
- **Does a record have this problem?** No. Records are implicitly final and cannot be extended.

## Why can a subclass not add a field to equals without breaking the contract?
id: inheritance-problem
level: advanced
type: concept

### Short answer
If a parent class can be instantiated and compares with `instanceof`, the parent accepts the subclass but ignores the new field. The subclass checks it. Then one side says `true` and the other `false`. If you repair the symmetry by ignoring the field for parent objects, transitivity breaks. The way out is composition instead of inheritance.

### Explanation
Follow the two attempts with `Point` and `ColorPoint`:

1. `ColorPoint.equals` requires a `ColorPoint`. Then `point.equals(red)` is `true`, but `red.equals(point)` is `false`. **Symmetry** is broken.
2. `ColorPoint.equals` ignores the color if the other object is a plain `Point`. Then `red` equals `point`, and `point` equals `blue`, but `red` does not equal `blue`. **Transitivity** is broken.

There is no third way that keeps `instanceof` and compares the new field. `getClass` keeps the contract, but a `ColorPoint` can then never replace a `Point` in a comparison.

Three designs avoid the problem:

- **Composition.** `ColorPoint` contains a `Point` and offers it through a method. Both classes compare only their own type.
- **Abstract parent.** If no parent object can exist, the conflict between parent and child does not occur. Only subclasses compare with each other.
- **Sealed interface with records.** Each record compares only itself. This is the modern form.

The JDK contains the mistake: `java.sql.Timestamp` extends `java.util.Date` and adds nanoseconds. Its documentation says that its `equals` is not symmetric, and it advises against treating a `Timestamp` as a `Date`.

### Example
```java run
import java.util.List;

public class Main {
    static class Point {
        final int x;
        Point(int x) { this.x = x; }
        @Override public boolean equals(Object o) { return o instanceof Point p && x == p.x; }
        @Override public int hashCode() { return x; }
    }

    static class ColorPoint extends Point {
        final String color;
        ColorPoint(int x, String color) { super(x); this.color = color; }
        @Override public boolean equals(Object o) {
            return o instanceof ColorPoint c && super.equals(c) && color.equals(c.color);
        }
    }

    public static void main(String[] args) {
        Point plain = new Point(1);
        Point red = new ColorPoint(1, "red");
        System.out.println(plain.equals(red) + " " + red.equals(plain));
        System.out.println(List.of(red).contains(plain) + " " + List.of(plain).contains(red));
    }
}
```
```text
true false
true false
```

### Remember
- Adding a compared field to a subclass breaks symmetry or transitivity.
- Composition solves it.
- `Timestamp` and `Date` are the known example in the JDK.

### Common wrong answers
- "Call super.equals first, then it is correct." This is good style, but it does not repair the parent's answer.
- "The problem disappears if hashCode is correct." The contract of `equals` is broken without any hash collection.

### Follow-ups
- **What is a canEqual method?** A third design: the parent asks the other object whether it agrees to be compared. It keeps the contract, allows subclasses without new state, and is generated by Lombok for classes that are not final.
- **Is an abstract parent always safe?** Yes for the conflict with parent objects. Two different subclasses must still refuse each other.

## What makes a good hashCode, and why is 31 used so often?
id: hash-quality
level: intermediate
type: concept

### Short answer
A good hash code is equal for equal objects, spreads different objects widely, and is fast. The formula `31 * result + field` gives each position its own weight. The number 31 is odd, so no information is lost by the multiplication, and it is cheap to calculate. It is a proven choice, not a magic number.

### Explanation
**Why multiply?** With a plain sum or XOR, `("a", "b")` and `("b", "a")` collide. With XOR, two equal fields even cancel each other and give 0 for every pair such as `(5, 5)`.

**Why odd?** Multiplying by an even number shifts bits to the left, and the top bit is lost each time. After 32 fields or characters, the first one would have no influence at all.

**Why 31?** `31 * x` equals `(x << 5) - x`, which is a cheap operation. The formula is part of the documentation of `String.hashCode` and `List.hashCode`, so it can never change. Other odd numbers, such as 37, work well too.

**How good is it?** Good enough for hash tables, and not more. Short texts collide easily: `"Aa"` and `"BB"` are both 2112. By combining such pairs, an attacker can create thousands of texts with the same hash code. The answer of the JDK is not a better formula but trees inside the buckets of `HashMap`.

A hash code is not a checksum and not a security feature. It has 32 bits. With about 77,000 random values, a collision somewhere is already as likely as not.

### Example
```java run
public class Main {
    record Transfer(int from, int to) {
        int xorHash() { return from ^ to; }
        int weightedHash() { return 31 * from + to; }
    }

    public static void main(String[] args) {
        Transfer there = new Transfer(4, 9), back = new Transfer(9, 4), self = new Transfer(7, 7);
        System.out.println(there.xorHash() + " " + back.xorHash() + " " + self.xorHash());
        System.out.println(there.weightedHash() + " " + back.weightedHash() + " " + self.weightedHash());
        System.out.println("Aa".hashCode() + " " + "BB".hashCode());
    }
}
```
```text
13 13 0
133 283 224
2112 2112
```

### Remember
- Equal for equal objects, well spread, fast.
- Odd factor, so that early fields keep their influence.
- Never use `hashCode` for security or as a unique id.

### Common wrong answers
- "31 is used because prime numbers give no collisions." No factor can prevent collisions. Being odd is the property that matters most here.
- "A constant hash code is illegal." It follows the contract. It is only slow.

### Follow-ups
- **What does Objects.hash cost?** It creates an array and boxes primitives. The JIT compiler can sometimes remove this. It matters only in very hot code.
- **Is Objects.hash(x) equal to Objects.hashCode(x)?** No. The first is `31 + x.hashCode()`, because it treats the value as a list with one element.

## How do records implement equals and hashCode?
id: records
level: intermediate
type: concept

### Short answer
The compiler generates both methods from all components. Two records are equal if they have the same class and all components are equal. References are compared with `equals`, and primitives with the compare method of their wrapper. The weak point is an array component, because arrays are compared by identity.

### Explanation
Details that show experience:

- **No partial choice.** You cannot exclude a component. You can only write the method yourself. If you need that often, the component may not belong in the record.
- **Floating point.** The rule is `Double.compare(a, b) == 0`. So `NaN` equals `NaN`, and `0.0` does not equal `-0.0`.
- **The calculation of the hash code is not specified.** It must match `equals`, but the formula may change between versions. Do not store the number.
- **Own implementations** must follow an additional rule of `Record`: if you copy a record through its accessors and constructor, the copy must equal the original. An accessor or constructor that changes values can break this.
- **Implementation.** The methods are created through `invokedynamic` at the first call, not written into the class as normal code.
- **Mutable components.** A record with an `ArrayList` has a changing hash code. Copy the list with `List.copyOf` in the compact constructor.

For an array component you have three choices: use a `List`, write the methods by hand, or wrap the array in a small value class.

### Example
```java run
import java.util.Arrays;
import java.util.List;

public class Main {
    record Bad(String name, int[] scores) {}
    record Good(String name, List<Integer> scores) {
        Good { scores = List.copyOf(scores); }
    }
    record ByHand(String name, int[] scores) {
        @Override public boolean equals(Object o) {
            return o instanceof ByHand b && name.equals(b.name) && Arrays.equals(scores, b.scores);
        }
        @Override public int hashCode() { return 31 * name.hashCode() + Arrays.hashCode(scores); }
    }

    public static void main(String[] args) {
        System.out.println(new Bad("Mia", new int[] {1}).equals(new Bad("Mia", new int[] {1})));
        System.out.println(new Good("Mia", List.of(1)).equals(new Good("Mia", List.of(1))));
        System.out.println(new ByHand("Mia", new int[] {1}).equals(new ByHand("Mia", new int[] {1})));
    }
}
```
```text
false
true
true
```

### Remember
- All components count.
- Arrays compare by identity.
- The formula of the hash code is not guaranteed.

### Common wrong answers
- "Records compare with ==." They use `equals` for references. Only the generated code hides it.
- "Records are always safe as map keys." Only if their components do not change.

### Follow-ups
- **Can two different record types be equal if they have the same components?** Not with the generated methods. The class must be the same.
- **Do static fields take part?** No. Only the components from the header count.

## Is a hash code stable, and can you store it in a database?
id: hash-stability
level: advanced
type: concept

### Short answer
No, you should not store it. The contract promises a stable number only during one run of the program. The default hash code differs in every run, enums use the default, and records do not specify a formula. For storage, use a defined checksum such as SHA-256 over defined bytes.

### Explanation
Separate the cases:

| Type | Stable between runs? |
|---|---|
| `String`, `Integer`, `List` of such values | Yes, the formula is documented |
| `Object` default, thread, lambda | No |
| Enum constant | No, it uses the default and cannot override it |
| A record or class with an enum field | No, because the enum is part of it |
| A record in general | Not guaranteed |

The enum case is a real trap. A class with `Objects.hash(customerId, status)` looks stable but gives another number in each JVM. If two services use it to split work between servers, they send the same customer to different places. In that case, use `status.name().hashCode()` or, better, a defined hash function.

`Set.of` and `Map.of` go one step further. Their iteration order depends on a random value that is chosen when the JVM starts. This prevents code from relying on the order.

**What is the default number?** Not the address. HotSpot creates a pseudo-random number at the first request and stores it in the object header, so it survives when the garbage collector moves the object. `System.identityHashCode` returns it. Two objects can have the same one, so it is not a unique id.

### Example
```java run
import java.util.List;

public class Main {
    enum Status { OPEN, PAID }

    public static void main(String[] args) {
        System.out.println("order-17".hashCode() == 31 * "order-1".hashCode() + '7');
        System.out.println(List.of(1, 2).hashCode() == 31 * (31 * 1 + 1) + 2);
        System.out.println(Status.PAID.hashCode() == System.identityHashCode(Status.PAID));
        System.out.println("PAID".hashCode());
    }
}
```
```text
true
true
true
2448076
```

### Remember
- Stable in one run is all that the contract promises.
- One enum field makes the complete hash code unstable.
- Use a real hash function for storage, partitions and comparison between systems.

### Common wrong answers
- "hashCode returns the memory address." Objects move, and the number must not change.
- "Two objects with different default hash codes are different, so I can use it as an id." Different numbers prove that, but equal numbers can occur for different objects.

### Follow-ups
- **How do you assign a key to one of n partitions?** `Math.floorMod(hash, n)` with a defined hash. The operator `%` gives negative results for negative numbers.
- **Why not Math.abs(hash) % n?** `Math.abs(Integer.MIN_VALUE)` is still negative.

## When may an object cache its hash code?
id: cached-hash
level: advanced
type: concept

### Short answer
Only when the fields behind it never change, so in immutable classes. It pays off when the calculation is expensive and the same object is used as a key many times. `String` does exactly this. The cached field needs no lock if it is an `int` and is written and read in the right way.

### Explanation
`String` keeps its hash code in a field that starts as 0, which means "not calculated yet". Two threads may calculate it at the same time. Both get the same result, so this is a harmless data race.

The code must follow three rules to be safe without `volatile`:

1. **Read the field only once** into a local variable. With two reads, the Java memory model allows the second to return the old 0, although the first saw a value.
2. **The value must be a single `int`** or another type that is written as one unit. A plain `long` or `double` may be written in two halves on some platforms.
3. **The calculation must always give the same result** from immutable data.

A text whose real hash code is 0 would be calculated again on each call. Since JDK 13, `String` has a second field, `hashIsZero`, for this case. It writes only one of the two fields, so that no reader can see a mixed state.

**Costs.** Each object grows by 4 bytes, or by 8 because of alignment. For a small key with two `int` fields, calculating is as fast as reading. Measure first. `HashMap` stores the hash in its entries, so only lookups gain from the cache.

### Example
```java
public final class DocumentKey {
    private final List<String> path;
    private int hash;   // 0 means: not calculated yet

    public DocumentKey(List<String> path) { this.path = List.copyOf(path); }

    @Override public boolean equals(Object o) {
        return o instanceof DocumentKey k && path.equals(k.path);
    }

    @Override public int hashCode() {
        int h = hash;              // one read
        if (h == 0) {
            h = path.hashCode();
            hash = h;              // one write
        }
        return h;                  // never return the field here
    }
}
```

### Remember
- Only for immutable data.
- One read, a local variable, one write.
- Use it for expensive, often used keys, not everywhere.

### Common wrong answers
- "The field must be volatile or the method synchronized." Not for an `int` with this pattern.
- "Calculate it in the constructor, that is always better." Then every object pays, even if nobody asks for its hash code. It is simpler, though, and allows a `final` field.

### Follow-ups
- **Can a record cache its hash code?** Not in a field, because records cannot have additional instance fields. Use a class.
- **Can equals use the cache?** Yes. If both hash codes are known and differ, the objects cannot be equal, and the slow comparison can be skipped.

## Why does contains return false although equals looks correct? The overload trap
id: overload-trap
level: intermediate
type: tricky

### Short answer
Probably the method is `equals(Customer other)` and not `equals(Object other)`. That is an overload, a second method with the same name. Collections call `equals(Object)`, which is still the inherited identity check. `@Override` would have turned this into a compile error.

### Explanation
Java chooses between overloads at compile time, using the declared types. Then it chooses the overriding method at run time, using the real class.

- `a.equals(b)` with two variables of type `Customer` selects the new method. So direct tests are green.
- `list.contains(b)` compiles to a call of `equals(Object)`. The class never overrode it, so identity decides.

The result can even change with the type of a variable: after `Object o = b`, the call `a.equals(o)` suddenly returns `false`, for the same two objects.

A similar mistake is a method named `hashcode()` with a small `c`. The annotation `@Override` protects against both, because it demands that a method from the parent type is really replaced.

### Example
```java run
import java.util.List;

public class Main {
    static final class Customer {
        final String email;
        Customer(String email) { this.email = email; }
        public boolean equals(Customer other) { return other != null && email.equals(other.email); }
        @Override public int hashCode() { return email.hashCode(); }
    }

    public static void main(String[] args) {
        Customer a = new Customer("mia@example.com");
        Customer b = new Customer("mia@example.com");
        Object sameB = b;
        System.out.println(a.equals(b));
        System.out.println(a.equals(sameB));
        System.out.println(List.of(a).contains(b));
    }
}
```
```text
true
false
false
```

With the annotation, the compiler refuses it:

```java error
final class Customer {
    String email;
    @Override public boolean equals(Customer other) { return email.equals(other.email); }
}
```

### Remember
- The parameter type must be `Object`.
- Overloads are chosen at compile time by the declared type.
- Always write `@Override`.

### Common wrong answers
- "contains uses ==." It uses `equals(Object)`. The class simply did not override it.
- "The hash code must be wrong." A list never calls `hashCode`.

### Follow-ups
- **Does it help to keep both methods?** No. The typed version adds a risk and no benefit. If you keep it, let `equals(Object)` call it.
- **Why did tests not find it?** They called the method directly. A test should use `assertEquals`, which takes `Object` parameters.

## Why are BigDecimal 2.0 and 2.00 not equal, and what follows from that?
id: bigdecimal-scale
level: intermediate
type: tricky

### Short answer
`BigDecimal.equals` compares the value and the scale, which is the number of decimal places. So `2.0` and `2.00` are not equal and have different hash codes. `compareTo` compares only the value and returns 0. As a result, a `HashSet` keeps both, while a `TreeSet` keeps one.

### Explanation
There is a reason for this. The scale influences later calculations: `2.0 / 3` and `2.00 / 3` with `divide(x, RoundingMode)` give a different number of decimal places. The two objects do not behave the same, so they are not equal.

This makes the natural ordering of `BigDecimal` *inconsistent with equals*. The documentation of `Comparable` strongly recommends consistency but does not demand it. Sorted collections follow `compareTo`, so they break the general contract of `Set` in such a case.

For your own classes with amounts:

- **Normalize in the constructor.** `amount.setScale(2, RoundingMode.UNNECESSARY)` brings all amounts to one form and throws if information would be lost. Then the normal `equals` is right.
- **Do not only use `compareTo` in `equals`.** You would also need a hash code that ignores the scale, for example `amount.stripTrailingZeros().hashCode()`. If you forget that, equal objects get different hash codes.

For zero checks, use `amount.signum() == 0`. The common form `amount.equals(BigDecimal.ZERO)` is `false` for `0.00`.

### Example
```java run
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        BigDecimal a = new BigDecimal("2.0"), b = new BigDecimal("2.00");
        System.out.println(a.equals(b) + " " + a.compareTo(b));
        System.out.println(new HashSet<>(List.of(a, b)).size() + " " + new TreeSet<>(List.of(a, b)).size());
        System.out.println(new BigDecimal("0.00").equals(BigDecimal.ZERO));
        System.out.println(a.stripTrailingZeros().equals(b.stripTrailingZeros()));
    }
}
```
```text
false 0
2 1
false
true
```

### Remember
- `equals`: value and scale. `compareTo`: only the value.
- Normalize amounts when the object is created.
- Use `signum()` to test for zero.

### Common wrong answers
- "It is a bug in the JDK." It is documented behavior.
- "Use doubleValue and compare with ==." That loses precision, which is the reason for using `BigDecimal` at all.

### Follow-ups
- **How do you compare amounts in a test?** With `assertEquals(0, a.compareTo(b))`, or with `isEqualByComparingTo` in AssertJ.
- **What does new BigDecimal(0.1) contain?** The exact value of the `double`, which is slightly more than 0.1. Use a text or `BigDecimal.valueOf(0.1)`.

## What does this program print? NaN and negative zero in equals
id: output-nan
level: intermediate
type: output

```java
import java.util.List;

public class Main {
    record Reading(double value) {}

    public static void main(String[] args) {
        double nan = Double.NaN;
        System.out.println(nan == nan);
        System.out.println(Double.valueOf(nan).equals(nan));
        System.out.println(0.0 == -0.0);
        System.out.println(Double.valueOf(0.0).equals(-0.0));
        System.out.println(new Reading(nan).equals(new Reading(nan)));
        System.out.println(List.of(0.0).contains(-0.0));
    }
}
```

### Short answer
It prints `false`, `true`, `true`, `false`, `true`, `false`. The operator `==` follows the rules for floating-point numbers: `NaN` is never equal, and both zeros are. `Double.equals` does the opposite in both cases, because it compares the bits. Records and collections follow `Double.equals`.

### Explanation
The standard for floating-point numbers says that `NaN`, "not a number", is not equal to anything, not even to itself. If `Double.equals` worked like that, it would break the reflexive rule. A `NaN` in a list could never be found, and a `HashSet` would collect more and more of them. So `equals` treats all `NaN` values as equal.

For the zeros, the bits differ, and `1 / 0.0` is positive infinity while `1 / -0.0` is negative infinity. The objects behave differently, so they are not equal and have different hash codes.

The conclusion for your own `equals`: compare `double` fields with `Double.compare(a, b) == 0`. With `==`, an object that contains `NaN` is not equal to a copy of itself.

A negative zero can appear in real data, for example as the result of `-1 * 0.0`. Adding `0.0` turns it into a positive zero.

### Example
```java run
import java.util.List;

public class Main {
    record Reading(double value) {}

    public static void main(String[] args) {
        double nan = Double.NaN;
        System.out.println(nan == nan);
        System.out.println(Double.valueOf(nan).equals(nan));
        System.out.println(0.0 == -0.0);
        System.out.println(Double.valueOf(0.0).equals(-0.0));
        System.out.println(new Reading(nan).equals(new Reading(nan)));
        System.out.println(List.of(0.0).contains(-0.0));
    }
}
```
```text
false
true
true
false
true
false
```

### Remember
- `==` and `Double.equals` disagree about `NaN` and `-0.0`.
- Use `Double.compare` in `equals`.
- Test for `NaN` with `Double.isNaN(x)`.

### Common wrong answers
- "Boxing never changes the result of a comparison." Here it does, because a method replaces the operator.
- "Use a small tolerance in equals." This breaks transitivity, and no hash code can match it.

### Follow-ups
- **What does `0.1 + 0.2 == 0.3` give?** `false`, because none of these values can be stored exactly. Use `BigDecimal` or whole cents for money.
- **Is there more than one NaN?** Yes, many bit patterns are `NaN`. `Double.equals` treats them all as one, because it uses `doubleToLongBits`.

## What does this program print? Arrays and StringBuilder in equals
id: output-arrays
level: basic
type: output

```java
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Main {
    public static void main(String[] args) {
        String[] a = {"x", "y"}, b = {"x", "y"};
        System.out.println(a.equals(b));
        System.out.println(Arrays.equals(a, b));
        System.out.println(Arrays.asList(a).equals(List.of(b)));
        System.out.println(new StringBuilder("x").equals(new StringBuilder("x")));
        System.out.println("x".contentEquals(new StringBuilder("x")));
        Set<List<String>> set = new HashSet<>();
        set.add(Arrays.asList(a));
        set.add(List.of(b));
        System.out.println(set.size());
    }
}
```

### Short answer
It prints `false`, `true`, `true`, `false`, `true`, `1`. Arrays and `StringBuilder` do not override `equals`, so they compare identity. Lists compare their elements in order, no matter which class implements the list. Therefore both lists are one element in the set.

### Explanation
Arrays get their methods from `Object`, and nobody can override them. For this reason the class `Arrays` offers `equals`, `hashCode` and `deepEquals` as static methods.

`StringBuilder` is mutable, so its designers did not define equality by content. Since Java 11 it has `compareTo`, and `String.contentEquals` compares a text with any `CharSequence`.

The interface `List` defines `equals` and `hashCode` exactly: same size, same elements, same order. All implementations must follow this. This is why the private class behind `Arrays.asList` equals the immutable list from `List.of`, and both have the same hash code. When you need an array as a map key, wrapping it in a list is the short solution.

### Example
```java run
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Main {
    public static void main(String[] args) {
        String[] a = {"x", "y"}, b = {"x", "y"};
        System.out.println(a.equals(b));
        System.out.println(Arrays.equals(a, b));
        System.out.println(Arrays.asList(a).equals(List.of(b)));
        System.out.println(new StringBuilder("x").equals(new StringBuilder("x")));
        System.out.println("x".contentEquals(new StringBuilder("x")));
        Set<List<String>> set = new HashSet<>();
        set.add(Arrays.asList(a));
        set.add(List.of(b));
        System.out.println(set.size());
    }
}
```
```text
false
true
true
false
true
1
```

### Remember
- Arrays: use the static methods in `Arrays`.
- `StringBuilder` has no equality by content.
- Lists are equal across implementations.

### Common wrong answers
- "Two lists of different classes cannot be equal." The interface defines equality, not the class.
- "The set has two elements, because two objects were added." Equal elements count once.

### Follow-ups
- **What do Arrays.hashCode and List.hashCode have in common?** They use the same formula, so an array and a list with the same elements have the same number.
- **How do you hash a nested array?** With `Arrays.deepHashCode`, which matches `Arrays.deepEquals`.

## What does this program print? An equals method that accepts a String
id: output-one-sided
level: intermediate
type: output

```java
import java.util.ArrayList;
import java.util.List;

public class Main {
    static final class Code {
        final String text;
        Code(String text) { this.text = text; }
        @Override public boolean equals(Object o) {
            if (o instanceof Code c) return text.equalsIgnoreCase(c.text);
            return o instanceof String s && text.equalsIgnoreCase(s);
        }
        @Override public int hashCode() { return text.toLowerCase().hashCode(); }
    }

    public static void main(String[] args) {
        Code code = new Code("Summer");
        System.out.println(code.equals("summer") + " " + "summer".equals(code));
        List<Object> codes = new ArrayList<>(List.of(code));
        List<Object> texts = new ArrayList<>(List.of("summer"));
        System.out.println(codes.contains("summer") + " " + texts.contains(code));
        System.out.println(codes.equals(texts) + " " + texts.equals(codes));
        System.out.println(texts.remove(code) + " " + codes.remove("summer"));
    }
}
```

### Short answer
It prints `true false`, then `false true`, then `true false`, then `true false`. The class accepts a `String`, but `String` does not accept the class, so symmetry is broken. `ArrayList.contains(x)` calls `x.equals(element)`, so the answer depends on which object is the argument.

### Explanation
Go through the calls:

1. `code.equals("summer")` runs our method and is `true`. `"summer".equals(code)` runs the method of `String`, which accepts only a `String`.
2. `codes.contains("summer")` calls `"summer".equals(code)`: `false`. `texts.contains(code)` calls `code.equals("summer")`: `true`.
3. List equality calls `equals` on the elements of the left list, so the result changes with the side.
4. `remove(Object)` searches like `contains`. The text is removed by `code`, but not the other way round.

Another collection, or another JDK version, may call the method on the other object. The documentation describes `contains` with `Objects.equals(o, e)`, but it does not forbid other ways. So the behavior of such a class is unpredictable.

The fix is to accept only your own type. If you want to compare with a text, offer a separate method such as `matches(String)`.

A second weakness is `toLowerCase()` without a locale. With the Turkish locale, `I` becomes a different letter, and equal codes can get different hash codes. Normalize the text once in the constructor with `toLowerCase(Locale.ROOT)`.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static final class Code {
        final String text;
        Code(String text) { this.text = text; }
        @Override public boolean equals(Object o) {
            if (o instanceof Code c) return text.equalsIgnoreCase(c.text);
            return o instanceof String s && text.equalsIgnoreCase(s);
        }
        @Override public int hashCode() { return text.toLowerCase().hashCode(); }
    }

    public static void main(String[] args) {
        Code code = new Code("Summer");
        System.out.println(code.equals("summer") + " " + "summer".equals(code));
        List<Object> codes = new ArrayList<>(List.of(code));
        List<Object> texts = new ArrayList<>(List.of("summer"));
        System.out.println(codes.contains("summer") + " " + texts.contains(code));
        System.out.println(codes.equals(texts) + " " + texts.equals(codes));
        System.out.println(texts.remove(code) + " " + codes.remove("summer"));
    }
}
```
```text
true false
false true
true false
true false
```

### Remember
- `equals` should accept only its own type.
- `ArrayList.contains(x)` calls `x.equals(element)`.
- Offer special comparisons under another name.

### Common wrong answers
- "contains calls equals on the list element." `ArrayList` calls it on the argument.
- "It is fine, because the hash codes match." Symmetry is a separate rule, and lists do not even look at hash codes.

### Follow-ups
- **How would you write this class today?** `record Code(String text)` with a compact constructor that turns the text into lower case. The generated methods are then correct.
- **Are there classes in the JDK that equal another class correctly?** Yes, the collections. `List.of("a")` and `new ArrayList<>(List.of("a"))` are equal in both directions, because the interface defines the rule.

## When is an ArrayList equal to another collection?
id: collection-equality
level: intermediate
type: concept

### Short answer
A list equals another list with the same elements in the same order. A set equals another set with the same elements in any order. The implementing class does not matter. A list never equals a set, and a `Queue` such as `ArrayDeque` does not define equality at all.

### Explanation
The interfaces `List`, `Set` and `Map` describe `equals` and `hashCode` precisely, so that all implementations agree:

- **List:** order counts. The hash code uses the factor 31.
- **Set:** order does not count. The hash code is the sum of the element hash codes, because a sum does not depend on the order.
- **Map:** equal if the sets of entries are equal. An entry's hash is key hash XOR value hash.

`Collection` itself has no such rule. `ArrayDeque`, `PriorityQueue` and the collection from `HashMap.values()` inherit identity. A comparison of `map.values()` with a list is therefore always `false`, a frequent surprise in tests. `LinkedList` implements both `List` and `Deque`, and it follows the rule of `List`.

**Sorted sets are special.** `TreeSet.contains` uses the comparator. With `String.CASE_INSENSITIVE_ORDER`, the set thinks that `"A"` and `"a"` are the same, while a `HashSet` does not. Then `tree.equals(hash)` and `hash.equals(tree)` can give different answers.

**Cost.** Comparing large collections takes O(n) or more, and hashing them does too. A list as a map key calculates its hash on each lookup.

### Example
```java run
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class Main {
    public static void main(String[] args) {
        System.out.println(List.of(1, 2).equals(new LinkedList<>(List.of(1, 2))));
        System.out.println(List.of(1, 2).equals(List.of(2, 1)) + " " + Set.of(1, 2).equals(Set.of(2, 1)));
        System.out.println(new ArrayDeque<>(List.of(1)).equals(new ArrayDeque<>(List.of(1))));
        System.out.println(Map.of("a", 1).values().equals(List.of(1)));

        Set<String> tree = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        tree.add("a");
        Set<String> hash = new HashSet<>(Set.of("A"));
        System.out.println(tree.equals(hash) + " " + hash.equals(tree));
    }
}
```
```text
true
false true
false
false
true false
```

### Remember
- List: order counts. Set: it does not.
- Queues and `Map.values()` compare identity.
- A sorted set follows its comparator, not `equals`.

### Common wrong answers
- "An ArrayList and a LinkedList are never equal, because the classes differ." The interface `List` defines equality.
- "The hash code of a set depends on the insertion order." It is a sum, so it does not.

### Follow-ups
- **How do you compare two lists without order but with duplicates?** Sort copies of both, or compare two maps of counts. Turning them into sets loses the duplicates.
- **Is a mutable list a good map key?** No. Its hash code changes with its content. Use `List.copyOf` of immutable elements.

## An entity disappears from a HashSet after it is saved. Why, and how do you design entity equality?
id: scenario-jpa
level: advanced
type: scenario

`Order` has a `Set<OrderItem>`. A new item is added to the set, then the order is saved. After that, `items.contains(item)` returns `false`, and `remove(item)` has no effect. `OrderItem` compares and hashes its generated `id`.

### Short answer
The id is `null` before saving and gets a value during saving. This changes the hash code while the item is in the set, so it sits in the wrong bucket. For entities with generated ids I return a constant hash code for the class and compare by id only if it is not `null`. A real business key is even better.

### Explanation
Compare the designs:

| Design | Before saving | After saving | Judgment |
|---|---|---|---|
| Id in both methods | All new items with `null` look equal, or none do | Hash changes | Wrong for new entities |
| All fields | Works | Changes with every update | Wrong for mutable entities |
| No override | Works in one session | Two loaded copies are not equal | Acceptable if objects never leave the session |
| Id with constant hash | Only equal to itself | Stable | Safe, slower in huge sets |
| Business key such as an order number | Stable | Stable | Best, if a unique and unchanging key exists |
| UUID set in the constructor | Stable | Stable | Good, the id exists from the start |

**Is a constant hash code not terrible?** All items land in one bucket, so a lookup is no longer O(1). For collections with some dozens of items nobody will notice. A collection with many thousands of entities is a problem of its own.

**Proxies.** Hibernate may give you a generated subclass whose fields are not loaded. So `getClass()` comparisons fail, and direct field access on the other object can read `null`. Use `instanceof` and the getter `other.getId()`.

**Relations.** Never include collections or other entities in these methods. They cause additional database queries, a `LazyInitializationException`, or endless recursion. Lombok's `@Data` includes all fields, so avoid it on entities.

### Example
```java fragment
@Entity
public class OrderItem {
    @Id @GeneratedValue
    private Long id;

    public Long getId() { return id; }

    @Override public final boolean equals(Object o) {
        if (this == o) return true;
        return o instanceof OrderItem other && id != null && id.equals(other.getId());
    }

    @Override public final int hashCode() {
        return OrderItem.class.hashCode();
    }
}
```

### Remember
- A generated id changes the hash code during saving.
- Constant hash code plus id comparison is correct and safe.
- Use `instanceof` and getters because of proxies.

### Common wrong answers
- "Use all fields, like in a value class." Then every change of a field loses the entity in its set.
- "Records solve this." JPA entities cannot be records, since they need a constructor without arguments and fields that can be set.

### Follow-ups
- **Why does this happen in tests only sometimes?** If the item is added after saving, or if the set is loaded new, the hash code no longer changes.
- **Does `OrderItem.class.hashCode()` differ between runs?** Yes, and that is allowed. It must be stable only within one run. A fixed number such as 17 works too.
- **When are records useful with JPA?** As embeddable values, composite ids and query results, depending on the version of the provider.

## Adding an order to a set ends in a StackOverflowError. What happened?
id: scenario-recursion
level: intermediate
type: scenario

After a small change, `orders.add(order)` fails. The stack trace repeats two lines again and again: `Order.hashCode` and `Customer.hashCode`. Both classes got their methods from a generator.

### Short answer
The two classes refer to each other. The hash code of the order includes the customer, whose hash code includes its list of orders, and so on without an end. I would leave the back reference out of `equals`, `hashCode` and `toString`, and compare each class only by the fields that identify it.

### Explanation
The generator used all fields. That was fine until somebody added the second direction of the relation.

`equals` has the same problem but shows it later. It is called only when two hash codes match, and it often stops at the first difference. So the error may appear only for certain data. `toString` has it too, which means that a simple log line can stop a request.

**Immediate fix:** exclude the relation. With Lombok, mark it with `@EqualsAndHashCode.Exclude` and `@ToString.Exclude`. Better, use `onlyExplicitlyIncluded = true` and name the fields that count. Then a new field can never cause this again.

**Better design:** ask whether both directions are needed. An order that holds a customer id instead of the complete object has no cycle.

**Collections have the same limit.** A list that contains itself throws a `StackOverflowError` in `hashCode`. The method `toString` protects against this simple case and prints `(this Collection)`, but not against longer cycles.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Main {
    static final class Customer {
        final String email;
        final List<Order> orders = new ArrayList<>();
        Customer(String email) { this.email = email; }
        @Override public boolean equals(Object o) { return o instanceof Customer c && email.equals(c.email); }
        @Override public int hashCode() { return Objects.hash(email, orders); }   // wrong: goes back
    }

    record Order(int number, Customer customer) {}

    public static void main(String[] args) {
        Customer mia = new Customer("mia@example.com");
        Order order = new Order(1, mia);
        System.out.println(order.hashCode() == order.hashCode());
        mia.orders.add(order);
        try {
            order.hashCode();
        } catch (StackOverflowError e) {
            System.out.println("endless recursion");
        }
    }
}
```
```text
true
endless recursion
```

### Remember
- Generated methods follow every field, including relations.
- `equals`, `hashCode` and `toString` share the problem.
- Name the identifying fields explicitly.

### Common wrong answers
- "Increase the stack size with -Xss." The recursion has no end, so this only delays the error.
- "Catch the error and return 0." The hash code then depends on the depth of the stack and is not reliable.

### Follow-ups
- **Why did this class violate the contract even before the cycle?** `hashCode` used `orders`, but `equals` did not. Two equal customers could have different hash codes.
- **How does JSON conversion behave with such a cycle?** It also recurses. Jackson needs `@JsonManagedReference` and `@JsonBackReference`, or better, separate classes for the output.

## A comparison of two systems reports thousands of false differences. How do you find the cause?
id: scenario-reconciliation
level: advanced
type: scenario

Each night a job loads payments from the shop and from the accounting system, turns both into the record `Payment(String id, BigDecimal amount, Instant time, String currency)` and calculates the difference with sets. Most of the reported payments look identical in the report.

### Short answer
The objects look the same but are not equal in at least one field. My first suspects are the scale of the `BigDecimal`, the precision of the timestamp, and spaces or letter case in the texts. I would compare one pair field by field, then normalize the values when the record is created, so that `equals` means the right thing.

### Explanation
**Find it.** Take one id that exists on both sides. Print the result of `equals` for each component, not the values, because the texts can hide the difference. `scale()` for amounts and `getNano()` for times make it visible.

**Usual suspects:**

- `12.5` against `12.50`: same value, different scale.
- One database stores microseconds or milliseconds, the other nanoseconds. Java's clock often delivers microseconds or finer.
- `"EUR "` with a space from a column with a fixed length.
- `ZonedDateTime` with the zones `Z` and `UTC`: same moment, but not equal. `Instant` avoids this.
- Accented letters stored in two Unicode forms.

**Fix it at the border.** The compact constructor brings each value to one form. After that, `equals`, `hashCode`, sets and maps are all correct. Changing `equals` to use `compareTo` for the amount would need a matching `hashCode`, and the next developer would not expect it.

**Improve the report.** Compare by id first: which ids exist on one side only? Then compare the content for the ids that exist on both sides and name the fields that differ. This is much more useful than a set difference, which shows one changed payment as two unrelated rows.

**Tolerance.** If amounts may differ by one cent, this is a business rule. Put it in the comparison job, not in `equals`.

### Example
```java run
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public class Main {
    record Raw(String id, BigDecimal amount, Instant time, String currency) {}

    record Payment(String id, BigDecimal amount, Instant time, String currency) {
        Payment {
            amount = amount.setScale(2, RoundingMode.UNNECESSARY);
            time = time.truncatedTo(ChronoUnit.MILLIS);
            currency = currency.strip().toUpperCase(Locale.ROOT);
        }
    }

    public static void main(String[] args) {
        BigDecimal shop = new BigDecimal("12.5"), books = new BigDecimal("12.50");
        Instant fine = Instant.parse("2026-03-01T10:00:00.123456Z");
        Instant coarse = Instant.parse("2026-03-01T10:00:00.123Z");
        Raw raw = new Raw("p1", shop, fine, "EUR");
        System.out.println(raw.equals(new Raw("p1", books, coarse, "EUR ")));
        Payment payment = new Payment("p1", shop, fine, "EUR");
        System.out.println(payment.equals(new Payment("p1", books, coarse, "EUR ")));
    }
}
```
```text
false
true
```

### Remember
- Compare field by field to find the difference.
- Normalize at creation, not inside `equals`.
- Cutting time to milliseconds works only if both sides cut and do not round.

### Common wrong answers
- "Compare the results of toString." This keeps the same differences and adds the cost of building texts.
- "Convert the amounts to double." Then rounding errors replace the scale problem.

### Follow-ups
- **What if one system rounds the time and the other cuts it?** Then values next to a limit still differ. Leave the time out of the equality and check it with a tolerance.
- **Why RoundingMode.UNNECESSARY?** It throws an exception if a third decimal place would be lost. Silent rounding would hide a real error in the data.

## Coding: write equals and hashCode for a class with many kinds of fields
id: coding-all-field-types
level: intermediate
type: coding

Complete the class `Shipment` with an id (`long`), a weight (`double`), an optional note (may be `null`), a `byte[]` label and a counter of views. The counter does not belong to the meaning of the object. The class must work in a `HashSet`.

- Two shipments with the same id, weight, note and label content are equal
- A different number of views does not matter
- A weight of `NaN` (scale defect) must still equal itself in a copy

### Short answer
I check the type with `instanceof`. Then I use `==` for the `long`, `Double.compare` for the weight, `Objects.equals` for the optional note and `Arrays.equals` for the label. The counter is left out. `hashCode` combines the same four fields with the matching helper methods.

### Explanation
Each field needs a different tool, and that is the point of the exercise:

- `long`: `==` is exact. For the hash, `Long.hashCode` mixes both halves.
- `double`: `==` fails for `NaN`. `Double.compare` and `Double.hashCode` fit together.
- Reference that may be `null`: `Objects.equals` and `Objects.hashCode` handle it.
- Array: only the methods in `Arrays` look at the content. `Objects.hash(id, label)` is a classic mistake, because it uses the array's identity.

The array is also mutable. The class copies it in the constructor, or somebody could change the hash code from outside.

The order in `equals` is chosen by cost: numbers first, the array last. Most different shipments already differ in the id.

### Solution
```java run
import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class Main {
    static final class Shipment {
        private final long id;
        private final double weight;
        private final String note;
        private final byte[] label;
        private int views;

        Shipment(long id, double weight, String note, byte[] label) {
            this.id = id;
            this.weight = weight;
            this.note = note;
            this.label = label.clone();
        }

        void view() { views++; }

        @Override public boolean equals(Object o) {
            if (this == o) return true;
            return o instanceof Shipment s
                    && id == s.id
                    && Double.compare(weight, s.weight) == 0
                    && Objects.equals(note, s.note)
                    && Arrays.equals(label, s.label);
        }

        @Override public int hashCode() {
            int h = Long.hashCode(id);
            h = 31 * h + Double.hashCode(weight);
            h = 31 * h + Objects.hashCode(note);
            return 31 * h + Arrays.hashCode(label);
        }
    }

    public static void main(String[] args) {
        Shipment a = new Shipment(1, Double.NaN, null, new byte[] {1, 2});
        Shipment b = new Shipment(1, Double.NaN, null, new byte[] {1, 2});
        b.view();
        Set<Shipment> set = new HashSet<>();
        System.out.println(set.add(a) + " " + set.add(b));
        System.out.println(a.equals(new Shipment(1, Double.NaN, null, new byte[] {1, 3})));
        System.out.println(a.equals(null) + " " + a.equals("shipment"));
    }
}
```
```text
true false
false
false false
```

### Remember
- One tool for each kind of field.
- Leave out state that does not belong to the meaning.
- Copy arrays that take part in the hash code.

### Common wrong answers
- "Objects.hash(id, weight, note, label) is enough." The array counts by identity, so equal shipments get different hash codes.
- "Include all fields to be safe." The counter would change the hash code while the object is in the set.

### Follow-ups
- **Would a record be shorter?** Yes, but the array needs hand-written methods anyway, and the changing counter is not possible in a record.
- **How does this change for a `byte[][]`?** Use `Arrays.deepEquals` and `Arrays.deepHashCode`, and copy each row.

## Coding: remove duplicate customers by email without changing equals
id: coding-distinct-by
level: intermediate
type: coding

`Customer` is a record with id, email and name, and its equality must stay as it is. For a newsletter, keep only the first customer for each email address. Ignore letter case. Keep the order. Write a reusable method that works for any class and any key.

- Input: `1 Mia@x.com`, `2 tom@x.com`, `3 mia@x.com`
- Output: customers 1 and 2

### Short answer
I separate the question "same for this purpose" from `equals`. A generic method takes a function that extracts the key. It adds each key to a `HashSet` and keeps an element only if `add` returns `true`. This takes O(n) time and keeps the order.

### Explanation
Equality in `equals` should be the one general meaning of a class. "Same email" is a rule for one newsletter. If you write it into `equals`, other code breaks: two customers with one family address would suddenly be the same everywhere.

`Set.add` returns whether the element was new. So one call replaces `contains` plus `add`.

Three alternatives are worth knowing:

- `Collectors.toMap(key, x -> x, (first, second) -> first, LinkedHashMap::new)` is correct but longer.
- `new TreeSet<>(Comparator.comparing(key))` removes duplicates but also sorts.
- `stream.filter(x -> seen.add(key.apply(x)))` is short. The filter has a state, which the stream documentation advises against. In a parallel stream it may keep a different element, and a plain `HashSet` is not safe there.

The key function should normalize with `Locale.ROOT`, so that the result does not depend on the server's language.

### Solution
```java run
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

public class Main {
    record Customer(int id, String email, String name) {}

    static <T, K> List<T> distinctBy(Iterable<? extends T> items, Function<? super T, ? extends K> key) {
        Set<K> seen = new HashSet<>();
        List<T> result = new ArrayList<>();
        for (T item : items) {
            if (seen.add(key.apply(item))) result.add(item);
        }
        return result;
    }

    public static void main(String[] args) {
        List<Customer> all = List.of(
                new Customer(1, "Mia@x.com", "Mia"),
                new Customer(2, "tom@x.com", "Tom"),
                new Customer(3, "mia@x.com", "Mia B."));
        for (Customer c : distinctBy(all, c -> c.email().toLowerCase(Locale.ROOT))) {
            System.out.println(c.id() + " " + c.email());
        }
        System.out.println(distinctBy(List.<Customer>of(), Customer::id));
    }
}
```
```text
1 Mia@x.com
2 tom@x.com
[]
```

### Remember
- `equals` has one general meaning. Special rules get a key function.
- `Set.add` tells you whether the element is new.
- Several fields as a key: use a small record.

### Common wrong answers
- "Override equals so that it compares the email, then call distinct()." This changes the meaning for the whole application.
- "Compare each customer with all others." Correct, but O(n²).

### Follow-ups
- **How do you keep the last customer instead of the first?** Put the items into a `LinkedHashMap` by key. A later `put` replaces the value but keeps the first position. Use `putLast` since Java 21 if the position should change too.
- **What if the data does not fit in memory?** Let the database do it, with a unique index or a window function over the normalized email.

## Coding: write a checker for the equals and hashCode contract
id: coding-contract-checker
level: advanced
type: coding

Write a method that receives a list of sample objects and returns all violations of the contract as short texts. It must check: reflexive, `null`, symmetric, transitive, and equal hash codes for equal objects. Show that it finds an error in a broken class.

- Correct values such as `List.of("a", "b", "a")` give an empty list
- A class that also equals a `String` gives a report about symmetry

### Short answer
I test every object alone, every pair and every group of three. For one object: it equals itself and does not equal `null`. For a pair: both directions agree, and equal objects have equal hash codes. For three: if a equals b and b equals c, then a must equal c. With n samples this takes O(n³), which is fine for a test.

### Explanation
The code is short. The value of the exercise is in turning each rule into a check, and in knowing the limits.

A checker with samples can prove that a class is **wrong**, but never that it is right. So the choice of samples decides: include equal pairs created separately, objects that differ in exactly one field, `null` fields, subclasses, and objects of related types.

Consistency cannot be tested completely. You could call the methods twice and compare, which finds random values but not a dependence on time or network.

Libraries for this purpose work by reflection. They create many variants of a class, set each field alone and find fields that were forgotten in one method. In a real project use such a library. In an interview, the small version shows that you know the rules.

### Solution
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static List<String> violations(List<?> samples) {
        List<String> found = new ArrayList<>();
        for (Object a : samples) {
            if (!a.equals(a)) found.add("not reflexive: " + a);
            if (a.equals(null)) found.add("equals null: " + a);
            for (Object b : samples) {
                if (!a.equals(b)) continue;
                if (!b.equals(a)) found.add("not symmetric: " + a + ", " + b);
                if (a.hashCode() != b.hashCode()) found.add("hash codes differ: " + a + ", " + b);
                for (Object c : samples) {
                    if (b.equals(c) && !a.equals(c)) found.add("not transitive: " + a + ", " + b + ", " + c);
                }
            }
        }
        return found;
    }

    /** Broken on purpose: accepts numbers that are close. */
    static final class Weight {
        final int grams;
        Weight(int grams) { this.grams = grams; }
        @Override public boolean equals(Object o) {
            return o instanceof Weight w && Math.abs(grams - w.grams) <= 5;
        }
        @Override public int hashCode() { return 1; }
        @Override public String toString() { return grams + "g"; }
    }

    /** Broken on purpose: accepts a String. */
    static final class Code {
        final String text;
        Code(String text) { this.text = text; }
        @Override public boolean equals(Object o) {
            return o instanceof Code c && text.equals(c.text) || text.equals(o);
        }
        @Override public int hashCode() { return text.hashCode(); }
        @Override public String toString() { return "Code " + text; }
    }

    public static void main(String[] args) {
        System.out.println(violations(List.of("a", "b", new String("a"))));
        System.out.println(violations(List.of(new Code("x"), "x")));
        violations(List.of(new Weight(100), new Weight(104), new Weight(108))).forEach(System.out::println);
    }
}
```
```text
[]
[not symmetric: Code x, x]
not transitive: 100g, 104g, 108g
not transitive: 108g, 104g, 100g
```

### Remember
- One rule, one check: single objects, pairs, groups of three.
- Tests with samples find errors but do not prove correctness.
- Good samples differ in exactly one field.

### Common wrong answers
- "Testing equal hash codes for unequal objects as an error." Collisions are allowed.
- "One test with two equal objects is enough." It finds neither forgotten fields nor symmetry errors.

### Follow-ups
- **How do you find a field that was forgotten in equals?** Create two objects that differ only in this field and expect `false`. The rules of the contract alone do not find this error.
- **Can the transitivity check be faster?** Yes. Group the samples into sets of equal objects first, then compare each element with only one member of its group.
