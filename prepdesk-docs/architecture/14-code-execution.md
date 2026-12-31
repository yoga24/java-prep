# 14 Code execution architecture

## Principle

Everything a learner submits is hostile until its container is gone. Nothing in the sandbox is worth stealing: no credentials, no network, no other user's data and no expected answers.

## First release: Java without Docker

By your decision, the first release runs **only Java, without Docker**. A test on your Mac showed that this works for your own code: see [Java sandbox test](../reference/java-sandbox-test.md).

| Point | First release | Later |
|---|---|---|
| Isolation | Separate process inside macOS `sandbox-exec` | Containers with gVisor |
| Code from | You only. Sign-up stays closed | Anyone, in mode B or C |
| Java | JDK 25 with `--release` 17, 21 or 25 | Separate image for each version |
| SQL, Spring labs, Python | Not available | Release 2 and 3 |
| Memory limit | Java heap plus an outside watchdog | Container limit |
| Leftovers | Stopped when the runner starts | Containers removed |

The queue, the judge, the limits and the rule that hidden answers stay outside the sandbox are the same in both. Only the "Sandbox manager" part is replaced later. **The rest of this document describes the later, container-based design.**

### Runtime adapters

Every technology uses one contract (EXEC-07). The queue, limits, verdicts and history do not know which language runs.

| Operation | Java in Release 1 | Later example |
|---|---|---|
| `capabilities` | run, judge, record, format, complete | SQL: run, judge, plan |
| `prepare` | Write sources and harness | Copy a Spring project |
| `compile` | `javac --release` in the sandbox | Maven offline |
| `run` | One process with inputs on stdin | Container |
| `judge` | Compare answers in the runner | Compare rows, or read a test report |
| `trace` | Add recording to class files | Not offered |

The interface shows only what an adapter supports, so an unsupported button is absent, not disabled. The runner already built covers prepare, compile, run and judge for Java. It has to be placed behind this contract.

### Problem types (CODE-19)

| Type | How it is judged |
|---|---|
| Method | Answers compared with hidden expected values |
| Class design | A sequence of calls and expected answers, plus stated design rules |
| Fix a bug | A failing test becomes green and the others stay green |
| Refactor | Behavior tests stay green. Rules such as "no `instanceof` chain" are checked in the syntax tree |
| Write tests | The learner's tests must pass on the correct class and fail on classes with planted faults |
| Optimize | Correct, and finishes a large input inside a limit that the slow version misses clearly |
| Concurrent | Many runs with varied timing. The page says that passing is strong evidence, not proof |

Hidden tests of these types run as code beside the learner's code, so a determined person could read them. That is acceptable while only you use it, and must be reviewed before other people do.

### Dry run and visualization (EXEC-08, CODE-15, CODE-16)

The class files are changed after compiling: at each line, the program writes the line number and visible variables to its output pipe. The Class-File API in the JDK can do this without another library. The drawing uses the same steps, so nothing is invented.

- 2,000 steps, 50 elements for each collection, and a small input.
- Used only for a dry run. A submission always runs unchanged class files.
- [Tested](../reference/recording-autocomplete-test.md): 558 steps equal to the JDK's debugger, 0.35 s for 95% of runs including compiling.
- With threads, recording changes the timing. The page says so. A method that becomes too long runs unrecorded, with a notice.

### Autocomplete (CODE-18)

Monaco has no Java knowledge of its own. A small service on this computer compiles the editor text without running it and suggests members of the type before the cursor, JDK classes and local names. Target: under 200 ms for 95% of requests. [Tested](../reference/recording-autocomplete-test.md): 95% within 15 ms, and 151 ms until Monaco shows the list. It needs about 350 MB of memory. A request over 1 s restarts the service. The report lists the Monaco settings that this needs. The alternative was Eclipse JDT Language Server, which knows more but is an extra program with its own memory use.

### Java versions

Release 1 looks for installed JDKs at startup. With only JDK 25, versions 17 and 21 check the language and library rules, but run on Java 25. The editor then shows "Java 21, on the Java 25 runtime". Installing the other JDKs later turns them into full runtimes without a change in PrepDesk.

## Options compared

| | Judge0 | Piston | Own runner (chosen) |
|---|---|---|---|
| Licence | GPL-3.0 | MIT | Ours |
| Latest release | 1.13.1, April 2024 | Not confirmed | – |
| Isolation | `isolate`. Its Compose file runs privileged, and the project recommends a cgroup v1 host | `isolate`. Documented install uses `--privileged` | Containers with gVisor, not privileged |
| Java 17, 21, 25 | Not confirmed. Listed versions are older | 15.0.2 found, newer not confirmed | Official Temurin images |
| SQL sandboxes | Not suited to seeded, resettable databases | Same | Designed for it |
| Spring labs | No | No | Same mechanism, another image |
| Work needed | Low | Low | About 4 to 6 weeks |

**Why build it:** both alternatives need a privileged container, which weakens the main protection, and neither covers three of the four needs. The runner stays small because Docker does the isolation.

**When to reconsider:** if ten or more languages are needed, Piston behind the same adapter is the first candidate.

## Architecture

```mermaid
flowchart TB
  subgraph App[Application zone]
    Q[(execution_jobs)] --- API[Internal runner API]
  end
  subgraph Run[Runner zone]
    L[Lease loop] --> M[Sandbox manager]
    M --> J[Judge: compares output]
    M --> W[Cleaner: removes leftovers]
  end
  subgraph Box[Sandbox zone]
    C1[Compile container]
    C2[Run container]
    C3[SQL container]
  end
  API <-->|Token, internal network| L
  M --> C1
  M --> C2
  M --> C3
  J <-->|stdin and stdout only| C2
```

