/** Turns content files into data. No browser features here, so that Node can test it. */
export type Level = 'basic' | 'intermediate' | 'advanced';
export type Kind = 'concept' | 'tricky' | 'scenario' | 'output' | 'coding';
export interface Question { id: string; topic: string; title: string; level: Level; type: Kind; body: string; parts: { name: string; text: string }[] }
export interface QuizItem { q: string; code?: string; options: string[]; answer: number; why: string }
export interface Section { id: string; title: string; text: string }
export interface Topic {
  slug: string; order: number; title: string; day: string; minutes: number; summary: string; lesson: string;
  sections: Section[]; questions: Question[]; quiz: QuizItem[];
}

export const slugify = (s: string) => s.toLowerCase().replace(/[`'’"]/g, '').replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');

/** Splits at lines that start with the mark, but not inside code blocks. */
export function split(text: string, mark: string): { head: string; items: { title: string; text: string }[] } {
  const items: { title: string; lines: string[] }[] = [], head: string[] = [];
  let code = false;
  for (const line of text.split('\n')) {
    if (line.startsWith('```')) code = !code;
    if (!code && line.startsWith(mark)) items.push({ title: line.slice(mark.length).trim(), lines: [] });
    else (items.at(-1)?.lines ?? head).push(line);
  }
  return { head: head.join('\n').trim(), items: items.map(i => ({ title: i.title, text: i.lines.join('\n').trim() })) };
}

export function parseQuestions(topic: string, text: string): Question[] {
  return split(text, '## ').items.map(({ title, text }) => {
    const { head, items } = split(text, '### ');
    const field = (k: string) => head.match(new RegExp(`^${k}: (.*)$`, 'm'))?.[1].trim() ?? '';
    const body = head.replace(/^(id|level|type): .*\n?/gm, '').trim();
    let parts = items.map(i => ({ name: i.title, text: i.text }));
    const type = field('type') as Kind;
    // The answer to an output question repeats the program. Show only its output there.
    if (type === 'output') {
      const program = body.match(/^```java[^\n]*\n([\s\S]*?)^```/m)?.[1].trim();
      parts = parts.map(p => p.name !== 'Example' ? p : { ...p, name: 'Output', text: p.text.replace(/^```java[^\n]*\n([\s\S]*?)^```\n?/m, (all, c: string) => c.trim() === program ? '' : all).trim() })
        .map(p => p.name === 'Output' && p.text.includes('```java') ? { ...p, name: 'Example' } : p);
    }
    return { id: field('id'), topic, title, level: field('level') as Level, type, body, parts };
  });
}

export function parseTopic(folder: string, topic: string, questions: string, quiz: QuizItem[]): Topic {
  const m = topic.match(/^---\n([\s\S]*?)\n---\n/);
  const meta = Object.fromEntries((m?.[1] ?? '').split('\n').map(l => [l.slice(0, l.indexOf(':')).trim(), l.slice(l.indexOf(':') + 1).trim()]));
  const lesson = topic.slice(m?.[0].length ?? 0).trim(), slug = folder.replace(/^\d+-/, '');
  return {
    slug, order: parseInt(folder), title: meta.title, day: meta.day, minutes: Number(meta.minutes), summary: meta.summary, lesson,
    sections: split(lesson, '## ').items.map(s => ({ id: slugify(s.title), title: s.title, text: s.text })),
    questions: parseQuestions(slug, questions), quiz,
  };
}

/** The key under which progress of a question is saved. */
export const keyOf = (q: Question) => `${q.topic}/${q.id}`;
