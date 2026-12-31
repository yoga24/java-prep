# 02 Feature inventory

127 features in 20 modules. IDs are permanent. User stories, acceptance criteria and failure scenarios are in [03 Functional requirements](03-functional-requirements.md) under the same ID.

**Priority:** P0 essential: in Release 1, part of the first usable version, P1 important, P2 useful, P3 optional. **Release:** 1 Java, 2 Spring Boot and SQL, 3 Microservices, DevOps, design and front end, 4 several users. See [20 Phased roadmap](../delivery/20-phased-roadmap.md). **Roles:** L Learner, I Interviewer, M Mentor, A Content Author, R Content Reviewer, X Administrator. **Screens:** see [09 Screen specifications](../design/09-screen-specifications.md).

## Summary

| Module | Code | Release 1 | Release 2 | Release 3 | Release 4 | Total |
|---|---|---|---|---|---|---|
| Identity and Access | IAM | 5 | 0 | 0 | 1 | 6 |
| User Profile | PROF | 3 | 0 | 0 | 0 | 3 |
| Learning Roadmap | ROAD | 8 | 3 | 0 | 0 | 11 |
| Content Management | CONT | 9 | 2 | 0 | 0 | 11 |
| Question Bank | QBNK | 4 | 1 | 0 | 0 | 5 |
| Coding Practice | CODE | 17 | 2 | 0 | 0 | 19 |
| Code Execution | EXEC | 6 | 1 | 1 | 0 | 8 |
| Labs and Production Scenarios | LABS | 0 | 4 | 4 | 0 | 8 |
| Assessments | ASMT | 1 | 1 | 0 | 0 | 2 |
| Mock Interviews | MOCK | 1 | 5 | 1 | 1 | 8 |
| System Design | SDSN | 0 | 0 | 5 | 0 | 5 |
| AI Integration | AI | 3 | 0 | 5 | 0 | 8 |
| Revision Engine | REVN | 4 | 1 | 0 | 0 | 5 |
| Notes and Bookmarks | NOTE | 2 | 2 | 0 | 0 | 4 |
| Progress Tracking | PROG | 4 | 0 | 0 | 0 | 4 |
| Analytics | ANLY | 4 | 2 | 0 | 0 | 6 |
| Notifications | NOTF | 1 | 0 | 0 | 0 | 1 |
| Job Tracker | JOBS | 0 | 0 | 0 | 4 | 4 |
| Administration | ADMN | 3 | 1 | 0 | 2 | 6 |
| Audit and Reporting | AUDT | 1 | 1 | 0 | 1 | 3 |
| **All** | | 76 | 26 | 16 | 9 | 127 |

## Identity and Access

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| IAM-01 | Local account sign-in | Email and password sign-in with a server-side session. | P0 | 1 | L I M A R X | None | S01 | IAM, AUDT |
| IAM-02 | Registration and first administrator | First run creates the administrator. Later sign-up is closed, invited or open, as configured. | P0 | 1 | L X | IAM-01 | S01, S28 | IAM, ADMN |
| IAM-03 | Password reset | Reset by emailed link, or by a command-line task when no mail server is configured. | P1 | 1 | L X | IAM-01 | S01 | IAM, NOTF |
| IAM-04 | Role-based access | Six roles mapped to named permissions and checked on the server for every request. | P0 | 1 | L I M A R X | IAM-01 | S28 | IAM, AUDT |
| IAM-05 | External identity provider | OpenID Connect sign-in through Keycloak or another provider. | P2 | 4 | L X | IAM-01, IAM-04 | S01, S27 | IAM |
| IAM-06 | Session management | List active sessions and end any of them. | P1 | 1 | L | IAM-01 | S27 | IAM, AUDT |

## User Profile

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| PROF-01 | Onboarding | Four steps: experience, target role, interview date and daily time, then a suggested plan. | P0 | 1 | L | IAM-02 | S02, S03 | PROF, ROAD |
| PROF-02 | Profile and preferences | Experience, technologies, time zone, theme, editor settings and reminders. | P0 | 1 | L | IAM-01 | S27 | PROF |
| PROF-03 | Data export and deletion | Full personal export, and account deletion with a waiting period. | P1 | 1 | L X | IAM-04 | S27 | PROF, AUDT, ADMN |

