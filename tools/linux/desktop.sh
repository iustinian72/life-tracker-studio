#!/bin/bash
# On a real desktop with a panel (XFCE, KDE with DESK=kde, Cinnamon with DESK=cinnamon): the icon by the clock, its menu, the small windows, the pet, PC time, start with the computer.  dbus-run-session bash desktop.sh <app> <folder for results>
set -u; app=$1; out=$2; mkdir -p "$out"; bad=0; export LT_HOME=/tmp/lt; rm -rf $LT_HOME
say() { echo "$1  $2"; [ "$1" = ok ] || bad=1; }; shot() { import -window root "$out/$1.png"; }
if [ "${DESK:-}" = kde ]; then export XDG_CURRENT_DESKTOP=KDE KDE_FULL_SESSION=true KDE_SESSION_VERSION=5 QT_QUICK_BACKEND=software; kwin_x11 >/dev/null 2>&1 & sleep 2; kded5 >/dev/null 2>&1 & sleep 1; plasmashell >/dev/null 2>&1 & sleep 14
elif [ "${DESK:-}" = cinnamon ]; then export XDG_SESSION_TYPE=x11 XDG_CURRENT_DESKTOP=X-Cinnamon DESKTOP_SESSION=cinnamon LIBGL_ALWAYS_SOFTWARE=1; $(ls /usr/libexec/xapps/xapp-sn-watcher /usr/lib/*/xapps/xapp-sn-watcher /usr/lib/xapps/xapp-sn-watcher 2>/dev/null | head -1) >/dev/null 2>&1 & sleep 1; cinnamon > "$out/cinnamon.txt" 2>&1 & sleep 16
else export XFCE_PANEL_MIGRATE_DEFAULT=1 XDG_CURRENT_DESKTOP=XFCE; xfsettingsd & sleep 1; xfwm4 --compositor=on >/dev/null 2>&1 & sleep 1; xfdesktop >/dev/null 2>&1 & xfce4-panel >/dev/null 2>&1 & sleep 5; fi
start() { "$app" "$@" >> "$out/run.txt" 2>&1 & p=$!; }
flag() { python3 - "$@" <<'P'
import sqlite3, sys, glob
c = sqlite3.connect(next(f for f in glob.glob("/tmp/lt/*") if open(f, "rb").read(15) == b"SQLite format 3"))
for a in sys.argv[1:]: k, v = a.split("=", 1); c.execute("INSERT OR REPLACE INTO flags(k, v) VALUES(?, ?)", (k, v))
c.commit(); print(dict(c.execute("SELECT k, v FROM flags")))
P
}
start; sleep 14; shot 1-first; xprop -root _NET_ACTIVE_WINDOW; id=$(xdotool search --name "^Life Tracker Studio$" | head -1); xprop -id "$id" WM_CLASS | tee "$out/class.txt"; grep -q '"life-tracker-studio"' "$out/class.txt" && say ok "window has its own name" || say FAIL "window name"
bus="gdbus call --session"; items=$($bus --dest org.kde.StatusNotifierWatcher --object-path /StatusNotifierWatcher --method org.freedesktop.DBus.Properties.Get org.kde.StatusNotifierWatcher RegisteredStatusNotifierItems); echo "$items"; echo "$items" | grep -qi "StatusNotifierItem" && say ok "icon by the clock" || say FAIL "icon by the clock"
n=org.kde.StatusNotifierItem-$(pgrep -f 'life-tracker-studio' | while read x; do gdbus call --session --dest org.freedesktop.DBus --object-path / --method org.freedesktop.DBus.NameHasOwner org.kde.StatusNotifierItem-$x-1 | grep -q true && echo $x; done | head -1)-1; echo "$n"
$bus --dest $n --object-path /StatusNotifierItem --method org.freedesktop.DBus.Properties.GetAll org.kde.StatusNotifierItem | cut -c1-300
$bus --dest $n --object-path /MenuBar --method com.canonical.dbusmenu.GetLayout 0 -- -1 '[]' | tee "$out/menu.txt"; grep -q "Quick panel" "$out/menu.txt" && say ok "menu" || say FAIL "menu"
click() { $bus --dest $n --object-path /MenuBar --method com.canonical.dbusmenu.Event "$1" clicked '<0>' 0; }
$bus --dest $n --object-path /StatusNotifierItem --method org.kde.StatusNotifierItem.Activate 1300 5; sleep 3; shot 2-panel; [ "$(xdotool search --onlyvisible --name '^Life Tracker$' | wc -l)" -gt 0 ] && say ok "a click opens the panel" || say FAIL "panel"
click 4; sleep 3; shot 3-menu
click 6; for i in $(seq 20); do kill -0 $p 2>/dev/null || break; sleep .5; done; kill -0 $p 2>/dev/null && say FAIL "quit" || say ok "quit from the menu"
flag tray=1 petout=1 pctime=1 'bits={"SCORE":[60,120],"WATER":[60,360],"CLOCK":[60,560]}' > /dev/null; start --quiet; sleep 12; xterm -T "Somebody works" -geometry 80x20+700+300 & x=$!; sleep 3; xdotool mousemove 900 400 click 1 key a; shot 4-desktop
[ "$(xdotool search --onlyvisible --name '^Life Tracker Studio$' | wc -l)" = 0 ] && say ok "starts quietly" || say FAIL "quiet start"
[ "$(xdotool search --onlyvisible --name '^(Life Score|Water|Clock|The day|Day)$' | wc -l)" -gt 0 ] && say ok "small panels" || say FAIL "small panels"
sleep 12; "$app" >> "$out/run.txt" 2>&1; sleep 4; shot 5-again; [ "$(xdotool search --onlyvisible --name '^Life Tracker Studio$' | wc -l)" -gt 0 ] && say ok "a second start shows the window" || say FAIL "second start"
n=$(gdbus call --session --dest org.freedesktop.DBus --object-path / --method org.freedesktop.DBus.ListNames | grep -o 'org.kde.StatusNotifierItem-[0-9]*-1' | head -1); click 6; for i in $(seq 20); do kill -0 $p 2>/dev/null || break; sleep .5; done; kill $x
cat $LT_HOME/pc-time.json; echo; grep -qi "xterm" $LT_HOME/pc-time.json && say ok "PC time knows the program" || say FAIL "PC time"
[ -s $LT_HOME/problems.txt ] && { cat $LT_HOME/problems.txt; say FAIL "problems.txt"; }; cat "$out/run.txt"; exit $bad
