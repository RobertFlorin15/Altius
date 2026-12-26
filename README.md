# Altius

An Android app that pauses or blocks the apps you choose. Plan: [docs/PLAN.md](docs/PLAN.md).

## Requirements

- Android Studio 2026.2.3 or newer, or JDK 17+ with the Android SDK (platform 37.1)
- A phone with Android 13 or newer

## Run on your phone

1. On the phone, enable Developer options, then USB debugging. On Samsung, first turn off Auto Blocker (Settings → Security and privacy → Auto Blocker).
2. In Android Studio, open this folder and press **Run**.

From the command line:

```bash
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew installDebug
```

## Checks

```bash
./gradlew testDebugUnitTest lintDebug
```

## Layout

| Path | What |
|---|---|
| `app/src/main/kotlin/.../core/design` | Colors, type, dither art |
| `tools/make_launcher_icon.py` | Rebuilds the app icon from `logo/v1.webp` |
| `design/mockups` | Screen mockups |

## Privacy

No internet permission. Cloud backup is off. Data stays on the phone.

## Third-party

Inter font, SIL Open Font License 1.1 (`app/src/main/assets/licenses/inter_ofl.txt`).