## Learning Roadmap

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| ROAD-01 | Default 8-week roadmap | The checklist seeded as weeks, days and activities with exact wording and order. | P0 | 1 | L | PROF-01, CONT-01 | S05, S06 | ROAD, CONT |
| ROAD-02 | Plan selection and variants | Java plans of 21, 42 and 60 days in Release 1. Full plans of 30, 56, 60 and 90 days when the other modules are released. | P0 | 1 | L | ROAD-01, ROAD-11 | S03 | ROAD |
| ROAD-03 | Daily checklist | Today's activities with status, notes and a direct action for each. | P0 | 1 | L | ROAD-01 | S06, S04 | ROAD, PROG |
| ROAD-04 | Rescheduling of missed activities | Moves unfinished work forward by fixed, visible rules. | P0 | 1 | L | ROAD-03 | S05, S06 | ROAD, NOTF |
| ROAD-05 | Interview-date scheduling | Fits a plan backwards from a date and protects the final revision days. | P0 | 1 | L | ROAD-02 | S03, S05 | ROAD, JOBS |
| ROAD-06 | Skip and revisit | Skip an activity with a reason, or mark it to come back to. | P1 | 1 | L | ROAD-03 | S06 | ROAD, REVN |
| ROAD-07 | Weekly review and assessment | End-of-week review using the six checklist criteria plus a short assessment. | P1 | 1 | L | ROAD-03, ASMT-01 | S05, S06 | ROAD, ASMT |
| ROAD-08 | Custom and technology roadmaps | Build, copy or edit a roadmap from topics. | P1 | 2 | L M A | ROAD-01 | S05, S03 | ROAD |
| ROAD-09 | Multiple active plans | Run several plans with one combined daily limit. | P2 | 2 | L | ROAD-08 | S03, S05 | ROAD, PROG |
| ROAD-10 | Plan import and export | JSON format for exchange and CSV for spreadsheets. | P2 | 2 | L A | ROAD-08 | S03, S27 | ROAD |
| ROAD-11 | Java interview roadmap | A 42-day Java plan. It holds checklist Days 1 to 11 in their exact order, expanded with labelled additions up to senior level. | P0 | 1 | L | ROAD-01 | S05, S06 | ROAD, CONT |

## Content Management

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| CONT-01 | Topic catalogue | Technologies, topics, subtopics, prerequisites and related topics. | P0 | 1 | L A | IAM-04 | S07, S28 | CONT |
| CONT-02 | Structured topic page | The 27-section structure, with unused sections hidden. | P0 | 1 | L | CONT-01 | S07, S30 | CONT, PROG |
| CONT-03 | Learning modes | Seven modes that select and order sections, with separate text only where depth differs. | P1 | 1 | L | CONT-02 | S07 | CONT |
| CONT-04 | Highlights and annotations | Select text to highlight, comment or make a flashcard. | P1 | 1 | L | CONT-02 | S07 | CONT, NOTE |
| CONT-05 | Concept visualization | Step-through visuals for selected topics, starting with HashMap. | P1 | 1 | L | CONT-02 | S08 | CONT |
| CONT-06 | Global search | Search topics, problems, questions and my notes. | P0 | 1 | L | CONT-01 | S04, S07 | CONT, NOTE |
| CONT-07 | Bookmarks | Save topics, sections, questions and problems. | P1 | 1 | L | CONT-02 | S07, S04 | NOTE |
| CONT-08 | Authoring workflow | Draft, review and publish with version comparison. | P1 | 2 | A R X | CONT-01, IAM-04 | S29 | CONT, AUDT |
| CONT-09 | Content packs | Import and export content as versioned files. | P0 | 1 | A X | CONT-01 | S28 | CONT, ADMN |
| CONT-10 | Offline reading | Selected topics and flashcards available without a connection. | P2 | 2 | L | CONT-02, REVN-03 | S30, S06 | CONT, REVN |
| CONT-11 | Content validation | Checks that run before any topic, question or problem is published. | P0 | 1 | A X | CONT-09, EXEC-02 | S28 | CONT, EXEC, ADMN |

