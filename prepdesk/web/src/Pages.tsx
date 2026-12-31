import { plan, questionByKey, questions, topicBySlug, topics } from './content.ts';
import { keyOf } from './parse.ts';
import { flip, useStore } from './store.ts';
import { linkOf } from './Questions.tsx';
import { Bar, Icon, Inline, Note, plural } from './ui.tsx';

export function DayCard({ d, title }: { d: (typeof plan)[number]; title?: string }) {
  const { checks } = useStore(), n = d.items.filter(i => checks[i.id]).length;
  return <section className={`card day ${n === d.items.length ? 'full' : ''}`} id={`day-${d.day}`}><header><h2>{title ?? d.label}</h2><span>{n} of {d.items.length}</span></header>
    <ul>{d.items.map(i => <li key={i.id}><label><input type="checkbox" checked={!!checks[i.id]} onChange={() => flip('checks', i.id)} /><span>{i.text}</span></label><a href={`#${i.link}`} aria-label={`Open: ${i.text}`}>Open</a></li>)}</ul></section>;
}

export function Checklist() {
  const { checks } = useStore(), items = plan.flatMap(d => d.items), n = items.filter(i => checks[i.id]).length;
  return <div className="page"><header className="page-head"><h1>Daily checklist</h1><p>Days 1 to 11 follow your 8-week checklist word for word. Completing a topic also ticks its items.</p></header>
    <div className="round-top"><span>{n} of {items.length} done</span><Bar value={n} of={items.length} label="Checklist progress" /></div>
    <div className="days">{plan.filter(d => !d.added).map(d => <DayCard key={d.day} d={d} />)}</div>
    <h2 className="sub">Added after day 11</h2><div className="days">{plan.filter(d => d.added).map(d => <DayCard key={d.day} d={d} />)}</div></div>;
}

export function Dashboard() {
  const s = useStore(), done = topics.filter(t => s.topics[t.slug]).length, known = questions.filter(q => s.ratings[keyOf(q)] === 2).length;
  const quizzes = topics.filter(t => s.quizzes[t.slug]?.best !== undefined), got = quizzes.reduce((n, t) => n + s.quizzes[t.slug].best!, 0), of = quizzes.reduce((n, t) => n + s.quizzes[t.slug].total!, 0);
  const day = plan.find(d => d.items.some(i => !s.checks[i.id])), last = s.last && topicBySlug.get(s.last.slug), next = last && !s.topics[last.slug] ? last : topics.find(t => !s.topics[t.slug]) ?? last ?? topics[0];
  const resume = next === last && s.last, section = resume && resume.section ? next.sections.find(x => x.id === resume.section!.split('--')[0])?.title : undefined;
  const link = `#/topic/${next.slug}${resume && resume.view !== 'lesson' ? '/' + resume.view : ''}${resume && resume.section ? '?s=' + resume.section : ''}`;
  const revision = Object.keys(s.revision).filter(k => questionByKey.has(k)), marks = Object.keys(s.bookmarks).filter(k => questionByKey.has(k));
  const list = (keys: string[], set: string, title: string, none: string) => <section className="card"><header><h2>{title}</h2>{keys.length > 0 && <a href={`#/questions?set=${set}`}>All {keys.length}</a>}</header>{keys.length ? <ul className="plain">{keys.slice(-5).reverse().map(k => <li key={k}><a href={linkOf(questionByKey.get(k)!)}><Inline md={questionByKey.get(k)!.title} /></a></li>)}</ul> : <p className="muted">{none}</p>}</section>;
  return <div className="page dash"><section className="hero"><div><p>{resume ? 'Continue where you stopped' : done ? 'Next topic' : 'Start here'}</p><h1>{next.title}</h1><p className="muted">{section ? <>Lesson, section “{section}”</> : resume && resume.view !== 'lesson' ? (resume.view === 'quiz' ? 'Quiz' : 'Interview questions') : next.summary}</p></div><a className="btn p big" href={link}>{resume ? 'Continue' : 'Start reading'}<Icon name="next" /></a></section>
    <div className="stats"><a className="card" href="#/checklist"><b>{done}<small> of {topics.length}</small></b><span>topics completed</span><Bar value={done} of={topics.length} label="Topics completed" /></a>
      <a className="card" href="#/questions?set=open"><b>{known}<small> of {questions.length}</small></b><span>questions you knew</span><Bar value={known} of={questions.length} label="Questions known" /></a>
      <div className="card"><b>{of ? Math.round((got / of) * 100) + '%' : '–'}</b><span>{of ? `correct in ${plural(quizzes.length, 'quiz', 'quizzes')}, best results` : 'no quiz finished yet'}</span><Bar value={got} of={of} label="Quiz results" /></div></div>
    <div className="columns"><div>{day ? <DayCard d={day} title={`Today: ${day.label}`} /> : <section className="card"><h2>Checklist finished</h2><p>All items are done. Repeat the questions you marked for revision.</p><a className="btn" href="#/practice?set=revision">Practice revision questions</a></section>}</div>
      <div>{list(revision, 'revision', 'For revision', 'Questions you mark for revision, or rate “Did not know”, appear here.')}{list(marks, 'bookmarks', 'Bookmarks', 'Bookmarked questions appear here.')}</div></div>
    <section className="card progress"><header><h2>Progress by topic</h2></header><div className="scroll"><table><thead><tr><th>Topic</th><th>Day</th><th>Lesson</th><th>Questions known</th><th>Best quiz</th></tr></thead><tbody>{topics.map(t => { const k = t.questions.filter(q => s.ratings[keyOf(q)] === 2).length, z = s.quizzes[t.slug]; return <tr key={t.slug}><th scope="row"><a href={`#/topic/${t.slug}`}>{t.title}</a></th><td>{t.day.startsWith('X') ? 'Extra' : t.day}</td><td>{s.topics[t.slug] ? <span className="yes"><Icon name="check" />Completed</span> : <span className="muted">Open</span>}</td><td><div className="cell-bar"><Bar value={k} of={t.questions.length} label={`Questions known in ${t.title}`} /><span>{k}/{t.questions.length}</span></div></td><td>{z?.best !== undefined ? `${z.best}/${z.total}` : <span className="muted">–</span>}</td></tr>; })}</tbody></table></div></section></div>;
}

export function Notes() {
  const { notes } = useStore(), list = topics.flatMap(t => [{ id: t.slug, title: t.title, where: 'Topic', link: `#/topic/${t.slug}` }, ...t.questions.map(q => ({ id: keyOf(q), title: q.title, where: t.title, link: linkOf(q) }))]);
  const mine = list.filter(x => notes[x.id]);
  return <div className="page narrow"><header className="page-head"><h1>My notes</h1><p>{mine.length ? `${plural(mine.length, 'note')}. Changes are saved while you type.` : 'You have no notes yet. Write one at the end of a lesson or below an opened question.'}</p></header>
    {mine.map(x => <section className="card" key={x.id}><header><h2><a href={x.link}><Inline md={x.title} /></a></h2><span>{x.where}</span></header><Note id={x.id} label="Note" /></section>)}
    {!mine.length && <a className="btn p" href={`#/topic/${topics[0].slug}`}>Open the first topic</a>}</div>;
}
