# 01 Product requirements document

**Product:** PrepDesk (working name). **Status:** for approval. **Checked:** 31 December 2026.

## Problem

An experienced Java developer preparing for interviews uses separate tools for problems, reading, notes, flashcards and mock interviews. None knows what the others show, so three questions stay unanswered: what should I do today, what am I forgetting, and am I ready?

## Release 1: Java first

A complete Java preparation, from learning a concept to solving problems, receiving feedback, revising mistakes and measuring readiness. Spring Boot, SQL, microservices, DevOps, system design, Angular and Python keep their full requirements and follow in later releases. See [26 Java roadmap](26-java-roadmap.md) and [25 Release 1 scope](25-mvp-scope.md).

## Vision

One place that turns a preparation plan into daily work, records evidence from that work, and gives an honest answer about readiness.

## Users

| Persona | Situation | Needs most |
|---|---|---|
| **Senior developer, 10 years (primary)** | Employed, 2 hours on weekdays, interview in 8 to 12 weeks. Strong in delivery, rusty in algorithms and internals | A plan that survives missed days, senior-level depth, project stories |
| Mid-level developer, 3 to 6 years | Changing company | Coding practice, Spring depth |
| Early career, 0 to 2 years | First or second job | Beginner explanations, structure |
| Mock partner | A friend with no account | Printed questions and an answer sheet |
| Later: mentor, author, administrator | Hosted use with several people | Shared progress, content workflow |

## Goals and measures

These are targets, not results. They are measured on the local installation only.

| Goal | Measure | Target |
|---|---|---|
| Start quickly | Time from opening the dashboard to starting an activity | Under 15 seconds, median |
| Keep going | Planned days with at least one completed activity | 75% over 8 weeks |
| Learn, not only read | Completed topics with a passed assessment or two recalls | 80% |
| Remember | Correct recall at the 14-day review | 80% |
| Practice independently | Solves without the editorial | 70% |
| Trust the tool | Lost drafts or answers | 0 |

## Not goals

- Hosting contests or ranking the public.
- Certifying skill to employers.
- Replacing a full IDE.
- Copying problems from other sites.
- Applying for jobs automatically.

## Principles

1. **Evidence over ticks.** Reading never makes someone "ready".
2. **One next step.** Every screen has one main action.
3. **Works without AI.** AI advises, tests decide.
4. **Your data is yours.** Local first, exportable, deletable.
5. **Simple to run.** One command to start, one machine to host.

## Scope by module

| Module | Purpose | Main features |
|---|---|---|
| Learning Roadmap | Turns the checklist into days | ROAD-01 to ROAD-10 |
| Content | Topic pages, search, visuals | CONT-01 to CONT-10 |
| Coding and execution | Practice with real test results | CODE-01 to CODE-14, EXEC-01 to EXEC-06 |
| Labs and scenarios | SQL, Spring, Angular, DevOps, incidents | LABS-01 to LABS-08 |
| Questions and assessments | Recall before reveal | QBNK-01 to QBNK-05, ASMT-01, ASMT-02 |
| Mock interviews | Rehearsal and evaluation | MOCK-01 to MOCK-08 |
| System design | Guided design practice | SDSN-01 to SDSN-05 |
| Revision | Spaced repetition | REVN-01 to REVN-05 |
| Notes | Personal knowledge and stories | NOTE-01 to NOTE-04 |
| Progress and analytics | Evidence, trends, readiness | PROG-01 to PROG-04, ANLY-01 to ANLY-06 |
| AI | Optional coach | AI-01 to AI-08 |
| Jobs | Applications and interview dates | JOBS-01 to JOBS-04 |
| Platform | Accounts, administration, audit | IAM, PROF, NOTF, ADMN, AUDT |

## How the source products influence the design

| Product | Idea kept | What PrepDesk does differently |
|---|---|---|
| LeetCode, HackerRank | Problem, editor and tests together | Assisted solves are marked and count less |
| Roadmap.sh | Visible structure | The structure is a dated plan |
| Notion | Notes linked to work | Notes attach to topics and problems |
| Anki | Spaced repetition | Cards come from mistakes automatically |
| InterviewBit | Guided path | Senior scenarios and project stories |
| Excalidraw | Fast drawing | A 12-step interview framework beside the canvas |

## Release summary

| Release | Outcome | Estimate for one part-time developer |
|---|---|---|
| 1 Java | Complete Java preparation with coding practice and Java readiness | 42 to 64 weeks. First usable version after 14 to 21 |
| 2 Spring Boot and SQL | Spring and SQL labs, stories, full mocks | 15 to 21 weeks |
| 3 Wider stack | Microservices, DevOps, scenarios, system design, Angular, Python, AI coach | 18 to 28 weeks |
| 4 Several users | Mentors, shared interviews, job tracking | 16 to 26 weeks |

These exclude content writing. See [20 Phased roadmap](../delivery/20-phased-roadmap.md).

**If your interview is within the next few months,** use the paper checklist now. Release 1 will not be ready in time to prepare with, and building it takes hours that preparation needs.

## Open questions

1. Is there a target interview date?
2. Will anyone else use the first release? A second user adds little work but makes sign-up and quotas matter.
3. Who writes and reviews content? This decides the schedule more than the software does.
4. Is remote access needed away from home? If so, use a private network such as a VPN, not a public address.
