# The night of 28 December 2026

29 tasks done, none given up. 153 tests pass on the desktop, 140 in the phone app. The time limit ended the night, 3 of 10 review rounds were done.

## What you have
- `release/Life-Tracker-Studio-Setup-1.0.0.exe`: the installer. For your user only, no administrator needed.
- `release/Life-Tracker-Studio-1.0.0-portable.zip`: the same without installing.
- `../Life Tracker App/LifeTracker-1.13.apk`: the phone app that can connect. Installs over 1.12.4.

Everything in it is listed in `CHANGELOG.md`.

## For you
1. **Connect your real phone.** Install the APK. On the PC: Settings, Phone, Connect a phone. On the phone: More, Settings, Connect a computer. Windows may ask once whether to let the app through the firewall.
2. **Before publishing:** the installer isn't signed, so Windows will warn people that the publisher is unknown. A signing certificate has to be bought in your name.
3. **The phone README on GitHub** said "no internet permission". 1.13 needs it, so I changed three lines. They are committed on this PC, not pushed.

## Tested
- Packaged app and installed copy: storage, encryption, network, drawing. Installing over itself, refusing a folder with other files, clean removal.
- The phone app on an Android 16 emulator: update from 1.12.4 with data kept, pairing, changes in both directions, a phone clock that is a week off.
- 60 random histories of edits on both sides, with lost connections, always ended the same on both.

## Not tested
- A real phone, real Wi-Fi, and the phone finding the PC by itself.
- Another PC, Windows 10, several screens.
- The installer's own window and its shortcuts. Only the silent way was run, so nothing was installed on your PC.

## Known
- The welcome page uses about two thirds of one processor core while it is open, because of its moving lines. The timeline uses next to nothing at rest.
- The app takes 600 to 700 MB of memory.
- English only. Romanian was planned and isn't done.
- With five years of data an edit takes about a quarter of a second to show in the scores.

## Bugs the tests found, now fixed
- The first edit after opening the app was never saved.
- Letters typed into a field could also trigger shortcuts.
- Resetting the phone app could have deleted everything on the PC at the next pairing.

## Review rounds not done
Small window and large text, every theme, mistakes and bad input, wording, five numbers per page by hand, overall looks, and the one feature still missing.
