# 03 Functional requirements specification

One block per feature. Priority, roles, dependencies, screens and modules are in [02 Feature inventory](02-feature-inventory.md). Annexes hold the rules shared by several features: A scheduling, B readiness score, C readiness checks, D production scenarios, E Release 1 rules for Java.

## Identity and Access

### IAM-01 Local account sign-in

**User story:** As a learner, I want to sign in with my own account, so that my progress and drafts stay private.

**Acceptance criteria**

1. Valid credentials open the last visited page or the dashboard.
2. A wrong email and a wrong password show the same message.
3. Session cookie is HttpOnly, Secure and SameSite=Lax.
4. Five failures in 15 minutes for one account add a growing delay.

**Failure scenarios**

- Session store unavailable: sign-in shows a retry message and no partial session exists.
- Session expires mid-edit: draft is kept locally and restored after sign-in.

### IAM-02 Registration and first administrator

**User story:** As a learner, I want to set up the platform on first run, so that nobody else can claim my installation.

**Acceptance criteria**

1. The setup page works only while no account exists.
2. Default sign-up mode after setup is closed.
3. Passwords need 12 or more characters and are checked against a bundled common-password list.

**Failure scenarios**

- Two setup requests race: exactly one administrator is created.
- Invite link expired: page offers to request a new one.

### IAM-03 Password reset

**User story:** As a learner, I want to regain access if I forget my password, so that I do not lose my preparation history.

**Acceptance criteria**

1. Links are single use and expire in 30 minutes.
2. Reset signs out all other sessions.
3. The response never reveals whether an address exists.

**Failure scenarios**

- Mail server missing: the page explains the command-line reset.

### IAM-04 Role-based access

**User story:** As a learner, I want to only see and change what my role allows, so that content and personal data stay protected.

**Acceptance criteria**

1. Every endpoint declares a permission and a test fails when one does not.
2. Ownership is checked as well as role for personal data.
3. A refused request for another user's record returns 404.

**Failure scenarios**

- Role changed during a session: the new permissions apply on the next request.

### IAM-05 External identity provider

**User story:** As a learner, I want to use single sign-on, so that I manage one identity for several users.

**Acceptance criteria**

1. Local and external identities can be linked only while signed in.
2. Turning the provider off leaves local administrator sign-in working.

**Failure scenarios**

- Provider unreachable: local sign-in stays available.

### IAM-06 Session management

**User story:** As a learner, I want to see where I am signed in, so that I can close a session on a shared machine.

**Acceptance criteria**

1. List shows device, last activity and the current session.
2. An ended session is refused on its next request.

**Failure scenarios**

- Ending the current session: user is sent to sign-in with drafts kept.

## User Profile

### PROF-01 Onboarding

**User story:** As a learner, I want to tell the platform where I stand, so that my plan fits my level and time.

**Acceptance criteria**

1. Each step can be skipped and resumed.
2. Ten years of experience and 56 or more days available suggests the 8-week plan.
3. Answers can be changed later in settings.

**Failure scenarios**

- Browser closed halfway: onboarding resumes at the same step.

### PROF-02 Profile and preferences

**User story:** As a learner, I want to set my preferences once, so that every session starts the way I like.

**Acceptance criteria**

1. Changes apply without a reload.
2. Time zone defines day boundaries for streaks and due dates.
3. Theme follows the system until overridden.

**Failure scenarios**

- Save fails: the control returns to its stored value with a message.

### PROF-03 Data export and deletion

**User story:** As a learner, I want to take my data away or erase it, so that I stay in control of it.

**Acceptance criteria**

1. Export contains JSON, Markdown notes and submitted code.
2. Deletion needs the password and completes after 7 days unless cancelled.
3. Audit entries are kept with the identity replaced by a random token.

**Failure scenarios**

- Export fails: partial file is removed and the job can be retried.

## Learning Roadmap

### ROAD-01 Default 8-week roadmap

**User story:** As a learner, I want to follow my existing checklist, so that I do not have to re-enter it.

**Acceptance criteria**

1. All 56 days and 230 activities match the source text.
2. Additions are stored separately and labelled.
3. Weekly review shows the six source criteria.
4. Activities of unreleased modules stay stored and hidden, and appear in their original place when the module is released.

**Failure scenarios**

- Seed interrupted: import runs in one transaction and can be repeated safely.

### ROAD-02 Plan selection and variants

**User story:** As a learner, I want to choose a plan that fits my deadline, so that I cover the right things in the time I have.

**Acceptance criteria**

1. No variant changes topic order.
2. The shortest plan shows required daily hours before I accept it.
3. Longer plans add revision and practice days only.

**Failure scenarios**

- Daily load above my stated time: a warning suggests what to defer.

### ROAD-03 Daily checklist

**User story:** As a learner, I want to know exactly what to do today, so that I start without planning.

**Acceptance criteria**

1. Statuses are to do, in progress, done, skipped and revisit.
2. Each activity opens its topic, problem, question set or mock.
3. Practice activities complete from evidence, reading ones can be ticked.

**Failure scenarios**

- Offline tick: queued and synchronized later, newest status wins.

### ROAD-04 Rescheduling of missed activities

**User story:** As a learner, I want to recover after missing a day, so that the plan stays realistic.

**Acceptance criteria**

1. A preview shows every moved item before it is applied.
2. Topic order and prerequisites are preserved.
3. Undo is available for 24 hours.

**Failure scenarios**

- Work no longer fits before the interview: the preview lists what would be dropped and asks.

### ROAD-05 Interview-date scheduling

**User story:** As a learner, I want to prepare for a known date, so that I peak at the right time.

**Acceptance criteria**

1. The last two days hold only revision and mocks.
2. Changing the date shows a before and after comparison.

**Failure scenarios**

- Date is in the past or under 3 days away: last-minute revision is offered instead.

### ROAD-06 Skip and revisit

**User story:** As a learner, I want to leave a topic without losing it, so that I control my focus.

**Acceptance criteria**

1. Skipped items stay visible and never count as completed.
2. Revisit items enter the revision queue the next day.

**Failure scenarios**

- Skipping a prerequisite: a warning names the affected topics.

### ROAD-07 Weekly review and assessment

**User story:** As a learner, I want to check my week honestly, so that weak areas are caught early.

**Acceptance criteria**

1. Criteria with data are filled automatically.
2. "Explained without notes" and "practiced aloud" need a rating or recording.
3. Weak topics go to revision.

**Failure scenarios**

- Week incomplete: review is still allowed and shows the gap.

### ROAD-08 Custom and technology roadmaps

**User story:** As a learner, I want to design my own plan, so that I can prepare for a different role.

**Acceptance criteria**

1. Editing the default creates a personal copy.
2. Prerequisite conflicts are shown while arranging.

**Failure scenarios**

- A topic is retired: it stays in the plan with a notice and suggested replacement.

### ROAD-09 Multiple active plans

**User story:** As a learner, I want to prepare for two roles at once, so that shared topics count once.

**Acceptance criteria**

1. One plan is primary and drives the dashboard.
2. Completing a shared topic updates every plan.

**Failure scenarios**

- Combined load exceeds the limit: lower priority plan is deferred with a notice.

### ROAD-10 Plan import and export

**User story:** As a learner, I want to move or share a plan, so that it is not locked in.

