"""Keeps an unattended night of work from going in circles. The limits live here, not in anyone's good intentions.

  start [--hours 8]        new night: clock, counters, task list from tools/backlog.txt
  next                     what to do now: GO <task>, or STOP <why>. Once per round.
  check                    build, tests and window pictures with hard time limits. Says OK, FIX or PARK.
  done "<what changed>"    saves the task. Only after an OK check of exactly these files.
  park "<why>"             puts unfinished work on its own branch and goes back to the last good version
  add "<task>"             a new idea. Refused if it was already done, parked or planned.
  lens                     the next way to look at the app when the list is empty. Each comes up once.
  status                   the night so far

A file called STOP in the project folder ends the night at the next round.
"""
import difflib, hashlib, json, os, re, shutil, subprocess, sys, time
from pathlib import Path

ROOT = Path(os.environ.get("GUARD_ROOT", Path(__file__).resolve().parent.parent))
PHONE = Path(os.environ.get("GUARD_PHONE", ROOT.parent / "Life Tracker App"))
BOX = ROOT / ".overnight"; STATE = BOX / "state.json"
GRADLE = os.environ.get("GUARD_GRADLE", r"C:\Users\iusti\Android\gradle-8.14.3\bin\gradle.bat")
JAVA = r"C:\Program Files\Microsoft\jdk-21.0.8.9-hotspot"
# Its own list of background builders, so stopping them never touches anyone else's.
OWN = f"-Dorg.gradle.daemon.registry.base={BOX / 'daemon'}"

ROUNDS, TASKS = 60, 60                 # a night
FAILS, SAME, MINUTES = 6, 3, 90        # one task: failed checks, the same error, time
EMPTY, PARKED = 3, 3                   # in a row: rounds that saved nothing, tasks given up
FREE_GB = 3
REST = 6                               # hours before a new night can start by itself

LENSES = ["First minute: a new user with no data. Is every step obvious?", "Daily use: log a whole day with the keyboard only. Count the keys.", "Five years of data: scroll, zoom, select. Anything slow?",
          "Small window 900x600 and text at 160 percent. Anything cut or overlapping?", "Every theme, light and dark. Anything hard to read?", "Mistakes: wrong input, undo, broken backup file, closing in the middle of a save.",
          "Words: every label, tooltip and error in plain language and consistent.", "Numbers: five values on each view recalculated by hand from sample data.", "Looks: spacing, alignment, hierarchy, hover and focus states across all views.", "One thing you'd miss tomorrow: the single most useful feature not there yet."]


def load():
    if not STATE.exists(): sys.exit("No night has been started. Run: python tools/guard.py start")
    return json.loads(STATE.read_text("utf8"))
def save(s):
    BOX.mkdir(exist_ok=True); t = STATE.with_suffix(".tmp"); t.write_text(json.dumps(s, indent=1, ensure_ascii=False), "utf8"); t.replace(STATE)
def say(s, line):
    s["log"].append(time.strftime("%H:%M ") + line); save(s); print(line)
def git(repo, *a, ok=True):
    r = subprocess.run(["git", "-C", str(repo), "-c", "user.name=Life Tracker", "-c", "user.email=local@localhost", "-c", "core.safecrlf=false", *a], capture_output=True, text=True, encoding="utf8", timeout=60, stdin=subprocess.DEVNULL)
    if ok and r.returncode: raise RuntimeError(f"git {a[0]}: {r.stderr.strip()[:300]}")
    return r.stdout.strip()
def repos(): return [r for r in (ROOT, PHONE) if (r / ".git").exists()]
def dirty(r): return bool(git(r, "status", "--porcelain"))
def tree(): 
    out = []
    for r in repos(): git(r, "add", "-A"); out.append(git(r, "write-tree"))
    return " ".join(out)
def now(s): return next((t for t in s["tasks"] if t["state"] == "now"), None)
def need(s): return now(s) or sys.exit("No task is open. Run: next")

def run(cmd, cwd, limit, log):
    """Runs with output to a file, so a leftover background process can't hold a pipe open. Past the limit everything it started is ended."""
    env = {**os.environ, "JAVA_HOME": JAVA}
    with open(log, "wb") as f:
        p = subprocess.Popen(cmd, cwd=cwd, stdout=f, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, env=env)
        try: return p.wait(limit)
        except subprocess.TimeoutExpired:
            subprocess.run(["taskkill", "/T", "/F", "/PID", str(p.pid)], capture_output=True); quiet(); return None
