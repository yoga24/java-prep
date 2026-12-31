## Can you explain the exception hierarchy in Java?
id: hierarchy
level: basic
type: concept

### Short answer
Everything that can be thrown extends `Throwable`. It has two branches. `Error` stands for serious problems of the JVM, such as `OutOfMemoryError`. `Exception` stands for problems that an application may handle. Below `Exception` there is `RuntimeException`, whose subclasses are unchecked, for example `NullPointerException`.

### Explanation
The hierarchy matters because `catch` works by type. `catch (IOException e)` also catches `FileNotFoundException`. `catch (Exception e)` catches nearly everything, including bugs.

Why should you not catch `Error`? After an `OutOfMemoryError`, the state of the program is unclear. Another thread may have stopped in the middle of an update. The best reaction is usually to let the process end and start a new one. There are exceptions to this rule at the outer border. A server framework or a test runner may catch `Throwable`, report it and keep other work running.

The names mislead in one place: a `RuntimeException` does not mean "happens at run time". All exceptions happen at run time. It means that the compiler does not check whether you handle it.

### Example
```java run
import java.io.FileNotFoundException;
import java.io.IOException;

public class Main {
    static String kind(Throwable t) {
        return switch (t) {
            case Error e -> "error";
            case RuntimeException e -> "unchecked";
            case IOException e -> "checked, input or output";
            default -> "checked";
        };
    }
    public static void main(String[] args) {
        System.out.println(kind(new StackOverflowError()));
        System.out.println(kind(new IllegalArgumentException()));
        System.out.println(kind(new FileNotFoundException()));
        System.out.println(kind(new InterruptedException()));
    }
}
```
```text
error
unchecked
checked, input or output
checked
```

### Remember
- `Throwable`, then `Error` and `Exception`, then `RuntimeException` below `Exception`.
- `catch` includes all subtypes.
- Do not catch `Error` in business code.

### Common wrong answers
- "Error is a checked exception, because it is serious." Errors are unchecked. You never have to declare them.
- "RuntimeException extends Error." It extends `Exception`. So `catch (Exception e)` catches it too.

### Follow-ups
- **Can you catch a StackOverflowError?** Yes, technically. It is almost never useful. Repair the endless recursion instead.
- **Can you throw any object?** No. Only `Throwable` and its subclasses. `throw null` compiles, but throws a `NullPointerException`.

## What is the difference between checked and unchecked exceptions?
id: checked-vs-unchecked
level: basic
type: concept

### Short answer
The compiler forces you to catch or declare a checked exception, such as `IOException`. It does not check unchecked ones, which extend `RuntimeException` or `Error`. Checked exceptions are meant for failures that a caller can expect and handle. Unchecked ones are mostly for programming errors, and in many modern code bases for all failures.

### Explanation
The original idea is good: a method signature should show what can go wrong outside the program. In practice there are problems:

- **They spread.** A new checked exception in a low layer changes every signature above it.
- **They invite bad reactions.** Developers write empty `catch` blocks to make the compiler silent.
- **They do not fit lambdas.** `Function` and `Supplier` declare no checked exceptions.
- **They tie layers together.** A service that declares `SQLException` reveals its storage.

For these reasons, Spring and Hibernate use unchecked exceptions, and many teams translate checked exceptions at the border of a layer.

A useful question is: can the **direct** caller do something sensible? If yes, a checked exception or a result type is a good fit. If the failure is handled in one central place far above, use an unchecked one.

### Example
```java run
import java.io.IOException;
import java.io.UncheckedIOException;

public class Main {
    static String readTemplate(boolean exists) throws IOException {
        if (!exists) throw new IOException("template missing");
        return "Dear customer";
    }
    static String template(boolean exists) {
        try {
            return readTemplate(exists);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot build mail", e);
        }
    }
    public static void main(String[] args) {
        System.out.println(template(true));
        try {
            template(false);
        } catch (UncheckedIOException e) {
            System.out.println(e.getMessage() + ", because " + e.getCause().getMessage());
        }
    }
}
```
```text
Dear customer
cannot build mail, because template missing
```

### Remember
- Checked: the compiler demands catch or `throws`.
- Unchecked: `RuntimeException`, `Error` and subclasses.
- Ask whether the direct caller can react.

### Common wrong answers
- "Checked exceptions are found at compile time." They also happen at run time. Only the handling is checked at compile time.
- "Unchecked exceptions cannot be caught." They can be caught like all others.

### Follow-ups
- **Does the JVM know the difference?** No. It is a rule of the compiler. Other JVM languages, such as Kotlin, have no checked exceptions.
- **May you declare an unchecked exception with throws?** Yes. It has no effect for the compiler. For documentation, the `@throws` tag in Javadoc is more common.

## How does try-with-resources work, and why is it better than finally?
id: try-with-resources
level: basic
type: concept

### Short answer
You declare a resource in the brackets after `try`, and Java closes it at the end, with or without an exception. It works for every class that implements `AutoCloseable`. Compared with `finally`, it is shorter, closes several resources in the right order, and does not lose the original exception when closing fails as well.

### Explanation
A correct version with `finally` is harder than it looks. You must check for `null`, close several resources even if the first `close` fails, and make sure that an exception from `close` does not hide the one from the body. Many old programs have a mistake in one of these points.

The rules:

- Resources are closed in **reverse** order of their creation. The later one may depend on the earlier one.
- If the second resource cannot be created, the first one is still closed.
- Closing happens **before** the `catch` and `finally` blocks of the same statement. So the resource is no longer usable there.
- A resource that is `null` is not closed, and there is no exception.
- Since Java 9, an existing effectively final variable is enough: `try (connection) { ... }`.

`AutoCloseable.close` may throw any `Exception`. `Closeable`, the older interface for input and output, allows only `IOException` and promises that a second call has no effect.

### Example
```java run
public class Main {
    record Resource(String name) implements AutoCloseable {
        Resource { System.out.println("open " + name); }
        @Override public void close() { System.out.println("close " + name); }
    }
    public static void main(String[] args) {
        try (var connection = new Resource("connection"); var statement = new Resource("statement")) {
            System.out.println("query with " + statement.name() + " on " + connection.name());
        } finally {
            System.out.println("finally");
        }
    }
}
```
```text
open connection
open statement
query with statement on connection
close statement
close connection
finally
```

