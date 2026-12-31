# Project status

As of 31 December 2026. **Milestone 1 is complete and usable.**

| | |
|---|---|
| Topics | 23 |
| Interview questions | 483: 101 basic, 223 intermediate, 159 advanced |
| By type | 243 concept, 50 tricky, 53 scenario, 71 predict the output, 66 coding |
| Quiz questions | 229 |
| Diagrams | 67 |

## Working features

Daily checklist, roadmap sidebar, lessons with table of contents, question lists with filters, answers that open, practice rounds with self-rating, bookmarks, revision marks, notes, quizzes, search, dashboard, continue where you stopped, reading mode, light and dark theme, text size, export and import of progress.

## Last verification

31 December 2026, in this folder, after a fresh install of the libraries:

- Build without errors, and identical to the file built before the move.
- 7 of 7 app tests.
- 613 Java blocks checked and 515 programs run on JDK 25, 0 problems.
- 29 of 29 tests of the Java runner for milestone 2.

Before the move, all 74 pages were opened at 360, 768, 1280 and 1440 pixels: nothing overflowed, and all text had enough contrast.

## Topics

| Day | Topic | Folder | Questions | Advanced | Coding |
|---|---|---|---|---|---|
| 1 | OOP principles | `01-oop-principles` | 20 | 5 | 2 |
| 1 | SOLID principles | `02-solid-principles` | 21 | 7 | 2 |
| 1 | String, StringBuilder and StringBuffer | `03-string-stringbuilder-stringbuffer` | 22 | 6 | 2 |
| 1 | Arrays and string programming | `04-arrays-and-string-programming` | 20 | 5 | 10 |
| 2 | equals() and hashCode() | `05-equals-and-hashcode` | 21 | 6 | 3 |
| 2 | Immutable classes | `06-immutable-classes` | 20 | 6 | 3 |
| 2 | Java records | `07-java-records` | 22 | 8 | 2 |
| 3 | ArrayList vs LinkedList | `08-arraylist-vs-linkedlist` | 22 | 6 | 3 |
| 3 | HashMap internals | `09-hashmap-internals` | 17 | 5 | 3 |
| 3 | HashSet vs TreeSet | `10-hashset-vs-treeset` | 21 | 8 | 3 |
| 4 | Queue and Deque | `11-queue-and-deque` | 19 | 7 | 2 |
| 4 | PriorityQueue | `12-priorityqueue` | 21 | 9 | 3 |
| 4 | Comparable vs Comparator | `13-comparable-vs-comparator` | 22 | 8 | 3 |
| 5 | Streams and Collectors | `14-streams-and-collectors` | 22 | 4 | 5 |
| 6 | Exception handling | `15-exception-handling` | 19 | 5 | 2 |
| 6 | Generics | `16-generics` | 22 | 8 | 2 |
| 6 | Optional | `17-optional` | 21 | 7 | 2 |
| 8 | Threads and executors | `18-threads-and-executors` | 22 | 7 | 2 |
| 9 | Locks, atomics and deadlocks | `19-locks-atomics-deadlocks` | 22 | 8 | 2 |
| 10 | CompletableFuture, ConcurrentHashMap and thread pools | `20-async-and-thread-pools` | 21 | 8 | 3 |
| 11 | JVM internals | `21-jvm-internals` | 22 | 11 | 2 |
| X1 | Design patterns | `22-design-patterns` | 22 | 8 | 3 |
| X2 | Modern Java features | `23-modern-java-features` | 22 | 7 | 2 |

X1 and X2 are the two topics added after day 11. Day 7 is revision and has no topic of its own.

## Known gaps

- HashMap internals has 17 questions. All other topics have 19 to 22, although this one comes up in many interviews.
- Tested only in the built-in browser of the Claude app, not in Safari, Chrome or Firefox, and not with a screen reader.
- Four code blocks are not compiled, because they need a library, a module or a preview feature.
- Statements about older Java versions and about Spring, Hibernate, Jackson and similar libraries come from general knowledge. Only JDK 25 was available for checking.
- No outside Java expert has reviewed the content.
