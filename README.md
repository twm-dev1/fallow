# Fallow

A local fasting tracker. Start a fast with no set length, or with a 13, 16, 20, or 36 hour goal, and end it when you want. The goal does not stop the fast. Correct its start time, start and stop a dry fast inside it, and record weight or a past fast on the day it happened. Delete a saved weight or a completed fast when the log is wrong. Home shows the open fast as a digital clock, an analog clock, or a stage ring, plus how many fasts you have finished, the recent average, the longest, and the streak. It also charts fasting length and weight for the recent window or the whole record, and a weight goal sits on that chart. The log has a month of days that contained a fast. The clock marks a general stage from the elapsed time: anabolic, catabolic, ketogenic, then deep ketogenic. A home-screen widget shows that elapsed time, and a dry fast while one is running, in the phone's Material colors and the same light, dark, or system choice as the app, and one alarm posts a notification when the next stage begins. The alarm is inexact, so the phone may deliver it a little late while idle. Settings can follow the phone theme or stay light or dark, and weight can be kilograms or pounds.

Elapsed time is the difference between two timestamps. Home and Today update once a second only while that screen is open and a fast is running. The widget clock runs in the launcher. The milestone alarm is the only scheduled wake, and it is cleared when the fast ends.

## Install with Obtainium

Add this repository as a GitHub source:

https://github.com/twm-dev1/fallow

Obtainium reads the GitHub releases. Each release attaches a signed `Fallow-<version>.apk`. Android will accept an update only when the package name, the signing certificate, and a higher `versionCode` all match.

## AppVerifier

Compare the installed app with these two lines. The second line is the SHA-256 fingerprint of the release signing certificate.

```
com.fallow.app
0D:6C:8C:96:9B:D5:AB:E8:D6:DB:46:67:02:60:4D:EE:05:8B:4A:9E:0D:6C:CB:2B:FA:93:27:6C:EA:FB:1E:4D
```

The same pair is in `appverifier.txt`. The private key stays on the machine that builds releases. It is not in this repository.

## Build

The Android SDK path belongs in `local.properties` (`sdk.dir=...`). The release keystore is `$HOME/.android/fallow-release.jks`, with the store password in `$HOME/.android/fallow-release.password`. When both files are present, `./gradlew :app:assembleRelease` signs the release APK with alias `fallow`.
