# 09 Screen specifications

Each entry describes one mockup. Open [`mockups/index.html`](../mockups/index.html) for all of them, and [`devices.html`](../mockups/devices.html) for tablet and phone layouts of six screens. "S04 → S06" means that S04 leads to S06.

**Release 1 has 27 screens.** The other 7 keep their design and are marked with their release. Links to them are absent in Release 1.

Rules for every screen: skeleton shapes after 300 ms and text after 1 second, errors with a reference number, drafts kept on the device, focus moved to the page title after navigation. A control that cannot work is not shown.

## S01 Login and registration

**Purpose:** Let the owner sign in, or create the first account safely.

**Mockup:** [01-login.html](../mockups/01-login.html)

**Features:** IAM-01, IAM-02, IAM-03, IAM-05 (Release 4)

| Aspect | Description |
|---|---|
| Layout | Two halves: product statement, form. Form only below 1000 px. |
| Main components | Email, password, stay signed in, account creation, setup form on first run. |
| User actions | Sign in, create an account from an invitation, reset the password. |
| Navigation flow | Start → S02 for new users, last page or S04 for others. |
| Empty state | First run shows the setup form instead. |
| Loading state | Button shows progress and is locked. |
| Error state | One message for any wrong detail. Waiting time after repeated failures. |
| Responsive behavior | Single column. |
| Accessibility | Labels above fields, password manager support, errors linked to fields. |

## S02 User onboarding

**Purpose:** Collect just enough to suggest a plan.

**Mockup:** [02-onboarding.html](../mockups/02-onboarding.html)

**Features:** PROF-01

| Aspect | Description |
|---|---|
| Layout | One centered column, one question group for each step. |
| Main components | Progress, options, date field, live suggestion, summary of answers. |
| User actions | Answer, go back, skip. |
| Navigation flow | S01 → S03 → S04. |
| Empty state | Defaults are filled in. |
| Loading state | Suggestion updates in place. |
| Error state | Answers are kept on the device and sent again. |
| Responsive behavior | Options wrap, buttons stay at the bottom. |
| Accessibility | Step announced, option groups work with arrow keys. |

## S03 Preparation plan selection

**Purpose:** Compare plans by daily effort and choose.

**Mockup:** [03-plan-selection.html](../mockups/03-plan-selection.html)

**Features:** PROF-01, ROAD-02, ROAD-05, ROAD-08 (Release 2), ROAD-09 (Release 2), ROAD-10 (Release 2), JOBS-03 (Release 4)

| Aspect | Description |
|---|---|
| Layout | Three plan cards above, preview and fit below. |
| Main components | Plan card, warning, week preview, other ways to start. |
| User actions | Compare, choose, import, build. |
| Navigation flow | S02 or S05 → S04. |
| Empty state | No date: fit is replaced by an end date. |
| Loading state | Cards appear first, preview follows. |
| Error state | Preview failed: plan can still be chosen. |
| Responsive behavior | Cards in two columns, then one. |
| Accessibility | Cards form one choice group. Warnings are text. |

## S04 Main dashboard

**Purpose:** Answer "what should I do now?"

**Mockup:** [04-dashboard.html](../mockups/04-dashboard.html), [04-dashboard-dark.html](../mockups/04-dashboard-dark.html), [04-dashboard-states.html](../mockups/04-dashboard-states.html)

**Features:** ROAD-03, CONT-06, CONT-07, REVN-01, PROG-03, PROG-04, ANLY-02, ANLY-04, NOTF-01, CODE-12 (Release 2), ANLY-05 (Release 2), ANLY-06 (Release 2), JOBS-02 (Release 4)

| Aspect | Description |
|---|---|
| Layout | Main column for today, side column for status. |
| Main components | Continue, today's plan, weak topics, suggested problem, countdown, revision, progress, activity. |
| User actions | Continue, start an activity, start revision, adjust the plan, add or remove widgets. |
| Navigation flow | Home of the application → S06, S07, S10, S22, S24, S25. |
| Empty state | "No plan yet" with one button. |
| Loading state | Shapes of the content, text after 1 second. |
| Error state | Each widget fails alone. |
| Responsive behavior | Side column moves below, order stays. |
| Accessibility | Main action is first in reading order. Heatmap has a text summary. |

