import { useEffect, useMemo, useRef, useState } from 'react';
import { plan, topics } from './content.ts';
import { lessonHtml, codeBlock } from './markdown.ts';
import { keyOf, slugify, split, type Topic } from './parse.ts';
import { returnTo, useRoute } from './router.ts';
import { completeTopic, update, useStore } from './store.ts';
import { dayLabel, QuestionList } from './Questions.tsx';
import { Bar, Icon, Inline, Note } from './ui.tsx';

export function TopicPage({ t, view }: { t: Topic; view: 'lesson' | 'questions' | 'quiz' }) {
  const s = useStore(), done = !!s.topics[t.slug], at = topics.indexOf(t), known = t.questions.filter(q => s.ratings[keyOf(q)] === 2).length, quiz = s.quizzes[t.slug];
  useEffect(() => { update(st => { if (st.last?.slug !== t.slug || st.last.view !== view) st.last = { slug: t.slug, view }; }); }, [t.slug, view]);
  const tab = (v: string, name: string, extra: string) => <a href={`#/topic/${t.slug}${v === 'lesson' ? '' : '/' + v}`} aria-current={view === v ? 'page' : undefined}>{name} <small>{extra}</small></a>;
  const finish = <button type="button" className={`btn ${done ? 'done' : 'p'}`} aria-pressed={done} onClick={() => completeTopic(t.slug, !done, plan.flatMap(d => d.items).filter(i => i.done === t.slug).map(i => i.id))}><Icon name="check" />{done ? 'Completed' : 'Mark as completed'}</button>;
  return <div className="topic">
    <header className="topic-head"><p className="crumb">{dayLabel(t.day)} · {t.minutes} minutes</p><h1>{t.title}</h1><p className="lead"><Inline md={t.summary} /></p>
      <div className="topic-bar"><nav className="tabs" aria-label="Parts of this topic">{tab('lesson', 'Lesson', '')}{tab('questions', 'Questions', known ? `${known}/${t.questions.length}` : String(t.questions.length))}{tab('quiz', 'Quiz', quiz?.best !== undefined ? `${quiz.best}/${quiz.total}` : String(t.quiz.length))}</nav>{finish}</div></header>
    {view === 'lesson' ? <Lesson t={t} /> : view === 'questions' ? <QuestionList key={t.slug} slug={t.slug} /> : <Quiz key={t.slug} t={t} />}
    <footer className="topic-foot">{view === 'lesson' && <><Note key={t.slug} id={t.slug} label="My notes on this topic" /><div className="next-step"><p>Finished reading? Test yourself with the {t.questions.length} interview questions.</p><a className="btn p" href={`#/topic/${t.slug}/questions`}>Open the questions</a>{!done && finish}</div></>}
      <nav className="pager" aria-label="Previous and next topic">{at > 0 ? <a href={`#/topic/${topics[at - 1].slug}`}><small><Icon name="prev" />Previous topic</small>{topics[at - 1].title}</a> : <span />}{at < topics.length - 1 && <a className="n" href={`#/topic/${topics[at + 1].slug}`}><small>Next topic<Icon name="next" /></small>{topics[at + 1].title}</a>}</nav></footer>
  </div>;
}

