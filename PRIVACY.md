# Privacy policy of Life Tracker Studio

Last changed: 31 December 2026, for version 6.0.0 on Windows and Linux.

Life Tracker Studio is a free personal project by Iustinian Stefanescu, reachable at hello@lifetracker.dev. It has no account, no ads, no analytics and no server. Whatever you log stays on your PC.

## What the app keeps, and where

Everything is in one folder of your Windows account, `%APPDATA%\Life Tracker Studio`. The version from the Microsoft Store uses `Life Tracker Studio` in your user folder instead, because Windows would delete the other place together with the app. Settings, This app, has a button that opens it.

On a Mac the folder is `~/Library/Application Support/Life Tracker Studio`. If you connect Google Drive there, the key for it is locked with one kept in the Mac's Keychain. PC time asks the Mac for the name of the program in front and for the seconds since you last touched it, never for titles or keys.

On Linux the folder is `~/.local/share/life-tracker-studio`, and only your user can open it. If you connect Google Drive there, the key for it is encrypted with one in `~/.config/life-tracker-studio`, which only your user can read. PC time asks X11 for the name of the program in front and for the seconds since you last touched the computer. On Wayland with GNOME it only asks for the seconds.

- **Your data** is in `studio.db`. It is not encrypted, so anyone who can use your Windows account can read it.
- **Backups** are in `backups`: one a day, and one before every import, reset and first sync. The newest 20 of each kind are kept. If you choose a second folder, a copy goes there too.
- **PC time** is off until you switch it on. It then looks every five seconds at the name of the program in front and at how long nobody touched mouse or keyboard. It never looks at window titles, websites, files or keys. The list is in `pc-time.json`, is never synced, and can be deleted on the PC time page. Only the minutes of the day become part of your data.
- **Errors** are written to `problems.txt`, and entries that could not be read to `damaged-entries.json`. Nothing sends them anywhere.

## What leaves the PC

Nothing, unless you do it yourself:

- **A phone you connect.** The app and Life Tracker for Android keep the same data over your home network, encrypted. You compare six digits on both screens first.
- **Google Drive, if you connect it.** You sign in with Google in your own browser. The app may then only see the one backup file it makes there (Google calls this permission `drive.file`), and sends a fresh copy when you open and close it. The key to that file is kept encrypted for your Windows account and is deleted when you disconnect. Without a password on the copy, Google could read it. Using the folder of *Google Drive for desktop* instead only saves a file on your PC.
- **Your friend card, if you copy it.** A text with your name, level, streaks and medals and, if you choose so, averages of the last 30 days. Whoever has the text can read it.
- **Files you save**: backups, tables, pictures and themes. A backup with a password is encrypted (AES-256-GCM, key from PBKDF2). All others can be read by anyone who has the file. A forgotten password can't be recovered.

The app makes no other connection. *Look for a new version* and *Report a problem* open a GitHub page in your browser; the report is shown to you first and only goes there if you paste it.

## Deleting your data

Settings, Reset clears your data, or everything at once, and keeps one backup. Uninstalling leaves your data where it is; delete the folder above to remove everything.

## Not medical or financial advice

The app describes your own numbers. It doesn't diagnose anything and doesn't replace a professional.

## Questions

Write to hello@lifetracker.dev or [open an issue](https://github.com/iustinian72/life-tracker-studio/issues). Issues are public, so please don't post personal data there.
