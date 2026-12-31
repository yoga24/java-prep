# 17 Deployment architecture

## First release: Java only, without Docker

```mermaid
flowchart LR
  U[Your browser] -->|localhost only| A[Application: one Java process, serves the pages]
  A --> D[(H2 database file)]
  A --> R[Runner module]
  R --> S[One sandboxed Java process for each run]
  A --> B[Encrypted backups]
```

| Part | Needs | On your Mac now |
|---|---|---|
| Application and runner | JDK 25 | Installed |
| Build | Maven, Node.js | Installed |
| Database | H2, a Java library of 2.7 MB | Downloaded with the build, nothing to install |

PostgreSQL is left out by your decision: see ADR-20 in [23 Architecture decisions](23-architecture-decisions.md).

The application listens only on this computer. No proxy is needed until another device must reach it.

## Later: one Mac with Docker

```mermaid
flowchart TB
  U[Your browser] -->|https://localhost| P
  subgraph Mac
    subgraph DD[Docker Desktop virtual machine]
      P[Caddy] --> A[Application]
      A --> D[(PostgreSQL)]
      K[Backup job] --> D
    end
    subgraph VM[Runner virtual machine: mode B]
      R[Runner] --> S[Sandboxes with gVisor]
    end
    R -->|Internal API| A
    K --> F[Encrypted backups folder]
  end
  F -. copy .-> E[External disk or cloud folder]
```

| Service | Memory | Notes |
|---|---|---|
| Caddy | 64 MB | TLS, compression, static files |
| Application | 1 GB | Java 25, heap 640 MB |
| PostgreSQL 18 | 768 MB | Data in a named volume |
| Runner | 384 MB | Outside the application network |
| Sandboxes | Up to 2 GB | Two at once |
| Monitoring (optional profile) | 1 GB | Prometheus, Grafana, Loki |

About 4.2 GB without monitoring, before the overhead of the virtual machines. These are budgets, not measurements.

## Environments

| Environment | Purpose | Data |
|---|---|---|
| Development | Daily work, services started locally | Generated samples |
| Test | In the pipeline, new for each run | Generated samples |
| Personal | Your real use | Real. Never used for development |

## Pipeline

```mermaid
flowchart LR
  A[Commit] --> B[Build and unit tests]
  B --> C[Module and integration tests]
  C --> D[Scans: secrets, dependencies, images]
  D --> E[Browser and accessibility tests]
  E --> F[Sandbox tests]
  F --> G[Images with version and digest]
  G --> H{Manual approval}
  H --> I[Backup]
  I --> J[Upgrade and migrate]
  J --> K[Smoke test]
  K -->|Failed| L[Previous image, or restore]
```

GitHub Actions is suggested because there is no server to run. Jenkins is reasonable if you want hands-on practice for week 6, since the steps are the same.

## Configuration and secrets

- Settings come from environment variables, with safe defaults that are documented.
- Secrets are files: database password, runner token, encryption key for AI keys, backup key.
- The application refuses to start with a default secret.
- **The backup key must also be stored away from this machine.** Without it, backups cannot be opened.

## Database changes

Flyway runs at startup. Each change must work with the previous application version, so returning to the old image is safe. Removals wait one release.

## Backup and restore

| Item | Rule |
|---|---|
| Contents | Database, files, configuration without secrets |
| Schedule | Daily at 02:00, or at the next start if the Mac was asleep |
| Kept | 14 daily, 8 weekly |
| Protection | Encrypted, with a checksum |
| Second copy | Another disk or location. The health page warns when there is none |
| Restore test | Monthly into a temporary database, with row counts compared |

## Observability

| Level | Tools |
|---|---|
| Always | Actuator health, structured logs with trace identifiers, the health page |
| Optional profile | OpenTelemetry, Prometheus, Grafana, Loki |

**Main measures:** request time and errors, queue wait, verdict counts, infrastructure errors, leftover containers, database connections, backup age, AI cost.

## Growth path

```mermaid
flowchart LR
  A[Stage 1: one Mac] --> B[Stage 2: one server and one runner server]
  B --> C[Stage 3: two application instances, Redis, SeaweedFS, managed PostgreSQL]
  C --> D[Stage 4: Kubernetes, runner pool]
```

| Move to | When |
|---|---|
| Stage 2 | Someone outside your home needs access |
| Stage 3 | More than about 200 active users, or upgrades without downtime are needed |
| Stage 4 | More than 5 runner servers, or a team that already runs Kubernetes |
