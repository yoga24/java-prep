# 07 Application sitemap

Navigation is built from released modules. A module that is not released is absent, not shown as disabled or "coming soon".

## Release 1: Java

```mermaid
flowchart TD
  R[PrepDesk] --> T[Today]
  R --> L[Learn]
  R --> P[Practice]
  R --> I[Interview]
  R --> G[Progress]
  R --> O[Personal]
  T --> T1[Dashboard]
  T --> T2[My Roadmap]
  T --> T3[Revision]
  L --> L1[Java Topics]
  P --> P1[Coding Practice]
  I --> I1[Interview Questions]
  I --> I2[Timed Coding]
  I --> I3[Mock Interviews]
  G --> G1[Analytics]
  G --> G2[Readiness]
  O --> O1[My Notes]
  R --> S[Settings]
  R --> A[Administration]
```

## Complete product, after all releases

```mermaid
flowchart TD
  R[PrepDesk] --> T[Today]
  R --> L[Learn]
  R --> P[Practice]
  R --> I[Interview]
  R --> G[Progress]
  R --> O[Personal]
  T --> T1[Dashboard]
  T --> T2[My Roadmap]
  T --> T3[Revision]
  L --> L1[Topics]
  L --> L2[System Design]
  P --> P1[Coding Practice]
  P --> P2[Development Labs]
  P --> P3[Production Scenarios]
  I --> I1[Interview Questions]
  I --> I2[Mock Interviews]
  G --> G1[Analytics]
  G --> G2[Readiness]
  O --> O1[My Notes]
  O --> O2[Job Tracker]
  R --> S[Settings]
  R --> A[Administration]
```

| Path | Screen | Release |
|---|---|---|
| `/sign-in`, `/setup` | S01 | 1 |
| `/welcome` | S02 | 1 |
| `/plans/new` | S03 | 1 |
| `/` | S04 | 1 |
| `/roadmap` | S05 | 1 |
| `/roadmap/day/:day` | S06 | 1 |
| `/learn/:technology/:topic` | S07 | 1 |
| `/learn/:technology/:topic/visual` | S08 | 1 |
| `/coding` | S09 | 1 |
| `/coding/:problem` | S10, S11 | 1 |
| `/coding/:problem/submissions` | S12 | 1 |
| `/coding/:problem/dry-run` | S31 | 1 |
| `/coding/:problem/approaches` | S32 | 1 |
| `/coding/submissions/:id/review` | S34 | 1, if AI is on |
| `/interviews/coding`, `/interviews/coding/:session` | S33 | 1 |
| `/labs/sql` | S13 | 2 |
| `/labs/:lab` | S14 | 2 Spring, 3 others |
| `/scenarios`, `/scenarios/:scenario` | S15 | 3 |
| `/questions`, `/questions/:question` | S16 | 1 |
| `/interviews/new` | S17 | 1 basic, 2 full |
| `/interviews/:session` | S18 | 1 basic, 2 full |
| `/interviews/:session/report` | S19 | 1 basic, 2 full |
| `/design`, `/design/:project` | S20 | 3 |
| `/assistant`, and as a side panel | S21 | 3 |
| `/revision` | S22 | 1 |
| `/notes`, `/notes/:note` | S23 | 1 |
| `/analytics` | S24 | 1 |
| `/readiness` | S25 | 1 Java, 3 full |
| `/jobs`, `/jobs/:application` | S26 | 4 |
| `/settings/:section` | S27 | 1 |
| `/admin` | S28 | 1 basic, 4 full |
| `/admin/content` | S29 | 2 |
| Phone layout of the pages above | S30 | 1 |

**Always available:** search (Ctrl or Cmd K), create menu, timer, theme and account.

**Phone:** a bottom bar with Today, Learn, Practice, Revision and More.
