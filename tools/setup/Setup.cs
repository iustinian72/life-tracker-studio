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
    /// Asks the running app to save and close, as its own Quit does. Versions before 3.4 don't listen.
    static void Ask(string d) { try { string home = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), Name); if (!Directory.Exists(home)) return; string f = Path.Combine(home, "quit"); File.WriteAllText(f, ""); for (int i = 0; i < 60 && Running(d); i++) Thread.Sleep(200); if (File.Exists(f)) File.Delete(f); } catch { } }
    static void Drop(string d) { for (int i = 0; Directory.Exists(d); i++) try { Directory.Delete(d, true); } catch { if (i > 20) throw; Thread.Sleep(150); } }

    public static void Install(Action<int> step) {
        if (Running(dir)) Ask(dir);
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

    static GraphicsPath Round(RectangleF r, float q) { GraphicsPath p = new GraphicsPath(); q = Math.Min(q, Math.Min(r.Width, r.Height) / 2); if (q < 1) { p.AddRectangle(r); return p; } p.AddArc(r.X, r.Y, 2 * q, 2 * q, 180, 90); p.AddArc(r.Right - 2 * q, r.Y, 2 * q, 2 * q, 270, 90); p.AddArc(r.Right - 2 * q, r.Bottom - 2 * q, 2 * q, 2 * q, 0, 90); p.AddArc(r.X, r.Bottom - 2 * q, 2 * q, 2 * q, 90, 90); p.CloseFigure(); return p; }
    static readonly Color Coral = Color.FromArgb(0xFF, 0x6B, 0x7A), Amber = Color.FromArgb(0xFF, 0xA9, 0x4D), Night = Color.FromArgb(0x0E, 0x0B, 0x1F), Violet = Color.FromArgb(0x24, 0x18, 0x4A);
    /// The app's round button. Works with the keyboard like any other.
    class Pill : Button { bool hot;
        public Pill() { SetStyle(ControlStyles.UserPaint | ControlStyles.AllPaintingInWmPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.SupportsTransparentBackColor, true); BackColor = Color.Transparent; FlatStyle = FlatStyle.Flat; FlatAppearance.BorderSize = 0; Cursor = Cursors.Hand; }
        protected override void OnMouseEnter(EventArgs e) { hot = true; Invalidate(); base.OnMouseEnter(e); }
        protected override void OnMouseLeave(EventArgs e) { hot = false; Invalidate(); base.OnMouseLeave(e); }
        protected override void OnPaint(PaintEventArgs e) { base.OnPaintBackground(e); Graphics g = e.Graphics; g.SmoothingMode = SmoothingMode.AntiAlias; RectangleF r = new RectangleF(2, 2, Width - 4, Height - 4); int a = Enabled ? 255 : 90;
            using (GraphicsPath p = Round(r, r.Height / 2)) { using (LinearGradientBrush b = new LinearGradientBrush(new RectangleF(0, 0, Width, Height), Color.FromArgb(a, hot ? ControlPaint.Light(Coral, .3f) : Coral), Color.FromArgb(a, Amber), 0f)) g.FillPath(b, p); if (Focused && ShowFocusCues) using (Pen q = new Pen(Color.White, 2)) g.DrawPath(q, p); }
            TextRenderer.DrawText(g, Text, Font, new Rectangle(0, 0, Width, Height), Night, TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter); } }

    class Page : Form {
        readonly Color ink = Color.FromArgb(0xF6, 0xF3, 0xFF), dim = Color.FromArgb(0xB3, 0xAB, 0xD6); readonly float k; readonly Label text; readonly Pill go; readonly CheckBox desk; int part = -1; bool ready;
        int S(float v) { return (int)(v * k); }
        static Font F(float s, bool bold) { Font f = new Font(bold ? "Segoe UI Variable Display" : "Segoe UI Variable Text", s, bold ? FontStyle.Bold : FontStyle.Regular); return f.Name.StartsWith("Segoe UI") ? f : new Font("Segoe UI", s, bold ? FontStyle.Bold : FontStyle.Regular); }
        // the class has its own Name, so the app's is always written Setup.Name here
        public Page() { using (Graphics g = CreateGraphics()) k = g.DpiX / 96f; Text = Setup.Name + " Setup"; AutoScaleMode = AutoScaleMode.None; ClientSize = new Size(S(640), S(360)); FormBorderStyle = FormBorderStyle.FixedSingle; MaximizeBox = false; StartPosition = FormStartPosition.CenterScreen; BackColor = Night; ForeColor = ink; DoubleBuffered = true; try { Icon = Icon.ExtractAssociatedIcon(Assembly.GetExecutingAssembly().Location); } catch { }
            Controls.Add(new Label { Text = Setup.Name, Font = F(23, true), AutoSize = true, Location = new Point(S(30), S(62)), BackColor = Color.Transparent });
            text = new Label { Text = "Version " + Version + ". For you only, no administrator needed. Takes about 200 MB.", Font = F(10, false), ForeColor = dim, Location = new Point(S(33), S(116)), Size = new Size(S(310), S(66)), BackColor = Color.Transparent }; Controls.Add(text);
            desk = new CheckBox { Text = "Put a shortcut on the desktop", Checked = true, Font = F(10, false), AutoSize = true, Location = new Point(S(35), S(206)), BackColor = Color.Transparent }; Controls.Add(desk);
            go = new Pill { Text = "Install", Font = F(11.5f, true), Size = new Size(S(150), S(48)), Location = new Point(S(31), S(262)) }; go.Click += delegate { Click2(); }; Controls.Add(go); AcceptButton = go; }
        void Click2() { if (ready) { Open(); Close(); return; } go.Enabled = false; desk.Visible = false; Desk = desk.Checked; text.Text = "Installing\u2026"; part = 0; Thread t = new Thread(delegate() { string bad = null; try { Install(delegate(int p) { if (p != part) { part = p; BeginInvoke((Action)Invalidate); } }); } catch (Exception x) { bad = x.Message; } BeginInvoke((Action)delegate { go.Enabled = true; part = -1; Invalidate(); if (bad == null) { ready = true; text.Text = "Done. You'll find it in the Start menu."; go.Text = "Open"; } else { text.Text = bad; go.Text = "Try again"; desk.Visible = true; } }); }); t.IsBackground = true; t.Start(); }
        /// The year wheel, as in the app. While installing, the rays light up one after another.
        protected override void OnPaint(PaintEventArgs e) { base.OnPaint(e); Graphics g = e.Graphics; g.SmoothingMode = SmoothingMode.AntiAlias; using (LinearGradientBrush b = new LinearGradientBrush(ClientRectangle, Night, Violet, 35f)) g.FillRectangle(b, ClientRectangle);
            PointF c = new PointF(S(500), S(180)); float r0 = S(74), big = S(150); using (GraphicsPath p = new GraphicsPath()) { p.AddEllipse(c.X - big * 1.25f, c.Y - big * 1.25f, big * 2.5f, big * 2.5f); using (PathGradientBrush b = new PathGradientBrush(p) { CenterColor = Color.FromArgb(120, 0x94, 0x79, 0xD1), SurroundColors = new[] { Color.FromArgb(0, 0x94, 0x79, 0xD1) } }) g.FillPath(b, p); }
            Color[] l = { Color.FromArgb(0xF2, 0xB9, 0x0C), Color.FromArgb(0x8C, 0xCB, 0x3F), Color.FromArgb(0x2F, 0xA8, 0x4F), Color.FromArgb(0x2F, 0x7D, 0xEB) }; Random q = new Random(7); int n = 180;
            for (int i = 0; i < n; i++) { double a = i * 2 * Math.PI / n, v = .45 + .3 * Math.Sin(i * .09) + .25 * q.NextDouble(); bool on = part < 0 || i * 100 / n <= part; float sx = (float)Math.Sin(a), sy = -(float)Math.Cos(a), r1 = r0 + (big - r0) * (float)Math.Min(1, v); using (Pen z = new Pen(on ? l[(int)Math.Min(3, v * 4)] : Color.FromArgb(60, dim), 1.9f * k) { StartCap = LineCap.Round, EndCap = LineCap.Round }) g.DrawLine(z, c.X + sx * r0, c.Y + sy * r0, c.X + sx * r1, c.Y + sy * r1); }
            Color[] cats = { Color.FromArgb(0x94, 0x79, 0xD1), Color.FromArgb(0x0C, 0xAD, 0x6A), Color.FromArgb(0x60, 0x92, 0xD3), Color.FromArgb(0xFE, 0x55, 0x89), Color.FromArgb(0xB7, 0x70, 0x04), Color.FromArgb(0xF5, 0x48, 0xA2), Color.FromArgb(0x02, 0x98, 0xAF) }; float r2 = S(60); for (int i = 0; i < 7; i++) using (Pen z = new Pen(cats[i], 7 * k) { StartCap = LineCap.Round, EndCap = LineCap.Round }) g.DrawArc(z, c.X - r2, c.Y - r2, 2 * r2, 2 * r2, -90 + i * 360f / 7 + 6, 360f / 7 - 12);
            if (part >= 0 || ready) { string s = ready ? "\u2713" : part + "%"; using (Font f = F(20, true)) TextRenderer.DrawText(g, s, f, new Rectangle((int)(c.X - r2), (int)(c.Y - r2), (int)(2 * r2), (int)(2 * r2)), ink, TextFormatFlags.HorizontalCenter | TextFormatFlags.VerticalCenter); } }
    }
}
