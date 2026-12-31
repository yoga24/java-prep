## Why does Java have generics?
id: why-generics
level: basic
type: concept

### Short answer
Generics let you write one class or method for many types, and the compiler still checks each use. `List<String>` accepts only strings, and `get` returns a `String` without a cast. Before Java 5, collections held `Object`, and type mistakes appeared only at run time as a `ClassCastException`.

### Explanation
There are three benefits:

1. **Early errors.** Adding an `Integer` to a list of names does not compile. Without generics, the program fails later, at the place that reads the element.
2. **No casts.** The compiler inserts them, and it has proved that they are correct.
3. **Better signatures.** `Map<CustomerId, List<Order>>` explains itself. `Map` does not.

The promise has a condition: the program must compile without **unchecked** warnings. The compiler then promises that its inserted casts do not fail. One raw type or one unchecked cast removes this guarantee.

Generics do not make programs faster by themselves. The casts still exist at run time, and `List<Integer>` still stores objects.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    @SuppressWarnings({"rawtypes", "unchecked"})
    static String oldStyle() {
        List names = new ArrayList();
        names.add("Mia");
        names.add(42);
        try {
            return (String) names.get(1);
        } catch (ClassCastException e) {
            return "fails at run time";
        }
    }
    static String newStyle() {
        List<String> names = new ArrayList<>();
        names.add("Mia");
        return names.get(0).toUpperCase();
    }
    public static void main(String[] args) {
        System.out.println(oldStyle());
        System.out.println(newStyle());
    }
}
```
```text
fails at run time
MIA
```

### Remember
- Type checks move from run time to compile time.
- The compiler writes the casts for you.
- The guarantee holds only without unchecked warnings.

### Common wrong answers
- "Generics exist to improve speed." They exist for safety and reuse.
- "Generics are like C++ templates." C++ creates code for each type. Java has one class for all type arguments.

### Follow-ups
- **What is the diamond operator?** `new ArrayList<>()`, since Java 7. The compiler infers the type arguments. Since Java 9 it also works with anonymous classes.
- **Can you use primitive types as arguments?** No, only reference types. For large amounts of numbers, use arrays or primitive streams.

## What is type erasure, and what are its consequences?
id: type-erasure
level: intermediate
type: concept

### Short answer
The compiler checks generic types and then removes them. `T` becomes `Object` or its first bound, `List<String>` becomes `List`, and casts are inserted where values are used. So at run time you cannot ask for the type argument. This is why `new T()`, `instanceof T` and generic arrays are not allowed.

### Explanation
The reason was migration. Raw collections were used everywhere in 2004. With erasure, a library could become generic, and old callers continued to work without being compiled again.

The consequences you should be able to name:

- One class object: `new ArrayList<String>().getClass()` equals `new ArrayList<Integer>().getClass()`.
- No `new T()`. Pass a `Supplier<T>`.
- No overloads that differ only in type arguments.
- No `catch (T e)` and no generic subclass of `Throwable`.
- Casts to `T` are **unchecked**. They do nothing at that point.

What is often forgotten: declarations are **not** erased from the class file. The type of a field, a method parameter or a superclass can be read with reflection. Only objects do not know their type arguments.

Compare with C#, where type arguments exist at run time. This allows `new T()` with a constraint and lists of plain numbers. The price was a second set of collection classes next to the old ones.

### Example
```java run
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class Main {
    static <T> List<T> create(int n, Supplier<T> factory) {
        List<T> list = new ArrayList<>();
        for (int i = 0; i < n; i++) list.add(factory.get());
        return list;
    }
    public static void main(String[] args) throws Exception {
        System.out.println(new ArrayList<String>().getClass() == new ArrayList<Integer>().getClass());
        System.out.println(List.class.getMethod("get", int.class).getReturnType().getSimpleName());
        System.out.println(create(2, StringBuilder::new).size());
    }
}
```
```text
true
Object
2
```

### Remember
- Check first, erase afterwards, insert casts.
- Objects do not know their type arguments. Declarations do.
- `Supplier<T>` replaces `new T()`.

### Common wrong answers
- "Generics are only comments for the compiler." They also influence the generated casts, bridge methods and class file signatures.
- "Every T becomes Object." With a bound it becomes the first bound.

### Follow-ups
- **Is instanceof List<String> never allowed?** Since Java 16 it is allowed if the compiler can prove it, for example `list instanceof ArrayList<String> a` for a variable of type `List<String>`.
- **What is a reifiable type?** A type that is completely known at run time: `String`, `List`, `List<?>` or `int[]`. `List<String>` is not reifiable.

## What are bounded type parameters?
id: bounded-types
level: basic
type: concept

### Short answer
A bound limits which types can be used for a type parameter: `<T extends Number>` accepts `Integer` or `BigDecimal`, but not `String`. In return, the code may call the methods of the bound on a `T`. Several bounds are possible with `&`, for example `<T extends Number & Comparable<T>>`.

### Explanation
Without a bound, a `T` offers only the methods of `Object`. The bound gives the compiler more knowledge.

Rules:

- `extends` is used for classes and interfaces.
- A class must be the **first** bound, and there can be only one class.
- The first bound decides the erasure. This is why `Collections.max` is declared with `<T extends Object & Comparable<? super T>>`. The erased return type stays `Object`, as in the version from before generics, so old compiled programs still work.
- There is no `<T super Integer>`. A lower bound would allow no additional method calls. It exists only for wildcards.

When do you use a bound, and when the type itself? `long total(List<? extends Priced> items)` needs no type parameter. A type parameter is useful when the type appears again, for example in the result: `<T extends Priced> T cheapest(List<T> items)`. The caller gets a `Book` back, not only something `Priced`.

### Example
```java run
import java.util.List;

