# 11 Low-level architecture

## Module structure

```text
com.prepdesk.<module>
├── api          public interfaces, commands, events, views
├── web          controllers and request models
├── application  use cases and transactions
├── domain       entities and rules, no framework types where practical
└── persistence  repositories and queries
```

Only `api` may be used by other modules. A Spring Modulith test fails the build on a violation or a cycle.

## Module contracts

| Module | Public operations | Publishes | Listens to |
|---|---|---|---|
| IAM | currentUser, requirePermission | UserDeleted, RoleChanged | – |
| PROF | profile, preferences | ProfileChanged | UserDeleted |
| CONT | topic, publishedVersion, search | ContentPublished | – |
| ROAD | plan, today, reschedule | ActivityStatusChanged | EvidenceRecorded |
| QBNK | selectQuestions, question, recordAnswer | QuestionAnswered | – |
| CODE | problem, draft, submit | SubmissionJudged | ExecutionFinished |
| EXEC | enqueue, lease, complete, cancel, capabilities, trace | ExecutionFinished, TraceRecorded | – |
| LABS | session, scenario | LabCompleted, ScenarioEvaluated | ExecutionFinished |
| ASMT | start, answer, finish | AssessmentFinished | – |
| MOCK | create, respond, evaluate | InterviewEvaluated | – |
| SDSN | project, saveScene | DesignEvaluated | – |
| REVN | due, review, schedule | ReviewCompleted, ReviewsDue | MasteryChanged, QuestionAnswered |
| NOTE | notes, stories, bookmarks | StoryCompleted | ContentPublished |
| PROG | record, mastery | EvidenceRecorded, MasteryChanged | all outcome events |
| ANLY | statistics, readiness | ReadinessCalculated | EvidenceRecorded, StoryCompleted |
| AI | ask, review, generate | AiRequestFinished | – |
| NOTF | notify | – | ReviewsDue, ExecutionFinished |
| JOBS | application, round | InterviewScheduled | – |
| ADMN | flag, module, health | FlagChanged, ModuleReleased | – |
| AUDT | record | – | security and publishing events |

Events are stored with the transaction that caused them, using the Spring Modulith event registry, and delivered at least once. Every listener ignores repeats by event identifier.

## Module availability

| Step | Rule |
|---|---|
| Registry | Each module declares its code, release, dependencies and routes |
| Switch | On only if its release is installed and every module it needs is on |
| Server | A filter returns 404 for a module that is off. This is the real protection |
| Browser | Navigation, search and routes come from `GET /modules`, so nothing is listed and then refused |
| Plan | Activities of a module that is off stay stored and hidden. `ModuleReleased` makes them appear in place |

## Publishing checks

CONT owns publishing and offers a `PublishCheck` interface. CODE and QBNK implement it to run solutions and samples. CONT therefore never calls CODE or EXEC, and no cycle appears.

## Dry run sequence

```mermaid
sequenceDiagram
  actor L as Learner
  participant C as CODE
  participant E as EXEC
  participant S as Sandbox
  L->>C: Dry run with a small input
  C->>E: Trace job, never a submission
  E->>E: Compile, then add recording to the class files
  E->>S: Run under normal limits
  S-->>E: Steps: line, variables, collections
  E-->>C: TraceRecorded, at most 2,000 steps
  C-->>L: Code, values and drawing from the same steps
```

## Mastery state

```mermaid
stateDiagram-v2
  [*] --> NotStarted
  NotStarted --> Learning: Topic opened
  Learning --> Practiced: Answer or solve recorded
  Practiced --> Understood: Assessment passed or two recalls on different days
  Understood --> NeedsRevision: Two misses or lapsed 14 days
  NeedsRevision --> Understood: One correct recall
```

## Execution state

```mermaid
stateDiagram-v2
  [*] --> Queued
  Queued --> Compiling: Leased by a runner
  Compiling --> Running
  Compiling --> CompilationError
  Running --> Accepted
  Running --> WrongAnswer
  Running --> RuntimeError
  Running --> TimeLimitExceeded
  Running --> MemoryLimitExceeded
  Compiling --> Queued: Lease expired, first time
  Running --> Queued: Lease expired, first time
  Running --> InfrastructureError: Lease expired twice
  Queued --> InfrastructureError: Waited 10 minutes
  Queued --> Cancelled
  Compiling --> Cancelled
  Running --> Cancelled
```

