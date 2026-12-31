# 13 API endpoint inventory

218 endpoints. All paths start with `/api/v1`, except `/internal`, which only the runner can reach.

## Conventions

- JSON, with times in ISO 8601 and UTC. Errors use RFC 9457 with a `traceId`.
- Lists use cursors: `?limit=50&after=...`, at most 100.
- Creating something that must not repeat needs an `Idempotency-Key` header: answers, submissions, reviews, evidence.
- Editable documents return an `ETag`. Saving needs `If-Match`, and a conflict returns 409 with the current version.
- Slow work returns 202 with a link to its status.
- "Owner" means the signed-in user sees only their own records. Anything else returns 404.
- "Limited" endpoints have a stricter rate limit and return 429 with `Retry-After`.
- The specification will be generated from the code with OpenAPI, and the typed Angular client from that. A breaking change needs `/api/v2`.

## Identity and Access

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/setup/status` | Whether first setup is open | Public | IAM-02 |
| POST | `/setup` | Create the administrator | Public, once | IAM-02 |
| GET | `/auth/csrf` | CSRF token | Public | IAM-01 |
| POST | `/auth/sign-in` | Start a session | Public, limited | IAM-01 |
| POST | `/auth/sign-out` | End the session | User | IAM-01 |
| POST | `/auth/register` | Create an account from an invite or open sign-up | Public, limited | IAM-02 |
| POST | `/auth/password/forgot` | Request a reset | Public, limited | IAM-03 |
| POST | `/auth/password/reset` | Set a new password | Public, token | IAM-03 |
| GET | `/auth/oidc/{provider}` | Start external sign-in | Public | IAM-05 |
| GET | `/me` | User and roles | User | IAM-04 |
| GET | `/modules` | Released modules, for navigation | User | ADMN-03 |
| GET | `/me/sessions` | Active sessions | User | IAM-06 |
| DELETE | `/me/sessions/{id}` | End a session | Owner | IAM-06 |

## User Profile

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/me/profile` | Profile | Owner | PROF-02 |
| PATCH | `/me/profile` | Change profile | Owner | PROF-02 |
| PATCH | `/me/preferences` | Change preferences | Owner | PROF-02 |
| PUT | `/me/onboarding` | Save a step | Owner | PROF-01 |
| POST | `/me/exports` | Start an export | Owner | PROF-03 |
| GET | `/me/exports/{id}` | Export status and file | Owner | PROF-03 |
| POST | `/me/deletion` | Request deletion | Owner, password | PROF-03 |
| DELETE | `/me/deletion` | Cancel deletion | Owner | PROF-03 |

## Learning Roadmap

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/roadmaps` | List templates | User | ROAD-08 |
| GET | `/roadmaps/{id}` | Weeks, days and activities of released modules | User | ROAD-01, ROAD-11 |
| POST | `/roadmaps` | Create or copy | User | ROAD-08 |
| PUT | `/roadmaps/{id}` | Change own roadmap | Owner | ROAD-08 |
| POST | `/plans/preview` | Preview a plan before saving | User | ROAD-02, ROAD-05 |
| POST | `/plans` | Create a plan | User | ROAD-02 |
| GET | `/plans` | My plans | Owner | ROAD-09 |
| GET | `/plans/{id}` | Plan with progress | Owner | ROAD-01 |
| PATCH | `/plans/{id}` | Change date, time or primary | Owner | ROAD-05, ROAD-09 |
| GET | `/plans/{id}/days/{day}` | Daily checklist | Owner | ROAD-03 |
| PATCH | `/plan-activities/{id}` | Status, note or skip | Owner | ROAD-03, ROAD-06 |
| POST | `/plans/{id}/reschedule/preview` | Proposed changes | Owner | ROAD-04 |
| POST | `/plans/{id}/reschedule` | Apply changes | Owner | ROAD-04 |
| POST | `/plan-changes/{id}/undo` | Undo within 24 hours | Owner | ROAD-04 |
| PUT | `/plans/{id}/weeks/{week}/review` | Weekly review | Owner | ROAD-07 |
| GET | `/plans/{id}/export` | Export JSON or CSV | Owner | ROAD-10 |
| POST | `/plans/import` | Check or import a plan | User | ROAD-10 |

## Content Management

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/technologies` | List | User | CONT-01 |
| GET | `/topics` | Filter topics | User | CONT-01 |
| GET | `/topics/{slug}` | Published topic and section list | User | CONT-02 |
| GET | `/topics/{slug}/sections/{code}` | One section, by mode | User | CONT-02, CONT-03 |
| GET | `/topics/{slug}/visual` | Visualization steps | User | CONT-05 |
| GET | `/search` | Search everything | User | CONT-06 |
| GET | `/offline/packs/{topic}` | Download for offline use | User | CONT-10 |
| POST | `/content/packs/validate` | Check a pack, including solutions and tests | Admin | CONT-09, CONT-11 |
| GET | `/content/validations/{problem}` | Latest proof for a problem | Admin | CONT-11 |
| POST | `/content/packs` | Import a pack | Admin | CONT-09 |
| GET | `/content/packs/export` | Export content | Admin | CONT-09 |
| GET | `/content/drafts` | Drafts and reviews | Author | CONT-08 |
| POST | `/content/{type}/{id}/versions` | Start a draft | Author | CONT-08 |
| PUT | `/content/versions/{id}` | Save a draft | Author, own | CONT-08 |
| POST | `/content/versions/{id}/review` | Submit, approve or request changes | Author or reviewer | CONT-08 |
| POST | `/content/versions/{id}/publish` | Publish | Reviewer | CONT-08 |
| GET | `/content/versions/{id}/compare` | Compare two versions | Author | CONT-08 |

