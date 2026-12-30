# For developers

[Back to the front page](../README.md)

## Build and test

You need JDK 21, Gradle 8.14.3 and Python 3, on Windows or Linux.

```
python tools/phone.py          the engine of the phone app, at the commit in phone.lock
gradle run                     opens the app
gradle test                    runs the tests
gradle createDistributable     the app as a folder
```

On Linux, `python3 tools/linux/fonts.py` gets the two fonts first, and `python3 tools/linux/pack.py` makes the packages. `tools/linux/key.py` then puts the registration with Google into them, on the computer that has it. `.github/workflows/linux.yml` shows every step, and tries the packages on seven distributions.

The calculations and the sync are the phone app's own code, so both always agree. How it is built: [PLAN.md](../PLAN.md).


## How it is tested

By itself, before every version: more than 300 tests. Some of them behave badly on purpose: random clicks and typing on every page, sudden kills while saving, locked and damaged files, a clock that jumps nine years, names in any script, Windows set to Arabic or Turkish, bank statements that aren't any, and ten years of data. Syncing was tried with the real Android app in an emulator.
