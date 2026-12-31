# 05 Roles and permissions

One person can hold several roles. In the first release the administrator holds all of them.

**Key:** ✓ allowed, O own records only, S only what was shared with them, – not allowed.

| Permission | Learner | Interviewer | Mentor | Author | Reviewer | Admin |
|---|---|---|---|---|---|---|
| `content.read` published topics, questions, problems | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `content.draft` create and edit drafts | – | – | – | O | ✓ | ✓ |
| `content.publish` approve and publish | – | – | – | – | ✓ | ✓ |
| `content.import` content packs | – | – | – | – | – | ✓ |
| `tests.hidden.read` hidden tests and reference solutions | – | – | – | O | ✓ | ✓ |
| `plan.manage` plans and progress | O | O | O | O | O | O |
| `plan.assign` suggest activities to a learner | – | – | S | – | – | – |
| `progress.read` progress and scores | O | – | S | – | – | – |
| `code.execute` run and submit | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `submission.read` code and results | O | S | S | – | – | – |
| `notes.manage` notes, stories, bookmarks | O | O | O | O | O | O |
| `interview.host` interviewer view and guide | – | ✓ | ✓ | – | – | – |
| `interview.evaluate` score a session | O (self) | S | S | – | – | – |
| `design.manage` design projects | O | O | O | O | O | O |
| `job.manage` applications and offers | O | O | O | O | O | O |
| `ai.use` if turned on and consented | O | O | O | O | O | O |
| `ai.configure` providers and limits for all | – | – | – | – | – | ✓ |
| `user.manage` accounts and roles | – | – | – | – | – | ✓ |
| `system.manage` flags, backup, health | – | – | – | – | – | ✓ |
| `audit.read` | – | – | – | – | – | ✓ |

## Rules

1. Checks run in the service layer. Hiding a button is never the protection.
2. Administrators cannot open private notes, stories, job records or answers through the application. Someone with server access can read the database, and the privacy page says so.
3. Sharing is per learner, per item type and can be withdrawn. It takes effect on the next request.
4. A refused request for another person's record returns 404, so its existence is not revealed.
5. An author cannot approve their own draft if another reviewer exists. In a one-person installation it is allowed and recorded.
6. The last administrator cannot be removed or disabled.
7. Role changes, publishing, hidden test access and exports are audited.
