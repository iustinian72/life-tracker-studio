#!/bin/bash
# On GNOME with Wayland, the way Ubuntu starts: the window, the icon by the clock, the small windows, hours without program names.  dbus-run-session bash gnome.sh <app> <folder for results>
set -u; app=$1; out=$2; mkdir -p "$out"; bad=0; export LT_HOME=/tmp/lt; rm -rf $LT_HOME
say() { echo "$1  $2"; [ "$1" = ok ] || bad=1; }
export XDG_RUNTIME_DIR=/tmp/rt XDG_SESSION_TYPE=wayland XDG_CURRENT_DESKTOP=ubuntu:GNOME LIBGL_ALWAYS_SOFTWARE=1; mkdir -p -m 700 $XDG_RUNTIME_DIR
[ "${TRAY:-yes}" = yes ] && gsettings set org.gnome.shell enabled-extensions "['ubuntu-appindicators@ubuntu.com']" || gsettings set org.gnome.shell enabled-extensions "[]"; gsettings set org.gnome.shell welcome-dialog-last-shown-version '99'
gnome-shell --headless --wayland --unsafe-mode --virtual-monitor 1600x1000 > "$out/shell.txt" 2>&1 & sleep 12
export WAYLAND_DISPLAY=$(ls $XDG_RUNTIME_DIR | grep -E '^wayland-[0-9]+$' | head -1); a=$(ls -t $XDG_RUNTIME_DIR/.mutter-Xwaylandauth* | head -1); export XAUTHORITY=$a DISPLAY=$(ls /tmp/.X11-unix | sort | tail -1 | tr X :); echo "$WAYLAND_DISPLAY $DISPLAY"
bus="gdbus call --session"; shot() { $bus --dest org.gnome.Shell --object-path /org/gnome/Shell/Screenshot --method org.gnome.Shell.Screenshot.Screenshot false false "$out/$1.png" >/dev/null; }
js() { $bus --dest org.gnome.Shell --object-path /org/gnome/Shell --method org.gnome.Shell.Eval "$1"; }; js 'Main.overview.hide()'
$bus --dest org.gnome.Mutter.IdleMonitor --object-path /org/gnome/Mutter/IdleMonitor/Core --method org.gnome.Mutter.IdleMonitor.GetIdletime
"$app" > "$out/run.txt" 2>&1 & p=$!; sleep 16; shot 1-first; kill -0 $p && say ok "runs" || say FAIL "runs"
if [ "${TRAY:-yes}" = no ]; then # plain GNOME shows no icons: a closed window has to come back when the app is started again
  kill $p; sleep 2; python3 - <<'P'
import sqlite3, glob
c = sqlite3.connect(next(f for f in glob.glob("/tmp/lt/*") if open(f, "rb").read(15) == b"SQLite format 3")); c.execute("INSERT OR REPLACE INTO flags(k, v) VALUES('tray', '1')"); c.commit()
P
  "$app" >> "$out/run.txt" 2>&1 & p=$!; sleep 12; seen() { js 'global.get_window_actors().filter(a => a.meta_window.get_title() == "Life Tracker Studio").length'; }
  seen; js 'global.get_window_actors().filter(a => a.meta_window.get_title() == "Life Tracker Studio").map(a => a.meta_window.delete(global.get_current_time()))'; sleep 3; seen | grep -q "'0'" && kill -0 $p && say ok "closed, and still running" || say FAIL "closing"
  "$app" >> "$out/run.txt" 2>&1; sleep 4; shot 2-again; seen | grep -q "'1'" && say ok "comes back when started again" || say FAIL "coming back"; kill $p; [ -s $LT_HOME/problems.txt ] && { cat $LT_HOME/problems.txt; bad=1; }; exit $bad
fi
$bus --dest org.kde.StatusNotifierWatcher --object-path /StatusNotifierWatcher --method org.freedesktop.DBus.Properties.Get org.kde.StatusNotifierWatcher RegisteredStatusNotifierItems | tee "$out/items.txt"; grep -q "StatusNotifierItem" "$out/items.txt" && say ok "icon by the clock" || say FAIL "icon by the clock"
js 'global.get_window_actors().map(a => a.meta_window.get_wm_class() + " | " + a.meta_window.get_title())'
n=$($bus --dest org.freedesktop.DBus --object-path / --method org.freedesktop.DBus.ListNames | grep -o 'org.kde.StatusNotifierItem-[0-9]*-1' | head -1)
$bus --dest "$n" --object-path /MenuBar --method com.canonical.dbusmenu.Event 3 clicked '<0>' 0; sleep 3; shot 2-panel
$bus --dest "$n" --object-path /MenuBar --method com.canonical.dbusmenu.GetLayout 0 -- -1 '[]' | tee "$out/menu.txt" | cut -c1-200; grep -q "Quick panel" "$out/menu.txt" && say ok "menu" || say FAIL "menu"
js 'Object.keys(Main.panel.statusArea).filter(k => /appindicator/i.test(k)).map(k => { const x = Main.panel.statusArea[k]; x.menu.open(); return x.menu.numMenuItems })' | tee "$out/shown.txt"; sleep 2; shot 3-menu; grep -qE '\[[5-9]\]' "$out/shown.txt" && say ok "GNOME shows the menu" || say FAIL "GNOME shows the menu"
$bus --dest "$n" --object-path /MenuBar --method com.canonical.dbusmenu.Event 6 clicked '<0>' 0; for i in $(seq 20); do kill -0 $p 2>/dev/null || break; sleep .5; done; kill -0 $p 2>/dev/null && say FAIL "quit" || say ok "quit from the menu"
python3 - <<'P'
import sqlite3, glob
c = sqlite3.connect(next(f for f in glob.glob("/tmp/lt/*") if open(f, "rb").read(15) == b"SQLite format 3")); c.execute("INSERT OR REPLACE INTO flags(k, v) VALUES('pctime', '1')"); c.commit()
P
"$app" >> "$out/run.txt" 2>&1 & p=$!; sleep 22; n=$($bus --dest org.freedesktop.DBus --object-path / --method org.freedesktop.DBus.ListNames | grep -o 'org.kde.StatusNotifierItem-[0-9]*-1' | head -1); $bus --dest "$n" --object-path /MenuBar --method com.canonical.dbusmenu.Event 6 clicked '<0>' 0; for i in $(seq 20); do kill -0 $p 2>/dev/null || break; sleep .5; done
cat $LT_HOME/pc-time.json; echo; grep -q "All programs" $LT_HOME/pc-time.json && say ok "hours without program names" || say FAIL "hours"
[ -s $LT_HOME/problems.txt ] && { cat $LT_HOME/problems.txt; say FAIL "problems.txt"; }; cat "$out/run.txt"; tail -5 "$out/shell.txt"; exit $bad