**Acceptance criteria**

1. Export then import gives an identical plan.
2. Import shows a preview with unmatched topics.

**Failure scenarios**

- Invalid file: nothing is saved and errors name the line.

### ROAD-11 Java interview roadmap

**User story:** As a learner, I want to follow a complete Java preparation, so that I start from fundamentals and finish at senior level.

**Acceptance criteria**

1. All 44 Java activities of Days 1 to 11 appear with exact wording and order.
2. Added activities carry the label "added".
3. Each topic belongs to a level: foundation, working, senior or interview.
4. Finished activities also count in the full 8-week plan later.

**Failure scenarios**

- A topic has no published content: the activity is not scheduled and the administrator sees the gap.

## Content Management

### CONT-01 Topic catalogue

**User story:** As a learner, I want to browse by technology, so that I find material outside the plan.

**Acceptance criteria**

1. A new technology is added as data, without a code change.
2. Prerequisite cycles are rejected.

**Failure scenarios**

- Topic without published content: listed as in preparation, never as an empty page.

### CONT-02 Structured topic page

**User story:** As a learner, I want to learn each topic in the same order, so that I always know where to look.

**Acceptance criteria**

1. Section order is fixed.
2. Empty sections do not appear.
3. Reading position is restored on any device.

**Failure scenarios**

- A section fails to load: the rest stays readable with a retry on that section.

### CONT-03 Learning modes

**User story:** As a learner, I want to switch depth for the same topic, so that I can learn, then rehearse.

**Acceptance criteria**

1. Switching keeps my place where the section exists in both modes.
2. Interview answer mode hides answers until revealed.

**Failure scenarios**

- Mode has no specific text: standard text appears with a label.

### CONT-04 Highlights and annotations

**User story:** As a learner, I want to mark what matters to me, so that revision uses my own words.

**Acceptance criteria**

1. Annotations survive content updates by anchoring to a version and quoted text.
2. They are searchable.

**Failure scenarios**

- Quoted text was removed: annotation moves to an "unplaced" list, never deleted.

### CONT-05 Concept visualization

**User story:** As a learner, I want to watch the structure change step by step, so that I can explain internals from memory.

**Acceptance criteria**

1. Every step has a text equivalent.
2. Playback works by keyboard.
3. Reduced motion shows discrete steps.

**Failure scenarios**

- Visual fails to load: numbered steps with static diagrams replace it.

### CONT-06 Global search

**User story:** As a learner, I want to find anything by typing, so that I do not hunt through menus.

**Acceptance criteria**

1. Opens with Ctrl or Cmd K.
2. Results are grouped by type.
3. Another user's notes never appear.

**Failure scenarios**

- Search is slow: recent items show while results load.

### CONT-07 Bookmarks

**User story:** As a learner, I want to keep things to return to, so that they are one click away.

**Acceptance criteria**

1. One shortcut toggles a bookmark anywhere.
2. List filters by type and technology.

**Failure scenarios**

- Target retired: bookmark opens the last published version.

### CONT-08 Authoring workflow

**User story:** As a content author, I want to have content checked before release, so that learners see accurate material.

**Acceptance criteria**

1. Authors cannot approve their own work when another reviewer exists.
2. In single-user mode self-approval is allowed and logged.
3. Published versions cannot be changed.

**Failure scenarios**

- Two authors edit one draft: second save shows a comparison.

### CONT-09 Content packs

**User story:** As a content author, I want to load and back up content in bulk, so that I can write it in my own editor.

**Acceptance criteria**

1. Validation reports every error with file and line.
2. Re-importing the same pack changes nothing.

**Failure scenarios**

- One bad item: the pack is rejected whole, with a report.

### CONT-10 Offline reading

**User story:** As a learner, I want to study while travelling, so that dead time becomes useful.

**Acceptance criteria**

1. Downloaded items are marked with their age.
2. Offline actions synchronize once, without duplicates.

**Failure scenarios**

- Device storage full: oldest downloads are offered for removal.

### CONT-11 Content validation

**User story:** As a content author, I want to publish only content that has been proven, so that learners can trust every verdict.

**Acceptance criteria**

1. Every reference solution passes every test on each listed runtime.
2. At least two known wrong solutions fail.
3. Edge cases are tagged and at least three are present.
4. Every code sample compiles and every stated output matches a real run.

**Failure scenarios**

- One check fails: the item stays unpublished and the report names the reason.

## Question Bank

### QBNK-01 Question library

**User story:** As a learner, I want to practice a precise set, so that I work on real gaps.

**Acceptance criteria**

1. Filters combine and are kept in the address.
2. Unseen, weak and due filters use my history.

**Failure scenarios**

- No match: the page says which filter to relax.

### QBNK-02 Attempt before reveal

**User story:** As a learner, I want to commit to an answer first, so that I practice recall, not recognition.

**Acceptance criteria**

1. The expected answer is not sent to the browser before an attempt or explicit reveal.
2. Revealing without an attempt is recorded as assisted.
3. Self-rating feeds revision.

**Failure scenarios**

- Connection lost on submit: answer is kept and resent once.

### QBNK-03 Question formats

**User story:** As a learner, I want to practice in different ways, so that I am ready for any style.

**Acceptance criteria**

1. Choice and output questions are marked automatically.
2. Open questions use a rubric checklist.
3. Follow-up questions form a chain.

**Failure scenarios**

- Content error in one question: it is skipped, reported and not scored.

### QBNK-04 Answer history

**User story:** As a learner, I want to see how my answers improved, so that I trust my progress.

**Acceptance criteria**

1. History shows the question as it was at the time.
2. Two attempts can be compared.

**Failure scenarios**

- Question retired: history stays readable.

### QBNK-05 Spoken answer practice

**User story:** As a learner, I want to practice aloud, so that I sound clear in the interview.

**Acceptance criteria**

1. Recording starts only after browser permission.
2. Works with a timer alone if I decline.

**Failure scenarios**

- Microphone refused: timer and self-rating still work.

## Coding Practice

### CODE-01 Problem library

**User story:** As a learner, I want to pick a suitable problem, so that practice time is not wasted.

**Acceptance criteria**

1. Shows solved, assisted, attempted and unseen.
2. Random picks respect active filters.
3. Launch set covers every Java coding activity in the checklist.

**Failure scenarios**

- Runner offline: a banner says problems can be read and drafted but not run.

### CODE-02 Coding workspace

**User story:** As a learner, I want to work as in a real editor, so that the tool does not slow me down.

**Acceptance criteria**

1. Panel sizes are remembered per device.
2. Every action has a shortcut and a visible list.
3. Phones get a reading and light-editing layout.

**Failure scenarios**

- Editor fails to load: a plain text editor keeps the draft usable.

### CODE-03 Editor features

**User story:** As a learner, I want to set up my editor, so that I can simulate a bare interview editor.

**Acceptance criteria**

1. Completion can be turned off per session.
2. Java formatting runs on the server.
3. Completion itself is CODE-18.

**Failure scenarios**

- Formatter fails on invalid code: code is unchanged and the reason is shown.

### CODE-04 Draft auto-save and recovery

**User story:** As a learner, I want to never lose code, so that I can close the laptop at any time.

**Acceptance criteria**

