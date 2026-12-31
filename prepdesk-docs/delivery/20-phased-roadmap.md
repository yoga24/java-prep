# 20 Phased development roadmap

> **Order replaced** on 31 December 2026 by the [milestones](27-milestones.md). This page stays as the design for later milestones.

## Basis of the estimates

- One experienced Java and Angular developer, 15 hours a week. Hours include tests and fixes, but **not content writing**.
- Ranges are estimates by judgment, not measurements. Review them after the first slice, when the real speed is known.

| Release | Features | Hours | Weeks at 15 hours | Complexity |
|---|---|---|---|---|
| **1 Java** | 76 | 635 to 955 | 42 to 64 | High |
| *of which first usable version* | *41* | *213 to 308* | *14 to 21* | *High* |
| 2 Spring Boot and SQL | 26 | 218 to 317 | 15 to 21 | High |
| 3 Microservices, DevOps, design, front end, AI coach | 16 | 275 to 425 | 18 to 28 | High |
| 4 Several users | 9 | 240 to 390 | 16 to 26 | Medium to high |
| **Total** | **127** | **1,368 to 2,087** | **91 to 139** | |

The total grew by 168 to 257 hours. Nine features are new: the Java plan, dry runs, visualization, autocomplete, complexity practice, practical problem types, validation, runtime adapters and recording. The rest moved between releases.

**Content for Release 1 is extra:** about 415 to 740 hours for 56 topics, 120 problems and 400 questions. See [26 Java roadmap](../product/26-java-roadmap.md).

```mermaid
flowchart LR
  T[Tests of recording and autocomplete: passed] --> A[Implementation approval]
  A --> F[First slice]
  F --> U[First usable version]
  U --> R1[Release 1: Java]
  R1 --> R2[Release 2: Spring Boot and SQL]
  R2 --> R3[Release 3: wider stack]
  R1 --> R4[Release 4: several users]
```

## What moved

| Change | Reason |
|---|---|
| Flashcards, adaptive intervals, weak topics, analytics and readiness move to Release 1 | A complete Java journey ends with revision and readiness |
| Timed coding interviews move to Release 1 | Your request |
| AI code review with consent and cost control moves to Release 1 | Your request. The other AI features stay in Release 3 |
| SQL and Spring labs form Release 2 | They continue the checklist from Day 12 |
| System design and production scenarios move to Release 3 | They belong with microservices and DevOps |
| Story library moves to Release 2 | It is not about Java |

## Release 1: Java

**State today:** a Java runner with 29 passing tests, one validated problem and the 56-day source plan exist. **Work is paused** until you authorize implementation.

| # | Milestone | Hours | Result |
|---|---|---|---|
| 1.1 | First slice | 50 to 70 | Sign in, one topic, one problem, accepted and saved. Runner behind the adapter contract |
| 1.2 | Plan and content | 60 to 85 | Java plan, packs with validation, search, dashboard, module registry |
| 1.3 | Coding workspace | 55 to 80 | Editor, tests, console, drafts, hints, results |
| 1.4 | Recall | 48 to 73 | Questions, revision, notes, self-rated mock. **First usable version** |
| 1.5 | See the code run | 108 to 167 | Dry runs, visualization, complexity, autocomplete |
| 1.6 | Interview practice | 66 to 100 | Practical problem types, timed coding, flashcards |
| 1.7 | Measure | 39 to 65 | Analytics, weak topics, Java readiness |
| 1.8 | Complete and polish | 174 to 260 | History, custom tests, approaches, annotations, reminders, export, accessibility |
| 1.9 | Optional AI review | 35 to 55 | Consent, review, cost limit |

**Depends on:** your authorization, content for weeks 1 and 2. Recording and autocomplete [passed their tests](../reference/recording-autocomplete-test.md).

**Risks:** content falls behind, scope is large for one person.

**Acceptance:** the 10 points in [25 Release 1 scope](../product/25-mvp-scope.md).

**Testing:** unit and module tests, integration tests with a real H2 database, sandbox tests, 12 browser journeys, every visible control, validation of all content, accessibility on 27 screens.

## Release 2: Spring Boot and SQL

**First step:** test gVisor and SQL containers, 10 to 15 hours, included in the estimate.

**Features:** SQL playground with plan, index and deadlock labs, Spring Boot labs, full mocks and partner papers, story library, authoring screens, custom roadmaps, offline reading.

**Depends on:** Release 1 engine contract, Docker or a separate runner machine, a move to PostgreSQL if you want it.

**Risks:** containers on a Mac, heavy Spring images, the adapter contract needs changes.

**Acceptance**

1. Checklist Days 12 to 21 and 29 to 35 appear in their original place, and finished Java days still count.
2. Each SQL and Spring exercise can be solved and reset without internet access.
3. All Release 1 tests still pass, with the new modules on and off.
4. A friend can hold an interview from the printed papers.

**Testing:** SQL sandbox checks, lab images against reference solutions, module tests in both states, printing.

## Release 3: Wider stack

**Features:** microservices, Redis, messaging, DevOps, Angular and Python content, 12 checklist scenarios and 9 more, system design workspace, DevOps and Angular labs, further languages, the rest of the AI features. The full 8-week checklist with all 29 readiness checks is available from here.

**Depends on:** rubrics and scenarios, a second adapter that has proven the contract.

**Risks:** scenario writing is slow, the canvas is hard to embed, AI cost and quality.

**Acceptance**

1. All 56 checklist days can be followed.
2. All 12 checklist scenarios can be completed and scored.
3. A design can be finished in 45 minutes and exported.
4. The full readiness total can be recalculated by hand from the screen.
5. With AI off, every other feature passes its tests, and no request is sent without consent.

**Testing:** scoring rules with fixed examples, canvas save and restore, provider stand-ins, hostile text in notes.

## Release 4: Professional platform

**Features:** shared interviews, mentors, external sign-in, user management, job tracker, plans from a job description, reporting, growth stages.

**Depends on:** hosting decision, outside security review, privacy advice before other people use it.

**Risks:** operating effort, legal duties, little demand.

**Acceptance**

1. A learner cannot read another learner's data in any endpoint test.
2. Two people complete a shared interview with one reconnect.
3. A job description produces a plan that ends before the interview.
4. The load test meets the targets for the chosen size.

**Testing:** permission tests for each role, two-browser sessions, load, recovery.

## Definition of done, for every feature

- Acceptance criteria and failure scenarios are tested.
- Permission and owner checks are tested.
- Empty, loading and error states match the specification.
- Works with the keyboard, in both themes and at 360 px.
- Every visible control does something real. No placeholder is shown.
- Works with its module on, and is absent with it off.
- Migration works with the previous version.
- Errors are logged without private data.
- User-facing text and documentation are up to date.

## Decision points

| After | Ask |
|---|---|
| First slice | Is the real speed near the estimate? If not, reduce scope |
| First usable version | Do you use it every day? If not, find out why before adding features |
| Release 1 | Release 2 for Spring and SQL, or several users first? |
