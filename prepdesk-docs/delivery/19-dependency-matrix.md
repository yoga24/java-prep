# 19 Feature dependency matrix

Generated from the "Depends on" column of [02 Feature inventory](../product/02-feature-inventory.md). There are no cycles, and no feature depends on a later release.

## Critical path of Release 1

```mermaid
flowchart LR
  I4[IAM-04 Access] --> C1[CONT-01 Catalogue]
  I4 --> E1[EXEC-01 Queue]
  E1 --> E7[EXEC-07 Adapter contract]
  E7 --> E2[EXEC-02 Java sandbox]
  C1 --> C9[CONT-09 Packs]
  C9 --> C11[CONT-11 Validation]
  E2 --> C11
  C11 --> K1[CODE-01 Library]
  K1 --> K2[CODE-02 Workspace]
  K2 --> K5[CODE-05 Run and submit]
  E1 --> K5
  K5 --> K15[CODE-15 Dry run]
  E2 --> E8[EXEC-08 Recording]
  E8 --> K15
  K15 --> K16[CODE-16 Visualization]
  C1 --> R1[ROAD-01 Roadmap]
  R1 --> R11[ROAD-11 Java plan]
  C1 --> Q2[QBNK-02 Attempt]
  Q2 --> V1[REVN-01 Revision]
  Q2 --> M1[MOCK-01 Mock]
  M1 --> A2[ANLY-02 Java readiness]
  A1[ANLY-01 Analytics] --> A2
```

**Start first:** EXEC-07, so that the existing runner sits behind the contract, and CONT-11, because no problem can be published without it. EXEC-08 and CODE-18 have passed a first test.

## Module matrix

Rows need columns. Numbers count feature dependencies.

| Needs → | IAM | PROF | ROAD | CONT | QBNK | CODE | EXEC | LABS | ASMT | MOCK | SDSN | AI | REVN | NOTE | PROG | ANLY | NOTF | JOBS | ADMN | AUDT |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| **IAM** | – |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |
| **PROF** | 3 | – |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |
| **ROAD** |  | 1 | – | 1 |  |  |  |  | 1 |  |  |  |  |  |  |  |  |  |  |  |
| **CONT** | 2 |  |  | – |  |  | 1 |  |  |  |  |  | 1 |  |  |  |  |  |  |  |
| **QBNK** |  |  |  | 1 | – |  |  |  |  |  |  |  |  |  |  |  |  |  |  |  |
| **CODE** |  |  |  | 3 |  | – | 2 |  | 1 |  |  |  |  |  |  | 1 |  |  |  |  |
| **EXEC** | 1 |  |  |  |  |  | – |  |  |  |  |  |  |  |  |  |  |  |  |  |
| **LABS** |  |  |  | 1 |  |  | 3 | – |  |  |  |  |  | 1 |  |  |  |  |  |  |
| **ASMT** |  |  |  |  | 1 |  |  |  | – |  |  |  |  |  |  |  |  |  |  |  |
| **MOCK** | 1 |  |  |  | 1 | 1 |  |  |  | – |  |  |  |  |  |  |  |  |  |  |
| **SDSN** | 1 |  |  |  |  |  |  |  |  |  | – |  |  |  |  |  |  |  |  |  |
| **AI** | 1 |  |  | 1 | 1 | 1 |  |  |  | 1 |  | – | 1 |  |  |  |  |  |  |  |
| **REVN** |  |  |  |  | 1 |  |  |  |  |  |  |  | – | 1 |  |  |  |  |  |  |
| **NOTE** | 1 |  |  |  |  |  |  |  |  |  |  |  |  | – |  |  |  |  |  |  |
| **PROG** | 1 |  | 1 |  |  |  |  |  |  |  |  |  | 1 |  | – |  |  |  |  |  |
| **ANLY** |  |  |  |  |  |  |  |  |  | 1 |  |  |  |  | 5 | – |  |  |  |  |
| **NOTF** |  | 1 |  |  |  |  |  |  |  |  |  |  |  |  |  |  | – |  |  |  |
| **JOBS** | 1 |  | 1 |  |  |  |  |  |  |  |  |  |  |  |  |  | 1 | – |  |  |
| **ADMN** | 4 |  |  | 1 |  |  | 2 |  |  |  |  |  |  |  |  | 1 |  |  | – |  |
| **AUDT** | 1 |  |  | 1 |  |  |  |  |  |  |  |  |  |  |  | 1 |  |  |  | – |