## S05 Learning roadmap

**Purpose:** Show the whole plan and its condition.

**Mockup:** [05-roadmap.html](../mockups/05-roadmap.html), [05-roadmap-full.html](../mockups/05-roadmap-full.html)

**Features:** ROAD-01, ROAD-04, ROAD-05, ROAD-07, ROAD-11, PROG-02, ROAD-08 (Release 2), ROAD-09 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Notice, six week cards, level table. The 8-week version adds the master checklist. |
| Main components | Week card, day chips, unfinished notice, level reached. |
| User actions | Open a day, preview a new schedule, change dates, export. |
| Navigation flow | S04 → S06, S03. |
| Empty state | No plan: link to S03. |
| Loading state | Week cards as shapes. |
| Error state | Saved copy with its time. |
| Responsive behavior | One column. Grid scrolls sideways. |
| Accessibility | Day state is in the label, not only the color. |

## S06 Daily learning checklist

**Purpose:** Work through one day.

**Mockup:** [06-daily-checklist.html](../mockups/06-daily-checklist.html)

**Features:** ROAD-01, ROAD-03, ROAD-04, ROAD-06, ROAD-07, ROAD-11, ASMT-01, CONT-10 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Task list with notes, side column for progress. |
| Main components | Tasks, status, notes, topic check, earlier items. |
| User actions | Start, finish, skip with a reason, note, move between days. |
| Navigation flow | S05 → S07, S10, S16, S17. |
| Empty state | Free day: suggests revision. |
| Loading state | Task shapes. |
| Error state | Tick is kept and sent later. |
| Responsive behavior | Skip moves into a menu. |
| Accessibility | Status changes are announced. |

## S07 Topic learning page

**Purpose:** Learn a topic at the right depth.

**Mockup:** [07-topic.html](../mockups/07-topic.html), [07-topic-dark.html](../mockups/07-topic-dark.html)

**Features:** CONT-01, CONT-02, CONT-03, CONT-04, CONT-06, CONT-07, NOTE-01, PROG-02, QBNK-05 (Release 2), AI-02 (Release 3), ANLY-06 (Release 2), AUDT-02 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Section list, article, tools. |
| Main components | 27 sections, seven modes, code, notes, progress, check. |
| User actions | Read, change mode, highlight, note, bookmark, copy, open code. |
| Navigation flow | S06 or search → S08, S10, S16. |
| Empty state | Section without text is hidden. |
| Loading state | Title first, then sections. |
| Error state | Failed section shows a retry, the rest stays. |
| Responsive behavior | Section list becomes a menu, tools go to the end. |
| Accessibility | Reading order equals visual order. Highlights are announced. |

## S08 Interactive concept visualization

**Purpose:** Show how a structure changes.

**Mockup:** [08-visualization.html](../mockups/08-visualization.html)

**Features:** CONT-05

| Aspect | Description |
|---|---|
| Layout | Picture left, explanation and controls right. |
| Main components | Table of buckets, step values, step list, controls. |
| User actions | Play, pause, step, restart. |
| Navigation flow | S07 ↔ S08. |
| Empty state | Topics without a visual show no link. |
| Loading state | Static first picture. |
| Error state | Numbered steps with still pictures. |
| Responsive behavior | Explanation below, controls stay at the bottom. |
| Accessibility | Text for each step, keyboard control, no automatic start. |

## S09 Coding problem library

**Purpose:** Find the right problem.

**Mockup:** [09-problem-library.html](../mockups/09-problem-library.html), [09-problem-library-states.html](../mockups/09-problem-library-states.html)

**Features:** CODE-01, CODE-19, CODE-12 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Suggestion, filters left, table right. |
| Main components | Filters, table, suggestion, random choice, assessment. |
| User actions | Filter, sort, open, random, mark for revision. |
| Navigation flow | S04, S06 → S10. |
| Empty state | Names the filter to remove. |
| Loading state | Table rows as shapes. |
| Error state | Runner notice. Reading and drafts still work. |
| Responsive behavior | Filters open as a sheet, rows become cards. |
| Accessibility | Sortable headers, result count announced. |