1. Local save within 1 second and server save within 5 seconds of a pause.
2. Last 20 versions are restorable.
3. Conflicts between devices show both versions.

**Failure scenarios**

- Server unavailable: status shows "saved on this device" until it returns.

### CODE-05 Run and submit

**User story:** As a learner, I want to get a definite result, so that I know whether the solution is right.

**Acceptance criteria**

1. Statuses are the 11 in the brief.
2. Accepted depends only on test results.
3. Pressing Submit twice creates one submission.

**Failure scenarios**

- Infrastructure error: attempt is not counted as wrong and can be retried.

### CODE-06 Result detail

**User story:** As a learner, I want to see why a test failed, so that I fix the cause.

**Acceptance criteria**

1. Visible tests show input, expected and actual with differences marked.
2. Hidden tests show only category and pass or fail.
3. Measured time is shown apart from estimated complexity.

**Failure scenarios**

- Output too long: truncated with the limit stated.

### CODE-07 Hints and assisted solutions

**User story:** As a learner, I want to get a small push, so that I still solve most of it myself.

**Acceptance criteria**

1. Opening the editorial marks the solve as assisted.
2. Assisted solves count less toward readiness.
3. Hints are off in interview mode.

**Failure scenarios**

- No hint written: button is absent, not disabled.

### CODE-08 Submission history and comparison

**User story:** As a learner, I want to compare attempts, so that I see how my solution improved.

**Acceptance criteria**

1. Any two submissions or the editorial can be compared.
2. History filters by result and language.

**Failure scenarios**

- Problem changed since: a label shows the version used.

### CODE-09 Custom test cases

**User story:** As a learner, I want to test edge cases, so that I build the habit interviewers want.

**Acceptance criteria**

1. Up to 20 per problem.
2. Expected output is optional.

**Failure scenarios**

- Invalid input format: error shows before running.

### CODE-10 Multiple approaches

**User story:** As a learner, I want to compare approaches, so that I can explain the trade-off.

**Acceptance criteria**

1. Each approach states time, space and when to use it.
2. Each approach is a real, validated solution that can be run.

**Failure scenarios**

- Only one approach written: comparison is hidden.

### CODE-11 Timer and interview mode

**User story:** As a learner, I want to practice under real conditions, so that the interview feels familiar.

**Acceptance criteria**

1. Mode cannot be loosened after starting.
2. Leaving the page is noted, not punished.

**Failure scenarios**

- Browser crash: session resumes with time still running from the server clock.

### CODE-12 Daily challenge and recommendations

**User story:** As a learner, I want to get a sensible next problem, so that I do not choose by mood.

**Acceptance criteria**

1. Every suggestion states its reason.
2. Swapping once a day is allowed.

**Failure scenarios**

- Too little history: picks from the current roadmap day.

### CODE-13 Timed coding interview

**User story:** As a learner, I want to measure my speed, so that I know if I am interview fast.

**Acceptance criteria**

1. Problems and time limit are fixed at start.
2. Report separates correctness, speed and assistance.

**Failure scenarios**

- Runner outage during the test: clock pauses and the pause is recorded.

### CODE-14 Reading and downloading solutions

**User story:** As a learner, I want to keep my solutions, so that I can publish or review them elsewhere.

**Acceptance criteria**

1. Includes only my code, no hidden tests or editorial.

**Failure scenarios**

- Large archive: prepared in the background with a notification.

### CODE-15 Interactive dry run

**User story:** As a learner, I want to see what my code does at each step, so that I find the wrong idea, not only the wrong line.

**Acceptance criteria**

1. Steps come from an actual execution in the sandbox.
2. Works for my code and for each approach, with my own small input.
3. Forward, back, jump to line and play work by keyboard.
4. Every step has a text description.

**Failure scenarios**

- Run is longer than 2,000 steps: the first 2,000 are shown and the page says so.
- Code fails: the steps up to the error are shown.

### CODE-16 Algorithm visualization

**User story:** As a learner, I want to watch the algorithm move, so that I can explain it without notes.

**Acceptance criteria**

1. Drawn from the same steps as the dry run.
2. At least one visualization for each algorithm family in the Java plan.
3. A text table shows the same state.

**Failure scenarios**

- Structure not recognized: the variable table is shown instead.

### CODE-17 Complexity analysis

**User story:** As a learner, I want to practice explaining complexity, so that I am ready for the follow-up question.

**Acceptance criteria**

1. The estimate is asked for before the answer is shown.
2. Each approach explains why, not only the result.
3. Measured times for growing input are labelled as measurements, not proof.

**Failure scenarios**

- No estimate given: the answer can still be opened and is not scored.

### CODE-18 Java autocomplete

**User story:** As a learner, I want to write Java as I do at work, so that syntax does not slow me down.

**Acceptance criteria**

1. Suggestions respect the type before the dot and the selected Java version.
2. Missing imports can be added.
3. Off in interview mode by default.

**Failure scenarios**

- Completion service is down: typing, drafts and runs are not affected.

### CODE-19 Practical problem types

**User story:** As a learner, I want to practice what seniors are asked to do, so that I prepare for more than algorithms.

**Acceptance criteria**

1. A bug problem starts with a failing test.
2. A test-writing problem is judged by catching planted faults.
3. A refactoring problem keeps behavior tests green and checks stated design rules.
4. A concurrency problem is run many times and the page says that passing is not proof.

**Failure scenarios**

- A concurrency run varies: every variation is shown as a failure with its frequency.

## Code Execution

### EXEC-01 Execution orchestration

**User story:** As a learner, I want to have my code run reliably, so that a restart does not lose it.

**Acceptance criteria**

1. A submission and its job are saved in one transaction.
2. A job lost with its worker is retried once, then reported as an infrastructure error.
3. Queue position shows after 2 seconds.

**Failure scenarios**

- Runner down: jobs wait up to 10 minutes, then fail as infrastructure errors.

### EXEC-02 Java sandbox

**User story:** As a learner, I want to use the version my interviewer uses, so that syntax and libraries match.

**Acceptance criteria**

1. The runtime list shows only what is installed, and says when a version is only a language level on a newer runtime.
2. Limits on memory, time, threads and output are enforced.
3. No network, no file writing and no access to personal files.
4. Every process has ended and its folder is removed after the run.
5. Leftovers are stopped when the runner starts.

**Failure scenarios**

- Fork bomb, endless loop or huge output: run ends with the right status and the next run is unaffected.

### EXEC-03 SQL sandbox

**User story:** As a learner, I want to run real SQL safely, so that I learn actual behavior.

**Acceptance criteria**

1. Reset returns to the seed data within 5 seconds.
2. Statement time limit applies.
3. Results compare with or without row order.

**Failure scenarios**

- Session idle for 15 minutes: database is removed and rebuilt on return.

### EXEC-04 Limits and quotas

**User story:** As a learner, I want to have fair access, so that one user cannot block others.

**Acceptance criteria**

1. Default is 10 runs a minute and 2 at once.
2. Message states when I can run again.

**Failure scenarios**

- Counter store unavailable: limits fall back to stricter built-in values.

### EXEC-05 Hidden test protection

**User story:** As a learner, I want to trust that Accepted means correct, so that results cannot be gamed.

**Acceptance criteria**

