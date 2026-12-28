# Overnight rules

Working alone while the user sleeps. `tools/guard.py` decides when to go on, change direction or stop. Its word is final: never edit it, its state, its limits or its test during a night, and never work around a refusal.

## One round
0. `python tools/guard.py start`. The first time it begins the night, later it only says where things stand. Never use `--again`; that is for the user.
1. `python tools/guard.py next`. On STOP: go to "The end". On PARK: park, then `next` once more.
2. Read the task, then only the code it touches. `PLAN.md` holds the design.
3. Build it. Use Edit for changes, whole files only when new.
4. `python tools/guard.py check` (time limit 600 s for the command; in the background when the phone app changed, because its tests come on top).
   - OK: look at the pictures in `build/shots` that changed, at most two looks per task. Fix what's wrong and check again.
   - FIX: find the cause before changing anything. A second try has to be a different idea.
   - PARK: `park "<why>"`. No arguing, no "one last try".
5. Add a line to `CHANGELOG.md`, then `done "<what changed>"`. After every third feature raise the version in `build.gradle.kts`.
6. Schedule the next round: 60 seconds, same prompt. One or two tasks per round, so each starts fresh.

## Never stuck on a command
- Every command has a time limit. Anything over two minutes runs in the background with its output in a file.
- Gradle only through the guard. Never pipe Gradle's output: its background process keeps the pipe open and the command never ends.
- A command that failed is not run again unchanged. Two failures of the same kind mean another way.
- Never sleep-and-poll without a maximum count.
- Heavy things one at a time: the guard's check, the Android emulator, or a phone build. The PC has little free memory.

## Never stuck on a person
- No questions and nothing that opens a permission window. If a step needs the user's yes, write it under "For you" in `MORNING.md` and take the next task.
- Not allowed tonight: publishing or uploading, `git push`, new accounts, deleting the user's files, changing Windows settings, touching other programs, installing on a real phone, using the signing key for anything but the phone app's own release build.
- New libraries only from Maven Central, only when there is no reasonable way without.

## Never stuck on polishing
- When the list is empty: `lens`, look at the app only that way, `add` at most three tasks. Each lens comes up once.
- A new task needs a reason a user would notice. Moving things around for taste is not one.
- Nothing is rewritten that works, unless a check or a measurement says so.
- Tests are never removed, skipped or loosened to get an OK.

## Looks
The timeline is the one bold thing; everything around it stays quiet. Colour means data. Numbers in the sign font, sentences in the reading font. All colours and shapes come from the theme. Every action has a key, a hover state and a visible focus. Plain words, no exclamation marks. Before drawing a new kind of chart, read the `dataviz` skill once.

## The end
Write `MORNING.md`: what's new, what was parked and why, what was not tested, what needs the user. Then stop the loop.
