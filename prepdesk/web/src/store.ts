import { useSyncExternalStore } from 'react';

export type Rating = 0 | 1 | 2; // did not know, partly, knew it
export interface QuizState { answers: (number | null)[]; best?: number; total?: number }
export interface Session { keys: string[]; at: number; results: Record<string, Rating> }
export interface State {
  topics: Record<string, string>;      // slug → date completed
  checks: Record<string, true>;        // checklist items
  bookmarks: Record<string, true>;
  revision: Record<string, true>;
  ratings: Record<string, Rating>;
  notes: Record<string, string>;       // topic slug or question key
  quizzes: Record<string, QuizState>;
  last?: { slug: string; view: string; section?: string };
  session?: Session;
  prefs: { theme: 'system' | 'light' | 'dark'; size: 's' | 'm' | 'l'; sidebar: boolean };
}
export const KEY = 'prepdesk.v1';
export const empty = (): State => ({ topics: {}, checks: {}, bookmarks: {}, revision: {}, ratings: {}, notes: {}, quizzes: {}, prefs: { theme: 'system', size: 'm', sidebar: true } });

const isMap = (x: unknown): x is Record<string, unknown> => typeof x === 'object' && x !== null && !Array.isArray(x);
const keep = <T>(x: unknown, ok: (v: unknown) => boolean) => Object.fromEntries(Object.entries(isMap(x) ? x : {}).filter(([, v]) => ok(v))) as Record<string, T>;
const oneOf = <T>(x: unknown, all: readonly T[], or: T) => (all.includes(x as T) ? (x as T) : or);

/** Accepts anything and keeps what is valid, so that a damaged or edited file cannot break the app. */
export function clean(x: unknown): State {
  if (!isMap(x)) throw new Error('not a PrepDesk file');
  const s = empty(), yes = (v: unknown) => v === true, text = (v: unknown) => typeof v === 'string', p = isMap(x.prefs) ? x.prefs : {};
  s.topics = keep(x.topics, text); s.checks = keep(x.checks, yes); s.bookmarks = keep(x.bookmarks, yes); s.revision = keep(x.revision, yes);
  s.ratings = keep(x.ratings, v => v === 0 || v === 1 || v === 2); s.notes = keep(x.notes, text);
  s.quizzes = keep(x.quizzes, v => isMap(v) && Array.isArray(v.answers));
  if (isMap(x.last) && text(x.last.slug) && text(x.last.view)) s.last = { slug: x.last.slug as string, view: x.last.view as string, section: text(x.last.section) ? (x.last.section as string) : undefined };
  if (isMap(x.session) && Array.isArray(x.session.keys) && Number.isInteger(x.session.at)) s.session = { keys: x.session.keys.filter(text), at: x.session.at as number, results: keep(x.session.results, v => v === 0 || v === 1 || v === 2) };
  s.prefs = { theme: oneOf(p.theme, ['system', 'light', 'dark'] as const, 'system'), size: oneOf(p.size, ['s', 'm', 'l'] as const, 'm'), sidebar: p.sidebar !== false };
  return s;
}

let problem = '';
function read(): State {
  let raw: string | null = null;
  try { raw = localStorage.getItem(KEY); } catch { problem = 'This browser does not allow saving. Your progress is lost when you close the page.'; return state ?? empty(); }
  if (raw === null) return empty();
  try { return clean(JSON.parse(raw)); } catch {
    try { localStorage.setItem(KEY + '.damaged', raw); } catch { /* nothing more to do */ }
    problem = 'Your saved progress was damaged and could not be read. A copy was kept.';
    return empty();
  }
}
let state: State = undefined as unknown as State;
state = read();
const listeners = new Set<() => void>();
const tell = () => listeners.forEach(l => l());

/** Reads the newest saved state first, so that two open tabs do not overwrite each other. */
export function update(change: (s: State) => void) {
  const next = structuredClone(/^(This|Saving)/.test(problem) ? state : read());
  change(next);
  state = next;
  try { localStorage.setItem(KEY, JSON.stringify(next)); if (problem.startsWith('Saving')) problem = ''; }
  catch { if (!problem) problem = 'Saving failed. The storage of this browser may be full. Export your progress in the settings.'; }
  tell();
}
export const replaceAll = (s: State) => update(now => { Object.keys(now).forEach(k => delete (now as unknown as Record<string, unknown>)[k]); Object.assign(now, s); });
if (typeof addEventListener === 'function') addEventListener('storage', e => { if (e.key === KEY || e.key === null) { state = read(); tell(); } });

const subscribe = (l: () => void) => { listeners.add(l); return () => { listeners.delete(l); }; };
export const getState = () => state;
export const useStore = () => useSyncExternalStore(subscribe, getState);
export const useProblem = () => useSyncExternalStore(subscribe, () => problem);

export const flip = (map: 'checks' | 'bookmarks' | 'revision', key: string) => update(s => { if (s[map][key]) delete s[map][key]; else s[map][key] = true; });
export const setNote = (key: string, text: string) => update(s => { if (text.trim()) s.notes[key] = text; else delete s.notes[key]; });
/** Knowing an answer also takes the question off the revision list. Not knowing it puts it there. */
export const rate = (key: string, r: Rating) => update(s => { s.ratings[key] = r; if (r === 2) delete s.revision[key]; else if (r === 0) s.revision[key] = true; });
export const completeTopic = (slug: string, done: boolean, items: string[]) => update(s => {
  if (done) s.topics[slug] = new Date().toISOString(); else delete s.topics[slug];
  for (const i of items) if (done) s.checks[i] = true; else delete s.checks[i];
});
