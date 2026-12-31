# 10 High-level architecture

## Summary

PrepDesk is a **modular monolith** with one database and a **separate runner** for untrusted code. The browser application is Angular. AI, email and external sign-in are optional adapters. The first release runs on one Mac without Docker and executes only Java. Containers come later.

## Recommended stack

Versions were checked on 31 December 2026. Sources are in [23 Architecture decisions](23-architecture-decisions.md).

| Layer | Choice | Difference from the brief |
|---|---|---|
| Language | Java 25 LTS | As proposed |
| Framework | Spring Boot 4.2.x, Spring Modulith 2.2 | Not 4.0, whose free support ends on 31 December 2026 |
| Frontend | Angular 22, signals, RxJS for streams | As proposed |
| Components | Angular Material and CDK, own theme | Not PrimeNG: its MIT repository now receives security fixes only |
| Styling | CSS custom properties, Tailwind for layout only | Two styling systems need a clear border |
| Code editor | Monaco on desktop, CodeMirror 6 on touch devices | Monaco does not support mobile browsers |
| Charts | Apache ECharts 6 | As proposed |
| Diagrams | Excalidraw, loaded on demand | It needs React, so it stays in one isolated component |
| Database | H2 file in the first release, then PostgreSQL 18 | 19 was released in November 2026. Move after its first updates |
| Cache and queue | Database table and in-process cache | Redis and RabbitMQ deferred |
| Sign-in | Spring Security sessions | Keycloak deferred |
| Files | Local disk behind an interface | MinIO was archived in April 2026. SeaweedFS later |
| AI | Spring AI 2.1 behind our own interface | Matches Spring Boot 4.2 |
| Runner | Own small service. First Java only in a macOS sandbox, later containers with gVisor | Judge0 and Piston rejected for now |
| Pipeline | GitHub Actions, or Jenkins if you want the practice | One of them, not both |

## Release 1 on this architecture

Release 1 uses the modules below and leaves the rest out of sight. **No module is added or removed**, so the 20 modules stay as designed.

```mermaid
flowchart TB
  UI[Angular: only routes of released modules] --> REG[Module registry: release, dependencies, switch]
  UI --> SH
  subgraph SH[Shared services, the same for every technology]
    ROAD[Plan] ~~~ CONT[Content] ~~~ QBNK[Questions] ~~~ ASMT[Assessments]
    MOCK[Mocks] ~~~ REVN[Revision] ~~~ PROG[Progress] ~~~ ANLY[Analytics]
  end
  SH --> CODE[Coding practice]
  CODE --> EXEC[Execution engine]
  EXEC --> AD{{Runtime adapter contract}}
  AD --> J[Java: run, judge, record]
  AD -. Release 2 .-> SP[Spring projects and SQL]
  AD -. Release 3 .-> PY[Python, TypeScript, DevOps labs]
  CONT --> PK[Java content packs]
```

| Released with | Modules |
|---|---|
| 1 | IAM, PROF, ROAD, CONT, QBNK, CODE, EXEC, ASMT, MOCK, REVN, NOTE, PROG, ANLY, NOTF, ADMN, AUDT, and AI for code review only |
| 2 | LABS for SQL and Spring, story library, full mocks, authoring screens |
| 3 | SDSN, production scenarios, Angular, DevOps and Python labs, the rest of AI |
| 4 | JOBS, external sign-in, mentors, several users |

**Technology is data, not code.** Topics, questions, problems, assessments and progress carry a `technology` value. Adding Spring means adding a content pack and, only for running projects, an adapter.

## System context

```mermaid
flowchart LR
  L([Learner]) --> P[PrepDesk]
  F([Interviewer or mentor]) --> P
  A([Author and administrator]) --> P
  P -. optional .-> AI[AI provider or local model]
  P -. optional .-> M[Mail server]
  P -. optional .-> I[Identity provider]
```

## High-level architecture

