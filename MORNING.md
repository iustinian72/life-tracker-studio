# Life Tracker Studio 2.2.0

28 December 2026. Built from the code of **Android 1.15**. 212 tests pass. The phone app's folder was only read.

## What you have
- `release/Life-Tracker-Studio-Setup-2.2.0.exe`: the installer. For your user only, no administrator needed. It updates older versions.
- `release/Life-Tracker-Studio-2.2.0-portable.zip`: the same without installing.

It syncs with **Android 1.14 or newer**.

## New since 1.2.0
- **Today**, a new first page: your year as a wheel of 365 rays, story cards about you, habits to tick, tomorrow's forecast, every category against last week, streaks, money and achievements.
- **A lively look**: rounded cards and buttons, soft lights, glow, smooth curves, small celebrations. Four new themes (Afterglow, Lagoon, Ember, Sorbet), and the 40 phone themes got the same shapes. Eight calm, flat themes stay.
- **Big pictures**: the month as a skyline on Money, a year of moods in the Journal, and a showcase for your achievements.
- **Android 1.15**: links between stats pass the same luck filter as on the phone. New: what your score's ups and downs come from, and habits that go together.
- **Fixed**: pasting while another program held the clipboard could close the window. Notes with "the" in them were filed under Clothes.

## From your notes, in 2.2.0
- Bigger text everywhere, clearer card titles.
- Top bar with today's mood, water, habits, money and streak. Water and mood can be logged right there.
- Larger Today page with the last seven days and what is still to go. The stories turn by themselves.
- Achievements open their details, on every page where you see one, and stand in ten groups.
- New Alerts page: a chart, a piece of advice and a button for every alert.
- New Journal, a steady ring for Patterns, sideways scrolling on the timeline and in the sheet.

## How it was checked
- Sync with the real 1.15 app in an Android emulator, both ways.
- 185 numbers worked out again by a separate script, none different.
- All 52 themes looked at on Today or the timeline, and every page in a small window with large letters.
- The packaged app on Today: 21 percent of one processor core while things move, about 1 percent at rest, 330 to 380 MB of memory. The flat themes use less.

## Not tested
- A real phone on real Wi-Fi, and the phone finding the PC by itself.
- A statement from a real bank.
- Another PC, Windows 10 (the new themes use a font from Windows 11; Windows 10 falls back to another), and several screens.

- The installer's window was clicked through once in a temporary folder, without shortcuts. The shortcuts themselves were not tried.

## Before publishing
- The installer isn't signed, so Windows will warn about an unknown publisher. A certificate has to be bought in your name.
- English only.
