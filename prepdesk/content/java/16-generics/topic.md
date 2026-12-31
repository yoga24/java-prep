---
title: Generics
day: 6
minutes: 55
summary: Explain type erasure and its limits, choose the right wildcard with PECS, and read or design generic APIs without unsafe casts.
---
## In simple words

**Generics** let you write a class or method for "some type" and choose the type later. `List<String>` is a list for texts, `List<Order>` is a list for orders. The class `List` is written only once.

Think of boxes with labels. Without a label, you can put anything into a box, and you find out what is inside only when you open it. With the label "glasses", nobody puts shoes in, and whoever opens the box knows what to expect.

The label is checked when the box is packed, not when it is opened. In Java this means: the **compiler** checks the types. If you try to put an `Integer` into a `List<String>`, the program does not compile.

Before Java 5 there were no labels. Every list held `Object`, and each read needed a cast such as `(String) list.get(0)`. A mistake appeared only at run time, often far away from its origin.

One fact explains most of the strange rules later: after compiling, the label is mostly gone. At run time, a `List<String>` is just a `List`.

## In detail

### The vocabulary

| Term | Example | Meaning |
|---|---|---|
| Type parameter | `T` in `class Box<T>` | A placeholder |
| Type argument | `String` in `Box<String>` | The chosen type |
| Bounded type | `<T extends Comparable<T>>` | `T` must be a subtype of the bound |
| Wildcard | `List<?>`, `List<? extends Number>` | Some unknown type |
| Raw type | `List` without brackets | Old code from before Java 5 |
| Generic method | `static <T> T first(List<T> list)` | A method with its own type parameter |

Type arguments must be reference types. `List<int>` is not possible, so you use `List<Integer>`.

### Invariance

`Integer` is a subtype of `Number`. But `List<Integer>` is **not** a subtype of `List<Number>`. If it were, you could add a `Double` through the second type and destroy the first list.

```diagram tree Subtypes with wildcards
List<?>
  List<? extends Number>
    List<Number>
    List<Integer>
    List<Double>
  List<? super Integer>
    List<Integer>
    List<Number>
    List<Object>
```

### Wildcards and PECS

A wildcard makes a method accept more types. The rule is called **PECS: producer extends, consumer super**.

- A parameter that **gives** you values is a producer: `List<? extends Number>`. You can read a `Number`. You cannot add anything except `null`.
- A parameter that **takes** values from you is a consumer: `List<? super Integer>`. You can add an `Integer`. When reading, you get only `Object`.
- If you do both with the same parameter, use the exact type: `List<T>`.

### Bounds

`<T extends Number>` allows you to call the methods of `Number` on a `T`. Several bounds are joined with `&`: `<T extends Number & Comparable<T>>`. A class must come first, interfaces follow.

`super` exists only for wildcards, not for type parameters.

## Internal working

### Type erasure

The compiler checks all types and then removes them from the code:

- An unbounded `T` becomes `Object`.
- `T extends Number` becomes `Number`, the first bound.
- `List<String>` becomes `List`.
- Where a value leaves generic code, the compiler inserts a **cast**.

```diagram flow What happens to String s = list.get(0)
source: List<String> -[type check]-> compiler
compiler -[erase]-> class file: List.get returns Object
class file: List.get returns Object -[inserted cast]-> String
```

The reason was compatibility. In 2004, huge amounts of Java code used raw collections. With erasure, old and new code could work together in the same program without a second set of collection classes.

### What erasure makes impossible

- `new T()` and `new T[10]`, because the type is not known at run time.
- `x instanceof T`, and `x instanceof List<String>` if `x` is only known as `Object`.
- Two overloads `void send(List<String> x)` and `void send(List<Integer> x)`: both become `send(List)`.
- A static field of type `T`: there is only one class for all type arguments.
- Generic exception classes, because `catch` needs the type at run time.

### Bridge methods

`class Price implements Comparable<Price>` contains `compareTo(Price)`. But after erasure, the interface asks for `compareTo(Object)`. So the compiler adds a hidden method that casts and calls yours:

```diagram layers Methods in the class file of Price
compareTo(Price): your code
compareTo(Object): bridge, casts to Price and calls the method above
```

### What survives

Erasure removes types from **running code and objects**. The declarations stay in the class file as extra information. Reflection can read that a field is declared as `List<String>`, or that a class extends `Base<Order>`. JSON libraries and dependency injection frameworks use this.

## Real-world examples

- **Repositories.** `interface Repository<T, ID>` with `Optional<T> findById(ID id)` gives each entity a typed repository without repeated code.
- **Results.** `Page<T>` or `ApiResponse<T>` wraps any content with paging or status data.
- **Comparators.** `Comparator<? super T>` in `List.sort` lets you sort a list of `Manager` with a comparator for `Employee`.
- **JSON.** Jackson needs `new TypeReference<List<Order>>() {}`, because `List<Order>.class` does not exist.
- **Builders.** A base builder with `<B extends Builder<B>>` returns the right builder type from each method.

## Code walkthrough

A small price store shows a bounded type, both wildcards and a generic method.

