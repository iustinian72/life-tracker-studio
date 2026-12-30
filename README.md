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
| 5.2 | 2.2 |
| 5.1 | 2.1 |
| 5.0 | 2.0 |
| 4.1 | 1.18 |
| 4.0 | 1.17 |
| 3.2 to 3.4 | 1.16 |
| 3.1 and older | 1.14, 1.15 |

### Which computers

It needs 64-bit Windows 11. Windows 10 (version 1809 or newer) should work: the app uses nothing that only Windows 11 has. It just hasn't been tried there.

## How levels work

Nothing is stored and nothing is hidden: the same days always give the same level, on the phone and on Windows.

| | Formula | In words |
|---|---|---|
| **A day** | (12 + 18 · (score / 100)<sup>1.5</sup>) · bonus | Being there is worth 12. Good days count extra |
| **Bonus** | 1 + 0.5 · (1 − e<sup>−(days − 1) / 30</sup>) | Days in a row add up to half as much again |
| **A level** | begins at 50 · (level − 1)<sup>1.8</sup> | Each one is a little longer than the one before |
| **A skill** | Σ 10 · (score / 100)<sup>1.5</sup> | Every category adds up its own days |
| **Form** | form + (score − form) / 8 | Recent days weigh more |
| **Steadiness** | 100 · e<sup>−3 · spread / average</sup> | How little your days jump about |
| **Balance** | 100 · geometric mean / average | Drops when one category is left behind |

Weekly quests bring 35 to 60 points each, experiments 80, and achievements 20 to 200.

## How a Moonshot works

Every one of the 18 missions has a **focus tree**: 31 focuses, written by hand, each with something to do every day and the reason why it comes at that point.

- **One focus at a time.** It takes a number of held days, usually three to nine. Where your log can answer, it does.
- **Two paths that shut each other out.** Guard the evening or guard the morning, cold turkey or the fence. Everything below the other one closes for this flight, and each path has its own ending.
- **A finished focus changes the rest of the flight.** It shortens others, forgives a missed day, loosens conditions or opens a chart. It works as long as you keep it; after a few days without, it goes dark.
- **Conditions come from your log.** "Bedtime on target on 5 of the last 7 days" opens a focus. What you already do is skipped.
- **Decisions.** After three dark days, ten in a row or halfway and behind, something happens and you choose. A bad stretch opens a hidden focus.

| | Held days it takes | A missed day | Conditions | In the tree | Moon, 45 days |
|---|---|---|---|---|---|
| **Tier I** | about 6 out of 10 | the first is free, then one day back | two days milder | the basic tree | 570 points |
| **Tier II** | 3 out of 4 | one day back | one day milder | three more focuses, harder tasks | 1,440 points |
| **Tier III** | nearly 9 out of 10 | two days back, and nothing new while two old ones are dark | as written | two more, the hardest tasks, endings of its own | 3,100 points |

The number of days is worked out from the shortest way through the tree, so every mission, path and length asks for the same share. A test flies all of them.

**Only reaching an ending in time is a landing** and opens the next tier. From 65% of the way you get a third of the points, below that the mission has failed, and turning back early brings none. The debrief shows what cost you most days, taken from your own log. For every change you write down, the app compares the ten days before with the days since. That shows what came after, not what caused it. To find out what causes something, use the laboratory.

## What it does

<img src="docs/timeline.png" alt="The timeline with tracks for Life Score, sleep, steps, study, mood and more, and a forecast">

