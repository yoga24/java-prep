# Requirements review

What I found when comparing the brief with the checklist: gaps, overlaps, excess complexity and conflicts. Each has a decision that the other documents follow.

## Conflicts

| # | Finding | Decision |
|---|---|---|
| 1 | The checklist has its first mock on Day 14, but the brief puts mock interviews in Release 2 | A basic self-interview (MOCK-01) is in Release 1. The Java plan has its first mock on Day 28 |
| 2 | Day 49 needs STAR stories, but the brief assigns no phase to the story library | NOTE-04 is in Release 2, because Release 1 covers only Java |
| 3 | Days 50 to 52 need system design, which is Release 2 | These days stay hidden until system design arrives in Release 3 |
| 4 | Day 54 needs Python, which the brief lists as future | Python is the first language added in Release 3. Day 54 appears then |
| 5 | Week 7 is "Production Deployment + Project + Behavioral" in the checklist and "Production Troubleshooting…" in the brief | The checklist title is used |
| 6 | Interview-date scheduling is described with the job tracker (Release 4), but the plan needs it from day one | The date is stored on the plan in Release 1. The tracker links to it later |
| 7 | Readiness weights include work that Release 1 cannot measure | Release 1 shows a *Java readiness* score from the four parts it can measure. The full score follows in Release 3 |
| 8 | Release 1 has the SQL playground, but plans, indexes and deadlock labs are advanced | All SQL execution moves to Release 2, because the first release runs only Java |

## Release 1 request: gaps and decisions

| # | Finding | Decision |
|---|---|---|
| 9 | The checklist covers Java on Days 1 to 11 only. Your list also names patterns, modern Java, algorithms, unit testing and refactoring | A 42-day Java plan keeps the 44 checklist items in order and adds 53 labelled activities |
| 10 | "Java runtime selection" needs more than one JDK, but this Mac has 25 | Versions that are not installed run as a language level on Java 25, and the screen says so |
| 11 | "Avoid simulated code execution" also applies to dry runs | Dry runs replay a real recorded run (CODE-15, EXEC-08) |
| 12 | Monaco does not understand Java by itself | A separate completion service (CODE-18) |
| 13 | Method-style problems cannot test design, debugging or refactoring | Practical problem types (CODE-19) |
| 14 | Optional AI review needs consent and cost control | Only these three AI features move to Release 1, off by default |
| 15 | A complete Release 1 is large | Nine milestones, with a first usable version after four |
| 16 | The story library, system design and incidents are not about Java | They keep their full requirements in Releases 2 and 3 |

## Duplicates merged

| Brief sections | Merged into |
|---|---|
| Daily goals in sections 2, 3 and 15 | ROAD-03 for the plan, ANLY-05 for optional goals |
| Streak and heatmap in sections 3, 14 and 15 | ANLY-05 |
| Bookmarks in sections 3, 4 and 13 | CONT-07 |
| Timed coding in sections 5 and 9 | CODE-11 supplies the timer and rules to both |
| Weak topics in sections 3, 12 and 14 | ANLY-04 ranks, REVN-04 collects |
| Production scenarios in sections 6, 7 and the checklist | One catalogue of 21, Annex D of document 03 |
| Personal cheat sheets in 12 and printable materials in 13 | REVN-05 |

## Gaps filled

| Gap | Added |
|---|---|
| No first-run setup for a self-hosted product | IAM-02 |
| No backup screen or restore test | ADMN-04 |
| No way to load content in bulk before the authoring screens exist | CONT-09, content packs as files |
| No rule for what "completed" means | PROG-02, mastery states based on evidence |
| No record of whether a solution was found alone | CODE-07 marks assisted solves |
| Annotations could be lost when content changes | CONT-04 anchors them to a version |
| Overdue revision can pile up after a break | REVN-01 spreads it |
| No statement of the content volume needed | See below |

## The largest risk is content, not software

The checklist contains about 184 distinct topics, not counting mocks, revision and coding tasks. A full 27-section page for each is a large writing task. At an assumed 3 to 5 hours a topic, that is about 550 to 920 hours, more than the Release 1 software.

**Decision:** three content levels.

| Level | Contents | Target |
|---|---|---|
| Core | 8 sections: introduction, core concepts, internal working, example, common mistakes, interview questions, quick revision, self-assessment | Every topic in the plan |
| Extended | Up to 18 sections | About 40 topics asked most often of senior developers |
| Showcase | All 27 sections with a visualization | 6 topics: HashMap, ConcurrentHashMap, thread pools, JVM memory, transactions, N+1 |

AI may help to draft, but a person reviews every page before it is published.

## Complexity reduced for the first release

| Item | Decision | Bring back when |
|---|---|---|
| Keycloak | Built-in login first | A second identity source or many users |
| RabbitMQ | Queue table in PostgreSQL | More than 5 runner machines or about 20 jobs a second |
| Redis | In-process cache, sessions in PostgreSQL | Two or more application instances |
| Object storage server | Local disk behind an interface | Two or more application instances |
| Kubernetes | Docker Compose | More than one server is needed |
| 20 modules as separate builds | One Maven module per deployable, packages checked by Spring Modulith | Teams need separate release cycles |
| Seven separately written learning modes | One source, seven views, extra text only where depth differs | Never |
| Real clusters for Kubernetes and Jenkins labs | File validation and simulated output | Dedicated lab hardware |
| Six roles from the start | Permissions exist, one person holds all roles | Release 4 |

## Assumptions

1. One learner on a Mac with 24 GB of memory, using a current desktop browser and sometimes a phone on the same network.
2. English only. Text is kept separate from layout so that other languages are possible.
3. One developer works part time, about 15 hours a week.
4. Coding problems and explanations are original. Nothing is copied from LeetCode, HackerRank or other sites.
5. "PrepDesk" is a working name. No trademark or domain search was made.
6. Time estimates, point values and thresholds are proposals to adjust after use.
