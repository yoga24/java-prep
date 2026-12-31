# 06 User journeys

## Release 1: from a concept to interview readiness

```mermaid
flowchart LR
  A[Java topic] --> B[Self-assessment]
  B --> C[Coding problem]
  C --> D{Accepted?}
  D -->|No| E[Failing test, hint or dry run]
  E --> C
  D -->|Yes| F[Estimate complexity, compare approaches]
  F --> G[Weak points join revision]
  B -->|Missed| G
  G --> H[Timed coding or mock]
  H --> I[Report]
  I --> G
  I --> J[Java readiness: score, checks, next step]
  J --> A
```

**Success:** every step leaves evidence that changes the next suggestion. **Risk:** too many choices after a solve. The page offers one main action, the next activity of the day.

The journeys below describe the complete product. In Release 1 the plan is 42 days, and journeys 4 and 6 are not available.

## 1. First day

```mermaid
flowchart TD
  A[Open PrepDesk for the first time] --> B[Create administrator account]
  B --> C[Onboarding: experience, role, date, daily time]
  C --> D{Time available?}
  D -->|42 days or more| E[42-day Java plan suggested]
  D -->|3 to 41 days| F[21-day plan with daily load shown]
  D -->|Under 3 days| G[Last-minute revision]
  E --> H[Preview week 1 and accept]
  F --> H
  H --> I[Dashboard: Day 1, OOP principles]
  I --> J[First topic opened]
```

**Success:** the first activity starts within 5 minutes of creating the account. **Risk:** too many questions. Every step can be skipped.

## 2. A weekday evening

```mermaid
flowchart LR
  A[Dashboard] --> B[Review 12 due cards]
  B --> C[Topic: HashMap internals]
  C --> D[Self-assessment]
  D -->|Passed| E[Topic practiced]
  D -->|Missed| F[Missed questions join revision]
  E --> G[Coding: HashMap]
  F --> G
  G --> H{Accepted?}
  H -->|Yes| I[Day 3 complete]
  H -->|Not yet| J[Hint, retry or mark for revision]
  J --> G
```

**Success:** no planning is needed. **Risk:** getting stuck on one problem. After 45 minutes the page suggests a hint or saving it for later.

## 3. Coming back after missed days

```mermaid
flowchart TD
  A[Return after 4 days] --> B[Dashboard shows 17 unfinished activities]
  B --> C[Preview new schedule]
  C --> D{Fits before the interview?}
  D -->|Yes| E[Accept, undo for 24 hours]
  D -->|No| F[Choose what to defer]
  F --> E
  E --> G[Overdue cards spread over 4 days]
```

**Success:** the plan is realistic within a minute. No message blames the learner.

## 4. Production scenario

```mermaid
flowchart LR
  A[Incident brief] --> B[Choose evidence: logs, metrics, config]
  B --> C[State a diagnosis]
  C --> D[Choose mitigation]
  D --> E[Root cause revealed]
  E --> F[Rubric score]
  F --> G[Rehearse the explanation]
  G --> H[Save as a simulated story]
```

**Success:** the learner reasons before seeing the answer.

## 5. Mock interview with a friend, offline

```mermaid
sequenceDiagram
  actor L as Learner
  participant P as PrepDesk
  actor F as Friend
  L->>P: Create a 45-minute Spring interview
  P-->>L: Question paper and interviewer sheet
  L->>F: Give the interviewer sheet
  F->>L: Asks questions and marks the rubric
  L->>P: Enter the ratings
  P-->>L: Report and revision items
```

**Success:** the friend needs no account and the learner never sees the answers first.

## 6. Interview scheduled (Release 4)

```mermaid
flowchart LR
  A[Add application] --> B[Paste job description]
  B --> C[Matched topics to confirm]
  C --> D[Plan fitted to the date]
  D --> E[Prepare]
  E --> F[Last-minute sheet]
  F --> G[Interview]
  G --> H[Record questions asked]
  H --> I[New practice items]
```

## 7. Publishing content (Release 2)

```mermaid
stateDiagram-v2
  [*] --> Draft
  Draft --> InReview: Submit
  InReview --> Draft: Changes requested
  InReview --> Approved: Approve
  Approved --> Published: Publish
  Published --> Draft: New version
  Published --> Retired: Retire
  Retired --> [*]
```