1. Expected outputs never enter the sandbox.
2. Inputs are sent one at a time.
3. Hidden data is absent from logs and API responses.

**Failure scenarios**

- Code prints its input: output is not displayed for hidden tests.

### EXEC-06 Additional languages

**User story:** As a learner, I want to practice in Python and TypeScript, so that the platform grows with me.

**Acceptance criteria**

1. An adapter declares image, compile, run and limits.
2. Python is first because week 8 needs it.

**Failure scenarios**

- Adapter image missing: language is hidden and an alert is raised.

### EXEC-07 Runtime adapters

**User story:** As an administrator, I want to add a technology without changing the platform, so that later releases build on the same engine.

**Acceptance criteria**

1. Java is the first adapter and uses only the public contract.
2. A test adapter can be added without changing other modules.
3. The interface asks an adapter what it supports, so unsupported buttons are absent.

**Failure scenarios**

- Adapter fails its startup check: its runtimes are not offered.

### EXEC-08 Execution recording

**User story:** As a learner, I want to get a true picture of a run, so that dry runs are never invented.

**Acceptance criteria**

1. Same sandbox and limits as a normal run.
2. Values are limited to 50 elements for each collection.
3. Recording never runs for a submission, so it cannot affect a verdict.

**Failure scenarios**

- Recording fails: a normal run is still possible and the page says so.

## Labs and Production Scenarios

### LABS-01 SQL playground

**User story:** As a learner, I want to explore SQL freely, so that joins and windows become natural.

**Acceptance criteria**

1. Shows tables, columns, keys and row counts.
2. Results limited to 500 displayed rows.
3. Exercises for all week 5 topics.

**Failure scenarios**

- Syntax error: database message with the position marked.

### LABS-02 Query plan and index lab

**User story:** As a learner, I want to see what an index does, so that I can explain a slow query.

**Acceptance criteria**

1. Plan is shown as text and as a tree.
2. Compares cost, rows and buffers between two runs.

**Failure scenarios**

- Plan differs from the lesson: note explains why plans vary.

### LABS-03 Transaction and deadlock lab

**User story:** As a learner, I want to cause a deadlock on purpose, so that I can diagnose one.

**Acceptance criteria**

1. Both sessions, locks and waits are visible.
2. Isolation level can be changed.

**Failure scenarios**

- Lock wait never ends: lab limit cancels it and explains.

### LABS-04 Production scenario simulator

**User story:** As a learner, I want to investigate a realistic failure, so that I answer from experience.

**Acceptance criteria**

1. All 12 checklist scenarios are included.
2. Root cause cannot be revealed before a stated diagnosis.
3. Result uses the scenario rubric.

**Failure scenarios**

- Learner leaves halfway: investigation resumes with evidence kept.

### LABS-05 Incident explanation practice

**User story:** As a learner, I want to explain an incident clearly, so that it works as an interview answer.

**Acceptance criteria**

1. Template covers impact, investigation, cause, fix and prevention.
2. Can be saved as a story marked as simulated.

**Failure scenarios**

- Empty sections: saved as draft.

### LABS-06 Spring Boot labs

**User story:** As a learner, I want to fix realistic defects, so that I prove practical skill.

**Acceptance criteria**

1. Tests run in isolation with dependencies already in the image.
2. Reset restores the start files.
3. Covers all 12 listed exercises.

**Failure scenarios**

- Build needs an unavailable library: message names what is available.

### LABS-07 Angular labs

**User story:** As a learner, I want to practice Angular defects, so that I show front-end depth.

**Acceptance criteria**

1. Runs in a sandboxed frame without access to the application.
2. Covers all 9 listed exercises.

**Failure scenarios**

- Learner code loops forever: frame is stopped and restarted.

### LABS-08 DevOps labs

**User story:** As a learner, I want to practice deployment files, so that I can write them unaided.

**Acceptance criteria**

1. Files are checked by linters and policy rules, not run on a real cluster.
2. Each failed rule links to its topic.

**Failure scenarios**

- Validator crashes: result is an infrastructure error, not a failure.

## Assessments

### ASMT-01 Topic and weekly assessments

**User story:** As a learner, I want to test what I retained, so that completion means something.

**Acceptance criteria**

1. Questions are fixed when I start.
2. Review links each miss to its section.
3. A retake uses different questions where available.

**Failure scenarios**

- Browser closes: attempt resumes, answers saved one by one.

### ASMT-02 Assessment builder

**User story:** As a learner, I want to build my own test, so that I target a job description.

**Acceptance criteria**

1. Preview shows count and duration.
2. Published assessments are versioned.

**Failure scenarios**

- Too few questions match: builder shows the shortfall.

## Mock Interviews

### MOCK-01 Basic self-interview

**User story:** As a learner, I want to do the mocks in my checklist, so that I practice from week 2.

**Acceptance criteria**

1. The first 30-minute mock can be started in two clicks.
2. Answers are saved per question.
3. Report compares ratings by topic.

**Failure scenarios**

- Tab closed: session resumes within 24 hours.

### MOCK-02 Configurable interviews

**User story:** As a learner, I want to simulate a specific round, so that I prepare for what is coming.

**Acceptance criteria**

1. Presets exist for each type.
2. Setup shows planned questions per section, not the questions.

**Failure scenarios**

- Not enough questions: length is reduced with a notice.

### MOCK-03 Live coding round

**User story:** As a learner, I want to code under observation, so that I practice thinking aloud.

**Acceptance criteria**

1. Hints and AI are off.
2. Final code is attached to the report.

**Failure scenarios**

- Runner outage: round continues as a whiteboard exercise.

### MOCK-04 Evaluation report

**User story:** As a learner, I want to know what to improve, so that practice leads somewhere.

**Acceptance criteria**

1. Every score cites an answer.
2. Weak answers create revision items.
3. Self, peer and AI ratings are shown separately.

**Failure scenarios**

- Partial interview: report marks unanswered sections instead of scoring zero.

### MOCK-05 Partner packs

**User story:** As a learner, I want to practice with a friend offline, so that they need no account.

**Acceptance criteria**

1. Question paper contains no answers.
2. Interviewer sheet has expected answers, follow-ups and rubric.

**Failure scenarios**

- Print blocked: PDF download is offered.

### MOCK-06 Interviewer view and shared session

**User story:** As a learner, I want to interview or be interviewed remotely, so that a mentor can help.

**Acceptance criteria**

1. Candidate never receives expected answers or notes.
2. Invite link is single use.

**Failure scenarios**

- One side disconnects: session waits 5 minutes and state is kept.

### MOCK-07 Voice answers and transcription

**User story:** As a learner, I want to speak instead of type, so that it is closer to reality.

**Acceptance criteria**

1. Consent is asked before the first recording.
2. Transcript can be corrected.
3. Recordings are deleted after 30 days by default.

**Failure scenarios**

- Transcription fails: recording is kept and typing stays open.

### MOCK-08 Repeat failed questions

**User story:** As a learner, I want to retry what I missed, so that weak spots close.

**Acceptance criteria**

1. Order and wording vary where variants exist.

**Failure scenarios**

- Nothing failed: suggests a harder level.

## System Design

### SDSN-01 Diagram workspace

**User story:** As a learner, I want to draw an architecture quickly, so that I can do it on a whiteboard.

