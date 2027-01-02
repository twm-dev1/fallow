# Fallow

A local-only fasting tracker with no account, no network permissions, and no background services. Start an open fast or choose a goal (13h Circadian, 16:8, 18:6, 20:4, 36h Monk, 44h Hypercarnivore, or any custom length from 1 to 168 hours) — the goal guides your ring and alerts without forcing the fast to stop. Adjust your start time or goal mid-fast, backdate a fast you started earlier, track optional dry-fast windows inside a fast, and complete each fast with an editable end time, check-in mood, and optional journal note.

- **Timer:** Hero stage-colored progress ring (plus Digital and Analog modes), live eating-window counter between fasts, optional dry-fast window tracker, and an interactive Fasting Zones timeline (Anabolic 0–4h, Catabolic 4–16h, Ketogenic 16–24h, Deep Ketogenic 24h+).
- **Hypercarnivore Challenge:** Optional challenge mode built around multiple 44-hour fasts every week on a strict carnivore diet — choose **3 × 44h/week** (eat Sat · Sun · Tue · Thu, fast Mon · Wed · Fri) or **2 × 44h/week** (eat Sat · Sun · Mon · Wed · Fri, fast Tue · Thu), pick a 4/8/12-week or ongoing target, track weekly 44h fast progress on a 7-day rhythm strip, log daily strict carnivore adherence, and browse an expandable **Why 44h & Meat** guide covering feast–fast physiology and evolutionary evidence (isotopes, gastric acidity, gut anatomy, encephalization, adipocytes, and hunting traits).
- **History:** Interactive month calendar color-coded by goal met vs fasted days (tap any day to filter), plus full editing and logging of past fasts, moods, notes, and dry windows.
- **Insights:** Streak, 7-fast average, total hours fasted, goal hit rate, ketosis hours, Hypercarnivore weekly progress & strict diet adherence, fasting length charts, check-in mood breakdown, and body weight tracking with goal line and range delta.
- **Widget & Alerts:** Home-screen widget matching Fallow Editorial or Material You colors with live chronometer, current zone, goal status, and dry-fast counter. A single inexact alarm notifies you when the next zone begins or your goal is reached.
- **Local Backup & Settings:** Switch between the Warm Editorial palette and Material You dynamic colors (Light, Dark, or System), metric or imperial weight units, and export or restore your entire history as an offline JSON file via Android's document picker.

Elapsed time is always the difference between two timestamps. Timer updates once a second only while open during an active fast. The widget clock runs in the launcher, and the single milestone/goal alarm is cleared when the fast ends.

## Install with Obtainium

Add this repository as a GitHub source:

https://github.com/twm-dev1/fallow

Obtainium reads the GitHub releases. Each release attaches a signed `Fallow-<version>.apk`. Android will accept an update only when the package name, the signing certificate, and a higher `versionCode` all match.

## AppVerifier

Compare the installed app with these two lines. The second line is the SHA-256 fingerprint of the release signing certificate.

```
com.fallow.app
58:4E:F9:F7:16:BD:BB:28:D1:29:80:1A:36:47:B3:0F:ED:3B:4A:CA:8F:FD:C6:7B:DC:7D:88:69:FB:8E:95:06
```

The same pair is in `appverifier.txt`. The private key stays on the machine that builds releases. It is not in this repository.

## Build

The Android SDK path belongs in `local.properties` (`sdk.dir=...`). The release keystore is `$HOME/.android/fallow-release.jks`, with the store password in `$HOME/.android/fallow-release.password`. When both files are present, `./gradlew :app:assembleRelease` signs the release APK with alias `fallow`.
