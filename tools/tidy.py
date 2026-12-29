"""Kotlin can't read `fun a() = x; more` on one line inside a function. This puts what follows on its own line."""
import glob, io, re, sys
def tidy(s):
    out = []
    for line in s.split("\n"):
        ind = re.match(r"\s*", line)[0] + "    "; pos = 0
        while True:
            m = re.search(r"\bfun (?:<[^>]*> )?[\w.]+\(", line[pos:])
            if not m: break
            i = pos + m.end(); depth = 1; q = None; eq = False; pos = i
            while i < len(line):
                c = line[i]
                if q:
                    if c == "\\": i += 1
                    elif c == q: q = None
                elif c == '"' or c == "'": q = c
                elif c in "([{":
                    if depth == 0 and c == "{" and not eq: break
                    depth += 1
                elif c in ")]}":
                    depth -= 1
                    if depth < 0: break
                elif depth == 0 and c == "=" and not eq: eq = True
                elif depth == 0 and c == ";":
                    if eq and line[i + 1:].strip(): out.append(line[:i]); line = ind + line[i + 1:].lstrip(); pos = 0
                    break
                i += 1
        out.append(line)
    return "\n".join(out)
for p in sys.argv[1:] or glob.glob("src/**/*.kt", recursive=True):
    s = io.open(p, encoding="utf8", newline="").read(); t = tidy(s)
    if t != s: io.open(p, "w", encoding="utf8", newline="").write(t); print("tidied", p)
