"""Makes the package for the Microsoft Store from the app that tools/release.py built, and tries it out: release/Life-Tracker-Studio-<version>.msix.  python tools/store.py [--keep]
The Store signs it, so it is not signed here. The names in tools/store/identity.json have to come from Partner Center before it can be sent in."""
import json, os, re, shutil, subprocess, sys, tempfile, zipfile
from pathlib import Path
from PIL import Image
R = Path(__file__).resolve().parent.parent; T = R / "tools/store"; NAME = "Life Tracker Studio"; BOX = R / ".overnight/store"; OUT = R / "release"
CSC = r"C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe"; V = re.search(r'packageVersion = "([\d.]+)"', (R / "build.gradle.kts").read_text("utf8"))[1]
app = R / "build/compose/binaries/main/app" / NAME; assert (app / f"{NAME}.exe").exists(), "run tools/release.py first"
who = json.loads((T / "identity.json").read_text("utf8")); ready = "00000" not in who["name"] + who["publisher"]
shutil.rmtree(BOX, ignore_errors=True); shutil.copytree(app, BOX, ignore=shutil.ignore_patterns("Uninstall.exe")); (BOX / "Assets").mkdir()
icon = Image.open(R / "src/main/resources/icon.png").convert("RGBA")
for n, w, h, k in (("StoreLogo", 50, 50, 1), ("Square44", 44, 44, 1), ("Square71", 71, 71, .7), ("Square150", 150, 150, .6), ("Wide310", 310, 150, .7), ("Square310", 310, 310, .55)):
    s = round(min(w, h) * k); im = Image.new("RGBA", (w, h)); im.alpha_composite(icon.resize((s, s), Image.LANCZOS), ((w - s) // 2, (h - s) // 2)); im.save(BOX / f"Assets/{n}.png")
m = (T / "AppxManifest.xml").read_text("utf8")
for k, v in {**who, "version": V}.items(): m = m.replace("{" + k + "}", v.replace("&", "&amp;"))
assert "{" not in m; (BOX / "AppxManifest.xml").write_text(m, "utf8")
exe = Path(tempfile.mkdtemp()) / "pack.exe"; subprocess.run([CSC, "/nologo", f"/out:{exe}", str(T / "Pack.cs")], check=True)
out = OUT / f"Life-Tracker-Studio-{V}.msix"; out.unlink(missing_ok=True); subprocess.run([str(exe), str(BOX), str(out)], check=True, timeout=300)
z = zipfile.ZipFile(out); assert z.testzip() is None and {"AppxManifest.xml", "AppxBlockMap.xml", "[Content_Types].xml"} <= set(z.namelist()); print(f"{out.name}: {out.stat().st_size / 2**20:.0f} MB")
# registered for a moment from the folder, which developer mode allows, started as Windows would start it, and removed again
def ps(c, t=180): return subprocess.run(["powershell.exe", "-NoProfile", "-Command", c], capture_output=True, text=True, timeout=t, encoding="utf8", errors="replace")
r = ps(f"Add-AppxPackage -Register '{BOX / 'AppxManifest.xml'}' -ErrorAction Stop; (Get-AppxPackage -Name '{who['name']}').PackageFamilyName")
if r.returncode or "_" not in r.stdout: sys.exit("Windows would not take it: " + r.stderr[-900:])
fam = r.stdout.strip().splitlines()[-1]
try:
    x = Path(tempfile.mkdtemp(prefix="lts-store-")); ps(f"Invoke-CommandInDesktopPackage -PackageFamilyName '{fam}' -AppId Studio -Command '{BOX / (NAME + '.exe')}' -Args '--selftest \"{x}\"'")
    import time
    for _ in range(120):
        if (x / "selftest.txt").exists(): break
        time.sleep(1)
    t = (x / "selftest.txt").read_text("utf8") if (x / "selftest.txt").exists() else "no answer"; print("as a Store app:\n" + t); assert "ok" in t and "FAIL" not in t.upper() and "from the Store: true" in t, "the self-test failed"
finally: ps(f"Get-AppxPackage -Name '{who['name']}' | Remove-AppxPackage")
print("ready to send in" if ready else "works, but the names in tools/store/identity.json are still placeholders")