## S10 Coding editor

**Purpose:** Solve a problem in a real editor.

**Mockup:** [10-coding-editor.html](../mockups/10-coding-editor.html), [10-coding-editor-dark.html](../mockups/10-coding-editor-dark.html), [10-coding-editor-states.html](../mockups/10-coding-editor-states.html)

**Features:** CODE-02, CODE-03, CODE-04, CODE-05, CODE-07, CODE-09, CODE-10, CODE-11, CODE-18, CODE-19, EXEC-01, EXEC-02, EXEC-04, AI-04, EXEC-06 (Release 3)

| Aspect | Description |
|---|---|
| Layout | Problem left, editor right, console below, actions on top. |
| Main components | Statement, hints, editor, tests, timer, save state. |
| User actions | Run, submit, stop, format, reset, hint, change language. |
| Navigation flow | S09 → S11, S12. |
| Empty state | Starter code. |
| Loading state | Each stage with its name. |
| Error state | Infrastructure error is not counted. Drafts stay on the device. |
| Responsive behavior | Tabs for problem, code and result. Light editing on phones. |
| Accessibility | Leave the editor with Esc then Tab. Verdict announced. |

## S11 Coding execution results

**Purpose:** Explain the result and the next step.

**Mockup:** [11-execution-results.html](../mockups/11-execution-results.html)

**Features:** CODE-05, CODE-06, CODE-09, CODE-13, CODE-17, EXEC-01, EXEC-05

| Aspect | Description |
|---|---|
| Layout | Verdict on top, failing test, groups, measurements. |
| Main components | Verdict, comparison, test groups, measured values, own estimate, next hint. |
| User actions | Return to code, next hint, mark for revision. |
| Navigation flow | S10 → S10, S12, S07. |
| Empty state | Before the first run: explains Run and Submit. |
| Loading state | Progress by test. |
| Error state | Shows whether the attempt was counted. |
| Responsive behavior | Blocks in one column. |
| Accessibility | Differences marked with + and −, not only color. |

## S12 Submission history

**Purpose:** Compare attempts over time.

**Mockup:** [12-submission-history.html](../mockups/12-submission-history.html)

**Features:** CODE-08, CODE-14 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Table above, comparison below. |
| Main components | Attempts, help used, versions, code comparison. |
| User actions | Choose two, compare, restore, download. |
| Navigation flow | S10 → S10. |
| Empty state | "No submissions yet" and a button. |
| Loading state | Table shapes. |
| Error state | Comparison fails, list stays. |
| Responsive behavior | Comparison changes to one column. |
| Accessibility | Changes are listed as text before the code. |

## S13 SQL playground (Release 2)

**Purpose:** Practice SQL on real data.

**Mockup:** [13-sql-playground.html](../mockups/13-sql-playground.html)

**Features:** EXEC-03 (Release 2), LABS-01 (Release 2), LABS-02 (Release 2), LABS-03 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Schema, query and results, task. |
| Main components | Schema, editor, results, comparison, plan, reset. |
| User actions | Run, reset, save, compare, change engine. |
| Navigation flow | S06 or S14 list → S16. |
| Empty state | Sample query is ready. |
| Loading state | "Preparing your database". |
| Error state | Database message with its position. |
| Responsive behavior | Schema and task become tabs. |
| Accessibility | Result table has headers. Plan has a text form. |

## S14 Spring Boot development lab (Release 2)

**Purpose:** Repair a realistic project.

**Mockup:** [14-spring-lab.html](../mockups/14-spring-lab.html)

**Features:** LABS-06 (Release 2), LABS-07 (Release 3), LABS-08 (Release 3)

| Aspect | Description |
|---|---|
| Layout | Task left, editor right, tests below. |
| Main components | Task, files, tests, SQL log, build output, reset. |
| User actions | Edit, run tests, reset, hint. |
| Navigation flow | S06 → S07. |
| Empty state | Start files are ready. |
| Loading state | Build stages with time. |
| Error state | Build errors separate from infrastructure errors. |
| Responsive behavior | Reading only on phones. |
| Accessibility | Test results as a list with states. |

