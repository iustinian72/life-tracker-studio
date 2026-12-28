# Life Tracker Studio 1.2.0

28 December 2026. Built from the code of **Android 1.14.1**. 188 tests pass. The phone app's folder was only read.

## What you have
- `release/Life-Tracker-Studio-Setup-1.2.0.exe`: the installer. For your user only, no administrator needed. It updates older versions.
- `release/Life-Tracker-Studio-1.2.0-portable.zip`: the same without installing.

## Which phone app it works with
**Android 1.14 or newer.** With 1.13 both sides ask for an update instead of syncing.

## New in 1.2.0
All on the Money page: a monthly plan, budgets that carry over, the next five weeks of your balance, "Can I afford it?", bills and regular income that log themselves, spare change, a wish list, loans, a monthly check-in, and CSV statements from your bank. The full list is in the app under What's new.

- With a phone connected, only the phone writes down payments that log themselves. Without one, the PC does it.
- Noticing purchases from notifications stays on the phone. What you accept there arrives here.

## How it was checked
- The real 1.14.1 app in an Android emulator: paired, then synced a plan, a rent, a salary, a wish, a loan and a pot from the PC. The phone wrote the due payments and sent them back, each once. A check-in on the phone arrived here.
- 167 numbers were worked out again by a separate script (`tools/recount.py`). None was different.
- 60 random histories of edits on both sides, with all the new kinds of entries, end the same on both.
- Every money page was looked at in a normal and in a small window.

## Not tested
- A real phone on real Wi-Fi, and the phone finding the PC by itself.
- A statement from a real bank. The reader is the phone's own; only made-up files were used.
- Another PC, Windows 10, several screens, and the installer's own window.

## Before publishing
- The installer isn't signed, so Windows will warn about an unknown publisher. A certificate has to be bought in your name.
- English only.
