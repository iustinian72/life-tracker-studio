# Life Tracker Studio 1.1.0

28 December 2026. All ten review rounds are done. 165 tests pass. The phone folder was not touched in the second run.

## What you have
- `release/Life-Tracker-Studio-Setup-1.1.0.exe`: the installer. For your user only, no administrator needed. It updates 1.0.0.
- `release/Life-Tracker-Studio-1.1.0-portable.zip`: the same without installing.

## Which phone app it works with
**Android 1.13.** Android 1.14, finished today in another session, uses a newer way of syncing (version 2). Studio 1.1.0 and Android 1.14 refuse to sync and ask for an update, on purpose, so no new money data gets lost. Studio was built from a frozen copy of the 1.13 code in `.phone`. To match 1.14: delete `.phone`, teach the money pages the new kinds of entries, raise the version, rebuild.

## What the second run changed
- Every page works in a 900 by 600 window with letters at 160 percent. Before, half the top bar was missing there.
- All 48 themes were looked at. The dark phone themes are brighter.
- Four robot users clicked, dragged and typed about 750 times across all pages without a crash. Undo leads all the way back.
- 110 numbers from the pages were worked out again by a separate script (`tools/recount.py`). None was different. Life and category scores were not part of that; they are covered by the phone app's own tests.
- New: press R for a review of your week or month.
- At rest the app uses about 0 percent of the processor and 200 MB of memory, down from 600 to 700. The welcome page takes about 660 MB while it is open.

## Not tested
- A real phone on real Wi-Fi, and the phone finding the PC by itself.
- Another PC, Windows 10, several screens.
- The installer's own window and its shortcuts. Only the silent way was run, so nothing was installed on your PC.

## Before publishing
- The installer isn't signed, so Windows will warn about an unknown publisher. A certificate has to be bought in your name.
- English only.
