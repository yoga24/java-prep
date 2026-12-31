# PrepDesk

Java interview preparation: lessons, interview questions with full answers, quizzes and a daily checklist. It works without a server and without an account.

Milestone 1 has 23 topics, 483 interview questions (66 of them coding) and 229 quiz questions. All 515 example programs were run with JDK 25, and their output matches the text.

## Start

Open `web/dist/index.html` with a double click. The whole app is in this one file.

To change content or code, start it from this folder instead:

```bash
npm --prefix web install
```

```bash
npm --prefix web run dev
```

Then open http://localhost:5180. Changes in `content/java` appear at once.

The double-clicked file and the address above count as two different places for the browser, so each has its own progress. *Settings → Export* and *Import* move progress from one to the other.

## Build and check

| Task | Command |
|---|---|
| Build `web/dist/index.html` | `npm --prefix web run build` |
| Test the app | `npm --prefix web test` |
| Compile and run every Java example | `cd content && java tools/CheckContent.java` |

The last one needs JDK 25.

## Folders

| Folder | Content |
|---|---|
| `content/java` | Topics and the daily plan. The format is in [content/README.md](content/README.md) |
| `web` | The app: React, TypeScript, Vite |
| `backend/runner`, `content/problems`, `content/roadmaps` | Earlier work, kept for milestone 2. The app does not use it |

## Where progress is stored

Completed topics, bookmarks, ratings, notes and quiz results are in the local storage of your browser. Clearing the browser's site data deletes them, so export a copy from time to time. Nothing is sent anywhere.