**Acceptance criteria**

1. Library covers every component type in the brief.
2. Undo, zoom, pan and auto-save work.
3. A text outline of the diagram is available.

**Failure scenarios**

- Canvas fails to load: written answer sections remain usable.

### SDSN-02 Guided framework

**User story:** As a learner, I want to follow a structure, so that I never forget a step.

**Acceptance criteria**

1. Each step stores an answer.
2. Capacity step has a calculator showing its formula.

**Failure scenarios**

- Step skipped: summary lists it as open.

### SDSN-03 Design exercises

**User story:** As a learner, I want to practice known problems, so that I learn the patterns.

**Acceptance criteria**

1. All eight from the brief are included.
2. Reference opens only after an attempt.
3. URL shortener and notification service come first.

**Failure scenarios**

- No attempt but reveal requested: allowed and recorded as assisted.

### SDSN-04 Timed design assessment

**User story:** As a learner, I want to work within real time, so that check 20 is proven.

**Acceptance criteria**

1. Time spent per step is reported.
2. Meets readiness check 20 only when finished in time.

**Failure scenarios**

- Crash: server clock and last saved state are used.

### SDSN-05 Versions and export

**User story:** As a learner, I want to keep and share a design, so that I can compare attempts.

**Acceptance criteria**

1. Last 50 versions kept.
2. Exports are readable on white in both themes.

**Failure scenarios**

- Export too large: scaled down with a notice.

## AI Integration

### AI-01 Provider settings and consent

**User story:** As a learner, I want to decide if and how AI is used, so that I control data and cost.

**Acceptance criteria**

1. Every non-AI feature works with AI off.
2. Consent names what is sent and to whom.
3. Keys are encrypted and never shown again.

**Failure scenarios**

- Key rejected: message from the provider in plain words.

### AI-02 Explain and ask

**User story:** As a learner, I want to clear up a doubt in place, so that I do not leave the page.

**Acceptance criteria**

1. Answers link to approved content or say none was found.
2. Labelled as advisory.

**Failure scenarios**

- Provider timeout: question is kept with retry.

### AI-03 Answer review

**User story:** As a learner, I want to get feedback on open answers, so that I improve wording.

**Acceptance criteria**

1. Uses the question's rubric.
2. Suggested rating never overwrites mine.

**Failure scenarios**

- Unreadable response: discarded, retried once, then reported.

### AI-04 Code review

**User story:** As a learner, I want to have my code reviewed, so that I learn beyond passing tests.

**Acceptance criteria**

1. Never changes the test verdict.
2. Unavailable in interview mode.
3. Hidden tests are not sent.

**Failure scenarios**

- Code too long: asks which file to review.

### AI-05 AI mock interviewer

**User story:** As a learner, I want to be challenged on my answers, so that I handle depth.

**Acceptance criteria**

1. Follow-ups refer to my last answer.
2. Limits on turns and cost are set at start.

**Failure scenarios**

- Provider fails mid-session: continues with bank follow-ups.

### AI-06 Generate practice material

**User story:** As a learner, I want to practice what this job asks, so that preparation is specific.

**Acceptance criteria**

1. Output is a private draft until I accept it.
2. Personal details are removed before sending, with a preview.

**Failure scenarios**

- Text cannot be read: paste option offered.

### AI-07 Usage and cost control

**User story:** As a learner, I want to avoid a surprise bill, so that I can use it freely.

**Acceptance criteria**

1. Cap stops new requests before it is passed.
2. Usage is shown by feature.

**Failure scenarios**

- Price unknown for a model: tokens shown and cost marked unknown.

### AI-08 Conversation control and feedback

**User story:** As a learner, I want to manage what is stored, so that mistakes get fixed.

**Acceptance criteria**

1. Delete removes stored messages at once.
2. Reports include content reference only with permission.

**Failure scenarios**

- Deletion cannot reach the provider: page states the provider's own retention applies.

## Revision Engine

### REVN-01 Revision schedule

**User story:** As a learner, I want to be reminded before I forget, so that knowledge lasts.

**Acceptance criteria**

1. A completed topic or missed question is scheduled automatically.
2. Due dates use my time zone.

**Failure scenarios**

- Many overdue: spreads over several days by priority, with a notice.

### REVN-02 Adaptive intervals

**User story:** As a learner, I want to review hard things more often, so that time goes where needed.

**Acceptance criteria**

1. Each button shows its next interval.
2. Again returns the card in the same session.
3. Algorithm version is stored with each review.

**Failure scenarios**

- Same review sent twice: counted once.

### REVN-03 Flashcards

**User story:** As a learner, I want to revise in short sessions, so that small gaps are useful.

**Acceptance criteria**

1. Space flips and 1 to 4 rate.
2. Cards support code.
3. Undo last rating.

**Failure scenarios**

- Source text changed: card shows an update offer.

### REVN-04 Weak and forgotten collections

**User story:** As a learner, I want to see everything I keep missing, so that I can clear it.

**Acceptance criteria**

1. Rule for entry and exit is displayed.
2. Items leave after two correct recalls on different days.

**Failure scenarios**

- Collection empty: suggests the next due set.

### REVN-05 Quick and last-minute sheets

**User story:** As a learner, I want to scan everything the night before, so that I walk in calm.

**Acceptance criteria**

1. Sheet fits a chosen reading time.
2. Prints cleanly.

**Failure scenarios**

- Topic has no summary: uses my highlights.

## Notes and Bookmarks

### NOTE-01 Notes editor

**User story:** As a learner, I want to keep notes beside my learning, so that I need no other tool.

**Acceptance criteria**

1. Markdown export and import keep headings, code and tables.
2. Images up to 5 MB.
3. Auto-save with visible state.

**Failure scenarios**

- Upload fails: text is saved and the image can be retried.

### NOTE-02 Organization

**User story:** As a learner, I want to find notes later, so that they stay useful.

**Acceptance criteria**

1. A topic lists its linked notes.
2. Deleted notes stay 30 days in trash.

**Failure scenarios**

- Folder deleted with notes: notes move to trash together.

### NOTE-03 Version history and export

**User story:** As a learner, I want to undo a bad edit, so that I can print my notes.

**Acceptance criteria**

1. Versions are kept for 90 days.
2. PDF keeps code formatting.

**Failure scenarios**

- Export fails: job can be retried.

### NOTE-04 Experience library and STAR builder

**User story:** As a learner, I want to prepare my real stories, so that behavioral rounds go well.

**Acceptance criteria**

1. Templates cover the nine story types in the brief.
2. Shows progress to six STAR stories and two incidents.
3. Word count estimates speaking time.

**Failure scenarios**

- Section empty: story stays a draft and does not meet a readiness check.

## Progress Tracking

### PROG-01 Learning evidence

**User story:** As a learner, I want to have progress based on real work, so that I can trust it.

**Acceptance criteria**

1. Each event records source, result and assistance.
2. Statistics can be rebuilt from events.

**Failure scenarios**

- Statistics fail to update: events are safe and a rebuild repairs them.

### PROG-02 Topic mastery states

**User story:** As a learner, I want to see real understanding, so that reading is not confused with knowing.

**Acceptance criteria**

1. "Understood" needs a passed assessment or two successful recalls.
2. Rule is shown on hover and focus.

