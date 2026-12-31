# 27 Milestones

Decided on 31 December 2026. This page replaces the release order in documents 20 and 25. Those documents stay as the detailed design for the later milestones. The estimates in document 20 were made for the earlier order and have to be made again before each milestone starts.

| Milestone | Content | Status |
|---|---|---|
| 1 | Java learning content, interview questions, quizzes, checklist, progress. No server | Built, see [README](../../prepdesk/README.md) |
| 2 | Java compiler, coding editor and automated test cases | Backlog |
| 3 | Spring Boot, SQL, microservices and Angular learning content | Backlog |
| 4 | Docker, Kubernetes, Jenkins and production scenarios | Backlog |
| 5 | Mock interviews, system design and AI coaching | Backlog |
| 6 | Backend services, authentication and synchronization between devices, as required | Backlog |

A milestone starts only after the one before it is complete and you approve it.

## What is ready for the later milestones

| Milestone | Already there | Open question |
|---|---|---|
| 2 | The Java runner in `prepdesk/backend/runner` with 29 tests. Successful tests of recording, autocomplete and Monaco. One problem with 30 tests in `prepdesk/content/problems` | A browser cannot run Java by itself. This milestone needs a small local program, even without accounts and a database |
| 3 | Format and checker for content, which work for any topic. Checklist days 12 to 35 and 53 | Code that needs Spring or a database cannot be checked with the JDK alone |
| 4 | The 12 scenarios of the checklist, days 36 to 46 | – |
| 5 | Designs in documents 02, 09 and 15 | Cost of AI calls |
| 6 | Architecture, security and API design in documents 10 to 17 | Whether synchronization is needed at all. Export and import already move progress between devices |

## What changed in the design

| Earlier plan | Milestone 1 |
|---|---|
| Angular, Spring Boot, H2 | React, TypeScript and Vite, without a server |
| Sign-in | None. The app stores data only in the browser that opens it |
| Progress in a database | Local storage, with export and import as a file |
| 42-day Java roadmap | Days 1 to 11 of the original checklist in their original order and wording, then design patterns and modern Java |