Changes are made with a conditional update on the current state, so a late result cannot replace a final one.

## Coding submission sequence

```mermaid
sequenceDiagram
  actor U as Learner
  participant W as Browser
  participant A as Application
  participant D as PostgreSQL
  participant R as Runner
  participant S as Sandbox
  U->>W: Submit
  W->>A: POST submission with client key
  A->>D: Save submission and job together
  A-->>W: 202 Queued
  W->>A: Open status stream
  R->>A: Lease next job
  A->>D: Select one row, skip locked
  A-->>R: Code, inputs, expected output, limits
  R->>S: Compile without network
  loop Each test
    R->>S: Send input
    S-->>R: Output, time, memory
    R->>R: Compare outside the sandbox
  end
  R->>S: Destroy
  R->>A: Result with lease identifier
  A->>D: Save result and event
  A-->>W: Accepted, 30 of 30
```

If the stream drops, the browser asks for the status every 2 seconds.

## Mock interview sequence

```mermaid
sequenceDiagram
  actor C as Candidate
  participant A as Application
  participant Q as Question Bank
  actor I as Interviewer
  C->>A: Create interview
  A->>Q: Select by topic, level and recent use
  Q-->>A: Question versions
  C->>A: Start
  loop Each question
    A-->>C: Prompt only
    A-->>I: Prompt, expected points, follow-ups
    C->>A: Answer, saved every 5 seconds
    I->>A: Rating and private note
  end
  C->>A: Finish
  A->>A: Build report from the ratings
  A-->>C: Report without private notes
  A->>A: Send weak answers to revision
```

In self mode there is no interviewer. The candidate rates each answer after finishing.

## Revision scheduling sequence

```mermaid
sequenceDiagram
  participant P as Progress
  participant R as Revision
  actor U as Learner
  participant N as Notifications
  P->>R: Mastery changed or question missed
  R->>R: Create or update schedule, due in 1 day
  R->>N: Daily summary at the chosen time
  U->>R: Open due items
  R-->>U: Items by priority, limited by daily time
  U->>R: Rating with client key
  R->>R: Calculate next date
  R->>P: Record review evidence
```

**Release 1 intervals:** 1, 3, 7, 14, 30 days. A miss returns to 1. After 30, the item repeats every 30 days until the interview.

**Release 2 rules:** Again: 1 day, ease minus 0.20. Hard: interval × 1.2, ease minus 0.15. Good: next default step, then interval × ease. Easy: interval × ease × 1.3, ease plus 0.15. Ease starts at 2.3 and stays between 1.3 and 3.0. No interval passes the interview date. FSRS is a possible replacement, since each review is stored in full.

## Rescheduling

1. Collect unfinished activities before today, in plan order.
2. Place each on the next day with room, keeping prerequisites first.
3. Move later activities when a day overflows, keeping weekly reviews at the end of their week.
4. If the end passes the interview date, return what does not fit instead of dropping it.
5. Return a preview. Apply it only if the plan's `row_version` is unchanged.

Cost is linear in the number of activities, at most a few hundred.

## Job queue

- `execution_jobs` is read with `FOR UPDATE SKIP LOCKED`, ordered by priority and age.
- Lease: 30 seconds, renewed every 10. Runs come before submissions.
- An execution attempt creates a new job row, so the record of a failed attempt stays.

## Errors

API errors use the standard problem format (RFC 9457) with `type`, `title`, `status`, `detail`, `traceId` and, for validation, a list of fields.

| Failure | Behavior |
|---|---|
| Database unavailable | 503 with retry time. Browser keeps drafts and answers |
| Runner unavailable | Coding pages stay readable. Banner and queue timeout |
| AI provider slow or down | 30-second limit, one retry, circuit opens after 5 failures |
| Disk full | Uploads refused, warning at 85% |
| Version conflict | 409 with the current version, browser shows both |
| Event listener fails | Retried 5 times, then listed on the health page |

## Offline behavior

Answers, card reviews and activity status are queued in IndexedDB with a client key and sent in order when online. The unique constraint on that key makes repeats harmless. Coding execution is never offered offline.