## Question Bank

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| QBNK-01 | Question library | Filter questions by technology, topic, level, format and my results. | P0 | 1 | L | CONT-01 | S16 | QBNK |
| QBNK-02 | Attempt before reveal | Answer first, then compare with the model answer and rate myself. | P0 | 1 | L | QBNK-01 | S16 | QBNK, REVN |
| QBNK-03 | Question formats | 14 formats built on four answer types: choice, text, code and rubric. | P1 | 1 | L A | QBNK-01 | S16 | QBNK |
| QBNK-04 | Answer history | Every attempt with answer, rating and question version. | P1 | 1 | L | QBNK-02 | S16, S24 | QBNK, PROG |
| QBNK-05 | Spoken answer practice | Timed 60-second answer with optional recording kept on this device. | P1 | 2 | L | QBNK-02 | S16, S07 | QBNK, NOTE |

## Coding Practice

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| CODE-01 | Problem library | Coding problems by category, difficulty, status and technology. | P0 | 1 | L | CONT-01, CONT-11 | S09 | CODE |
| CODE-02 | Coding workspace | Resizable panels for the problem, editor and results. | P0 | 1 | L | CODE-01 | S10, S30 | CODE |
| CODE-03 | Editor features | Highlighting, formatting, font, theme, multiple files, and basic or no completion. | P0 | 1 | L | CODE-02 | S10, S27 | CODE |
| CODE-04 | Draft auto-save and recovery | Local save on change and server save after a pause. | P0 | 1 | L | CODE-02 | S10 | CODE |
| CODE-05 | Run and submit | Run on samples or custom input. Submit against all tests. | P0 | 1 | L | CODE-02, EXEC-01 | S10, S11 | CODE, EXEC |
| CODE-06 | Result detail | Per-test comparison, output, time and memory. | P0 | 1 | L | CODE-05 | S11 | CODE, EXEC |
| CODE-07 | Hints and assisted solutions | Hints in order, then the editorial. | P0 | 1 | L | CODE-02 | S10 | CODE, PROG |
| CODE-08 | Submission history and comparison | All submissions with code, result and differences. | P1 | 1 | L | CODE-05 | S12 | CODE |
| CODE-09 | Custom test cases | Save my own inputs beside the samples. | P1 | 1 | L | CODE-05 | S10, S11 | CODE |
| CODE-10 | Multiple approaches | Brute-force and optimized solutions with complexity and dry run. | P1 | 1 | L A | CODE-07 | S10, S32 | CODE, CONT |
| CODE-11 | Timer and interview mode | Timed work without hints, completion or AI. | P1 | 1 | L | CODE-02 | S10, S33 | CODE, MOCK |
| CODE-12 | Daily challenge and recommendations | One suggested problem with the reason given. | P2 | 2 | L | CODE-08, ANLY-01 | S04, S09 | CODE, ANLY |
| CODE-13 | Timed coding interview | Several problems under one clock with a report. | P1 | 1 | L | CODE-11, ASMT-01 | S33, S11 | CODE, ASMT |
| CODE-14 | Reading and downloading solutions | Download my code as a zip with problem links. | P3 | 2 | L | CODE-08 | S12 | CODE |
| CODE-15 | Interactive dry run | Step through a real recorded run of the code, line by line, with variables and collections. | P1 | 1 | L | CODE-05, EXEC-08 | S31 | CODE, EXEC |
| CODE-16 | Algorithm visualization | Draws arrays, pointers, maps, stacks, queues, lists, trees and graphs from a recorded run. | P1 | 1 | L | CODE-15 | S31 | CODE, CONT |
| CODE-17 | Complexity analysis | I state time and space complexity, then compare it with the explained answer. | P1 | 1 | L | CODE-10 | S32, S11 | CODE |
| CODE-18 | Java autocomplete | Suggestions for JDK types, methods and my own variables in the editor. | P1 | 1 | L | CODE-03 | S10, S27 | CODE, EXEC |
| CODE-19 | Practical problem types | Beyond single methods: fix a bug, refactor without breaking tests, write tests, design classes, make code faster, and safe concurrency. | P1 | 1 | L | CODE-05, CONT-11 | S09, S10 | CODE, EXEC |