## S15 Production troubleshooting simulator (Release 3)

**Purpose:** Practice incident thinking.

**Mockup:** [15-production-simulator.html](../mockups/15-production-simulator.html)

**Features:** LABS-04 (Release 3), LABS-05 (Release 3)

| Aspect | Description |
|---|---|
| Layout | Situation and evidence left, decisions right. |
| Main components | Situation, logs, metrics, configuration, steps, decision, notes. |
| User actions | Open evidence, note, choose mitigation, state a diagnosis. |
| Navigation flow | S06 → S23, S19. |
| Empty state | Catalogue with the 12 checklist scenarios first. |
| Loading state | Evidence loads by tab. |
| Error state | One item missing: scenario continues without it. |
| Responsive behavior | Decisions become a tab. |
| Accessibility | Charts have a table. Logs are text. |

## S16 Interview question bank

**Purpose:** Recall before reading the answer.

**Mockup:** [16-question-bank.html](../mockups/16-question-bank.html)

**Features:** QBNK-01, QBNK-02, QBNK-03, QBNK-04, ASMT-01, QBNK-05 (Release 2)

| Aspect | Description |
|---|---|
| Layout | List left, question right. |
| Main components | Filters, question, answer field, recording, history. |
| User actions | Answer, reveal, rate, follow up, bookmark. |
| Navigation flow | S06, S24 → S07, S22. |
| Empty state | Suggests a filter to relax. |
| Loading state | Question shape. |
| Error state | Answer is kept and sent once. |
| Responsive behavior | List and question are separate pages. |
| Accessibility | Reveal moves focus to the answer. |

## S17 Mock interview setup

**Purpose:** Set up the right interview quickly.

**Mockup:** [17-mock-setup.html](../mockups/17-mock-setup.html)

**Features:** MOCK-01, MOCK-02 (Release 2), MOCK-05 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Form left, summary right. |
| Main components | Type, partner, length, level, technologies, choice, papers. |
| User actions | Set up, start, print. |
| Navigation flow | S06, S19 → S18. |
| Empty state | Defaults from profile and weak topics. |
| Loading state | Summary updates. |
| Error state | Too few questions: shorter interview offered. |
| Responsive behavior | Summary goes to the end with the button. |
| Accessibility | Option groups with names. |

## S18 Mock interview session

**Purpose:** Practice under real conditions.

**Mockup:** [18-mock-session.html](../mockups/18-mock-session.html), [18-mock-session-interviewer.html](../mockups/18-mock-session-interviewer.html)

**Features:** MOCK-01, MOCK-03 (Release 2), MOCK-06 (Release 4), MOCK-07 (Release 3), AI-05 (Release 3)

| Aspect | Description |
|---|---|
| Layout | One question in the center, plan at the side. Separate interviewer page. |
| Main components | Question, timer, answer, speaking time. Interviewer: expected points, rating, notes, follow-ups. |
| User actions | Answer, skip, pause, end. Interviewer: rate, note, hint. |
| Navigation flow | S17 → S19. |
| Empty state | Not started: rules and a microphone test. |
| Loading state | Next question is ready in advance. |
| Error state | Continue with typing, resume within 24 hours. |
| Responsive behavior | Question, then controls. |
| Accessibility | Time announced at 10, 5 and 1 minutes. |

## S19 Interview evaluation report

**Purpose:** Turn an interview into next steps.

**Mockup:** [19-evaluation-report.html](../mockups/19-evaluation-report.html)

**Features:** MOCK-01, MOCK-04 (Release 2), MOCK-05 (Release 2), MOCK-07 (Release 3), MOCK-08 (Release 2), SDSN-04 (Release 3), AI-03 (Release 3)

| Aspect | Description |
|---|---|
| Layout | Skills and answers left, summary right. |
| Main components | Skills with evidence, answers, revision items, comparison. |
| User actions | Repeat weak questions, print, open topic. |
| Navigation flow | S18 → S22, S17, S25. |
| Empty state | No interviews yet: 30-minute suggestion. |
| Loading state | Summary first. |
| Error state | Ratings missing: shown as "not scored". |
| Responsive behavior | Table becomes cards. |
| Accessibility | Ratings as numbers and words. |

