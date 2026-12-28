// The installer and, without a payload, the uninstaller. Built by tools/release.py with the C# compiler that comes with Windows.
// Setup.exe [/quiet] [/dir=<folder>] [/noshortcuts] [/noregistry]     Uninstall.exe [/quiet]
using System;
using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Reflection;
using System.Runtime.InteropServices;
using System.Threading;
using System.Windows.Forms;
using Microsoft.Win32;

[assembly: AssemblyTitle("Life Tracker Studio")]
[assembly: AssemblyProduct("Life Tracker Studio")]
[assembly: AssemblyCompany("Iustinian Stefanescu")]
[assembly: AssemblyCopyright("\u00a9 2026 Iustinian Stefanescu")]
[assembly: AssemblyVersion("VERSION.0")]
[assembly: AssemblyFileVersion("VERSION.0")]

static class Setup {
    const string Name = "Life Tracker Studio", Version = "VERSION", Exe = Name + ".exe";
    const string Key = @"Software\Microsoft\Windows\CurrentVersion\Uninstall\LifeTrackerStudio", Run = @"Software\Microsoft\Windows\CurrentVersion\Run";
    [DllImport("user32.dll")] static extern bool SetProcessDPIAware();
    static string dir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "Programs", Name);
    static bool quiet, links = true, registry = true, remove; static string from = "";

    [STAThread] static int Main(string[] args) {
        foreach (string a in args) { if (a == "/quiet") quiet = true; else if (a.StartsWith("/dir=")) dir = Path.GetFullPath(a.Substring(5)); else if (a == "/noshortcuts") links = false; else if (a == "/noregistry") registry = false; else if (a.StartsWith("/from=")) from = a.Substring(6); }
        remove = Payload() == null; SetProcessDPIAware(); Application.EnableVisualStyles();
        if (remove) return Leave();
        if (quiet) { try { Install(delegate { }); return 0; } catch (Exception x) { Console.Error.WriteLine(x.Message); return 1; } }
        Application.Run(new Page()); return 0;
    }
    static Stream Payload() { return Assembly.GetExecutingAssembly().GetManifestResourceStream("app.zip"); }
    /// Only this program from this folder, never something else with a similar name.
    static bool Running(string d) { return Process.GetProcessesByName(Name).Any(delegate(Process p) { try { return p.MainModule.FileName.StartsWith(d, StringComparison.OrdinalIgnoreCase); } catch { return false; } }); }
    static void Drop(string d) { for (int i = 0; Directory.Exists(d); i++) try { Directory.Delete(d, true); } catch { if (i > 20) throw; Thread.Sleep(150); } }

    public static void Install(Action<int> step) {
        if (Running(dir)) throw new Exception("Life Tracker Studio is open. Close it, also next to the clock, and try again.");
        // never empties a folder that is not ours
        if (Directory.Exists(dir) && Directory.EnumerateFileSystemEntries(dir).Any() && !File.Exists(Path.Combine(dir, Exe))) throw new Exception("That folder already has other files in it.");
        string fresh = dir + ".new", old = dir + ".old"; Drop(fresh); Drop(old); Directory.CreateDirectory(fresh); string root = Path.GetFullPath(fresh) + Path.DirectorySeparatorChar;
        using (ZipArchive z = new ZipArchive(Payload())) { int n = 0; foreach (ZipArchiveEntry e in z.Entries) { string to = Path.GetFullPath(Path.Combine(fresh, e.FullName)); if (!to.StartsWith(root)) throw new Exception("The installer is damaged."); if (e.FullName.EndsWith("/") || e.FullName.EndsWith("\\")) Directory.CreateDirectory(to); else { Directory.CreateDirectory(Path.GetDirectoryName(to)); e.ExtractToFile(to, true); } step(++n * 100 / z.Entries.Count); } }
        // the new version is complete before the old one goes, and the old one comes back if anything fails
        bool had = Directory.Exists(dir); if (had) Directory.Move(dir, old);
        try { Directory.Move(fresh, dir); } catch { if (had) Directory.Move(old, dir); throw; }
        try { Drop(old); } catch { }
        string exe = Path.Combine(dir, Exe);
        if (links) { Link(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.Programs), Name + ".lnk"), exe); if (Desk) Link(Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.DesktopDirectory), Name + ".lnk"), exe); }
        if (registry) using (RegistryKey k = Registry.CurrentUser.CreateSubKey(Key)) { k.SetValue("DisplayName", Name); k.SetValue("DisplayVersion", Version); k.SetValue("Publisher", "Iustinian Stefanescu"); k.SetValue("DisplayIcon", exe); k.SetValue("InstallLocation", dir); k.SetValue("UninstallString", "\"" + Path.Combine(dir, "Uninstall.exe") + "\""); k.SetValue("QuietUninstallString", "\"" + Path.Combine(dir, "Uninstall.exe") + "\" /quiet"); k.SetValue("NoModify", 1); k.SetValue("NoRepair", 1); k.SetValue("EstimatedSize", (int)(new DirectoryInfo(dir).EnumerateFiles("*", SearchOption.AllDirectories).Sum(delegate(FileInfo f) { return f.Length; }) / 1024)); }
    }
    public static bool Desk = true;
    static void Link(string at, string exe) { try { Type t = Type.GetTypeFromProgID("WScript.Shell"); dynamic s = Activator.CreateInstance(t); dynamic l = s.CreateShortcut(at); l.TargetPath = exe; l.WorkingDirectory = Path.GetDirectoryName(exe); l.IconLocation = exe; l.Description = Name; l.Save(); } catch { } }
    public static void Open() { Process.Start(new ProcessStartInfo(Path.Combine(dir, Exe)) { UseShellExecute = true }); }

    static int Leave() {
        string here = Path.GetDirectoryName(Assembly.GetExecutingAssembly().Location);
        if (from == "") { // a program can't delete its own folder, so a copy does it
            if (!File.Exists(Path.Combine(here, Exe))) { if (!quiet) MessageBox.Show("Life Tracker Studio is not in this folder.", Name); return 1; }
            if (Running(here)) { if (!quiet) MessageBox.Show("Life Tracker Studio is open. Close it, also next to the clock, and try again.", Name); return 2; }
            if (!quiet && MessageBox.Show("Remove Life Tracker Studio from this PC?\n\nYour data stays, so you can come back any time. It is in\n" + Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), Name), Name, MessageBoxButtons.YesNo) != DialogResult.Yes) return 3;
            string copy = Path.Combine(Path.GetTempPath(), "lts-uninstall-" + Guid.NewGuid().ToString("N") + ".exe"); File.Copy(Assembly.GetExecutingAssembly().Location, copy); Process.Start(new ProcessStartInfo(copy, "\"/from=" + here + "\"" + (quiet ? " /quiet" : "") + (registry ? "" : " /noregistry") + (links ? "" : " /noshortcuts")) { UseShellExecute = false }); return 0;
        }
        try { if (!File.Exists(Path.Combine(from, Exe))) return 1; Thread.Sleep(400); Drop(from);
            if (links) foreach (Environment.SpecialFolder f in new[] { Environment.SpecialFolder.Programs, Environment.SpecialFolder.DesktopDirectory }) { string l = Path.Combine(Environment.GetFolderPath(f), Name + ".lnk"); if (File.Exists(l)) File.Delete(l); }
            if (registry) { Registry.CurrentUser.DeleteSubKeyTree(Key, false); using (RegistryKey k = Registry.CurrentUser.OpenSubKey(Run, true)) if (k != null) k.DeleteValue(Name, false); }
            if (!quiet) MessageBox.Show("Life Tracker Studio was removed. Your data is still there.", Name); return 0;
        } catch (Exception x) { if (!quiet) MessageBox.Show("Not everything could be removed: " + x.Message, Name); return 1; }
    }

    class Page : Form {
        readonly Color bg = Color.FromArgb(0x15, 0x17, 0x1A), ink = Color.FromArgb(0xE9, 0xEB, 0xEE), dim = Color.FromArgb(0x9B, 0xA2, 0xAC), gold = Color.FromArgb(0xE8, 0xB0, 0x4A); readonly float k; readonly Label text; readonly Button go; readonly CheckBox desk; int part = -1; bool ready;
        int S(float v) { return (int)(v * k); }
        public Page() { using (Graphics g = CreateGraphics()) k = g.DpiX / 96f; Text = Name; AutoScaleMode = AutoScaleMode.None; ClientSize = new Size(S(560), S(330)); FormBorderStyle = FormBorderStyle.FixedSingle; MaximizeBox = false; StartPosition = FormStartPosition.CenterScreen; BackColor = bg; ForeColor = ink; DoubleBuffered = true; try { Icon = Icon.ExtractAssociatedIcon(Assembly.GetExecutingAssembly().Location); } catch { }
            Controls.Add(new Label { Text = Name, Font = new Font("Bahnschrift", 20, FontStyle.Bold), AutoSize = true, Location = new Point(S(32), S(140)), BackColor = Color.Transparent });
            text = new Label { Text = "Version " + Version + ". For you only, no administrator needed. Takes about 200 MB.", Font = new Font("Segoe UI", 9.5f), ForeColor = dim, Location = new Point(S(35), S(184)), Size = new Size(S(490), S(44)), BackColor = Color.Transparent }; Controls.Add(text);
            desk = new CheckBox { Text = "Put a shortcut on the desktop", Checked = true, Font = new Font("Segoe UI", 9.5f), AutoSize = true, Location = new Point(S(36), S(232)), BackColor = Color.Transparent }; Controls.Add(desk);
            go = new Button { Text = "Install", Font = new Font("Bahnschrift", 11, FontStyle.Bold), FlatStyle = FlatStyle.Flat, BackColor = gold, ForeColor = Color.Black, Size = new Size(S(130), S(40)), Location = new Point(S(396), S(268)) }; go.FlatAppearance.BorderSize = 0; go.Click += delegate { Click2(); }; Controls.Add(go); AcceptButton = go; }
        void Click2() { if (ready) { Open(); Close(); return; } go.Enabled = false; desk.Visible = false; Desk = desk.Checked; text.Text = "Installing\u2026"; part = 0; Thread t = new Thread(delegate() { string bad = null; try { Install(delegate(int p) { if (p != part) { part = p; BeginInvoke((Action)Invalidate); } }); } catch (Exception x) { bad = x.Message; } BeginInvoke((Action)delegate { go.Enabled = true; part = -1; Invalidate(); if (bad == null) { ready = true; text.Text = "Done. You'll find it in the Start menu."; go.Text = "Open"; } else { text.Text = bad; go.Text = "Try again"; desk.Visible = true; } }); }); t.IsBackground = true; t.Start(); }
        protected override void OnPaint(PaintEventArgs e) { base.OnPaint(e); Graphics g = e.Graphics; g.SmoothingMode = SmoothingMode.AntiAlias; Color[] c = { Color.FromArgb(0x94, 0x79, 0xD1), Color.FromArgb(0x0C, 0xAD, 0x6A), Color.FromArgb(0x60, 0x92, 0xD3), Color.FromArgb(0xFE, 0x55, 0x89) }; int now = S(370);
            for (int i = 0; i < 4; i++) { PointF[] p = new PointF[60]; for (int j = 0; j < 60; j++) { float x = now * j / 59f; p[j] = new PointF(x, S(26 + i * 26) + (float)(Math.Sin(x / k * .03 + i * 1.9) + .5 * Math.Sin(x / k * .08 + i * 4)) * S(7)); } using (Pen q = new Pen(c[i], 2 * k)) g.DrawLines(q, p); PointF z = p[59]; for (int f = 3; f > 0; f--) using (Brush b = new SolidBrush(Color.FromArgb(26, c[i]))) g.FillPolygon(b, new[] { z, new PointF(ClientSize.Width, z.Y - S(5 * f)), new PointF(ClientSize.Width, z.Y + S(5 * f)) }); }
            using (Pen q = new Pen(gold, 1.5f * k) { DashStyle = DashStyle.Dot }) g.DrawLine(q, now, 0, now, S(128)); if (part >= 0) { using (Brush b = new SolidBrush(Color.FromArgb(0x30, 0x35, 0x3C))) g.FillRectangle(b, S(36), S(284), S(330), S(6)); using (Brush b = new SolidBrush(gold)) g.FillRectangle(b, S(36), S(284), S(330) * part / 100, S(6)); } }
    }
}