function Lesson({ t }: { t: Topic }) {
  const route = useRoute(), target = route.params.get('s'), box = useRef<HTMLDivElement>(null), [now, setNow] = useState('');
  const toc = useMemo(() => t.sections.map(s => ({ ...s, sub: split(s.text, '### ').items.map(i => ({ id: `${s.id}--${slugify(i.title)}`, title: i.title })) })), [t]);
  useEffect(() => {
    const el = target && document.getElementById(target);
    if (el) { if (returnTo === undefined) { el.scrollIntoView(); el.focus({ preventScroll: true }); } }
  }, [t, target, route]);
  useEffect(() => {
    const heads = [...box.current!.querySelectorAll<HTMLElement>('h2[id],h3[id]')]; let wait = 0, save = 0, last = '';
    const look = () => { wait = 0;
      let id = ''; for (const h of heads) if (h.getBoundingClientRect().top < 140) id = h.id; else break;
      if (innerHeight + scrollY >= document.documentElement.scrollHeight - 4 && scrollY > 0) id = heads.at(-1)?.id ?? id;
      document.documentElement.style.setProperty('--read', String(Math.min(1, scrollY / Math.max(1, document.documentElement.scrollHeight - innerHeight))));
      if (id !== last) { last = id; setNow(id); clearTimeout(save); save = window.setTimeout(() => update(s => { s.last = { slug: t.slug, view: 'lesson', section: id || undefined }; }), 600); }
    };
    const on = () => { if (!wait) wait = requestAnimationFrame(look); };
    addEventListener('scroll', on, { passive: true }); return () => { removeEventListener('scroll', on); cancelAnimationFrame(wait); clearTimeout(save); document.documentElement.style.removeProperty('--read'); };
  }, [t]);
  const main = now.split('--')[0];
  const links = <ol>{toc.map(s => <li key={s.id} className={main === s.id ? 'on' : ''}><a href={`#/topic/${t.slug}?s=${s.id}`} aria-current={now === s.id ? 'location' : undefined}>{s.title}</a>
    {main === s.id && s.sub.length > 0 && <ol>{s.sub.map(x => <li key={x.id}><a href={`#/topic/${t.slug}?s=${x.id}`} aria-current={now === x.id ? 'location' : undefined}><Inline md={x.title} /></a></li>)}</ol>}</li>)}</ol>;
  return <div className="lesson"><details className="toc-small"><summary>On this page</summary>{links}</details>
    <div className="prose reading" ref={box} dangerouslySetInnerHTML={{ __html: lessonHtml(t.lesson) }} />
    <aside className="toc" aria-label="On this page"><h2>On this page</h2>{links}</aside></div>;
}

function Quiz({ t }: { t: Topic }) {
  const saved = useStore().quizzes[t.slug], n = t.quiz.length, answers = t.quiz.map((_, i) => saved?.answers[i] ?? null), given = answers.filter(a => a !== null).length, right = answers.filter((a, i) => a === t.quiz[i].answer).length;
  const pick = (i: number, a: number) => update(s => {
    const z = s.quizzes[t.slug] ??= { answers: [] }, all = t.quiz.map((_, j) => (j === i ? a : z.answers[j] ?? null)); z.answers = all;
    if (all.every(x => x !== null)) { z.best = Math.max(z.total === n ? z.best ?? 0 : 0, all.filter((x, j) => x === t.quiz[j].answer).length); z.total = n; }
  });
  return <section className="quiz"><div className="round-top"><span aria-live="polite">{given === n ? `Result: ${right} of ${n} correct` : `${given} of ${n} answered`}</span><Bar value={given} of={n} label="Quiz progress" />{given > 0 && <button type="button" className="link" onClick={() => { update(s => { s.quizzes[t.slug].answers = []; }); scrollTo(0, 0); }}>Start again</button>}</div>
    {t.quiz.map((q, i) => { const a = answers[i]; return <fieldset key={i} className="card"><legend><b>{i + 1}</b><Inline md={q.q} /></legend>
      {q.code && <div className="prose" dangerouslySetInnerHTML={{ __html: codeBlock(q.code) }} />}
      <div className="options">{q.options.map((o, j) => <button type="button" key={j} disabled={a !== null} className={a === null ? '' : j === q.answer ? 'right' : j === a ? 'bad' : 'off'} onClick={() => pick(i, j)}><span className="letter">{'ABCD'[j]}</span><Inline md={o} />{a !== null && j === q.answer && <em>Correct</em>}{a === j && j !== q.answer && <em>Your answer</em>}</button>)}</div>
      <div aria-live="polite">{a !== null && <p className={`why ${a === q.answer ? 'ok' : 'no'}`}><b>{a === q.answer ? 'Correct.' : 'Not correct.'}</b> <Inline md={q.why} /></p>}</div></fieldset>; })}
    {given === n && <div className="card result"><h2>{right} of {n} correct</h2><p>{right === n ? 'Everything is correct.' : right >= n * 0.8 ? 'A solid result. Read the explanations of the wrong ones.' : 'Read the lesson again, then repeat the quiz.'} Best result: {saved?.best} of {n}.</p><a className="btn" href={`#/topic/${t.slug}${right >= n * 0.8 ? '/questions' : ''}`}>{right >= n * 0.8 ? 'Open the interview questions' : 'Open the lesson'}</a></div>}
  </section>;
}