def quiet():
    if "GUARD_GRADLE" in os.environ: return
    try: subprocess.run([GRADLE, OWN, "--stop"], cwd=ROOT, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, stdin=subprocess.DEVNULL, env={**os.environ, "JAVA_HOME": JAVA}, timeout=40)
    except subprocess.TimeoutExpired: pass

def errors(log):
    l = [x.strip() for x in Path(log).read_text("utf8", "replace").splitlines()]
    return [x for x in l if re.match(r"e: |.*\bFAILED$|.*(Exception|Error)\b.*:|> .*(wrong|failed)", x)][:25] or l[-8:]
def mark(e): return hashlib.sha1(re.sub(r"\d+|file:\S+", "#", "\n".join(sorted(set(e)))[:4000]).encode()).hexdigest()[:10]
def tests(repo):
    n = 0
    for f in repo.glob("build/test-results/test/*.xml"): n += int(re.search(r'tests="(\d+)"', f.read_text("utf8", "replace")[:2000])[1])
    return n


def start(a):
    if STATE.exists() and load().get("open"): print("Continuing the night already started."); return status()
    if STATE.exists() and time.time() - load().get("ended", 0) < REST * 3600 and "--again" not in a: print("STOP the night is over. A new one needs the user: start --again"); return
    for r in repos():
        if dirty(r): sys.exit(f"Unsaved changes in {r}. Save or park them first.")
    hours = float(a[a.index("--hours") + 1]) if "--hours" in a else 8
    lines = [x.strip() for x in (ROOT / "tools" / "backlog.txt").read_text("utf8").splitlines() if x.strip() and not x.startswith("#")]
    s = dict(open=True, began=time.time(), until=time.time() + hours * 3600, rounds=0, empty=0, parked=0, tests=0, lens=0, good="", tasks=[dict(name=x, state="todo", fails=0, seen={}) for x in lines], log=[])
    (ROOT / "STOP").unlink(missing_ok=True); say(s, f"Night started: {len(lines)} tasks, until {time.strftime('%H:%M', time.localtime(s['until']))}.")

def halt(s, why): s["open"] = False; s["ended"] = time.time(); quiet(); say(s, "STOP " + why); sys.exit(0)
def nxt(a):
    s = load()
    if not s["open"]: print("STOP the night is over"); return
    s["rounds"] += 1; s["empty"] += 1  # done and park set it back
    if (ROOT / "STOP").exists(): halt(s, "you asked for it (STOP file)")
    if time.time() > s["until"]: halt(s, "time is up")
    if s["rounds"] > ROUNDS: halt(s, f"{ROUNDS} rounds")
    if s["empty"] > EMPTY: halt(s, f"{EMPTY} rounds in a row saved nothing")
    if s["parked"] >= PARKED: halt(s, f"{PARKED} tasks in a row had to be given up, so something bigger is wrong")
    if shutil.disk_usage(ROOT).free < FREE_GB * 2**30: halt(s, "the disk is nearly full")
    t = now(s)
    if t:
        if spent(t): return say(s, f"PARK {t['name']}: {spent(t)}. Run: park")
        return say(s, f"GO on with: {t['name']}")
    t = next((t for t in s["tasks"] if t["state"] == "todo"), None)
    if not t:
        if s["lens"] >= len(LENSES) or len(s["tasks"]) >= TASKS: halt(s, "everything is done and every lens was used")
        s["empty"] -= 1; return say(s, "LIST EMPTY. Run: lens, look at the app that way, then add at most 3 tasks")
    t["state"] = "now"; t["at"] = time.time(); say(s, f"GO {t['name']}")

def spent(t):
    if t["fails"] >= FAILS: return f"{FAILS} failed checks"
    if max(t["seen"].values(), default=0) >= SAME: return f"the same error {SAME} times"
    if time.time() - t["at"] > MINUTES * 60: return f"{MINUTES} minutes on one task"