**Failure scenarios**

- Evidence is corrected: state is recalculated and explained.

### PROG-03 Study time

**User story:** As a learner, I want to know my real hours, so that I plan honestly.

**Acceptance criteria**

1. Idle over 5 minutes is not counted.
2. Two tabs do not double count.
3. Manual entries are labelled.

**Failure scenarios**

- Clock changed on device: server time is used.

### PROG-04 Dashboard

**User story:** As a learner, I want to start in seconds, so that I spend time learning.

**Acceptance criteria**

1. First view answers "what now" with one main button.
2. No more than eight widgets by default.
3. Every widget has an action.
4. Others can be added.

**Failure scenarios**

- One widget fails: only that widget shows an error.

## Analytics

### ANLY-01 Progress analytics

**User story:** As a learner, I want to see trends, so that I adjust my plan.

**Acceptance criteria**

1. Covers all 16 measures in the brief.
2. Every chart has a table view.
3. Small samples are marked.

**Failure scenarios**

- No data yet: explains what will appear and when.

### ANLY-02 Interview readiness score

**User story:** As a learner, I want to know if I am ready, so that I schedule with confidence.

**Acceptance criteria**

1. Weights total 100 and are editable.
2. Parts of unreleased modules are left out and named, never shown as zero.
3. Each part opens its calculation.
4. Parts without evidence show "not yet measured".
5. Reading alone adds nothing.

**Failure scenarios**

- Calculation fails: last score is shown with its date.

### ANLY-03 Final readiness checks

**User story:** As a learner, I want to finish my checklist properly, so that nothing is missed.

**Acceptance criteria**

1. Item text matches the source.
2. Items are met by evidence, or by self-confirmation where only I can know.
3. Each open item has a next action.

**Failure scenarios**

- Evidence expires after 30 days: item changes to "refresh".

### ANLY-04 Weak topic detection

**User story:** As a learner, I want to see my weakest topics, so that I fix the right thing.

**Acceptance criteria**

1. Needs at least 3 attempts to rank.
2. Reason is displayed.

**Failure scenarios**

- Too little data: section stays hidden.

### ANLY-05 Goals, streaks and badges

**User story:** As a learner, I want to stay consistent, so that I keep going.

**Acceptance criteria**

1. Can be turned off entirely.
2. Two rest days a week do not break a streak.
3. Leaderboard is off by default and needs opt-in.

**Failure scenarios**

- Time zone changes: a day is never lost.

### ANLY-06 Focus mode and Pomodoro

**User story:** As a learner, I want to concentrate, so that sessions have a shape.

**Acceptance criteria**

1. Hides navigation and notifications.
2. Lengths are configurable.

**Failure scenarios**

- Tab asleep: elapsed time is corrected from the clock.

## Notifications

### NOTF-01 Reminders

**User story:** As a learner, I want to be nudged at my time, so that I keep the habit.

**Acceptance criteria**

1. Off for a type means none of that type.
2. Quiet hours are respected.
3. At most one summary a day by default.

**Failure scenarios**

- Browser permission refused: in-app reminders continue.

## Job Tracker

### JOBS-01 Application pipeline

**User story:** As a learner, I want to track my applications, so that nothing slips.

**Acceptance criteria**

1. Board and table views.
2. Status history is kept.
3. Offer details are private.

**Failure scenarios**

- Drag fails to save: card returns with a message.

### JOBS-02 Interview calendar and follow-ups

**User story:** As a learner, I want to see what is coming, so that I prepare in time.

**Acceptance criteria**

1. Times keep their time zone.
2. Next interview drives the dashboard countdown.

**Failure scenarios**

- Overlapping rounds: conflict is marked.

### JOBS-03 Plan from a job description

**User story:** As a learner, I want to prepare for this job, so that effort matches the role.

**Acceptance criteria**

1. Works by keyword matching without AI.
2. I confirm topics before the plan is created.

**Failure scenarios**

- Few topics matched: lists unknown terms.

### JOBS-04 Questions asked and resume versions

**User story:** As a learner, I want to learn from every interview, so that each one improves the next.

**Acceptance criteria**

1. A question can become a private practice question.
2. Resume files up to 5 MB.

**Failure scenarios**

- File type refused: accepted types are listed.

## Administration

### ADMN-01 User and role management

**User story:** As an administrator, I want to manage who has access, so that the platform stays safe.

**Acceptance criteria**

1. The last administrator cannot be removed.
2. Administrators cannot read private notes.

**Failure scenarios**

- Disabled during a session: access ends on next request.

### ADMN-02 System health and execution monitoring

**User story:** As an administrator, I want to see problems early, so that I can fix my own server.

**Acceptance criteria**

1. Shows last backup age and runner state.
2. Links to the related guide.

**Failure scenarios**

- Metrics unavailable: marked unknown, never healthy.

### ADMN-03 Feature flags

**User story:** As an administrator, I want to hide what I do not use, so that the interface stays simple.

**Acceptance criteria**

1. Off hides navigation, search results, dashboard parts and plan activities, and the API returns 404.
2. A module cannot be switched on before its release is installed or while a module it needs is off.
3. Changes are audited.

**Failure scenarios**

- Flag store unreadable: last known values are used.

### ADMN-04 Backup and restore

**User story:** As an administrator, I want to recover after a failure, so that my history is safe.

**Acceptance criteria**

1. Daily by default and kept 14 days.
2. Restore is tested monthly on a copy.
3. Includes files and database.

**Failure scenarios**

- Disk nearly full: warning before backups stop.

### ADMN-05 Question and problem management

**User story:** As a content author, I want to keep the banks correct, so that learners trust results.

**Acceptance criteria**

1. A problem publishes only if its reference solution passes every test.
2. Hidden tests are visible to authors only.

**Failure scenarios**

- Reference fails on one Java version: publish is blocked with details.

### ADMN-06 Mentor collaboration

**User story:** As a learner, I want to get guidance, so that someone holds me to it.

**Acceptance criteria**

1. Learner chooses what is shared and can stop at any time.
2. Notes are never shared by default.

**Failure scenarios**

- Sharing ended: mentor access stops at once.

## Audit and Reporting

### AUDT-01 Audit trail

**User story:** As an administrator, I want to see who changed what, so that problems can be traced.

**Acceptance criteria**

1. Entries cannot be edited in the application.
2. No passwords, keys or note text are recorded.
3. Kept 365 days.

**Failure scenarios**

- Audit write fails: the protected action is refused.

### AUDT-02 Issue and feedback reports

**User story:** As a learner, I want to report a mistake, so that content improves.

**Acceptance criteria**

1. Report carries the content version.
2. Reporter sees the outcome.

**Failure scenarios**

- Duplicate reports: grouped by item.

### AUDT-03 Advanced reporting

**User story:** As an administrator, I want to review usage over time, so that I plan content and capacity.

**Acceptance criteria**

1. Totals only, no private content.
2. CSV columns are documented.

**Failure scenarios**

- Long report: runs in the background.

## Annex A: scheduling rules

1. An activity belongs to one topic and has a position in the default sequence. No plan variant changes that order.
2. Daily capacity is the time the learner enters. Default activity estimates (additions, editable): topic 35 minutes, coding 45, question set 40, mock 45, story 25.
3. Variants are derived as follows.

