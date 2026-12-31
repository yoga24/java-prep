# Learning content

The app reads everything in `java/`. No text lives in the app's code.

```text
java/09-hashmap-internals/
  topic.md        the lesson
  questions.md    interview questions with answers
  quiz.json       self-assessment
```

The number sets the order. The rest of the folder name is the topic's permanent address: do not rename it, because saved progress points to it. The same is true for the `id` of a question.

## topic.md

Starts with a header, then exactly these sections in this order:

```text
---
title: HashMap internals
day: 3
minutes: 45
summary: One sentence that says what the reader will be able to explain.
---
## In simple words
## In detail
## Internal working
## Real-world examples
## Code walkthrough
## Advantages and disadvantages
## Comparison
## Common mistakes
## Best practices
## Production scenarios
## Quick revision
```

- *Code walkthrough* has a program and a numbered explanation of it.
- *Comparison* has at least one table.
- `###` headings are welcome inside a section.

## questions.md

```text
## What happens when two keys land in the same bucket?
id: same-bucket
level: basic            (basic, intermediate or advanced)
type: concept           (concept, tricky, scenario, output or coding)

Optional text or code that belongs to the question. Needed for output and coding.

### Short answer        what you would say in the first 20 seconds
### Explanation         the depth a senior interviewer expects
### Example             code, where it helps
### Solution            only for coding questions, instead of Example
### Remember            bullets
### Common wrong answers  bullets: what people say, and why it is wrong
### Follow-ups          bullets: **Question?** Short answer.
```

Each topic has at least 16 questions: 3 basic, 5 intermediate, 4 advanced; and among them 2 tricky, 2 scenario, 3 output and 2 coding.

## quiz.json

At least 8 entries: `{"q": "...", "code": "...", "run": true, "options": ["...", "...", "...", "..."], "answer": 0, "why": "..."}`. `code` and `run` are optional. With `run`, the program's output must equal the correct option. Inline code uses backticks.

## Java code

Every block is checked with `java tools/CheckContent.java`. The word after `java` says how:

| Block | Check |
|---|---|
| `java run` | Complete program with `class Main` and all imports. It is run, and the next `text` block must be exactly its output. An uncaught exception adds the first line of the error output |
| `java run varies` | Is run, but the output may differ each time |
| `java` | Must compile, as a file, as members of a class or as statements. Common `java.*` imports are added |
| `java error` | Must **not** compile |
| `java fragment` | Not checked. Only for code that needs a framework |

## Diagrams

A `diagram` block has a kind and a caption. Diagrams are drawn by the app.

~~~~text
```diagram flow From key to bucket
key.hashCode() -> mix high bits -> (n - 1) & hash -> bucket
bucket -[empty]-> new entry
```
```diagram cells A table with 8 buckets          first column is the row's label, *stars* highlight
index | 0 | 1 | 2 | 3
entry |   | *"FB" → "Ea"* | | "x"
```
```diagram tree Exception types                   two spaces for each level
Throwable
  Error
  Exception
```
```diagram layers Memory areas                    Title: text, one box per line
Heap: objects, shared by all threads
Stack: one for each thread
```
~~~~
