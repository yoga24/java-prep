import { useEffect, useState } from 'react';
import { plan, questions as all, topics, topicBySlug } from './content.ts';
import { keyOf, type Kind, type Level, type Question } from './parse.ts';
import { replace, returnTo, useRoute } from './router.ts';
import { getState, rate, useStore, type Rating, type State } from './store.ts';
import { Flag, Html, Icon, Inline, Note, plural } from './ui.tsx';

export const LEVELS: Level[] = ['basic', 'intermediate', 'advanced'];
export const KINDS: Record<Kind, string> = { concept: 'Concept', tricky: 'Tricky', scenario: 'Scenario', output: 'Predict the output', coding: 'Coding' };
export const SETS = { '': 'All questions', bookmarks: 'Bookmarked', revision: 'Marked for revision', open: 'Not known yet', notes: 'With my notes' } as const;
export type SetName = keyof typeof SETS;
const RATINGS: [Rating, string][] = [[2, 'Knew it'], [1, 'Partly'], [0, 'Did not know']];

const dayNumber = (d: string) => (d.startsWith('X') ? 100 + Number(d.slice(1)) : Number(d));
export const inDays = (topic: string, range: string) => { const [a, b = a] = range.split('-').map(Number), d = dayNumber(topicBySlug.get(topic)!.day); return d >= a && d <= b; };
export const inSet = (s: State, set: string, k: string) => set === 'bookmarks' ? !!s.bookmarks[k] : set === 'revision' ? !!s.revision[k] : set === 'open' ? s.ratings[k] !== 2 : set === 'notes' ? !!s.notes[k] : true;
export const linkOf = (q: Question) => `#/topic/${q.topic}/questions?q=${q.id}`;

export function Rate({ id, onRate }: { id: string; onRate?: (r: Rating) => void }) {
  const now = useStore().ratings[id];
  return <div className="rate" role="group" aria-label="How well did you know it?"><span>How well did you know it?</span>
    {RATINGS.map(([r, name], i) => <button type="button" key={r} className={`btn r${r} ${now === r ? 'on' : ''}`} aria-pressed={now === r} onClick={() => { rate(id, r); onRate?.(r); }}>{name}{onRate && <kbd>{i + 1}</kbd>}</button>)}</div>;
}

export const Answer = ({ q }: { q: Question }) => <div className="answer">{q.parts.map(p =>
  <section key={p.name} className={`part ${p.name === 'Short answer' ? 'short' : p.name === 'Common wrong answers' ? 'wrong' : ''}`}><h4>{p.name}</h4><Html md={p.text} /></section>)}</div>;

export const Tags = ({ q }: { q: Question }) => <span className="tags"><span className={`tag ${q.level}`}>{q.level}</span>{q.type !== 'concept' && <span className="tag">{KINDS[q.type]}</span>}</span>;

function Item({ q, open, toggle, showTopic }: { q: Question; open: boolean; toggle: () => void; showTopic?: boolean }) {
  const s = useStore(), k = keyOf(q), [shown, show] = useState(!q.body), [note, setNoteOpen] = useState(!!s.notes[k]), rating = s.ratings[k];
  return <article className={`q ${open ? 'open' : ''}`} id={`q-${q.topic}-${q.id}`}>
    <h3><button type="button" aria-expanded={open} onClick={toggle}>
      <span className={`dot r${rating ?? 'x'}`} title={rating === undefined ? 'Not rated yet' : RATINGS.find(r => r[0] === rating)![1]} />
      <span className="q-title"><Inline md={q.title} />{showTopic && <small>{topicBySlug.get(q.topic)!.title}</small>}</span>
      {s.bookmarks[k] && <span className="mini" title="Bookmarked"><Icon name="mark" fill /></span>}{s.revision[k] && <span className="mini rev" title="Marked for revision"><Icon name="again" /></span>}
      <Tags q={q} /><Icon name="down" /></button></h3>
    {open && <div className="q-body">
      {q.body && <Html md={q.body} />}
      {shown ? <><Answer q={q} /><Rate id={k} /></> : <button type="button" className="btn p" onClick={() => show(true)}>Show {q.type === 'coding' ? 'solution' : 'answer'}</button>}
      <div className="flags"><Flag map="bookmarks" id={k} on="Bookmarked" off="Bookmark" icon="mark" /><Flag map="revision" id={k} on="Marked for revision" off="Mark for revision" icon="again" />
        <button type="button" className={`flag ${s.notes[k] ? 'on' : ''}`} aria-expanded={note} onClick={() => setNoteOpen(!note)}><Icon name="note" />{s.notes[k] ? 'My note' : 'Add a note'}</button></div>
      {note && <Note id={k} label="My note on this question" />}
    </div>}
  </article>;
}

