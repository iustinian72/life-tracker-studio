"""Turns the built app into what people download on Linux: a .deb, a .rpm and a .tar.gz, in release/.  python3 tools/linux/pack.py"""
import hashlib, pathlib, re, shutil, subprocess, tarfile, textwrap
R = pathlib.Path(__file__).resolve().parent.parent.parent; ID = "life-tracker-studio"; NAME = "Life Tracker Studio"; APP = R / "build/compose/binaries/main/app" / ID; OUT = R / "release"; BOX = R / "build/linux"
V = re.search(r'const val LINUX = "([\d.]+)"', (R / "src/main/kotlin/studio/Host.kt").read_text("utf8"))[1]; WHO = "Iustinian Stefanescu <hello@lifetracker.dev>"; SITE = "https://lifetracker.dev"
import platform
ARM = platform.machine() == "aarch64"; DEB, ARCH = ("arm64", "aarch64") if ARM else ("amd64", "x86_64")
SHORT = "Your days on a big screen: sleep, food, study, mood, habits and money"
LONG = "A private diary in numbers. Log a day in one sentence, see your life on one timeline, find out what goes together and test one change on yourself. Everything stays on your computer. It can sync with Life Tracker for Android over your own Wi-Fi."
DESKTOP = f"""[Desktop Entry]
Type=Application
Name={NAME}
Comment={SHORT}
Comment[ro]=Zilele tale pe un ecran mare: somn, mâncare, învățat, stare, obiceiuri și bani
Exec={ID}
Icon={ID}
Terminal=false
Categories=Utility;
Keywords=diary;habits;mood;sleep;budget;jurnal;obiceiuri;
StartupWMClass={ID}
"""
META = f"""<?xml version="1.0" encoding="UTF-8"?>
<component type="desktop-application">
  <id>dev.lifetracker.studio</id>
  <name>{NAME}</name>
  <summary>{SHORT}</summary>
  <metadata_license>CC0-1.0</metadata_license>
  <project_license>LicenseRef-proprietary=https://github.com/iustinian72/life-tracker-studio/blob/main/LICENSE</project_license>
  <developer id="dev.lifetracker"><name>Iustinian Stefanescu</name></developer>
  <description><p>{LONG}</p></description>
  <launchable type="desktop-id">{ID}.desktop</launchable>
  <url type="homepage">{SITE}</url>
  <url type="bugtracker">https://github.com/iustinian72/life-tracker-studio/issues</url>
  <content_rating type="oars-1.1"/>
</component>
"""
def run(*a, **k): subprocess.run([str(x) for x in a], check=True, **k)
assert (APP / "bin" / ID).exists(), f"build it first: gradle createDistributable ({APP})"
if BOX.exists(): shutil.rmtree(BOX)
OUT.mkdir(exist_ok=True); root = BOX / "root"; opt = root / "opt" / ID; shutil.copytree(APP, opt, symlinks=True)
(opt / "lib/app/google.json").write_bytes(b"{}".ljust(400))  # filled by tools/linux/key.py, never here
def put(p, text): f = root / p; f.parent.mkdir(parents=True, exist_ok=True); f.write_text(text, "utf8")
(root / "usr/bin").mkdir(parents=True); (root / "usr/bin" / ID).symlink_to(f"/opt/{ID}/bin/{ID}")
put(f"usr/share/applications/{ID}.desktop", DESKTOP); put("usr/share/metainfo/dev.lifetracker.studio.metainfo.xml", META); put(f"usr/share/doc/{ID}/copyright", (R / "LICENSE").read_text("utf8"))
for s in (48, 64, 128, 256): d = root / f"usr/share/icons/hicolor/{s}x{s}/apps"; d.mkdir(parents=True); run("convert", R / "src/main/resources/icon.png", "-resize", f"{s}x{s}", d / f"{ID}.png")
for p in root.rglob("*"):
    if not p.is_symlink(): p.chmod(0o755 if p.is_dir() or p.stat().st_mode & 0o111 else 0o644)
kb = sum(p.stat().st_size for p in root.rglob("*") if p.is_file() and not p.is_symlink()) // 1024
# Debian, Ubuntu, Mint
deb = BOX / "deb"; shutil.copytree(root, deb, symlinks=True); (deb / "DEBIAN").mkdir()
(deb / "DEBIAN/control").write_text(f"""Package: {ID}
Version: {V}
Section: utils
Priority: optional
Architecture: {DEB}
Maintainer: {WHO}
Installed-Size: {kb}
Homepage: {SITE}
Depends: libc6 (>= 2.31), libx11-6, libxext6, libxi6, libxrender1, libxtst6, libxss1, libfontconfig1, libgl1, libasound2t64 | libasound2, xdg-utils
Recommends: libgtk-3-0t64 | libgtk-3-0
Description: {SHORT}
""" + textwrap.fill(LONG, 76, initial_indent=" ", subsequent_indent=" ") + "\n", "utf8")
run("dpkg-deb", "--root-owner-group", "-Zxz", "--build", deb, OUT / f"{ID}_{V}_{DEB}.deb")
# Fedora, openSUSE
libs = ["libX11.so.6", "libXext.so.6", "libXi.so.6", "libXrender.so.1", "libXtst.so.6", "libXss.so.1", "libfontconfig.so.1", "libGL.so.1", "libasound.so.2"]
spec = BOX / "app.spec"; spec.write_text(f"""%global __os_install_post %{{nil}}
%global _build_id_links none
%global debug_package %{{nil}}
%define _binary_payload w6.xzdio
Name: {ID}
Version: {V}
Release: 1
Summary: {SHORT}
License: Proprietary
URL: {SITE}
Vendor: Iustinian Stefanescu
BuildArch: {ARCH}
AutoReqProv: no
""" + "".join(f"Requires: {l}()(64bit)\n" for l in libs) + f"""Requires: xdg-utils
Recommends: gtk3
%description
{textwrap.fill(LONG, 76)}
%install
mkdir -p %{{buildroot}}
cp -a "{root}/." %{{buildroot}}/
%files
/opt/{ID}
/usr/bin/{ID}
/usr/share/applications/{ID}.desktop
/usr/share/metainfo/dev.lifetracker.studio.metainfo.xml
/usr/share/doc/{ID}
/usr/share/icons/hicolor/*/apps/{ID}.png
""", "utf8")
run("rpmbuild", "-bb", "--quiet", "--define", f"_topdir {BOX / 'rpm'}", spec); made = next((BOX / "rpm/RPMS").rglob("*.rpm")); shutil.copy(made, OUT / f"{ID}-{V}.{ARCH}.rpm")
# everyone else: unpack and start
tar = OUT / f"{ID}-{V}-{ARCH}.tar.gz"
def owner(i): i.uid = i.gid = 0; i.uname = i.gname = "root"; return i
with tarfile.open(tar, "w:gz", compresslevel=9) as t: t.add(opt, ID, filter=owner)
for p in sorted(OUT.glob(f"{ID}*{V}*")): print(f"{p.name}: {p.stat().st_size / 2**20:.0f} MB, sha256 {hashlib.sha256(p.read_bytes()).hexdigest()}")
