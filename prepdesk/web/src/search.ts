import { slugify, split, type Topic } from './parse.ts';

export interface Hit { title: string; where: string; link: string; snippet: string; kind: 'Topic' | 'Lesson' | 'Question' | 'Note'; score: number }
interface Entry { title: string; where: string; link: string; text: string; kind: Hit['kind']; t: string; b: string }

const plain = (md: string) => md.replace(/^```(\w*).*$/gm, '').replace(/\*\*|`/g, '').replace(/^\|[-|: ]+\|$/gm, '').replace(/\|/g, ' ').replace(/\s+/g, ' ').trim();
const entry = (kind: Hit['kind'], title: string, where: string, link: string, md: string): Entry => {
  const text = plain(md), name = plain(title);
  return { kind, title: name, where, link, text, t: name.toLowerCase(), b: text.toLowerCase() };
};

export function buildIndex(topics: Topic[]): Entry[] {
  return topics.flatMap(t => [
    entry('Topic', t.title, `Day ${t.day}`, `/topic/${t.slug}`, t.summary),
    ...t.sections.flatMap(s => {
      const { head, items } = split(s.text, '### ');
      return [entry('Lesson', s.title, t.title, `/topic/${t.slug}?s=${s.id}`, head), ...items.map(i => entry('Lesson', i.title, `${t.title}, ${s.title}`, `/topic/${t.slug}?s=${s.id}--${slugify(i.title)}`, i.text))];
    }),
    ...t.questions.map(q => entry('Question', q.title, t.title, `/topic/${t.slug}/questions?q=${q.id}`, q.body + '\n' + q.parts.map(p => p.text).join('\n'))),
  ]);
}
export const noteEntry = (title: string, link: string, text: string) => entry('Note', title, 'My notes', link, text);

export function search(index: Entry[], query: string, limit = 40): Hit[] {
  const words = query.toLowerCase().split(/\s+/).filter(Boolean), whole = words.join(' ');
  if (!whole) return [];
  const hits: Hit[] = [];
  for (const e of index) {
    let score = 0, ok = true;
    for (const w of words) {
      const inTitle = e.t.indexOf(w), inText = e.b.indexOf(w);
      if (inTitle < 0 && inText < 0) { if (!e.where.toLowerCase().includes(w)) { ok = false; break; } score += 1; continue; }
      if (inTitle >= 0) score += inTitle === 0 || /\W/.test(e.t[inTitle - 1]) ? 12 : 6;
      if (inText >= 0) score += 2;
    }
    if (!ok) continue;
    if (e.t.includes(whole)) score += 14; else if (words.length > 1 && e.b.includes(whole)) score += 6;
    if (e.kind === 'Topic') score += 8;
    const at = Math.max(e.b.indexOf(whole), words.length > 1 && e.b.indexOf(whole) < 0 ? e.b.indexOf(words[0]) : -1), from = Math.max(0, at - 50);
    hits.push({ title: e.title, where: e.where, link: e.link, kind: e.kind, score, snippet: (from ? '…' : '') + e.text.slice(from, from + 170) + (e.text.length > from + 170 ? '…' : '') });
  }
  return hits.sort((a, b) => b.score - a.score).slice(0, limit);
}

/** Splits a text into parts, with every second part being a match. */
export function marks(text: string, query: string): string[] {
  const words = query.split(/\s+/).filter(Boolean).map(w => w.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'));
  return words.length ? text.split(new RegExp(`(${words.join('|')})`, 'gi')) : [text];
}
