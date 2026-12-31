# Working on PrepDesk

Rules for anyone who changes this project, human or AI. Read [docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md) and [docs/HANDOVER.md](docs/HANDOVER.md) first.

## Scope

- Current work: **milestone 1**, Java learning content, interview questions and the learning experience.
- Until the owner asks for it, do not add: a backend, Spring Boot, Angular, a database, a Java compiler or code editor, Docker, accounts, or AI services.
- The app must work from one HTML file without a server.
- No placeholders, no empty topics, no buttons without a function, no hints at features that do not exist yet.

## Protect

- **Saved progress.** Never rename a topic folder (after its number), a question `id`, or a plan item `id`. Never change the storage key `prepdesk.v1` or its format without converting old data.
- **The checklist.** Days 1 to 11 in `plan.json` keep the exact wording and order of the owner's checklist. A test compares them.
- **Existing work.** Look at a file before you replace it. Keep changes you did not make.

## Conventions

- Text for learners lives in `prepdesk/content/java`, never in the app code. Follow [docs/CONTENT_GUIDE.md](docs/CONTENT_GUIDE.md).
- Reuse the parts in `ui.tsx`, the CSS variables at the top of `styles.css`, and the functions in `store.ts`. Add a library only if the browser and the existing ones cannot do the job.
- Every screen works from 360 pixels wide, in light and dark, and with the keyboard.

## Before you call something done

Run from `prepdesk/`:

| Check | Command | Expected |
|---|---|---|
| Types and build | `npm --prefix web run build` | No errors |
| App tests | `npm --prefix web test` | All pass |
| Java examples (JDK 25) | `cd content && java tools/CheckContent.java` | `0 problems` |

For changes on screen, also open the page in a browser. Run the examples of concurrency topics several times.

After significant work, update `docs/PROJECT_STATUS.md`, `docs/HANDOVER.md` and `CHANGELOG.md`. Write down only what you checked, and name what you did not.
