# Test: dry-run recording and autocomplete

**Result: both designs work on this Mac.** Tested on 31 December 2026 with Oracle JDK 25.0.3, inside the same macOS sandbox and limits that the Java runner uses. Only the Monaco editor was downloaded, for part 3. PrepDesk itself was not changed.

The test programs are throwaway code in [feasibility-tests](feasibility-tests/). [`run.sh`](feasibility-tests/run.sh) repeats parts 1 and 2 in about a minute.

## 1. Recording a run

A small program inside the sandbox changes the learner's classes in memory while Java loads them. At each line it writes the line number and the visible variables.

| Question | Result |
|---|---|
| Does it work without a debugger connection? | Yes. Files, network and other programs stay blocked |
| Are the steps true? | 558 steps and 1,879 values of 13 programs were compared with the JDK's own debugger: no difference. 28 values, such as exceptions, were not compared |
| Does recording change the answer? | No, in 13 of 13 programs |
| How long does it take? | Compile and recorded run: median 0.3 s, 95% within 0.35 s. Target: 3 s |
| Java versions | Code compiled for 17, 21 and 25 can be recorded |

The programs cover a map, sliding window, binary search, linked list, tree, graph, dynamic programming, backtracking, heap, streams, exceptions, and records with sealed types.

**Difficult programs: 19 of 19 pass.** They include an endless loop, endless recursion, a deadlock, threads, a collection that contains itself and very large data. Two problems were found and fixed in the test code:

- Reading a JDK view of a learner's own list called the learner's code and changed the answer. Such views now show only their type.
- A very long method became larger than Java allows. It now runs unrecorded, with a notice.

### Limits to show or design for

- A loop written on one line is one step for each pass through a line, not for each part of the line.
- Static fields are not shown yet. A collection class written by the learner is shown by its fields.
- With threads, recording changes the timing. A race may appear or disappear, so the page must say so.
- Large grids reach the 4 MB limit before 2,000 steps. Sending only changed values would solve this.
- The recorder's class needs a name that a learner will not use.

## 2. Autocomplete

A separate process in the sandbox asks the JDK's compiler which names fit at the cursor. It analyzes and never runs the code.

| Question | Result |
|---|---|
| Correct suggestions | 100 of 100 positions on each of Java 17, 21 and 25 |
| Positions written after the service was finished | 40 of 40, on Java 21 |
| Expected names among the first 8, after 2 letters | 78 of 79 on Java 21 |
| Speed | 95% within 15 ms, or 50 ms in a file of 1,000 lines. Target: 200 ms |
| Start | 0.2 s |
| Memory | About 310 to 350 MB, steady over 4,000 requests |
| Broken or hostile source | 5 of 5 did not stop the service. Two of them got an error instead of suggestions |

The positions include lambdas, streams, records, pattern matching, unfinished lines and errors elsewhere in the file. The first run got only 39 of 100, because unfinished statements were not searched. Two expectations in the test list were also wrong and were corrected: they expected names that did not match the typed letters.

### Limits to show or design for

- One compiler option that continues after a syntax error is **not documented by the JDK**. A new Java version could change it, so these 140 positions must run on every JDK update.
- I wrote the test positions myself. Real typing will show gaps.

## Consequences

1. Dry runs of the learner's own code stay in Release 1. The fallback is not needed.
2. Autocomplete uses the JDK's compiler. Eclipse JDT Language Server is not needed.
3. Estimates stay unchanged. The test removes doubt about the method, but the screens, storage and tests are still to be built.

## 3. Autocomplete inside Monaco

**Result: it works in the real editor, within the 200 ms target.** Tested on the same day with Monaco 0.58.0 (MIT license) in the Chromium browser of the Claude app. Monaco was the only download: 14.7 MB from the npm registry, with a matching checksum. It was deleted after the test. The page is throwaway code in [feasibility-tests/monaco](feasibility-tests/monaco/).

| Question | Result |
|---|---|
| Correct suggestions | 140 of 140 positions on Java 21, and 100 of 100 on Java 17 and 25 |
| Expected names among the first 8, after 2 letters | 106 of 107 on Java 21 |
| From the key press to the visible list | Median 138 ms, 95% within 151 ms on Java 21. About 170 to 180 ms in a file of 967 lines |
| Fast typing | No letter lost at 15, 60 and 120 ms between keys. The editor handled each key in at most 4 ms |
| Accepting a suggestion | Inserts brackets, places the cursor and adds a missing `import`. One undo removes the insertion and the `import` |
| Service frozen | Stopped after 1 s and restarted. Suggestions returned by themselves. Typing was not affected |
| Service crashed | Next suggestions after 0.34 s |
| Contact with other servers | None. The page's security policy allows only this computer, and nothing was blocked |

Of the 150 ms, about 100 ms is a fixed delay before Monaco shows its list. The service itself needs 20 to 30 ms.

### Settings that PrepDesk needs

1. **Turn off inline suggestions.** Otherwise Monaco waits about 70 ms more for each letter, and 95% took 220 ms, over the target.
2. **Find the typed word without Monaco's help.** For Java, Monaco counts `@` as part of the word, so `@Over` showed nothing.
3. **Show one row for each method name.** Otherwise 13 versions of `append` hide what follows.
4. The security policy must allow inline styles, but not inline scripts.

### Still open

- Only a Chromium browser was tested, not Safari or Firefox.
- The test used Monaco's ready-made files. Building it into Angular was not tested.
- The JDK does not provide parameter names, so the list says `arg0`. PrepDesk should show only the types.
- The ready-made editor loads about 1.2 MB compressed. It is loaded only on the coding page. Leaving out unused languages should make it smaller.
- Phones use another editor (CodeMirror), which was not tested.

### Repeat this test

Unpack `monaco-editor` 0.58.0, compile the classes as `run.sh` does, add `monaco/MonacoBridge.java`, and start `MonacoBridge` with four values: the folder of the compiled completer, Monaco's `min/vs` folder, the `monaco` test folder and a free port. Click into the editor, then run `await runAll(0, 140)` in the browser console.
