<a href="https://github.com/iustinian72/life-tracker-studio/releases/latest"><img src="docs/art/s-hero.webp" width="100%" alt="Life Tracker Studio. Your whole life on one screen. Home as a cockpit, with your ship, the Moon and your year as a wheel."></a>

<p align="center">
<a href="https://github.com/iustinian72/life-tracker-studio/releases/latest"><img src="docs/art/btn-windows.webp" width="44%" alt="Download for Windows"></a>
&nbsp;
<a href="#linux"><img src="docs/art/btn-linux.webp" width="44%" alt="Download for Linux"></a>
</p>

<p align="center">
<img src="https://img.shields.io/github/v/release/iustinian72/life-tracker-studio?style=flat-square&label=version&labelColor=0C111A&color=FF6A3D" alt="Latest version"><br>
<b>Free. No ads, no account, no server.</b> Your days stay on your PC.<br>
With <a href="https://github.com/iustinian72/life-tracker">Life Tracker for Android</a> or on its own, in English and Romanian.
</p>

<p align="center">
<a href="#install">Install</a> &nbsp;•&nbsp; <a href="#linux">Linux</a> &nbsp;•&nbsp; <a href="#if-windows-blocks-it">If Windows blocks it</a> &nbsp;•&nbsp; <a href="#connect-your-phone">Connect your phone</a> &nbsp;•&nbsp; <a href="#what-it-does">What it does</a> &nbsp;•&nbsp; <a href="#privacy">Privacy</a> &nbsp;•&nbsp; <a href="#help">Help</a>
</p>

## Install

