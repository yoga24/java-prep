// Connects Monaco to the completion service, and records what the user would see.
const START = `import java.util.List;

class Solution {
    int total(List<String> words) {
        int sum = 0;
        
        return sum;
    }
}
`;
window.calls = []; window.errors = []; window.release = 21;
addEventListener('securitypolicyviolation', e => errors.push('CSP ' + e.violatedDirective + ' ' + e.blockedURI));
addEventListener('error', e => errors.push('ERR ' + e.message)); addEventListener('unhandledrejection', e => errors.push('REJ ' + (e.reason && e.reason.message)));
require.config({ paths: { vs: '/vs' } });
require(['vs/editor/editor.main'], () => {
    let seq = Date.now();
    monaco.languages.registerCompletionItemProvider('java', {
        triggerCharacters: ['.', ':', '@'],
        async provideCompletionItems(model, position, context, token) {
            const text = model.getValue(monaco.editor.EndOfLinePreference.LF), before = model.getValueInRange(new monaco.Range(1, 1, position.lineNumber, position.column), monaco.editor.EndOfLinePreference.LF);
            const stop = new AbortController(); token.onCancellationRequested(() => stop.abort());
            const call = { at: performance.now(), status: 'cancelled', items: [] }; calls.push(call);
            let list;
            try {
                const r = await fetch(`/complete?seq=${++seq}&release=${release}&cursor=${before.length}`, { method: 'POST', body: text, signal: stop.signal });
                call.status = r.status; if (!r.ok) return { suggestions: [] };
                list = await r.json();
            } catch (e) { if (e.name !== 'AbortError') call.status = 'failed'; return { suggestions: [] }; }
            call.items = list.map(i => i[0]); call.ms = performance.now() - call.at;
            // One row for a name. Otherwise 13 versions of append() hide everything after them.
            const versions = {}; for (const i of list) versions[i[0]] = (versions[i[0]] || 0) + 1;
            const done = new Set(); list = list.filter(i => !done.has(i[0]) && done.add(i[0]));
            // Not getWordUntilPosition: for Java, Monaco counts @ as part of the word, and "@Over" would match nothing.
            const typed = before.match(/[\p{L}\p{N}_$]*$/u)[0].length, range = new monaco.Range(position.lineNumber, position.column - typed, position.lineNumber, position.column);
            const reference = /::\w*$/.test(before), K = monaco.languages.CompletionItemKind;
            return { suggestions: list.map(([name, shown, type], n) => {
                const method = shown.includes('('), outside = !method && /^java\./.test(type);
                const known = !outside || type === 'java.lang' || text.includes(`import ${type}.*;`) || text.includes(`import ${type}.${name};`);
                return {
                    label: { label: name, detail: shown.slice(name.length) + (versions[name] > 1 ? ` +${versions[name] - 1}` : ''), description: type }, kind: method ? K.Method : outside ? K.Class : K.Variable,
                    insertText: !method || reference ? name : shown.endsWith('()') && versions[name] === 1 ? name + '()' : name + '($0)',
                    insertTextRules: monaco.languages.CompletionItemInsertTextRule.InsertAsSnippet, sortText: String(n).padStart(5, '0'), range,
                    additionalTextEdits: known ? [] : [{ range: new monaco.Range(1, 1, 1, 1), text: `import ${type}.${name};\n` }]
                };
            }) };
        }
    });
    window.editor = monaco.editor.create(document.getElementById('editor'), { value: START, language: 'java', wordBasedSuggestions: 'off', inlineSuggest: { enabled: false }, quickSuggestions: { other: 'on', comments: 'off', strings: 'off' }, automaticLayout: true, fontSize: 14 });
    document.getElementById('state').textContent = 'Ready, Monaco ' + (monaco.editor.VERSION || '');
});
window.rows = () => { const w = document.querySelector('.suggest-widget.visible'); return w ? [...w.querySelectorAll('.monaco-list-row')].sort((a, b) => a.dataset.index - b.dataset.index).map(r => r.querySelector('.label-name').textContent) : null; };
window.wait = ms => new Promise(r => setTimeout(r, ms));
/** Puts the cursor at a position of the test list and types the last character, as a person would. */
window.position = async c => {
    const typed = /[\w.:@]$/.test(c.before), start = typed ? c.before.slice(0, -1) : c.before;
    editor.trigger('test', 'hideSuggestWidget'); editor.setValue(start + c.after); editor.setPosition(editor.getModel().getPositionAt(start.length)); editor.focus();
    const n = calls.length, t = performance.now();
    if (typed) editor.trigger('keyboard', 'type', { text: c.before.slice(-1) }); else editor.trigger('test', 'editor.action.triggerSuggest', {});
    let seen = null; const quiet = /comment|string$|text-block$/.test(c.id) ? 500 : 1500;
    while (performance.now() - t < quiet) { await wait(4); seen = rows(); if (seen && seen.length) break; if (calls.length > n && calls.at(-1).ms && !calls.at(-1).items.length) { await wait(50); break; } }
    return { ms: performance.now() - t, rows: seen, items: calls.length > n ? calls.at(-1).items : [], asked: calls.length > n, delay: calls.length > n ? calls.at(-1).at - t : 0, service: calls.length > n ? calls.at(-1).ms : 0 };
};
window.runAll = async (from, to) => {
    const all = (await (await fetch('/cases')).json()).slice(from, to), out = { n: 0, ok: 0, top: 0, expected: 0, wrong: [], times: [], delay: [], service: [] };
    for (const c of all) {
        const r = await position(c); out.n++; const bad = [];
        for (const e of c.expect.split(',')) {
            const want = e[0] === '+' && c.min <= release, name = e.slice(1);
            if (r.items.includes(name) !== want && !(c.min > release && c.id.startsWith('pattern'))) bad.push(e);
            if (want && /\w\w$/.test(c.before)) { out.expected++; if ((r.rows || []).slice(0, 8).includes(name)) out.top++; else bad.push('not in first 8 ' + name); }
            if (want && !r.rows) bad.push('no list shown');
        }
        if (bad.length) out.wrong.push(c.id + ': ' + bad + ' / ' + (r.rows || []).slice(0, 5)); else out.ok++;
        if (r.rows) { out.times.push(r.ms); out.delay.push(r.delay); out.service.push(r.service); }
    }
    for (const k of ['times', 'delay', 'service']) { const t = out[k].sort((a, b) => a - b); out[k] = t.length ? [t.length, Math.round(t[t.length >> 1]), Math.round(t[Math.ceil(t.length * .95) - 1]), Math.round(t.at(-1))].join(' / ') : null; }
    return out;
};
