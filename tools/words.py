"""Lists every text of the desktop app that ro.json and ro-desk.txt don't translate yet.  python tools/words.py [out.txt]"""
import re, json, glob, sys, pathlib
R = pathlib.Path(__file__).resolve().parent.parent; RES = R / "src/main/resources"
def lits(s):
    """Every string literal with ${..} turned into {n}, inner literals as well, in order."""
    out = []; i = 0; n = len(s)
    def string(i):
        b = []; g = 0
        while i < n:
            c = s[i]
            if c == '\\': b.append({'n': '\n', 't': '\t', '"': '"', '\\': '\\', '$': '$'}.get(s[i+1], chr(int(s[i+2:i+6], 16)) if s[i+1] == 'u' else s[i+1])); i += 6 if s[i+1] == 'u' else 2; continue
            if c == '"': out.append(''.join(b)); return i + 1
            if c == '$' and s[i+1] == '{': b.append('{%d}' % g); g += 1; i = code(i + 2, True); continue
            if c == '$' and re.match(r'[A-Za-z_]', s[i+1]): b.append('{%d}' % g); g += 1; i += 1 + len(re.match(r'\w+', s[i+1:])[0]); continue
            b.append(c); i += 1
        return i
    def code(i, inner):
        d = 0
        while i < n:
            if s.startswith('"""', i): i = s.index('"""', i + 3) + 3; continue
            if s.startswith('//', i) : i = s.find('\n', i) if s.find('\n', i) > 0 else n; continue
            if s.startswith('/*', i): i = s.index('*/', i) + 2; continue
            c = s[i]
            if c == '"': i = string(i + 1); continue
            if c == "'": i += 4 if s[i+1] == '\\' and s[i+2] != 'u' else 8 if s[i+1] == '\\' else 3; continue
            if inner and c == '{': d += 1
            if inner and c == '}':
                if d == 0: return i + 1
                d -= 1
            i += 1
        return i
    code(0, False); return out
def norm(k): return re.sub(r'\{\d+\}', '{}', k.strip())
SKIP = {'Db.kt', 'SelfTest.kt', 'Windows.kt', 'Link.kt'}
def main():
    d = {}
    d.update(json.loads((RES / 'ro.json').read_text('utf8')))
    for l in (RES / 'ro-desk.txt').read_text('utf8').splitlines():
        if ' => ' in l:
            a, b = l.split(' => ', 1); d[a] = b
            if sorted(re.findall(r'\{\d+\}', a)) != sorted(re.findall(r'\{\d+\}', b)): print('gaps differ:', l)
    have = {norm(k).rstrip('.!?:').lower() for k in d}; seen = {}; 
    for p in sorted(glob.glob(str(R / 'src/main/kotlin/studio/*.kt'))):
        name = pathlib.Path(p).name
        if name in SKIP: continue
        for x in lits(open(p, encoding='utf8').read()):
            q = norm(x); w = re.sub(r'\{\}', ' ', q)
            if not re.search(r'[A-Za-z]{2}', w) or q.rstrip('.!?:').lower() in have or q in seen: continue
            if re.fullmatch(r'[\w./:*;%#,|=+\\-]*', w.strip()) and not re.search(r'^[A-Z][a-z]|^[a-z]{3,}$', w.strip()): continue
            seen[q] = (name, x.strip())
    o = '\n'.join(f'{n}\t{json.dumps(x, ensure_ascii=False)}' for n, x in seen.values()); open(sys.argv[1] if len(sys.argv) > 1 else R / '.overnight/words.txt', 'w', encoding='utf8').write(o); print(len(seen), 'texts,', sum(len(x) for _, x in seen.values()), 'letters')
if __name__ == '__main__': main()
