<p align="center">
  <img src="assets/icon.png" alt="Altius logo" width="96" />
</p>

<h1 align="center">Altius</h1>

**Altius** (*Latin: higher*) is an offline **Android** app for two habits: scrolling less and lifting more. Built with **Kotlin** and **Jetpack Compose**: it pauses or blocks the apps you open out of habit, shows where your time goes, and logs your workouts.

![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Platform](https://img.shields.io/badge/Platform-Android%2013%2B-3DDC84?logo=android&logoColor=white)
![Internet](https://img.shields.io/badge/Internet%20permission-none-1A1A1A)

<p align="center">
  <img src="assets/screenshots/hero.png" alt="Pause, How long, limit reached and Today screens" width="100%" />
</p>

## Screenshots

| Rules: one mode per app | Blocked app | Home screen widgets |
| :---: | :---: | :---: |
| <img src="assets/screenshots/rules.png" alt="Rules screen" width="260" /> | <img src="assets/screenshots/blocked.png" alt="Block screen" width="260" /> | <img src="assets/screenshots/widgets.png" alt="Under limit, Used today and Closed widgets" width="260" /> |

| Gym: today's workout | Logging a set | Recovery |
| :---: | :---: | :---: |
| <img src="assets/screenshots/gym.png" alt="Gym screen" width="260" /> | <img src="assets/screenshots/workout.png" alt="Set logging screen with a record" width="260" /> | <img src="assets/screenshots/recovery.png" alt="Body in dots, muscles by recovery" width="260" /> |

> Screenshots from the Android emulator (Pixel 9) with Altius `0.6.0`. Times, weights and counts are examples.

## Features

### Less scrolling

- **One mode per app:** **Allow**, **Pause** or **Block**. Whole apps, never parts of them.
- **Pause screen:** today's opens, a big **Close** button, and a **Continue** that unlocks after 5 seconds.
- **"How long?":** pick 1, 3, 5, 10, 15 or 30 minutes. Leave the app or lock the phone and it ends: every new visit is paused. When the time is up, the pause comes back, even while the app is open.
- **Daily limits:** counted from Android's own usage log. At the limit the app is blocked until midnight, mid-session and even in Allow mode.
- **Hard to slip around:** second screens, links and notifications are covered too. Screen-off time does not count toward a daily limit.
- **Always a way out:** the home screen, phone, Settings and Altius itself are never paused or blocked.

### Where the time goes

- **Today:** minutes used on the apps in Rules, the daily average, and the last 14 days in dots.
- **12 weeks:** one square per day; brighter is further under your limits.
- **Widgets:** **Under limit**, **Used today** and **Closed** on the home screen.
- **History that stays:** finished days are saved on the phone, because Android forgets its usage log after a few days.

### Gym

- **Your split:** pick what to train on each day. Start from Push / Pull / Legs or build your own.
- **Fast logging:** the sets of last time are filled in. Change only what changed, with −2.5 / +2.5 kg and −1 / +1 rep, or type it.
- **Progression:** when every set reached the top of the rep range, Altius suggests more weight.
- **Records:** weight, reps, estimated 1RM and volume.
- **Today only:** swap an exercise without changing the split. Joint discomfort and form checks come back as a reminder next time.
- **Recovery:** front and back of a body drawn in dots, per day. An estimate from your sets and effort, not a measurement ([study](https://pubmed.ncbi.nlm.nih.gov/28965198/)).
- **49 exercises** built in, plus your own.

### Yours

- **Private:** no internet permission, no account, no cloud backup.
- **Backup:** export everything to a JSON file and import it again, or export workouts as CSV. The files are not encrypted, so keep them somewhere safe.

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
   UsageReader            Room database ◀──────── Today, Gym and Rules screens
   (time per app)     rules · attempts · days · workouts
        │                       │
        └───────────▶ Home screen widgets ◀─────────┘
```

`BlockGate`, the statistics, the records and the recovery estimate have no Android dependencies, so their behavior is unit tested.

| Package in `app/src/main/kotlin/.../altius` | What it does |
| :--- | :--- |
| `blocker/` | Accessibility service, gate, limits, pause and block screens |
| `rules/` | Rules screen, daily limits, adding apps |
| `stats/` | Today screen, dot chart and heatmap |
| `widgets/` | The three home screen widgets |
| `gym/` | Split, set logging, records, recovery, backup |
| `usage/` | Time per app, from Android's usage log |
| `core/data`, `core/design` | Room database; colors, Inter type, dithered ring |

| Access | Why | Asked |
| :--- | :--- | :--- |
| Accessibility | Learns which app opened. It cannot read the screen (`canRetrieveWindowContent="false"`). | On first run |
| Usage access | Time per app, for daily limits and statistics. | With the first limit |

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
6. Widgets: hold an empty spot on the home screen → **Widgets** → **Altius**.
7. Gym: open the **Gym** tab and pick a split.

## Testing

```bash
./gradlew testDebugUnitTest lintDebug
```

67 unit tests cover the gate, daily limits, usage counting, statistics, widgets, records, recovery and backups.

## Roadmap

Health Connect (sleep, protein and body weight next to the workout), a training heatmap with a weekly streak, charts per exercise, focus sessions and schedules, and a weekly recap.

## License

No license yet. The [Inter](https://rsms.me/inter/) font ships under the [SIL Open Font License 1.1](app/src/main/assets/licenses/inter_ofl.txt).

## Trademarks & Disclaimer

Altius is an independent project. It is not affiliated with, sponsored by, or endorsed by Google, Samsung, or the apps it can pause. Android, YouTube, Chrome and Google Photos are trademarks of Google LLC. Altius takes ideas from apps like Ascent and one sec, but none of their code or art.
