// Run with: npm test
import { test } from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { keyOf, parseTopic } from '../src/parse.ts';
import { buildIndex, marks, search } from '../src/search.ts';
import { codeBlock, diagram, html, lessonHtml } from '../src/markdown.ts';

const dir = new URL('../../content/java/', import.meta.url), read = (p: string) => readFileSync(new URL(p, dir), 'utf8');
const topics = readdirSync(dir).filter(f => /^\d/.test(f)).sort().map(f => parseTopic(f, read(`${f}/topic.md`), read(`${f}/questions.md`), JSON.parse(read(`${f}/quiz.json`))));
const plan = JSON.parse(read('plan.json')) as { day: string; label: string; added?: boolean; items: { id: string; text: string; link: string; done?: string }[] }[];

const memory = new Map<string, string>(); let full = false;
(globalThis as any).localStorage = { getItem: (k: string) => memory.get(k) ?? null, setItem: (k: string, v: string) => { if (full) throw new Error('full'); memory.set(k, v); } };
const store = await import('../src/store.ts');

test('every topic is complete', () => {
  for (const t of topics) {
    assert.ok(t.title && t.summary && t.minutes > 0 && plan.some(d => d.day === t.day), t.slug);
    assert.equal(t.sections.length, 11, t.slug);
    assert.ok(t.questions.length >= 16 && t.quiz.length >= 8, t.slug);
    for (const q of t.questions) assert.ok(q.id && q.level && q.type && q.parts.length >= 5, keyOf(q));
  }
  assert.equal(new Set(topics.flatMap(t => t.questions.map(keyOf))).size, topics.reduce((n, t) => n + t.questions.length, 0));
});

test('the plan matches the checklist and has no dead links', () => {
  const source = readFileSync(new URL('../../../prepdesk-docs/reference/checklist-source.md', import.meta.url), 'utf8');
  for (const d of plan.filter(d => !d.added)) assert.ok(source.includes(`| ${d.label} | ${d.items.map(i => '• ' + i.text).join('<br>')} |`), d.label);
  const slugs = new Set(topics.map(t => t.slug)), items = plan.flatMap(d => d.items);
  for (const i of items) {
    const [path, query] = i.link.split('?'), [, page, slug] = path.split('/'), p = new URLSearchParams(query);
    if (page === 'topic') assert.ok(slugs.has(slug), i.link); else assert.ok(['questions', 'practice'].includes(page), i.link);
    if (p.get('q')) assert.ok(topics.find(t => t.slug === slug)!.questions.some(q => q.id === p.get('q')), i.link);
    if (p.get('type')) assert.ok(topics.some(t => (page !== 'topic' || t.slug === slug) && t.questions.some(q => q.type === p.get('type'))), i.link);
    if (i.done) assert.ok(slugs.has(i.done), i.id);
  }
  assert.equal(new Set(items.map(i => i.id)).size, items.length);
  for (const t of topics) assert.ok(items.some(i => i.done === t.slug), `${t.slug} is not in the plan`);
});

test('all text renders, and section links exist', () => {
  for (const t of topics) {
    const page = lessonHtml(t.lesson), ids = [...page.matchAll(/ id="([^"]+)"/g)].map(m => m[1]);
    assert.equal(new Set(ids).size, ids.length, t.slug);
    for (const e of buildIndex([t]).filter(e => e.link.includes('?s='))) assert.ok(ids.includes(e.link.split('?s=')[1]), e.link);
    for (const text of [page, ...t.questions.flatMap(q => [html(q.body), ...q.parts.map(p => html(p.text))])]) assert.ok(!/```|>undefined<|\*\*/.test(text.replace(/<code>[\s\S]*?<\/code>/g, '')), `${t.slug}: ${text.slice(0, 80)}`);
  }
});

test('output questions do not show the answer early', () => {
  for (const q of topics.flatMap(t => t.questions).filter(q => q.type === 'output')) { assert.ok(!q.body.includes('```text'), keyOf(q)); assert.ok(q.parts.some(p => p.name === 'Output' || p.name === 'Example'), keyOf(q)); }
});

test('diagrams and code escape their text', () => {
  const flow = diagram('flow', 'A', 'x -[a < b]-> *y* -> (n - 1) & z');
  assert.equal(flow.match(/class="node/g)!.length, 3); assert.ok(flow.includes('a &lt; b') && flow.includes('node hot') && flow.includes('(n - 1) &amp; z'));
  const tree = diagram('tree', 'A', 'a\n  b\n    c\n  d\ne');
  assert.equal(tree.match(/<ul>/g)!.length, tree.match(/<\/ul>/g)!.length); assert.equal(tree.match(/<li>/g)!.length, 5); assert.equal(tree.match(/<\/li>/g)!.length, 5);
  assert.ok(codeBlock('<script>', 'text').includes('&lt;script&gt;'));
});

test('search finds titles first and needs all words', () => {
  const index = buildIndex(topics);
  assert.equal(search(index, 'hashmap')[0].link, '/topic/hashmap-internals');
  assert.equal(search(index, 'load factor default')[0].link, '/topic/hashmap-internals/questions?q=load-factor');
  assert.equal(search(index, 'hashmap zzzqqq').length, 0); assert.equal(search(index, '  ').length, 0); assert.ok(search(index, 'c++ (a|b').length === 0);
  assert.deepEqual(marks('a(b a', 'a('), ['', 'a(', 'b a']);
});

test('progress is saved, cleaned and never lost silently', () => {
  store.rate('t/q', 0); assert.equal(store.getState().revision['t/q'], true);
  store.rate('t/q', 2); assert.equal(store.getState().revision['t/q'], undefined);
  store.completeTopic('optional', true, ['6.3']); assert.equal(store.getState().checks['6.3'], true);
  store.completeTopic('optional', false, ['6.3']); assert.equal(store.getState().checks['6.3'], undefined);
  const other = JSON.parse(memory.get(store.KEY)!); other.bookmarks = { 'x/y': true }; memory.set(store.KEY, JSON.stringify(other));
  store.setNote('t/q', 'mine'); assert.equal(store.getState().bookmarks['x/y'], true, 'change from another tab is kept');
  const dirty = store.clean({ ratings: { a: 9, b: 1 }, notes: [], prefs: { theme: 'pink' }, bookmarks: { a: 'yes' }, session: { keys: 'x' } });
  assert.deepEqual(dirty.ratings, { b: 1 }); assert.equal(dirty.prefs.theme, 'system'); assert.deepEqual(dirty.bookmarks, {}); assert.equal(dirty.session, undefined);
  assert.throws(() => store.clean([])); assert.throws(() => store.clean(null));
  memory.set(store.KEY, '{broken'); store.setNote('n', 'new'); assert.equal(memory.get(store.KEY + '.damaged'), '{broken'); assert.equal(store.getState().notes.n, 'new');
  full = true; store.setNote('n', 'newer'); assert.equal(store.getState().notes.n, 'newer'); full = false;
});
