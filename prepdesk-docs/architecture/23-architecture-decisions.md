# 23 Architecture decision records

ADR-19 is **accepted**, and so is leaving out PostgreSQL in ADR-20. The others are **proposed** until you approve them. Facts were checked on 31 December 2026 on the linked pages. Items marked *unconfirmed* could not be settled and must be checked before use.

## ADR-01 Modular monolith

**Decision:** one Spring Boot application, with borders checked by Spring Modulith, and a separate runner.
**Alternatives:** microservices (too much to operate for one person), an unstructured monolith (hard to split later).
**Consequences:** simple transactions and deployment. Discipline is enforced by tests.

## ADR-02 Java 25 and Spring Boot 4.2

**Facts:** Boot 4.2.1 is the current release and supports Java 17 to 27 ([requirements](https://docs.spring.io/spring-boot/system-requirements.html)). Free support ends on 31 December 2026 for 4.0, 31 July 2027 for 4.1 and 31 December 2027 for 4.2 ([endoflife.date](https://endoflife.date/spring-boot)). Temurin 25 has updates until September 2033 ([endoflife.date](https://endoflife.date/eclipse-temurin)).
**Decision:** Boot 4.2.x on Temurin 25. Not Java 27, which is a short-term release.
**Consequences:** plan a Boot upgrade every 6 to 12 months.

## ADR-03 Angular 22 with Angular Material

**Facts:** Angular 22 is the active version, with long-term support until June 2028 ([releases](https://angular.dev/reference/releases)). The PrimeNG repository says it is no longer under active development and gets security fixes only. Existing MIT versions remain MIT, and new work continues in PrimeUI ([repository](https://github.com/primefaces/primeng)). Licence terms of the new product are *unconfirmed*. Angular Material is MIT and follows Angular's release policy ([repository](https://github.com/angular/components)).
**Decision:** Angular Material and CDK with our own theme.
**Consequences:** dense tables and split panels need more of our own work.

## ADR-04 PostgreSQL 18

**Facts:** 18 is supported until November 2030. Version 19 came out in November 2026 ([endoflife.date](https://endoflife.date/postgresql)).
**Decision:** 18 now, and 19 after two or three updates. Full-text search in PostgreSQL covers search for the first phases.
**Sandbox:** MySQL 8.4 LTS, supported until April 2029 ([endoflife.date](https://endoflife.date/mysql)).

## ADR-05 Queue in the database, no RabbitMQ yet

**Decision:** a jobs table read with `SKIP LOCKED`.
**Alternatives:** RabbitMQ. It is a sound product, but each release line has a short free support period ([endoflife.date](https://endoflife.date/rabbitmq)), so it adds regular upgrades.
**Consequences:** the submission and its job commit together. Learning RabbitMQ is a good reason to study it in a lab, not to depend on it here.

## ADR-06 No Redis yet

**Facts:** Redis 8 is offered under RSALv2, SSPLv1 or AGPLv3 ([licences](https://redis.io/legal/licenses/)). Valkey is BSD-3-Clause ([repository](https://github.com/valkey-io/valkey)).
**Decision:** in-process cache with one instance. With two or more, prefer Valkey.

## ADR-07 Built-in sign-in, ready for OpenID Connect

**Facts:** Keycloak is Apache-2.0 ([repository](https://github.com/keycloak/keycloak)).
**Decision:** Spring Security with server sessions. Keycloak when a second identity source or many users appear.
**Consequences:** we own password handling, which is limited to standard library functions. The `user_identities` table is there from the start.

## ADR-08 Own runner instead of Judge0 or Piston

**Facts:** Judge0 is GPL-3.0, its last release is from April 2024, and its Compose file uses privileged containers ([repository](https://github.com/judge0/judge0)). Piston is MIT and documents a privileged install. Its public service closed to general use in February 2026 ([repository](https://github.com/engineer-man/piston)). Newer Java versions are *unconfirmed* for both.
**Decision:** a small runner. See [14 Code execution](14-code-execution.md).
**Consequences:** 4 to 6 weeks of work, and responsibility for security.

## ADR-09 gVisor for sandboxes

**Facts:** supports ARM64 and x86-64 on Linux 5.9 or later ([install](https://gvisor.dev/docs/user_guide/install/)). Java is among its tested runtimes ([compatibility](https://gvisor.dev/docs/user_guide/compatibility/)). Nothing is said about macOS, PostgreSQL or MySQL.
**Decision:** gVisor in a separate Linux virtual machine.
**Alternatives:** Firecracker (stronger, but harder to run on a Mac), plain containers (single trusted user only).
**First step:** a two-day test before other runner work.

## ADR-10 Two code editors

**Facts:** Monaco is MIT and states that mobile browsers are not supported ([repository](https://github.com/microsoft/monaco-editor)).
**Decision:** Monaco on desktop, CodeMirror 6 on touch devices, behind one adapter. Monaco 0.58.0 [worked with Java autocomplete](../reference/recording-autocomplete-test.md) in a Chromium browser. CodeMirror's licence and current version are *unconfirmed* here.
**Consequences:** two themes and two test sets. Phones get light editing only.

## ADR-11 Excalidraw for design work

**Facts:** MIT, needs React ([repository](https://github.com/excalidraw/excalidraw)). tldraw needs a licence key in production ([repository](https://github.com/tldraw/tldraw)). AntV X6 is MIT ([repository](https://github.com/antvis/X6)). maxGraph is Apache-2.0 and still under active development ([repository](https://github.com/maxGraph/maxGraph)).
**Decision:** Excalidraw in one lazy component, because freehand drawing, libraries and image export are built in.
**Alternative:** X6, if structured connectors matter more than sketching. The scene is stored as data with a text outline, so a change is possible.

## ADR-12 Files on local disk, not MinIO

**Facts:** the MinIO repository was archived on 25 April 2026 ([repository](https://github.com/minio/minio)). SeaweedFS is Apache-2.0 and active ([repository](https://github.com/seaweedfs/seaweedfs)). Garage's licence is *unconfirmed* here.
**Decision:** local disk behind a `FileStore` interface. SeaweedFS or a hosted S3 service later.

## ADR-13 Spring AI behind our own gateway

**Facts:** Spring AI 2.1 is Apache-2.0 and pairs with Boot 4.2 ([repository](https://github.com/spring-projects/spring-ai)).
**Decision:** use it inside the gateway only.
**Consequences:** its version is tied to Boot, so both are upgraded together.

## ADR-14 Published versions never change

**Decision:** attempts refer to exact versions. See [12 Database design](12-database-design.md).
**Consequences:** history stays true. Corrections need a new version.

## ADR-15 Progress from events

**Decision:** an append-only evidence table, with statistics that can be rebuilt.
**Alternative:** counters updated in place, which cannot be explained or repaired.
**Consequences:** rule changes can be applied to old data. This is not full event sourcing: other tables are ordinary.

## ADR-16 Fixed intervals first, adaptive later

**Decision:** 1, 3, 7, 14 and 30 days, then the ease rules in document 11.
**Alternative:** FSRS. Its Java version is a binding to a Rust library ([project](https://github.com/open-spaced-repetition)), which adds native files. Reconsider when there is enough review history.

## ADR-17 Docker Compose, not Kubernetes

**Decision:** Compose until more than one server is needed. Kubernetes is taught in the labs, not used to host one user.

## ADR-18 Content as files

**Decision:** packs in version control, imported into the database.
**Consequences:** content can be written before the authoring screens exist, and it can be compared, reviewed and backed up.

## ADR-19 First release runs only Java, without Docker

**Status:** accepted, 31 December 2026, your decision.
**Decision:** run each program as a separate Java process inside macOS `sandbox-exec`. SQL execution and other advanced features come later.
**Facts:** in the [test](../reference/java-sandbox-test.md), network, personal files, writing and starting programs were blocked, and 200 of 200 runs gave the right result. Apple marks the tool as deprecated.
**Changes:** ADR-08 still holds. ADR-09 and ADR-17 apply from the first container-based feature.
**Consequences:** nothing extra to install for the runner, and faster starts. Only your own code may run, and only on a Mac. The gVisor test must still be done before Release 2 runs SQL.

## ADR-20 First release without PostgreSQL

**Status:** leaving out PostgreSQL is accepted, 31 December 2026, your decision. H2 as the replacement is **proposed**.
**Decision:** store data in one file on your Mac with H2, a database written in Java that runs inside the application. This replaces ADR-04 for the first release.
**Facts:** H2 2.6.260 is a single 2.7 MB library from Maven Central. Nothing is installed on the Mac.
**Options:** plain files need no download, but saving several related changes safely would have to be written by hand.
**Consequences:** simple backups and nothing to start. Search is basic, only one application can use the file, and the runner is part of the application instead of a separate process. SQL is kept to common features, so that moving to PostgreSQL later stays possible. That move needs its own tests, and is required before several people use PrepDesk.

## ADR-21 Java is the first release

**Status:** accepted, 31 December 2026, your decision.
**Decision:** Release 1 is a complete Java preparation. Spring Boot and SQL follow in Release 2, microservices, DevOps, system design, Angular and Python in Release 3, and several users in Release 4.
**Consequences:** one subject is finished before the next begins. The 8-week checklist cannot be followed in full until Release 3.

## ADR-22 A module registry decides what exists

**Status:** proposed.
**Decision:** each module has a release, dependencies and a switch. The server refuses modules that are off, and the browser builds its navigation from the same list.
**Options:** hiding menu entries only is simpler, but leaves reachable pages and unfinished APIs.
**Consequences:** later modules need no change to the shell. Every module needs a test in both states.

## ADR-23 One adapter contract for all runtimes

**Status:** proposed.
**Decision:** Java is the first adapter behind a contract for prepare, compile, run, judge and trace.
**Options:** calling the Java runner directly saves about 10 to 15 hours now and costs a redesign when SQL arrives.
**Consequences:** the contract may need changes when the second adapter shows what was missed.

## ADR-24 Dry runs replay a real run

**Status:** proposed. [Tested on 31 December 2026](../reference/recording-autocomplete-test.md): it works.
**Decision:** record lines and variables by changing class files inside the runner, using the JDK's Class-File API.
**Options:** a debugger connection needs a socket, which the sandbox blocks. Written animations are easier but would be simulated, and would not work for the learner's code.
**Consequences:** honest and reusable, with small limits: threads run with different timing, and very long methods are not recorded.

## ADR-25 Autocomplete from the JDK's compiler

**Status:** proposed. [Tested on 31 December 2026](../reference/recording-autocomplete-test.md): it works.
**Decision:** a local service based on the JDK's compiler, which only analyzes and never runs the code. Annotation processing stays off.
**Options:** Eclipse JDT Language Server is more complete and heavier. A fixed word list is easy but ignores types.
**Consequences:** nothing extra to download. Suggestions are simpler than in a full IDE, which the settings page says. One compiler option is not documented, so the test positions must run on every JDK update. Memory: about 350 MB.

## ADR-26 Milestone 1 has no server

**Status:** accepted, 31 December 2026, your decision.
**Decision:** the first milestone is a React app built with Vite and TypeScript. Content is Markdown and JSON in files. Progress is saved in the local storage of the browser. This postpones ADR-20 to ADR-25 and replaces Angular for the new app.
**Facts:** five libraries are used at run time or for the build besides React itself: Marked, highlight.js, Vite with its React plugin, and TypeScript. The build is one HTML file that opens without a server.
**Options:** the earlier plan with Spring Boot and Angular. It was stopped before anything was downloaded.
**Consequences:** nothing to install or start for reading. Progress belongs to one browser, so the app offers export and import. Code can be copied but not run, until milestone 2.
