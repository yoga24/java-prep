import { useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';
import { plan, questionByKey, questions, topicBySlug, topics } from './content.ts';
import { go, returnTo, useRoute } from './router.ts';
import { buildIndex, marks, noteEntry, search } from './search.ts';
import { clean, empty, getState, replaceAll, update, useProblem, useStore, type State } from './store.ts';
import { Checklist, Dashboard, Notes } from './Pages.tsx';
import { Practice } from './Practice.tsx';
import { QuestionsPage } from './Questions.tsx';
import { TopicPage } from './Topic.tsx';
import { Dialog, Icon, plural } from './ui.tsx';

const NAV = [['', 'home', 'Dashboard'], ['checklist', 'tasks', 'Daily checklist'], ['questions', 'list', 'Interview questions'], ['practice', 'cards', 'Practice'], ['notes', 'note', 'My notes']];
const dark = matchMedia('(prefers-color-scheme: dark)');

export function App() {
  const s = useStore(), route = useRoute(), problem = useProblem(), { theme, size, sidebar } = s.prefs;
  const [drawer, setDrawer] = useState(false), [box, setBox] = useState<'' | 'search' | 'settings'>(''), [focus, setFocus] = useState(false), [system, setSystem] = useState(dark.matches), main = useRef<HTMLElement>(null), first = useRef(true);
  const page = route.path[0] ?? '', topic = page === 'topic' ? topicBySlug.get(route.path[1]) : undefined, view = route.path[2] === 'questions' || route.path[2] === 'quiz' ? route.path[2] : 'lesson';
  const isDark = theme === 'dark' || (theme === 'system' && system), at = route.path.join('/');
  useEffect(() => { const f = () => setSystem(dark.matches); dark.addEventListener('change', f); return () => dark.removeEventListener('change', f); }, []);
  useLayoutEffect(() => { const d = document.documentElement; d.dataset.theme = isDark ? 'dark' : 'light'; d.dataset.size = size; d.style.colorScheme = isDark ? 'dark' : 'light'; }, [isDark, size]);
  useLayoutEffect(() => { setDrawer(false); if (returnTo === undefined && !route.params.get('s') && !route.params.get('q')) { scrollTo(0, 0); if (!first.current) main.current?.focus({ preventScroll: true }); } first.current = false; }, [at]);
  useLayoutEffect(() => { setBox(''); if (returnTo !== undefined) scrollTo(0, returnTo); }, [route]);
  useEffect(() => { const name = topic ? topic.title : NAV.find(n => n[0] === page)?.[2] ?? 'Not found'; document.title = `${name} – PrepDesk`; }, [topic, page]);
  useEffect(() => {
    const key = (e: KeyboardEvent) => {
      const typing = (e.target as Element).closest?.('input,textarea,select');
      if ((e.key === 'k' && (e.metaKey || e.ctrlKey)) || (e.key === '/' && !typing && !e.metaKey && !e.ctrlKey)) { e.preventDefault(); setBox('search'); }
      if (e.key === 'Escape' && !document.querySelector('dialog[open]')) { setFocus(false); setDrawer(false); }
    };
    addEventListener('keydown', key); return () => removeEventListener('keydown', key);
  }, []);
  useEffect(() => {
    const click = async (e: MouseEvent) => {
      const b = (e.target as Element).closest?.('[data-copy]'); if (!b) return;
      const text = b.closest('.code')!.querySelector('code')!.textContent!; let ok = true;
      try { await navigator.clipboard.writeText(text); } catch {
        const t = document.createElement('textarea'); t.value = text; t.style.position = 'fixed'; document.body.append(t); t.select(); ok = document.execCommand('copy'); t.remove();
      }
      b.textContent = ok ? 'Copied' : 'Copy failed'; setTimeout(() => { b.textContent = 'Copy'; }, 1600);
    };
    document.addEventListener('click', click); return () => document.removeEventListener('click', click);
  }, []);
  const menu = () => { if (matchMedia('(max-width: 900px)').matches) setDrawer(!drawer); else update(x => { x.prefs.sidebar = !x.prefs.sidebar; }); };
  const reading = focus && !!topic;
  return <div className={`app ${sidebar ? '' : 'closed'} ${drawer ? 'drawer' : ''} ${reading ? 'focus' : ''}`}>
    <a className="skip" href="#main" onClick={e => { e.preventDefault(); main.current?.focus(); }}>Skip to content</a>
    {!reading && <header className="top"><button type="button" className="icon" aria-label="Show or hide the roadmap" aria-expanded={drawer || sidebar} onClick={menu}><Icon name="menu" /></button><a className="brand" href="#/"><span>P</span>PrepDesk</a>
      <button type="button" className="search-open" onClick={() => setBox('search')}><Icon name="search" /><span>Search topics and questions</span><kbd>/</kbd></button>
      {topic && <button type="button" className="icon" aria-label="Reading mode" title="Reading mode" onClick={() => setFocus(true)}><Icon name="read" /></button>}
      <button type="button" className="icon" aria-label={isDark ? 'Use light theme' : 'Use dark theme'} title={isDark ? 'Light theme' : 'Dark theme'} onClick={() => update(x => { x.prefs.theme = isDark ? 'light' : 'dark'; })}><Icon name={isDark ? 'sun' : 'moon'} /></button>
      <button type="button" className="icon" aria-label="Settings" title="Settings" onClick={() => setBox('settings')}><Icon name="gear" /></button></header>}
    {reading && <button type="button" className="btn leave" onClick={() => setFocus(false)}><Icon name="close" />Leave reading mode</button>}
    {topic && view === 'lesson' && <div className="read-line" aria-hidden="true" />}
    {!reading && <Sidebar slug={topic?.slug} view={view} page={page} />}
    {drawer && <button type="button" className="shade" aria-label="Close the roadmap" onClick={() => setDrawer(false)} />}
    <main id="main" ref={main} tabIndex={-1}>{problem && <p className="problem" role="alert">{problem}</p>}
      {topic ? <TopicPage t={topic} view={view} /> : page === '' ? <Dashboard /> : page === 'checklist' ? <Checklist /> : page === 'questions' ? <QuestionsPage /> : page === 'practice' ? <Practice /> : page === 'notes' ? <Notes />
        : <div className="page narrow"><header className="page-head"><h1>Page not found</h1><p>This address does not exist.</p></header><a className="btn p" href="#/">Open the dashboard</a></div>}</main>
    {box === 'search' && <Search onClose={() => setBox('')} />}{box === 'settings' && <Settings onClose={() => setBox('')} />}
  </div>;
}

function Sidebar({ slug, view, page }: { slug?: string; view: string; page: string }) {
  const s = useStore(), [open, setOpen] = useState<Record<string, boolean>>({}), nav = useRef<HTMLElement>(null), done = topics.filter(t => s.topics[t.slug]).length;
  useEffect(() => { nav.current?.querySelector('[data-on]')?.scrollIntoView({ block: 'nearest' }); }, [slug]);
  return <nav className="side" ref={nav} aria-label="Main"><div className="side-nav">{NAV.map(([p, i, n]) => <a key={p} href={`#/${p}`} aria-current={page === p ? 'page' : undefined}><Icon name={i} />{n}</a>)}</div>
    <h2>Java roadmap <small>{done}/{topics.length}</small></h2>
    {plan.map(d => { const list = topics.filter(t => t.day === d.day); return list.length > 0 && <div className="side-day" key={d.day}><h3>{d.label}</h3><ul>{list.map(t => { const o = open[t.slug] ?? t.slug === slug, name = `sub-${t.slug}`;
      return <li key={t.slug} className={t.slug === slug ? 'on' : ''} data-on={t.slug === slug ? '' : undefined}><div><a href={`#/topic/${t.slug}`}><span className={`tick ${s.topics[t.slug] ? 'd' : ''}`}>{s.topics[t.slug] && <Icon name="check" />}</span><span>{t.title}{s.topics[t.slug] && <span className="sr"> (completed)</span>}</span></a>
        <button type="button" aria-label={`Parts of ${t.title}`} aria-expanded={o} aria-controls={name} onClick={() => setOpen({ ...open, [t.slug]: !o })}><Icon name="down" /></button></div>
        {o && <ul id={name}>{[['lesson', 'Lesson'], ['questions', `Questions (${t.questions.length})`], ['quiz', 'Quiz']].map(([v, n]) => <li key={v}><a href={`#/topic/${t.slug}${v === 'lesson' ? '' : '/' + v}`} aria-current={t.slug === slug && view === v ? 'page' : undefined}>{n}</a></li>)}</ul>}</li>; })}</ul></div>; })}
  </nav>;
}

let index: ReturnType<typeof buildIndex> | undefined;
function Search({ onClose }: { onClose: () => void }) {
  const { notes } = useStore(), [text, setText] = useState(''), [at, setAt] = useState(0), list = useRef<HTMLUListElement>(null);
  const all = useMemo(() => [...(index ??= buildIndex(topics)), ...Object.entries(notes).flatMap(([k, n]) => { const q = questionByKey.get(k), t = topicBySlug.get(k); return q ? [noteEntry(q.title, `/topic/${q.topic}/questions?q=${q.id}`, n)] : t ? [noteEntry(t.title, `/topic/${t.slug}`, n)] : []; })], [notes]);
  const hits = useMemo(() => search(all, text), [all, text]);
  useEffect(() => { list.current?.children[at]?.scrollIntoView({ block: 'nearest' }); }, [at]);
  const open = (i: number) => { if (hits[i]) { onClose(); go(hits[i].link); } };
  const show = (t: string) => marks(t, text).map((x, i) => (i % 2 ? <mark key={i}>{x}</mark> : x));
  return <Dialog title="Search" onClose={onClose} className="search"><div className="search-in"><Icon name="search" /><input autoFocus type="search" role="combobox" aria-expanded={hits.length > 0} aria-controls="hits" aria-activedescendant={hits.length ? `hit-${at}` : undefined} aria-label="Search" placeholder="Search lessons, questions and notes" value={text} onChange={e => { setText(e.target.value); setAt(0); }}
    onKeyDown={e => { if (e.key === 'Escape') { e.preventDefault(); onClose(); } else if (e.key === 'ArrowDown') { e.preventDefault(); setAt(Math.min(at + 1, hits.length - 1)); } else if (e.key === 'ArrowUp') { e.preventDefault(); setAt(Math.max(at - 1, 0)); } else if (e.key === 'Enter') open(at); }} /><button type="button" className="icon" aria-label="Close search" onClick={onClose}><Icon name="close" /></button></div>
    {hits.length > 0 ? <ul id="hits" role="listbox" ref={list}>{hits.map((h, i) => <li key={h.kind + h.link} id={`hit-${i}`} role="option" aria-selected={i === at} onMouseMove={() => setAt(i)} onClick={() => open(i)}><small>{h.kind} · {h.where}</small><b>{show(h.title)}</b><p>{show(h.snippet)}</p></li>)}</ul>
      : <p className="search-none">{text.trim() ? `Nothing found for “${text.trim()}”. Try fewer or shorter words.` : `Search ${topics.length} topics and ${questions.length} questions. Use the arrow keys and Enter.`}</p>}</Dialog>;
}

function Settings({ onClose }: { onClose: () => void }) {
  const { prefs } = useStore(), [message, setMessage] = useState(''), [incoming, setIncoming] = useState<State>(), [reset, setReset] = useState(false), file = useRef<HTMLInputElement>(null);
  const set = (change: Partial<State['prefs']>) => update(s => { Object.assign(s.prefs, change); });
  const choice = <K extends 'theme' | 'size'>(k: K, name: string, all: [State['prefs'][K], string][]) => <fieldset><legend>{name}</legend><div className="seg">{all.map(([v, n]) => <label key={v}><input type="radio" name={k} checked={prefs[k] === v} onChange={() => set({ [k]: v })} /><span>{n}</span></label>)}</div></fieldset>;
  const save = () => { const a = document.createElement('a'), url = URL.createObjectURL(new Blob([JSON.stringify(getState(), null, 1)], { type: 'application/json' })); a.href = url; a.download = `prepdesk-progress-${new Date().toISOString().slice(0, 10)}.json`; a.click(); setTimeout(() => URL.revokeObjectURL(url), 1000); setMessage('Your progress was exported.'); };
  const load = async (f?: File) => { if (!f) return; try { setIncoming(clean(JSON.parse(await f.text()))); setMessage(''); } catch { setMessage('This file is not a PrepDesk export. Nothing was changed.'); } };
  return <Dialog title="Settings" onClose={onClose} className="settings"><header><h2>Settings</h2><button type="button" className="icon" aria-label="Close settings" onClick={onClose}><Icon name="close" /></button></header>
    {choice('theme', 'Theme', [['system', 'System'], ['light', 'Light'], ['dark', 'Dark']])}{choice('size', 'Text size', [['s', 'Small'], ['m', 'Medium'], ['l', 'Large']])}
    <section><h3>Your progress</h3><p>Progress, bookmarks and notes are stored only in this browser. Export them to keep a copy or to move to another device.</p>
      {incoming ? <div className="confirm"><p>Replace everything saved here with this file? It has {plural(Object.keys(incoming.topics).length, 'completed topic')}, {plural(Object.keys(incoming.bookmarks).length, 'bookmark')} and {plural(Object.keys(incoming.notes).length, 'note')}.</p><div className="btns"><button type="button" className="btn p" onClick={() => { replaceAll(incoming); setIncoming(undefined); setMessage('Your progress was imported.'); }}>Replace</button><button type="button" className="btn" onClick={() => setIncoming(undefined)}>Cancel</button></div></div>
        : reset ? <div className="confirm"><p>Delete all progress, bookmarks and notes in this browser? This cannot be undone.</p><div className="btns"><button type="button" className="btn bad" onClick={() => { replaceAll({ ...empty(), prefs }); setReset(false); setMessage('All progress was deleted.'); }}>Delete everything</button><button type="button" className="btn" onClick={() => setReset(false)}>Cancel</button></div></div>
          : <div className="btns"><button type="button" className="btn" onClick={save}>Export</button><button type="button" className="btn" onClick={() => file.current?.click()}>Import</button><button type="button" className="btn bad" onClick={() => setReset(true)}>Delete progress</button></div>}
      <input ref={file} type="file" accept="application/json,.json" hidden onChange={e => { void load(e.target.files?.[0]); e.target.value = ''; }} /><p role="status" className="muted">{message}</p></section>
    <section><h3>Keyboard</h3><dl><dt><kbd>/</kbd></dt><dd>Search</dd><dt><kbd>space</kbd></dt><dd>Show the answer in practice</dd><dt><kbd>1</kbd> <kbd>2</kbd> <kbd>3</kbd></dt><dd>Knew it, partly, did not know</dd><dt><kbd>esc</kbd></dt><dd>Leave reading mode</dd></dl></section></Dialog>;
}