### Remember
- Works with `AutoCloseable`.
- Reverse order, before `catch` and `finally`.
- The exception of the body has priority.

### Common wrong answers
- "The garbage collector closes the resource." It frees memory at an unknown time. Files and connections need `close`.
- "You need a catch block." `try` with resources may stand alone.

### Follow-ups
- **Can you use your own class?** Yes, implement `AutoCloseable`. Declare `close` without `throws` if it cannot fail, so callers need no `catch`.
- **Is ExecutorService a resource?** Since Java 19, yes. Its `close` waits until all submitted tasks are finished, which can take long.

## What happens to an exception thrown by close()?
id: suppressed
level: intermediate
type: concept

### Short answer
If the body was successful, the exception from `close` is thrown normally. If the body already threw an exception, that one stays the main exception. The one from `close` is added to it as a suppressed exception. You can read it with `getSuppressed()`, and it appears in the stack trace as `Suppressed:`.

### Explanation
Before Java 7, a failing `close` in `finally` replaced the real problem. A log then said "connection already closed" while the actual cause, for example a syntax error in a query, was gone. Suppressed exceptions were introduced to stop that.

Cause and suppressed exceptions are different ideas:

- **Cause:** "I happened **because of** this other exception."
- **Suppressed:** "This other exception happened **as well**, while cleaning up."

You can use `addSuppressed` in your own code. A typical case is a retry that fails three times: throw the last exception and add the earlier ones. Another is closing a list of plugins, where one failure must not stop the others.

An exception from `close` after a successful body is not always harmless. For a file writer, `close` writes the remaining buffer. If that fails, data is missing. So do not ignore it.

### Example
```java run
import java.util.List;

public class Main {
    interface Plugin extends AutoCloseable { @Override void close(); }

    static void closeAll(List<Plugin> plugins) {
        RuntimeException first = null;
        for (Plugin p : plugins) {
            try {
                p.close();
            } catch (RuntimeException e) {
                if (first == null) first = e; else first.addSuppressed(e);
            }
        }
        if (first != null) throw first;
    }
    public static void main(String[] args) {
        Plugin bad1 = () -> { throw new IllegalStateException("mail"); };
        Plugin good = () -> System.out.println("closed");
        Plugin bad2 = () -> { throw new IllegalStateException("cache"); };
        try {
            closeAll(List.of(bad1, good, bad2));
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage() + " + " + e.getSuppressed()[0].getMessage());
        }
    }
}
```
```text
closed
mail + cache
```

### Remember
- Body exception first, `close` exception suppressed.
- Cause means "because of". Suppressed means "in addition".
- A failing `close` of a writer can mean lost data.

### Common wrong answers
- "The exception from close is ignored." It is kept and printed in the stack trace.
- "getSuppressed returns null if there is none." It returns an empty array.

### Follow-ups
- **Can an exception suppress itself?** No. `e.addSuppressed(e)` throws an `IllegalArgumentException`.
- **Does a normal finally block create suppressed exceptions?** No. An exception from `finally` simply replaces the first one.

## Does finally always run?
id: finally-always
level: basic
type: tricky

### Short answer
Almost always. It runs after a normal end, after `return`, `break` or `continue`, and after an exception, even an uncaught one. It does not run if the JVM stops first: `System.exit`, a crash, a killed process or a power failure. It also does not run if the `try` block never ends.

### Explanation
`finally` is part of the normal program flow, so it needs a running thread.

Cases in which it does not run:

- `System.exit(0)` inside `try`. The call does not return. Shutdown hooks run, but `finally` blocks do not.
- `Runtime.halt`, `kill -9`, or the memory killer of the operating system.
- An endless loop or a deadlock in the `try` block.
- **Daemon threads.** When the last normal thread ends, the JVM stops and does not wait for `finally` in daemon threads. Virtual threads are always daemon threads.

The consequence for design: never depend on `finally` for the **correctness** of data outside the process. A container can be killed at any time. A lock file or a status row in the database needs an expiry time or a cleanup at the next start.

### Example
```java run
public class Main {
    static String test(int n) {
        try {
            if (n == 1) return "return";
            if (n == 2) throw new IllegalStateException("exception");
            return "normal";
        } catch (IllegalStateException e) {
            return e.getMessage();
        } finally {
            System.out.print("finally after ");
        }
    }
    public static void main(String[] args) {
        for (int i = 0; i < 3; i++) System.out.println(test(i));
        try {
            System.out.println("last line");
            System.exit(0);
        } finally {
            System.out.println("never printed");
        }
    }
}
```
```text
finally after normal
finally after return
finally after exception
last line
```

### Remember
- `return` does not skip `finally`.
- `System.exit` and a killed process do.
- Data outside the process needs another safety net.

### Common wrong answers
- "It always runs, that is its definition." The JVM can disappear before it.
- "It is skipped if the exception is not caught." It runs first. Then the exception continues to the caller.

### Follow-ups
- **What runs at a normal container stop?** The container sends SIGTERM. The JVM runs its shutdown hooks. Other threads are not asked to finish their `finally` blocks.
- **Can you write try without catch and finally?** Only with resources. A plain `try` needs at least one of the two.

## What does this program print? Return values and finally
id: output-finally-return
level: intermediate
type: output

```java
public class Main {
    static int number() {
        int x = 1;
        try { return x; } finally { x = 99; }
    }
    static StringBuilder text() {
        StringBuilder b = new StringBuilder("a");
        try { return b; } finally { b.append("b"); }
    }
    @SuppressWarnings("finally")
    static int hidden() {
        try { return Integer.parseInt("x"); } finally { return -1; }
    }
    public static void main(String[] args) {
        System.out.println(number());
        System.out.println(text());
        System.out.println(hidden());
    }
}
```

### Short answer
It prints `1`, `ab` and `-1`. In the first method, the value 1 is saved before `finally` changes the variable. In the second, the reference is saved, but the object behind it is changed. In the third, `return` in `finally` throws away the exception.

### Explanation
`return x` works in two steps. First the value is calculated and stored. Then `finally` runs. Then the stored value is returned.

For a primitive value the stored copy is independent of the variable. For an object, the stored copy is a **reference**. `finally` can still change the object, and the caller sees that.

The third method is the dangerous one. `parseInt` throws a `NumberFormatException`, but `finally` ends with its own `return`. The language rule says that this new end replaces the old one. The exception is gone, without a log entry. `throw`, `break` and `continue` that leave the block have the same effect.