public class Main {
    static <T extends Number & Comparable<T>> String describe(List<T> values) {
        T max = values.getFirst();
        double sum = 0;
        for (T v : values) {
            if (v.compareTo(max) > 0) max = v;
            sum += v.doubleValue();
        }
        return "max " + max + ", sum " + sum;
    }
    public static void main(String[] args) {
        System.out.println(describe(List.of(3, 9, 4)));
        System.out.println(describe(List.of(1.5, 0.5)));
    }
}
```
```text
max 9, sum 16.0
max 1.5, sum 2.0
```

### Remember
- A bound limits the types and unlocks methods.
- Class first, then interfaces.
- Use a type parameter if the type appears more than once.

### Common wrong answers
- "For interfaces you write implements." In bounds it is always `extends`.
- "`<T extends Number>` accepts a mix of Integer and Double." It does, but then `T` is a common parent type and not `Integer` or `Double`.

### Follow-ups
- **Can a type parameter be bounded by another one?** Yes: `<T, S extends T>`. It must be the only bound in that case.
- **What happens without an explicit bound?** The bound is `Object`.

## What is a generic method, and how does type inference work?
id: generic-methods
level: basic
type: concept

### Short answer
A generic method declares its own type parameter before the return type: `static <T> T first(List<T> list)`. The class does not have to be generic. The compiler usually infers `T` from the arguments and from the expected result. If it cannot, you write it explicitly: `Collections.<String>emptyList()`.

### Explanation
Use a generic method when types in the signature are connected: two parameters, or a parameter and the result. If `T` appears only once, a wildcard says the same: `static int size(List<?> list)`.

Inference uses:

1. The types of the arguments.
2. The **target type**, for example the variable on the left side or, since Java 8, the parameter of the surrounding call.
3. The bounds.

If the arguments differ, the compiler searches for a common parent type. `List.of(1, 2.5)` gives a list whose element type is a mixture of `Number` and `Comparable`. With `var`, this strange type is kept, so write the type you want.

In a chain of calls, there is no target type for the first call. `new ArrayList<>().stream()` is a stream of `Object`. This explains many confusing messages about comparators, such as in `comparing(x -> x.name()).reversed()`.

A static method cannot use the type parameter of its class, because that belongs to an instance. It must declare its own.

### Example
```java run
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class Main {
    static <K, V> V require(Map<? super K, ? extends V> map, K key) {
        V value = map.get(key);
        if (value == null) throw new IllegalArgumentException("unknown key " + key);
        return value;
    }
    static int count(List<String> names) { return names.size(); }

    public static void main(String[] args) {
        String city = require(Map.of(10115, "Berlin"), 10115);
        System.out.println(city);
        System.out.println(count(Collections.emptyList()));
        List<Number> mixed = List.of(1, 2.5);
        System.out.println(mixed);
    }
}
```
```text
Berlin
0
[1, 2.5]
```

### Remember
- The type parameter stands before the return type.
- Inference uses arguments, target type and bounds.
- Only one use of `T`? Take a wildcard.

### Common wrong answers
- "A generic method must be in a generic class." They are independent. Most methods in `Collections` are generic, and the class is not.
- "The type is decided at run time from the object." Inference is done completely by the compiler, with declared types.

### Follow-ups
- **What happens if a method declares a T that the class already has?** The method's `T` hides the other one. They are two different types with one name, which is almost always a mistake.
- **Can constructors be generic?** Yes, a constructor can declare its own type parameters, but this is very rare.

## Why is List of Integer not a subtype of List of Number?
id: invariance
level: basic
type: tricky

### Short answer
Because a `List<Number>` promises that you can add any `Number`, for example a `Double`. A `List<Integer>` cannot keep this promise. If the assignment were allowed, a `Double` could end up in a list of integers. So generic types are invariant. If you only read, use `List<? extends Number>`.

### Explanation
Arrays made the other choice. `Integer[]` is a subtype of `Number[]`. This was useful before generics, for methods such as `Arrays.sort(Object[])`. The price is a check at run time for each stored reference, and an `ArrayStoreException` if it fails.

Generic types cannot make this check, because the type is erased. So the compiler has to refuse the assignment.

The rule is about the type **argument**. The class part still follows inheritance: `ArrayList<Integer>` is a subtype of `List<Integer>` and of `Collection<Integer>`.

In daily work this appears as "incompatible types" for a method such as `void print(List<Object> items)`. Many people try to cast. The right solution is to change the parameter to `List<?>`.

### Example
```java error
List<Integer> ids = new ArrayList<>();
List<Number> numbers = ids;
numbers.add(3.14);
```

The compiler stops at the second line. With arrays, the same mistake is found only when the program runs:

```java run
public class Main {
    public static void main(String[] args) {
        Integer[] ids = {1, 2};
        Number[] numbers = ids;
        try {
            numbers[0] = 3.14;
        } catch (ArrayStoreException e) {
            System.out.println("refused: " + e.getMessage());
        }
    }
}
```
```text
refused: java.lang.Double
```

### Remember
- Generics are invariant, arrays are covariant.
- `List<? extends Number>` accepts the integer list for reading.
- `ArrayList<X>` is still a `List<X>`.

### Common wrong answers
- "Integer is not a subtype of Number." It is. The lists are the problem.
- "A cast solves it." The direct cast does not compile. A detour through a raw type compiles and causes heap pollution.

### Follow-ups
- **What does covariant mean?** The container follows its elements: a subtype of the element gives a subtype of the container.
- **Is List.of(1, 2) assignable to List<Number>?** Yes. The compiler infers `Number` from the target. No conversion between list types takes place.

## What is the difference between List, List of Object and List of wildcard?
id: raw-object-wildcard
level: intermediate
type: concept

### Short answer
`List<Object>` is a list that may hold everything, and only another `List<Object>` can be assigned to it. `List<?>` is a list of one unknown type: every list fits, but you can add only `null`. Raw `List` turns the type checks off. It exists for old code, and new code should not use it.

### Explanation
Think of the question each type answers:

- `List<Object>`: "I really want to mix types."
- `List<?>`: "I do not care which type it is." For example `size`, `clear`, `contains` or printing.
- `List`: "I am from before 2004."

The difference between `List<?>` and raw `List` is safety. With the wildcard, the compiler refuses `add("x")`, because the unknown type could be `Integer`. With the raw type, it allows the call and only gives a warning.

Raw types have an effect that surprises people: they erase **everything** in the class, also type parameters that have nothing to do with the class. If `Box<T>` has a method `List<String> notes()`, then a raw `Box` returns a raw `List`.

Raw types are correct in two places: class literals (`List.class`, because `List<String>.class` does not exist), and old style `instanceof List`. Even there, `instanceof List<?> l` is better.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static class Box<T> {
        List<String> notes() { return List.of("fragile"); }
    }
    static int size(List<?> list) { return list.size(); }

    @SuppressWarnings({"rawtypes", "unchecked"})
    static void addRaw(List list) { list.add(42); }

    public static void main(String[] args) {
        List<String> names = new ArrayList<>(List.of("Mia"));
        addRaw(names);
        System.out.println(size(names) + " " + names);
        String note = new Box<Integer>().notes().get(0);
        System.out.println(note);
    }
}
```
```text
2 [Mia, 42]
fragile
```

With a raw `Box`, the line with `notes()` would not compile, because `get(0)` would return `Object`.

### Remember
- `List<?>`: safe, any list, almost no adding.
- `List<Object>`: only for mixed content.
- Raw types: only for old code and class literals.

### Common wrong answers
- "List<?> and List<Object> are the same." You can pass a `List<String>` only to the first.
- "List<?> is read-only." You can still call `clear` or `remove`. Only adding needs the type.

### Follow-ups
- **Why did Java keep raw types?** Old programs had to compile and run without changes.
- **What does the compiler option -Xlint:all show?** Among other things, `rawtypes` and `unchecked` warnings. Many teams treat them as errors with `-Werror`.

## Explain PECS with an example from the JDK
id: pecs
level: intermediate
type: concept

### Short answer
PECS means "producer extends, consumer super". If a parameter gives me values, I use `? extends T`. If it takes values from me, I use `? super T`. The best example is `Collections.copy(List<? super T> dest, List<? extends T> src)`: the source produces elements, the destination consumes them.

### Explanation
The point of view matters. Look from **inside the method** at the parameter.

- `List<? extends Number> src`: whatever the real type is, every element is a `Number`. Reading is safe. Adding is not, because the list may be a `List<Double>`.
- `List<? super Integer> dest`: the list may be one of `Integer`, `Number` or `Object`. An `Integer` fits into all of them. Reading gives only `Object`.

Functions follow the same rule. A `Predicate<? super T>` consumes a `T`. A `Function<? super T, ? extends R>` consumes a `T` and produces an `R`. That is the signature of `Stream.map`. A comparator consumes two values, therefore `Comparator<? super T>`.