| | |
|---|---|
| **One place to log** | The whole day in one sentence, "slept 7, 35 lunch, gym an hour, mood 7", in English or Romanian. Or go down the cards, or fill a table. Every other page only leads here |
| **Bring your past** | Days from Daylio, Loop Habit Tracker, StayFree, ActivityWatch or a table with one row a day. Only empty fields are filled |
| **First domino** | The habit that pulls the others along, tested against luck |
| **Money** | First in line: what you can still spend today, budgets, bills, pots, a bank statement import (CSV), ring charts and "Can I afford it?" |
| **Laboratory** | "Does no phone after 22:00 help my sleep?" Chance picks the days. A curve shows what your plan can find, the answer stays in a sealed envelope, and at the end you watch chance try to do the same. Every answer lands in your own tier list from S to F, next to an x-ray of where the change begins, what studies say, and a score for how solid your experiment was |
| **Ask your own days** | "How is my mood on days with 7 hours of sleep or more?" Two averages, every day as a dot, and how likely it is to be luck |
| **Timeline** | Every stat, habit and leu as tracks, from ten years down to one day. Select any stretch to see what was different in it |
| **Plan ahead** | Paint the coming weeks and see where they lead |
| **Patterns** | What moves together, after a test that sorts out luck, and which of two things comes first |
| **Goals** | Next to yours, what studies recommend, and the calories that keep your weight where it is |
| **PC time and focus** | The hours and programs of this PC, once you switch it on, and a Pomodoro timer whose minutes count as study |
| **By the clock** | A small panel for mood, water, habits and purchases, and an evening question |
| **Your year in pictures** | Any year or month as a story you can save |
| **Finishing a day** | Every category lights up a note higher, runs into your score, and you see what was special about the day |
| **Profile and friends** | In the corner of every page. 55 pixel characters in the style of Tsar and Jenica, frames, pixel scenes, titles, three numbers of your choice, a shelf for medals, and eleven cards to share as a picture. Friends swap a short code in any messenger: no account, no messages |
| **Panels for the desktop** | Nine small ones: score, habits, money, focus, water, the next event, a sticky note, the day and your streak |
| **Lock in** | A black, sharp look, and a screen with nothing but the clock and your one thing |
| **Moonshot** | One personal focus, flown to the space station (2 to 3 weeks), the Moon (1 to 3 months) or Mars (4 to 6 months). 18 missions, each with a focus tree: one focus at a time, two paths that shut each other out, effects that last as long as you keep them, conditions your log opens, and three tiers with focuses and endings of their own. A flight can fail, and a debrief shows why. With a star map that keeps every ending, a log of every change and what came after, and its own journal |
| **Icarus** | The alerts: they say something before you fly too close to the sun |
| **Levels** | 24 tiers, a level for every category, weekly quests, and all formulas written out with your own numbers in them |
| **Goals** | A line you pull through your last 90 days, which tells at once how often you would have met it |
| **Workouts** | 114 sports in ten groups, with how often you did each |
| **Confirm** | Changes to goals, limits, budgets and lists wait until you say yes |
| **Effects** | 19, each with its own switch, and sounds for the moments that deserve one |
| **Google Drive** | A copy in your own Drive every day you use the app, through the folder of *Google Drive for desktop* |
| **Start over** | Reset the look, goals, achievements, data or everything. A backup is made first |
| **Guide** | Every feature in a few lines, with a button that goes there |
| **Also** | A new conclusion every day, a journal, 621 achievements, alerts, over 60 themes with an editor, English and Romanian |

<img src="docs/profile.png" alt="The profile page: a picture in a turning emerald, level 36, quests of the week and the road of all points">

<img src="docs/moonshot.png" alt="Moonshot: a rocket between the Earth and the Moon, 43 percent of the way, with the days still needed and to spare, today's focus and the focus tree">

<img src="docs/lockin.png" alt="Lock in: a black screen with nothing but a large clock, one thing to do, and three numbers">

<table><tr><td><img src="docs/money.png" alt="Money charts"></td><td><img src="docs/patterns.png" alt="The ring of patterns"></td></tr><tr><td><img src="docs/experiments.png" alt="An experiment that is running and one that is finished"></td><td><img src="docs/log.png" alt="Logging a day"></td></tr></table>

### Tsar and Jenica

<img src="docs/pets.png" alt="Tsar, a black and white borzoi, and Jenica, a white and orange cat, in several poses, one of them as a loaf of bread">

Choose who keeps you company. **Tsar** is a borzoi with a very long nose who quotes studies. **Jenica** is a cat who tells you hard truths and sometimes turns into bread. They walk over your pages, sit on cards, notice things in your days, and can be stroked, thrown through the room and sent after a ball. They can also stay in a corner, walk over the taskbar while the window is closed, or leave.

All pictures show made-up sample data.

## Privacy

Everything stays on your PC. The app opens no connection except to the phone you connect, and to Google Drive if you switch that on. Details: [PRIVACY.md](PRIVACY.md).

> [!NOTE]
> Life Tracker is for self-reflection. It isn't a medical, psychological or financial tool. Patterns are things that went together, not proof that one causes the other. If tracking makes you feel worse, take a break from it.

## How it is tested

By itself, before every version: more than 300 tests. Some of them behave badly on purpose: random clicks and typing on every page, sudden kills while saving, locked and damaged files, a clock that jumps nine years, names in any script, Windows set to Arabic or Turkish, bank statements that aren't any, and ten years of data. Syncing was tried with the real Android app in an emulator.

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
