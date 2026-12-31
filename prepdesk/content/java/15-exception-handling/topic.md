---
title: Exception handling
day: 6
minutes: 55
summary: Explain the exception hierarchy, release resources safely, avoid the finally traps, and design an error strategy for a whole service.
---
## In simple words

An **exception** is an object that says: "I could not do what my name promises." A method that loads an order either returns the order or throws an exception. The caller cannot mistake a failure for a normal result.

Think of a restaurant. The cook finds that there is no fish left. The cook does not decide what the guest will eat instead. The problem goes to the waiter, who can offer another dish. If the waiter cannot solve it, it goes to the manager.

Java works the same way:

1. Code that meets a problem **throws** an exception.
2. The normal flow stops. Java goes back through the calling methods.
3. The first method with a matching `catch` handles it.
4. If nobody catches it, the thread ends and the stack trace is printed.

On the way back, `finally` blocks and try-with-resources clean up: they close files, connections and locks.

The main skill is not the syntax. It is deciding **who** can do something useful about a problem.

## In detail

### The hierarchy

```diagram tree The exception types every developer should know
Throwable
  Error
    OutOfMemoryError
    StackOverflowError
  Exception
    IOException
    SQLException
    InterruptedException
    RuntimeException
      IllegalArgumentException
      IllegalStateException
      NullPointerException
```

- **`Error`** signals a serious problem of the JVM or the environment. Normal code does not catch it.
- **Checked exceptions** are `Throwable`, `Exception` and all their subclasses, except the branches of `RuntimeException` and `Error`. The compiler demands that you catch or declare them.
- **Unchecked exceptions** are `RuntimeException`, `Error` and their subclasses. The compiler demands nothing.

### The keywords

| Keyword | Meaning |
|---|---|
| `throw` | Throws one exception object now |
| `throws` | Part of the method signature: these exceptions may leave the method |
| `try` | The block that is watched |
| `catch` | Handles a type and its subtypes. The first match wins |
| `finally` | Runs afterwards, with or without an exception |

A `catch` for a parent type must come after its subtypes. The other order does not compile, because the later block could never be reached.

### Try-with-resources

Since Java 7, `try (var in = open())` closes every resource that implements `AutoCloseable`. Resources are closed in reverse order, and **before** a `catch` or `finally` block of the same statement runs. Since Java 9, you can also name an existing variable that is effectively final: `try (in)`.

### Chaining

When you translate an exception, pass the old one as the **cause**: `throw new OrderException("cannot load order " + id, e)`. The stack trace then contains both, connected by `Caused by:`.

## Internal working

### How a handler is found

The compiler writes an **exception table** into each method. Each row holds a range of instructions, a type and the address of the handler. Entering a `try` block costs nothing, because no instruction is executed for it.

When an exception is thrown, the JVM searches the table of the current method. If no row matches, it removes the stack frame of this method and continues with the caller.

```diagram flow How the JVM looks for a handler
throw -> search exception table of this method
search exception table of this method -[match]-> run the handler
search exception table of this method -[no match]-> remove this frame
remove this frame -> search the caller
```

### What finally becomes

There is no special instruction for `finally` in modern class files. The compiler **copies** the block to every way out: the normal end, each `return`, and a hidden handler that catches everything and throws it again. This explains two effects. A `return` in `finally` replaces an earlier result or exception. And changing a local variable in `finally` does not change a value that `return` has already calculated.

### What try-with-resources becomes

The compiler creates code like this: if the body fails, close the resource. If closing fails too, attach the second exception to the first one with `addSuppressed`, then throw the first. If only closing fails, that exception is thrown normally. A resource that is `null` is skipped.

### Where the cost is

Creating an exception is the expensive part. The constructor of `Throwable` calls `fillInStackTrace`, which walks through the stack and records each frame. The deeper the stack, the more work. Throwing and catching inside one compiled method is much cheaper.

## Real-world examples

- **Validation at the border.** A REST controller receives a negative quantity. The domain class throws `IllegalArgumentException`, or a validation error with all problems, and the client gets status 400.
- **Translation between layers.** The repository catches `SQLException` and throws `OrderStoreException` with the cause. The service does not need to know that there is a database.
- **Retry.** A call to a payment provider fails with a timeout. A small retry component waits and tries again, but only for errors that can pass by themselves.
- **Clean shutdown.** A worker thread gets an `InterruptedException`, stops its loop and closes its connection.
- **Alternative values.** If the recommendation service fails, the shop shows the page without recommendations and logs a warning.

## Code walkthrough

The program imports payments from text lines. It shows a resource, a translated exception and a suppressed one.

```java run
import java.util.List;

public class Main {
    static class ImportException extends RuntimeException {
        ImportException(String message, Throwable cause) { super(message, cause); }
    }

    static class Source implements AutoCloseable {
        private final boolean failOnClose;
        Source(boolean failOnClose) { this.failOnClose = failOnClose; }
        int read(String line) { return Integer.parseInt(line); }
        @Override public void close() {
            System.out.println("closing");
            if (failOnClose) throw new IllegalStateException("connection lost");
        }
    }

    static int importAll(List<String> lines, boolean failOnClose) {
        int sum = 0, number = 0;
        try (Source source = new Source(failOnClose)) {
            for (String line : lines) {
                number++;
                sum += source.read(line);
            }
            return sum;
        } catch (NumberFormatException e) {
            throw new ImportException("line " + number + " is not a number", e);
        } finally {
            System.out.println("finished after line " + number);
        }
    }

    public static void main(String[] args) {
        System.out.println(importAll(List.of("10", "20"), false));
        try {
            importAll(List.of("10", "x7"), true);
        } catch (ImportException e) {
            System.out.println(e.getMessage());
            System.out.println("cause: " + e.getCause().getMessage());
            System.out.println("suppressed: " + e.getCause().getSuppressed()[0].getMessage());
        }
    }
}
```

