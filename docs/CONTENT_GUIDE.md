# Content guide

The exact file format and the checks are in [prepdesk/content/README.md](../prepdesk/content/README.md). `prepdesk/content/java/09-hashmap-internals` is a good example to copy from. This page is about quality.

## Questions

- Ask what interviewers really ask. Do not claim that a certain company asks it.
- Each question belongs to one topic. Search the app before you add one, so that no question appears twice.
- **Short answer:** two to four sentences that someone can say aloud.
- **Explanation:** why it works this way, what it costs, what changed between versions. Deep enough for someone with ten years of experience.
- **Common wrong answers:** what people say, and why it is wrong.
- **Follow-ups:** each with a real answer.
- Coding questions have a description, examples, a program that runs, and the complexity.
- Name the topic in the title, so that it makes sense in a list or a search result.

## Facts

- Text is valid for Java 25. Name the version in which something changed.
- Check a claim by running a program or reading the JDK source. If that is not possible and you are not sure, leave it out.
- No invented numbers, measurements or quotes. Preview features are called preview.
- Write your own text. Do not copy from books or sites.

## Language

- Plain English in short, complete sentences. Many readers are not native speakers.
- No filler, no hype, no idioms.
- Examples use orders, customers and payments, not `Foo` and `Bar`.

## Programs

- The output is the same in every run. Threads need special care: an example with bank accounts once printed a different line under load, because it depended on timing.
- If the output has to vary, mark the block `java run varies` and explain it in the text.
- Lines have at most 110 characters.

## A new topic

1. Create `<number>-<name>` with `topic.md`, `questions.md` and `quiz.json`.
2. Add it to `plan.json`. One item needs `"done": "<name>"`, so that completing the topic ticks it.
3. Run the checker, then the app tests. The tests find dead links and missing plan entries.
4. Read it in the app, also at phone width.
