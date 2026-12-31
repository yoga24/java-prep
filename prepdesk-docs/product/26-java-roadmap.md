# 26 Java roadmap and content plan

> **Order replaced** on 31 December 2026 by the [milestones](../delivery/27-milestones.md). This page stays as the design for later milestones.

The visible plan of Release 1: **42 days, 97 activities**. 44 come from checklist Days 1 to 11, with exact wording and order. 53 are additions, marked with *(added)*. They cover your topic list where the checklist is silent: design patterns, modern Java, algorithms, unit testing, debugging and refactoring.

Checklist Day 12 onward stays stored in full and appears when its module is released. Day 14 mixes Java and Spring, so it appears with Release 2.

## Daily plan

### Week 1: Language and objects

Level: foundation.

| Day | Activities |
|---|---|
| 1 | OOP principles<br>Interfaces, abstract classes and composition *(added)* |
| 2 | SOLID principles<br>Coding: refactor a class to SOLID *(added)* |
| 3 | String / StringBuilder / StringBuffer<br>String pool and immutability *(added)* |
| 4 | Coding: arrays<br>Two pointers and sliding window *(added)* |
| 5 | equals() and hashCode()<br>Immutable classes |
| 6 | Java records<br>Coding: strings |
| 7 | Weekly review *(added)*<br>15 questions on objects and strings *(added)*<br>2 coding problems *(added)*<br>Speak: explain equals and hashCode *(added)* |

### Week 2: Collections

Level: foundation to working knowledge.

| Day | Activities |
|---|---|
| 8 | ArrayList vs LinkedList<br>Fail-fast iteration *(added)* |
| 9 | HashMap internals<br>Dry run: a collision *(added)* |
| 10 | HashSet / TreeSet<br>Coding: HashMap |
| 11 | Queue / Deque<br>PriorityQueue |
| 12 | Comparable vs Comparator<br>Coding: sorting |
| 13 | LinkedHashMap and an LRU cache *(added)*<br>Choosing a collection *(added)* |
| 14 | Weekly review *(added)*<br>15 questions on collections *(added)*<br>2 coding problems *(added)*<br>Predict the output: collections *(added)* |

### Week 3: Functional Java, errors and tests

Level: working knowledge.

| Day | Activities |
|---|---|
| 15 | Streams<br>map/filter/flatMap |
| 16 | Collectors<br>Coding: stream problems |
| 17 | Exception handling<br>Error strategy in a service *(added)* |
| 18 | Generics<br>Wildcards and type erasure *(added)* |
| 19 | Optional<br>Coding: mixed problem |
| 20 | Unit testing *(added)*<br>Coding: find and fix a bug *(added)* |
| 21 | Weekly revision<br>20 Java interview questions<br>2 coding problems<br>Speak: explain HashMap |

### Week 4: Concurrency

Level: working knowledge to senior.

| Day | Activities |
|---|---|
| 22 | Thread lifecycle<br>Runnable / Callable |
| 23 | ExecutorService<br>Coding: thread basics |
| 24 | synchronized<br>Lock / ReentrantLock |
| 25 | Atomic classes<br>Deadlocks |
| 26 | CompletableFuture<br>ConcurrentHashMap |
| 27 | Thread pools<br>Coding: concurrency problem<br>Virtual threads *(added)* |
| 28 | Weekly review *(added)*<br>20 questions on concurrency *(added)*<br>Find the race condition *(added)*<br>Mock: 30 minutes *(added)* |

### Week 5: JVM, design and modern Java

Level: senior.

| Day | Activities |
|---|---|
| 29 | JVM memory<br>Heap vs Stack |
| 30 | Garbage collection basics<br>Memory leak scenarios |
| 31 | Class loading and JIT *(added)*<br>Reading a thread dump and heap histogram *(added)* |
| 32 | Creational and structural patterns *(added)*<br>Coding: apply a pattern *(added)* |
| 33 | Behavioral patterns *(added)*<br>Refactoring step by step *(added)* |
| 34 | Sealed classes and pattern matching *(added)*<br>Text blocks, var and sequenced collections *(added)* |
| 35 | Weekly review *(added)*<br>20 senior scenario questions *(added)*<br>Coding: optimize a slow method *(added)*<br>Mock: 45 minutes *(added)* |

### Week 6: Algorithms and interview practice

Level: interview level.