## Java run, step by step

1. The runner leases a job with code, inputs, expected output and limits.
2. **Compile container:** writes sources to memory-backed storage, runs `javac`, returns class files. Annotation processing is off.
3. **Run container:** a new container with the class files read only and a small harness as the main program.
4. The judge sends one input at a time and reads one answer at a time, with the time measured outside.
5. The judge compares the answers **in the runner**. Expected output never enters the container.
6. On a time limit the container is killed, and remaining tests are marked not run.
7. The container is removed. A cleaner deletes any older than 2 minutes, and all of them at startup.

**One process for all tests:** this avoids paying Java startup for every test. A solution could keep static state between tests, so submissions that pass are confirmed by running two random tests in a fresh process.

**The harness is not trusted.** User code shares its process and can read or change it. A forged answer still has to be correct, because the judge holds the expected values.

## Limits

| Limit | Java run | Compile | SQL | Lab |
|---|---|---|---|---|
| Processor | 1 | 1 | 1 | 2 |
| Memory | 256 MB, heap 128 MB | 512 MB | 512 MB | 1.5 GB |
| Time | 2 s a test, 15 s in total | 10 s | 5 s a statement, 15 min idle | 120 s |
| Processes and threads | 128 | 128 | 100 | 256 |
| Output | 64 KB a test, 1 MB in total | 64 KB | 500 rows | 2 MB |
| Disk | 16 MB in memory | 64 MB in memory | 256 MB | 512 MB |
| Network | None | None | Runner only | None |

These are starting values, to be tuned with real problems. Concurrency problems need the thread allowance.

## Container settings

| Setting | Value |
|---|---|
| Runtime | `runsc` (gVisor). Plain `runc` only in single-user mode, see below |
| User | Numeric, not root, no new privileges |
| Capabilities | All dropped |
| File system | Read only, small memory-backed `/work` |
| Network | `none` |
| Mounts | None from the host. Files are copied in |
| Images | Pinned by digest, built by us, without shell tools where possible |
| System calls | Default seccomp profile or stricter |

The Java Security Manager is not a layer here. It is permanently disabled in current Java releases.

## SQL sandboxes

- One container for each user session, PostgreSQL 18 or MySQL 8.4, on a network that contains only the runner.
- Prebuilt images hold the seeded dataset, so a reset replaces the container.
- The learner's role is not a superuser, so file access and program execution are unavailable.
- The deadlock lab uses two connections to the same container.
- One session per user, removed after 15 idle minutes.
- gVisor's documentation names Java among its tested runtimes, but says nothing about PostgreSQL or MySQL. **This must be tested early.** If it fails, SQL containers use `runc` inside the separate virtual machine.

## Running on your Mac

macOS runs all containers inside a Linux virtual machine, so an escape lands there, not in macOS. PrepDesk's own database would be in the same machine, however.

| Mode | Isolation | Allowed use |
|---|---|---|
| A. Single user | Docker Desktop, hardened `runc` | Only code you wrote or trust |
| B. Recommended | Separate Linux virtual machine with its own Docker and gVisor for the runner | Code from anyone |
| C. Hosted | Dedicated runner server, no other workload | Several users |

gVisor supports ARM64 on Linux 5.9 or later. Its documentation makes no statement about macOS, so mode B is unconfirmed until tested. The administration page shows the active mode, and sign-up cannot be opened in mode A.

**Access to Docker is equal to administrator access.** Only the runner has it. The runner accepts no incoming connections, and validates every job against fixed templates.

## Duplicate, lost and failed work

| Situation | Handling |
|---|---|
| Submit pressed twice | Unique `user_id` and `client_key`. The second call returns the first submission |
| Runner dies | Lease expires after 30 seconds. A new attempt is queued once |
| Late result from the old runner | Refused, because the lease identifier no longer matches |
| Container engine fails | Infrastructure error. Never shown as a wrong answer |
| Flood of runs | 10 a minute, 2 at once. Then a clear waiting time |

## Validation before use

The sandbox may be used only when all of these pass on the actual machine. They are repeated for every image or runtime change.

| # | Test | Expected |
|---|---|---|
| 1 | Endless loop | Time limit, container gone |
| 2 | Memory growth on heap and off heap | Memory limit, runner healthy |
| 3 | Thread and process bomb | Runtime error, host responsive |
| 4 | 1 GB of output | Cut at the limit |
| 5 | Open connections to the internet, runner, database and cloud metadata address | All fail |
| 6 | Read `/proc`, `/sys`, environment and mounted files | Nothing sensitive |
| 7 | Write outside `/work`, fill `/work` | Refused or limited |
| 8 | Read test data through reflection or memory | Only the current input |
| 9 | Print hidden input | Not displayed or logged |
| 10 | Keep a process alive after the main program ends | Gone with the container |
| 11 | Very large source, hostile file names, compiler stress | Rejected or limited |
| 12 | SQL: read server files, run programs, create roles, sleep | Refused or limited |
| 13 | Kill the runner during a run | Retried once, no leftovers |
| 14 | 100 submissions with the same key | One submission |
| 15 | Known container escape checks | No success. An outside review is needed before public use |
| 16 | 500 mixed runs in a row | No leftover containers, stable memory |

## Other languages

An adapter is a row in `language_runtimes` plus an image: compile command, run command, harness, file layout and default limits. Python comes first in Release 3, then TypeScript and JavaScript.