## S20 System design workspace (Release 3)

**Purpose:** Practice design with a method.

**Mockup:** [20-system-design.html](../mockups/20-system-design.html)

**Features:** SDSN-01 (Release 3), SDSN-02 (Release 3), SDSN-03 (Release 3), SDSN-04 (Release 3), SDSN-05 (Release 3)

| Aspect | Description |
|---|---|
| Layout | 12 steps, canvas, tools. |
| Main components | Steps, canvas, components, capacity, text outline, timer. |
| User actions | Draw, connect, write, next step, export, versions. |
| Navigation flow | S06 → S19. |
| Empty state | Empty canvas with a starter shape. |
| Loading state | Steps before canvas. |
| Error state | Written steps work without the canvas. |
| Responsive behavior | Canvas for viewing and small edits. |
| Accessibility | Text outline, add shapes without dragging. |

## S21 AI learning assistant (Release 3)

**Purpose:** Give optional help in context.

**Mockup:** [21-ai-assistant.html](../mockups/21-ai-assistant.html)

**Features:** AI-02 (Release 3), AI-03 (Release 3), AI-05 (Release 3), AI-06 (Release 3), AI-08 (Release 3)

| Aspect | Description |
|---|---|
| Layout | Conversation left, options right. Also a side panel. |
| Main components | Context, messages, sources, usage, consent. |
| User actions | Ask, follow up, make a card, report, delete. |
| Navigation flow | S07, S10, S16 → S22. |
| Empty state | Off: explains what it does and what is sent. |
| Loading state | Text arrives in parts, can be stopped. |
| Error state | Question is kept, retry. |
| Responsive behavior | Full page. |
| Accessibility | New text announced once it is complete. |

## S22 Flashcard revision

**Purpose:** Review due items quickly.

**Mockup:** [22-flashcards.html](../mockups/22-flashcards.html)

**Features:** REVN-01, REVN-02, REVN-03, REVN-04, REVN-05 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Card in the center, details right. |
| Main components | Card, rating, interval, collections, sheet. |
| User actions | Show, rate, undo, edit, end. |
| Navigation flow | S04 → S07. |
| Empty state | "Nothing due" and the next date. |
| Loading state | Next card is ready. |
| Error state | Rating is kept offline. |
| Responsive behavior | Card and rating fill the page. |
| Accessibility | Keyboard only is possible. Answer announced. |

## S23 Personal notes

**Purpose:** Keep notes and prepare stories.

**Mockup:** [23-notes.html](../mockups/23-notes.html)

**Features:** NOTE-01, NOTE-02, LABS-05 (Release 3), NOTE-03 (Release 2), NOTE-04 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Library, editor, story checklist. |
| Main components | Folders, tags, editor, STAR fields, rehearsal, follow-ups. |
| User actions | Write, link, tag, rehearse, export, restore. |
| Navigation flow | S07, S15 → S25. |
| Empty state | Story templates. |
| Loading state | List first. |
| Error state | Both versions after a conflict. |
| Responsive behavior | Library, then editor. |
| Accessibility | Toolbar works with the keyboard. |

## S24 Progress analytics

**Purpose:** Show trends that lead to action.

**Mockup:** [24-analytics.html](../mockups/24-analytics.html)

**Features:** QBNK-04, REVN-04, PROG-01, PROG-03, ANLY-01, ANLY-04, ANLY-05 (Release 2), ADMN-06 (Release 4)

| Aspect | Description |
|---|---|
| Layout | Four figures, charts, weak topics. |
| Main components | Figures, accuracy, mastery, weak topics, activity. |
| User actions | Change period, table view, practice. |
| Navigation flow | S04 → S16, S09, S22. |
| Empty state | Explains what appears after the first week. |
| Loading state | Figures first. |
| Error state | Failed chart keeps its table. |
| Responsive behavior | One column, figures in two. |
| Accessibility | Table for every chart. |

