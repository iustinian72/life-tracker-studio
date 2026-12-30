#!/bin/bash
# Turns the tested Intel app into one for Apple chips on Linux: Java, the starter and the graphics library, then signs it without an Apple account.
set -euo pipefail
cd "$(dirname "$0")/../.."; mkdir -p out work; get() { curl -fsSL --retry 3 -o "$1" "$2"; }

7z x -y -owork/x "$(find intel -name '*.dmg')" >/dev/null || true
app=$(find work/x -maxdepth 3 -name '*.app' | head -1); echo "$app"; mv "$app" work/; app="work/Life Tracker Studio.app"
find "$app" -name '*:*' -print -delete
exe="$app/Contents/MacOS/Life Tracker Studio"; run="$app/Contents/runtime/Contents"; lib="$app/Contents/app"
(cd "$app" && find . -type f | grep -v '/legal/' | sort) > out/files-before.txt; find "$app" -name _CodeSignature -prune -exec rm -rf {} +

# Java for Apple chips, the very version that runs here, checked against the maker's sum
v=$(sed -n 's/^JAVA_RUNTIME_VERSION="\(.*\)"/\1/p' "$JAVA_HOME/release" | sed 's/-LTS$//'); u=$(sed 's/+/%2B/' <<< "$v"); echo "java here $v, in the Intel app:"; grep JAVA_RUNTIME "$run/Home/release" || grep VERSION "$run/Home/release"
curl -fsSL "https://api.adoptium.net/v3/assets/release_name/eclipse/jdk-$u?architecture=aarch64&os=mac&image_type=jdk" > work/a.json
get work/jdk.tgz "$(jq -r '.binaries[0].package.link' work/a.json)"; echo "$(jq -r '.binaries[0].package.checksum' work/a.json)  work/jdk.tgz" | sha256sum -c
mkdir work/jdk && tar xf work/jdk.tgz -C work/jdk; arm=$(dirname "$(find work/jdk -name jmods -type d)"); file "$arm/bin/java"
mods=$(sed -n 's/^MODULES="\(.*\)"/\1/p' "$run/Home/release" | tr ' ' ','); echo "modules: $mods"
"$JAVA_HOME/bin/jlink" --module-path "$arm/jmods" --add-modules "$mods" --strip-java-debug-attributes --no-header-files --no-man-pages --strip-native-commands --output work/home
rm -rf "$run/Home"; cp -R work/home "$run/Home"; cp -f "$run/Home/lib/libjli.dylib" "$run/MacOS/libjli.dylib"; cat "$run/Home/release"

# the starter
mkdir work/jp; "$JAVA_HOME/bin/jmod" extract --dir work/jp "$arm/jmods/jdk.jpackage.jmod"; find work/jp -name '*applauncher*'
cp -f work/jp/classes/jdk/jpackage/internal/resources/jpackageapplauncher "$exe"

# the graphics library: the jar and the copy beside it that the app really loads
old=$(basename "$lib"/skiko-awt-runtime-macos-x64-*.jar); s=$(sed -E 's/.*x64-([0-9.]+)-.*/\1/' <<< "$old"); new="skiko-awt-runtime-macos-arm64-$s.jar"
get "$lib/$new" "https://repo1.maven.org/maven2/org/jetbrains/skiko/skiko-awt-runtime-macos-arm64/$s/$new"
echo "$(curl -fsSL "https://repo1.maven.org/maven2/org/jetbrains/skiko/skiko-awt-runtime-macos-arm64/$s/$new.sha1" | cut -c1-40)  $lib/$new" | sha1sum -c
grep -qF "$old" "$lib/Life Tracker Studio.cfg"; sed -i "s|$old|$new|" "$lib/Life Tracker Studio.cfg"; rm "$lib/$old" "$lib"/libskiko-macos-x64*
unzip -o -q "$lib/$new" 'libskiko-macos-arm64*' -d "$lib"; ls -l "$lib" | grep -i skiko; grep java-options "$lib/Life Tracker Studio.cfg"
chmod -R u+rwX,go+rX "$app"; chmod 755 "$exe" "$run/Home/lib/jspawnhelper"

# signed without an account: an Apple chip starts nothing unsigned
r=apple-codesign-0.29.0-x86_64-unknown-linux-musl.tar.gz; b=https://github.com/indygreg/apple-platform-rs/releases/download/apple-codesign/0.29.0
(cd work && get $r "$b/$r" && get $r.sha256 "$b/$r.sha256" && echo "$(cut -c1-64 $r.sha256)  $r" | sha256sum -c && tar xf $r); sign=$(find work -name rcodesign -type f)
find "$app" -type f -print0 | xargs -0 file | grep 'Mach-O' | sed 's/: *Mach-O.*//' | grep -vF "$exe" | while read -r f; do "$sign" sign "$f" >/dev/null 2>work/s.txt || { cat work/s.txt; exit 1; }; done
"$sign" sign "$app" 2>&1 | tail -4
echo "== signature"; "$sign" print-signature-info "$exe" | grep -E "flags:|identifier|slot:|runtime_version"; echo "== what it may do"; "$sign" extract entitlements "$exe" || "$sign" extract --help
echo "== its libraries and the Java inside"; for f in "$lib/libskiko-macos-arm64.dylib" "$run/Home/lib/server/libjvm.dylib" "$run/MacOS/libjli.dylib"; do "$sign" print-signature-info "$f" | grep -E "flags:|identifier"; done; find "$app" -path "*_CodeSignature*" -type f

echo "== every program and library"
find "$app" -type f -print0 | xargs -0 file | grep 'Mach-O' | sed "s|$app/||" > out/parts.txt; if grep -v arm64 out/parts.txt; then echo "AN INTEL PART IS LEFT"; exit 1; fi
echo "$(wc -l < out/parts.txt) parts, all for Apple chips"; test "$(wc -l < out/parts.txt)" -gt 20
echo "== every jar the app asks for is there"; grep -o 'APPDIR/[^ ]*\.jar' "$lib/Life Tracker Studio.cfg" | cut -c8- | while read -r j; do test -f "$lib/$j" || { echo "MISSING $j"; exit 1; }; done; echo yes
echo "== Apple-chip libraries in the jars"; for j in jna-5 sqlite skiko-awt-runtime; do unzip -l "$lib/$j"*.jar | grep -iE '(aarch64|arm64)' | grep -iE 'darwin|mac' ; done
(cd "$app" && find . -type f | grep -v '/legal/' | sort) > out/files-after.txt; echo "== files that differ from the Intel app"; diff out/files-before.txt out/files-after.txt || true
cat "$app/Contents/Info.plist"
(cd work && zip -q -r -y "../out/Life-Tracker-Studio-Mac-Apple-TEST.zip" "Life Tracker Studio.app"); ls -l out