The compiler can warn about it with `-Xlint:finally`. Static analysis tools report it as an error.

### Example
```java run
public class Main {
    static int number() {
        int x = 1;
        try { return x; } finally { x = 99; }
    }
    static StringBuilder text() {
        StringBuilder b = new StringBuilder("a");
        try { return b; } finally { b.append("b"); }
    }
    @SuppressWarnings("finally")
    static int hidden() {
        try { return Integer.parseInt("x"); } finally { return -1; }
    }
    public static void main(String[] args) {
        System.out.println(number());
        System.out.println(text());
        System.out.println(hidden());
    }
}
```
```text
1
ab
-1
```

### Remember
- The return value is fixed before `finally` runs.
- Changes to an object remain visible.
- Never leave a method from inside `finally`.

### Common wrong answers
- "The first line is 99." Only the variable changes, not the saved value.
- "hidden() throws NumberFormatException." The `return` replaces it.

### Follow-ups
- **What if both try and finally throw?** The caller gets the exception from `finally`. The first one is lost, unless you add it with `addSuppressed`.
- **Is changing a returned object in finally useful?** Rarely. It confuses readers. Do the work before `return`.

## What does this program print? Closing, catching and suppressed exceptions
id: output-close-order
level: intermediate
type: output

```java
public class Main {
    static class Door implements AutoCloseable {
        final String name;
        Door(String name) {
            if (name.equals("C")) throw new IllegalStateException("no " + name);
            this.name = name;
        }
        @Override public void close() {
            System.out.println("close " + name);
            throw new IllegalArgumentException("stuck " + name);
        }
    }
    public static void main(String[] args) {
        try (Door a = new Door("A"); Door b = new Door("B"); Door c = new Door("C")) {
            System.out.println("body");
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
            for (Throwable s : e.getSuppressed()) System.out.println("also " + s.getMessage());
        }
    }
}
```

### Short answer
It prints `close B`, `close A`, `caught no C`, `also stuck B`, `also stuck A`. The third constructor fails, so the body never runs. The two open resources are closed in reverse order, and their exceptions are attached to the first one.

### Explanation
Step by step:

1. `A` and `B` are created. The constructor of `C` throws an `IllegalStateException`. This is the main exception.
2. `C` was never created, so there is nothing to close for it.
3. `B` is closed. Its exception is added as suppressed.
4. `A` is closed, although closing `B` failed. Its exception is also added.
5. Only now the `catch` block runs.

This shows the real value of the statement. Written by hand, it needs three nested `try` blocks.

A warning for your own classes: if a constructor opens something and then throws, nobody can close it, because the caller never gets the object. Close it inside the constructor before you throw, or open it in a factory method.

### Example
```java run
public class Main {
    static class Door implements AutoCloseable {
        final String name;
        Door(String name) {
            if (name.equals("C")) throw new IllegalStateException("no " + name);
            this.name = name;
        }
        @Override public void close() {
            System.out.println("close " + name);
            throw new IllegalArgumentException("stuck " + name);
        }
    }
    public static void main(String[] args) {
        try (Door a = new Door("A"); Door b = new Door("B"); Door c = new Door("C")) {
            System.out.println("body");
        } catch (IllegalStateException e) {
            System.out.println("caught " + e.getMessage());
            for (Throwable s : e.getSuppressed()) System.out.println("also " + s.getMessage());
        }
    }
}
```
```text
close B
close A
caught no C
also stuck B
also stuck A
```

### Remember
- Only fully created resources are closed.
- One failing `close` does not stop the others.
- `catch` runs after all resources are closed.

### Common wrong answers
- "body is printed first." All resources must exist before the body starts.
- "The catch block gets IllegalArgumentException." The first exception wins. The others are suppressed.

### Follow-ups
- **What would happen if only close(A) failed after a good body?** That exception would be thrown normally. This `catch` block does not match its type, so it would leave `main`.
- **Is an exception in the catch block connected to the first one?** Only if you pass it as the cause or suppressed exception yourself.

## What are the rules for multi-catch and for rethrowing an exception?
id: multi-catch
level: intermediate
type: concept

### Short answer
Multi-catch, since Java 7, handles several unrelated types in one block: `catch (IOException | SQLException e)`. The types must not be subclasses of each other, and `e` is implicitly final. When you rethrow an unchanged `catch (Exception e)` variable, the compiler knows which checked exceptions the `try` block can really throw, so the method does not have to declare `Exception`.

### Explanation
**Order of catch blocks.** Java takes the first matching block. A block for a parent type before a child type is a compile error.

**Related types.** `catch (FileNotFoundException | IOException e)` does not compile. The first type is already included in the second.

**Unreachable catches.** You cannot catch a checked exception that the `try` block never throws. `Exception` and `Throwable` are allowed, because unchecked exceptions are always possible.

**Precise rethrow.** Look at the example. The method catches `Exception`, but declares only `IOException` and `TimeoutException`. This works as long as you do not assign a new value to `e`. It lets you log or count failures in one place without a vague signature.

Do not use multi-catch only because the types stand next to each other. If the reaction should be different, write separate blocks.

### Example
```java run
import java.io.IOException;
import java.util.concurrent.TimeoutException;

public class Main {
    static int failures = 0;
    static void call(int n) throws IOException, TimeoutException {
        if (n == 1) throw new IOException("network");
        if (n == 2) throw new TimeoutException("slow");
    }
    static void counted(int n) throws IOException, TimeoutException {
        try {
            call(n);
        } catch (Exception e) {
            failures++;
            throw e;
        }
    }
    public static void main(String[] args) {
        for (int i = 0; i < 3; i++) {
            try {
                counted(i);
                System.out.println("fine");
            } catch (IOException | TimeoutException e) {
                System.out.println(e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
        System.out.println(failures);
    }
}
```
```text
fine
IOException: network
TimeoutException: slow
2
```

### Remember
- Specific types first, general types last.
- Multi-catch types must not be related.
- `throw e` keeps the precise types if `e` is not changed.

### Common wrong answers
- "Several catch blocks can run for one exception." Only the first match runs. An exception thrown inside it is not caught by its neighbors.
- "Rethrowing creates a new stack trace." `throw e` keeps the old one, which shows where the object was created.

