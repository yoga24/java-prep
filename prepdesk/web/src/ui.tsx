import { useEffect, useRef, useState, type ReactNode } from 'react';
import { html, inline } from './markdown.ts';
import { flip, setNote, useStore } from './store.ts';

const PATHS: Record<string, ReactNode> = {
  home: <><path d="M4 11 12 4l8 7" /><path d="M6 10v9h12v-9" /></>, list: <path d="M9 6h11M9 12h11M9 18h11M4 6h.01M4 12h.01M4 18h.01" />,
  cards: <><rect x="4" y="7" width="13" height="13" rx="2" /><path d="M8 4h10a2 2 0 0 1 2 2v10" /></>, check: <path d="m5 12.5 4.5 4.5L19 7.5" />,
  tasks: <><path d="m4 6 1.5 1.5L8 5M4 13l1.5 1.5L8 12" /><path d="M12 6h8M12 13h8M12 20h8M5 20h.01" /></>, note: <><path d="M5 4h14v11l-5 5H5z" /><path d="M14 20v-5h5M9 9h6M9 13h3" /></>,
  search: <><circle cx="11" cy="11" r="6.5" /><path d="m20 20-4.2-4.2" /></>, gear: <><path d="M4 7h9M17 7h3M4 17h3M11 17h9" /><circle cx="15" cy="7" r="2" /><circle cx="9" cy="17" r="2" /></>,
  menu: <path d="M4 7h16M4 12h16M4 17h16" />, close: <path d="m6 6 12 12M18 6 6 18" />, down: <path d="m6 9 6 6 6-6" />, prev: <path d="m14 6-6 6 6 6" />, next: <path d="m10 6 6 6-6 6" />,
  mark: <path d="M7 4h10v16l-5-4-5 4z" />, again: <><path d="M5 12a7 7 0 1 1 2 5" /><path d="M4 19v-4h4" /></>, sun: <><circle cx="12" cy="12" r="4" /><path d="M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6 7 7M17 17l1.4 1.4M18.4 5.6 17 7M7 17l-1.4 1.4" /></>,
  moon: <path d="M19 14.5A7.5 7.5 0 0 1 9.5 5a7.5 7.5 0 1 0 9.5 9.5z" />, read: <path d="M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5" />,
};
export const Icon = ({ name, fill }: { name: string; fill?: boolean }) => <svg className="ic" viewBox="0 0 24 24" aria-hidden="true" style={fill ? { fill: 'currentColor' } : undefined}>{PATHS[name]}</svg>;

export const Html = ({ md, className }: { md: string; className?: string }) => <div className={`prose ${className ?? ''}`} dangerouslySetInnerHTML={{ __html: html(md) }} />;
export const Inline = ({ md }: { md: string }) => <span dangerouslySetInnerHTML={{ __html: inline(md) }} />;

export function Bar({ value, of, label }: { value: number; of: number; label: string }) {
  return <div className="bar" role="progressbar" aria-label={label} aria-valuemin={0} aria-valuemax={of} aria-valuenow={value}><i style={{ width: `${of ? (value / of) * 100 : 0}%` }} /></div>;
}

export function Flag({ map, id, on, off, icon }: { map: 'bookmarks' | 'revision'; id: string; on: string; off: string; icon: string }) {
  const active = !!useStore()[map][id];
  return <button type="button" className={`flag ${active ? 'on' : ''}`} aria-pressed={active} onClick={() => flip(map, id)}><Icon name={icon} fill={active && icon === 'mark'} />{active ? on : off}</button>;
}

/** Saves while typing. */
export function Note({ id, label, autoFocus }: { id: string; label: string; autoFocus?: boolean }) {
  const saved = useStore().notes[id] ?? '', [text, setText] = useState(saved), typing = useRef(false), box = useRef<HTMLTextAreaElement>(null);
  useEffect(() => { if (!typing.current) setText(saved); }, [saved, id]);
  useEffect(() => { const t = box.current; if (t) { t.style.height = 'auto'; t.style.height = `${t.scrollHeight + 2}px`; } }, [text]);
  return <label className="note"><span>{label}{text.trim() && <em>Saved in this browser</em>}</span>
    <textarea ref={box} rows={3} autoFocus={autoFocus} value={text} placeholder="Write in your own words" onFocus={() => { typing.current = true; }} onBlur={() => { typing.current = false; setText(text.trim() ? text : ''); }}
      onChange={e => { setText(e.target.value); setNote(id, e.target.value); }} /></label>;
}

export function Dialog({ title, onClose, children, className }: { title: string; onClose: () => void; children: ReactNode; className?: string }) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => { const d = ref.current!; if (!d.open) d.showModal(); return () => d.close(); }, []);
  return <dialog ref={ref} className={className} aria-label={title} onCancel={e => { e.preventDefault(); onClose(); }} onClick={e => { if (e.target === ref.current) onClose(); }}>{children}</dialog>;
}
export const plural = (n: number, one: string, many = one + 's') => `${n} ${n === 1 ? one : many}`;