**The easy way:** [get it from the Microsoft Store](https://apps.microsoft.com/detail/9MW80X5DJ7C2). It's free, Windows shows no warning, and it updates by itself. A new version can take a few days longer to arrive there.

**Or from this page:**

1. **Download** the file that ends in `.exe` from the [latest release](https://github.com/iustinian72/life-tracker-studio/releases/latest).
2. **Open it.** Windows will probably warn you. Choose *More info*, then *Run anyway*. [Why?](#if-windows-blocks-it)
3. **Start Life Tracker** from the Start menu. It installs for you only and needs no administrator.

**Rather not install anything?** The `.zip` in the same place is portable: unpack it and open the app inside.

**Updating:** install the new version over the old one. Your data stays.

**Which computers:** 64-bit Windows 11. Windows 10 (version 1809 or newer) should work, but it hasn't been tried there yet.

## If Windows blocks it

Windows trusts programs that are signed with a paid certificate, or that many people have already downloaded. This one is neither yet, unless you take it from the Microsoft Store. A warning doesn't mean that something was found. Only continue if you downloaded the file from this page.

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

## Linux

Studio 6.0 for Linux has the same pages and the same sync as the one for Windows. It needs a 64-bit computer, with an Intel or AMD processor or with ARM.

<details>
<summary><b>Pick your file</b></summary>

| Your Linux | Download | Then, in the folder with the file |
|---|---|---|
| Ubuntu 22.04 or newer, Linux Mint 21 or newer, Debian 12 or newer | .deb for [Intel and AMD](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v6.0.0/life-tracker-studio_6.0.0_amd64.deb) or [ARM](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v6.0.0/life-tracker-studio_6.0.0_arm64.deb) | `sudo apt install ./life-tracker-studio_*.deb` |
| Fedora | .rpm for [Intel and AMD](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v6.0.0/life-tracker-studio-6.0.0.x86_64.rpm) or [ARM](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v6.0.0/life-tracker-studio-6.0.0.aarch64.rpm) | `sudo dnf install ./life-tracker-studio-*.rpm` |
| openSUSE | the same .rpm | `sudo zypper install --allow-unsigned-rpm ./life-tracker-studio-*.rpm` |
| Any other | .tar.gz for [Intel and AMD](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v6.0.0/life-tracker-studio-6.0.0-x86_64.tar.gz) or [ARM](https://github.com/iustinian72/life-tracker-studio/releases/download/linux-v6.0.0/life-tracker-studio-6.0.0-aarch64.tar.gz) | unpack it and start `life-tracker-studio/bin/life-tracker-studio` |

Afterwards it is in your list of programs. To update, install the newer file the same way. Your data stays in `~/.local/share/life-tracker-studio`.

</details>

<details>
<summary><b>What is different on Linux</b></summary>

- **The icon by the clock** needs a desktop that shows such icons: KDE, XFCE, Cinnamon, and GNOME on Ubuntu do. Plain GNOME, for example on Fedora, needs the extension [AppIndicator Support](https://extensions.gnome.org/extension/615/appindicator-support/). Without it, start the app again to get its window back.
- **PC time by program** works where the desktop runs on X11. On Wayland no program may ask which other one is in front. On GNOME the app then counts only the hours; on other Wayland desktops PC time stays off.
- **Your phone can't find the computer?** A firewall may be in the way. Allow the app's port in it, or type the address that the app shows on the phone.
</details>

## What it does

Home is a cockpit: your flight, your year as a wheel, your week, money and habits on one screen. Every theme has its own view, and in 21 of them you don't fly to the Moon, but to a peach, a rose or a disco ball.

<img src="docs/art/s-moonshot.webp" width="100%" alt="Mission control: your flight, 61 percent of the way to the Moon, and the focus tree.">

One goal for two weeks to six months, and one small task a day. Here you see the whole flight at once: the tree, what each task changes, and how much time is left.

<img src="docs/art/s-timeline.webp" width="100%" alt="Ten years, or one afternoon: Life Score, sleep, steps and study as tracks on one timeline.">

Every number, habit and purchase as a track, from ten years down to one day. Select any stretch to see what was different in it.

<img src="docs/art/s-patterns.webp" width="100%" alt="What moves together? A ring of patterns and the strongest links.">

Links between your days, after a test that sorts out luck. The app says "goes with", never "causes".

<img src="docs/art/s-lab.webp" width="100%" alt="Do not believe it, test it: the laboratory with a sealed answer and a running experiment.">

Chance picks the days, the answer stays in a sealed envelope, and at the end you watch chance try to do the same.

<img src="docs/art/s-money.webp" width="100%" alt="Where did it all go? What is safe to spend today, and a pie of the last month.">

What you can still spend, budgets, bills, savings pots, the import of a bank statement, and "Can I afford it?"

<img src="docs/art/doctor.webp" width="100%" alt="One page for your doctor: sleep, mood and steps of the last 30 days on one sheet, with two questions on top.">

Sleep, mood, steps and your own trackers on one sheet, as a PDF. You choose what goes on it, and money and notes never do. It describes, it doesn't diagnose.

<p align="center">
<img src="docs/art/s-goals.webp" width="49%" alt="Goals that fit your real days: pull a line through your last 90 nights.">
<img src="docs/art/s-pc.webp" width="49%" alt="Where your hours go: every lit window is two minutes at the PC, and a pie of the programs.">
</p>
<p align="center">
<img src="docs/art/s-profile.webp" width="49%" alt="A ship that is yours: 7,266 flight hours, a Supernova hull, and your year around it.">
<img src="docs/art/s-lockin.webp" width="49%" alt="Just the clock and you: 50 minutes, and your ship on its way across the screen.">
</p>

Every one of the 24 ships has its own shape, and you choose the colours and the name of yours. Pull a line through your last 90 days and see how often you would have met a goal. See the hours and programs of this PC, once you switch it on. And lock everything out except the clock.

## Connect your phone

<img src="docs/art/s-both.webp" width="100%" alt="Your phone logs, your PC explains: the same day on both.">

1. Install [Life Tracker for Android](https://github.com/iustinian72/life-tracker#install) and connect the phone to the same Wi-Fi as the PC.
2. On the PC, open *Settings, Phone, Connect a phone*. If Windows asks about the network, allow it for private networks.
3. On the phone, tap *Find my computer* and compare the six digits on both screens.

After that, both keep each other up to date whenever they're on the same Wi-Fi. Away from home, both keep working and catch up later.

<details>
<summary><b>Which versions work together</b></summary>

| Studio | Android |
|---|---|
| 6.2 | 3.2 |
| 6.1 | 3.1 |
| 6.0 | 3.0 |
| 5.3 | 2.3 |
| 5.2 | 2.2 |
| 5.1 | 2.1 |
| 5.0 | 2.0 |
| 4.1 | 1.18 |
| 4.0 | 1.17 |
| 3.2 to 3.4 | 1.16 |
| 3.1 and older | 1.14, 1.15 |
</details>

## Keep a backup in your Google Drive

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
