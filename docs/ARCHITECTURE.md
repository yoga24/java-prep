# Architecture

A React app that turns content files into pages. There is no server.

```text
content/java/*  ->  parse.ts  ->  content.ts  ->  pages  ->  one HTML file
                                                   |
                                             store.ts  ->  local storage of the browser
```

React 19, TypeScript and Vite. Two more libraries run in the app: Marked (Markdown) and highlight.js (code colors).

## Source files in `prepdesk/web/src`

| File | Task |
|---|---|
| `parse.ts` | Turns Markdown files into topics and questions. No browser code, so Node can test it |
| `content.ts` | Loads all content files at build time |
| `markdown.ts` | Text to HTML, code blocks with *Copy*, the four kinds of diagram |
| `store.ts` | Everything that is saved. Reads, cleans and writes the state |
| `search.ts` | Search index over topics, lessons, questions and notes |
| `router.ts` | Addresses after `#`, and scroll positions for *Back* |
| `App.tsx` | Frame, sidebar, search and settings windows, keyboard |
| `Topic.tsx` | Lesson, table of contents, quiz, next and previous topic |
| `Questions.tsx` | Question lists with filters, answers, self-rating |
| `Practice.tsx` | Practice rounds, one question at a time |
| `Pages.tsx` | Dashboard, daily checklist, notes |
| `ui.tsx`, `styles.css` | Shared parts and the design |

## Addresses

`#/`, `#/checklist`, `#/questions`, `#/practice`, `#/notes`, and for each topic `#/topic/<name>`, `…/questions` and `…/quiz`.

- `?s=<section>` opens a lesson at a section, `?q=<id>` opens a question.
- Lists take `topic`, `days` (such as `1-6`), `level`, `type` and `set` (`bookmarks`, `revision`, `open`, `notes`).
- Practice also takes `n`, the number of questions (0 means all), and `go=1` to start at once.

The daily plan uses these addresses as links.

## Saved data

One entry in local storage, `prepdesk.v1`: completed topics, checklist items, bookmarks, revision marks, ratings, notes, quiz answers, last position, open practice round, settings.

- A question is saved as `<topic>/<id>`, and a topic by its folder name without the number.
- Each change first reads the newest saved state, so two open tabs do not overwrite each other.
- Unknown or damaged values are dropped. If the whole entry cannot be read, a copy is kept in `prepdesk.v1.damaged`, and the app says so.
- Browsers keep separate data for each address. The file, `localhost` and a copy in another folder can each have their own progress. *Settings* has export and import.

## Decisions

| Decision | Reason |
|---|---|
| Everything in one HTML file of about 2.3 MB | Opens with a double click. A plugin in `vite.config.js` puts script and styles into the page |
| Addresses after `#` | Normal addresses do not work when a page is opened as a file |
| Content as Markdown and JSON | Readable, easy to compare, and checked by a program |
| Diagrams as text | They follow the theme and fit on a phone |
| A question type *output* hides its answer | The program is written twice in the file. The app shows only the output below the answer |

The full product design is in [prepdesk-docs](../prepdesk-docs/README.md). Decision ADR-26 there explains why milestone 1 has no server.
