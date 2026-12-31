# 25 Release 1 scope and first usable version

> **Order replaced** on 31 December 2026 by the [milestones](../delivery/27-milestones.md). This page stays as the design for later milestones.

Release 1 is a complete Java preparation: **76 features**. You can start using it earlier, after the first **41 features** (P0). Nothing in that first version is a placeholder: what is not ready is not shown.

## Your request and where it is covered

| Request | Features | Screens |
|---|---|---|
| 1 Java learning roadmap | ROAD-01, ROAD-02, ROAD-11 | S03, S05, S06, [26](26-java-roadmap.md) |
| 2 Monaco editor with autocomplete | CODE-02, CODE-03, CODE-18 | S10 |
| 2 Compilation, execution, Java versions | EXEC-01, EXEC-02, EXEC-04 | S10, S28 |
| 2 Visible, hidden and custom tests, console | CODE-05, CODE-06, CODE-09, EXEC-05 | S10, S11 |
| 2 Time, memory, compile and runtime errors | CODE-06 | S11 |
| 2 History, drafts, hints | CODE-04, CODE-07, CODE-08 | S10, S12 |
| 2 Several approaches, complexity | CODE-10, CODE-17 | S32 |
| 2 Interactive dry run, visualization | CODE-15, CODE-16, EXEC-08 | S31 |
| 2 Timed coding interviews | CODE-11, CODE-13 | S33 |
| 2 Optional AI review | AI-01, AI-04, AI-07 | S34, S27 |
| 3 Interview preparation for every topic | CONT-02, CONT-03, CONT-05, QBNK-01, QBNK-03, ASMT-01 | S07, S08, S16 |
| 4 Question bank, validated solutions | QBNK-01, CODE-01, CODE-19, CONT-11 | S09, S16 |
| 5 Checklist, continue, progress | ROAD-03, PROG-01, PROG-02, PROG-04 | S04, S06 |
| 5 Bookmarks, notes, repetition | CONT-07, NOTE-01, NOTE-02, REVN-01 to REVN-04 | S22, S23 |
| 5 Weak topics, analytics, readiness | ANLY-01 to ANLY-04 | S24, S25 |
| 6 Extensible engine, hidden modules, reuse | EXEC-07, ADMN-03, CONT-09 | S28 |
| 7 Complete journey, no placeholders | Acceptance criteria below | All |

## First usable version: 41 features

| Module | Features |
|---|---|
| Identity and Access | IAM-01, IAM-02, IAM-04 |
| User Profile | PROF-01, PROF-02 |
| Learning Roadmap | ROAD-01, ROAD-02, ROAD-03, ROAD-04, ROAD-05, ROAD-11 |
| Content Management | CONT-01, CONT-02, CONT-06, CONT-09, CONT-11 |
| Question Bank | QBNK-01, QBNK-02 |
| Coding Practice | CODE-01, CODE-02, CODE-03, CODE-04, CODE-05, CODE-06, CODE-07 |
| Code Execution | EXEC-01, EXEC-02, EXEC-04, EXEC-05, EXEC-07 |
| Assessments | ASMT-01 |
| Mock Interviews | MOCK-01 |
| Revision Engine | REVN-01 |
| Notes and Bookmarks | NOTE-01 |
| Progress Tracking | PROG-01, PROG-02, PROG-04 |
| Administration | ADMN-02, ADMN-03, ADMN-04 |
| Audit and Reporting | AUDT-01 |

Content: weeks 1 and 2, 40 problems and 100 questions. Simple parts: revision is a list with fixed intervals, and mocks are self-rated.

## Completes Release 1: 35 more features

| Module | Features |
|---|---|
| Identity and Access | IAM-03, IAM-06 |
| User Profile | PROF-03 |
| Learning Roadmap | ROAD-06, ROAD-07 |
| Content Management | CONT-03, CONT-04, CONT-05, CONT-07 |
| Question Bank | QBNK-03, QBNK-04 |
| Coding Practice | CODE-08, CODE-09, CODE-10, CODE-11, CODE-13, CODE-15, CODE-16, CODE-17, CODE-18, CODE-19 |
| Code Execution | EXEC-08 |
| AI Integration | AI-01, AI-04, AI-07 |
| Revision Engine | REVN-02, REVN-03, REVN-04 |
| Notes and Bookmarks | NOTE-02 |
| Progress Tracking | PROG-03 |
| Analytics | ANLY-01, ANLY-02, ANLY-03, ANLY-04 |
| Notifications | NOTF-01 |

## Release 1 is done when

1. One learner can study a topic, solve its problems, get feedback, revise mistakes and see Java readiness change, without another tool.
2. All 42 days have published content, and all 56 topics have the 11 required parts.
3. All 120 problems have a passing validation record on each installed Java version.
4. Every verdict, time, dry run and drawing comes from a real run. No result is imitated.
5. Pressing every visible control in a browser test gives a real result. No placeholder pages exist.
6. Everything survives a restart, and a backup was restored on a clean installation.
7. All 27 screens work at 360, 768, 1280 and 1440 px, with the keyboard and in both themes.
8. A module that is off cannot be found or reached, including through the API.
9. The sandbox passes checks 1 to 11, 13, 14 and 16 of document 14 for your own code.
10. You have used it for 7 days in a row and no work was lost.

## Not in Release 1

Spring, SQL execution, microservices, DevOps, system design, production scenarios, the story library, Angular, Python, job tracking and several users. Their requirements, designs and data model are unchanged. See [20 Phased roadmap](../delivery/20-phased-roadmap.md).

## Future ideas, not planned

- Desktop wrapper for full offline coding.
- Shared content packs between installations.
- Integration with an IDE.
- Languages other than English.
- Comparing the readiness score with real interview outcomes, once there are enough.