## S25 Interview readiness dashboard

**Purpose:** Answer "am I ready for Java questions?" honestly.

**Mockup:** [25-readiness.html](../mockups/25-readiness.html)

**Features:** PROG-01, ANLY-02, ANLY-03

| Aspect | Description |
|---|---|
| Layout | Calculation and score, then 10 Java checks. All 29 checks from Release 3. |
| Main components | Score, parts, weights, checks, best next step. |
| User actions | Open a part, change weights, confirm, follow a next step. |
| Navigation flow | S04 → S33, S17, S10. |
| Empty state | "Not yet measured" for each part. |
| Loading state | Last score with its date. |
| Error state | Same, with the reason. |
| Responsive behavior | Table scrolls, checks in one column. |
| Accessibility | Score as text. Each check has its state in words. |

## S26 Job application tracker (Release 4)

**Purpose:** Connect applications with preparation.

**Mockup:** [26-job-tracker.html](../mockups/26-job-tracker.html)

**Features:** AI-06 (Release 3), REVN-05 (Release 2), JOBS-01 (Release 4), JOBS-02 (Release 4), JOBS-03 (Release 4), JOBS-04 (Release 4)

| Aspect | Description |
|---|---|
| Layout | Next interview, board, skills, questions. |
| Main components | Board, table, calendar, skills, questions, offers. |
| User actions | Add, move, schedule, match, record questions. |
| Navigation flow | S04 → S03, S16. |
| Empty state | One example that can be removed. |
| Loading state | Columns as shapes. |
| Error state | Card returns to its place. |
| Responsive behavior | List by status. |
| Accessibility | Move by menu as well as by dragging. |

## S27 Profile and settings

**Purpose:** Control the experience and the data.

**Mockup:** [27-settings.html](../mockups/27-settings.html)

**Features:** IAM-06, PROF-02, PROF-03, CODE-03, CODE-18, AI-01, AI-07, NOTF-01, IAM-05 (Release 4), ROAD-10 (Release 2), AI-08 (Release 3)

| Aspect | Description |
|---|---|
| Layout | Section list, settings. |
| Main components | Profile, plan, editor, reminders, AI, sessions, data. |
| User actions | Change, preview, export, delete. |
| Navigation flow | Everywhere → S03. |
| Empty state | Defaults. |
| Loading state | Section shapes. |
| Error state | Value returns and the reason is shown. |
| Responsive behavior | Sections are separate pages. |
| Accessibility | Changes announced as saved. |

## S28 Administration dashboard

**Purpose:** Keep the installation healthy.

**Mockup:** [28-administration.html](../mockups/28-administration.html)

**Features:** IAM-02, IAM-04, CONT-01, CONT-09, CONT-11, EXEC-04, EXEC-07, AI-01, AI-07, ADMN-02, ADMN-03, ADMN-04, AUDT-01, ADMN-01 (Release 4), ADMN-06 (Release 4), AUDT-02 (Release 2), AUDT-03 (Release 4)

| Aspect | Description |
|---|---|
| Layout | Status, tables, attention list. |
| Main components | Health, execution, Java versions, content packs, backup, modules, restore test. |
| User actions | Back up, open a report, change modules. |
| Navigation flow | Administration. |
| Empty state | New installation: setup checklist. |
| Loading state | Each status on its own. |
| Error state | Unknown is shown as unknown. |
| Responsive behavior | Status first. |
| Accessibility | States in words. |

## S29 Content management (Release 2)

**Purpose:** Write, check and publish content.

**Mockup:** [29-content-management.html](../mockups/29-content-management.html)

**Features:** CONT-08 (Release 2), ASMT-02 (Release 2), ADMN-05 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Editor and list, workflow right. |
| Main components | Editor, changes, checks, workflow, list. |
| User actions | Edit, compare, submit, approve, publish. |
| Navigation flow | S28 → S07 preview. |
| Empty state | Import a pack or create a topic. |
| Loading state | List first. |
| Error state | Checks list each problem. |
| Responsive behavior | Reading and approving only. |
| Accessibility | Comparison marked with + and −. |

## S30 Mobile learning experience

