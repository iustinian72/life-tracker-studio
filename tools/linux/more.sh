#!/bin/bash
# What a small test screen doesn't show by itself: large screens, two screens, sound, starting with the computer.  more.sh <app folder> <folder for results>
set -u; app=$1; out=$2; mkdir -p "$out"; here=$(cd "$(dirname "$0")" && pwd); bad=0; bin=$app/bin/life-tracker-studio; say() { echo "$1  $2"; [ "$1" = ok ] || bad=1; }
probe() { java -cp "$app/lib/app/*" "$here/Probe.java" "$@"; }
if [ "${3:-}" = large ]; then export LT_HOME=/tmp/large; rm -rf $LT_HOME; xfwm4 >/dev/null 2>&1 & sleep 2; echo "Xft.dpi: 192" | xrdb -merge; xrdb -query; "$bin" > "$out/large.txt" 2>&1 & p=$!; sleep 15; import -window root -resize 50% "$out/large.png"
  id=$(xdotool search --onlyvisible --name "^Life Tracker Studio$" | head -1); w=$(xdotool getwindowgeometry --shell "$id" | sed -n 's/WIDTH=//p'); echo "window $w wide"; [ "$w" -gt 2400 ] && say ok "twice as large on a large screen" || say FAIL "large screen"; kill $p; sleep 2; rm -rf $LT_HOME
  echo "Xft.dpi: 144" | xrdb -merge; "$bin" >> "$out/large.txt" 2>&1 & p=$!; sleep 13; import -window root -resize 50% "$out/middle.png"; w=$(xdotool getwindowgeometry --shell "$(xdotool search --onlyvisible --name "^Life Tracker Studio$" | head -1)" | sed -n "s/WIDTH=//p"); echo "window $w wide"; [ "$w" -gt 2000 ] && say ok "150 percent" || say FAIL "150 percent"; kill $p; exit $bad; fi
if [ "${3:-}" = two ]; then export LT_HOME=/tmp/two; rm -rf $LT_HOME; xfwm4 --compositor=on >/dev/null 2>&1 & sleep 2; xrandr --setmonitor left 1280/340x800/210+0+0 screen; xrandr --setmonitor right 1280/340x800/210+1280+0 none; xdpyinfo -ext XINERAMA | grep head; "$bin" > "$out/two.txt" 2>&1 & p=$!; sleep 12; kill $p; sleep 2
  python3 - <<'P'
import sqlite3, glob
c = sqlite3.connect(next(f for f in glob.glob("/tmp/two/*") if open(f, "rb").read(15) == b"SQLite format 3"))
for k, v in (("tray", "1"), ("petout", "1"), ("bits", '{"SCORE":[1500,200],"CLOCK":[60,300],"WATER":[9000,200]}')): c.execute("INSERT OR REPLACE INTO flags(k, v) VALUES(?, ?)", (k, v))
c.commit()
P
  "$bin" --quiet >> "$out/two.txt" 2>&1 & p=$!; sleep 14; import -window root "$out/two.png"
  xdotool search --onlyvisible --name "." getwindowname %@ 2>/dev/null | sort | uniq -c; at() { xdotool getwindowgeometry --shell "$(xdotool search --onlyvisible --name "^$1$" | head -1)" | sed -n 's/^X=//p'; }; a=$(at "Life Score"); b=$(at "Water"); echo "score at $a, water at $b"; [ "$a" -gt 1280 ] && say ok "a panel stays on the second screen" || say FAIL "second screen"; [ "$b" -lt 2560 ] && say ok "a panel from a screen that is gone comes back" || say FAIL "lost panel"; kill $p; exit $bad; fi
# sound: what the app plays has to arrive
pulseaudio --start --exit-idle-time=-1; sleep 2; pactl load-module module-null-sink sink_name=ear >/dev/null; pactl set-default-sink ear; parec -d ear.monitor --format=s16le --rate=44100 --channels=1 > /tmp/heard.raw & r=$!; sleep 1; probe sound; sleep 1; kill $r
python3 -c "
import array; a = array.array('h', open('/tmp/heard.raw', 'rb').read()); m = max(map(abs, a), default=0); print('loudest', m); raise SystemExit(m < 300)" && say ok "sound" || say FAIL "sound"
# starting with the computer: the entry has to be right, and has to start the app without a window
export XDG_CONFIG_HOME=/tmp/conf LT_HOME=/tmp/auto; rm -rf /tmp/conf /tmp/auto; mkdir -p "/tmp/odd folder 100%"; ln -sfn "$app" "/tmp/odd folder 100%/app"; probe start "/tmp/odd folder 100%/app/bin/life-tracker-studio"; e=/tmp/conf/autostart/life-tracker-studio.desktop; cat $e; desktop-file-validate $e && say ok "entry is valid" || say FAIL "entry"
xfwm4 >/dev/null 2>&1 & sleep 1; gio launch $e; sleep 12; pgrep -f "life-tracker-studio --quiet" >/dev/null && say ok "starts from the entry" || say FAIL "starts from the entry"; pkill -f "life-tracker-studio --quiet"
[ -f /usr/share/applications/life-tracker-studio.desktop ] && { desktop-file-validate /usr/share/applications/life-tracker-studio.desktop && say ok "program entry is valid" || say FAIL "program entry"; appstreamcli validate --no-net /usr/share/metainfo/dev.lifetracker.studio.metainfo.xml && say ok "description is valid" || say FAIL "description"; }
exit $bad
