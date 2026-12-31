# PrepDesk: product and architecture package

Planning documents and static mockups for an interview preparation platform. **Milestone 1 is built:** a Java learning app without a server, in [prepdesk](../prepdesk/README.md). The [milestones](delivery/27-milestones.md) decide the order of everything else. The other documents describe the full product and are the design for later milestones.

## Read first

1. [Milestones](delivery/27-milestones.md): what is built and what comes next
1. [Earlier Release 1 scope](product/25-mvp-scope.md): your Java request, feature by feature
2. [Java roadmap and content plan](product/26-java-roadmap.md): 42 days, question bank, validation rules
3. [Screen mockups](mockups/index.html): open in a browser
4. [Phased roadmap](delivery/20-phased-roadmap.md): milestones, effort and later releases
5. [Architecture](architecture/10-hld.md) and [decisions](architecture/23-architecture-decisions.md), especially 21 to 25

## All deliverables

| # | Document |
|---|---|
| 01 | [Product requirements document](product/01-prd.md) |
| 02 | [Feature inventory](product/02-feature-inventory.md) |
| 03 | [Functional requirements](product/03-functional-requirements.md) |
| 04 | [Non-functional requirements](product/04-non-functional-requirements.md) |
| 05 | [Roles and permissions](product/05-roles-and-permissions.md) |
| 06 | [User journeys](product/06-user-journeys.md) |
| 07 | [Sitemap](product/07-sitemap.md) |
| 08 | [Design system](design/08-design-system.md) |
| 09 | [Screen specifications](design/09-screen-specifications.md) and [mockups](mockups/index.html) |
| 10 | [High-level architecture](architecture/10-hld.md) |
| 11 | [Low-level architecture](architecture/11-lld.md) |
| 12 | [Database design and ER diagram](architecture/12-database-design.md) |
| 13 | [API inventory](architecture/13-api-inventory.md) |
| 14 | [Code execution](architecture/14-code-execution.md) |
| 15 | [AI integration](architecture/15-ai-integration.md) |
| 16 | [Security and threat model](architecture/16-security.md) |
| 17 | [Deployment](architecture/17-deployment.md) |
| 18 | [Folder structure](architecture/18-folder-structure.md) |
| 19 | [Dependency matrix](delivery/19-dependency-matrix.md) |
| 20 | [Phased roadmap](delivery/20-phased-roadmap.md) |
| 21 | [Testing strategy](delivery/21-testing-strategy.md) |
| 22 | [Cost estimates](delivery/22-cost-estimates.md) |
| 23 | [Architecture decisions](architecture/23-architecture-decisions.md) |
| 24 | [Risk assessment](delivery/24-risk-assessment.md) |
| 25 | [Release 1 scope](product/25-mvp-scope.md) |
| 26 | [Java roadmap and content plan](product/26-java-roadmap.md) |
| 27 | [Milestones](delivery/27-milestones.md) |
| – | [Checklist source text](reference/checklist-source.md), [requirements review](reference/requirements-review.md), [Java sandbox test](reference/java-sandbox-test.md) |

## Where each section of the brief is covered

| Section | Documents | Section | Documents |
|---|---|---|---|
| 1 Vision | 01 | 14 Analytics, readiness | 02 ANLY, 03 Annex B and C |
| 2 Roadmap | 02 ROAD, 03 Annex A, checklist | 15 Gamification | 02 ANLY-05, ANLY-06 |
| 3 Dashboard | 02 PROG-04, S04 | 16 Job tracker | 02 JOBS, S26 |
| 4 Topic learning | 02 CONT, S07, S08 | 17 Administration | 02 ADMN, CONT-08, AUDT |
| 5 Coding | 02 CODE, EXEC, S09 to S12 | 18 Design | 08 |
| 6 Labs | 02 LABS, S13, S14 | 19 Mockups | 09, mockups |
| 7 Simulator | 02 LABS-04, 03 Annex D, S15 | 20 Technology | 10, 23 |
| 8 Question bank | 02 QBNK, S16 | 21 Architecture | 10, 11 |
| 9 Mock interviews | 02 MOCK, S17 to S19 | 22 Execution security | 14, 16 |
| 10 System design | 02 SDSN, S20 | 23 Database | 12 |
| 11 AI coach | 02 AI, 15, S21 | 24 Quality | 04 |
| 12 Revision | 02 REVN, 11, S22 | 25 Phases | 20 |
| 13 Notes | 02 NOTE, S23 | 26 and 27 Deliverables | This page, requirements review |

## The 14 requested diagrams

| Diagram | Where | Diagram | Where |
|---|---|---|---|
| System context | 10 | AI integration | 15 |
| High-level | 10 | Authentication flow | 16 |
| Containers | 10 | Deployment | 17 |
| Backend modules | 10 | Learning progress flow | 10 |
| Frontend | 10 | Submission sequence | 11 |
| Database | 12 | Mock interview sequence | 11 |
| Code execution | 14 | Revision sequence | 11 |

## What is not certain

- Performance figures are targets. Effort, cost and content hours are estimates.
- Java execution was [tested on this Mac](reference/java-sandbox-test.md) without Docker. gVisor and SQL containers have not been tested.
- Some versions and licences could not be confirmed. They are marked in document 23.
- Recording runs and autocomplete [work in a test](reference/recording-autocomplete-test.md) on this Mac. Autocomplete also works inside the Monaco editor. Safari, Firefox and the finished screens are not tested.
- Readiness weights and thresholds are proposals without real interview data.
- Mockups were checked for overflow and text contrast, not with real users or a screen reader.

## Decisions needed from you

None for milestone 1. Before milestone 2: a browser cannot run Java, so the compiler needs a small program on your Mac. The [milestones](delivery/27-milestones.md) list the open question of each step.