**Purpose:** Make short moments useful.

**Mockup:** [30-mobile.html](../mockups/30-mobile.html)

**Features:** CONT-02, CODE-02, REVN-03, CONT-10 (Release 2)

| Aspect | Description |
|---|---|
| Layout | Three phone views: today, reading, revision. |
| Main components | Continue, day list, reading modes, cards, offline state. |
| User actions | Continue, tick, read, rate, download. |
| Navigation flow | Bottom bar between main areas. |
| Empty state | As on desktop. |
| Loading state | Saved content first. |
| Error state | Offline label, changes wait. |
| Responsive behavior | Designed for 360 to 640 px. |
| Accessibility | Targets at least 40 px, text can grow to 200%. |

## S31 Dry run and algorithm visualization

**Purpose:** Show what the code really does, step by step.

**Mockup:** [31-dry-run.html](../mockups/31-dry-run.html)

**Features:** CODE-15, CODE-16, EXEC-08

| Aspect | Description |
|---|---|
| Layout | Code and controls left, drawing, variables and table right. |
| Main components | Code with the current line, step controls, drawing, variables, collections, table, input. |
| User actions | Play, step, jump to a line, change the input, switch between my code and an approach. |
| Navigation flow | S10, S11, S32 → S31 → S10. |
| Empty state | Uses the first example until I enter my own input. |
| Loading state | "Recording a run", with a stop button. |
| Error state | Recording failed: the reason is shown and a normal run is still possible. |
| Responsive behavior | Drawing first, then code, controls stay at the bottom. |
| Accessibility | Each step has a sentence, full keyboard control, no automatic start. |

## S32 Solution approaches and complexity

**Purpose:** Compare solutions and explain their complexity.

**Mockup:** [32-approaches.html](../mockups/32-approaches.html)

**Features:** CODE-10, CODE-17

| Aspect | Description |
|---|---|
| Layout | Comparison and code left, my estimate and measurements right. |
| Main components | Approach table, code, explanation, estimate, measurements, follow-up question. |
| User actions | Estimate, compare, dry run an approach, continue with the next activity. |
| Navigation flow | S11 → S32 → S31, S06. |
| Empty state | One approach only: the comparison is absent. |
| Loading state | Table first, then code. |
| Error state | Measurements missing: the explanation stays. |
| Responsive behavior | One approach at a time, chosen with tabs. |
| Accessibility | Real table headers, complexity written in words for screen readers. |

## S33 Timed coding interview

**Purpose:** Practice coding under interview conditions.

**Mockup:** [33-timed-coding.html](../mockups/33-timed-coding.html)

**Features:** CODE-11, CODE-13

| Aspect | Description |
|---|---|
| Layout | Setup and history list first, then problem left and editor right with a clock. |
| Main components | Clock, problem tabs, editor, tests, progress, report. |
| User actions | Set up, start, run, submit, change problem, finish. |
| Navigation flow | S17, S25 → S33 → S11 for the report. |
| Empty state | No attempt yet: suggests two problems in 45 minutes. |
| Loading state | Problems are loaded before the clock starts. |
| Error state | Runner problem: the clock pauses and the pause is recorded. |
| Responsive behavior | Reading and light editing, with a warning before starting on a phone. |
| Accessibility | Time announced at 10, 5 and 1 minutes, extra time can be set before starting. |

## S34 AI code review

**Purpose:** Give optional advice on code that the tests have judged.

**Mockup:** [34-ai-code-review.html](../mockups/34-ai-code-review.html)

**Features:** AI-04

| Aspect | Description |
|---|---|
| Layout | Code and comments left, summary and data sent right. |
| Main components | Code, comments by line, summary, question, data sent, cost. |
| User actions | Request, delete, report a comment, add to revision. |
| Navigation flow | S11, S12 → S34 → S22. |
| Empty state | AI is off: the page is absent. First use asks for consent. |
| Loading state | Text arrives in parts and can be stopped. |
| Error state | Provider or limit problem: the reason is shown and nothing else is affected. |
| Responsive behavior | Comments below the code. |
| Accessibility | Comments name their line in text, new text announced once complete. |
