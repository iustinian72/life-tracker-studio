<p align="center"><img src="docs/today.png" alt="The Today page: a year as a wheel of days, a story card, today's conclusion as a dot chart, and the seven categories"></p>

<p align="center">
<a href="https://github.com/iustinian72/life-tracker-studio/releases/latest"><img src="https://img.shields.io/github/v/release/iustinian72/life-tracker-studio?label=download&color=0B8A4D" alt="Latest release"></a>
<img src="https://img.shields.io/badge/price-100%25%20free-276DF9" alt="100% free">
<img src="https://img.shields.io/badge/Windows-11-12883D" alt="Windows 11">
<img src="https://img.shields.io/badge/languages-English%20%7C%20Rom%C3%A2n%C4%83-8B4DF0" alt="English and Romanian">
<img src="https://img.shields.io/badge/network-your%20own%20phone%20only-CC1F42" alt="Network: your own phone only">
</p>

# Life Tracker Studio

The Windows companion of [Life Tracker for Android](https://github.com/iustinian72/life-tracker). It shows your days on one timeline: sleep, food, study, mood, screen time, habits and money. It looks for patterns, lets you plan ahead and keeps in step with your phone over your own Wi-Fi. You can also use it without a phone.

**It is 100% free:** no ads, no subscription, no account and no server. It's a personal project by a student, made with [Claude](https://claude.com/claude-code).

> [!IMPORTANT]
> **Days count from 1 January 2027.** If you install it earlier, you can set goals, choose a theme and explore the app with sample data.

## Install

1. Download `Life-Tracker-Studio-Setup-….exe` from the [latest release](https://github.com/iustinian72/life-tracker-studio/releases/latest) and open it. It installs for your user only and needs no administrator.
2. Windows may say **"Windows protected your PC"**, because the installer isn't signed yet. If you downloaded it from this page, choose *More info*, then *Run anyway*. Each release lists the SHA-256 of its files, so you can check them.
3. To connect your phone: Settings, Phone, Connect a phone. Compare the six digits on both screens.

There is also a portable `.zip` that needs no installation. **To update,** install the new version over the old one. Your data stays.

| Studio | Works with Android |
|---|---|
| 3.2 to 3.4 | 1.16 |
| 3.1 and older | 1.14, 1.15 |

It needs 64-bit Windows 11. Windows 10 should work, but hasn't been tried.

## What it does

<img src="docs/timeline.png" alt="The timeline with tracks for Life Score, sleep, steps, study, mood and more, and a forecast">

| | |
|---|---|
| **Timeline** | Every stat, habit and leu as tracks, from ten years down to one day. Select any stretch to see what was different in it |
| **Plan ahead** | Paint the coming weeks and see where they lead |
| **Today's conclusion** | One simple link from your own days as a dot chart, a new one each day |
| **Patterns** | What moves together, after a test that sorts out luck |
| **Experiments** | "Does no phone after 22:00 help my sleep?" Chance picks the days, then you get an answer |
| **Money** | Budgets, bills, pots, a bank statement import (CSV), ring charts and "Can I afford it?" |
| **PC time** | The hours and programs of this PC, once you switch it on |
| **Focus** | A Pomodoro timer whose minutes count as study |
| **By the clock** | A small panel for mood, water, habits and purchases, and an evening question |
| **Your year in pictures** | Any year or month as a story you can save |
| **Also** | Journal, 555 achievements, alerts, a spreadsheet view, over 50 themes with an editor, English and Romanian |

<table><tr><td><img src="docs/money.png" alt="Money charts"></td><td><img src="docs/patterns.png" alt="The ring of patterns"></td></tr><tr><td><img src="docs/experiments.png" alt="An experiment that is running and one that is finished"></td><td><img src="docs/log.png" alt="Logging a day"></td></tr></table>

All pictures show made-up sample data.

## Privacy

Everything stays on your PC. The app opens no connection except to the phone you connect yourself. Details: [PRIVACY.md](PRIVACY.md).

> [!NOTE]
> Life Tracker is for self-reflection. It isn't a medical, psychological or financial tool. Patterns are things that went together, not proof that one causes the other. If tracking makes you feel worse, take a break from it.

## How it is tested

By itself, before every version: about 290 tests. Some of them behave badly on purpose: random clicks and typing on every page, sudden kills while saving, locked and damaged files, a clock that jumps nine years, names in any script, Windows set to Arabic or Turkish, bank statements that aren't any, and ten years of data. Syncing was tried with the real Android app in an emulator.

## Not tested yet

- Real phones on real Wi-Fi.
- Statements from real banks. The import was tested with made-up ones.
- Windows 10, and PCs other than the author's.

**Something doesn't work?** *Settings, This app, Report a problem* shows a text without anything you logged. Paste it into a [new issue](https://github.com/iustinian72/life-tracker-studio/issues/new/choose).

## Build and test

You need JDK 21, Gradle 8.14.3 and Python 3 on Windows.

```
python tools/phone.py          the engine of the phone app, at the commit in phone.lock
gradle run                     opens the app
gradle test                    runs the tests
gradle createDistributable     the app as a folder
```

The calculations and the sync are the phone app's own code, so both always agree. How it is built: [PLAN.md](PLAN.md).

## Licence

Free to use, and the code is open to read. Please ask before you republish it: [LICENSE](LICENSE).
