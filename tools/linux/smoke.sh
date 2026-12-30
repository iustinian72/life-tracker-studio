#!/bin/bash
# On a clean copy of a distribution: installs the package, lets the app test itself, starts it, takes a picture, removes it.  smoke.sh <folder with packages> <folder for results>
set -eu; in=$1; out=$2; mkdir -p "$out"; . /etc/os-release; echo "== $PRETTY_NAME"
if command -v apt-get >/dev/null; then export DEBIAN_FRONTEND=noninteractive; apt-get update -qq; apt-get install -y -qq --no-install-recommends "$in"/*.deb >/dev/null; apt-get install -y -qq --no-install-recommends xvfb xauth imagemagick >/dev/null; gone="apt-get remove -y -qq life-tracker-studio"
elif command -v dnf >/dev/null; then dnf install -y -q "$in"/*.rpm; dnf install -y -q xorg-x11-server-Xvfb xorg-x11-xauth ImageMagick procps-ng; gone="dnf remove -y -q life-tracker-studio"
else zypper -q --no-gpg-checks install -y --allow-unsigned-rpm "$in"/*.rpm; zypper -q install -y xorg-x11-server-Xvfb xauth ImageMagick procps; gone="zypper -q remove -y life-tracker-studio"; fi
Xvfb :7 -screen 0 1500x950x24 >/dev/null 2>&1 & sleep 2; export DISPLAY=:7 HOME=/tmp/person; mkdir -p $HOME; export XDG_DATA_HOME=$HOME/.local/share XDG_CONFIG_HOME=$HOME/.config
mkdir -p "$out/self"; life-tracker-studio --selftest "$out/self" || { cat "$out/self/selftest.txt"; exit 1; }; cat "$out/self/selftest.txt"; rm -rf "$out"/self/home*
life-tracker-studio > "$out/run.txt" 2>&1 & p=$!; sleep 18; kill -0 $p; import -window root "$out/window.png" || true; ls -ld $HOME/.local/share/life-tracker-studio; cat $HOME/.local/share/life-tracker-studio/problems.txt 2>/dev/null && exit 1
echo "colours in the picture: $(identify -format %k "$out/window.png")"; [ "$(identify -format %k "$out/window.png")" -gt 200 ]
kill $p; wait $p 2>/dev/null || true; cat "$out/run.txt"; $gone >/dev/null; [ ! -e /opt/life-tracker-studio ] && [ ! -e /usr/bin/life-tracker-studio ] && [ -d $HOME/.local/share/life-tracker-studio ]; echo "== fine on $PRETTY_NAME"
