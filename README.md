<h1 align="center">Life Tracker Studio</h1>

<p align="center"><b>Your days on a big screen: sleep, food, study, mood, screen time, habits and money.<br>Free, for Windows and Linux. With your phone or without it.</b></p>

<p align="center">
<a href="https://github.com/iustinian72/life-tracker-studio/releases/latest"><img src="https://img.shields.io/badge/Download_for_Windows-Installer-276DF9?style=for-the-badge" alt="Download for Windows" height="42"></a>
<a href="https://github.com/iustinian72/life-tracker-studio/releases/tag/linux-v1.0.2"><img src="https://img.shields.io/badge/Download_for_Linux-deb%2C_rpm%2C_tar.gz-B8860B?style=for-the-badge&logo=linux&logoColor=white" alt="Download for Linux" height="42"></a>
<a href="https://github.com/iustinian72/life-tracker/releases/latest"><img src="https://img.shields.io/badge/Download_for_Android-APK-0B8A4D?style=for-the-badge&logo=android&logoColor=white" alt="Download for Android" height="42"></a>
</p>

<p align="center">
<img src="https://img.shields.io/github/v/release/iustinian72/life-tracker-studio?label=version&color=555" alt="Latest version">
<img src="https://img.shields.io/badge/Windows-11%2C%2064--bit-555" alt="Windows 11, 64-bit">
<img src="https://img.shields.io/badge/Linux-64--bit-555" alt="Linux, 64-bit">
<img src="https://img.shields.io/badge/languages-English%20%7C%20Rom%C3%A2n%C4%83-555" alt="English and Romanian">
</p>

<p align="center"><img src="docs/today.png" alt="The Today page: a year as a wheel of days, a story card, today's conclusion as a dot chart, and the seven categories"></p>

<p align="center">
<a href="#install">Install</a> &nbsp;•&nbsp; <a href="#linux">Linux</a> &nbsp;•&nbsp; <a href="#if-windows-blocks-it">If Windows blocks it</a> &nbsp;•&nbsp; <a href="#connect-your-phone">Connect your phone</a> &nbsp;•&nbsp; <a href="#what-you-can-do-with-it">What it does</a> &nbsp;•&nbsp; <a href="#privacy">Privacy</a> &nbsp;•&nbsp; <a href="#help">Help</a>
</p>

