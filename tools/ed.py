"""Exact replacements from a JSON list [[file, old, new], ...] on stdin. Nothing is written unless every one fits."""
import json, sys
src = "src/main/kotlin/studio/"; files = {}; bad = 0
for f, a, b in json.load(sys.stdin):
    p = f if "/" in f else src + f; s = files.get(p) or open(p, encoding="utf8").read()
    if a not in s: bad += 1; print("NOT FOUND in", p, ":", a[:90])
    files[p] = s.replace(a, b)
if bad: sys.exit(1)
for p, s in files.items(): open(p, "w", encoding="utf8").write(s)
