# 04 Non-functional requirements

All numbers are **proposed targets**. None has been measured, because nothing is built. The last column says how each will be verified. "Reference machine" means an Apple M5 with 24 GB of memory running Docker Compose.

| ID | Area | Requirement | Verification |
|---|---|---|---|
| NFR-01 | Performance | Read requests: 95% within 200 ms and 99% within 500 ms at 5 requests a second | Load test |
| NFR-02 | Performance | Dashboard usable within 1.5 seconds on a local network, 2.5 on simulated 4G | Lighthouse in the pipeline |
| NFR-03 | Performance | Java sample run returns within 4 seconds for 95%, including compile. Submission of 30 tests within 8 | Runner benchmark |
| NFR-04 | Performance | Typing in the editor shows within 50 ms for files up to 1,000 lines | Browser trace |
| NFR-05 | Performance | Initial JavaScript under 350 KB compressed. Editor, charts and canvas load on demand | Build budget fails the pipeline |
| NFR-06 | Scalability | First release: 5 users, 2 concurrent runs. Design limit without redesign: 500 users, 20 concurrent runs with separate runners | Load test at both levels |
| NFR-07 | Scalability | 1 million attempts and 5 million progress events keep NFR-01 | Test with generated data |
| NFR-08 | Reliability | No accepted submission is lost when any one process restarts | Kill tests for each process |
| NFR-09 | Reliability | Submitting twice with the same key creates one submission | Concurrency test |
| NFR-10 | Availability | Home use: starts with the machine and recovers within 2 minutes. Hosted: 99.5% a month | Restart test. Uptime record |
| NFR-11 | Availability | With runner or AI down, learning, notes and revision still work | Failure tests |
| NFR-12 | Accessibility | WCAG 2.2 level AA | Automated checks on each page, manual keyboard and screen reader test each release |
| NFR-13 | Security | OWASP ASVS level 2 for the application. Runner controls in document 16 | Checklist review, dependency and image scans |
| NFR-14 | Security | Rate limits: 300 requests a minute per user, 10 sign-in attempts a minute per address, 10 runs a minute | Automated test |
| NFR-15 | Security | All input is validated on the server. HTML from notes is cleaned with an allow list | Unit and fuzz tests |
| NFR-16 | Security | Sessions: 12 hours idle, 30 days maximum, new identifier after sign-in | Integration test |
| NFR-17 | Security | Secrets come from files or environment, never the repository or logs | Secret scan in the pipeline |
| NFR-18 | Privacy | Nothing leaves the installation unless AI, email or an external login is turned on | Network capture test |
| NFR-19 | Privacy | Export within 10 minutes. Deletion complete within 7 days, and gone from backups within 14 more | End-to-end test |
| NFR-20 | Maintainability | No cycles between modules and no access to another module's internals | Spring Modulith verification |
| NFR-21 | Testability | 80% branch coverage in rule-heavy packages: scheduling, revision, scoring, execution state | Coverage gate |
| NFR-22 | Observability | Every request and job has a trace identifier, returned in error messages | Integration test |
| NFR-23 | Observability | Alert when: no backup for 26 hours, a job waits over 60 seconds, disk is 85% full | Fault injection |
| NFR-24 | Backup | At most 24 hours of data lost, or 5 minutes when hosted with log archiving. Restored within 1 hour | Monthly restore on a copy |
| NFR-25 | Browsers | Latest two versions of Chrome, Edge, Firefox and Safari. iOS and Android current and previous | Cross-browser run |
| NFR-26 | Responsive | Works from 360 px wide. Coding on phones is reading and light editing | Visual tests at 360, 768, 1280 and 1440 |
| NFR-27 | Offline | Downloaded topics, today's checklist and due cards work offline for 7 days | Offline browser test |
| NFR-28 | Synchronization | A change appears on another open device within 10 seconds, or on focus | Two-browser test |
| NFR-29 | Recovery | Drafts: at most 1 second of typing lost in a browser crash and 5 seconds if the device is lost | Crash test |
| NFR-31 | Performance | Suggestions appear within 200 ms for 95% of requests. A dry run of a small input is ready within 3 seconds for 95% | Benchmark |
| NFR-32 | Extensibility | A new runtime adapter or content pack needs no change in another module | Test adapter in the pipeline |
| NFR-33 | Honesty | No placeholder page, imitated result or control without effect | Browser test that uses every visible control |
| NFR-30 | Errors | Failures say what happened, whether work is safe and what to do next | Review of every error state |

## Security and data requirements from the brief

| Requirement | Where it is designed |
|---|---|
| Rate limiting, validation, authentication, sessions | NFR-14 to 16, document 16 |
| Authorization checks | IAM-04, document 05 |
| Audit trails | AUDT-01 |
| Secret management | NFR-17, document 17 |
| Data export and deletion | PROF-03, NFR-19 |
| Backup strategy | ADMN-04, NFR-24, document 17 |
| Automatic draft recovery | CODE-04, NFR-29 |
| Idempotent submission | NFR-09, document 14 |
| Infrastructure failure handling | NFR-08, NFR-11, document 11 |

## Synchronization rules

| Data | Conflict rule |
|---|---|
| Activity status | Latest change wins |
| Code drafts and notes | Version check. Both versions are kept and shown |
| Card reviews and answers | Append only, with a client identifier, so nothing conflicts |
| Preferences | Latest change wins for each setting |