### Follow-ups
- **What is the type of e in a multi-catch?** The closest common parent type. You can call only methods which that type has.
- **What does fillInStackTrace do before a rethrow?** It replaces the trace with the current position. This hides the origin, so it is almost never wanted.

## Why is exception chaining important?
id: chaining
level: intermediate
type: concept

### Short answer
Each layer should throw exceptions that fit its own level, but the original reason must not be lost. Chaining keeps it: you pass the old exception as the cause to the new one. The stack trace then shows both, with `Caused by:`. Without it, you see what failed, but not why.

### Explanation
A repository that throws `SQLException` forces its callers to know about databases. So it translates to something like `OrderStoreException`. The translation should **add** knowledge, for example the order number, and keep the cause.

How to read a long stack trace: go to the **last** `Caused by:`. That is the root. The lines above show how the problem moved up through the layers. `... 23 more` means that the remaining frames are the same as in the trace above.

If an old exception class has no constructor with a cause, use `initCause`. It can be called only once, and not if the cause was already given to the constructor.

Do not wrap without a reason. Five wrappers that all say "error in service" make the log long and add nothing. Wrap at the border of a layer, once.

### Example
```java run
import java.sql.SQLException;

public class Main {
    static class OrderStoreException extends RuntimeException {
        OrderStoreException(String message, Throwable cause) { super(message, cause); }
    }
    static void save(int id) {
        try {
            throw new SQLException("unique key violated", "23505");
        } catch (SQLException e) {
            throw new OrderStoreException("cannot save order " + id, e);
        }
    }
    static Throwable root(Throwable t) {
        while (t.getCause() != null) t = t.getCause();
        return t;
    }
    public static void main(String[] args) {
        try {
            save(17);
        } catch (OrderStoreException e) {
            System.out.println(e.getMessage());
            if (root(e) instanceof SQLException s) System.out.println(s.getMessage() + " " + s.getSQLState());
        }
    }
}
```
```text
cannot save order 17
unique key violated 23505
```

### Remember
- New exception: adds context. Cause: keeps the origin.
- Read the last `Caused by:` first.
- Wrap once for each layer, not in each method.

### Common wrong answers
- "Putting e.getMessage() in the new message is enough." The stack trace and the type of the original are gone. The message may even be `null`.
- "The cause is found automatically." Java connects nothing by itself when you throw inside a `catch` block.

### Follow-ups
- **When should you not pass the cause on?** When the exception leaves your system, for example in a REST answer. Log it, and send only a safe message and an error id.
- **What does new RuntimeException(e) use as message?** The text of `e.toString()`, that is the class name and message of the cause.

## When do you create a custom exception, and what belongs in it?
id: custom-exceptions
level: intermediate
type: concept

### Short answer
I create one when a caller must react to it differently, or when it carries data that the handler needs, such as an order id or an error code. Otherwise a standard type like `IllegalArgumentException` is enough. A good custom exception has a clear name, constructors that accept a cause, and fields for the important values.

### Explanation
Ask one question first: will anybody ever write `catch (ThisException e)`? If not, you only need a good message.

Design advice:

- **One small hierarchy for each module.** A base class `PaymentException` with a few subclasses lets callers choose the level of detail.
- **Fields instead of text.** A handler should not have to parse the message to find the limit or the id.
- **Unchecked by default** in applications. Use checked when the direct caller has a real alternative.
- **No secrets** in messages. They end up in logs.
- **Serialization.** `Throwable` is `Serializable`. A field that is not serializable can cause trouble if the exception is sent to another JVM.

Too many types are also a problem. Forty exception classes that are all mapped to status 500 have no value. An error **code** as an enum inside one class is often easier.

Since Java 17, the base class can be `sealed`. A `switch` over it is then checked for completeness.

### Example
```java run
public class Main {
    static sealed abstract class PaymentException extends RuntimeException {
        PaymentException(String message) { super(message); }
    }
    static final class LimitExceeded extends PaymentException {
        final long limitCents;
        LimitExceeded(long limitCents) {
            super("limit of " + limitCents + " cents exceeded");
            this.limitCents = limitCents;
        }
    }
    static final class CardExpired extends PaymentException {
        CardExpired() { super("card expired"); }
    }
    static String advice(PaymentException e) {
        return switch (e) {
            case LimitExceeded l -> "pay at most " + l.limitCents;
            case CardExpired c -> "use another card";
        };
    }
    public static void main(String[] args) {
        System.out.println(advice(new LimitExceeded(50_000)));
        System.out.println(advice(new CardExpired()));
    }
}
```
```text
pay at most 50000
use another card
```

### Remember
- A new type only if someone reacts to it.
- Data in fields, not only in the message.
- Always offer a way to pass the cause.

### Common wrong answers
- "Every error case needs its own class." Then nobody knows which ones matter. Use codes or fields for small differences.
- "Custom exceptions should extend Throwable." Extend `RuntimeException` or `Exception`. Handlers for `Exception` would miss a direct child of `Throwable`.

### Follow-ups
- **Can an exception class be generic?** No. `class MyException<T> extends Exception` does not compile, because `catch` cannot check a type that is erased at run time.
- **Can a record be an exception?** No. A record already extends `java.lang.Record` and cannot extend another class.

## Which exceptions may an overriding method declare?
id: overriding-rules
level: intermediate
type: tricky

### Short answer
An overriding method may declare the same checked exceptions, narrower ones, fewer or none. It may not declare new or broader checked exceptions. Unchecked exceptions are always allowed. The reason is that callers work with the parent type and are prepared only for what the parent declares.

### Explanation
Imagine a caller with a variable of type `Reader`. The compiler made the caller handle what `Reader.read` declares. If a subclass could add a checked exception, this caller would get something that nobody checked.

There are three details that interviewers like:

1. **Constructors follow the opposite rule.** A subclass constructor calls `super(...)`, so it must declare at least the checked exceptions of the parent constructor. It may add others.
2. **The declared type of the variable counts.** If the child declares no exception, a call through the child type needs no `try`. A call through the parent type still does.
3. **Two interfaces.** If a class implements two interfaces with the same method, one with `throws IOException` and one without, the implementation may declare only what both allow: nothing.

This rule also explains why `Runnable.run` cannot throw a checked exception, while `Callable.call` can. `Callable` declares `throws Exception`.