## Notes and Bookmarks

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/annotations` | By topic | Owner | CONT-04 |
| POST | `/annotations` | Create | Owner | CONT-04 |
| PATCH | `/annotations/{id}` | Change | Owner | CONT-04 |
| DELETE | `/annotations/{id}` | Delete | Owner | CONT-04 |
| GET | `/bookmarks` | List | Owner | CONT-07 |
| PUT | `/bookmarks` | Add | Owner | CONT-07 |
| DELETE | `/bookmarks/{id}` | Remove | Owner | CONT-07 |
| GET | `/notes` | List and filter | Owner | NOTE-01, NOTE-02 |
| POST | `/notes` | Create | Owner | NOTE-01 |
| GET | `/notes/{id}` | Read | Owner | NOTE-01 |
| PUT | `/notes/{id}` | Save with version check | Owner | NOTE-01 |
| DELETE | `/notes/{id}` | Move to trash | Owner | NOTE-02 |
| GET | `/notes/{id}/versions` | Earlier versions | Owner | NOTE-03 |
| POST | `/notes/{id}/restore` | Restore a version | Owner | NOTE-03 |
| POST | `/notes/{id}/export` | PDF or Markdown | Owner | NOTE-03 |
| GET | `/note-folders` | Folder tree | Owner | NOTE-02 |
| POST | `/note-folders` | Create a folder | Owner | NOTE-02 |
| GET | `/stories` | Stories with completeness | Owner | NOTE-04 |
| PUT | `/stories/{id}` | Save a story | Owner | NOTE-04 |
| POST | `/stories/{id}/rehearsals` | Record a rehearsal | Owner | NOTE-04 |
| POST | `/files` | Upload | User | NOTE-01 |
| GET | `/files/{id}` | Download | Owner | NOTE-01 |

## Question Bank

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/questions` | Filter, without answers | User | QBNK-01 |
| GET | `/questions/{id}` | Prompt and options | User | QBNK-01 |
| POST | `/questions/{id}/answers` | Submit, returns the model answer | User | QBNK-02 |
| POST | `/questions/{id}/reveal` | Reveal, recorded as assisted | User | QBNK-02 |
| PATCH | `/answers/{id}` | Self-rating | Owner | QBNK-02 |
| GET | `/questions/{id}/answers` | My history | Owner | QBNK-04 |
| POST | `/answers/{id}/recording` | Optional recording | Owner | QBNK-05 |