```mermaid
flowchart TB
  B[Browser: Angular application] -->|HTTPS| G[Reverse proxy]
  G --> S[Static files]
  G --> A[PrepDesk application]
  A --> D[(H2 file, PostgreSQL later)]
  A --> F[(File storage)]
  A -. optional .-> X[AI provider]
  R[Runner service] -->|Leases jobs, returns results| A
  R --> C[Disposable sandboxes]
```

The runner calls the application, never the reverse. It has no database access, and the application has no access to Docker.

## Containers

This is the later layout with Docker. The first release has the same parts as ordinary processes, without the proxy and the SQL sandbox: see [17 Deployment](17-deployment.md).

```mermaid
flowchart TB
  subgraph Edge
    proxy[Caddy: TLS, static files, limits]
  end
  subgraph Application network
    app[prepdesk-app: Spring Boot]
    db[(postgres)]
    bak[backup job]
  end
  subgraph Runner host
    run[prepdesk-runner: Java service]
    sbx[Java sandbox: no network]
    sql[SQL sandbox: internal network only]
  end
  proxy --> app
  app --> db
  bak --> db
  run -->|Internal API with token| app
  run --> sbx
  run --> sql
```

## Backend modules

Arrows mean "calls the public interface of". Dotted arrows are events.

```mermaid
flowchart LR
  ROAD --> CONT
  QBNK --> CONT
  ASMT --> QBNK
  CODE --> CONT
  CODE --> EXEC
  LABS --> EXEC
  LABS --> CONT
  MOCK --> QBNK
  MOCK --> CODE
  MOCK --> SDSN
  SDSN --> CONT
  JOBS --> ROAD
  ANLY --> PROG
  AI --> CONT
  AI --> QBNK
  AI --> CODE
  QBNK -. answered .-> PROG
  CODE -. judged .-> PROG
  ASMT -. finished .-> PROG
  MOCK -. evaluated .-> PROG
  LABS -. completed .-> PROG
  PROG -. mastery changed .-> REVN
  PROG -. activity evidenced .-> ROAD
  REVN -. due .-> NOTF
```

IAM and AUDT are used by all modules and are left out of the drawing. The brief lists 18 modules. LABS and SDSN are added because it had no owner for labs, scenarios or design projects.

## Frontend

```mermaid
flowchart TB
  Shell[Shell: navigation, search, theme, timer] --> R[Lazy feature routes]
  R --> T[today]
  R --> L[learn]
  R --> P[practice]
  R --> I[interview]
  R --> G[progress]
  R --> O[personal]
  R --> AD[admin]
  T & L & P & I & G & O & AD --> UI[ui: component library]
  T & L & P & I & G & O & AD --> DA[data-access: typed API client]
  DA --> Q[Offline queue in IndexedDB]
  P --> ED[Editor adapter: Monaco or CodeMirror]
  I --> CV[Canvas wrapper: Excalidraw]
  G --> CH[Chart wrapper: ECharts]
```

State lives in signals, held by small stores for each feature. RxJS is used for streams: auto-save, live execution status and search. No global state library is planned.

## Learning progress flow

```mermaid
flowchart LR
  A[Answer, solve, mock, lab] --> E[progress_events]
  E --> T[Topic mastery]
  E --> P[Activity status in the plan]
  E --> D[Daily statistics]
  T --> R[Revision schedule]
  T --> S[Readiness score]
  D --> S
  R --> S
```

Events are the only source. Every other number can be rebuilt from them.

## Major trade-offs

| Decision | Gain | Cost |
|---|---|---|
| Modular monolith | One deployment, simple transactions | A fault can affect every module |
| Separate runner | Untrusted code stays away from data | A second service to run |
| Queue in the database | No broker, and jobs commit with submissions | Polling, and a limit of about 20 jobs a second |
| Server sessions | Immediate sign-out, no tokens in the browser | Session lookup on each request |
| Excalidraw in Angular | Mature drawing, saves months | Adds React to one lazy bundle |
| Published versions never change | History stays true | More rows and an extra join |
| Own runner | Fits Java, SQL and labs, no privileged container | Security work is ours |

## When to extract a service

Only when a measured limit or a separate team requires it. The likely order is execution (already separate), AI (slow external calls), then notifications.
