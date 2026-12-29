#!/bin/bash
# Turns the app's picture into the kind of icon a Mac wants: build/icon.icns
set -e
cd "$(dirname "$0")/../.."; mkdir -p build/icon.iconset
for s in 16 32 128 256; do
  sips -z $s $s src/main/resources/icon.png --out "build/icon.iconset/icon_${s}x${s}.png" >/dev/null
  sips -z $((s*2)) $((s*2)) src/main/resources/icon.png --out "build/icon.iconset/icon_${s}x${s}@2x.png" >/dev/null
done
iconutil -c icns build/icon.iconset -o build/icon.icns; ls -l build/icon.icns