## Coding Practice

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/problems` | Library with my status | User | CODE-01 |
| GET | `/problems/random` | Random within filters | User | CODE-01 |
| GET | `/problems/{slug}` | Statement, files and visible tests | User | CODE-02, CODE-19 |
| POST | `/problems/{slug}/traces` | Record a dry run of my code or an approach | User, limited | CODE-15, EXEC-08 |
| GET | `/traces/{id}` | Steps for the dry run and drawing | Owner | CODE-15, CODE-16 |
| PUT | `/submissions/{id}/complexity` | Save my estimate and get the explained answer | Owner | CODE-17 |
| POST | `/code/completions` | Suggestions at the cursor | User, limited | CODE-18 |
| GET | `/problems/{slug}/hints/{n}` | Next hint, recorded | User | CODE-07 |
| POST | `/problems/{slug}/editorial` | Open solutions, recorded | User | CODE-07, CODE-10 |
| GET | `/problems/{slug}/draft` | Latest draft | Owner | CODE-04 |
| PUT | `/problems/{slug}/draft` | Save with version check | Owner | CODE-04 |
| GET | `/problems/{slug}/draft/versions` | Earlier drafts | Owner | CODE-04 |
| POST | `/code/format` | Format code | User, limited | CODE-03 |
| POST | `/runs` | Run on samples or own input | User, limited | CODE-05 |
| POST | `/submissions` | Submit, with client key | User, limited | CODE-05 |
| GET | `/submissions/{id}` | Status and result | Owner | CODE-06 |
| GET | `/submissions/{id}/events` | Live status stream | Owner | CODE-05 |
| POST | `/submissions/{id}/cancel` | Stop | Owner | CODE-05 |
| GET | `/problems/{slug}/submissions` | History | Owner | CODE-08 |
| GET | `/submissions/compare` | Compare two | Owner | CODE-08 |
| PUT | `/problems/{slug}/tests` | My test cases | Owner | CODE-09 |
| GET | `/problems/recommended` | Suggestions with reasons | User | CODE-12 |
| GET | `/me/solutions/archive` | Download my code | Owner | CODE-14 |

## Code Execution

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/runtimes` | Installed versions, limits and what each supports | User | EXEC-02, EXEC-06, EXEC-07 |
| POST | `/internal/runner/lease` | Lease the next job | Runner token | EXEC-01 |
| POST | `/internal/runner/jobs/{id}/heartbeat` | Renew the lease | Runner token | EXEC-01 |
| POST | `/internal/runner/jobs/{id}/result` | Return the result | Runner token | EXEC-01 |

## Labs and Production Scenarios

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/labs` | Catalogue | User | LABS-06 |
| POST | `/lab-sessions` | Start or resume | User | LABS-01, LABS-06 |
| GET | `/lab-sessions/{id}` | State | Owner | LABS-06 |
| POST | `/lab-sessions/{id}/check` | Run the checks | Owner, limited | LABS-06, LABS-07, LABS-08 |
| POST | `/lab-sessions/{id}/reset` | Reset | Owner | LABS-01, LABS-06 |
| POST | `/lab-sessions/{id}/queries` | Run SQL | Owner, limited | LABS-01 |
| POST | `/lab-sessions/{id}/plans` | Query plan | Owner, limited | LABS-02 |
| POST | `/lab-sessions/{id}/connections/{n}/step` | Step in the lock lab | Owner, limited | LABS-03 |
| GET | `/sql/saved-queries` | Saved queries | Owner | LABS-01 |
| PUT | `/sql/saved-queries/{id}` | Save a query | Owner | LABS-01 |
| GET | `/scenarios` | Catalogue | User | LABS-04 |
| POST | `/scenarios/{id}/attempts` | Start | User | LABS-04 |
| POST | `/scenario-attempts/{id}/steps` | Open evidence or choose | Owner | LABS-04 |
| POST | `/scenario-attempts/{id}/diagnosis` | State a diagnosis, returns the cause | Owner | LABS-04 |
| POST | `/scenario-attempts/{id}/story` | Save as a simulated story | Owner | LABS-05 |

## Assessments

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/assessments` | List | User | ASMT-01 |
| POST | `/assessments` | Build | User | ASMT-02 |
| POST | `/assessments/{id}/attempts` | Start | User | ASMT-01, CODE-13 |
| PUT | `/attempts/{id}/answers/{position}` | Save an answer | Owner | ASMT-01 |
| POST | `/attempts/{id}/finish` | Finish and score | Owner | ASMT-01 |
| GET | `/attempts/{id}` | Review | Owner | ASMT-01 |