### Example
```java error
import java.io.IOException;

class PriceSource {
    long load(String sku) throws IOException { return 100; }
}
class RemotePriceSource extends PriceSource {
    @Override long load(String sku) throws Exception { return 200; }
}
```

This does not compile, because `Exception` is broader than `IOException`. The next version is correct:

```java
class PriceSource {
    long load(String sku) throws IOException { return 100; }
}
class CachedPriceSource extends PriceSource {
    @Override long load(String sku) { return 200; }
    long direct(CachedPriceSource source) { return source.load("a-1"); }
}
```

### Remember
- Narrower or fewer checked exceptions: allowed.
- Unchecked exceptions: no rule.
- Constructors must declare what the parent constructor declares.

### Common wrong answers
- "The throws clause must be identical." It may shrink.
- "throws is part of the signature, so another clause is an overload." Overloads differ in parameters only.

### Follow-ups
- **What if you must throw a checked exception in run()?** Wrap it in an unchecked one, or use `Callable`.
- **How does the rule relate to the Liskov principle?** It is the same idea. A subtype must not surprise code that was written for the parent type.

## What does this program print? An exception in a static initializer
id: output-static-init
level: advanced
type: output

```java
public class Main {
    static class Settings {
        static final int PORT = Integer.parseInt("80a");
        static int port() { return PORT; }
    }
    public static void main(String[] args) {
        for (int i = 0; i < 2; i++) {
            try {
                System.out.println(Settings.port());
            } catch (Throwable t) {
                System.out.println(t.getClass().getSimpleName() + " / "
                        + (t.getCause() == null ? "no cause" : t.getCause().getClass().getSimpleName()));
            }
        }
    }
}
```

### Short answer
The first line is `ExceptionInInitializerError / NumberFormatException`. The second line is `NoClassDefFoundError / ExceptionInInitializerError`. The class is initialized only once. After the failure it stays unusable, and every later use throws `NoClassDefFoundError`.

### Explanation
The first use of `Settings` starts its static initializer. `parseInt` fails. The JVM wraps the exception in an `ExceptionInInitializerError` and marks the class as erroneous.

The second use does not try again. The JVM throws a `NoClassDefFoundError` with the message `Could not initialize class ...`. The name misleads many people. They search the classpath for a missing JAR, although the class is there.

Before Java 17, the second error had no cause. So the only useful information was in the **first** error, perhaps hours earlier in the log. Since Java 17, the JVM attaches the original problem as the cause.

The advice for production: keep static initializers simple. Do not read files, configuration or the network there. A failure cannot be repaired without a restart, and both types are `Error`, so `catch (Exception e)` does not see them.

### Example
```java run
public class Main {
    static class Settings {
        static final int PORT = Integer.parseInt("80a");
        static int port() { return PORT; }
    }
    public static void main(String[] args) {
        for (int i = 0; i < 2; i++) {
            try {
                System.out.println(Settings.port());
            } catch (Throwable t) {
                System.out.println(t.getClass().getSimpleName() + " / "
                        + (t.getCause() == null ? "no cause" : t.getCause().getClass().getSimpleName()));
            }
        }
    }
}
```
```text
ExceptionInInitializerError / NumberFormatException
NoClassDefFoundError / ExceptionInInitializerError
```

### Remember
- A class is initialized once. A failure is final.
- `Could not initialize class` means: look for the first error.
- Both are errors, not exceptions.

### Common wrong answers
- "Both lines show NumberFormatException." The JVM wraps it.
- "NoClassDefFoundError always means a missing JAR." It also follows a failed static initializer.

### Follow-ups
- **What is the difference from ClassNotFoundException?** That one is checked. It comes from loading a class by name, for example with `Class.forName`.
- **What happens if a static block throws a checked exception?** It does not compile. You must catch it inside the block.

## Are exceptions slow, and when does it matter?
id: cost
level: advanced
type: concept

### Short answer
A `try` block costs nothing when no exception is thrown. The expensive part is creating the exception, because its constructor records the whole stack. That cost grows with the depth of the stack. For real failures this does not matter. It matters when exceptions are used for normal results in hot code.

### Explanation
What happens in detail:

1. `new SomeException()` calls `fillInStackTrace`. The JVM walks through the frames and stores compact data for each one.
2. The readable `StackTraceElement` objects are created later, when someone prints or reads the trace. Logging is therefore an additional cost, often the larger one.
3. Throwing means searching for a handler. If the JIT compiler has put thrower and catcher into one compiled method, this can become a simple jump.

Options when exceptions really are a hot spot:

- **Do not use an exception** for an expected result. Return `Optional`, a status, or a sealed result type.
- **Turn off the stack trace** with the constructor `super(message, cause, enableSuppression, writableStackTrace)`. This is protected, so you need your own class. You lose the origin, so use it only for internal control flow.
- **A shared exception constant** is the fastest option, but its stack trace is empty or wrong. Never share one that has suppression turned on, because suppressed exceptions would collect in it.

First prove the problem with a profiler. An overloaded service that rejects thousands of requests in each second is a real example.

### Example
```java run
public class Main {
    static class Rejected extends RuntimeException {
        Rejected(String message) { super(message, null, false, false); }
    }
    static RuntimeException deep(int depth, boolean cheap) {
        if (depth > 0) return deep(depth - 1, cheap);
        return cheap ? new Rejected("queue full") : new IllegalStateException("queue full");
    }
    public static void main(String[] args) {
        System.out.println(deep(100, false).getStackTrace().length);
        System.out.println(deep(100, true).getStackTrace().length);
        System.out.println(deep(100, true));
    }
}
```
```text
102
0
Main$Rejected: queue full
```

### Remember
- Creating is expensive, `try` is free.
- The deeper the stack, the higher the cost.
- Expected outcomes are values, not exceptions.

### Common wrong answers
- "try blocks slow down the code." There is only a table entry that is read when something is thrown.
- "Turn off stack traces everywhere for speed." You then lose the most useful information during an incident.

### Follow-ups
- **Why do some exceptions in production logs have no stack trace?** The JIT compiler may replace an often thrown `NullPointerException` and similar ones by a prepared object. `-XX:-OmitStackTraceInFastThrow` turns this off.
- **How deep can a recorded trace be?** HotSpot stores up to 1,024 frames by default. `-XX:MaxJavaStackTraceDepth` changes the limit.

## How do you handle checked exceptions inside lambdas?
id: lambdas
level: intermediate
type: concept