## Code Execution

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| EXEC-01 | Execution orchestration | Durable queue between the application and the runner. | P0 | 1 | L | IAM-04 | S10, S11 | EXEC |
| EXEC-02 | Java sandbox | Java 17, 21 and 25 in separate, locked-down processes. Containers later. | P0 | 1 | L | EXEC-01, EXEC-07 | S10 | EXEC |
| EXEC-03 | SQL sandbox | A fresh database for each session on PostgreSQL or MySQL. | P0 | 2 | L | EXEC-01 | S13 | EXEC, LABS |
| EXEC-04 | Limits and quotas | Per-user rate limits and concurrent run limits. | P0 | 1 | L X | EXEC-01 | S10, S28 | EXEC, ADMN |
| EXEC-05 | Hidden test protection | Hidden tests stay outside the user's process. | P0 | 1 | L A | EXEC-02 | S11 | EXEC, CODE |
| EXEC-06 | Additional languages | Languages added through an adapter definition. | P2 | 3 | L X | EXEC-02 | S10 | EXEC |
| EXEC-07 | Runtime adapters | One contract for every language and lab: prepare, compile, run, judge, trace. | P0 | 1 | X | EXEC-01 | S28 | EXEC |
| EXEC-08 | Execution recording | Records lines, variables and collections during a sandboxed run. | P1 | 1 | L | EXEC-02 | S31 | EXEC |

## Labs and Production Scenarios

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| LABS-01 | SQL playground | Schema view, query editor, results and saved queries. | P0 | 2 | L | EXEC-03 | S13 | LABS |
| LABS-02 | Query plan and index lab | Before and after plans with index changes. | P1 | 2 | L | LABS-01 | S13 | LABS |
| LABS-03 | Transaction and deadlock lab | Two linked sessions run step by step. | P1 | 2 | L | LABS-01 | S13 | LABS |
| LABS-04 | Production scenario simulator | Incidents with logs, metrics, configuration and choices. | P0 | 3 | L | CONT-01 | S15 | LABS, PROG |
| LABS-05 | Incident explanation practice | Turn a finished scenario into a spoken answer. | P1 | 3 | L | LABS-04, NOTE-04 | S15, S23 | LABS, NOTE |
| LABS-06 | Spring Boot labs | Small projects with failing tests to repair. | P1 | 2 | L | EXEC-02 | S14 | LABS, EXEC |
| LABS-07 | Angular labs | Component exercises run in the browser with tests. | P2 | 3 | L | EXEC-06 | S14 | LABS |
| LABS-08 | DevOps labs | Validated Dockerfile, Compose, Kubernetes and Jenkins exercises. | P2 | 3 | L | LABS-04 | S14 | LABS |

## Assessments

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| ASMT-01 | Topic and weekly assessments | Fixed sets of questions with a score and review. | P0 | 1 | L | QBNK-02 | S06, S16 | ASMT |
| ASMT-02 | Assessment builder | Set questions, time, pass mark and shuffle. | P2 | 2 | L A M | ASMT-01 | S29 | ASMT |

## Mock Interviews

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| MOCK-01 | Basic self-interview | Timed questions with self-evaluation. | P0 | 1 | L | QBNK-02 | S17, S18, S19 | MOCK |
| MOCK-02 | Configurable interviews | Type, length, level, technologies and mix for 11 interview types. | P0 | 2 | L | MOCK-01 | S17 | MOCK |
| MOCK-03 | Live coding round | The coding workspace inside an interview. | P1 | 2 | L I | MOCK-02, CODE-11 | S18 | MOCK, CODE |
| MOCK-04 | Evaluation report | Scores by skill with evidence and next steps. | P0 | 2 | L I | MOCK-02 | S19 | MOCK, PROG |
| MOCK-05 | Partner packs | Printable question paper and separate interviewer sheet. | P1 | 2 | L I | MOCK-02 | S17, S19 | MOCK |
| MOCK-06 | Interviewer view and shared session | Separate live views with shared editor and private notes. | P1 | 4 | L I M | MOCK-03, IAM-05 | S18 | MOCK |
| MOCK-07 | Voice answers and transcription | Optional recording with speech to text. | P2 | 3 | L | MOCK-02 | S18, S19 | MOCK, AI |
| MOCK-08 | Repeat failed questions | New session from earlier weak answers. | P1 | 2 | L | MOCK-04 | S19 | MOCK, REVN |