## Mock Interviews

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| POST | `/interviews` | Create | User | MOCK-01, MOCK-02 |
| GET | `/interviews` | History | Owner | MOCK-02 |
| GET | `/interviews/{id}` | Candidate view | Owner | MOCK-01, MOCK-03 |
| GET | `/interviews/{id}/guide` | Interviewer view | Invited interviewer | MOCK-05, MOCK-06 |
| POST | `/interviews/{id}/start` | Start the clock | Owner | MOCK-01 |
| PUT | `/interviews/{id}/responses/{position}` | Save an answer | Owner | MOCK-01 |
| POST | `/interviews/{id}/finish` | Finish | Owner | MOCK-01 |
| PUT | `/interviews/{id}/feedback` | Ratings and notes | Owner or interviewer | MOCK-04 |
| GET | `/interviews/{id}/report` | Report | Owner | MOCK-04 |
| POST | `/interviews/{id}/pack` | Printable papers | Owner | MOCK-05 |
| POST | `/interviews/{id}/invites` | Invite an interviewer | Owner | MOCK-06 |
| POST | `/interviews/{id}/repeat` | New session from weak answers | Owner | MOCK-08 |
| GET | `/interviews/{id}/live` | Shared session (WebSocket) | Participants | MOCK-06 |
| POST | `/interviews/{id}/responses/{position}/recording` | Upload voice | Owner | MOCK-07 |

## System Design

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/design-exercises` | List | User | SDSN-03 |
| GET | `/design-exercises/{id}/reference` | Reference, after an attempt | User | SDSN-03 |
| POST | `/designs` | Create | User | SDSN-01, SDSN-04 |
| GET | `/designs/{id}` | Read | Owner | SDSN-01 |
| PUT | `/designs/{id}` | Save with version check | Owner | SDSN-01, SDSN-02 |
| POST | `/designs/{id}/evaluation` | Rubric score | Owner or interviewer | SDSN-04 |
| GET | `/designs/{id}/versions` | Versions | Owner | SDSN-05 |
| POST | `/designs/{id}/export` | PDF. PNG and SVG are made in the browser | Owner | SDSN-05 |

## Revision Engine

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/revision/due` | Due items | Owner | REVN-01 |
| POST | `/revision/{id}/reviews` | Rate, with client key | Owner | REVN-02 |
| DELETE | `/revision/reviews/{id}` | Undo the last rating | Owner | REVN-03 |
| PATCH | `/revision/{id}` | Reschedule or pause | Owner | REVN-01 |
| GET | `/revision/collections/{kind}` | Weak, forgotten, mistakes | Owner | REVN-04 |
| GET | `/decks` | Decks | User | REVN-03 |
| POST | `/decks/{id}/cards` | Add a card | Owner | REVN-03 |
| PUT | `/cards/{id}` | Change a card | Owner | REVN-03 |
| GET | `/revision/sheets` | Quick or last-minute sheet | Owner | REVN-05 |

## Progress Tracking

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/dashboard` | All widgets, each with its own status | Owner | PROG-04 |
| GET | `/progress/topics` | Mastery with reasons | Owner | PROG-02 |
| POST | `/progress/events` | Evidence recorded offline | Owner | PROG-01 |
| POST | `/study-sessions` | Start or add time | Owner | PROG-03, ANLY-06 |
| PATCH | `/study-sessions/{id}` | Heartbeat or end | Owner | PROG-03 |

## Analytics

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/analytics/overview` | Totals and trends | Owner | ANLY-01 |
| GET | `/analytics/technologies` | By technology | Owner | ANLY-01 |
| GET | `/analytics/weak-topics` | Ranking with reasons | Owner | ANLY-04 |
| GET | `/readiness` | Score with calculation | Owner | ANLY-02 |
| PUT | `/readiness/weights` | Change weights | Owner | ANLY-02 |
| GET | `/readiness/checks` | The 29 checks | Owner | ANLY-03 |
| PUT | `/readiness/checks/{no}` | Self-confirm | Owner | ANLY-03 |
| GET | `/goals` | Goals, streak, badges | Owner | ANLY-05 |
| PUT | `/goals` | Change goals | Owner | ANLY-05 |