### Short answer
The standard functional interfaces declare no checked exceptions, so a lambda for `Function` must handle them itself. I either wrap them in an unchecked exception, move the code into a small named method, or use a normal loop. If single failures are expected, I return a result object for each element.

### Explanation
The options and their price:

1. **Try and catch in the lambda.** Correct, but the pipeline becomes hard to read.
2. **A named method** that catches and wraps, for example `this::loadUnchecked`. This is usually the best choice.
3. **An own interface** such as `ThrowingFunction` with a helper that converts it into a `Function`. Good if you need it often.
4. **A loop.** No tricks, precise exceptions. Underrated.
5. **"Sneaky throw".** A generic trick throws a checked exception without declaring it. The caller then cannot even catch it by its type, because the compiler says it is never thrown. Avoid it.

Think about the meaning too. In `list.stream().map(this::load).toList()`, the first exception ends the whole stream. The results so far are lost. If one bad file should not stop the import, each step must return "success or failure" as a value.

### Example
```java run
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.function.Function;

public class Main {
    interface ThrowingFunction<T, R> { R apply(T value) throws IOException; }

    static <T, R> Function<T, R> unchecked(ThrowingFunction<T, R> f) {
        return value -> {
            try {
                return f.apply(value);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        };
    }
    static int size(String file) throws IOException {
        if (file.isEmpty()) throw new IOException("no name");
        return file.length();
    }
    public static void main(String[] args) {
        System.out.println(List.of("a.csv", "bb.csv").stream().map(unchecked(Main::size)).toList());
        try {
            List.of("a.csv", "").stream().map(unchecked(Main::size)).toList();
        } catch (UncheckedIOException e) {
            System.out.println(e.getCause().getMessage());
        }
    }
}
```
```text
[5, 6]
no name
```

### Remember
- `Function`, `Supplier` and `Consumer` allow no checked exceptions.
- Wrap in one place, and keep the cause.
- One exception ends the whole stream.

### Common wrong answers
- "Add throws to the method around the lambda." The lambda body belongs to another method, `apply`. The outer clause does not help.
- "Catch the exception and return null." The `null` causes a `NullPointerException` later, far from the reason.

### Follow-ups
- **Which standard interface allows checked exceptions?** `Callable`, with `V call() throws Exception`.
- **Where do you catch the wrapped exception?** Around the terminal operation, because the lambda runs there, not where `map` is called.

## What happens to exceptions in threads, executors and futures?
id: threads-futures
level: advanced
type: concept

### Short answer
An exception never moves to another thread by itself. In a plain thread or with `execute`, it goes to the uncaught exception handler. With `submit`, it is stored in the `Future`, and `get` throws it inside an `ExecutionException`. A `CompletableFuture` also stores it: `join` throws a `CompletionException`. If nobody asks the future, the failure is invisible.

### Explanation
| Start of the work | Where the exception goes |
|---|---|
| `new Thread(r).start()` | Uncaught exception handler, by default printed to `System.err` |
| `executor.execute(r)` | The same. The pool replaces the worker thread |
| `executor.submit(r)` | Stored in the `Future` |
| `CompletableFuture.supplyAsync` | Stored. Later stages are skipped until `exceptionally` or `handle` |
| `scheduleAtFixedRate` | Stored, and the task is **never started again** |

`ExecutionException` is only the envelope. Look at `getCause()` to decide what to do. Inside `exceptionally` and `handle`, you may get the original exception or a `CompletionException` around it, depending on the stage. Robust code unwraps it.

For `CompletableFuture`, every chain needs an end that handles failures: `join`, `get`, `handle`, `exceptionally` or `whenComplete` with logging. A chain that nobody waits for is where failures disappear.

`orTimeout` (Java 9) completes the future with a `TimeoutException`, but it does not stop the running work. Structured concurrency, with `StructuredTaskScope`, solves the relation between parent and child tasks. In Java 25 it is still a preview feature.

### Example
```java run
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class Main {
    static int charge() { throw new IllegalStateException("card refused"); }

    public static void main(String[] args) throws InterruptedException {
        try (var pool = Executors.newSingleThreadExecutor()) {
            Future<Integer> future = pool.submit(Main::charge);
            try {
                future.get();
            } catch (ExecutionException e) {
                System.out.println("get: " + e.getCause().getMessage());
            }
            var charged = CompletableFuture.supplyAsync(Main::charge, pool);
            try {
                charged.join();
            } catch (CompletionException e) {
                System.out.println("join: " + e.getCause().getMessage());
            }
            System.out.println(charged.thenApply(n -> n + 1).exceptionally(e -> -1).join());
        }
        Thread worker = new Thread(Main::charge);
        worker.setUncaughtExceptionHandler((t, e) -> System.out.println("handler: " + e.getMessage()));
        worker.start();
        worker.join();
    }
}
```
```text
get: card refused
join: card refused
-1
handler: card refused
```

### Remember
- `execute`: handler. `submit`: stored in the future.
- Unwrap `ExecutionException` and `CompletionException`.
- Every asynchronous chain needs an end that handles failures.

### Common wrong answers
- "A try block around thread.start() catches it." `start` returns at once. The exception happens in the other thread.
- "submit and execute differ only in the return value." They also differ in what happens to exceptions.

### Follow-ups
- **What is the difference between handle and whenComplete?** `handle` can replace the failure with a value. `whenComplete` only looks at the result, and the failure continues.
- **How do you find lost failures in a pool?** Override `afterExecute` in `ThreadPoolExecutor` and inspect the future, or wrap each task so that it logs its own failure.

## How would you design the error handling of a REST service?
id: scenario-error-strategy
level: advanced
type: scenario

You take over a service with 60 endpoints. Every controller has its own `try` and `catch`. Clients sometimes get status 200 with an error text, and sometimes a complete stack trace. What do you change?

### Short answer
I separate errors into three groups: mistakes of the client, rejected business requests, and technical failures. Inner layers only throw. One central handler maps types to a status and one common answer format, and it logs once. The client gets a stable error code and an id, never internal details.

### Explanation
**Groups and reactions**

| Group | Status | Log level | Client sees |
|---|---|---|---|
| Invalid input | 400 or 422 | Info, or none | All wrong fields |
| Missing or in conflict | 404, 409 | Info | A code such as `ORDER_CLOSED` |
| Partner or database fails | 502, 503, 504 | Error or warning | General message, maybe `Retry-After` |
| Bug | 500 | Error with stack trace | General message and an error id |

