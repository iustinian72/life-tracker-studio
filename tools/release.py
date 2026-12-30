"""Builds what people download: release/Life-Tracker-Studio-Setup-<version>.exe and a portable zip. Tests both before saying so.  python tools/release.py"""
import hashlib, os, re, shutil, subprocess, sys, tempfile, time, zipfile
from pathlib import Path
R = Path(__file__).resolve().parent.parent; OUT = R / "release"; BOX = R / ".overnight"; BOX.mkdir(exist_ok=True); OUT.mkdir(exist_ok=True)
V = re.search(r'packageVersion = "([\d.]+)"', (R / "build.gradle.kts").read_text("utf8"))[1]; NAME = "Life Tracker Studio"
CSC = r"C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe"; env = {**os.environ, "JAVA_HOME": os.environ.get("JAVA_HOME") or r"C:\Program Files\Microsoft\jdk-21.0.8.9-hotspot"}
def go(cmd, limit, log, **k):
    with open(BOX / log, "wb") as f: c = subprocess.run(cmd, stdout=f, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL, timeout=limit, **k).returncode
    if c: print((BOX / log).read_text("utf8", "replace")[-1500:]); sys.exit(f"stopped: {log} said {c}")
t = time.time(); go([shutil.which("gradle.bat") or shutil.which("gradle") or r"C:\Users\iusti\Android\gradle-8.14.3\bin\gradle.bat", f"-Dorg.gradle.daemon.registry.base={BOX / 'daemon'}", "--console=plain", "createDistributable"], 1200, "package.log", cwd=R, env=env)
app = R / "build/compose/binaries/main/app" / NAME; assert (app / f"{NAME}.exe").exists(); print(f"packaged, {time.time() - t:.0f} s")
go([sys.executable, str(R / "tools/letters.py"), str(app)], 60, "letters.log")  # starts from folders like C:\\Users\\Ștefan, too
def test(d, what):
    x = Path(tempfile.mkdtemp(prefix="lts-ăîș-")); c = subprocess.run([str(d / f"{NAME}.exe"), "--selftest", str(x)], timeout=120).returncode; print(f"{what}:\n" + (x / "selftest.txt").read_text("utf8") if (x / "selftest.txt").exists() else "no answer"); shutil.copy(x / "screen.png", BOX / "self.png") if (x / "screen.png").exists() else None; shutil.rmtree(x, ignore_errors=True)
    if c: sys.exit(what + " failed its self-test")
test(app, "the packaged app")
work = Path(tempfile.mkdtemp(prefix="lts-setup-")); src = work / "Setup.cs"; src.write_text((R / "tools/setup/Setup.cs").read_text("utf8").replace('"VERSION.0"', f'"{V}.0"').replace('"VERSION"', f'"{V}"'), "utf-8-sig")
base = [CSC, "/nologo", "/target:winexe", "/optimize+", f"/win32icon:{R / 'icon.ico'}", "/r:System.IO.Compression.dll", "/r:System.IO.Compression.FileSystem.dll", "/r:Microsoft.CSharp.dll"]
go(base + [f"/out:{app / 'Uninstall.exe'}", str(src)], 60, "csc1.log")
z = work / "app.zip"
with zipfile.ZipFile(z, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as f:
    for p in sorted(app.rglob("*")): f.write(p, p.relative_to(app))
setup = OUT / f"Life-Tracker-Studio-Setup-{V}.exe"; setup.unlink(missing_ok=True); go(base + [f"/res:{z},app.zip", f"/out:{setup}", str(src)], 120, "csc2.log")
port = OUT / f"Life-Tracker-Studio-{V}-portable.zip"; port.unlink(missing_ok=True)
with zipfile.ZipFile(z) as a, zipfile.ZipFile(port, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as b:
    for i in a.infolist():
        if i.filename != "Uninstall.exe": b.writestr(f"{NAME}/{i.filename}", a.read(i))
# install, test, install over it, remove: in a throwaway folder, without touching shortcuts or the registry
d = work / "Ștefan & 你好 (1)" / NAME; d.parent.mkdir(); q = [str(setup), "/quiet", f"/dir={d}", "/noshortcuts", "/noregistry"]
for k in range(2): assert subprocess.run(q, timeout=180).returncode == 0, "the installer failed"
test(d, "the installed app"); (d.parent / "other").mkdir(); (d.parent / "other" / "mine.txt").write_text("x"); assert subprocess.run([str(setup), "/quiet", f"/dir={d.parent / 'other'}", "/noshortcuts", "/noregistry"], timeout=60).returncode == 1 and (d.parent / "other" / "mine.txt").exists(), "it would overwrite a stranger's folder"
assert subprocess.run([str(d / "Uninstall.exe"), "/quiet", "/noshortcuts", "/noregistry"], timeout=60).returncode == 0
for _ in range(60):
    if not d.exists(): break
    time.sleep(.25)
assert not d.exists(), "the uninstaller left files"; shutil.rmtree(work, ignore_errors=True)
for p in (setup, port): print(f"{p.name}: {p.stat().st_size / 2**20:.0f} MB, sha256 {hashlib.sha256(p.read_bytes()).hexdigest()}")