| Day | Activities |
|---|---|
| 36 | Time and space complexity *(added)*<br>Linked lists and stacks *(added)* |
| 37 | Binary search *(added)*<br>Recursion and backtracking *(added)* |
| 38 | Trees *(added)*<br>Breadth-first and depth-first search *(added)*<br>Coding: graph problem *(added)* |
| 39 | Heaps and greedy choices *(added)*<br>Dynamic programming *(added)* |
| 40 | Weak topic repair *(added)*<br>Coding: mixed medium problems *(added)* |
| 41 | Timed coding interview *(added)*<br>Review the solutions *(added)* |
| 42 | Mock: Java interview, 60 minutes *(added)*<br>Final Java revision *(added)*<br>Java readiness review *(added)* |

## Your topic list and where it is taught

| Topic | Days | Senior-level depth |
|---|---|---|
| OOP and SOLID | 1, 2 | Composition over inheritance, when SOLID adds cost |
| Strings | 3, 6 | Pool, compact strings, concatenation cost |
| Arrays and string programming | 4, 6 | Two pointers, sliding window |
| equals() and hashCode() | 5 | Broken keys, inheritance, records |
| Immutable classes and records | 5, 6 | Safe publication, defensive copies |
| Collections and internals | 8 to 13 | Resizing, tree buckets, memory cost, choice under load |
| Comparable and Comparator | 12 | Consistency with equals, null handling |
| Streams and functional programming | 15, 16 | Laziness, collectors, when not to use parallel streams |
| Exceptions and generics | 17, 18 | Error strategy, erasure, wildcards |
| Multithreading and concurrency | 22 to 28 | Memory model, pool sizing, deadlock analysis, virtual threads |
| JVM and memory management | 29 to 31 | Collector choice, leaks, dumps |
| Design patterns | 32, 33 | Patterns in the JDK, overuse |
| Modern Java features | 6, 27, 34 | Records, sealed types, pattern matching, virtual threads |
| Data structures and algorithms | 4, 10 to 16, 36 to 41 | Trade-offs explained aloud |
| Unit testing, debugging, refactoring | 2, 20, 28, 33, 35 | Test design, race conditions, safe change |

## What every topic contains

| Requested part | Sections of the topic page |
|---|---|
| Conceptual explanation | 01 to 04 |
| Internal working and diagrams | 05 to 08 |
| Practical code examples | 09, 10 |
| Common mistakes | 14 |
| Real-world use cases | 15, 16 |
| Interview questions and answers | 17 to 19 |
| Senior-level scenario questions | 20 |
| Coding challenges | 22 |
| Output prediction | 21, linked to the question bank |
| Quick revision notes | 23, 25 |
| Self-assessment | 24 |

These 11 parts are the minimum for each of the 56 topics in Release 1. Sections 11 to 13, 26 and 27 are added where they help. A topic without all 11 parts is not published. This replaces the smaller "Core" level for Java only.

**Progress inside a topic:** foundation, then working, then senior. Learners with 10 or more years take a five-question check first and start at the level they pass.

## Question bank

Targets for Release 1, not existing content. Today there is one finished problem.

| Coding problems | Beginner | Intermediate | Advanced | Total |
|---|---|---|---|---|
| Fundamentals: arrays, strings, loops | 14 | 6 | 0 | 20 |
| Java-specific programming | 4 | 7 | 3 | 14 |
| Data structures and algorithms | 8 | 18 | 10 | 36 |
| Streams and collections | 4 | 8 | 4 | 16 |
| Concurrency | 1 | 5 | 4 | 10 |
| Debugging | 3 | 5 | 2 | 10 |
| Code optimization | 0 | 4 | 2 | 6 |
| SOLID and design patterns | 1 | 4 | 3 | 8 |
| **Total** | **35** | **57** | **28** | **120** |

Plus about 400 questions: concepts, output prediction, find the bug, and senior scenarios. More can be added as content packs without a new version of the application.

## Every problem must prove itself

CONT-11 blocks publication until all of these pass:

1. Every reference solution passes on Java 17, 21 and 25, unless the problem names a minimum version.
2. At least two known wrong solutions fail.
3. At least three edge cases are tagged, such as empty input, limits and duplicates.
4. At least two approaches exist, with complexity explained, where more than one is sensible.
5. Hints do not contain the solution.
6. Problem text, tests and solutions are original.

## Writing effort

| Item | Amount | Hours |
|---|---|---|
| Topics, 3 to 5 hours each | 56 | 170 to 280 |
| Problems, 1.5 to 3 hours each | 120 | 180 to 360 |
| Questions, 10 to 15 minutes each | 400 | 65 to 100 |
| **Total** | | **415 to 740** |

For the first usable version: weeks 1 and 2, 40 problems and 100 questions, about 120 to 220 hours. These are estimates for a person writing and checking by hand.
