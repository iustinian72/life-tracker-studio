# Life Tracker Desktop: build plan

Working name: **Life Tracker Studio**. The phone logs; the desktop investigates and plans. Both hold the same data and stay in step by themselves.

Sources: `../Life Tracker App` (phone app 1.12.4, Kotlin source), `Life Tracker document 7.docx`, `Life Tracker 7.xlsx`.

## 1. Decisions

| Topic | Choice | Why |
|---|---|---|
| Stack | Kotlin, Compose Desktop, charts drawn on the graphics card (Skia) | Same language as the phone app |
| Calculations | Compile the phone's `engine/` folder directly, never copy it | Same scores in both apps, nothing rewritten |
| Storage | SQLite with the phone's three tables (`days`, `tx`, `docs`) plus `stamps`, `branches`, `themes` | Same records on both sides |
| Phone link | Home Wi-Fi, direct from phone to PC, encrypted (section 4) | Chosen by the user. No account, no server. The phone app gains the internet permission, which Android asks for even on a home network |
| Achievements | All 524, from the engine, shared with the phone | Already in the shared code |
| Themes | The phone's palettes, new desktop ones and a full editor | Section 5 |
| Left out | Versus, confetti, home screen widgets, the four editions, recap stories | Phone things |

## 2. The studio timeline (main screen)

```
+----------------------------------------------------------------+
| Ctrl+K command bar        range: 12 Jan - 3 Mar      synced 2m |
+----------+--------------------------------------+--------------+
| Tracks   | past              | NOW |   forecast | Inspector    |
| Life     | ~~~~~~~/\~~~~~~~~ |     | ...fan...  | averages     |
| Sleep    | ||||| ||||||| ||| |     | ...fan...  | laws here    |
| Mood     | ~~\_/~~~~~~~~~~~~ |     | ...fan...  | charts       |
| Money    | ..|..|....|.|.... |     |            | compare to   |
| Events   |    [Exams]   [Trip]     | [Exams]    |              |
+----------+--------------------------------------+--------------+
| overview strip: every year, with the visible window marked      |
+----------------------------------------------------------------+
```

- **Tracks.** Every stat, category, habit, money line and the Life Score. Group by category, reorder, resize, pin, hide. Each can be a line, area, bars, dots or heat strip. Track sets are saved as workspaces.
- **Zoom.** Wheel zooms around the pointer, from ten years to one day. Detail follows zoom: months, weeks, days, then single values with goal and note.
- **Events** are coloured regions across all tracks. Drag on the ruler to make one, drag its edges to change it.
- **Select a stretch** and the inspector recalculates for it: averages, trend, laws, best and worst days, comparison with the stretch before. Two selections can be compared. Below 30 logged days no laws are shown, as on the phone.
- **Edit in place.** Double-click a value, type, Enter. Undo and redo for everything.
- **Forecast side.** 80% ranges as fog that thickens with uncertainty.
- **Drag the future.** Pull planned values up or down. Scores follow exactly from the engine's scoring; linked stats move by their laws, marked as estimates and worded "goes with". Scoring works from day one, before any laws exist.
- **Branches.** Name a planned future, make another, lay them over each other, later compare them with what happened. Kept on the desktop only.
- **Achievements** are small markers on the day they were earned.

## 3. Other views (all share the timeline's selection)

| View | Holds |
|---|---|
| Sheet | Daily log as a fast grid: arrow keys, paste, fill, many days at once |
| Constellation | Living map of the laws: stats as nodes, line thickness is strength, click one to put both on the timeline |
| Charts | Correlation matrix with scatter plots, year terrain in 3D, sleep clock spiral, calendar heatmaps side by side, distributions, category radar over time |
| Money | Money log, budgets, pots, subscriptions, net worth, cash flow (Sankey), purchase laws |
| Goals and habits | Goals with history on their track, habit grid with streaks |
| Alerts | The 24 rules, each linked to the days that set it off |
| Journal | Full-page writing, search, tags, beside that day's tracks |
| Achievements | All 524 by rarity, search, Still to get, date earned. Secret ones stay hidden as on the phone. A small quiet notice when one opens |
| Settings | Themes, phone link, categories, weights, thresholds, backup, language (English and Romanian) |