```java run
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

public class Main {
    interface Priced { long cents(); }
    record Book(String title, long cents) implements Priced {}
    record Lamp(int watts, long cents) implements Priced {}

    static class Shelf<T extends Priced> {
        private final List<T> items = new ArrayList<>();

        void addAll(Collection<? extends T> source) {
            for (T item : source) items.add(item);
        }
        void copyTo(Collection<? super T> target, Predicate<? super T> filter) {
            for (T item : items) if (filter.test(item)) target.add(item);
        }
        long total() {
            long sum = 0;
            for (T item : items) sum += item.cents();
            return sum;
        }
    }

    static <T extends Priced> T cheapest(List<? extends T> items) {
        T best = items.getFirst();
        for (T item : items) if (item.cents() < best.cents()) best = item;
        return best;
    }

    public static void main(String[] args) {
        List<Book> books = List.of(new Book("Java", 4500), new Book("SQL", 3000));
        List<Lamp> lamps = List.of(new Lamp(40, 2500));

        Shelf<Priced> shelf = new Shelf<>();
        shelf.addAll(books);
        shelf.addAll(lamps);
        System.out.println(shelf.total());

        List<Object> report = new ArrayList<>();
        Predicate<Object> all = x -> true;
        shelf.copyTo(report, all);
        System.out.println(report.size());

        Book book = cheapest(books);
        System.out.println(book.title());
        System.out.println(books.getClass() == List.of(1, 2).getClass());
    }
}
```

```text
10000
3
SQL
true
```

1. `Shelf<T extends Priced>` accepts only types with a price. So `total` may call `item.cents()`.
2. `addAll` reads from its parameter: a **producer**, therefore `extends`. A `Shelf<Priced>` can take a `List<Book>`. With `Collection<T>` the call would not compile.
3. `copyTo` writes into its parameter: a **consumer**, therefore `super`. A `List<Object>` may receive priced items.
4. The predicate also consumes a `T`. A test for any `Object` is good enough.
5. `cheapest` is a generic method. The compiler infers `T` as `Book`, so the result needs no cast.
6. The last line shows erasure. A list of books and a list of numbers have the same class at run time.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| Type errors are found by the compiler | The type arguments are not available at run time |
| No casts in normal code | No primitive types, so numbers are boxed |
| One implementation for many types | Error messages can be long and hard to read |
| Signatures document what a method needs | Wildcards need practice |
| Old and new code work together | Raw types and unchecked casts can still break the safety |

## Comparison

| | `List<Object>` | `List<?>` | `List` (raw) | `List<T>` |
|---|---|---|---|---|
| Meaning | A list for all objects | A list of one unknown type | No type check | The type is chosen by the caller |
| Accepts a `List<String>` | No | Yes | Yes | Yes |
| `add("x")` | Yes | No, only `null` | Yes, with a warning | Only a `T` |
| `get(0)` returns | `Object` | `Object` | `Object` | `T` |
| Use it for | Really mixed content | Methods that do not need the type | Old code only | Methods that connect types |

Arrays and generics behave in opposite ways:

| | Arrays | Generics |
|---|---|---|
| Subtypes | `Integer[]` is a `Number[]` | `List<Integer>` is not a `List<Number>` |
| Type known at run time | Yes | No |
| Wrong element is found | At run time, `ArrayStoreException` | By the compiler |

## Common mistakes

- **Using raw types in new code.** One raw variable turns off the checks for everything it touches.
- **Ignoring "unchecked" warnings.** Each one marks a place where the compiler cannot promise safety.
- **Declaring a parameter as `List<Object>`** to accept every list. It accepts only `List<Object>`. Use `List<?>`.
- **Returning a wildcard type.** `List<? extends Order> find()` forces every caller to deal with the wildcard.
- **Casting to `T` and feeling safe.** `(T) value` checks nothing at run time. The error appears later in another method.
- **Expecting `list.remove(1)` on a `List<Integer>` to remove the number 1.** It removes the element at index 1.
- **Shadowing.** `class Box<T> { <T> void put(T x) {} }` declares a second, independent `T`.

## Best practices

1. Never use raw types. Use `List<?>` if you do not know the type. The exceptions are class literals such as `List.class`.
2. Use wildcards in parameters of public methods, following PECS. Do not use them in return types.
3. Prefer lists to generic arrays.
4. Keep `@SuppressWarnings("unchecked")` as small as possible, on one variable, with a comment that says why it is safe.
5. Use a bounded type if you need methods of the type. Do not cast inside.
6. Pass a `Class<T>` or a `Supplier<T>` when you need the type or a new object at run time.
7. If a type parameter appears only once in a method signature, a wildcard is usually simpler.
8. Use names that help: `T` for a type, `E` element, `K` and `V` key and value, `R` result.

## Production scenarios

### A ClassCastException in a line without a cast

The stack trace points to `for (String name : names)`. The cast was inserted by the compiler. Somewhere else, a raw type or an unchecked cast put an `Integer` into the list. This is **heap pollution**. The wrong line is not the one in the trace. Search for unchecked warnings, or wrap the list with `Collections.checkedList` during the search. It then fails at the moment of the wrong `add`.

### JSON gives maps instead of objects

`mapper.readValue(json, List.class)` returns a list of `LinkedHashMap`, and the first use as an `Order` fails. The library cannot know the element type. Pass a type token: `new TypeReference<List<Order>>() {}`.

### A library update causes AbstractMethodError or NoSuchMethodError

A generic method of a base class got a new bound, for example from `<T>` to `<T extends Event>`. The source code of all callers still compiles, but the erased signature changed from `Object` to `Event`. Classes that were compiled against the old version do not find the method. Compile all modules together, or keep the old erasure.

## Quick revision

- Types are checked by the compiler and erased afterwards. The compiler inserts casts.
- `T` becomes `Object` or its first bound.
- Generics are invariant, arrays are covariant.
- PECS: producer `extends`, consumer `super`, both means the exact type.
- `List<?>` is a safe unknown type. Raw `List` turns off checks.
- No `new T()`, no `new T[n]`, no `instanceof T`, no generic exceptions, no static `T`.
- Bridge methods keep overriding correct after erasure.
- Heap pollution: a variable holds an object with the wrong type arguments.
- `@SafeVarargs` is a promise by the author of the method, not a check.
- Declarations survive in the class file, so reflection and type tokens work.
