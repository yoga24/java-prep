import { useEffect, useRef, useState } from 'react';
import { questionByKey, questions, topics, topicBySlug } from './content.ts';
import { keyOf } from './parse.ts';
import { replace, useRoute } from './router.ts';
import { rate, update, useStore, type Rating } from './store.ts';
import { Answer, inDays, inSet, KINDS, LEVELS, linkOf, Rate, SETS, Tags } from './Questions.tsx';
import { Bar, Flag, Html, Icon, Inline, plural } from './ui.tsx';

const shuffled = <T,>(a: T[]) => { const b = [...a]; for (let i = b.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [b[i], b[j]] = [b[j], b[i]]; } return b; };

export function Practice() {
  const s = useStore(), route = useRoute(), p = route.params;
  const [f, setF] = useState({ topic: '', days: '', level: '', type: '', set: '', n: '10' }), asked = route.full.includes('?');
  useEffect(() => {
    if (!asked) return;
    const next = { topic: p.get('topic') ?? '', days: p.get('days') ?? '', level: p.get('level') ?? '', type: p.get('type') ?? '', set: p.get('set') ?? '', n: p.get('n') ?? '10' };
    setF(next);
    if (p.get('go')) { start(pool(next), Number(next.n)); replace('/practice'); }
  }, [route.full]);
  const pool = (x: typeof f) => questions.filter(q => (!x.topic || q.topic === x.topic) && (!x.days || inDays(q.topic, x.days)) && (!x.level || q.level === x.level) && (!x.type || q.type === x.type) && inSet(s, x.set, keyOf(q))).map(keyOf);
  const start = (keys: string[], n: number) => { if (keys.length) update(st => { st.session = { keys: shuffled(keys).slice(0, n || keys.length), at: 0, results: {} }; }); };
  const found = pool(f), keys = s.session?.keys.filter(k => questionByKey.has(k)) ?? [];
  if (keys.length && !asked) return <Round keys={keys} />;
  const field = (k: keyof typeof f, name: string, options: [string, string][]) => <label>{name}<select value={f[k]} onChange={e => setF({ ...f, [k]: e.target.value, ...(k === 'topic' ? { days: '' } : {}) })}>{options.map(([v, n]) => <option key={v} value={v}>{n}</option>)}</select></label>;
  return <div className="page narrow"><header className="page-head"><h1>Practice</h1><p>One question at a time. Answer it aloud, then show the answer and rate yourself.</p></header>
    <form className="card setup" onSubmit={e => { e.preventDefault(); start(found, Number(f.n)); replace('/practice'); }}>
      {field('topic', 'Topic', [['', f.days ? `Days ${f.days}` : 'All topics'], ...topics.map(t => [t.slug, t.title] as [string, string])])}
      {field('level', 'Level', [['', 'All levels'], ...LEVELS.map(l => [l, l[0].toUpperCase() + l.slice(1)] as [string, string])])}
      {field('type', 'Type', [['', 'All types'], ...Object.entries(KINDS)])}
      {field('set', 'Questions', Object.entries(SETS))}
      {field('n', 'How many', [...new Set(['1', '2', '5', '10', '20', f.n])].filter(n => n !== '0').sort((a, b) => +a - +b).map(n => [n, n] as [string, string]).concat([['0', 'All']]))}
      <div className="setup-foot"><button className="btn p" disabled={!found.length}>Start with {plural(Number(f.n) ? Math.min(Number(f.n), found.length) : found.length, 'question')}</button>
        <span>{found.length ? `${plural(found.length, 'question')} to choose from` : 'No question matches this choice.'}</span></div>
    </form>
    {keys.length > 0 && <p className="empty"><a href="#/practice">Continue your open round</a> ({Object.keys(s.session!.results).length} of {keys.length} answered). Starting a new one replaces it.</p>}</div>;
}

function Round({ keys }: { keys: string[] }) {
  const { session } = useStore(), at = Math.min(session!.at, keys.length), k = keys[at], q = questionByKey.get(k), [shown, show] = useState(false), head = useRef<HTMLHeadingElement>(null);
  useEffect(() => { show(false); scrollTo(0, 0); head.current?.focus({ preventScroll: true }); }, [at]);
  const move = (to: number) => update(s => { if (s.session) s.session.at = to; });
  const done = (r: Rating) => update(s => { if (s.session) { s.session.results[k] = r; s.session.at = at + 1; } });
  const end = () => update(s => { delete s.session; });
  useEffect(() => {
    const key = (e: KeyboardEvent) => {
      if (!q || e.metaKey || e.ctrlKey || e.altKey || (e.target as Element).closest('input,textarea,select,dialog') || document.querySelector('dialog[open]')) return;
      if (e.key === ' ' && !shown && !(e.target as Element).closest('button,a,pre')) { e.preventDefault(); show(true); }
      if (shown && '123'.includes(e.key)) { const r = (3 - Number(e.key)) as Rating; rate(k, r); done(r); }
    };
    addEventListener('keydown', key); return () => removeEventListener('keydown', key);
  });
  if (!q) {
    const count = (r: Rating) => Object.values(session!.results).filter(x => x === r).length, weak = keys.filter(x => session!.results[x] !== 2);
    return <div className="page narrow"><header className="page-head"><h1 ref={head} tabIndex={-1}>Round finished</h1><p>{count(2)} known, {count(1)} partly, {count(0)} not known{keys.length > Object.keys(session!.results).length && `, ${keys.length - Object.keys(session!.results).length} skipped`}.</p></header>
      {weak.length > 0 && <div className="card"><h2>Read these again</h2><ul className="plain">{weak.map(x => <li key={x}><a href={linkOf(questionByKey.get(x)!)}><Inline md={questionByKey.get(x)!.title} /></a></li>)}</ul></div>}
      <div className="btns">{weak.length > 0 && <button type="button" className="btn p" onClick={() => update(s => { s.session = { keys: shuffled(weak), at: 0, results: {} }; })}>Repeat {plural(weak.length, 'question')}</button>}<button type="button" className="btn" onClick={end}>New round</button></div></div>;
  }
  return <div className="page narrow round"><div className="round-top"><span>Question {at + 1} of {keys.length}</span><Bar value={at} of={keys.length} label="Practice progress" /><button type="button" className="link" onClick={end}>End round</button></div>
    <article className="card"><div className="round-meta"><a href={`#/topic/${q.topic}`}>{topicBySlug.get(q.topic)!.title}</a><Tags q={q} /></div>
      <h1 ref={head} tabIndex={-1}><Inline md={q.title} /></h1>
      {q.body && <Html md={q.body} />}
      {shown ? <><Answer q={q} /><Rate id={k} onRate={done} /></> : <button type="button" className="btn p big" onClick={() => show(true)}>Show answer <kbd>space</kbd></button>}
      <div className="flags"><Flag map="bookmarks" id={k} on="Bookmarked" off="Bookmark" icon="mark" /><Flag map="revision" id={k} on="Marked for revision" off="Mark for revision" icon="again" /></div></article>
    <div className="btns between">{at > 0 ? <button type="button" className="btn" onClick={() => move(at - 1)}><Icon name="prev" />Back</button> : <span />}<button type="button" className="btn" onClick={() => move(at + 1)}>Skip<Icon name="next" /></button></div></div>;
}
