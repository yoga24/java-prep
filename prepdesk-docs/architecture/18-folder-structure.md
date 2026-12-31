# 18 Recommended project structure

> **Milestone 1** uses only `web/` (the app) and `content/java/` (the lessons). See the [README](../../prepdesk/README.md). The structure below is the design for later milestones.

The full target. So far only `backend/runner` and part of `content` exist, and there is no Git repository. In the first release the runner is a module inside the application, not a separate process.

```text
prepdesk/
├── backend/
│   ├── pom.xml                     parent, versions
│   ├── app/                        main application
│   │   └── src/main/java/com/prepdesk/
│   │       ├── iam/  prof/  road/  cont/  qbnk/
│   │       ├── code/ exec/  labs/  asmt/  mock/
│   │       ├── sdsn/ ai/    revn/  note/  prog/
│   │       ├── anly/ notf/  jobs/  admn/  audt/
│   │       └── shared/             identifiers, time, errors only
│   ├── runner/                     separate deployable
│   └── runner-protocol/            shared messages, no other code
├── frontend/
│   └── src/app/
│       ├── shell/
│       ├── features/               today learn practice interview progress personal admin
│       ├── ui/                     component library
│       ├── data-access/            generated API client, offline queue
│       └── wrappers/               editor, canvas, charts
├── content/
│   ├── schema/                     format definition
│   ├── roadmaps/                   the 8-week checklist
│   ├── topics/  questions/  problems/  scenarios/  designs/
├── sandbox-images/
│   ├── java/  postgres/  mysql/  python/
├── deploy/
│   ├── compose/  caddy/  monitoring/
├── tests/
│   ├── end-to-end/  sandbox-security/  load/
└── docs/                           this package
```

| Choice | Reason |
|---|---|
| One repository | One developer, and changes often cross front and back |
| One Maven module for the application | Spring Modulith checks the borders between packages. Separate builds would add work without more safety |
| Runner separate | Different trust and release. Shares only messages |
| Content in files | Reviewable, versioned and portable. Imported by CONT-09 |
| Small `shared` package | A large one becomes a hidden module |

**Names:** tables and columns in snake case, packages by module code, Angular files by feature. Migrations are named `V<number>__<module>_<change>.sql`.

## Release 1

Only these parts are created: `backend/app`, `backend/runner`, `frontend`, `content` and `tests`. Folders for later modules are added with their release, not as empty placeholders.

## Content pack format

Each topic is a folder with `topic.yaml` (metadata and prerequisites) and one Markdown file per section, such as `05-internal-working.md`. Problems have `problem.yaml`, `statement.md`, `tests/` and `solutions/`. **Hidden tests must not be published with an open repository.** Keep them in a private pack.

Every pack names its module, technology and required application version, for example `module: java`. A pack for a module that is not released is refused with a clear message. Problems also have `approaches/`, `wrong/` and `edge-cases.yaml`, which CONT-11 needs for validation.
