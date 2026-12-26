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

## Turn it on

1. Open Altius and tap **Turn on**. Read the screen and agree.
2. In Settings, open **Installed apps → Altius** and switch it on.
3. If you installed an APK file and Android says the setting is restricted: Altius app info → ⋮ → **Allow restricted settings**.
4. On Samsung: Altius app info → Battery → **Unrestricted**, so the system keeps the service running.

Then add apps in **Rules** and pick **Pause** or **Block**. Tap an app's row to set a daily limit; Altius then asks for **Usage access**.

## Checks

```bash
./gradlew testDebugUnitTest lintDebug
```

## Layout

| Path (in `app/src/main/kotlin/.../altius`) | What |
|---|---|
| `blocker/` | Accessibility service, pause and block screen, consent screen |
| `blocker/BlockGate.kt` | When to stop an app and how each open ended (unit tested) |
| `usage/` | Time per app today, from Android's usage log (unit tested) |
| `rules/`, `stats/` | Rules and Today screens |
| `core/data`, `core/design` | Room database, colors, type, dither art |

Also: `tools/make_launcher_icon.py` rebuilds the icon from `logo/v1.webp`; `design/mockups` holds the screen mockups; `app/schemas` holds database schemas for migrations.

## Privacy

The Accessibility service only learns which app opens; it cannot read the screen. Usage access, if you turn it on, gives time per app for daily limits. No internet permission. Cloud backup is off. Data stays on the phone.

## Third-party

Inter font, SIL Open Font License 1.1 (`app/src/main/assets/licenses/inter_ofl.txt`).
