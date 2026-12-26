<p align="center">
  <img src="assets/icon.png" alt="Altius logo" width="96" />
</p>

<h1 align="center">Altius</h1>

**Altius** (*Latin: higher*) is an offline **Android** app that pauses or blocks the apps you open out of habit. Built with **Kotlin** and **Jetpack Compose**: one mode per app, a short pause before you get in, and a daily limit when a pause is not enough.

![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Platform](https://img.shields.io/badge/Platform-Android%2013%2B-3DDC84?logo=android&logoColor=white)
![Internet](https://img.shields.io/badge/Internet%20permission-none-1A1A1A)

<p align="center">
  <img src="assets/screenshots/hero.png" alt="Pause, How long, limit reached and Today screens" width="100%" />
</p>

## Screenshots

| Rules: one mode per app | Blocked app |
| :---: | :---: |
| <img src="assets/screenshots/rules.png" alt="Rules screen" width="280" /> | <img src="assets/screenshots/blocked.png" alt="Block screen" width="280" /> |

> Screenshots from the Android emulator (Pixel 9) with Altius `0.3.0`. Times and counts are examples.

## Features

- **One mode per app:** **Allow**, **Pause** or **Block**. Whole apps, never parts of them.
- **Pause screen:** today's opens, a big **Close** button, and a **Continue** that unlocks after 5 seconds.
- **"How long?":** pick 1, 3, 5, 10, 15 or 30 minutes. Leave the app or lock the phone and it ends: every new visit is paused. When the time is up, the pause comes back, even while the app is open.
- **Daily limits:** counted from Android's own usage log. At the limit the app is blocked until midnight, mid-session and even in Allow mode.
- **Hard to slip around:** second screens, links and notifications are covered too. Screen-off time does not count toward a daily limit.
- **Always a way out:** the home screen, phone, Settings and Altius itself are never paused or blocked.
- **Today:** how often you opened a ruled app, and how often you closed it.
- **Private:** no internet permission, no account, no cloud backup.

A [study of the one sec app](https://www.pnas.org/doi/10.1073/pnas.2213114120) (PNAS 2023) tested the parts of a pause: the option to dismiss mattered most, the delay helped, and a reflection message did nothing. So Close is the big button, Continue waits, and there are no motivational messages.

## Measured

Time Android takes to draw the pause screen once Altius asks for it (`Displayed` in logcat):

| Device | Result |
| :--- | ---: |
| Emulator (Pixel 9), median of 8 cold opens of YouTube | **115 ms** (93–135) |
| Galaxy S24, Android 17, 6 opens in normal use | 106–429 ms |

## Architecture

```text
 window changes           stop this app?          cover it
AppWatchService ────────▶ BlockGate ────────────▶ BlockerActivity
 (AccessibilityService)    (plain Kotlin)          pause · how long · block
        │                       │
        ▼                       ▼
   UsageReader            Room database ◀──────── Rules and Today screens
   (time per app today)    rules · attempts
```

`BlockGate` has no Android dependencies, so its behavior is unit tested.

| Package in `app/src/main/kotlin/.../altius` | What it does |
| :--- | :--- |
| `blocker/` | Accessibility service, gate, limits, pause and block screens |
| `rules/` | Rules screen, daily limits, adding apps |
| `stats/` | Today screen |
| `usage/` | Time per app, from Android's usage log |
| `core/data`, `core/design` | Room database; colors, Inter type, dithered ring |

| Access | Why | Asked |
| :--- | :--- | :--- |
| Accessibility | Learns which app opened. It cannot read the screen (`canRetrieveWindowContent="false"`). | On first run |
| Usage access | Time per app, only for daily limits. | With the first limit |

Full plan and decisions: [docs/PLAN.md](docs/PLAN.md). Schemas in `app/schemas` let new versions keep your data.

## Building & Running

You need Android Studio 2026.2.3 or newer (or JDK 17+ with Android SDK platform 37.1) and a phone with Android 13 or newer, with USB debugging on. On Samsung, first turn off Auto Blocker (Settings → Security and privacy).

```bash
export ANDROID_HOME="$HOME/Android/Sdk"

# Install on the connected phone
./gradlew installDebug

# Or only build the APK (app/build/outputs/apk/debug)
./gradlew assembleDebug
```

## Turning It On

1. Open Altius, tap **Turn on**, read the screen and agree.
2. In Settings, open **Installed apps → Altius** and switch it on.
3. Installed from an APK file and Android says the setting is restricted? Altius app info → ⋮ → **Allow restricted settings**.
4. On Samsung: Altius app info → Battery → **Unrestricted**, so the system keeps it running.
5. Add apps in **Rules**. Tap an app's row to set a daily limit; Altius then asks for **Usage access**.

## Testing

```bash
./gradlew testDebugUnitTest lintDebug
```

29 unit tests cover the gate, daily limits, usage counting and the dithered ring.

## Roadmap

Statistics per app (dot charts and a heatmap), home screen widgets, focus sessions and schedules, a weekly recap, and later gym tracking.

## License

No license yet. The [Inter](https://rsms.me/inter/) font ships under the [SIL Open Font License 1.1](app/src/main/assets/licenses/inter_ofl.txt).

## Trademarks & Disclaimer

Altius is an independent project. It is not affiliated with, sponsored by, or endorsed by Google, Samsung, or the apps it can pause. Android, YouTube, Chrome and Google Photos are trademarks of Google LLC. Altius takes ideas from apps like Ascent and one sec, but none of their code or art.
