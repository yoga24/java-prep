"""Compares recorded steps with the debugger's view: order of lines, method, call depth and every variable."""
import json, re, subprocess, sys, os, glob
classes, steps, tmp = sys.argv[1:4]
java = '/usr/bin/java'; harness = '../../../../prepdesk/backend/runner/src/main/resources/com/prepdesk/runner/PrepDeskHarness.java.txt'
def show(v, inner=False):
    if v is None: return 'null'
    if isinstance(v, bool): return str(v).lower()
    if not isinstance(v, dict): return str(v)
    if 'char' in v: return v['char']
    if 'array' in v: return '[' + ', '.join(show(x) for x in v['array']) + ']'
    if 'items' in v: return '[' + ', '.join(show(x, True) for x in v['items']) + ']'
    if 'entries' in v: return '{' + ', '.join(show(a, True) + '=' + show(b, True) for a, b in v['entries']) + '}'
    if 'object' in v: return v['object'] + '[' + ', '.join(k + '=' + ('obj' if isinstance(x, dict) and ('object' in x or 'ref' in x) else show(x)) for k, x in v['fields'].items()) + ']'
    return 'JDK'
lines = values = skipped = 0; bad = []
for f in sorted(glob.glob('programs/*.java')):
    n = os.path.basename(f)[:-5]; d = f'{tmp}/{n}'; os.makedirs(d, exist_ok=True)
    src = open(f).read(); m, i, _ = src.split('\n')[0][3:].split(' | ')
    open(d + '/Solution.java', 'w').write(src); open(d + '/PrepDeskHarness.java', 'w').write(open(harness).read())
    subprocess.run(['javac', '-g', '--release', '21', '-d', d, d + '/Solution.java', d + '/PrepDeskHarness.java'], check=True)
    subprocess.run([java, '--add-modules', 'jdk.jdi', '-cp', classes, 'Oracle', d, m, i, d + '/oracle.txt'], check=True, timeout=120)
    want = [l.split('\t') for l in open(d + '/oracle.txt', encoding='utf-8').read().splitlines()]
    got = [x for x in map(json.loads, open(f'{steps}/{n}.steps')) if 'line' in x]
    k = 0
    if len(want) != len(got): bad.append(f'{n}: {len(got)} steps, debugger {len(want)}')
    for a, b in zip(want, got):
        lines += 1
        if a[:3] != [str(b['line']), b['method'], str(b['depth'])]: bad.append(f'{n} step {k}: {a[:3]} / {b["line"]} {b["method"]} {b["depth"]}'); break
        w = dict(x.split('=', 1) for x in a[3:]); g = {x: y for x, y in b['vars'].items() if x != 'this'}
        if set(w) != set(g): bad.append(f'{n} step {k}: variables {sorted(w)} / {sorted(g)}')
        for x in set(w) & set(g):
            s = show(g[x])
            if s == 'JDK': skipped += 1; continue
            values += 1
            if w[x] != s: bad.append(f'{n} step {k} {x}: {w[x]} / {s}')
        k += 1
print(f'{lines} steps and {values} values compared, {skipped} values of other JDK types not compared, {len(bad)} differences'); print('\n'.join(bad[:15]))
