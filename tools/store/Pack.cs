// Puts a folder with an AppxManifest.xml into one .msix, with the packaging service that is part of Windows. No SDK needed.
using System; using System.IO; using System.Runtime.InteropServices; using System.Runtime.InteropServices.ComTypes;
static class Pack {
    [ComImport, Guid("5842a140-ff9f-4166-8f5c-62f5b7b0c781")] class Factory { }
    [StructLayout(LayoutKind.Sequential)] struct Settings { [MarshalAs(UnmanagedType.Bool)] public bool zip32; [MarshalAs(UnmanagedType.IUnknown)] public object hash; }
    [ComImport, Guid("beb94909-e451-438b-b5a7-d79e767b75d8"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] interface IFactory { IWriter CreatePackageWriter(IStream o, [In] ref Settings s); }
    [ComImport, Guid("9099e33b-246f-41e4-881a-008eb613f858"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)] interface IWriter { void AddPayloadFile([MarshalAs(UnmanagedType.LPWStr)] string name, [MarshalAs(UnmanagedType.LPWStr)] string type, int level, IStream s); void Close(IStream manifest); }
    [DllImport("shlwapi", CharSet = CharSet.Unicode, PreserveSig = false)] static extern void SHCreateStreamOnFileEx(string f, uint mode, uint attr, [MarshalAs(UnmanagedType.Bool)] bool create, IStream t, out IStream s);
    [DllImport("urlmon", CharSet = CharSet.Unicode, PreserveSig = false)] static extern void CreateUri(string u, uint flags, IntPtr r, [MarshalAs(UnmanagedType.IUnknown)] out object uri);
    static IStream Open(string f, bool make) { IStream s; SHCreateStreamOnFileEx(f, make ? 0x1001u : 0x20u, 0x80, make, null, out s); return s; }
    static string Type(string f) { switch (Path.GetExtension(f).ToLowerInvariant()) { case ".png": return "image/png"; case ".xml": return "text/xml"; case ".exe": case ".dll": return "application/x-msdownload"; case ".txt": return "text/plain"; default: return "application/octet-stream"; } }
    static int Main(string[] a) { string d = Path.GetFullPath(a[0]).TrimEnd('\\'), o = Path.GetFullPath(a[1]); object h; CreateUri("http://www.w3.org/2001/04/xmlenc#sha256", 0, IntPtr.Zero, out h); var s = new Settings { zip32 = false, hash = h }; var w = ((IFactory)new Factory()).CreatePackageWriter(Open(o, true), ref s); int n = 0;
        foreach (var f in Directory.GetFiles(d, "*", SearchOption.AllDirectories)) { var r = f.Substring(d.Length + 1); if (r.Equals("AppxManifest.xml", StringComparison.OrdinalIgnoreCase)) continue; string e = Path.GetExtension(f).ToLowerInvariant(); var i = Open(f, false); w.AddPayloadFile(r, Type(f), e == ".png" || e == ".zip" ? 0 : 1, i); Marshal.ReleaseComObject(i); n++; }
        w.Close(Open(Path.Combine(d, "AppxManifest.xml"), false)); Marshal.ReleaseComObject(w); Console.WriteLine(n + " files"); return 0; } }