The computer companion of [Life Tracker for Android](https://github.com/iustinian72/life-tracker). There are no ads, no subscription, no account and no server.

> [!IMPORTANT]
> **Days count from 1 January 2027.** If you install it earlier, you can set goals, pick a theme and look around with sample data.

## Install

1. **Download** the file that ends in `.exe` from the [latest release](https://github.com/iustinian72/life-tracker-studio/releases/latest).
2. **Open it.** Windows will probably warn you. Choose *More info*, then *Run anyway*. [Why?](#if-windows-blocks-it)
3. **Start Life Tracker** from the Start menu. It installs for you only and needs no administrator.

**Rather not install anything?** The `.zip` in the same place is portable: unpack it and open the app inside.

**Updating:** install the new version over the old one. Your data stays.

**Which computers:** 64-bit Windows 11. Windows 10 (version 1809 or newer) should work, but it hasn't been tried there yet.

## Linux

Linux 1.0.2 has the same pages and the same sync as Studio 5.2.2 for Windows. It needs a 64-bit computer, with an Intel or AMD processor or with ARM.

| Your Linux | Download | Then, in the folder with the file |
|---|---|---|
| Ubuntu 22.04 or newer, Linux Mint 21 or newer, Debian 12 or newer | .deb for [Intel and AMD](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v1.0.2/life-tracker-studio_1.0.2_amd64.deb) or [ARM](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v1.0.2/life-tracker-studio_1.0.2_arm64.deb) | `sudo apt install ./life-tracker-studio_*.deb` |
| Fedora | .rpm for [Intel and AMD](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v1.0.2/life-tracker-studio-1.0.2.x86_64.rpm) or [ARM](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v1.0.2/life-tracker-studio-1.0.2.aarch64.rpm) | `sudo dnf install ./life-tracker-studio-*.rpm` |
| openSUSE | the same .rpm | `sudo zypper install --allow-unsigned-rpm ./life-tracker-studio-*.rpm` |
| Any other | .tar.gz for [Intel and AMD](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v1.0.2/life-tracker-studio-1.0.2-x86_64.tar.gz) or [ARM](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v1.0.2/life-tracker-studio-1.0.2-aarch64.tar.gz) | unpack it and start `life-tracker-studio/bin/life-tracker-studio` |

Afterwards it is in your list of programs. To update, install the newer file the same way. Your data stays in `~/.local/share/life-tracker-studio`.

<details>
<summary><b>What is different on Linux</b></summary>

- **The icon by the clock** needs a desktop that shows such icons: KDE, XFCE, Cinnamon, and GNOME on Ubuntu do. Plain GNOME, for example on Fedora, needs the extension [AppIndicator Support](https://extensions.gnome.org/extension/615/appindicator-support/). Without it, start the app again to get its window back.
- **PC time by program** works where the desktop runs on X11. On Wayland no program may ask which other one is in front. On GNOME the app then counts only the hours; on other Wayland desktops PC time stays off.
- **Your phone can't find the computer?** A firewall may be in the way. Allow the app's port in it, or type the address that the app shows on the phone.
</details>

## If Windows blocks it

Windows trusts programs that are signed with a paid certificate, or that many people have already downloaded. This one is neither yet. A warning doesn't mean that something was found. Only continue if you downloaded the file from this page.

<details>
<summary><b>The browser says the file isn't commonly downloaded</b></summary>

Open the list of downloads, tap the three dots or the arrow next to the file and choose *Keep*. Edge asks a second time: *Show more*, then *Keep anyway*.
</details>

<details>
<summary><b>"Windows protected your PC"</b></summary>

This is SmartScreen. Click *More info*, then *Run anyway*. The second button only appears after the first click.
</details>

<details>
<summary><b>Smart App Control blocked the app, and there is no "Run anyway"</b></summary>

Some Windows 11 PCs have a stricter guard called Smart App Control. It blocks unsigned programs, and [Microsoft says](https://support.microsoft.com/en-us/windows/smart-app-control-frequently-asked-questions-285ea03d-fa88-4d56-882e-6698afdb7003) that you can't make an exception for a single one.

The only way is to turn it off for the whole PC, in *Windows Security, App & browser control, Smart App Control settings*. Your PC is then less protected against other programs too, so I wouldn't do it only for this app. If you still want to, install the latest Windows updates first: with those you can turn it on again, while older versions needed a fresh installation of Windows for that.

The Android app has almost everything as well, so you can also use only that.
</details>

<details>
<summary><b>The antivirus moved the file away</b></summary>

Some programs do that with any installer they don't know. Compare the SHA-256 code first (below). If it matches, restore the file in your antivirus. If it doesn't, delete it and [tell me](https://github.com/iustinian72/life-tracker-studio/issues/new/choose).
</details>

**Want to be sure it's the right file?** Every release lists its SHA-256 codes. Open PowerShell in the download folder and compare:

```powershell
Get-FileHash .\Life-Tracker-Studio-Setup-*.exe
```

## Connect your phone

1. Install [Life Tracker for Android](https://github.com/iustinian72/life-tracker#install) and connect the phone to the same Wi-Fi as the PC.
2. On the PC, open *Settings, Phone, Connect a phone*. If Windows asks about the network, allow it for private networks.
3. On the phone, tap *Find my computer* and compare the six digits on both screens.

After that, both keep each other up to date whenever they're on the same Wi-Fi. Away from home, both keep working and catch up later.

<details>
<summary><b>Which versions work together</b></summary>

| Studio | Android |
|---|---|
| 5.3 | 2.3 |
| 5.2 | 2.2 |
| 5.1 | 2.1 |
| 5.0 | 2.0 |
| 4.1 | 1.18 |
| 4.0 | 1.17 |
| 3.2 to 3.4 | 1.16 |
| 3.1 and older | 1.14, 1.15 |
</details>

## What you can do with it

### Log everything in one place

Write the day in one sentence, *"slept 7, 35 lunch, gym an hour, mood 7"*, go down the cards, or fill a table.

<img src="docs/log.png" alt="Logging a day: the score on the left, cards for every category">

### See your life on one timeline

Every number, habit and purchase as a track, from ten years down to one day. Select any stretch to see what was different in it.

<img src="docs/timeline.png" alt="The timeline with tracks for Life Score, sleep, steps, study, mood and more, and a forecast">

### Find out what moves together

Links between your days, after a test that sorts out luck. The app says "goes with", never "causes".

<img src="docs/patterns.png" alt="The ring of patterns, with lines between things that move together">

### Test one change on yourself

Chance picks the days, the answer stays in a sealed envelope, and at the end you watch chance try to do the same.

<img src="docs/experiments.png" alt="The laboratory with a running experiment and how the change could work">

### Understand your money

What you can still spend, budgets, bills, savings pots, the import of a bank statement, and "Can I afford it?"

<img src="docs/money.png" alt="Money charts: where it goes, needs and wants, month by month">

### Set goals that fit you

Pull a line through your last 90 days and see at once how often you would have met it.

<img src="docs/goals.png" alt="Goals, each with a chart of the last 90 days">

### Fly to the Moon

One personal goal for two weeks to six months, and one small task a day that leads there. Today opens with your ship: how far it is, what the day asks for, and when it counts. Every logged day brings flight hours, and with them 24 new hulls.

<img src="docs/moonshot.png" alt="Moonshot: a rocket between the Earth and the Moon, today's focus and the focus tree">

### Watch your PC time, and focus

The hours and programs of this PC, once you switch it on, and a focus timer whose minutes count as study. *Lock in* leaves nothing but the clock and your one thing.

<img src="docs/pc.png" alt="PC time by hour and by program, with a focus timer">

<img src="docs/lockin.png" alt="Lock in: a black screen with nothing but a large clock, one thing to do, and three numbers">

### Make it yours

55 pixel characters, scenes for your profile, over 60 themes with an editor, and 648 achievements.

<img src="docs/profile.png" alt="The profile page with a level, the month as The Scholar and quests of the week">

<img src="docs/awards.png" alt="Achievements by group, with the ones you are close to">

### Meet Tsar

A borzoi with a very long nose, and the navigator on board. He tells you what he reads in your log, walks over your pages, and can be stroked, thrown and sent after a ball. He can also stay in a corner, or leave.

<p align="center"><img src="docs/pets.png" width="80%" alt="Tsar, a black and white borzoi, and Jenica, a white and orange cat, in several poses"></p>

### Keep a backup in your Google Drive

Connect once under *Settings, Data*, and a copy goes to your own Drive every day you use the app. You sign in with Google in your browser. The app sees only the backup it makes there, nothing else in your Drive, and you can lock the copy with a password.

**That's not all of it:** [every feature, in one list](docs/features.md).

## Privacy

Everything stays on your PC. The app connects only to the phone that you pair, and to Google Drive if you switch that on. Details: [PRIVACY.md](PRIVACY.md).

> [!NOTE]
> Life Tracker is for self-reflection. It isn't a medical, psychological or financial tool. Patterns are things that went together, not proof that one causes the other. If tracking makes you feel worse, take a break from it.

## Help

**Something doesn't work?** *Settings, This app, Report a problem* shows a text without anything you logged. Paste it into a [new issue](https://github.com/iustinian72/life-tracker-studio/issues/new/choose).

**Not tested yet:** real phones on real Wi-Fi, statements from real banks, Windows 10, Linux on real computers, and many different PCs. If you try one of these, I'd love to hear how it went.

**Want to know more?**

- [How flight hours and Moonshots work](docs/how-it-works.md), with all formulas
- [How the score and the statistics work](https://github.com/iustinian72/life-tracker/blob/main/docs/how-it-works.md), the same on phone and PC
- [For developers](docs/developers.md): how it's tested, and how to build it

## About

It's a personal project by a student. I decide what the app should be, and [Claude](https://claude.com/claude-code), an AI assistant by Anthropic, writes the code with me. This isn't an Anthropic product.

Free to use, and the code is open to read. Please ask before you republish it: [LICENSE](LICENSE).

<sub>All pictures show made-up data.</sub>