## Notifications

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/notifications` | List | Owner | NOTF-01 |
| POST | `/notifications/read` | Mark as read | Owner | NOTF-01 |
| PUT | `/notifications/preferences` | Channels and quiet hours | Owner | NOTF-01 |

## Job Tracker

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/applications` | Pipeline | Owner | JOBS-01 |
| POST | `/applications` | Create | Owner | JOBS-01 |
| PATCH | `/applications/{id}` | Change | Owner | JOBS-01 |
| DELETE | `/applications/{id}` | Delete | Owner | JOBS-01 |
| PUT | `/applications/{id}/offer` | Offer details | Owner | JOBS-01 |
| POST | `/applications/{id}/rounds` | Add a round | Owner | JOBS-02 |
| GET | `/interview-calendar` | Calendar and file export | Owner | JOBS-02 |
| POST | `/applications/{id}/match` | Match topics in the description | Owner | JOBS-03 |
| POST | `/rounds/{id}/questions` | Record a question asked | Owner | JOBS-04 |

## AI Integration

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/ai/providers` | Available providers | User | AI-01 |
| PUT | `/ai/providers/{id}` | Configure | Owner or admin | AI-01 |
| PUT | `/ai/consents/{provider}` | Give or withdraw consent | Owner | AI-01 |
| POST | `/ai/conversations` | Start | Owner | AI-02 |
| POST | `/ai/conversations/{id}/messages` | Ask, streamed | Owner, budget | AI-02, AI-05 |
| DELETE | `/ai/conversations/{id}` | Delete | Owner | AI-08 |
| POST | `/ai/messages/{id}/feedback` | Report an answer | Owner | AI-08 |
| POST | `/ai/reviews/answers/{id}` | Review an answer | Owner, budget | AI-03 |
| POST | `/ai/reviews/submissions/{id}` | Review code | Owner, budget | AI-04 |
| POST | `/ai/generations` | Draft questions, cards or a plan | Owner, budget | AI-06 |
| GET | `/ai/usage` | Tokens and cost | Owner or admin | AI-07 |

## Administration

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/admin/users` | Users | Admin | ADMN-01 |
| PATCH | `/admin/users/{id}` | Status and roles | Admin | ADMN-01 |
| POST | `/admin/invites` | Invite | Admin | ADMN-01, IAM-02 |
| GET | `/admin/health` | Health, queue and runner | Admin | ADMN-02 |
| GET | `/admin/executions` | Jobs and errors | Admin | ADMN-02, EXEC-04 |
| GET | `/admin/flags` | Flags | Admin | ADMN-03 |
| PUT | `/admin/flags/{code}` | Change a flag | Admin | ADMN-03 |
| GET | `/admin/backups` | Backups and restore tests | Admin | ADMN-04 |
| POST | `/admin/backups` | Back up now | Admin | ADMN-04 |
| GET | `/admin/problems/{id}/tests` | All tests | Author, reviewer | ADMN-05, EXEC-05 |
| PUT | `/admin/problems/{id}/tests` | Change tests | Author | ADMN-05 |
| POST | `/admin/problems/{id}/verify` | Run the reference on every version | Author | ADMN-05 |
| PUT | `/sharing/{mentorId}` | Share or stop sharing | Owner | ADMN-06 |
| GET | `/mentor/learners/{id}` | Shared progress | Mentor | ADMN-06 |

## Audit and Reporting

| Method | Path | Purpose | Access | Features |
|---|---|---|---|---|
| GET | `/admin/audit` | Search the audit trail | Admin | AUDT-01 |
| POST | `/reports` | Report an issue | User | AUDT-02 |
| PATCH | `/admin/reports/{id}` | Resolve | Admin or author | AUDT-02 |
| GET | `/admin/analytics` | Summary and CSV | Admin | AUDT-03 |

## Features without their own endpoint

These work inside other endpoints or only in the browser.

| Feature | Where it works |
|---|---|
| QBNK-03 Question formats | `answer_type` in the question endpoints |
| CODE-11 Timer and interview mode | `context` on runs and submissions, enforced on the server |
| EXEC-03 SQL sandbox | Lab session endpoints |