/** Filters live in the address, so that a filtered list can be opened again. */
export function QuestionList({ slug }: { slug?: string }) {
  const route = useRoute(), p = route.params, get = (k: string) => p.get(k) ?? '', target = get('q');
  const [open, setOpen] = useState<Set<string>>(() => new Set(target && slug ? [`${slug}/${target}`] : []));
  // Changing a rating or bookmark must not make a question vanish while it is being read.
  const [frozen, freeze] = useState<State>(getState);
  const change = (k: string, v: string) => { const n = new URLSearchParams(p); n.delete('q'); if (v) n.set(k, v); else n.delete(k); if (k === 'topic') n.delete('days'); freeze(getState()); const t = n.toString(); replace(`/${route.path.join('/')}${t ? '?' + t : ''}`); };
  useEffect(() => {
    if (!target || !slug) return;
    setOpen(o => new Set(o).add(`${slug}/${target}`));
    if (returnTo !== undefined) return;
    const el = document.getElementById(`q-${slug}-${target}`); el?.scrollIntoView({ block: 'start' }); el?.querySelector('button')?.focus({ preventScroll: true });
  }, [target, slug, route.full]);
  const topic = slug ?? get('topic'), days = get('days');
  const list = all.filter(q => (!topic || q.topic === topic) && (!days || inDays(q.topic, days)) && (!get('level') || q.level === get('level')) && (!get('type') || q.type === get('type')) && inSet(frozen, get('set'), keyOf(q)));
  const keys = list.map(keyOf), allOpen = keys.length > 0 && keys.every(k => open.has(k)), filtered = ['topic', 'days', 'level', 'type', 'set'].some(k => p.get(k));
  const practice = new URLSearchParams([...(topic ? [['topic', topic]] : []), ...['days', 'level', 'type', 'set'].filter(k => p.get(k)).map(k => [k, get(k)])]);
  return <section className="questions">
    <div className="filters">
      {!slug && <label>Topic<select value={topic} onChange={e => change('topic', e.target.value)}><option value="">{days ? `Days ${days}` : 'All topics'}</option>{topics.map(t => <option key={t.slug} value={t.slug}>{t.title}</option>)}</select></label>}
      <label>Level<select value={get('level')} onChange={e => change('level', e.target.value)}><option value="">All levels</option>{LEVELS.map(l => <option key={l} value={l}>{l[0].toUpperCase() + l.slice(1)}</option>)}</select></label>
      <label>Type<select value={get('type')} onChange={e => change('type', e.target.value)}><option value="">All types</option>{Object.entries(KINDS).map(([k, n]) => <option key={k} value={k}>{n}</option>)}</select></label>
      <label>Show<select value={get('set')} onChange={e => change('set', e.target.value)}>{Object.entries(SETS).map(([k, n]) => <option key={k} value={k}>{n}</option>)}</select></label>
    </div>
    <div className="list-head"><span aria-live="polite">{plural(list.length, 'question')}{filtered && <> · <button type="button" className="link" onClick={() => { freeze(getState()); replace(`/${route.path.join('/')}`); }}>Clear filters</button></>}</span>
      {list.length > 0 && <span className="right">{list.length <= 40 && <button type="button" className="link" onClick={() => setOpen(new Set(allOpen ? [] : keys))}>{allOpen ? 'Close all' : 'Open all'}</button>}
        <a className="btn" href={`#/practice?${practice}`}><Icon name="cards" />Practice these</a></span>}</div>
    {list.length === 0 && <p className="empty">{get('set') === 'revision' ? 'No question is marked for revision here. Use “Mark for revision” on a question, or rate it “Did not know”.' : get('set') === 'bookmarks' ? 'No bookmarks here yet. Open a question and choose “Bookmark”.' : 'No question matches these filters.'}</p>}
    {(slug && !get('level') ? LEVELS.map(l => [l, list.filter(q => q.level === l)] as const) : [['', list] as const]).map(([l, qs]) => qs.length > 0 && <div key={l} className="group">{l && <h2 className="level">{l} <small>{qs.length}</small></h2>}
      {qs.map(q => { const k = keyOf(q); return <Item key={k} q={q} showTopic={!slug} open={open.has(k)} toggle={() => setOpen(o => { const n = new Set(o); if (!n.delete(k)) n.add(k); return n; })} />; })}</div>)}
  </section>;
}

export function QuestionsPage() {
  return <div className="page"><header className="page-head"><h1>Interview questions</h1><p>{all.length} questions with full answers. Say your answer aloud before you open one.</p></header><QuestionList /></div>;
}
export const dayLabel = (d: string) => plan.find(p => p.day === d)?.label ?? `Day ${d}`;
