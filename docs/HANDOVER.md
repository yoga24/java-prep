# Handover

For the next person or session that continues the work.

## Where things stand

Milestone 1 is complete. Nothing is half-finished. See [PROJECT_STATUS.md](PROJECT_STATUS.md) for numbers and known gaps.

## Start in five minutes

1. Read [AGENTS.md](../AGENTS.md).
2. In `prepdesk/`: `npm --prefix web ci`, then `npm --prefix web run dev`, and open http://localhost:5180.
3. Run the three checks listed in AGENTS.md.

Needed: Node 22.18 or newer for the tests, and JDK 25 for the Java examples.

## Good to know

- The code is at https://github.com/yoga24/java-prep, branch `main`. The built `web/dist/index.html` is committed on purpose, so that the app opens right after a download.
- `web/dist/index.html` is what the owner opens. **Build after every change**, or the change is not visible there.
- A test reads `prepdesk-docs/reference/checklist-source.md`. Keep `prepdesk/` and `prepdesk-docs/` next to each other.
- `prepdesk/backend/runner`, `content/problems` and `content/roadmaps` belong to milestone 2. The app does not use them. The tests of the runner need the `content/problems` folder at its present place, and macOS.
- The owner asked for no Docker, no PostgreSQL and no large frameworks, and for short answers.
- The project was moved here on 31 December 2026 from a temporary folder.

## Next

The owner decides. Suggestions are in [ROADMAP.md](ROADMAP.md).
