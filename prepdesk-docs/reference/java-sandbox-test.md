# Java sandbox test without Docker

**Result: good enough for code you write yourself, on your own Mac.** It is not good enough for code from other people. Tested on 31 December 2026 on an Apple M5 with 24 GB, macOS 26.4.1 and Oracle JDK 25.0.3. Nothing was installed.

## Method

Each program was compiled, then run as a separate Java process with 128 MB of heap, an almost empty environment and its own folder. macOS `sandbox-exec` blocked everything not explicitly allowed. A small Python script stood in for the runner: it stopped a process after 4 seconds, 400 MB of memory or 64 KB of output. The script was a throwaway and is not part of PrepDesk.

## Results against the 16 checks

| # | Check | Result | Observed |
|---|---|---|---|
| 1 | Endless loop | Pass | Stopped at 4.1 s |
| 2 | Memory: heap, direct buffers, native | Pass, with a watchdog | Java stops the first two. Native memory ignores Java's limits, so the watchdog stopped it at 446 MB, above the 400 MB limit |
| 3 | Thread and process bomb | **Partial** | Starting programs is blocked. 1,500 threads were allowed, because macOS has no simple limit for one process |
| 4 | Large output | Pass | Stopped just after 64 KB |
| 5 | Network | Pass | Local and internet connections, name lookup and listening all blocked |
| 6 | Private files and environment | Pass | Home folder and a secret file blocked. `/etc/passwd` can be read. On macOS it lists system accounts, not passwords |
| 7 | Writing files | Pass | Blocked everywhere, including its own folder |
| 8 | Reading test data in memory | Not tested | Needs the real judge |
| 9 | Printing hidden input | Not tested | Needs the real judge |
| 10 | Process that stays alive | Pass | Stopped by the time limit |
| 11 | Hostile source | **Partial** | Compiler also works inside the sandbox. Compiler stress not tested |
| 12 | SQL checks | Not tested | SQL sandbox moved to Release 2 |
| 13 | Runner stops during a run | **Gap found** | The program keeps running. Finding it by its folder and stopping it worked |
| 14 | Same submission 100 times | Not tested | Needs the application |
| 15 | Known escape checks | Not tested | Needed before other people's code is allowed |
| 16 | Many runs in a row | Pass, 200 instead of 500 | 200 of 200 correct results, no leftovers |

As a control, the same program without the sandbox could read the secret file, list the home folder, connect locally and start a program. The sandbox is what blocks these.

## Speed

| Measurement | Result |
|---|---|
| Compile and run a small solution, 200 times, 4 at once | Median 0.40 s, 95% within 0.45 s |
| 30 tests of 100,000 numbers in one process | 0.70 s, plus 0.21 s to compile |

Both are well inside the 4 and 8 second targets of NFR-03. The real runner will add some time for the queue and saving.

## Java versions

One JDK 25 can compile for Java 17, 21 and 25 with `--release`. Pattern matching in `switch` was refused for 17 and accepted for 21, as expected. Programs still **run** on the Java 25 virtual machine, so differences in runtime behavior between versions are not reproduced.

## What the runner must do

1. Compile and run inside the sandbox, with no file writing during the run.
2. Watch real memory from outside, not only the Java heap. Check at least every 50 ms.
3. Watch the number of threads and stop above 256.
4. On every start, stop leftover programs before taking new work.
5. Keep hidden answers in the runner.

## Limits of this approach

- Apple marks `sandbox-exec` as **deprecated**. It works on this version, but a future macOS could remove it. The runner checks at startup that a forbidden read really fails, and refuses to run code if it does not.
- It works only on macOS. Linux needs containers or another method.
- All programs share the macOS system core with your files. That is why it is limited to your own code.

## Follow-up: the real runner

The Java runner was built on the same day in `prepdesk/backend/runner`. Its 29 automated tests pass and close these points:

| Check | Now |
|---|---|
| 2 Memory | Heap and native memory both stopped and reported as a memory limit |
| 3 Threads | Stopped above 256, checked every 50 ms. A very short burst can pass before the check |
| 8 and 9 Hidden data | Expected answers never enter the program. Hidden inputs, outputs and messages are not in the result |
| 13 Runner stops | Leftover programs are stopped at the next start |
| 14 Same submission 100 times | 100 of 100 correct verdicts, at the runner only |

Still open: compiler stress (11), 500 runs in a row (16), and known escape checks (15), which are required before other people's code is allowed.
