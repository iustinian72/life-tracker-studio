"""Tries to get the guard stuck. Uses throwaway folders only: python tools/guard_test.py"""
import json, os, subprocess, sys, tempfile, time
from pathlib import Path
G = Path(__file__).with_name("guard.py"); PY = sys.executable

class Night:
    def __init__(s, tasks=("Build alpha", "Paint the bridge", "Count sheep")):
        s.d = tempfile.TemporaryDirectory(ignore_cleanup_errors=True); s.r = Path(s.d.name) / "desk"; (s.r / "tools").mkdir(parents=True); (s.r / "tools/backlog.txt").write_text("\n".join(tasks)); (s.r / ".gitignore").write_text(".overnight/\nSTOP\n")
        s.steps([PY, "-c", "print('fine')"]); s.git("init", "-qb", "main"); s.git("add", "-A"); s.git("commit", "-qm", "0"); s("start")
    def git(s, *a): return subprocess.run(["git", "-C", str(s.r), "-c", "user.name=t", "-c", "user.email=t@t", *a], capture_output=True, text=True).stdout.strip()
    def steps(s, cmd, limit=20): s.env = {**os.environ, "GUARD_ROOT": str(s.r), "GUARD_PHONE": str(s.r / "none"), "GUARD_GRADLE": "none", "GUARD_STEPS": json.dumps([["build", cmd, limit]])}
    def __call__(s, *a): r = subprocess.run([PY, str(G), *a], env=s.env, capture_output=True, text=True, encoding="utf8", timeout=60); assert "Traceback" not in r.stderr, r.stderr; return r.stdout + r.stderr
    def work(s, n): (s.r / f"{n}.txt").write_text(str(time.time()))
    def state(s, **k): f = s.r / ".overnight/state.json"; d = json.loads(f.read_text("utf8")); d.update(k); f.write_text(json.dumps(d), "utf8")

def same_error():
    n = Night(); n("next"); n.steps([PY, "-c", "import time; print('e: line', int(time.time()*1000), 'broken'); exit(1)"]); n.work("a")
    o = [n("check") for _ in range(3)]; assert "FIX" in o[0] and "FIX" in o[1] and "PARK" in o[2], o
    assert "PARK" in n("next"); assert "PARKED" in n("park", "no luck"); assert not (n.r / "a.txt").exists() and n.git("branch", "--show-current") == "main"
    b = n.git("branch", "--list", "parked/*").strip(); assert "a.txt" in n.git("ls-tree", "--name-only", b); assert "GO Paint" in n("next")
def new_errors_forever():
    n = Night(); n("next"); n.work("a"); o = ""
    for i in range(6): n.steps([PY, "-c", f"print('e: {'abcdef'[i] * 9}'); exit(1)"]); o = n("check")
    assert "PARK" in o and "6 failed" in o, o
def hang():
    n = Night(); n("next"); n.steps([PY, "-c", "import subprocess,sys; subprocess.run([sys.executable,'-c','import time; time.sleep(300)'])"], 3); t = time.time(); o = n("check"); assert "hung" in o and time.time() - t < 20, o
def idle_rounds():
    n = Night(); o = [n("next") for _ in range(4)]; assert "GO" in o[2] and "STOP" in o[3], o; assert "STOP" in n("next")
def no_second_night():
    n = Night(); n.state(until=0); assert "STOP" in n("next"); assert "STOP" in n("start") and "STOP" in n("next"); assert "started" in n("start", "--again") and "GO" in n("next")
def cheating():
    n = Night(); n("next"); assert "have not passed" in n("done", "x"); n("check"); assert "Nothing changed" in n("done", "x"); n.work("a"); assert "have not passed" in n("done", "x"); n("check"); n.work("b"); assert "have not passed" in n("done", "x"); n("check"); assert "DONE" in n("done", "Alpha built"); assert n.git("log", "-1", "--format=%s") == "Alpha built"
def same_idea():
    n = Night(); assert "Refused" in n("add", "Build the alpha"); assert "ADDED" in n("add", "Teach the dog to swim"); assert "Refused" in n("add", "Teach a dog to swim")
def three_given_up():
    n = Night(("Build alpha", "Paint the bridge", "Count sheep", "Bake bread")); [(n("next"), n("park", "no")) for _ in range(3)]; assert "STOP" in n("next")
def clock_file_and_task_time():
    n = Night(); n.state(until=time.time() - 1); assert "STOP time" in n("next"); n = Night(); (n.r / "STOP").write_text(""); assert "STOP you" in n("next")
    n = Night(); n("next"); f = n.r / ".overnight/state.json"; d = json.loads(f.read_text("utf8")); d["tasks"][0]["at"] -= 91 * 60; f.write_text(json.dumps(d), "utf8"); assert "PARK" in n("next")
def polishing_ends():
    n = Night(("Build alpha",)); n("next"); n.work("a"); n("check"); n("done", "Alpha built"); k = 0
    while "LIST EMPTY" in (o := n("next")): assert "LENS" in n("lens"); k += 1; assert k < 20
    assert "STOP everything" in o and k == 10, (o, k)

if __name__ == "__main__":
    from concurrent.futures import ThreadPoolExecutor
    L = [same_error, new_errors_forever, hang, idle_rounds, no_second_night, cheating, same_idea, three_given_up, clock_file_and_task_time, polishing_ends]; bad = 0
    with ThreadPoolExecutor(4) as x:
        for f, r in [(f, x.submit(f)) for f in L]:
            try: r.result(); print("ok  ", f.__name__)
            except Exception as e: bad += 1; print("FAIL", f.__name__, repr(e)[:600])
    sys.exit(bad)
