"""Puts the registration with Google into finished Linux packages, on the computer that has it. GitHub builds them with an empty place of the same size.
python tools/linux/key.py <folder with packages> <google.json> <folder for the results>"""
import gzip, hashlib, io, json, lzma, pathlib, struct, sys, tarfile
IN, KEY, OUT = map(pathlib.Path, sys.argv[1:4]); OUT.mkdir(parents=True, exist_ok=True); NAME = b"google.json"; ROOM = 400
d = json.loads(KEY.read_text("utf8")); new = json.dumps({"client": d["client"], "secret": d["secret"]}).encode().ljust(ROOM); assert len(new) == ROOM and d["client"]; empty = b"{}".ljust(ROOM)
def swap(b, at): assert b[at:at + ROOM] == empty, "the empty place isn't where it should be"; return b[:at] + new + b[at + ROOM:]
def tar(b):
    m = [x for x in tarfile.open(fileobj=io.BytesIO(b)) if x.name.endswith("/lib/app/google.json")]; assert len(m) == 1 and m[0].size == ROOM; return swap(b, m[0].offset_data)
def deb(b):
    assert b[:8] == b"!<arch>\n"; o = b"!<arch>\n"; i = 8
    while i < len(b):
        h = b[i:i + 60]; n = int(h[48:58]); x = b[i + 60:i + 60 + n]; i += 60 + n + n % 2
        if h[:16].strip() in (b"data.tar.xz", b"data.tar.xz/"): x = lzma.compress(tar(lzma.decompress(x)), check=lzma.CHECK_CRC64, preset=6)
        o += h[:48] + str(len(x)).encode().ljust(10) + h[58:] + x + (b"\n" if len(x) % 2 else b"")
    return o
class Head:
    """One of the two tables of a .rpm. Values are only ever replaced by others of the same length."""
    def __init__(s, b, at):
        assert b[at:at + 4] == b"\x8e\xad\xe8\x01"; n, size = struct.unpack(">II", b[at + 8:at + 16]); s.at = at; s.end = at + 16 + 16 * n + size; s.b = bytearray(b[at:s.end]); s.base = 16 + 16 * n
        s.tags = {t: (k, s.base + o, c) for t, k, o, c in struct.iter_unpack(">IIII", bytes(s.b[16:s.base]))}
    def texts(s, t): _, o, c = s.tags[t]; r = []; [(r.append((o, bytes(s.b[o:s.b.index(0, o)]))), o := s.b.index(0, o) + 1) for _ in range(c)]; return r
    def put(s, o, x): s.b[o:o + len(x)] = x
    def text(s, t, x, i=0): o, old = s.texts(t)[i]; assert len(old) == len(x); s.put(o, x)
def rpm(b):
    sig = Head(b, 96); head = Head(b, (sig.end + 7) // 8 * 8); pay = lzma.decompress(b[head.end:]); i = 0; hit = None
    while hit is None:
        assert pay[i:i + 6] in (b"070701", b"07070X"); f = [int(pay[i + 6 + 8 * k:i + 14 + 8 * k], 16) for k in range(13)]; n = f[11]; name = pay[i + 110:i + 110 + n - 1]; at = (i + 110 + n + 3) // 4 * 4; assert name != b"TRAILER!!!"
        if name.endswith(b"/lib/app/google.json"): assert f[6] == ROOM; hit = at
        i = (at + f[6] + 3) // 4 * 4
    pay = swap(pay, hit); z = lzma.compress(pay, check=lzma.CHECK_CRC32, preset=6); sha = lambda x: hashlib.sha256(x).hexdigest().encode()
    k = [x for _, x in head.texts(1117)].index(NAME); assert sum(x == NAME for _, x in head.texts(1117)) == 1; head.text(1035, sha(new), k); head.text(5092, sha(z))
    if 5097 in head.tags: head.text(5097, sha(pay))
    h = bytes(head.b); known = {62, 257, 267, 268, 269, 270, 273, 1000, 1002, 1004, 1005, 1007, 1008}; assert not set(sig.tags) - known, sorted(set(sig.tags) - known)
    if 269 in sig.tags: sig.text(269, hashlib.sha1(h).hexdigest().encode())
    if 273 in sig.tags: sig.text(273, sha(h))
    if 1004 in sig.tags: sig.put(sig.tags[1004][1], hashlib.md5(h + z).digest())
    if 1000 in sig.tags: sig.put(sig.tags[1000][1], struct.pack(">I", len(h) + len(z)))
    if 270 in sig.tags: sig.put(sig.tags[270][1], struct.pack(">Q", len(h) + len(z)))
    s = bytes(sig.b); return b[:96] + s + b"\0" * (-(96 + len(s)) % 8) + h + z
for p in sorted(IN.iterdir()):
    b = p.read_bytes(); x = deb(b) if p.suffix == ".deb" else rpm(b) if p.suffix == ".rpm" else gzip.compress(tar(gzip.decompress(b)), 9, mtime=0); (OUT / p.name).write_bytes(x); print(f"{p.name}: {len(x) / 2**20:.0f} MB, sha256 {hashlib.sha256(x).hexdigest()}")
