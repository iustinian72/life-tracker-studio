#!/bin/bash
# Chooses and saves a file the way a person does.  dbus-run-session bash dialog.sh <app folder> <folder for results>
set -u; app=$1; out=$2; mkdir -p "$out" /tmp/pick; echo '{}' > /tmp/pick/mine.json; echo x > /tmp/pick/other.txt; bad=0; xfwm4 >/dev/null 2>&1 & sleep 2
pick() { java -cp "$app/lib/app/*" "$(dirname "$0")/Dialog.java" "$1" "$2" > "$out/$3.txt" 2>&1 & p=$!; sleep 9; import -window root "$out/$3.png"; xdotool key ctrl+a; xdotool type "${4:0:1}"; sleep 1.5; xdotool type --delay 60 "${4:1}"; # the first sign opens the field
   sleep 1; import -window root "$out/$3-typed.png"; xdotool key Return; for i in $(seq 20); do kill -0 $p 2>/dev/null || break; sleep .5; done; cat "$out/$3.txt"; grep -q "chosen: $4" "$out/$3.txt" && echo "ok  $3" || { echo "FAIL  $3"; bad=1; }; }
pick 0 "*.json" open /tmp/pick/mine.json; pick 1 "days.csv" save /tmp/pick/days.csv
mkdir -p /tmp/fake; printf '#!/bin/sh\necho "$1 $LD_LIBRARY_PATH" > /tmp/fake/asked\n' > /tmp/fake/xdg-open; chmod +x /tmp/fake/xdg-open; PATH=/tmp/fake:$PATH java -cp "$app/lib/app/*" "$(dirname "$0")/Probe.java" web "https://example.org/a?b=c&d"; [ "$(cat /tmp/fake/asked)" = "https://example.org/a?b=c&d " ] && echo "ok  opens the browser" || { echo "FAIL  opens the browser"; bad=1; }
exit $bad