## Feature matrix

| Feature | Release | Depends on | Needed by |
|---|---|---|---|
| IAM-01 Local account sign-in | 1 | None | IAM-02, IAM-03, IAM-04, IAM-05, IAM-06, PROF-02 |
| IAM-02 Registration and first administrator | 1 | IAM-01 | PROF-01 |
| IAM-03 Password reset | 1 | IAM-01 | None |
| IAM-04 Role-based access | 1 | IAM-01 | IAM-05, PROF-03, CONT-01, CONT-08, EXEC-01, SDSN-01, AI-01, NOTE-01, PROG-01, JOBS-01, ADMN-01, ADMN-03, ADMN-04, AUDT-01 |
| IAM-05 External identity provider | 4 | IAM-01, IAM-04 | MOCK-06, ADMN-06 |
| IAM-06 Session management | 1 | IAM-01 | None |
| PROF-01 Onboarding | 1 | IAM-02 | ROAD-01 |
| PROF-02 Profile and preferences | 1 | IAM-01 | NOTF-01 |
| PROF-03 Data export and deletion | 1 | IAM-04 | None |
| ROAD-01 Default 8-week roadmap | 1 | PROF-01, CONT-01 | ROAD-02, ROAD-03, ROAD-08, ROAD-11 |
| ROAD-02 Plan selection and variants | 1 | ROAD-01, ROAD-11 | ROAD-05 |
| ROAD-03 Daily checklist | 1 | ROAD-01 | ROAD-04, ROAD-06, ROAD-07, PROG-04 |
| ROAD-04 Rescheduling of missed activities | 1 | ROAD-03 | None |
| ROAD-05 Interview-date scheduling | 1 | ROAD-02 | JOBS-03 |
| ROAD-06 Skip and revisit | 1 | ROAD-03 | None |
| ROAD-07 Weekly review and assessment | 1 | ROAD-03, ASMT-01 | None |
| ROAD-08 Custom and technology roadmaps | 2 | ROAD-01 | ROAD-09, ROAD-10 |
| ROAD-09 Multiple active plans | 2 | ROAD-08 | None |
| ROAD-10 Plan import and export | 2 | ROAD-08 | None |
| ROAD-11 Java interview roadmap | 1 | ROAD-01 | ROAD-02 |
| CONT-01 Topic catalogue | 1 | IAM-04 | ROAD-01, CONT-02, CONT-06, CONT-08, CONT-09, QBNK-01, CODE-01, LABS-04 |
| CONT-02 Structured topic page | 1 | CONT-01 | CONT-03, CONT-04, CONT-05, CONT-07, CONT-10, AI-02, AUDT-02 |
| CONT-03 Learning modes | 1 | CONT-02 | None |
| CONT-04 Highlights and annotations | 1 | CONT-02 | None |
| CONT-05 Concept visualization | 1 | CONT-02 | None |
| CONT-06 Global search | 1 | CONT-01 | None |
| CONT-07 Bookmarks | 1 | CONT-02 | None |
| CONT-08 Authoring workflow | 2 | CONT-01, IAM-04 | ADMN-05 |
| CONT-09 Content packs | 1 | CONT-01 | CONT-11 |
| CONT-10 Offline reading | 2 | CONT-02, REVN-03 | None |
| CONT-11 Content validation | 1 | CONT-09, EXEC-02 | CODE-01, CODE-19 |
| QBNK-01 Question library | 1 | CONT-01 | QBNK-02, QBNK-03 |
| QBNK-02 Attempt before reveal | 1 | QBNK-01 | QBNK-04, QBNK-05, ASMT-01, MOCK-01, AI-03, REVN-01 |
| QBNK-03 Question formats | 1 | QBNK-01 | None |
| QBNK-04 Answer history | 1 | QBNK-02 | None |
| QBNK-05 Spoken answer practice | 2 | QBNK-02 | None |
| CODE-01 Problem library | 1 | CONT-01, CONT-11 | CODE-02 |
| CODE-02 Coding workspace | 1 | CODE-01 | CODE-03, CODE-04, CODE-05, CODE-07, CODE-11 |
| CODE-03 Editor features | 1 | CODE-02 | CODE-18 |
| CODE-04 Draft auto-save and recovery | 1 | CODE-02 | None |
| CODE-05 Run and submit | 1 | CODE-02, EXEC-01 | CODE-06, CODE-08, CODE-09, CODE-15, CODE-19, AI-04 |
| CODE-06 Result detail | 1 | CODE-05 | None |
| CODE-07 Hints and assisted solutions | 1 | CODE-02 | CODE-10 |
| CODE-08 Submission history and comparison | 1 | CODE-05 | CODE-12, CODE-14 |
| CODE-09 Custom test cases | 1 | CODE-05 | None |
| CODE-10 Multiple approaches | 1 | CODE-07 | CODE-17 |
| CODE-11 Timer and interview mode | 1 | CODE-02 | CODE-13, MOCK-03 |
| CODE-12 Daily challenge and recommendations | 2 | CODE-08, ANLY-01 | None |
| CODE-13 Timed coding interview | 1 | CODE-11, ASMT-01 | None |
| CODE-14 Reading and downloading solutions | 2 | CODE-08 | None |
| CODE-15 Interactive dry run | 1 | CODE-05, EXEC-08 | CODE-16 |
| CODE-16 Algorithm visualization | 1 | CODE-15 | None |
| CODE-17 Complexity analysis | 1 | CODE-10 | None |
| CODE-18 Java autocomplete | 1 | CODE-03 | None |
| CODE-19 Practical problem types | 1 | CODE-05, CONT-11 | None |
| EXEC-01 Execution orchestration | 1 | IAM-04 | CODE-05, EXEC-02, EXEC-03, EXEC-04, EXEC-07, ADMN-02 |
| EXEC-02 Java sandbox | 1 | EXEC-01, EXEC-07 | CONT-11, EXEC-05, EXEC-06, EXEC-08, LABS-06 |
| EXEC-03 SQL sandbox | 2 | EXEC-01 | LABS-01 |
| EXEC-04 Limits and quotas | 1 | EXEC-01 | None |
| EXEC-05 Hidden test protection | 1 | EXEC-02 | ADMN-05 |
| EXEC-06 Additional languages | 3 | EXEC-02 | LABS-07 |
| EXEC-07 Runtime adapters | 1 | EXEC-01 | EXEC-02 |
| EXEC-08 Execution recording | 1 | EXEC-02 | CODE-15 |
| LABS-01 SQL playground | 2 | EXEC-03 | LABS-02, LABS-03 |
| LABS-02 Query plan and index lab | 2 | LABS-01 | None |
| LABS-03 Transaction and deadlock lab | 2 | LABS-01 | None |
| LABS-04 Production scenario simulator | 3 | CONT-01 | LABS-05, LABS-08 |
| LABS-05 Incident explanation practice | 3 | LABS-04, NOTE-04 | None |
| LABS-06 Spring Boot labs | 2 | EXEC-02 | None |
| LABS-07 Angular labs | 3 | EXEC-06 | None |
| LABS-08 DevOps labs | 3 | LABS-04 | None |
| ASMT-01 Topic and weekly assessments | 1 | QBNK-02 | ROAD-07, CODE-13, ASMT-02 |
| ASMT-02 Assessment builder | 2 | ASMT-01 | None |
| MOCK-01 Basic self-interview | 1 | QBNK-02 | MOCK-02, ANLY-02 |
| MOCK-02 Configurable interviews | 2 | MOCK-01 | MOCK-03, MOCK-04, MOCK-05, MOCK-07, AI-05 |
| MOCK-03 Live coding round | 2 | MOCK-02, CODE-11 | MOCK-06 |
| MOCK-04 Evaluation report | 2 | MOCK-02 | MOCK-08 |
| MOCK-05 Partner packs | 2 | MOCK-02 | None |
| MOCK-06 Interviewer view and shared session | 4 | MOCK-03, IAM-05 | None |
| MOCK-07 Voice answers and transcription | 3 | MOCK-02 | None |
| MOCK-08 Repeat failed questions | 2 | MOCK-04 | None |
| SDSN-01 Diagram workspace | 3 | IAM-04 | SDSN-02, SDSN-05 |
| SDSN-02 Guided framework | 3 | SDSN-01 | SDSN-03 |
| SDSN-03 Design exercises | 3 | SDSN-02 | SDSN-04 |
| SDSN-04 Timed design assessment | 3 | SDSN-03 | None |
| SDSN-05 Versions and export | 3 | SDSN-01 | None |
| AI-01 Provider settings and consent | 1 | IAM-04 | AI-02, AI-03, AI-04, AI-05, AI-06, AI-07 |
| AI-02 Explain and ask | 3 | AI-01, CONT-02 | AI-08 |
| AI-03 Answer review | 3 | AI-01, QBNK-02 | None |
| AI-04 Code review | 1 | AI-01, CODE-05 | None |
| AI-05 AI mock interviewer | 3 | AI-01, MOCK-02 | None |
| AI-06 Generate practice material | 3 | AI-01, REVN-03 | None |
| AI-07 Usage and cost control | 1 | AI-01 | None |
| AI-08 Conversation control and feedback | 3 | AI-02 | None |
| REVN-01 Revision schedule | 1 | QBNK-02 | REVN-02, REVN-03, REVN-05, PROG-04 |
| REVN-02 Adaptive intervals | 1 | REVN-01 | REVN-04 |
| REVN-03 Flashcards | 1 | REVN-01 | CONT-10, AI-06 |
| REVN-04 Weak and forgotten collections | 1 | REVN-02 | None |
| REVN-05 Quick and last-minute sheets | 2 | REVN-01, NOTE-01 | None |
| NOTE-01 Notes editor | 1 | IAM-04 | REVN-05, NOTE-02, NOTE-03, NOTE-04 |
| NOTE-02 Organization | 1 | NOTE-01 | None |
| NOTE-03 Version history and export | 2 | NOTE-01 | None |
| NOTE-04 Experience library and STAR builder | 2 | NOTE-01 | LABS-05 |
| PROG-01 Learning evidence | 1 | IAM-04 | PROG-02, PROG-03, ANLY-01, ANLY-03, ANLY-05 |
| PROG-02 Topic mastery states | 1 | PROG-01 | ANLY-04 |
| PROG-03 Study time | 1 | PROG-01 | ANLY-06 |
| PROG-04 Dashboard | 1 | ROAD-03, REVN-01 | None |
| ANLY-01 Progress analytics | 1 | PROG-01 | CODE-12, ANLY-02, ADMN-06, AUDT-03 |
| ANLY-02 Interview readiness score | 1 | ANLY-01, MOCK-01 | None |
| ANLY-03 Final readiness checks | 1 | PROG-01 | None |
| ANLY-04 Weak topic detection | 1 | PROG-02 | None |
| ANLY-05 Goals, streaks and badges | 2 | PROG-01 | None |
| ANLY-06 Focus mode and Pomodoro | 2 | PROG-03 | None |
| NOTF-01 Reminders | 1 | PROF-02 | JOBS-02 |
| JOBS-01 Application pipeline | 4 | IAM-04 | JOBS-02, JOBS-03, JOBS-04 |
| JOBS-02 Interview calendar and follow-ups | 4 | JOBS-01, NOTF-01 | None |
| JOBS-03 Plan from a job description | 4 | JOBS-01, ROAD-05 | None |
| JOBS-04 Questions asked and resume versions | 4 | JOBS-01 | None |
| ADMN-01 User and role management | 4 | IAM-04 | None |
| ADMN-02 System health and execution monitoring | 1 | EXEC-01 | None |
| ADMN-03 Feature flags | 1 | IAM-04 | None |
| ADMN-04 Backup and restore | 1 | IAM-04 | None |
| ADMN-05 Question and problem management | 2 | CONT-08, EXEC-05 | None |
| ADMN-06 Mentor collaboration | 4 | IAM-05, ANLY-01 | None |
| AUDT-01 Audit trail | 1 | IAM-04 | AUDT-03 |
| AUDT-02 Issue and feedback reports | 2 | CONT-02 | None |
| AUDT-03 Advanced reporting | 4 | ANLY-01, AUDT-01 | None |

**Most depended on:** IAM-04 (14), CONT-01 (8), CONT-02 (7), IAM-01 (6), QBNK-02 (6). Changes to these need the most care.