| Plan | Construction | Activities a day |
|---|---|---|
| 30 days | 230 source activities over 28 days, then 2 final revision days | About 8 |
| 8 weeks | Source plan unchanged | 4 to 5 |
| 60 days | Source plan plus 4 catch-up days, after weeks 2, 4, 6 and 8 | 4 to 5 |
| 90 days | Source plan plus 34 days: one revision day and three practice days after each week, then 2 final mock days | About 2.5 source activities, plus practice |

4. A missed activity moves to the next day with room. If none has room within 3 days, later activities shift by one day. Mocks and weekly reviews stay at the end of their week.
5. When an interview date leaves too little time, activities are offered for deferral in this order: topics already understood, topics not in the job description, optional practice. Mocks and final revision are never deferred automatically.
6. Every automatic change is previewed, needs confirmation and can be undone for 24 hours.

## Annex B: interview readiness score

The score is the sum of six parts. Weights are the brief's defaults and can be edited if they total 100.

| Part | Weight | Calculation, from 0 to 1 |
|---|---|---|
| Technical concepts | 25 | Average over plan topics: understood 1.0, practiced 0.6, needs revision 0.4, learning or not started 0 |
| Coding practice | 25 | 70% coverage (points earned against a target of 120) plus 30% first-attempt acceptance |
| System design | 15 | Average rubric score of the best two timed designs. A missing one counts as 0 |
| Practical scenarios | 15 | Sum of best rubric scores for the 12 checklist scenarios, divided by 12 |
| Mock interviews | 15 | Average of the latest four scored mocks. Missing ones count as 0 |
| Revision consistency | 5 | Reviews done within a day of their due date, over the last 14 days |

**Coding points:** easy 1, medium 2, hard 4. Multiply by 1.0 for an independent solve, 0.7 with hints and 0.3 after opening the editorial.

**Example used in the mockups**

| Part | Value | Weight | Points |
|---|---|---|---|
| Technical concepts | 0.62 | 25 | 15.5 |
| Coding practice | 0.58 | 25 | 14.5 |
| System design | 0.35 | 15 | 5.25 |
| Practical scenarios | 0.50 | 15 | 7.5 |
| Mock interviews | 0.45 | 15 | 6.75 |
| Revision consistency | 0.80 | 5 | 4.0 |
| **Total** | | **100** | **53.5, shown as 54** |

**Display rules**

- Unmeasured parts earn 0 points and read "not yet measured". The rest is not scaled up, because that would inflate the score.
- Bands: under 40 building, 40 to 69 progressing, 70 to 84 nearly ready, 85 and over ready. "Ready" also needs at least 25 of the 29 checks met.
- Reading and manual ticks add nothing. Self-rated mocks count at 80% of their value, because nobody else judged them.
- Weights, target and bands are proposals. They have not been compared with real interview results, and the screen says so.


## Annex C: evidence for the 29 readiness checks

Item text is from the source. The evidence rule is an addition. "Self-confirmed" is used only where the platform cannot judge, and is shown as such.

| # | Readiness item | Met when | Type | Features |
|---|---|---|---|---|
| 1 | Confident 2–3 minute self-introduction | Story saved, rehearsed aloud 3 times between 2 and 3 minutes | Self-confirmed with timer | NOTE-04 |
| 2 | Current project architecture explained end-to-end | Project architecture story complete and rehearsed | Self-confirmed | NOTE-04 |
| 3 | Biggest technical contribution prepared | Contribution story complete in STAR form | Self-confirmed | NOTE-04 |
| 4 | At least 2 production incidents prepared using STAR | Two incident stories complete in STAR form, not marked simulated | Measured count | NOTE-04 |
| 5 | Performance optimization story prepared | Performance story complete | Self-confirmed | NOTE-04 |
| 6 | Migration/upgrade story prepared | Migration story complete | Self-confirmed | NOTE-04 |
| 7 | Medium-level Java coding problems practiced | 25 medium Java problems solved without the editorial | Measured | CODE-05, CODE-07 |
| 8 | Java collections and concurrency understood deeply | Collections and concurrency topics all "understood" | Measured | PROG-02 |
| 9 | Spring Boot microservice design practiced | Microservice design exercise scored 60% or more | Measured | SDSN-03 |
| 10 | Microservice failure-handling patterns understood | Week 4 day 23 to 25 topics "understood" | Measured | PROG-02 |
| 11 | Docker image/container concepts understood | Day 36 topics "understood" | Measured | PROG-02 |
| 12 | Can write and explain a production Dockerfile | Dockerfile exercise passed, or question set scored 80% before Release 3 | Measured | LABS-08, QBNK-02 |
| 13 | Kubernetes Deployment/Service/Ingress understood | Day 39 and 40 topics "understood" | Measured | PROG-02 |
| 14 | Kubernetes probes, resources, HPA and rollback understood | Day 40 and 41 topics "understood" | Measured | PROG-02 |
| 15 | Can troubleshoot CrashLoopBackOff and ImagePullBackOff | Scenarios 2 and 3 scored 70% or more | Measured | LABS-04 |
| 16 | Jenkins pipeline/Jenkinsfile understood | Jenkins topics "understood" | Measured | PROG-02 |
| 17 | Can explain complete CI/CD pipeline | Spoken CI/CD answer rated Good or better twice | Self-rated | QBNK-05 |
| 18 | Can explain production deployment and rollback | Scenario 10 scored 70% or more | Measured | LABS-04 |
| 19 | Can troubleshoot production using logs/metrics | Three of scenarios 7, 8, 9 and 12 scored 70% or more | Measured | LABS-04 |
| 20 | System design completed within 35–45 minutes | One timed design finished in 45 minutes with 60% or more | Measured | SDSN-04 |
| 21 | Complex SQL and index concepts practiced | 10 SQL problems solved and index topics "understood" | Measured | LABS-01, PROG-02 |
| 22 | Angular architecture and RxJS prepared | Day 53 topics "understood" | Measured | PROG-02 |
| 23 | Practical Python scripting/API prepared | Day 54 topics "understood" and the script exercise done | Measured, script self-confirmed until Release 3 | PROG-02, EXEC-06 |
| 24 | 6 STAR behavioral stories ready | Six STAR stories complete | Measured count | NOTE-04 |
| 25 | Reason for company change prepared | Reason for change story complete and rehearsed | Self-confirmed | NOTE-04 |
| 26 | 4 technical mock interviews completed | Four technical mocks finished | Measured | MOCK-01, MOCK-04 |
| 27 | 2 system-design mocks completed | Two system design mocks finished | Measured | MOCK-02, SDSN-04 |
| 28 | Docker/Kubernetes/Jenkins production mock completed | One production mock finished | Measured | MOCK-02 |
| 29 | All major weak areas revised | Weak topic list empty, or each item recalled once in 14 days | Measured | ANLY-04, REVN-04 |

## Annex D: production scenario catalogue

21 scenarios. 1 to 12 are the checklist scenarios with their source text and are mandatory for LABS-04. 13 to 21 are the examples in the brief that the checklist does not cover. Scenarios 10 to 12 are guided walkthroughs because their source text asks "how do you", not "what went wrong".

