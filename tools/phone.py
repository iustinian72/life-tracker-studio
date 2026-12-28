"""Gets the part of the phone app this program is built from, at the commit in phone.lock, into .phone.

python tools/phone.py            from GitHub
python tools/phone.py <folder>   from a copy of the phone project on this computer
"""
import pathlib, shutil, subprocess, sys, tarfile, io, tempfile
R = pathlib.Path(__file__).resolve().parent.parent; SHA = (R / "phone.lock").read_text().strip(); OUT = R / ".phone"
PARTS = ["app/src/main/java/com/lifetracker/app/engine", "app/src/main/java/com/lifetracker/app/sync", "app/src/test"]
def git(*a, d): return subprocess.run(["git", *a], cwd=d, check=True, capture_output=True).stdout
with tempfile.TemporaryDirectory() as t:
    src = sys.argv[1] if len(sys.argv) > 1 else t
    if src == t: git("init", "-q", d=t); git("fetch", "-q", "--depth", "1", "https://github.com/iustinian72/life-tracker.git", SHA, d=t)
    tar = git("archive", SHA, *PARTS, d=src)
if OUT.exists(): shutil.rmtree(OUT)
OUT.mkdir(); tarfile.open(fileobj=io.BytesIO(tar)).extractall(OUT); print("phone code", SHA[:7], "is in .phone")