Wildcards belong in **parameters**. In a return type they move the problem to the caller. The caller of a well-designed API does not have to think about wildcards.

Inside your own private code, exact types are often enough. The flexibility matters for libraries and shared modules.

### Example
```java run
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class Main {
    static class Employee {
        final String name;
        Employee(String name) { this.name = name; }
        @Override public String toString() { return name; }
    }
    static class Manager extends Employee {
        Manager(String name) { super(name); }
    }
    static <T> void copyIf(List<? extends T> source, List<? super T> target, int minLength) {
        for (T item : source) if (item.toString().length() >= minLength) target.add(item);
    }
    public static void main(String[] args) {
        List<Manager> managers = new ArrayList<>(List.of(new Manager("Tom"), new Manager("Anna")));
        Comparator<Employee> byName = Comparator.comparing(e -> e.name);
        managers.sort(byName);
        List<Object> all = new ArrayList<>();
        copyIf(managers, all, 4);
        System.out.println(managers + " " + all);
    }
}
```
```text
[Anna, Tom] [Anna]
```

`managers.sort(byName)` works only because `sort` takes a `Comparator<? super Manager>`.

### Remember
- Producer `extends`, consumer `super`.
- Both reading and writing: no wildcard.
- Wildcards in parameters, not in results.

### Common wrong answers
- "extends means I can add subclasses." It is the opposite. `extends` blocks adding.
- "super means the list contains only parent objects." It says something about the declared type of the list, not about the elements in it.

### Follow-ups
- **Why can you add null to a List<? extends Number>?** `null` belongs to every reference type, so it fits in any case.
- **What does Comparable look like under PECS?** A `Comparable` consumes values. So the most flexible bound is `<T extends Comparable<? super T>>`.

## How do you write a swap method for a list of unknown type?
id: wildcard-capture
level: intermediate
type: tricky

### Short answer
`void swap(List<?> list, int i, int j)` looks simple, but `list.set(i, list.get(j))` does not compile. `get` returns some unknown type, and the compiler cannot prove that it is the type `set` expects. The solution is a private generic helper method. Calling it captures the wildcard as a real type `T`.

### Explanation
For each use of a wildcard expression, the compiler invents a new name, such as `capture#1 of ?`. The result of `get` and the parameter of `set` have two different captures. The compiler does not compare them, although a human sees that it is the same list.

In a helper method `<T> void swapHelper(List<T> list, ...)`, the capture gets the name `T` once. Now `get` and `set` use the same `T`.

Which signature should be public? Both `<T> void swap(List<T> list, int i, int j)` and the wildcard version accept exactly the same lists. In the public signature, `T` would appear only once, so the wildcard is simpler for the reader. The JDK does it this way in `Collections.swap`. Its source uses a raw type inside instead of a helper, with a comment about it.

Error messages with `capture#1 of ?` are the practical reason to know this topic.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static void swap(List<?> list, int i, int j) { swapHelper(list, i, j); }

    private static <T> void swapHelper(List<T> list, int i, int j) {
        T old = list.get(i);
        list.set(i, list.get(j));
        list.set(j, old);
    }
    public static void main(String[] args) {
        List<String> steps = new ArrayList<>(List.of("pay", "pack", "ship"));
        swap(steps, 0, 2);
        System.out.println(steps);
    }
}
```
```text
[ship, pack, pay]
```

The direct version is refused:

```java error
static void swap(List<?> list, int i, int j) {
    Object old = list.get(i);
    list.set(i, list.get(j));
    list.set(j, old);
}
```

### Remember
- Each use of a wildcard gets its own capture.
- A generic helper gives the unknown type a name.
- `capture of ?` in a message means: the compiler lost the connection.

### Common wrong answers
- "Cast to List<Object>." It compiles only with an unchecked warning, and it hides the idea.
- "Use List<Object> as the parameter." Then a `List<String>` cannot be passed.

### Follow-ups
- **When does capture not work?** With nested wildcards. A `List<List<?>>` cannot be captured as `List<List<T>>`, because each inner list may have another type.
- **Is there a cost at run time?** One more small method call, which the JIT compiler normally removes.

## What does this program print? Class objects and overloads
id: output-erasure-overload
level: basic
type: output

```java
import java.util.ArrayList;
import java.util.List;

public class Main {
    static String type(Object o) { return "object"; }
    static String type(Integer i) { return "integer"; }
    static String type(List<?> l) { return "list"; }

    static <T> String direct(T value) { return type(value); }
    static <T extends Integer> String bounded(T value) { return type(value); }

    public static void main(String[] args) {
        System.out.println(new ArrayList<String>().getClass().getSimpleName());
        System.out.println(direct(5) + " " + bounded(5) + " " + type(5));
        System.out.println(direct(List.of(1)) + " " + type(List.of(1)));
    }
}
```

### Short answer
It prints `ArrayList`, then `object integer integer`, then `object list`. The overload is chosen when the method `direct` is compiled. There, the compiler knows only that `value` is a `T`, which means `Object`. In `bounded` it knows that `T` is an `Integer`.

### Explanation
Two mechanisms are easy to confuse:

- **Overloading** is decided by the compiler with declared types.
- **Overriding** is decided at run time by the real class of the object.

A generic method is compiled once. There is no separate version for `T = Integer`. In C++, a template would be compiled for each type, and the answer would be different.

The class name has no type argument, because the object does not know it.

This has a practical side. A generic logging or conversion method that calls overloaded methods will always reach the `Object` version. If the behavior must depend on the real type, use a `switch` with patterns, or a method of the object itself.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static String type(Object o) { return "object"; }
    static String type(Integer i) { return "integer"; }
    static String type(List<?> l) { return "list"; }

    static <T> String direct(T value) { return type(value); }
    static <T extends Integer> String bounded(T value) { return type(value); }

    public static void main(String[] args) {
        System.out.println(new ArrayList<String>().getClass().getSimpleName());
        System.out.println(direct(5) + " " + bounded(5) + " " + type(5));
        System.out.println(direct(List.of(1)) + " " + type(List.of(1)));
    }
}
```
```text
ArrayList
object integer integer
object list
```

### Remember
- Overloads: compiler, declared type.
- One compiled version for all type arguments.
- The bound decides what the compiler knows.

### Common wrong answers
- "direct(5) gives integer, because T is Integer in this call." This is known at the call, but not inside the method.
- "The first line is ArrayList<String>." Objects have no type arguments.

### Follow-ups
- **How do you make direct react to the real type?** With `value instanceof Integer`, or a `switch` with type patterns.
- **What would type(null) do?** It does not compile. `Integer` and `List` both fit, and neither is more specific.

## What does this program print? A polluted list
id: output-heap-pollution
level: intermediate
type: output

```java
import java.util.ArrayList;
import java.util.List;

public class Main {
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void load(List target) { target.add("a-1"); target.add(7); }

    public static void main(String[] args) {
        List<String> skus = new ArrayList<>();
        load(skus);
        System.out.println(skus.size());
        System.out.println(skus);
        Object second = skus.get(1);
        System.out.println(second);
        try {
            String s = skus.get(1);
            System.out.println(s);
        } catch (ClassCastException e) {
            System.out.println("ClassCastException");
        }
    }
}
```