| # | Scenario | Key evidence supplied | Root cause in the sample case | Immediate mitigation | Permanent fix and prevention |
|---|---|---|---|---|---|
| 1 | Production deployment failed — explain your investigation from Jenkins to Kubernetes. | Jenkins stage log, image tag list, rollout status, events | Pipeline pushed a new tag but the manifest kept a mutable old tag, so the rollout timed out | Roll back to the last good revision | Immutable tags, rollout check as a pipeline gate |
| 2 | Pod is in CrashLoopBackOff — identify the likely causes and debugging steps. | Previous container log, exit code, environment list | Required variable missing, so Spring fails at startup | Restore the ConfigMap key and restart | Validate configuration properties at build and at startup |
| 3 | Pod is in ImagePullBackOff — explain how you would troubleshoot it. | Pod events, image reference, pull secret | Registry credential expired | Renew the pull secret | Monitor credential age, use workload identity where available |
| 4 | Docker image works locally but fails in Kubernetes — investigate configuration/environment differences. | Local run command, pod spec, both environment sets | Service listens on localhost and expects a local file | Bind to all interfaces and mount the file | Test the image with the same settings as the cluster |
| 5 | Deployment is successful but API is unavailable — check Service, Ingress, readiness and networking. | Service selector, endpoints list, ingress rule, probe result | Label renamed in the Deployment but not in the Service selector | Correct the selector | Smoke test through the ingress after each release |
| 6 | Jenkins pipeline fails during Docker build or Kubernetes deployment — explain your approach. | Docker build log, kubectl output, agent disk use | Build agent disk full, layers not cleaned | Free space and rerun | Agent clean-up, disk alert, separate deploy credentials check |
| 7 | One Kubernetes pod has high CPU or memory — investigate and resolve. | CPU per pod, thread dump, request rate | One pod runs a tight retry loop after a lost connection | Remove the pod from traffic after taking a dump | Back-off with jitter, retry limits |
| 8 | Pod is OOMKilled — explain how you identify the cause and prevent recurrence. | Exit code 137, memory limit, heap settings, native memory | Heap set near the container limit, no room for metaspace and threads | Raise the limit or lower the heap | Size heap as a share of the limit, load test, alert at 85% |
| 9 | New deployment causes database connection pool exhaustion — investigate. | Hikari metrics, slow log, release difference | External call placed inside a transaction holds connections | Roll back | Move the call outside the transaction, add timeout and leak detection |
| 10 | How do you perform rolling deployment and rollback? | Deployment strategy, readiness probe, revision history | Walkthrough: surge and unavailable settings, database compatibility, undo | Pause or undo the rollout | Expand and contract schema changes |
| 11 | How do you manage secrets and environment-specific configuration? | Manifests for two environments, secret inventory | Walkthrough: separate configuration, secret store, rotation | Rotate an exposed secret first | Scan commits, limit access, audit reads |
| 12 | How do you monitor production after deployment? | Release dashboard, error rate, latency, alerts | Walkthrough: golden signals, comparison with the previous release, business checks | Roll back when the agreed threshold is passed | Service objectives, alert ownership, post-release window |
| 13 | Java heap memory issue | Heap trend, histogram, GC log | Static map used as a cache without a limit | Restart after taking a heap dump | Bounded cache, heap alert, soak test |
| 14 | Thread pool exhaustion | Thread dump, executor queue size, downstream latency | Unbounded wait on a slow service | Shorten timeouts and shed load | Bulkheads, bounded queues |
| 15 | Redis becomes unavailable | Connection errors, database load, circuit state | Cache failure treated as fatal and database overloaded | Serve from the database with a rate limit | Fallback path, request coalescing |
| 16 | RabbitMQ consumer stops processing messages | Queue depth, unacknowledged count, consumer log | One bad message is requeued forever | Move the message to the dead letter queue | Retry limit, dead letter alert |
| 17 | Duplicate message processing | Message identifiers, two payment rows, redelivery flag | Consumer finished the work but failed before acknowledging | Pause the consumer and correct data | Idempotency key with a unique constraint |
| 18 | Scheduler runs multiple times | Logs from three pods, schedule configuration | Each replica runs the job | Scale the job to one replica | ShedLock or a separate scheduled job |
| 19 | Slow REST API | Trace, SQL count, plan | Unindexed filter and an N+1 query | Add the index without blocking writes | Query count test, slow query alert |
| 20 | Database deadlock | Deadlock report, two transactions | Rows updated in opposite order | Retry the failed transaction | Consistent lock order, shorter transactions |
| 21 | Spring Boot migration issues | Startup errors, dependency tree | Library still built for the previous generation of APIs | Return to the previous release | Upgrade in steps, compatibility test in the pipeline |

**Rubric, the same for every scenario (100 points):** structured investigation 25, correct use of evidence 20, root cause 20, mitigation before repair 15, permanent fix and prevention 10, clear explanation 10. Naming the cause without evidence earns at most half of the root cause points.

## Annex E: Release 1 rules for Java

**Plans.** The order never changes. The full plans in Annex A appear when the other modules are released.

| Plan | Construction | Study time a day |
|---|---|---|
| 21 days | Two plan days in one | About 4 h |
| 42 days | The Java roadmap unchanged | About 2 h |
| 60 days | Three practice days after each week | About 1 h 30 |

**Java readiness score.** It uses the four parts of Annex B that Release 1 can measure, with their weights divided by 70. It is always called *Java readiness*, because it says nothing about Spring, SQL or system design.

| Part | Weight in Annex B | Weight for Java | Example value | Points |
|---|---|---|---|---|
| Technical concepts | 25 | 35.7 | 0.62 | 22.1 |
| Coding practice | 25 | 35.7 | 0.58 | 20.7 |
| Mock and timed interviews | 15 | 21.4 | 0.45 | 9.6 |
| Revision consistency | 5 | 7.1 | 0.80 | 5.7 |
| **Total** | **70** | **100** | | **58.2, shown as 58** |

A part that is released but has no evidence still earns 0. Only parts that do not exist yet are left out. When Release 3 adds the last part, the weights of Annex B apply again, and the page explains the change.

**Java readiness checks.** The first four are items 7, 8, 26 and 29 of the checklist. The rest are additions. "Ready" needs 85 points and at least 9 of the 10.

| # | Check | Met when |
|---|---|---|
| 1 | Medium-level Java coding problems practiced | 25 medium problems solved without the solution |
| 2 | Java collections and concurrency understood deeply | All these topics "understood" |
| 3 | 4 technical mock interviews completed | Four finished |
| 4 | All major weak areas revised | List empty, or each item recalled in the last 14 days |
| 5 | JVM and memory topics understood (added) | All these topics "understood" |
| 6 | Output prediction reliable (added) | 80% of the last 20 correct |
| 7 | Algorithm families covered (added) | Two problems solved alone in each of 8 families |
| 8 | SOLID and patterns applied in code (added) | 6 practical problems passed |
| 9 | Debugging practiced (added) | 6 bug problems solved without the solution |
| 10 | Timed coding interviews passed (added) | Two with 60% or more |

**Mastery levels.** Each topic is reached in order: *foundation* (explain it), *working* (use it in code), *senior* (explain internals, trade-offs and failures). A learner with 10 or more years of experience takes a short check first and can start at the level they pass. Nothing is locked.
