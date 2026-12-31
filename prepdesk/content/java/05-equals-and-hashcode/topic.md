---
title: equals() and hashCode()
day: 2
minutes: 50
summary: Write correct equals and hashCode methods, explain the contract with its traps, and find the bugs that broken equality causes.
---
## In simple words

When are two things the same? Take two printed copies of one invoice. They are two pieces of paper, but they mean the same invoice.

Java has a question for each view:

- `a == b` asks: is it the same piece of paper? This is called **identity**.
- `a.equals(b)` asks: do they mean the same? This is called **equality**.

Java cannot know what "the same" means for your class. For an invoice it may be the invoice number. For an amount of money it is the value and the currency. So you define it by overriding `equals()`.

`hashCode()` gives a short number for an object, like the first letter on a card in an index box. Cards with the same meaning must have the same letter, or nobody finds them. Different cards may share a letter. The letter only makes the search faster.

This leads to the one rule everybody must know: **if two objects are equal, their hash codes must be equal too.** The opposite is not required.

## In detail

### The default

Every class inherits both methods from `Object`. The default `equals` compares identity. The default `hashCode` returns a number that belongs to this object and stays the same during its life. For services, threads and connections this is exactly right, so do not override it there.

### The contract of equals

| Rule | Meaning for non-null `a`, `b`, `c` |
|---|---|
| Reflexive | `a.equals(a)` is `true` |
| Symmetric | `a.equals(b)` and `b.equals(a)` give the same answer |
| Transitive | If `a` equals `b`, and `b` equals `c`, then `a` equals `c` |
| Consistent | The answer stays the same as long as the compared data does not change |
| Null | `a.equals(null)` is `false` and throws nothing |

### The contract of hashCode

1. During one run of the program, the number stays the same as long as the data used by `equals` does not change. It may differ in the next run.
2. Equal objects have equal hash codes.
3. Different objects **may** have equal hash codes. Good methods make this rare.

### A standard implementation

```java
public final class Customer {
    private final String email;
    private final int region;

    public Customer(String email, int region) {
        this.email = Objects.requireNonNull(email);
        this.region = region;
    }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        return o instanceof Customer other && region == other.region && email.equals(other.email);
    }

    @Override public int hashCode() {
        return 31 * email.hashCode() + region;
    }
}
```

If the class only carries data, a record does the same in one line:

```java
public record Customer(String email, int region) {}
```

### Which comparison for which field?

| Field type | In `equals` | In `hashCode` |
|---|---|---|
| `int`, `long`, `char`, `boolean`, … | `==` | `Integer.hashCode(x)`, `Long.hashCode(x)`, … |
| `double`, `float` | `Double.compare(a, b) == 0` | `Double.hashCode(x)` |
| Object that is never `null` | `a.equals(b)` | `a.hashCode()` |
| Object that may be `null` | `Objects.equals(a, b)` | `Objects.hashCode(a)` |
| Array | `Arrays.equals(a, b)` | `Arrays.hashCode(a)` |
| `BigDecimal` | Decide whether the scale matters | Must follow the same decision |
| Enum | `==` | `x.hashCode()` |

## Internal working

### How collections use both methods

A hash-based collection first uses the number, then the exact comparison:

```diagram flow Looking for an object in a HashSet
object -> hashCode() -> bucket -> same hash? -[yes]-> equals() -> found
```

If equal objects have different numbers, the search ends in the wrong bucket or stops at "same hash?". `equals()` is never called. This is why a missing `hashCode` is so confusing: your `equals` is correct, and a breakpoint inside it is never reached.

Lists do not use `hashCode`. `ArrayList.contains` calls `equals` on one element after the other. Sorted collections such as `TreeSet` use neither method. They ask `compareTo` or a comparator, and a result of 0 means "the same".

### Where the default number comes from

`Object.hashCode()` is not the memory address, because the garbage collector moves objects. HotSpot creates a pseudo-random number at the first call and keeps it in the object's header. You can always get this number with `System.identityHashCode(x)`, even if the class overrides `hashCode`.

### Combining fields

The usual formula is `result = 31 * result + fieldHash`, for one field after the other.

```diagram cells Why multiplying matters
formula | ("a", "b") | ("b", "a")
sum of both | 195 | *195, same number*
31 × first + second | 3105 | 3135
```

A plain sum ignores the order of fields. With the factor, each position has a different weight. The factor should be odd. An even factor pushes one bit out at the top in every step, and the influence of early fields disappears.

`Objects.hash(a, b, c)` uses the same formula. It is convenient, but it creates an array for the arguments and boxes primitive values. For most classes this does not matter. For a key in a very hot loop, write the formula yourself.

### What a record generates

The compiler adds `equals` and `hashCode` over all components, unless you write them yourself. Primitive components are compared with their wrapper's `compare` method, so `NaN` equals `NaN`. Reference components use `Objects.equals`. An array component is therefore compared by identity, which is rarely what you want.

## Real-world examples

- **Removing duplicates.** An import puts orders into a `HashSet`. Whether duplicates disappear depends only on these two methods.
- **Value types.** Money, email addresses, coordinates and date ranges have no identity. Two objects with the same content must be equal.
- **Tests.** `assertEquals(expected, actual)` calls `equals`. A class without it fails with a message that seems to show two identical objects.
- **Detecting changes.** An application saves a form only if the new version is not equal to the loaded one.
- **Entities.** Two objects loaded in different sessions can stand for the same database row. Here the id decides, not the content.

## Code walkthrough

The program compares three classes: one without the methods, one with only `equals`, and a record.

