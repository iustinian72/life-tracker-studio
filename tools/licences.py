"""Puts the licences of everything the app is made with into src/main/resources/LICENSES.txt. Run after changing a library: gradle createDistributable, then this."""
import glob, os, pathlib, re, zipfile
R = pathlib.Path(__file__).resolve().parent.parent; APP = R / "build/compose/binaries/main/app/Life Tracker Studio"; jars = {re.sub(r"-[0-9a-f]{20,}\.jar$", "", os.path.basename(p)): p for p in glob.glob(str(APP / "app/*.jar"))}
def inside(start, name): p = next(p for n, p in sorted(jars.items()) if n.startswith(start)); return zipfile.ZipFile(p).read(name).decode("utf8", "replace").strip()
KNOWN = {"Apache License 2.0": ["animation", "annotation", "annotations", "atomicfu", "collection", "core-common", "desktop", "foundation", "jbr-api", "jna", "jspecify", "kotlin", "lifecycle", "material", "runtime", "savedstate", "skiko", "sqlite-jdbc", "ui"], "Public domain": ["json-2"], "own": ["LifeTrackerStudio", "engine"]}
by = {}
for n in sorted(jars):
    k = next((k for k, l in KNOWN.items() for x in l if n.startswith(x)), None)
    if k is None: raise SystemExit(f"No licence known for {n}. Look it up and add it to tools/licences.py.")
    if k != "own": by.setdefault(k, []).append(n)
SKIA = """Copyright (c) 2011 Google Inc. All rights reserved.

Redistribution and use in source and binary forms, with or without modification, are permitted provided that the following conditions are met:

  * Redistributions of source code must retain the above copyright notice, this list of conditions and the following disclaimer.
  * Redistributions in binary form must reproduce the above copyright notice, this list of conditions and the following disclaimer in the documentation and/or other materials provided with the distribution.
  * Neither the name of the copyright holder nor the names of its contributors may be used to endorse or promote products derived from this software without specific prior written permission.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE."""
line = "\n\n" + "-" * 72 + "\n\n"
out = "Life Tracker Studio is made with these libraries. Thank you to everyone who wrote them.\n\n"
for k, l in by.items(): out += f"{k}:\n" + "\n".join("  " + x for x in l) + "\n\n"
out += "Skia, inside Skiko: BSD 3-Clause.\nThe fonts Bricolage Grotesque and DM Sans: SIL Open Font License 1.1.\nParts of sqlite-jdbc by David Crawshaw: BSD. SQLite itself is in the public domain.\nJNA can be used under the Apache License 2.0 or the LGPL 2.1; this app uses it under the Apache License.\nThe Java runtime: GPL 2 with the Classpath Exception. Its licences are in the folder runtime\\legal of the app, its source code at https://github.com/microsoft/openjdk-jdk21u."
out += line + inside("annotation-jvm", "META-INF/androidx/annotation/annotation/LICENSE.txt") + line + "Skia\n\n" + SKIA + line + "sqlite-jdbc, parts by David Crawshaw\n\n" + inside("sqlite-jdbc", "META-INF/maven/org.xerial/sqlite-jdbc/LICENSE.zentus") + line + "Text data of Unicode, inside Skiko and Java\n\n" + (APP / "runtime/legal/java.base/icu.md").read_text("utf8", "replace").strip()
FONTS = R / "src/main/resources/fonts"; out += line + "The fonts\n\n" + (FONTS / "DMSans-OFL.txt").read_text("utf8").split("\n", 1)[0] + "\n" + (FONTS / "BricolageGrotesque-OFL.txt").read_text("utf8").strip()
(R / "src/main/resources/LICENSES.txt").write_text(out + "\n", "utf8"); print(sum(map(len, by.values())), "libraries,", len(out) // 1024, "KB")
