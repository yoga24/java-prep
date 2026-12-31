# 21 Testing strategy

## Priorities

Test most where a fault would destroy trust: wrong verdicts, lost work, leaked answers, escaped code and a false readiness score.

| Level | Covers | Tools |
|---|---|---|
| Unit | Scheduling, revision, scoring, state changes | JUnit, AssertJ, property-based tests |
| Module | One module with its events | Spring Modulith tests |
| Integration | Queries, migrations, constraints | A new H2 database for each test run. PostgreSQL once it is used |
| Contract | API and generated client, runner messages | OpenAPI comparison, shared message samples |
| Component | Forms, editor adapter, cards | Angular tests, Testing Library |
| Browser | Main journeys | Playwright |
| Sandbox | The 16 tests of document 14, for Java only in Release 1 | Own suite on the real runtime |
| Security | Permissions, headers, input, dependencies | Own tests, ZAP, image and secret scans |
| Accessibility | WCAG AA | axe, keyboard and VoiceOver by hand |
| Performance | NFR-01 to NFR-07 | k6, Lighthouse |
| Recovery | Kill, disk full, restore | Scripts |

Tool versions and licences were not checked while planning.

## Release 1 additions

| Area | Test |
|---|---|
| Hidden modules | With a module off: no navigation entry, no search result, no plan activity, and its API returns 404 |
| No dead controls | A browser test presses every visible control on every screen. Each must change the page, open something or explain why not |
| Dry run | Recorded steps are compared with a hand-checked table for one problem of each family. Recording must not change the result |
| Autocomplete | A fixed set of 100 cursor positions with expected suggestions, on each Java version |
| Problem types | Every bug problem starts red and ends green. Planted faults are caught by the reference tests |
| Concurrency problems | The known wrong solution must fail in at least 95 of 100 judged submissions |
| Extensible engine | A small test adapter is added without changing another module |
| Content | Every published problem has a passing validation record |

## Important cases

**Judging**

- Reference solutions pass every test on Java 17, 21 and 25.
- Known wrong solutions fail: at least two for each problem.
- The same solution run 20 times gives the same verdict.
- An infrastructure error never appears as a wrong answer.

**Schedule**

- For any set of missed days, order and prerequisites stay correct.
- No activity disappears without being listed.
- Changes of time zone and daylight saving do not lose a day.

**Readiness**

- The example in Annex B gives 53.5.
- Reading and manual ticks give 0.
- No action that shows learning lowers the score, except new misses.
- Weights that do not total 100 are refused.

**Privacy**

- For every endpoint: another user's identifier gives 404.
- Marked hidden values never appear in a response or log.
- Deleting a user leaves no personal row in any table.

**Recovery**

- Browser closed while typing: at most 1 second lost.
- Two devices change the same draft: both versions are kept.
- Runner stopped during a run: one retry, no leftovers.

## Browser journeys

1. Set up and start Day 1
2. Finish a day
3. Miss four days and reschedule
4. Solve a problem with one wrong attempt
5. Step through a dry run and jump back to a line
   SQL exercises follow in Release 2
6. Answer, miss and review a question
7. Complete the 30-minute mock and a timed coding interview
8. Write and find a note
9. Restore a draft after a crash
10. Work offline and synchronize
11. Export data
12. Restore a backup

## In the pipeline

| When | What | Target time |
|---|---|---|
| Each commit | Unit, module, component, format, secrets | Under 5 minutes |
| Before merging | Integration, contract, main journeys, accessibility | Under 15 minutes |
| Every night | All journeys, sandbox, dependencies, performance | Under 60 minutes |
| Before release | Restore, upgrade from the previous version, manual checks | Half a day |

## Content tests

Content fails import when code samples do not compile, a reference solution fails, a link is broken, a question has no answer, or a rubric does not total 100.

## Release gates

No open fault that loses data, leaks data or gives a wrong verdict. All sandbox tests pass. A restore succeeded within the last 31 days. New screens have been checked with the keyboard and a screen reader.