### Short answer
It prints `2`, `[a-1, 7]`, `7` and `ClassCastException`. The raw type lets an `Integer` into the list. Nothing fails until the value is used as a `String`, because only there the compiler inserted a cast.

### Explanation
A variable of type `List<String>` that points to a list with an `Integer` is called **heap pollution**.

Why does each line behave as it does?

1. `size` and `toString` do not need the element type. No cast, no failure.
2. `Object second = skus.get(1)` needs no cast to `String`, so the compiler does not insert one.
3. `String s = skus.get(1)` contains a hidden cast. It fails.

In a real system, the distance between cause and failure is the problem. The list may be filled at startup and read hours later in another module. The stack trace shows only the reader.

To find the writer, wrap the list during the search: `Collections.checkedList(new ArrayList<>(), String.class)`. It checks each element when it is added.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void load(List target) { target.add("a-1"); target.add(7); }

    public static void main(String[] args) {
        List<String> skus = new ArrayList<>();
        load(skus);
        System.out.println(skus.size());
        System.out.println(skus);
        Object second = skus.get(1);
        System.out.println(second);
        try {
            String s = skus.get(1);
            System.out.println(s);
        } catch (ClassCastException e) {
            System.out.println("ClassCastException");
        }
    }
}
```
```text
2
[a-1, 7]
7
ClassCastException
```

### Remember
- Raw types and unchecked casts cause pollution.
- The failure appears at the inserted cast.
- `Collections.checkedList` finds the guilty `add`.

### Common wrong answers
- "The add(7) call fails." At run time the list accepts every object.
- "Line three fails too." The target type is `Object`, so there is no cast.

### Follow-ups
- **Does System.out.println(skus.get(1)) work here?** No. The compiler chooses `println(String)`, inserts a cast and the call fails.
- **Which compiler flag shows the cause?** `-Xlint:unchecked`, and `-Xlint:rawtypes` for the raw parameter.

## Which methods cannot be overloaded because of erasure?
id: name-clash
level: intermediate
type: tricky

### Short answer
Methods whose parameters are equal after erasure. `void send(List<Order> x)` and `void send(List<Customer> x)` both become `send(List)`, so the compiler reports a name clash. Give them different names, or use one generic method.

### Explanation
The class file identifies a method by its name and its erased parameter types. Two methods with the same description cannot exist in one class.

The same reason is behind a few other rules:

- A class cannot implement both `Comparable<Order>` and `Comparable<Invoice>`. It would need two methods `compareTo`, and both would need a bridge `compareTo(Object)`.
- A class `Box<T>` cannot declare `boolean equals(T other)`. After erasure it is `equals(Object)`, but it does not override the one from `Object`. This is a name clash.
- A method `void add(T x)` next to `void add(Object x)` clashes for an unbounded `T`.

Different names are normally better than tricks. `sendOrders` and `sendCustomers` are clear for readers. Frameworks that find handlers by type, such as event listeners, solve it with one class or one annotated method for each event type.

### Example
```java error
class Mailer {
    void send(List<Integer> orderIds) { }
    void send(List<String> addresses) { }
}
```

This version works, because the first parameter types differ after erasure:

```java
class Mailer {
    void send(List<Integer> orderIds) { }
    void send(Set<String> addresses) { }
    <T extends Number> void log(T value) { }
    <T extends CharSequence> void log(T value) { }
}
```

### Remember
- Same erased parameters: name clash.
- Different bounds give different erasures.
- One class can implement a generic interface only once.

### Common wrong answers
- "Different return types solve it." The compiler does not accept this in source code. Overloads must differ in parameters.
- "It is only a warning." It is an error.

### Follow-ups
- **How can one class compare with two types?** Use `Comparator` objects instead of implementing `Comparable` twice.
- **Why do two log methods with different bounds work?** They erase to `log(Number)` and `log(CharSequence)`.

## Why can you not create an array of a generic type?
id: generic-arrays
level: intermediate
type: concept

### Short answer
An array knows its element type at run time and checks each element that is stored. A generic type is erased, so the check would not work. For this reason `new T[10]` and `new List<String>[10]` do not compile. Use a `List`, or create an `Object[]` and cast it in one controlled place.

### Explanation
Imagine that `new List<String>[1]` were allowed. An `Object[]` variable could point to it, because arrays are covariant. Then a `List<Integer>` could be stored. The array check sees only `List` and accepts it. Later, reading a `String` fails. The compiler prevents this at the beginning.

If you need an array inside a generic class, there are two known ways:

1. **`E[] items = (E[]) new Object[n];`** The cast is unchecked. It is safe only if the array never leaves the class. The real type is `Object[]`. If you return it as `E[]`, the caller gets a `ClassCastException`.
2. **`Object[] items`**, and a cast when reading an element. This is what `ArrayList` does.

If the caller needs a real array of the correct type, you need a class object or a function: `Array.newInstance(type, n)` or `IntFunction<T[]>`. This is why `toArray(String[]::new)` exists on streams and, since Java 11, on collections.

`new List<?>[10]` is allowed, because an unbounded wildcard type is fully known at run time.

### Example
```java run
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;

public class Main {
    @SuppressWarnings("unchecked")
    static <T> T[] unsafe(int n) { return (T[]) new Object[n]; }

    static <T> T[] filled(int n, T value, IntFunction<T[]> creator) {
        T[] array = creator.apply(n);
        Arrays.fill(array, value);
        return array;
    }
    public static void main(String[] args) {
        try {
            String[] names = Main.<String>unsafe(3);
            System.out.println(names.length);
        } catch (ClassCastException e) {
            System.out.println("Object[] is not a String[]");
        }
        String[] ok = filled(2, "x", String[]::new);
        System.out.println(ok.getClass().getSimpleName() + " " + Arrays.toString(ok));
        System.out.println(List.of("a", "b").toArray(String[]::new).length);
    }
}
```
```text
Object[] is not a String[]
String[] [x, x]
2
```

### Remember
- Arrays need their type at run time, generics lose it.
- Keep an unchecked array inside the class.
- Let the caller pass `String[]::new`.

### Common wrong answers
- "The cast (T[]) new Object[n] fails at once." Inside the generic code nothing is checked. The failure comes at the caller.
- "Generic arrays are forbidden completely." Variables of type `T[]` or `List<String>[]` are allowed. Only the creation is not.

### Follow-ups
- **How does toArray(new String[0]) work?** The method uses the run-time type of the given array to create one of the right size.
- **What does ArrayList use inside?** An `Object[]`, with a cast in the method that reads an element.

## What are bridge methods, and when do you notice them?
id: bridge-methods
level: advanced
type: concept

### Short answer
A bridge method is a hidden method that the compiler adds so that overriding still works after erasure. If `Price implements Comparable<Price>`, your method is `compareTo(Price)`, but the interface calls `compareTo(Object)`. The bridge has the second signature, casts the argument and calls yours. You notice it in stack traces, in reflection and with raw types.

### Explanation
The JVM overrides methods by name, exact parameter types and return type. The language is more flexible. The bridge fills the gap in two cases:

1. **Generic parameters**, as in `compareTo` above.
2. **Covariant return types.** If `clone()` in your class returns `Order` instead of `Object`, the compiler adds a bridge that returns `Object`. This has nothing to do with generics. In the class file, two methods may differ only in the return type.

Where it matters in practice:

- **ClassCastException in a line with the class declaration.** With a raw type, someone passes a wrong object. The bridge casts and fails. The stack trace shows the line of the class header, because the bridge has no source line of its own.
- **Reflection.** `getDeclaredMethods()` returns both methods. Frameworks that search for annotated methods must filter with `isBridge()`, or they register a handler twice.
- **Compatibility.** Changing a generic signature can remove or add bridges. Then old compiled classes may no longer fit.

### Example
```java run
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Comparator;