**Rules for the code**

- Controllers contain no `try` blocks. In Spring, a class with `@RestControllerAdvice` does the mapping.
- The format is the same everywhere. RFC 9457 defines "problem details" as a standard JSON format for this.
- The error code is part of the API contract. The text may change, the code may not.
- The error id is written to the log and sent to the client. Support can then find the entry in seconds.
- Retry only what is safe. A timeout during a payment does not say whether the money was booked. You need an idempotency key.

**How to move there.** Do not change 60 endpoints at once. Add the central handler, then remove the local `catch` blocks one by one, with a test for each status. Check whether clients depend on the wrong status 200.

### Example
```java run
import java.util.UUID;

public class Main {
    static class BusinessException extends RuntimeException {
        final String code;
        final int status;
        BusinessException(String code, int status, String message) {
            super(message);
            this.code = code;
            this.status = status;
        }
    }
    record Problem(int status, String code, String detail) {}

    static Problem toProblem(Throwable t) {
        return switch (t) {
            case BusinessException b -> new Problem(b.status, b.code, b.getMessage());
            case IllegalArgumentException i -> new Problem(400, "INVALID_INPUT", i.getMessage());
            default -> {
                String id = UUID.randomUUID().toString();
                // logger.error("error id {}", id, t) belongs here, and nowhere else
                yield new Problem(500, "INTERNAL", "error id with " + id.length() + " characters");
            }
        };
    }
    public static void main(String[] args) {
        System.out.println(toProblem(new BusinessException("ORDER_CLOSED", 409, "order 17 is closed")));
        System.out.println(toProblem(new IllegalArgumentException("quantity must be positive")));
        System.out.println(toProblem(new NullPointerException("secret field name")));
    }
}
```
```text
Problem[status=409, code=ORDER_CLOSED, detail=order 17 is closed]
Problem[status=400, code=INVALID_INPUT, detail=quantity must be positive]
Problem[status=500, code=INTERNAL, detail=error id with 36 characters]
```

### Remember
- Inner layers throw, one place translates and logs.
- Stable codes for machines, text for people.
- No stack trace or SQL text in an answer.

### Common wrong answers
- "Return 200 with an error field, so that clients do not fail." Monitoring, caches and retries depend on the status.
- "Map every exception to 500." The client cannot see whether a repetition makes sense, and your alarms react to typing errors of users.

### Follow-ups
- **Is mapping IllegalArgumentException to 400 safe?** Not always. A bug deep inside your code can throw it too. An own validation exception is more precise.
- **How do you handle errors in message consumers?** Retry with increasing waits, then move the message to a dead letter queue, so that one bad message does not block the others.

## The same failure appears five times in the log. How do you repair that?
id: scenario-log-once
level: intermediate
type: scenario

One failed database call produces five error entries with five stack traces. The alarm counts five errors. Every layer contains this pattern:

```java
class OrderService {
    static final System.Logger LOG = System.getLogger("orders");
    void close(int id) {
        try {
            store(id);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.ERROR, "error in close", e);
            throw e;
        }
    }
    void store(int id) { throw new IllegalStateException("db down"); }
}
```

### Short answer
The rule is: either handle an exception or pass it on, but do not log it and throw it again. I remove the `catch` blocks from the inner layers and log once at the outer border, for example in the central error handler. If a layer has useful information, it wraps the exception with a better message and the cause, instead of logging.

### Explanation
Logging in each layer usually comes from fear: "maybe nobody above logs it". The solution is a guarantee at the border, not repetition. Every entry point needs such a border:

- HTTP requests: the central exception handler.
- Message consumers: the listener container or a wrapper.
- Scheduled jobs: a wrapper around the task.
- Own threads: an uncaught exception handler.

The inner layers can still add context. There are two good ways. Wrap the exception with the business id. Or put the id into the logging context (MDC) at the start of the request, so that every entry contains it.

There is one good reason to log and continue: you really **handled** the problem, for example with a replacement value. Then log once as a warning, and do not throw.

Also check the opposite problem: `catch` blocks that neither log nor throw. When you clean up, you often find both.

### Example
```java run
import java.util.function.Supplier;

public class Main {
    static class OrderException extends RuntimeException {
        OrderException(String message, Throwable cause) { super(message, cause); }
    }
    static void store(int id) { throw new IllegalStateException("db down"); }

    static String close(int id) {
        try {
            store(id);
            return "closed";
        } catch (IllegalStateException e) {
            throw new OrderException("cannot close order " + id, e);
        }
    }
    static String border(Supplier<String> request) {
        try {
            return request.get();
        } catch (RuntimeException e) {
            System.out.println("ERROR " + e.getMessage() + " <- " + e.getCause().getMessage());
            return "status 500";
        }
    }
    public static void main(String[] args) {
        System.out.println(border(() -> close(17)));
    }
}
```
```text
ERROR cannot close order 17 <- db down
status 500
```

### Remember
- Handle it or pass it on. Not both.
- Every entry point needs one place that logs.
- Context belongs in the exception message or the MDC.

### Common wrong answers
- "Keep the entries, but on debug level." The duplicate code stays, and the useful context is still missing.
- "Log only e.getMessage() to make it shorter." You lose the stack trace, and the message may be `null`.

### Follow-ups
- **How do you pass an exception to a logger correctly?** As the last argument, without a placeholder: `log.error("cannot close order {}", id, e)`.
- **Should an expected business rejection be an error entry?** No. A refused discount code is normal. Use info level or a metric, so that errors stay meaningful.

## Validate an order and report all problems at once
id: coding-validation
level: intermediate
type: coding

A form sends an order with a customer name, a quantity and an email. Write a method `validate` that throws **one** exception with **all** problems, not only the first.

- Name `"Mia"`, quantity 2, email `"mia@example.com"` is accepted
- Empty name, quantity 0, email `"mia"` gives three problems
- The caller must be able to read the problems as a list, without parsing text
- `null` values must not cause a `NullPointerException`

### Short answer
I collect the messages in a list and throw a custom `ValidationException` at the end if the list is not empty. The exception holds an unmodifiable copy of the list, so a REST handler can turn each problem into one entry of the answer. The cost is constant for a fixed number of fields.