```java run
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Main {
    static final class Plain {
        final String iban;
        Plain(String iban) { this.iban = iban; }
    }

    static final class OnlyEquals {
        final String iban;
        OnlyEquals(String iban) { this.iban = iban; }
        @Override public boolean equals(Object o) {
            return o instanceof OnlyEquals other && iban.equals(other.iban);
        }
        @Override public int hashCode() { return System.identityHashCode(this); } // like the default
    }

    record Account(String iban) {}

    public static void main(String[] args) {
        System.out.println(new Plain("DE1").equals(new Plain("DE1")));

        OnlyEquals first = new OnlyEquals("DE1"), second = new OnlyEquals("DE1");
        System.out.println(first.equals(second) + " " + List.of(first).contains(second));
        Set<OnlyEquals> broken = new HashSet<>(List.of(first, second));
        System.out.println(broken.size());

        Set<Account> correct = new HashSet<>();
        System.out.println(correct.add(new Account("DE1")) + " " + correct.add(new Account("DE1")));
        System.out.println(correct);
    }
}
```

```text
false
true true
2
true false
[Account[iban=DE1]]
```

1. `Plain` inherits identity. Two objects with the same text are different.
2. `OnlyEquals` works with a direct comparison and with `List.contains`, because lists use only `equals`.
3. The `HashSet` stores both objects, although they are equal. Their hash codes differ, so the set never compares them. The method `hashCode` is written here only to show what the default does.
4. The record has both methods. The second `add` finds the equal account and returns `false`.

## Advantages and disadvantages

| Overriding both methods | |
|---|---|
| Advantage | Objects work as keys, in sets, in `contains` and in tests |
| Advantage | The meaning of "the same" is written in one place |
| Disadvantage | Each new field needs a decision and often a change in two methods |
| Disadvantage | Mutable fields make objects dangerous in hash collections |
| Disadvantage | Inheritance and the contract do not fit together well |

Not overriding is a valid choice too. It is right for objects with their own identity: services, controllers, sessions, locks.

## Comparison

| | `==` | `equals()` | `compareTo()` |
|---|---|---|---|
| Question | Same object? | Same meaning? | Smaller, same or greater? |
| Works with `null` | Yes | Not on the left side | No, throws an exception |
| Used by | Enums, identity checks | Lists, hash collections, tests | `TreeMap`, `TreeSet`, sorting |
| Can you define it? | No | Yes | Yes |

Ways to get both methods:

| Way | Good | Watch out |
|---|---|---|
| Record | No code, always complete | All components count; arrays by identity |
| IDE or by hand | Full control | Gets out of date when fields are added |
| `Objects.equals` and `Objects.hash` | Short, handles `null` | Creates an array for each hash |
| Lombok `@EqualsAndHashCode` | Follows new fields automatically | Uses all fields by default, including relations |

## Common mistakes

- **Writing `equals(Customer c)`.** This adds an overload and does not override. Collections call `equals(Object)`. The annotation `@Override` finds the error at compile time.
- **Overriding only one of the two methods.** The set or map then behaves in a random way.
- **Using mutable fields in `hashCode`.** The object is lost in a `HashSet` after a change.
- **Comparing arrays with `equals`.** This compares identity.
- **Comparing `Integer` objects with `==`.** It works for values from -128 to 127, because these are cached, and usually fails for larger ones.
- **Being too friendly.** A class whose `equals` also accepts a `String` breaks symmetry, since `String.equals` never accepts your class.
- **Following relations in both directions.** An order hashes its items, and each item hashes its order. The result is a `StackOverflowError`.

## Best practices

1. Use a record for plain values. It is the safest way.
2. Always write `@Override`, and always override both methods together.
3. Use exactly the same fields in both methods, or fewer in `hashCode`, but never more.
4. Make value classes `final`, with `final` fields.
5. Compare cheap fields first, and fields that differ often.
6. Do not do slow work in `equals`. `java.net.URL` may ask the network for the host name, which is a famous mistake. Use `URI`.
7. For JPA entities, use a business key or the id with a constant hash code.
8. Test the contract, for example with the EqualsVerifier library.

## Production scenarios

### Emails are sent twice

A `Set<Recipient>` should remove duplicates, but `Recipient` has only `equals`. Sometimes the test passes with a single element. In production, customers get two emails.

- **Check:** call `hashCode()` on two equal objects and compare.
- **Fix:** turn the class into a record, or add `hashCode`.
- **Prevent:** static analysis tools and compiler lint report a class that overrides only one method.

### One response time grows from milliseconds to seconds

A new key class returns `customerType.hashCode()`, and there are only three types. The program is correct but slow, because the map has three huge buckets. A thread dump shows `HashMap` methods or your `equals`. Include the customer number in the hash.

### A comparison job reports false differences

Prices from two systems are compared as `BigDecimal` with `equals`. One system sends `10.5`, the other `10.50`. These are not equal, because the scale differs. Bring both to one form, for example with `setScale`, before they become part of the object.

## Quick revision

- `==` is identity, `equals` is meaning.
- `equals`: reflexive, symmetric, transitive, consistent, `false` for `null`.
- Equal objects need equal hash codes. Equal hash codes prove nothing.
- Same fields in both methods. Never more in `hashCode` than in `equals`.
- `instanceof` allows subclasses, `getClass()` forbids them. A `final` class avoids the question.
- Records compare all components, arrays by identity, `NaN` as equal to `NaN`.
- `BigDecimal`: `2.0` and `2.00` are not equal, but `compareTo` returns 0.
- Do not store hash codes. They may change between runs.
- Entities: the id is `null` before saving, so it must not decide the hash code.