public class Main {
    record Price(long cents) implements Comparable<Price> {
        @Override public int compareTo(Price o) { return Long.compare(cents, o.cents); }
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void main(String[] args) {
        Arrays.stream(Price.class.getDeclaredMethods())
                .filter(m -> m.getName().equals("compareTo"))
                .sorted(Comparator.comparing(Method::isBridge))
                .forEach(m -> System.out.println(
                        m.getParameterTypes()[0].getSimpleName() + " bridge=" + m.isBridge()));
        Comparable raw = new Price(5);
        try {
            raw.compareTo("five");
        } catch (ClassCastException e) {
            System.out.println("the bridge refused a String");
        }
    }
}
```
```text
Price bridge=false
Object bridge=true
the bridge refused a String
```

### Remember
- A bridge has the erased signature, casts and delegates.
- Also created for covariant return types.
- Filter with `isBridge()` in reflection code.

### Common wrong answers
- "The JVM creates bridges at run time." The compiler writes them into the class file.
- "Overriding a generic method is really overloading." In the source it is overriding. The bridge makes it true for the JVM as well.

### Follow-ups
- **How can you see them?** `javap -p -v Price.class` shows the flags `ACC_BRIDGE` and `ACC_SYNTHETIC`.
- **What is a synthetic member?** Anything that the compiler adds and that has no direct counterpart in the source. Every bridge is synthetic, but not the other way round.

## What does this program print? An unchecked cast to T
id: output-unchecked-cast
level: advanced
type: output

```java
import java.util.Map;

public class Main {
    static final Map<String, Object> CONFIG = Map.of("retries", "3", "region", "eu");

    @SuppressWarnings("unchecked")
    static <T> T read(String key) { return (T) CONFIG.get(key); }

    static <T extends Integer> T readInt(String key, Class<T> type) { return type.cast(CONFIG.get(key)); }

    public static void main(String[] args) {
        String region = read("region");
        System.out.println(region);
        Object retries = Main.<Integer>read("retries");
        System.out.println(retries);
        try {
            int n = Main.<Integer>read("retries");
            System.out.println(n + 1);
        } catch (ClassCastException e) {
            System.out.println("cast at the caller");
        }
        try {
            readInt("retries", Integer.class);
        } catch (ClassCastException e) {
            System.out.println("cast in the method");
        }
    }
}
```

### Short answer
It prints `eu`, `3`, `cast at the caller`, `cast in the method`. The cast `(T)` checks nothing, because `T` is erased to `Object`. The caller fails only when it needs a real `Integer`. `Class.cast` knows the type and checks at once.

### Explanation
The second output is the most surprising. The call says `<Integer>`, and the value is the text `"3"`. But the result is assigned to an `Object`, so no cast is needed, and nothing fails.

The method `<T> T read(String key)` is a well-known design problem. `T` appears only in the return type. The caller can choose any type, and the compiler believes it. It is a hidden cast. Because `T` is inferred from the target, it does not even look dangerous.

The better design asks for the type: `<T> T read(String key, Class<T> type)`. Then the error appears in the right place, and a message can name the key, the expected and the real type.

A side note: with `T extends Integer`, the cast would be to `Integer`, because the erasure is the bound.

### Example
```java run
import java.util.Map;

public class Main {
    static final Map<String, Object> CONFIG = Map.of("retries", "3", "region", "eu");

    @SuppressWarnings("unchecked")
    static <T> T read(String key) { return (T) CONFIG.get(key); }

    static <T extends Integer> T readInt(String key, Class<T> type) { return type.cast(CONFIG.get(key)); }

    public static void main(String[] args) {
        String region = read("region");
        System.out.println(region);
        Object retries = Main.<Integer>read("retries");
        System.out.println(retries);
        try {
            int n = Main.<Integer>read("retries");
            System.out.println(n + 1);
        } catch (ClassCastException e) {
            System.out.println("cast at the caller");
        }
        try {
            readInt("retries", Integer.class);
        } catch (ClassCastException e) {
            System.out.println("cast in the method");
        }
    }
}
```
```text
eu
3
cast at the caller
cast in the method
```

### Remember
- `(T) value` is not a check.
- A `T` that appears only in the result is a warning sign.
- `type.cast(value)` checks and gives an early error.

### Common wrong answers
- "The program fails in read." No type is known there.
- "Main.<Integer>read always throws for a String." Only if the caller uses the result as an `Integer`.

### Follow-ups
- **Where do you meet such methods in real APIs?** For example `getAttribute`-like methods in older frameworks, and `findViewById` in Android.
- **Does Class.cast work for List<String>?** Only for the raw `List`. The class object knows nothing about the elements.

## What are type tokens, and why does Jackson need TypeReference?
id: type-tokens
level: advanced
type: concept

### Short answer
A type token is an object that carries a type to run time. For simple types, `Class<T>` is enough: `read(json, Order.class)`. For `List<Order>` there is no class object. An anonymous subclass such as `new TypeReference<List<Order>>() {}` solves this: its superclass is stored with full type arguments in the class file, and reflection can read them.

### Explanation
The trick uses the fact that erasure concerns objects, not declarations. The small `{}` at the end is essential. It creates a new class with the declaration `extends TypeReference<List<Order>>`. The compiler writes that declaration into the class file. `getClass().getGenericSuperclass()` returns it.

Without `{}`, the object would be a plain `TypeReference`, and the type argument would be lost. Libraries make the class abstract, so that you cannot forget it.

You see this pattern in many places: `TypeReference` in Jackson, `TypeToken` in Gson and Guava, `ParameterizedTypeReference` in Spring, `GenericType` in JAX-RS, `TypeLiteral` in CDI.

A limit: inside a generic method, `new TypeReference<List<T>>() {}` captures only the variable `T`, not the real type of the call. The library then knows nothing about the element. Pass the token from outside instead.

### Example
```java run
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;

public class Main {
    static abstract class TypeRef<T> {
        final Type type = ((ParameterizedType) getClass().getGenericSuperclass()).getActualTypeArguments()[0];
    }
    static <T> Type inside() { return new TypeRef<List<T>>() {}.type; }

