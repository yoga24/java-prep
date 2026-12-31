import hljs from 'highlight.js/lib/core';
import java from 'highlight.js/lib/languages/java';
import xml from 'highlight.js/lib/languages/xml';
import json from 'highlight.js/lib/languages/json';
import bash from 'highlight.js/lib/languages/bash';
import sql from 'highlight.js/lib/languages/sql';
import yaml from 'highlight.js/lib/languages/yaml';
import properties from 'highlight.js/lib/languages/properties';
import { Marked } from 'marked';
import { slugify } from './parse.ts';

Object.entries({ java, xml, json, bash, sql, yaml, properties }).forEach(([n, l]) => hljs.registerLanguage(n, l));

const esc = (s: string) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
const label = (s: string) => { const t = s.trim(), m = t.match(/^\*(.+)\*$/); return { text: esc((m ? m[1] : t).replace(/`/g, '')), hot: !!m }; };

export function diagram(kind: string, caption: string, source: string): string {
  const lines = source.split('\n').filter(l => l.trim());
  let body = '';
  if (kind === 'flow') {
    body = lines.map(l => {
      const arrow = /\s+-(?:\[([^\]]*)\]-)?>\s+/g;
      let out = '', from = 0;
      const box = (s: string) => { const n = label(s); return `<span class="node${n.hot ? ' hot' : ''}">${n.text}</span>`; };
      for (const m of l.matchAll(arrow)) { out += box(l.slice(from, m.index)) + `<span class="arrow">${m[1] ? `<i>${esc(m[1])}</i>` : ''}<b aria-label="then"></b></span>`; from = m.index + m[0].length; }
      return `<div class="flow">${out}${box(l.slice(from))}</div>`;
    }).join('');
  } else if (kind === 'cells') {
    body = `<div class="scroll"><table class="cells">${lines.map(l => `<tr>${l.split('|').map((c, i) => { const n = label(c); return i ? `<td${n.hot ? ' class="hot"' : ''}>${n.text}</td>` : `<th scope="row">${n.text}</th>`; }).join('')}</tr>`).join('')}</table></div>`;
  } else if (kind === 'layers') {
    body = `<div class="layers">${lines.map(l => { const i = l.indexOf(': '), a = label(i < 0 ? l : l.slice(0, i)), b = i < 0 ? '' : label(l.slice(i + 2)).text; return `<div${a.hot ? ' class="hot"' : ''}><b>${a.text}</b>${b ? `<span>${b}</span>` : ''}</div>`; }).join('')}</div>`;
  } else {
    const depth = (l: string) => Math.floor((l.length - l.trimStart().length) / 2);
    let open = -1;
    for (const l of lines) {
      const d = Math.min(depth(l), open + 1), n = label(l);
      if (d > open) body += '<ul>'; else body += '</li>' + '</ul></li>'.repeat(open - d);
      open = d;
      body += `<li><span${n.hot ? ' class="hot"' : ''}>${n.text}</span>`;
    }
    body = `<div class="tree scroll">${body}${'</li></ul>'.repeat(open + 1)}</div>`;
  }
  return `<figure class="diagram">${body}<figcaption>${esc(caption)}</figcaption></figure>`;
}

const NAMES: Record<string, string> = { java: 'Java', text: 'Output', bash: 'Command', xml: 'XML', json: 'JSON', sql: 'SQL', yaml: 'YAML', properties: 'Properties' };
export function codeBlock(text: string, info = 'java'): string {
  const [lang, kind, ...rest] = info.split(/\s+/);
  if (lang === 'diagram') return diagram(kind, rest.join(' '), text);
  const code = hljs.getLanguage(lang) ? hljs.highlight(text, { language: lang }).value : esc(text);
  const name = lang === 'java' && kind === 'error' ? 'Java, does not compile' : lang === 'java' && kind === 'fragment' ? 'Java, extract' : NAMES[lang] ?? lang;
  return `<div class="code ${lang === 'text' ? 'out' : ''}${kind === 'error' ? 'err' : ''}"><div class="code-head"><span>${esc(name)}</span><button type="button" data-copy>Copy</button></div><pre tabindex="0"><code>${code}</code></pre></div>`;
}

function make(ids: boolean) {
  let h2 = '';
  return new Marked({
    gfm: true,
    hooks: { preprocess: (s: string) => { h2 = ''; return s; } },
    renderer: {
      code: ({ text, lang }) => codeBlock(text, lang || 'text'),
      heading({ tokens, depth, text }) {
        const own = slugify(text);
        if (depth === 2) h2 = own;
        return `<h${depth}${ids ? ` id="${depth === 2 ? own : `${h2}--${own}`}" tabindex="-1"` : ''}>${this.parser.parseInline(tokens)}</h${depth}>\n`;
      },
      table(token) {
        const row = (cells: typeof token.header, tag: string) => `<tr>${cells.map((c, i) => `<${tag === 'td' && i === 0 ? 'th scope="row"' : tag}>${this.parser.parseInline(c.tokens)}</${tag === 'td' && i === 0 ? 'th' : tag}>`).join('')}</tr>`;
        return `<div class="scroll table" tabindex="0"><table><thead>${row(token.header, 'th')}</thead><tbody>${token.rows.map(r => row(r, 'td')).join('')}</tbody></table></div>`;
      },
    },
  });
}
const withIds = make(true), without = make(false), cache = new Map<string, string>();
const cached = (key: string, f: () => string) => { let v = cache.get(key); if (v === undefined) cache.set(key, v = f()); return v; };
export const lessonHtml = (md: string) => cached('L' + md, () => withIds.parse(md, { async: false }));
export const html = (md: string) => cached('H' + md, () => without.parse(md, { async: false }));
export const inline = (md: string) => cached('I' + md, () => without.parseInline(md, { async: false }) as string);