def check(a):
    s = load(); t = need(s); s["good"] = ""; BOX.mkdir(exist_ok=True); bad = None
    steps = [("tests", [GRADLE, OWN, "--console=plain", "test"], ROOT, 240), ("pictures", [GRADLE, OWN, "--console=plain", "test", "-Ponly=ShotTest"], ROOT, 120)]
    if PHONE in repos() and dirty(PHONE): steps.append(("phone", [GRADLE, OWN, "--console=plain", ":app:testDebugUnitTest"], PHONE, 600))
    if "GUARD_STEPS" in os.environ: steps = [(n, c, ROOT, l) for n, c, l in json.loads(os.environ["GUARD_STEPS"])]
    for name, cmd, cwd, limit in steps:
        at = time.time(); log = BOX / f"{name}.log"; code = run(cmd, cwd, limit, log)
        if code is None: bad = [f"{name} hung and was ended after {limit} s"]
        elif code: bad = errors(log)
        if bad: break
        print(f"  {name}: fine, {time.time() - at:.0f} s")
        if name == "tests":
            n = tests(ROOT)
            if n < s["tests"]: bad = [f"{s['tests'] - n} tests went missing ({n} now)"]; break
            top = n
    if not bad:
        s["tests"] = max(s["tests"], locals().get("top", 0)); s["good"] = tree(); return say(s, f"OK {t['name']} ({s['tests']} tests)")
    k = mark(bad); t["fails"] += 1; t["seen"][k] = t["seen"].get(k, 0) + 1; print("\n".join("  " + x[:300] for x in bad[:12]))
    say(s, f"PARK {t['name']}: {spent(t)}. Run: park" if spent(t) else f"FIX {t['name']}: failed check {t['fails']} of {FAILS}, this error {t['seen'][k]} of {SAME}. Change the approach, don't repeat it.")

def done(a):
    s = load(); t = need(s)
    if not s["good"] or s["good"] != tree(): sys.exit("These files have not passed a check. Run: check")
    note = (a[0] if a else t["name"]).strip(); saved = False
    for r in repos():
        if dirty(r): git(r, "commit", "-m", f"{note}\n\nCo-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>"); saved = True
    if not saved: sys.exit("Nothing changed, so nothing is done. Work on it, or park it.")
    t["state"] = "done"; t["note"] = note; s["empty"] = s["parked"] = 0; s["good"] = ""; say(s, f"DONE {note}")
def park(a):
    s = load(); t = need(s); b = "parked/" + (re.sub(r"[^a-z0-9]+", "-", t["name"].lower()).strip("-")[:40] or "task") + time.strftime("-%H%M%S")
    for r in repos():
        if dirty(r):
            home = git(r, "branch", "--show-current"); git(r, "checkout", "-b", b); git(r, "add", "-A"); git(r, "commit", "-m", f"Parked: {t['name']}"); git(r, "checkout", home); t["branch"] = b
    t["state"] = "parked"; t["note"] = a[0] if a else "no reason given"; s["parked"] += 1; s["empty"] = 0; s["good"] = ""; say(s, f"PARKED {t['name']}: {t['note']}" + (f" (kept on {b})" if "branch" in t else ""))
def add(a):
    s = load(); new = " ".join(a).strip()
    if not new: sys.exit("What is the task?")
    if len(s["tasks"]) >= TASKS: sys.exit(f"Refused: {TASKS} tasks is enough for one night.")
    for t in s["tasks"]:
        for old in (t["name"], t.get("note", "")):
            if difflib.SequenceMatcher(None, new.lower(), old.lower()).ratio() > .75: sys.exit(f"Refused, too close to one that is {t['state']}: {t['name']}")
    s["tasks"].append(dict(name=new, state="todo", fails=0, seen={})); say(s, f"ADDED {new}")
def lens(a):
    s = load()
    if s["lens"] >= len(LENSES): sys.exit("Every lens was used.")
    s["lens"] += 1; say(s, "LENS " + LENSES[s["lens"] - 1])
def status(a=()):
    s = load(); c = {k: sum(t["state"] == k for t in s["tasks"]) for k in ("done", "now", "todo", "parked")}
    print(f"{'Running' if s['open'] else 'Over'}: {c['done']} done, {c['todo'] + c['now']} left, {c['parked']} parked, round {s['rounds']} of {ROUNDS}, {max(0, s['until'] - time.time()) / 3600:.1f} h left, {s['tests']} tests")
    for t in s["tasks"]:
        if t["state"] != "todo": print(f"  [{t['state']}] {t['name']}" + (f": {t['note']}" if t.get("note") and t["note"] != t["name"] else ""))

if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf8"); f = dict(start=start, next=nxt, check=check, done=done, park=park, add=add, lens=lens, status=status).get(sys.argv[1] if len(sys.argv) > 1 else "")
    f(sys.argv[2:]) if f else print(__doc__)
