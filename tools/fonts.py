"""Makes the two fonts of the look, for reading and for titles, out of the web fonts of the site: latin and latin-ext joined, one file for each weight, with the licences.
Needs fonttools and brotli.  python tools/fonts.py <folder with the woff2 files and licences>"""
import os, pathlib, sys
from fontTools.merge import Merger, Options
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
NEED = "ăâîșțĂÂÎȘȚ0123456789€$£–−·…"
src = pathlib.Path(sys.argv[1]); out = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/fonts"; out.mkdir(parents=True, exist_ok=True)
for short, name, file, licence in (("bricolage", "Bricolage Grotesque", "BricolageGrotesque", "bricolagegrotesque"), ("dm", "DM Sans", "DMSans", "dmsans")):
    (out / f"{file}-OFL.txt").write_text((src / f"{licence}-licence.txt").read_text("utf8"), "utf8", newline="\n")
    for style, weight in (("Regular", 400), ("SemiBold", 600), ("Bold", 700)):
        parts = []
        for sub in ("latin", "latin-ext"):
            f = TTFont(src / f"{short}-{sub}.woff2"); f.flavor = None; f = instancer.instantiateVariableFont(f, {"wght": weight})
            for t in ("STAT", "MVAR", "HVAR", "avar"):
                if t in f: del f[t]
            p = out / f"_{short}-{sub}-{style}.ttf"; f.save(p); parts.append(str(p))
        m = Merger(options=Options(drop_tables=["meta"])).merge(parts); n = m["name"]; plain = style != "SemiBold"
        for i, v in ((1, name if plain else f"{name} {style}"), (2, style if plain else "Regular"), (3, f"{name} {style}, for Life Tracker"), (4, f"{name} {style}"), (6, f"{file}-{style}"), (16, name), (17, style)): n.setName(v, i, 3, 1, 0x409)
        n.names = [x for x in n.names if x.platformID == 3 and x.nameID != 25]
        m["OS/2"].usWeightClass = weight; m["OS/2"].fsSelection = 0x20 if style == "Bold" else 0x40; m["head"].macStyle = int(style == "Bold"); q = out / f"{file}-{style}.ttf"; m.save(q); [os.remove(p) for p in parts]
        miss = [c for c in NEED if ord(c) not in TTFont(q).getBestCmap()]; print(q.name, q.stat().st_size, "missing:", miss)
        if miss: raise SystemExit("Letters are missing")
print("Put the new sums into tools/linux/fonts.py")