```text
closing
finished after line 2
30
closing
finished after line 2
line 2 is not a number
cause: For input string: "x7"
suppressed: connection lost
```

1. In the first call everything works. The resource is closed, then `finally` runs, and only then the caller gets 30.
2. In the second call, `parseInt` throws a `NumberFormatException` for `x7`.
3. Before the `catch` block runs, the resource is closed. That is why `closing` is printed first.
4. `close` fails as well. Its exception does not replace the first one. It is attached as **suppressed**.
5. The `catch` block adds information that the reader needs, the line number, and keeps the original as the cause.
6. The caller sees one exception with the complete story: what failed, why, and what else went wrong.

## Advantages and disadvantages

| Advantages | Disadvantages |
|---|---|
| Normal code stays free of error checks after each call | The flow is less visible than a return value |
| A failure cannot be ignored by accident | An empty `catch` block hides it completely |
| Stack trace and cause show the origin | Creating a stack trace costs time in hot code |
| Checked exceptions document what can fail | They do not fit into lambdas and spread through signatures |
| Resources are closed reliably | Cleanup code in `finally` can hide the first problem |

## Comparison

| | Checked exception | Unchecked exception | Result value |
|---|---|---|---|
| Example | `IOException` | `IllegalArgumentException` | `Optional`, a sealed `Result` type |
| The compiler forces a reaction | Yes | No | Partly, you must open the value |
| Works in standard lambdas | No | Yes | Yes |
| Has a stack trace | Yes | Yes | No |
| Good for | Failures a direct caller can handle | Programming errors, failures handled far above | Expected outcomes, such as "not found" |

The three keywords that sound alike:

| | `final` | `finally` | `finalize()` |
|---|---|---|---|
| What it is | Modifier | Block after `try` | Method of `Object` |
| Purpose | Cannot be changed, overridden or extended | Clean up | Old cleanup before garbage collection |
| Today | Use it | Mostly replaced by try-with-resources | Deprecated for removal since Java 18 |

## Common mistakes

- **An empty `catch` block.** The failure disappears, and the program continues with wrong data.
- **Losing the cause.** `throw new OrderException(e.getMessage())` removes the most important part of the stack trace.
- **Logging and throwing again.** The same failure appears three times in the log, in three layers.
- **Catching `Exception` around everything.** A `NullPointerException` from a bug is then treated like a network failure.
- **`return` or `throw` in `finally`.** It replaces the original exception without any trace.
- **Swallowing `InterruptedException`.** The thread cannot be stopped anymore.
- **Using exceptions for normal decisions.** For example, `parseInt` in a loop to test which texts are numbers in a very large file.
- **Messages without values.** "Invalid amount" is much less useful than "amount must be positive, but was -5".

## Best practices

1. Throw early, catch late. Check arguments at the start. Catch only where you can react.
2. Use try-with-resources for everything that can be closed.
3. Use the standard types: `IllegalArgumentException`, `IllegalStateException`, `UnsupportedOperationException`.
4. Create your own type when a caller must react differently to it.
5. Always pass the cause when you translate.
6. Put the relevant ids and values into the message, but no passwords, tokens or card numbers.
7. Log once, at the place where the exception is handled.
8. Do not catch `Throwable` in business code. A framework at the outer border may do it.
9. After `catch (InterruptedException e)`, throw it again or call `Thread.currentThread().interrupt()`.
10. If you really ignore an exception, write down why. Since Java 22, `catch (NumberFormatException _)` shows that you do not need the variable.

## Production scenarios

### A scheduled job stopped days ago, and nobody noticed

`scheduleAtFixedRate` stops repeating a task as soon as one run throws an exception. The exception is stored in the `ScheduledFuture`, and nobody reads it. Catch and log exceptions inside the task, and add an alert on the time of the last successful run.

### The log shows a NullPointerException without a stack trace

If the same place throws again and again, the HotSpot JIT compiler may use a prepared exception object without a stack trace. The option is called `OmitStackTraceInFastThrow` and is on by default. Search the older logs for the first occurrences, which are complete. You can also start the service with `-XX:-OmitStackTraceInFastThrow`.

### The database connection pool runs empty after errors

The code closes the connection at the end of the method, but not when a query throws. After some failures all connections are gone, and every request waits. Thread dumps show threads waiting inside the pool. Use try-with-resources for the connection, the statement and the result set.

### Money was booked, although the request failed

In Spring, a transaction is rolled back by default for unchecked exceptions and errors, but not for checked ones. A method that throws a checked `PaymentException` commits what it has done so far. Set the rollback rule, or use an unchecked type.

## Quick revision

- `Throwable` has two branches: `Error` and `Exception`. `RuntimeException` is below `Exception`.
- Checked: everything except `RuntimeException`, `Error` and their subclasses.
- try-with-resources closes in reverse order, before `catch` and `finally`.
- An exception from `close` becomes suppressed if the body already failed.
- Never `return` in `finally`.
- Specific `catch` blocks first. Multi-catch types must not be related.
- An overriding method may not add broader checked exceptions.
- The stack trace is the expensive part.
- `submit` stores the exception in the `Future`. `execute` gives it to the uncaught exception handler.
- `sleep` and `wait` clear the interrupt flag when they throw. Restore it.
- Translate with a cause, log once, answer the client without internal details.