    public static void main(String[] args) {
        System.out.println(new TypeRef<Map<String, List<Integer>>>() {}.type);
        System.out.println(Main.<String>inside());
    }
}
```
```text
java.util.Map<java.lang.String, java.util.List<java.lang.Integer>>
java.util.List<T>
```

### Remember
- `Class<T>` for simple types, a token with `{}` for generic ones.
- The subclass declaration keeps the type.
- A `T` from a surrounding method stays unknown.

### Common wrong answers
- "Use List.class and cast to List<Order>." The cast is unchecked. The elements are maps, and the failure comes later.
- "TypeReference turns off erasure." Erasure stays. The type is read from a class declaration.

### Follow-ups
- **What is the type of String.class?** `Class<String>`. This is why `String.class.cast(x)` returns a `String`.
- **How do you avoid the anonymous class?** Libraries offer builders, for example `TypeFactory.constructCollectionType(List.class, Order.class)` in Jackson.

## What does a declaration like T extends Comparable of T mean, and what are recursive bounds for?
id: recursive-bounds
level: advanced
type: concept

### Short answer
`<T extends Comparable<T>>` means: `T` can be compared with other objects of its own type. The type parameter appears in its own bound, so it is called recursive. The same idea is used in `Enum<E extends Enum<E>>` and in builder hierarchies, where methods of a parent class return the type of the child.

### Explanation
**Comparison.** `<T extends Comparable>` would be a raw type, and comparing an order with a text would compile. The recursive bound prevents it. The most flexible form is `<T extends Comparable<? super T>>`. It also accepts a class whose **parent** implements `Comparable`. Example: `java.sql.Timestamp` inherits `Comparable<java.util.Date>`, so it does not fulfil `T extends Comparable<T>`.

**Builders.** A parent builder has the method `name(...)`. If it returns the parent type, the chain loses the methods of the child. With `abstract class Builder<B extends Builder<B>>`, the method returns `B`. The child is declared as `CarBuilder extends Builder<CarBuilder>`.

The bound is not a complete guarantee. Nobody stops `class Wrong extends Builder<CarBuilder>`. The usual protection is an abstract method `self()` that each concrete class implements with `return this`.

**Enums.** `Enum<E extends Enum<E>>` lets `compareTo` accept only constants of the same enum.

Do not use this pattern without need. For most applications, a record or a single builder is simpler.

### Example
```java run
public class Main {
    static abstract class Builder<B extends Builder<B>> {
        protected String name = "";
        abstract B self();
        B name(String name) { this.name = name; return self(); }
    }
    static final class ServerBuilder extends Builder<ServerBuilder> {
        private int port;
        @Override ServerBuilder self() { return this; }
        ServerBuilder port(int port) { this.port = port; return this; }
        String build() { return name + ":" + port; }
    }
    static <T extends Comparable<? super T>> T larger(T a, T b) { return a.compareTo(b) >= 0 ? a : b; }