## System Design

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| SDSN-01 | Diagram workspace | Canvas with components, connectors, text and freehand drawing. | P1 | 3 | L | IAM-04 | S20 | SDSN |
| SDSN-02 | Guided framework | The 12 steps with prompts and time budget. | P0 | 3 | L | SDSN-01 | S20 | SDSN |
| SDSN-03 | Design exercises | Eight problems with reference designs and rubrics. | P0 | 3 | L | SDSN-02 | S20 | SDSN, CONT |
| SDSN-04 | Timed design assessment | 35 to 45 minutes with rubric. | P1 | 3 | L | SDSN-03 | S20, S19 | SDSN, MOCK |
| SDSN-05 | Versions and export | Named versions and PNG, SVG and PDF export. | P2 | 3 | L | SDSN-01 | S20 | SDSN |

## AI Integration

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| AI-01 | Provider settings and consent | Off by default. Choose a provider or local model. | P1 | 1 | L X | IAM-04 | S27, S28 | AI |
| AI-02 | Explain and ask | Ask about selected content at a chosen level. | P1 | 3 | L | AI-01, CONT-02 | S21, S07 | AI, CONT |
| AI-03 | Answer review | Compare my answer with the expected points. | P1 | 3 | L | AI-01, QBNK-02 | S21, S19 | AI, QBNK |
| AI-04 | Code review | Comments on correctness risk, clarity and complexity. | P1 | 1 | L | AI-01, CODE-05 | S10, S34 | AI, CODE |
| AI-05 | AI mock interviewer | Adaptive follow-up questions. | P1 | 3 | L | AI-01, MOCK-02 | S18, S21 | AI, MOCK |
| AI-06 | Generate practice material | Questions from a resume, job description or notes, and cards from notes. | P2 | 3 | L | AI-01, REVN-03 | S21, S26 | AI, REVN, JOBS |
| AI-07 | Usage and cost control | Token counts, estimated cost and monthly cap. | P1 | 1 | L X | AI-01 | S27, S28 | AI, ADMN |
| AI-08 | Conversation control and feedback | Delete history, set retention and report bad answers. | P1 | 3 | L X | AI-02 | S21, S27 | AI |

## Revision Engine

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| REVN-01 | Revision schedule | Items return after 1, 3, 7, 14 and 30 days. | P0 | 1 | L | QBNK-02 | S22, S04 | REVN |
| REVN-02 | Adaptive intervals | Again, Hard, Good and Easy change the next date. | P1 | 1 | L | REVN-01 | S22 | REVN |
| REVN-03 | Flashcards | Decks from content, notes and mistakes. | P1 | 1 | L | REVN-01 | S22, S30 | REVN |
| REVN-04 | Weak and forgotten collections | Automatic sets of missed and lapsed items. | P1 | 1 | L | REVN-02 | S22, S24 | REVN, ANLY |
| REVN-05 | Quick and last-minute sheets | Condensed notes for a topic, week or interview. | P1 | 2 | L | REVN-01, NOTE-01 | S22, S26 | REVN, NOTE |

## Notes and Bookmarks

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| NOTE-01 | Notes editor | Rich text with Markdown, code, tables and images. | P0 | 1 | L | IAM-04 | S23, S07 | NOTE |
| NOTE-02 | Organization | Folders, tags, favorites and topic links. | P1 | 1 | L | NOTE-01 | S23 | NOTE |
| NOTE-03 | Version history and export | Restore versions. Export Markdown and PDF. | P1 | 2 | L | NOTE-01 | S23 | NOTE |
| NOTE-04 | Experience library and STAR builder | Stories for introduction, projects, incidents, migration and leadership. | P1 | 2 | L | NOTE-01 | S23 | NOTE, PROG |

