"""Gets the two fonts that travel only with the Linux version into .linux/fonts, with their licences, and checks the two of the look, which every version has in src/main/resources/fonts (made by tools/fonts.py). All are free under the SIL Open Font License.  python3 tools/linux/fonts.py"""
import hashlib, io, pathlib, urllib.request, zipfile
R = pathlib.Path(__file__).resolve().parent.parent.parent; OUT = R / ".linux/fonts"; OUT.mkdir(parents=True, exist_ok=True)
SEL = "https://github.com/microsoft/Selawik/releases/download/1.01/Selawik_Release.zip"; BAR = "https://raw.githubusercontent.com/google/fonts/main/ofl/barlowsemicondensed/"
SUMS = {
    "Selawik-Regular.ttf": "e9d98518d8ac2817782a9a382430463a2e0793ea68350b695bb727d9a830ee1c",
    "Selawik-SemiBold.ttf": "0a9e9d0549a10f24bef9b3a29e06fe6e0b5c21e7a784c503b048a307841a7783",
    "Selawik-Bold.ttf": "f0db5e174a90e0956ad7d2844bdca1d5e6da92ec65b2c04e57ba9b180668c904",
    "BarlowSemiCondensed-Regular.ttf": "e8c7242f612b13d026e18a94b63b0fd079e91a3faf009d1b6981dbb5f16d1153",
    "BarlowSemiCondensed-SemiBold.ttf": "bd299f4bc5b44d30be8d42e9bad3a5df7d66af1cd55d0ed72a8b8916360a1424",
    "BarlowSemiCondensed-Bold.ttf": "5bd6757e459a110da81b44532f0f43058e2dab2401688abca84f2fdbde193cbb",
    "Barlow-OFL.txt": "186d750eb496a4c17a76385f82be6aea2ac1cf2de074a811d63786cf374ea73f",
    "Selawik-OFL.txt": "77b7c2506d4efb22e09c8ccf10159f4956eab3ef7c007fef95de136bcf45300c",
}
LOOK = {
    "BricolageGrotesque-Bold.ttf": "7df41e960515651e4bef62367b004122acf311a11fe8cdbe5fb30e6fa75ead78",
    "BricolageGrotesque-OFL.txt": "4b5a7d8f37f5602621c8a8d7358a6a2e71317e6c231c661e15aef0275d3e07ba",
    "BricolageGrotesque-Regular.ttf": "93da2abefadcd0db103da0e9f806aa9247525507c5a36e6b231b992002597c67",
    "BricolageGrotesque-SemiBold.ttf": "212ad1ceeb85175bbf11589f9acb1a4bd9b0b7fac6561e599cb5951770b3f0f5",
    "DMSans-Bold.ttf": "9019e05a73b749d59bca4a102da6237a656852d775ce7ca03f3522676073818b",
    "DMSans-OFL.txt": "2af94f4fb533be8fa23282eb33e08ca311ddf47c2f32777e2040b282deeec65c",
    "DMSans-Regular.ttf": "911e15231c842e9e9b780a306af3f093d0df95552d44c1ad7a566733495d674d",
    "DMSans-SemiBold.ttf": "5fe0008a3b9e111182c6e91b492a96bb76d56f95d19c0e2264b3898fb4308e5f",
}
for n, h in LOOK.items():
    b = (R / "src/main/resources/fonts" / n).read_bytes(); b = b if n.endswith(".ttf") else b.replace(b"\r\n", b"\n")
    if hashlib.sha256(b).hexdigest() != h: raise SystemExit(f"{n} is not the file it was")
def get(u): return urllib.request.urlopen(u, timeout=60).read()
def keep(n, b):
    h = hashlib.sha256(b).hexdigest(); print(h, n)
    if n in SUMS and SUMS[n] != h: raise SystemExit(f"{n} is not the file it was")
    (OUT / n).write_bytes(b)
z = zipfile.ZipFile(io.BytesIO(get(SEL))); names = {pathlib.PurePosixPath(x).name.lower(): x for x in z.namelist()}; print(sorted(names))
for a, b in (("selawk.ttf", "Regular"), ("selawksb.ttf", "SemiBold"), ("selawkb.ttf", "Bold")): keep(f"Selawik-{b}.ttf", z.read(names[a]))
for w in ("Regular", "SemiBold", "Bold"): keep(f"BarlowSemiCondensed-{w}.ttf", get(BAR + f"BarlowSemiCondensed-{w}.ttf"))
keep("Barlow-OFL.txt", get(BAR + "OFL.txt")); keep("Selawik-OFL.txt", get("https://raw.githubusercontent.com/microsoft/Selawik/master/LICENSE.txt"))
