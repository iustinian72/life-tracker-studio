#!/bin/bash
# Installs the version before with 60 days in it, puts the new one over it, and compares every row.  upgrade.sh <folder with the old package> <folder with the new one> <folder for results>
set -eu; old=$1; new=$2; out=$3; mkdir -p "$out"; . /etc/os-release; echo "== $PRETTY_NAME"
if command -v apt-get >/dev/null; then export DEBIAN_FRONTEND=noninteractive; apt-get update -qq; apt-get install -y -qq --no-install-recommends "$old"/*.deb xvfb xauth imagemagick python3 >/dev/null; put() { apt-get install -y -qq --no-install-recommends "$new"/*.deb >/dev/null; }; has() { dpkg-query -W -f '${Version}' life-tracker-studio; }
else dnf install -y -q "$old"/*.rpm xorg-x11-server-Xvfb xorg-x11-xauth ImageMagick procps-ng python3; put() { dnf install -y -q "$new"/*.rpm; }; has() { rpm -q --qf '%{VERSION}' life-tracker-studio; }; fi
Xvfb :7 -screen 0 1500x950x24 >/dev/null 2>&1 & sleep 2; export DISPLAY=:7 HOME=/tmp/person; mkdir -p $HOME/.local/share; export XDG_DATA_HOME=$HOME/.local/share XDG_CONFIG_HOME=$HOME/.config; data=$XDG_DATA_HOME/life-tracker-studio
rows() { python3 - "$1/studio.db" <<'P'
import sqlite3, sys, hashlib
d = sqlite3.connect(sys.argv[1]); names = sorted(r[0] for r in d.execute("select name from sqlite_master where type='table' and name not like 'sqlite_%'"))
for n in names:
    if n in ("flags", "flag", "meta"): continue
    l = sorted(repr(r) for r in d.execute(f'select * from "{n}"')); print(n, len(l), hashlib.sha256("\n".join(l).encode()).hexdigest()[:16])
P
}
run() { life-tracker-studio > "$out/$1.txt" 2>&1 & p=$!; sleep 20; kill -0 $p; import -window root "$out/$1.png" || true; kill $p; wait $p 2>/dev/null || true; [ ! -s "$data/problems.txt" ] || { cat "$data/problems.txt"; exit 1; }; }
was=$(has); echo "before: $was"; life-tracker-studio --selftest "$out/self" >/dev/null; cp -r "$out/self/home" "$data"; rm -rf "$out"/self/home*; run before; rows "$data" > "$out/rows-before.txt"; cat "$out/rows-before.txt"
put; now=$(has); echo "after: $now"; [ "$was" != "$now" ]; run after; rows "$data" > "$out/rows-after.txt"; cat "$out/rows-after.txt"
python3 - "$out" <<'P'
import sys; r = lambda n: {l.split()[0]: l.split()[1:] for l in open(f"{sys.argv[1]}/rows-{n}.txt")}; a, b = r("before"), r("after")
assert sum(int(v[0]) for v in a.values()) > 50, "nothing to compare"; bad = [k for k in a if a[k] != b.get(k)]; print("changed:", bad); sys.exit(bool(bad))
P
echo "== updated on $PRETTY_NAME"
