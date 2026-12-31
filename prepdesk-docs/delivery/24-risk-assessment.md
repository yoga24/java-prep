# 24 Risk assessment

Score = likelihood × impact, each from 1 to 5. Judged for the first release on one Mac.

| # | Risk | L | I | Score | Response | Sign that it is happening |
|---|---|---|---|---|---|---|
| R1 | Content is not written in time | 5 | 4 | 20 | Java only, weeks 1 and 2 first, content written alongside development | Fewer than 4 topics a week |
| R2 | Building replaces preparing | 4 | 5 | 20 | Use the paper checklist now. Limit weekly building hours. First usable version early | Interview is near and no practice was done |
| R3 | Release 1 is large for one person | 4 | 4 | 16 | Nine milestones, usable after four. New ideas go to a later release | Milestone late by over 30% |
| R4 | macOS removes the sandbox tool, or containers do not work in Release 2 | 2 | 4 | 8 | Startup check that refuses to run code. Container test at the start of Release 2 | Startup check fails after a macOS update |
| R5 | Readiness score is misleading | 3 | 4 | 12 | Evidence only, visible calculation, clear warning | High score and a poor real interview |
| R6 | Submitted code escapes | 1 | 5 | 5 | Isolation layers, updates. Several users only in mode B or C | Unexpected traffic or processes |
| R7 | Data loss | 2 | 5 | 10 | Daily backups, second copy, monthly restore | Health page warning |
| R8 | Wrong tests give wrong verdicts | 3 | 4 | 12 | Reference and wrong solutions checked before publishing | Reports from the learner |
| R9 | One developer stops | 3 | 4 | 12 | Small releases, documents, content usable as plain files | No change for 4 weeks |
| R10 | Estimates are wrong | 4 | 3 | 12 | Review after the first slice | First slice takes over 90 hours |
| R11 | Framework support ends | 3 | 2 | 6 | Yearly upgrade, few dependencies | Support date less than 3 months away |
| R12 | Excalidraw is hard to maintain in Angular | 3 | 3 | 9 | One isolated component, own data format, X6 as an alternative | Updates break the wrapper twice |
| R13 | AI gives wrong advice | 4 | 3 | 12 | Advisory label, sources, sample tests, tests decide | Many reported answers |
| R14 | Content is copied without permission | 2 | 4 | 8 | Original writing, source noted, review step | Text matches a known site |
| R15 | Too many features make it confusing | 3 | 3 | 9 | Modules hidden until needed, one main action | Median start time over 15 seconds |
| R16 | Employer details in stories or AI requests | 3 | 4 | 12 | Reminder, filter, preview, local data | Names found in the preview |
| R17 | Recording a run does not work in the sandbox, or is too slow | 1 | 3 | 3 | Tested and works. The comparison with the debugger stays as an automatic test | A step differs from the debugger |
| R18 | Autocomplete is slow or incomplete | 2 | 2 | 4 | Tested and works, also inside Monaco. Repeat the 140 positions on every JDK or Monaco update, always optional | Over 200 ms, or wrong suggestions |
| R19 | The adapter contract fits only Java | 3 | 3 | 9 | A second test adapter from the start | Release 2 needs changes in other modules |

## The three to act on first

1. **R2:** decide how preparation and building share your week.
2. **R1:** decide who writes and who reviews content.
3. **R3:** stop after the first usable version and review before continuing.