### Explanation
Fail fast is a good rule for programming errors. For user input it is annoying: the user corrects one field, sends the form again and gets the next message.

Design decisions worth saying aloud:

- **Checking and throwing are separate.** `problems(...)` returns the list, `validate(...)` throws. The first one is easy to test.
- **The list is a field** of the exception. `List.copyOf` protects it against later changes.
- **The message contains all problems** for the log, but not the rejected values, because they may be personal data.
- **An unchecked type**, because the reaction is central: status 400.

An alternative is to return a sealed `Result` type instead of throwing. This is a matter of style. If the caller always handles the failure directly, a result type is clear. If the handler is three layers above, an exception is simpler.

### Solution
```java run
import java.util.ArrayList;
import java.util.List;

public class Main {
    static class ValidationException extends RuntimeException {
        private final transient List<String> problems;
        ValidationException(List<String> problems) {
            super(problems.size() + " problems: " + String.join("; ", problems));
            this.problems = List.copyOf(problems);
        }
        List<String> problems() { return problems; }
    }
    record OrderForm(String name, int quantity, String email) {}

    static List<String> problems(OrderForm f) {
        List<String> found = new ArrayList<>();
        if (f.name() == null || f.name().isBlank()) found.add("name is missing");
        if (f.quantity() < 1) found.add("quantity must be at least 1");
        if (f.email() == null || !f.email().contains("@")) found.add("email is not valid");
        return found;
    }
    static OrderForm validate(OrderForm f) {
        List<String> found = problems(f);
        if (!found.isEmpty()) throw new ValidationException(found);
        return f;
    }
    public static void main(String[] args) {
        System.out.println(validate(new OrderForm("Mia", 2, "mia@example.com")).name() + " accepted");
        for (OrderForm f : List.of(new OrderForm(" ", 0, "mia"), new OrderForm("Tom", 1, null))) {
            try {
                validate(f);
            } catch (ValidationException e) {
                System.out.println(e.problems().size() + " " + e.problems());
            }
        }
    }
}
```
```text
Mia accepted
3 [name is missing, quantity must be at least 1, email is not valid]
1 [email is not valid]
```

### Remember
- Collect first, throw once.
- Give the handler data, not text to parse.
- Do not log rejected personal data.

### Common wrong answers
- "Throw at the first problem." This does not fulfil the task, and users must send the form several times.
- "Use a try block for each field and join the messages." Exceptions are not needed to collect simple checks.

### Follow-ups
- **How do frameworks do this?** Bean Validation returns a set of violations, one for each broken rule. Spring turns them into an exception that contains the list.
- **Is a check for the @ sign enough for an email?** It finds typing errors. Only a confirmation message proves that the address exists.

## Write a retry helper with exponential backoff
id: coding-retry
level: advanced
type: coding

Write `retry(task, maxAttempts, firstWaitMillis)`. It runs a task and repeats it after a failure.

- Only an `IOException` is repeated. Other exceptions are thrown at once
- The wait doubles after each failure, for example 100, 200, 400 milliseconds
- After the last attempt the last exception is thrown, and the earlier ones are suppressed in it
- An interruption stops the retry
- Tests must run without real waiting

### Short answer
A loop calls the task. On an `IOException` I remember it, wait and double the wait. After the last attempt I throw the last exception with the earlier ones added as suppressed. The waiting is an interface, so a test can replace it. `InterruptedException` is not caught, so it stops the loop.

### Explanation
Points that separate a good solution from a simple one:

1. **What may be repeated?** A timeout, yes. An invalid argument, never: it fails the same way each time.
2. **No wait after the last attempt.** Otherwise the caller waits for nothing.
3. **Do not swallow the interruption.** A `catch (Exception e)` around `sleep` would do that.
4. **Keep the history.** The first failure is often the interesting one.
5. **Declare precise types.** The method declares `IOException` and `InterruptedException`, not `Exception`, so callers know what to expect.

In production you also need **jitter**, a random part of the wait. Otherwise a thousand clients repeat their calls at the same moment and overload the recovering service. You also need an upper limit for the wait and for the total time.

Finally, the operation must be **idempotent**. Repeating "charge the card" after a timeout can charge it twice, unless the provider recognizes the same request by a key.

### Solution
```java run
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class Main {
    interface Task<T> { T run() throws IOException; }
    interface Sleeper { void sleep(long millis) throws InterruptedException; }

    static <T> T retry(Task<T> task, int maxAttempts, long firstWait, Sleeper sleeper)
            throws IOException, InterruptedException {
        if (maxAttempts < 1) throw new IllegalArgumentException("maxAttempts: " + maxAttempts);
        List<IOException> earlier = new ArrayList<>();
        long wait = firstWait;
        for (int attempt = 1; ; attempt++) {
            try {
                return task.run();
            } catch (IOException e) {
                if (attempt == maxAttempts) {
                    for (IOException old : earlier) if (old != e) e.addSuppressed(old);
                    throw e;
                }
                earlier.add(e);
            }
            sleeper.sleep(wait);
            wait *= 2;
        }
    }

    public static void main(String[] args) throws Exception {
        List<Long> waits = new ArrayList<>();
        int[] calls = {0};
        Task<String> unstable = () -> {
            if (++calls[0] < 3) throw new IOException("timeout " + calls[0]);
            return "paid";
        };
        String result = retry(unstable, 5, 100, waits::add);
        System.out.println(result + " after " + calls[0] + " calls, waits " + waits);
        calls[0] = -10;
        try {
            retry(unstable, 3, 100, waits::add);
        } catch (IOException e) {
            System.out.println(e.getMessage() + ", suppressed " + e.getSuppressed().length);
        }
    }
}
```
```text
paid after 3 calls, waits [100, 200]
timeout -7, suppressed 2
```

### Remember
- Repeat only temporary failures of idempotent operations.
- Limit the attempts, and add jitter in production.
- Make the waiting replaceable for tests.

### Common wrong answers
- "Catch Exception and try again." This repeats bugs and swallows interruptions.
- "Wait the same short time each time." It keeps the pressure on a service that is already overloaded.

### Follow-ups
- **Why the check old != e?** A task might throw the same exception object twice. Adding an exception to itself throws an `IllegalArgumentException`.
- **When does a retry make things worse?** When several layers retry. Three layers with three attempts each can cause 27 calls. Retry in one layer only, and add a circuit breaker.
