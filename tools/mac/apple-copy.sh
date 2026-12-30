#!/bin/bash
# Turns the app built on an Intel Mac into one for Apple chips: Java, the starter and the graphics library. $ARM is a Java for Apple chips.
set -euo pipefail
cd "$(dirname "$0")/../.."; mkdir -p out dmg work
app="build/compose/binaries/main/app/Life Tracker Studio.app"; exe="$app/Contents/MacOS/Life Tracker Studio"; run="$app/Contents/runtime/Contents"
file "$ARM/bin/java" | grep -q arm64
echo "java x64: $("$JAVA_HOME/bin/java" -version 2>&1 | sed -n 2p)"; grep -E 'JAVA_RUNTIME_VERSION|OS_ARCH' "$ARM/release" "$JAVA_HOME/release"
(cd "$app" && find . -type f | grep -v '/legal/' | sort) > out/files-before.txt
cp "$run/Home/release" out/release-before.txt

# Java, with the same modules
mods=$(sed -n 's/^MODULES="\(.*\)"/\1/p' "$run/Home/release" | tr ' ' ','); echo "modules: $mods"
"$JAVA_HOME/bin/jlink" --module-path "$ARM/jmods" --add-modules "$mods" --strip-debug --no-header-files --no-man-pages --strip-native-commands --output work/home
rm -rf "$run/Home"; cp -R work/home "$run/Home"
cp -f "$run/Home/lib/libjli.dylib" "$run/MacOS/libjli.dylib"
grep -E 'OS_ARCH|MODULES' "$run/Home/release"

# the starter
mkdir -p work/jp; (cd work/jp && "$JAVA_HOME/bin/jmod" extract "$ARM/jmods/jdk.jpackage.jmod"); find work/jp -name '*applauncher*'
cp -f work/jp/classes/jdk/jpackage/internal/resources/jpackageapplauncher "$exe"; chmod 755 "$exe"

# the graphics library, beside the app where it is looked for
jar=$(ls "$app"/Contents/app/skiko-awt-runtime-macos-arm64-*.jar); echo "$jar"
rm -f "$app"/Contents/app/libskiko-macos-*; unzip -o -q "$jar" 'libskiko*' -d "$app/Contents/app"; ls -l "$app/Contents/app" | grep -i skiko
cat "$app/Contents/app/Life Tracker Studio.cfg"

codesign --force --deep --sign - "$app"; codesign --verify --deep --strict --verbose=2 "$app"; codesign -dv "$app" 2>&1 | grep -E 'Identifier|Signature|Format'
(cd "$app" && find . -type f | grep -v '/legal/' | sort) > out/files-after.txt; echo "== files that differ"; diff out/files-before.txt out/files-after.txt || true

echo "== every program and library in the app"
find "$app" -type f -print0 | xargs -0 file | grep 'Mach-O' | sed "s|$app/||" | tee out/parts.txt | grep -v 'arm64' && { echo "AN INTEL PART IS LEFT"; exit 1; } || true
echo "$(wc -l < out/parts.txt) parts, all for Apple chips"; test "$(wc -l < out/parts.txt)" -gt 20
echo "== libraries inside the jars"
for j in "$app"/Contents/app/*.jar; do unzip -l "$j" | grep -iE '(aarch64|arm64).*\.(dylib|jnilib)|(darwin|mac).*\.(dylib|jnilib)' | awk -v j="$(basename "$j")" '{print j": "$NF}' || true; done

cp -R "$app" dmg/; ln -s /Applications dmg/Applications
hdiutil create -volname "Life Tracker Studio" -srcfolder dmg -ov -format UDZO "out/Life-Tracker-Studio-Mac-Apple-TEST.dmg"; ls -l out