## Progress Tracking

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| PROG-01 | Learning evidence | Append-only record of attempts, reviews and study. | P0 | 1 | L | IAM-04 | S24, S25 | PROG |
| PROG-02 | Topic mastery states | Not started, learning, practiced, understood and needs revision. | P0 | 1 | L | PROG-01 | S05, S07 | PROG |
| PROG-03 | Study time | Active time by topic with idle detection. | P1 | 1 | L | PROG-01 | S04, S24 | PROG |
| PROG-04 | Dashboard | Today, continue, countdown, due revision and weak topics. | P0 | 1 | L | ROAD-03, REVN-01 | S04 | PROG, ROAD |

## Analytics

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| ANLY-01 | Progress analytics | Trends by technology, accuracy, time and independence. | P1 | 1 | L | PROG-01 | S24 | ANLY |
| ANLY-02 | Interview readiness score | Explainable score from weighted parts. Release 1 shows a Java score from the four parts it can measure. | P1 | 1 | L | ANLY-01, MOCK-01 | S25, S04 | ANLY, PROG |
| ANLY-03 | Final readiness checks | The 29 checklist items linked to evidence. An item appears when its module is released. Release 1 has 4 of them and 6 added Java checks. | P1 | 1 | L | PROG-01 | S25 | ANLY, NOTE |
| ANLY-04 | Weak topic detection | Ranks topics by missed answers, lapses and age. | P1 | 1 | L | PROG-02 | S04, S24 | ANLY, REVN |
| ANLY-05 | Goals, streaks and badges | Optional goals, streaks, milestones and heatmap. | P2 | 2 | L | PROG-01 | S04, S24 | ANLY, PROG |
| ANLY-06 | Focus mode and Pomodoro | Distraction-free timer linked to an activity. | P2 | 2 | L | PROG-03 | S07, S04 | PROG, ANLY |

## Notifications

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| NOTF-01 | Reminders | In-app, browser and optional email reminders. | P1 | 1 | L | PROF-02 | S04, S27 | NOTF |

## Job Tracker

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| JOBS-01 | Application pipeline | Applications with status, rounds, contacts and offers. | P1 | 4 | L | IAM-04 | S26 | JOBS |
| JOBS-02 | Interview calendar and follow-ups | Rounds with dates, reminders and calendar file export. | P1 | 4 | L | JOBS-01, NOTF-01 | S26, S04 | JOBS, NOTF |
| JOBS-03 | Plan from a job description | Match a description to topics and create a plan. | P1 | 4 | L | JOBS-01, ROAD-05 | S26, S03 | JOBS, ROAD |
| JOBS-04 | Questions asked and resume versions | Record real questions and which resume was sent. | P2 | 4 | L | JOBS-01 | S26 | JOBS, QBNK |

## Administration

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| ADMN-01 | User and role management | Invite, disable and assign roles. | P1 | 4 | X | IAM-04 | S28 | ADMN, IAM |
| ADMN-02 | System health and execution monitoring | Queue, runner, storage, backups and errors. | P0 | 1 | X | EXEC-01 | S28 | ADMN, EXEC |
| ADMN-03 | Feature flags | A registry of modules, each with a release, dependencies and a switch. | P0 | 1 | X | IAM-04 | S28 | ADMN |
| ADMN-04 | Backup and restore | Scheduled encrypted backups with a restore check. | P0 | 1 | X | IAM-04 | S28 | ADMN |
| ADMN-05 | Question and problem management | Create, validate, and import questions, problems and tests. | P1 | 2 | A R X | CONT-08, EXEC-05 | S29 | ADMN, QBNK, CODE |
| ADMN-06 | Mentor collaboration | Mentors see shared progress and assign work. | P2 | 4 | L M | IAM-05, ANLY-01 | S24, S28 | ADMN, PROG |

## Audit and Reporting

| ID | Feature | Description | Priority | Release | Roles | Depends on | Screens | Modules |
|---|---|---|---|---|---|---|---|---|
| AUDT-01 | Audit trail | Record of security and content actions. | P0 | 1 | X | IAM-04 | S28 | AUDT |
| AUDT-02 | Issue and feedback reports | Report wrong content and track the fix. | P2 | 2 | L A X | CONT-02 | S07, S28 | AUDT, CONT |
| AUDT-03 | Advanced reporting | Scheduled summaries and CSV export. | P3 | 4 | X | ANLY-01, AUDT-01 | S28 | AUDT, ANLY |
