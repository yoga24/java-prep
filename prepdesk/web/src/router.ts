import { useSyncExternalStore } from 'react';

export interface Route { path: string[]; params: URLSearchParams; full: string }
function parse(): Route {
  const full = location.hash.replace(/^#/, '') || '/', [p, q] = full.split('?');
  return { path: p.split('/').filter(Boolean).map(s => { try { return decodeURIComponent(s); } catch { return s; } }), params: new URLSearchParams(q), full };
}
let route = parse(), pushed = false;
const listeners = new Set<() => void>(), places = new Map<string, number>();
const tell = () => { route = parse(); listeners.forEach(l => l()); };

/** Position to return to, when the user went back or forward. */
export let returnTo: number | undefined;
addEventListener('click', e => { if ((e.target as Element).closest?.('a[href^="#/"]')) pushed = true; }, true);
addEventListener('hashchange', () => { places.set(route.full, scrollY); returnTo = pushed ? undefined : places.get(location.hash.replace(/^#/, '') || '/'); pushed = false; tell(); });
if ('scrollRestoration' in history) history.scrollRestoration = 'manual';

export function go(to: string) { returnTo = undefined; if ('#' + to === location.hash) tell(); else { pushed = true; location.hash = to; } }
/** Changes the address without a new entry in the history. */
export function replace(to: string) { returnTo = undefined; history.replaceState(null, '', '#' + to); tell(); }
export const useRoute = () => useSyncExternalStore(l => { listeners.add(l); return () => { listeners.delete(l); }; }, () => route);
