# 08 UI/UX design system

The tokens below are used in [`mockups/styles.css`](../mockups/styles.css), so the mockups are the visual reference.

## Character

A calm workbench for a tired professional at nine in the evening. Dark navy frames the work, one teal action leads the way, and nothing competes with the text or the code.

**Avoid:** gradients, decorative pictures, oversized cards, animated counters, and praise for trivial actions.

## Color

| Token | Light | Dark | Use |
|---|---|---|---|
| `bg` | `#f3f5f7` | `#0f172a` | Page |
| `surface` | `#ffffff` | `#182236` | Cards, panels |
| `sunken` | `#eef1f4` | `#111b2e` | Wells, tracks |
| `line` | `#d9dee5` | `#2c3a52` | Dividers |
| `line-strong` | `#b6bfca` | `#4a5b78` | Control borders |
| `text` | `#17202e` | `#e5eaf2` | Main text |
| `muted` | `#566274` | `#a3b0c4` | Secondary text |
| `nav` | `#0f1b33` | `#0a1122` | Navigation, brand |
| `accent` | `#0f766e` | `#2dd4bf` | Main action, selection, progress |
| `indigo` | `#4f46e5` | `#a5b4fc` | Information, second data series |
| `ok` | `#166534` | `#4ade80` | Passed |
| `warn` | `#92400e` | `#fbbf24` | Needs attention |
| `bad` | `#b91c1c` | `#fca5a5` | Failed, destructive |

- One filled teal button in each area. Everything else is outlined.
- Status always has a word, never color alone.
- Text contrast is at least 4.5:1, checked in both themes. Control borders meet 3:1 only on focus and selection. **To improve in development:** resting field borders are lighter than 3:1.

## Typography

| Style | Size and line | Weight | Use |
|---|---|---|---|
| Page title | 22/28 | 700 | One on each page |
| Section title | 15/20 | 700 | Cards |
| Body | 14/21 | 400 | Interface |
| Reading | 15/25, 16 on phones | 400 | Topics, at most 760 px wide |
| Small | 12/18 | 400 to 600 | Details |
| Figure | 30/33 | 700 | Main number, tabular digits |
| Code | 12.5/20, adjustable | 400 | JetBrains Mono |

The interface font is Inter, served locally. The mockups use it if it is installed, otherwise the system font. Sentence case everywhere.

## Space, shape and depth

- Steps: 4, 8, 12, 16, 24, 32. Card padding 14 to 16, gap between cards 14.
- Radius: 6 tags, 8 controls, 10 cards, 12 flashcards.
- Borders separate, not shadows. A shadow is used only for menus and dialogs.
- Controls are 34 px high, 40 on touch.

## Layout

| Width | Navigation | Content |
|---|---|---|
| 1000 px and wider | 224 px, can be collapsed to 60 | Up to three columns, 1,360 px at most |
| 640 to 999 | 60 px, icons | One or two columns |
| Under 640 | Bottom bar with five items | One column, main action first |

Coding, labs and design use the full width. Panels can be resized with the mouse or the keyboard, and sizes are remembered for each device.

## Components

| Component | Variants | Rules |
|---|---|---|
| Button | Main, standard, small, destructive | Verb first: "Submit for review" |
| Card | Standard, table inside, emphasized | No card inside a card |
| Tag | Neutral, accent, info, ok, warning, bad | Two words at most |
| Check | To do, in progress, done | Has a text label for screen readers |
| Option group | Single, multiple | Up to 8 options, otherwise a list |
| Table | Standard, selectable | Numbers use tabular digits. Scrolls sideways inside its card |
| Notice | Info, success, warning, error | What happened, whether work is safe, what to do |
| Tabs | Panel | Scroll on small screens |
| Code block | Read only, numbered, comparison | Copy button, scrolls inside |
| Progress bar | Accent, information, low | Always with a number |
| Flashcard | Front, back | Rating shows the next interval |
| Dialog | Confirm, form | Only for destructive or blocking decisions |
| Command search | Global | Grouped results, full keyboard use |
| Suggestion list | Below the cursor | At most 8 entries, type shown on the right. Arrow keys, Enter, Escape. Never takes focus from the editor |
| Step player | Back, play, next, position | Never starts by itself. Every step also has a sentence |
| Algorithm drawing | Array, list, tree, graph, map | Built from recorded steps. Current item is accent, compared item is indigo, each with a text label |
| Complexity estimate | Time, extra space | You estimate first. The answer and its reason appear afterward |
| Countdown | Interview | Announced at 10, 5 and 1 minutes. No flashing |

A module that is not released has no menu entry, card, button or "coming soon" text. If a control is there, it works.

Icons follow the Lucide style at 16 px with a 1.9 px line. Icons alone appear only in the collapsed navigation, where they have a tooltip and a label.

## Keyboard

| Keys | Action |
|---|---|
| Ctrl or Cmd K | Search |
| G then D, R, C, V | Dashboard, roadmap, coding, revision |
| Ctrl or Cmd Enter | Run |
| Ctrl or Cmd Shift Enter | Submit |
| Space, 1 to 4, U | Show answer, rate, undo |
| B, N | Bookmark, add note |
| ? | List of shortcuts |
| Esc then Tab | Leave the code editor |

Single-letter shortcuts can be turned off and never work while typing.

## Motion

120 to 180 ms for menus and panels, never for page content. With reduced motion, changes are immediate. Completing a week shows a short message, without confetti.

## Words

- Short, calm and direct. No blame and no hype.
- Errors: "We could not run your code. The attempt was not counted."
- Missed days: "3 activities are unfinished. They fit into Saturday."
- Avoid "simply", "just" and "oops".

## Accessibility

- WCAG 2.2 AA is the target. The mockups were checked only for text contrast and overflow.
- Headings in order, landmarks on every page, a skip link, visible focus with a 2 px ring.
- Editor: a clear way out with the keyboard, results announced politely.
- Charts have a table view and a text summary. The design canvas has a text outline.
- Dragging always has an alternative with buttons.
- Timers can be paused or extended, except in interview mode, which says so before starting.