New from the document's version 2 list, because they suit a timeline: unusual-day detector, lasting-shift detector (CUSUM), social jetlag, habit strength.

## 4. Phone link

**Pair once.** With both on the same Wi-Fi, open "Connect a phone" on the PC and "Connect a computer" on the phone. Both show the same six digits; accept on both. No files afterwards.

**Then by itself.** The desktop app listens from the system tray. The phone connects when its app opens, a few seconds after an edit, and when it closes. Away from home, both keep working and catch up at the next meeting. After the first time only changes are sent.

**Safety** (`sync/Lan.kt` in the phone's source, used by both apps). Every connection gets fresh keys and is encrypted. The key kept at pairing is mixed in, so no other device on the network can read or join. The PC opens its port only once a phone is paired or being paired. The phone app talks to the paired PC and to nothing else; its privacy text has to say so.

**Merge rules**, in one shared file `sync/Sync.kt` used by both apps:

| Case | Result |
|---|---|
| Different fields of the same day edited on each side | Both kept |
| Same field edited on both sides | Newest edit wins; the other stays in Sync history with a one-click restore |
| Deleted on one side | Deleted on both; a newer edit on the other side brings it back |
| Purchases, events, pots, subscriptions | Matched by their existing ids |
| Goals, budgets, habit names | Matched by key and start date |
| Achievements | Union, earliest date kept |
| Theme, layout, branches | Stay on their own device |
| First pairing when both sides have data | Asks: merge, keep the phone's or keep the PC's |

Neither app stores edit times today, so both get a `stamps` table (record, field, time, device). Clocks are compared at every connection, so a wrong clock can't win. Both sides make a backup before the first merge and before any large one.

**Phone app 1.13** is therefore needed: `stamps` table with a database upgrade, internet permission, Wi-Fi sender, new privacy text, "Connect a computer" page, `NEWS` entry, Romanian texts. It installs over 1.12.4 and keeps all data.

**Limits.** Networks that keep devices apart (guest, school, some dorm Wi-Fi) block it; typing the PC's address helps only if the network allows it at all. Windows asks once to let the app through its firewall. When the phone app later targets Android 17, it also has to ask for the local network permission.

The iPhone app is not part of this plan. The existing backup file still works for it.

## 5. Themes

- **From the phone:** Classic, the one-colour themes, the special and seasonal ones, light and dark, "Follow the seasons".
- **New for desktop:** Graphite (default), Paper, Blueprint, Oscilloscope, Terminal, Ledger, Observatory, High contrast.
- **Editor with live preview:** every surface, text and grid colour, each category's colour, the good-to-bad scale, background (plain, gradient, grid or your own picture), font, text size, density, corner shape, track style, line thickness, glow, fog and motion strength.
- **Helpers:** build a theme from one colour, readable-contrast warning, colour-blind safe scales.
- Save, duplicate, share as a small file. Optional switch between a day and a night theme.
- All drawing reads colours from one theme object, so each new theme is only data.

## 6. Build steps

Token figures are rough estimates for writing code, not measurements.

| Step | Work | Done when | Tokens |
|---|---|---|---|
| 1. Foundation | Project, shared engine, SQLite, phone backup import, sample data, theme object. Two tests: engine speed with 1 and 5 years, and an encrypted Wi-Fi message from Android | **Done 28 December 2026** | 15k |
| 2. Timeline | Tracks, zoom, overview, selection, inspector, events, editing, undo | Smooth with 5 years and 20 tracks | 30k |
| 3. Input | Sheet, habits, money, goals, journal, command bar | Everything the phone logs can be logged here | 20k |
| 4. Phone link | `Sync.kt` with tests, desktop listener, phone 1.13 | An edit on either side shows up on the other with no taps | 20k |
| 5. Future | Forecast fog, dragging, branches | A branch can be compared with real days | 12k |
| 6. Views | Constellation, charts, alerts, version 2 detectors | All views follow the selection | 20k |
| 7. Style and rewards | Theme editor, desktop themes, achievements | A custom theme survives restart and export | 13k |
| 8. Release | Tray, start with Windows, backup, Romanian, installer | Installs and updates without losing data | 8k |

The timeline comes before the phone link so there is something to use early; until step 4 the import button brings phone data in.

## 7. Saving tokens

- Share the engine; reuse the log fields and value parser from `../Life Tracker App/desktop`.
- One drawing kit (axes, scale, tooltip, selection) under every chart.
- Tables of data instead of a screen per stat, theme or track.
- The engine keeps its own tests. New tests only for sync merging, import and storage.
- Screenshots once per step, not per change.

## 8. Ground rules

- Both folders have a local git history, so phone changes can be undone. Nothing is uploaded; `keystore/` stays out.
- Logging opens on 1 January 2027, as on the phone. Until then: sample data, goals, themes and planning.
- Moving the phone's `engine/` folder would break the desktop build, so both project folders stay side by side.

## 9. Results of step 1

- 57 tests pass here, 54 of them the phone's own engine tests. A phone backup keeps every score after import, saving and reopening.
- Full calculation: about 46 ms with one year, 129 ms with five. One what-if: 25 ms and 116 ms. So dragging the future (step 5) calculates in the background and, with long histories, needs a shortened history to feel instant.
- Link: tried between the Android 16 emulator and this PC. Both showed the same digits, 700 KB went there and back in about a second, a wrong key was refused. Finding the PC by itself was only tested inside this PC; a real phone on real Wi-Fi is still to be tried in step 4.
- Commands: `gradlew run` opens the app, `gradlew test` runs the tests, `gradlew test -Ponly=ShotTest` draws pictures of the window into `build/shots`, `gradlew test -Ponly=SpeedTest` measures.

## 10. Building beside the phone app

`.phone` holds a frozen copy of the phone's engine, sync and tests (commit in `phone.lock`, Android 1.16, sync version 3). While it exists, the desktop is built from it. Delete it to build from `../Life Tracker App` again. To move to a newer phone version: put its commit into `phone.lock`, run `python tools/phone.py`, compile, then look for places that treat money entries by type (`Tx.signed` and `Tx.place` in `MoneyPlan.kt` say what each means).

Only one side writes payments that log themselves: the phone when one is connected, else the PC (`Store.renew`).

## 11. The look

A theme with corners of 14 or more is "soft" (`Theme.soft`): panels float (`Modifier.pane`), buttons are pills in `Theme.shine`, tracks are curves (`Path.curve`, never beyond the real values), bars and lights use gradients. Flat themes skip all of that. Things that move use `drift`, which rests after 30 seconds; anything that doesn't change while something else moves is kept as a picture (the lights in `ground`, the rays of the year wheel). Tests draw through `Stage`, which keeps all work on one thread.

## 12. By the clock, and PC time

`Corner.kt` owns the icon by the clock (an AWT `TrayIcon`), its menu, the small panel and the evening question; they work without the main window. `LT_CORNER=MENU` or `PANEL` opens one at start, for looking at it.

`Pc.kt` measures PC time when switched on. `Watch` in `Windows.kt` asks Windows every 5 seconds which program is in front and how long nobody touched anything, through JNA inside the app. A separate helper program was tried first and disappeared from the build folder, most likely removed by the antivirus, so don't add one. The list lives in `pc-time.json`, never in the synced data; only the minutes go into `DayLog.pc`, and never over a value somebody typed (`Store.fill`, which undo skips).

## 13. Languages, saving and trouble

`Words.kt`: every text goes through `Speech.say` in `Txt`, `word`, `tip` and `press`. English stays in the code; Romanian is `ro.json` (a copy of the phone's, from the same commit) plus `ro-desk.txt` (`English => Romanian`, `{0}` for gaps). `python tools/words.py` lists what is missing, `RoTest` draws every page and fails when too much is. Texts the user wrote are drawn with `raw = true`.

`Store.commit` writes the difference between what is on disk (`onDisk`) and the synced side, so a failed save is repeated with everything since. Never compare with `side.data` before the save: that was the bug. `Db` opening: only real damage (`broken`) may put the file aside.

`Trouble` writes unexpected errors to `problems.txt` next to the data and lets the window open again, at most twice a minute.

## 14. From Android 1.16

`Mine.kt` holds the day's one thing, own trackers and the experiments page; the maths is the phone's (`Own.kt`, `Lab.kt`, `Eta.kt`). Tracks of own trackers have keys like `O:<id>`. `Db.read` returns `Loaded`: entries that can't be read stay in the database and are copied to `damaged-entries.json`. Password backups are written with `Vault.lock` and opened with `Vault.unlock`, the same as on the phone.

After changing a library: `gradle createDistributable`, then `python tools/licences.py`. It stops when it meets a library whose licence it doesn't know.

## 15. Odd situations

`Store.renew` waits (`jump`) when more than 60 days passed since the last use. `bringIn(ask = true)` shows a `Coming` first. `newer` compares versions; the third number only stands for repairs, so data may go back from 3.4.2 to 3.4.0 but not from 3.5 to 3.4. The installer writes a file `quit` into the data folder, and `Only.asked` makes the app save and leave. `Stage.render` throws when a page breaks, so every test that draws notices it. `gradle test -Pplace=ar-SA-u-nu-arab` runs everything as if Windows spoke another language.

Java finds its own files through Windows' old letter table, so the app did not start from `C:\Users\Ștefan`. `tools/letters.py` adds `activeCodePage` UTF-8 to the manifest of the program and `-Dsun.jnu.encoding=UTF-8` to its settings; `release.py` runs it and installs into a folder with such letters to prove it. Without it, only English and most western letters work.

## 16. New in 4.0
Together with Android 1.17. New files: `LabRoom.kt` (the laboratory and the opening of an answer), `Ask.kt` (questions to your own days, and which of two things comes first), `PetRoom.kt` (Tsar and Jenica: `Pup` is their life in steps of time, `Ledges` the card edges they can stand on, `PetLayer` what is drawn), `Guide.kt` (every feature with a button; a new one is finished when it stands there). The pet layer must never listen to the mouse as a whole: whatever lies on top keeps every click from the page. The pointer is watched in `Shell.kt`.

Logging happens only on the Log page. `Desk.logTo` opens it at a card, `Desk.typed` puts words into its line, `entries` in `Command.kt` turns words into data. The table (`Page.SHEET`) is a second view of the same page and not in the side bar (`ROOMS`).

For the Microsoft Store: `tools/store.py` makes the package with the packaging service of Windows itself (`tools/store/Pack.cs`), registers it for a moment, runs the self-test as a Store app and removes it. `Windows.store` is true there; the data is then in the user folder (`moveIn` in `Store.kt`).

Forecasts: `Forecast.kt` measures its misses for each of the next seven days separately (`wide`), takes the range from them (`reachOf`), and counts how often real values landed inside the range they had been given before (`hit` of `tried`). `push` adds what a coming event's kind did before, reduced by its noise. Studio's own `Ahead` uses both, so the two apps agree.

`PetOut.kt` is the pet on the taskbar: two small windows without focus, one as large as he is and one for his words. It is only there while the main window is closed or minimised, and it hides while something fills the screen (`Watch.busy`).