    public static void main(String[] args) {
        System.out.println(new ServerBuilder().name("shop").port(8080).build());
        System.out.println(larger("a", "b") + " " + larger(3, 2));
        System.out.println(larger(new java.sql.Timestamp(5), new java.sql.Timestamp(9)).getTime());
    }
}
```
```text
shop:8080
b 3
9
```

### Remember
- The type parameter is used in its own bound.
- `Comparable<? super T>` also accepts inherited comparisons.
- `self()` returns the child type without a cast.

### Common wrong answers
- "It is an endless recursion." The compiler checks the bound once for each type argument.
- "It makes sure that B is the class itself." It only says that `B` is some builder of this kind.

### Follow-ups
- **Why does Collections.max have such a long signature?** It combines `Object &` for old binary compatibility, `Comparable<? super T>` for flexibility and `Collection<? extends T>` for reading.
- **Is there a self type in Java?** No. Some languages have one. In Java, the recursive bound is the usual replacement.

## What is heap pollution, and what does @SafeVarargs promise?
id: safevarargs
level: advanced
type: concept

### Short answer
Heap pollution means that a variable of a generic type points to an object with other type arguments. Varargs with generic types are a typical source, because the compiler creates an array such as `List<String>[]`, which is not type safe. `@SafeVarargs` is a promise by the author: "my method does nothing dangerous with this array." The compiler cannot check it.

### Explanation
A method `void merge(List<T>... lists)` receives an array of a generic type, which you could not create yourself. The compiler warns twice: at the declaration and at **every** call. The annotation removes both warnings.

The promise is true if two rules are kept:

1. The method does not **store** anything in the array.
2. The array does not **leave** the method. It is not returned and not given to untrusted code.

So the method should only read the elements.

The second rule is less obvious. For `static <T> T[] pack(T... items) { return items; }`, the type of the array is decided at the call. If the call is inside another generic method, the compiler creates an `Object[]`. The outer caller expects a `String[]` and gets a `ClassCastException`.

The annotation is allowed only where overriding is impossible: static methods, final methods, constructors, and, since Java 9, private methods. An overriding method could break the promise.

Often there is a simpler way: take a `List<List<T>>` and let callers use `List.of(a, b)`.

### Example
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    @SafeVarargs
    static <T> List<T> concat(List<? extends T>... parts) {
        List<T> all = new ArrayList<>();
        for (List<? extends T> part : parts) all.addAll(part);
        return all;
    }
    @SuppressWarnings("unchecked")
    static <T> T[] pack(T... items) { return items; }

    static <T> T[] pair(T a, T b) { return pack(a, b); }

    public static void main(String[] args) {
        List<Number> numbers = concat(List.of(1, 2), List.of(2.5));
        System.out.println(numbers);
        String[] direct = pack("a", "b");
        System.out.println(direct.length);
        try {
            String[] viaPair = pair("a", "b");
            System.out.println(viaPair.length);
        } catch (ClassCastException e) {
            System.out.println("Object[] came back");
        }
    }
}
```
```text
[1, 2, 2.5]
2
Object[] came back
```

### Remember
- Only read from the array, and do not let it out.
- The annotation is a promise, not a check.
- Allowed on static, final and private methods and on constructors.

### Common wrong answers
- "@SafeVarargs makes the method safe." It only hides the warnings.
- "@SuppressWarnings on the method is the same." It hides the warning at the declaration. Each caller still gets one.

### Follow-ups
- **Which JDK methods use it?** For example `List.of(E...)`, `Arrays.asList` and `EnumSet.of`.
- **Is passing the array to another varargs method safe?** Yes, if that method is itself safe and annotated with `@SafeVarargs`.

## Which generic type information can you read with reflection?
id: reflection-types
level: advanced
type: concept

### Short answer
You can read everything that was declared: the types of fields, method parameters, results, superclasses and interfaces. You cannot read the type argument of an object. So a field `List<Order> orders` tells you `Order`, but the list object behind it does not. Frameworks work with the declarations.

### Explanation
The class file has a `Signature` attribute for generic declarations. Reflection offers it through methods with `Generic` in the name:

| Erased | With type arguments |
|---|---|
| `Field.getType()` | `getGenericType()` |
| `Method.getReturnType()` | `getGenericReturnType()` |
| `Class.getSuperclass()` | `getGenericSuperclass()` |
| `Class.getInterfaces()` | `getGenericInterfaces()` |

The result is a `Type`. It can be a `Class`, a `ParameterizedType` such as `List<Order>`, a `TypeVariable` such as `T`, a `WildcardType` or a `GenericArrayType`.

Where this is used: Spring Data finds the entity type of `interface OrderRepository extends JpaRepository<Order, Long>`. Jackson reads the element type of a list field. Spring injects a `Converter<String, Order>` by its type arguments.

The typical failure: a bean is created from a **lambda**. A lambda class has no generic signature, so the framework finds no type arguments. With a named class or an anonymous class it works. Local variables also have no readable signature at run time.

### Example
```java run
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class Main {
    static class Customer { List<String> emails = new ArrayList<>(); }
    static class Length implements Function<String, Integer> {
        @Override public Integer apply(String s) { return s.length(); }
    }
    static String describe(Function<String, Integer> f) {
        return f.getClass().getGenericInterfaces()[0] instanceof ParameterizedType p
                ? "input " + p.getActualTypeArguments()[0].getTypeName() : "unknown";
    }
    public static void main(String[] args) throws Exception {
        var field = Customer.class.getDeclaredField("emails");
        System.out.println(field.getType().getName());
        System.out.println(field.getGenericType());
        System.out.println(describe(new Length()));
        System.out.println(describe(s -> s.length()));
    }
}
```
```text
java.util.List
java.util.List<java.lang.String>
input java.lang.String
unknown
```

### Remember
- Declarations keep their types, objects do not.
- Methods with `Generic` in the name return them.
- Lambdas have no generic signature.

### Common wrong answers
- "Because of erasure, reflection sees no generics." It sees all generic declarations.
- "Look at the first element to find the type of a list." This fails for an empty list, and the element may be a subclass.

### Follow-ups
- **What do you get for a field of type T?** A `TypeVariable`. To find the real type, you must follow the class hierarchy to the place where `T` is set.
- **Can a tool remove the signatures?** Yes. Code shrinkers such as ProGuard may drop the `Signature` attribute. JSON mapping then breaks, unless you keep it.

## A ClassCastException points to a line without any cast. How do you find the cause?
id: scenario-hidden-cast
level: intermediate
type: scenario

A nightly report fails with `Integer cannot be cast to String`. The stack trace shows this loop, and there is no cast in it:

```java
static int letters(List<String> codes) {
    int sum = 0;
    for (String code : codes) sum += code.length();
    return sum;
}
```

### Short answer
The compiler inserted the cast, because the list returns `Object` after erasure. So the list contains an `Integer`, although its type says `String`. The mistake is where the list was filled: a raw type, an unchecked cast, or a library such as a JSON mapper or an old database API. I look for unchecked warnings, or use `Collections.checkedList` to fail at the wrong `add`.

### Explanation
Steps that lead to the source:

1. **Follow the list backwards.** Who creates it? Typical borders are JSON, `Query.getResultList()` without a type, session attributes and caches.
2. **Compile with `-Xlint:unchecked,rawtypes`.** Without this flag, the compiler prints only a short note that is easy to miss.
3. **Search for `@SuppressWarnings("unchecked")`.** Each one is a suspect.
4. **Make it fail early.** Wrap the list with `Collections.checkedList(list, String.class)` in a test system. The stack trace then shows the writer.

For the lasting repair, check types at the border. Data from outside should be converted once, with real checks, into typed objects. After the border, no unchecked cast should be necessary.

If you receive a list from a source that you cannot change, convert it: `raw.stream().map(String.class::cast).toList()`. It throws at the border, or use `map(String::valueOf)` if numbers are acceptable.

### Example
```java run
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Main {
    @SuppressWarnings({"rawtypes", "unchecked"})
    static void legacyImport(List target) {
        target.add("A7");
        target.add(12);
    }
    public static void main(String[] args) {
        List<String> plain = new ArrayList<>();
        legacyImport(plain);
        System.out.println("accepted " + plain.size());
        List<String> checked = Collections.checkedList(new ArrayList<>(), String.class);
        try {
            legacyImport(checked);
        } catch (ClassCastException e) {
            System.out.println("stopped after " + checked.size());
        }
    }
}
```
```text
accepted 2
stopped after 1
```

### Remember
- The visible line is the victim, not the cause.
- Unchecked warnings show the suspects.
- Check types once, at the border.

### Common wrong answers
- "The JVM has a bug, because the list is a List<String>." The type exists only for the compiler.
- "Change the loop to Object and call toString." The report runs, but wrong data stays in the system.

### Follow-ups
- **Should checkedList stay in production?** Usually not. It costs a check for each `add`. It is a tool for searching, or for borders with untrusted code.
- **Can a database call cause this?** Yes. A native query returns `Object[]` rows with driver-specific number types. A cast to a typed list hides this until the first use.

## How would you design a type-safe event bus?
id: scenario-event-bus
level: advanced
type: scenario

Your team wants a small event bus inside one application. Handlers register for an event type, and `publish` calls all matching handlers. The first draft uses `Map<String, List<Consumer>>`, and handlers begin with a cast. How do you improve it?

### Short answer
I use the class of the event as the key and connect both types in the method: `<E extends Event> void on(Class<E> type, Consumer<? super E> handler)`. The compiler then checks each registration, and handlers need no cast. Inside, one map with an unknown type remains. The cast there is correct, because only `on` writes to the map, and I can use `type.cast` to be safe.

### Explanation
The core idea is called a **type-safe heterogeneous container**. A normal map has one value type. Here, the type of the value depends on the **key**. Java cannot express this in the type of the map, but it can in the signature of the methods.

Points for the discussion:

- **Why `Consumer<? super E>`?** A handler consumes events. An audit handler for all `Event` objects can also be registered for `OrderPaid`.
- **Subtypes.** Should a handler for `OrderEvent` also get `OrderPaid`? With `event.getClass()` as key, no. You can test all registered types with `isInstance`, or walk up the class hierarchy.
- **Errors.** One failing handler must not stop the others. Decide where the exception goes.
- **Threads.** Use a `ConcurrentHashMap` and `CopyOnWriteArrayList`, because registration is rare and publishing is frequent.
- **Limits.** Generic events such as `Changed<Order>` do not work with class keys, because `Changed<Order>.class` does not exist. Use a class for each event.

If the project uses Spring, its application events already solve this. An own bus should have a reason.

### Example
```java run
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class Main {
    interface Event {}
    record OrderPaid(int id, long cents) implements Event {}
    record OrderSent(int id) implements Event {}

    static class Bus {
        private final Map<Class<?>, List<Consumer<Event>>> handlers = new LinkedHashMap<>();

        <E extends Event> void on(Class<E> type, Consumer<? super E> handler) {
            handlers.computeIfAbsent(type, k -> new ArrayList<>()).add(e -> handler.accept(type.cast(e)));
        }
        void publish(Event event) {
            handlers.forEach((type, list) -> {
                if (type.isInstance(event)) list.forEach(h -> h.accept(event));
            });
        }
    }
    public static void main(String[] args) {
        Bus bus = new Bus();
        bus.on(OrderPaid.class, e -> System.out.println("receipt over " + e.cents()));
        bus.on(Event.class, e -> System.out.println("audit " + e));
        bus.publish(new OrderPaid(17, 4500));
        bus.publish(new OrderSent(17));
    }
}
```
```text
receipt over 4500
audit OrderPaid[id=17, cents=4500]
audit OrderSent[id=17]
```

There is no unchecked cast in this version. The wrapper lambda keeps the class object and checks with `type.cast`.

### Remember
- Connect key and value types in the method, not in the map.
- `Class<E>` is the key, `Consumer<? super E>` the handler.
- `type.cast` replaces an unchecked cast.

### Common wrong answers
- "Use Map<Class<T>, Consumer<T>> as a field." There is no `T` that fits all entries.
- "Make the bus generic: Bus<E>." Then you need one bus for each event type.

### Follow-ups
- **How do you allow removing a handler?** `on` returns an object with a `close` or `unsubscribe` method. This also prevents memory leaks from forgotten handlers.
- **What would you do for generic events?** Use a type token with the full `Type` as key, or add the element class as a field of the event.

## Write a generic stack with flexible pushAll and popAll methods
id: coding-stack
level: intermediate
type: coding

Write a class `SimpleStack<E>` without using `Stack` or `Deque`. It needs `push`, `pop`, `isEmpty`, `pushAll(source)` and `popAll(target)`.

- A `SimpleStack<Number>` must accept a `List<Integer>` in `pushAll`
- `popAll` of a `SimpleStack<Number>` must be able to fill a `List<Object>`
- `pop` on an empty stack throws a `NoSuchElementException`
- The stack must not keep removed objects in memory

### Short answer
I store the elements in an `Object[]` that grows when it is full. `pushAll` takes an `Iterable<? extends E>`, because it produces elements. `popAll` takes a `Collection<? super E>`, because it consumes them. `pop` clears the array position, so that the garbage collector can free the object. `push` is O(1) on average.

### Explanation
The task tests three things at the same time.

**Generic arrays.** `new E[16]` does not compile. With `Object[]`, there is one unchecked cast in `pop`. It is safe, because only `push` writes to the array, and it accepts only an `E`. Put `@SuppressWarnings` on the one variable, not on the class.

**PECS.** With `pushAll(Iterable<E>)`, a `SimpleStack<Number>` would refuse a `List<Integer>`.

**Memory.** After `size--`, the array still refers to the object. This is a small memory leak, which many candidates forget. Set the position to `null`.

Say also what you leave out: safety for threads, shrinking the array, and an iterator. In real code, use `ArrayDeque`.

### Solution
```java run
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.NoSuchElementException;

public class Main {
    static final class SimpleStack<E> {
        private Object[] items = new Object[4];
        private int size;

        void push(E item) {
            if (size == items.length) items = Arrays.copyOf(items, size * 2);
            items[size++] = item;
        }
        E pop() {
            if (size == 0) throw new NoSuchElementException("stack is empty");
            @SuppressWarnings("unchecked")   // only push writes, and it accepts only E
            E item = (E) items[--size];
            items[size] = null;
            return item;
        }
        boolean isEmpty() { return size == 0; }

        void pushAll(Iterable<? extends E> source) {
            for (E item : source) push(item);
        }
        void popAll(Collection<? super E> target) {
            while (!isEmpty()) target.add(pop());
        }
    }

    public static void main(String[] args) {
        SimpleStack<Number> stack = new SimpleStack<>();
        stack.push(0.5);
        stack.pushAll(List.of(1, 2, 3, 4));
        System.out.println(stack.pop());
        List<Object> rest = new ArrayList<>();
        stack.popAll(rest);
        System.out.println(rest + " " + stack.isEmpty());
        try {
            stack.pop();
        } catch (NoSuchElementException e) {
            System.out.println(e.getMessage());
        }
    }
}
```
```text
4
[3, 2, 1, 0.5] true
stack is empty
```

### Remember
- `Object[]` inside, one explained cast.
- Source `extends`, target `super`.
- Clear the position after `pop`.

### Common wrong answers
- "Return items[--size] and finish." The object stays reachable through the array.
- "Extend ArrayList." Then callers can insert in the middle, and it is no longer a stack.

### Follow-ups
- **Why is push only O(1) on average?** One call sometimes copies the whole array. Doubling makes this rare enough.
- **Why ArrayDeque instead of java.util.Stack?** `Stack` extends `Vector`. Each call takes a lock, and it offers methods with an index that do not belong to a stack.

## Write a Result type with map and flatMap
id: coding-result
level: advanced
type: coding

Write a sealed type `Result<T>` that is either `Ok` with a value or `Failed` with an error text. It needs `map`, `flatMap` and `orElse`. After the first failure, later steps must not run.

- `parse("20").map(n -> n * 2)` gives `Ok[value=40]`
- `parse("x")` gives `Failed[error=not a number: x]`, and a following `map` does not change it
- `flatMap` is for steps that can fail themselves
- The functions should accept flexible types

### Short answer
`Result<T>` is a sealed interface with two records. `map` applies a function to the value of `Ok` and returns the same error for `Failed`. `flatMap` does the same with a function that already returns a `Result`, so results are not nested. The parameters follow PECS: `Function<? super T, ? extends R>`.

### Explanation
The task combines generics with sealed types and pattern matching.

**The signatures** are the difficult part:

- `<R> Result<R> map(Function<? super T, ? extends R> f)`. The function consumes a `T` and produces an `R`.
- `<R> Result<R> flatMap(Function<? super T, ? extends Result<? extends R>> f)` is the most flexible form. `Optional.flatMap` looks similar since Java 9. A simpler version with `Result<R>` is fine in an interview. Say that you know the difference.

**The failure case.** `Failed<T>` contains no `T`, but its type parameter must change from `T` to `R`. Creating a new `Failed<>(error)` needs no cast. A cast `(Result<R>) this` would also work and save an object, but it is unchecked.

**When is it useful?** For expected failures with a reason, such as validation or parsing. It has no stack trace, and the signature shows that a failure is possible. The price is that every caller must open the result. Java has no special syntax for it, so do not replace all exceptions.

### Solution
```java run
import java.util.function.Function;

public class Main {
    sealed interface Result<T> {
        record Ok<T>(T value) implements Result<T> {}
        record Failed<T>(String error) implements Result<T> {}

        default <R> Result<R> map(Function<? super T, ? extends R> f) {
            return flatMap(value -> new Ok<R>(f.apply(value)));
        }
        default <R> Result<R> flatMap(Function<? super T, Result<R>> f) {
            return switch (this) {
                case Ok<T>(T value) -> f.apply(value);
                case Failed<T>(String error) -> new Failed<>(error);
            };
        }
        default T orElse(T other) {
            return this instanceof Ok<T>(T value) ? value : other;
        }
    }

    static Result<Integer> parse(String text) {
        try {
            return new Result.Ok<>(Integer.parseInt(text));
        } catch (NumberFormatException e) {
            return new Result.Failed<>("not a number: " + text);
        }
    }
    static Result<Integer> divide(int a, int b) {
        return b == 0 ? new Result.Failed<>("division by zero") : new Result.Ok<>(a / b);
    }

    public static void main(String[] args) {
        System.out.println(parse("20").map(n -> n * 2));
        System.out.println(parse("x").map(n -> n * 2));
        System.out.println(parse("0").flatMap(n -> divide(100, n)).map(n -> n + 1));
        System.out.println(parse("5").flatMap(n -> divide(100, n)).orElse(-1) + " " + parse("?").orElse(-1));
    }
}
```
```text
Ok[value=40]
Failed[error=not a number: x]
Failed[error=division by zero]
20 -1
```

### Remember
- `map` for steps that always work, `flatMap` for steps that can fail.
- A failure passes through all later steps unchanged.
- Function parameters: `? super` for the input, `? extends` for the output.

### Common wrong answers
- "Use map for divide too." The result is a `Result<Result<Integer>>`.
- "Optional does the same." It says that a value is missing, but not why.

### Follow-ups
- **How do you make the error type generic?** Use `Result<T, E>`. Each method then carries `E` along, which makes the signatures longer.
- **Does the switch need a default branch?** No. The interface is sealed, so the compiler knows that the two records are all cases.
