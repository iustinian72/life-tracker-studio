"""Lets the program start from folders with any letters in their name, like C:\\Users\\Ștefan.

Java turns the folder's name into Windows' old letter table (ANSI), which has no "ș" on most PCs, and then finds nothing.
A line in the program's manifest makes that table UTF-8 for this program only (Windows 10 1903 and newer).

python tools/letters.py <app folder>
"""
import ctypes, os, pathlib, stat, sys
from ctypes import wintypes as w
K = ctypes.WinDLL("kernel32", use_last_error=True)
K.LoadLibraryExW.restype = w.HMODULE; K.LoadLibraryExW.argtypes = [w.LPCWSTR, w.HANDLE, w.DWORD]
K.FindResourceExW.restype = w.HANDLE; K.FindResourceExW.argtypes = [w.HMODULE, ctypes.c_void_p, ctypes.c_void_p, w.WORD]
K.LoadResource.restype = w.HANDLE; K.LoadResource.argtypes = [w.HMODULE, w.HANDLE]; K.LockResource.restype = ctypes.c_void_p; K.LockResource.argtypes = [w.HANDLE]; K.SizeofResource.argtypes = [w.HMODULE, w.HANDLE]; K.FreeLibrary.argtypes = [w.HMODULE]
K.BeginUpdateResourceW.restype = w.HANDLE; K.BeginUpdateResourceW.argtypes = [w.LPCWSTR, w.BOOL]; K.UpdateResourceW.argtypes = [w.HANDLE, ctypes.c_void_p, ctypes.c_void_p, w.WORD, ctypes.c_void_p, w.DWORD]; K.EndUpdateResourceW.argtypes = [w.HANDLE, w.BOOL]
MANIFEST, LANG = 24, 1033
LINE = '<activeCodePage xmlns="http://schemas.microsoft.com/SMI/2019/WindowsSettings">UTF-8</activeCodePage>'
def check(x):
    if not x: raise ctypes.WinError(ctypes.get_last_error())
    return x
def read(exe):
    m = check(K.LoadLibraryExW(str(exe), None, 2))
    try:
        for lang in (LANG, 0):
            r = K.FindResourceExW(m, MANIFEST, 1, lang)
            if r: return ctypes.string_at(K.LockResource(K.LoadResource(m, r)), K.SizeofResource(m, r)).decode("utf-8-sig"), lang
        return None, LANG
    finally: K.FreeLibrary(m)
def fix(exe):
    s, lang = read(exe)
    if s and "activeCodePage" in s: return "already"
    if not s: s = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n<assembly xmlns="urn:schemas-microsoft-com:asm.v1" manifestVersion="1.0">\n</assembly>'
    block = f'<application xmlns="urn:schemas-microsoft-com:asm.v3"><windowsSettings>{LINE}</windowsSettings></application>'
    if "</windowsSettings>" in s: s = s.replace("</windowsSettings>", LINE + "</windowsSettings>", 1)
    else: i = s.rindex("</"); s = s[:i] + block + s[i:]
    os.chmod(exe, stat.S_IWRITE | stat.S_IREAD); b = s.encode("utf8"); h = check(K.BeginUpdateResourceW(str(exe), False)); check(K.UpdateResourceW(h, MANIFEST, 1, lang, b, len(b))); check(K.EndUpdateResourceW(h, False)); return "changed"
if __name__ == "__main__":
    d = pathlib.Path(sys.argv[1]); print("letters:", fix(d / "Life Tracker Studio.exe")); c = d / "app/Life Tracker Studio.cfg"; t = c.read_text("utf8")
    if "sun.jnu.encoding" not in t: os.chmod(c, stat.S_IWRITE | stat.S_IREAD); c.write_text(t.replace("[JavaOptions]\n", "[JavaOptions]\njava-options=-Dsun.jnu.encoding=UTF-8\n"), "utf8")
