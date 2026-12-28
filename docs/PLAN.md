# Altius: plan v1 (26 December 2026)

## 1. What we are building

- **Part 1 (now):** an Android app that blocks or pauses the apps you choose.
- **Part 2 (later):** gym and routines. It starts only after part 1 is fully working (see the gate in §11).
- **Principles:** no account, no server, no internet permission. Data stays on the phone.
- **Language:** all files and all app text are in English.

## 2. Why Altius when others exist

The market is crowded. [Curbox](https://github.com/curbox-app/curbox-android) already does almost everything, for free. Altius makes sense because of:

1. One place for attention, gym and routines.
2. A link between them (idea for part 2): workouts or steps earn scroll minutes.
3. Its own calm design, with widgets.

## 3. Rivals

### Ascent (your screenshots + [store page](https://play.google.com/store/apps/details?id=com.ascent))

| Feature | What it does | In Altius |
|---|---|---|
| Pause screen | Close / Continue after 5 s | Yes |
| Full block | No "Continue" | Yes, **Block** mode per app |
| "How long do you need?" | 1–90 min | Yes: 1, 3, 5, 10, 15 or 30 min; asked again after leaving |
| Daily limits | Blocks after the limit | Yes |
| Statistics | Time, focus, intentions | Yes |
| Shortcuts | Kindle, Duolingo instead of Instagram | Yes (cheap to build) |
| Focus session | Full block with a timer | Version 1.1 |
| Schedules | E.g. 9–11 study | Version 1.1 |
| Intentions | "Why are you opening this?" | Maybe, optional |
| Reels/Shorts blocking | Blocks only part of an app | **No.** We block whole apps |
| Website blocking | Links in the browser | Later |
| Custom colors and messages | Themes | No (see §4) |
| Bookmarks, ads | Saved content, PushUp | No |

Ascent price on iOS: $2.99/month, $9.99/year, $17.99 lifetime ([App Store](https://apps.apple.com/us/app/ascent-screen-time-control/id6670786673)).

### Others

| App | What it does well | What we take |
|---|---|---|
| [one sec](https://one-sec.app/research/) | A delay before opening, studied scientifically | The delay |
| [ScreenZen](https://pausegadget.com/best-app-blockers/) | Free | Simplicity |
| [AppBlock](https://pausegadget.com/best-app-blockers/) | Strict mode | Strict mode |
| [Curbox](https://github.com/curbox-app/curbox-android) (GPL-3.0, Kotlin) | Offline; loosening a rule takes a day | Delay on loosening rules |
| [Mindful](https://github.com/akaMrNagar/Mindful) (GPL-2.0, Flutter + Kotlin) | Limits, bedtime, focus | Reference |

**License:** we copy no code from Curbox or Mindful unless Altius also becomes GPL.

## 4. What research says

[The one sec study (PNAS 2023)](https://www.pnas.org/doi/10.1073/pnas.2213114120): 280 people, 6 weeks, 57% fewer actual app opens. A separate experiment (N = 500) tested the parts:

| Part | Effect |
|---|---|
| Option to dismiss | Strongest |
| Time delay | Helps |
| Reflection message | No effect |

So: the **Close** button is big, **Continue** is small and delayed, and we spend no time on messages.

## 5. Style and screens

| Image | What we take | Where |
|---|---|---|
| `1.jpg` (Life Dots) | Dots = time | Heatmap, widget |
| `2.jpg` (Revenue) | Dot columns, day/week/month | Scroll chart |
| `3.jpg` (Increase) | Pixel mountain + shadow of the previous period | Recap ("altitude") |
| `concept1.jpg` (leap) | Release | Session finished |
| `concept2.jpg` (figure in a storm) | Calm in noise | Onboarding |
| `concept3.jpg` (blurred face) | Scrolling erases you | Limit reached |
| `intro_animation.jpg` (Swirl) | Dithered circle | Pause and intro animation |
| `another_animation.jpg` (Park) | Dither + large text | Onboarding |
| `recaps_animation.jpg` (Weiden Haus) | Newsprint dots | Weekly recap |

**Visual language (confirmed):** black, white, gray; dots, pixels, dither; Inter font; one accent (amber), only for limits and alerts.

The images in the folders belong to others. They are inspiration only; we generate the animations in code.

Mockups with sample numbers:

![Pause, home, recap](../design/mockups/screens.png)

![Rules, blocked, widgets](../design/mockups/widgets.png)

## 6. Logo and name

- `logo/v1.webp` everywhere, including the app icon (the "A" mark, no text). Fine details may disappear at small sizes; that is accepted.
- Other apps are already called "Altius" (fitness, health). On the Play Store the name should be something like "Altius Focus". It does not matter for personal use.

## 7. Stack (decided): Kotlin + Compose

| Criterion | Kotlin + Compose | Flutter |
|---|---|---|
| Blocking | Native | Still Kotlin, plus a bridge |
| Widgets | Jetpack Glance, official | `home_widget` package + Kotlin code |
| Health Connect (gym) | Google library | `health` package |
| Languages | 1 | 2 |

Your gym plan stays valid: Drift → Room, Riverpod → ViewModel + Flow, `fl_chart` → Canvas/Vico, `go_router` → Navigation Compose.

## 8. Widgets

Kotlin supports them. We use Android's own app widgets: each one is drawn as a single picture, so it can use Inter and the dots, with no extra library.

| Widget | Shows | Phase |
|---|---|---|
| Heatmap | Days under the limit | 4 |
| Used today | Minutes + last 7 days | 4 |
| Closed | Opens you stopped today | 4 |
| Focus | "30 min" button | 5 |

Limits: widgets have no animations. They are redrawn after every pause or block, each time you return to the home screen, and every 30 minutes.

## 9. Architecture (part 1)

| Piece | Role |
|---|---|
| `AccessibilityService` | Tells Altius which app just came to the front, instantly |
| Opaque full-screen Activity | Pause or Block, started by the service |
| `UsageStatsManager` | Time per app, for daily limits and statistics; needs "Usage access" |
| Room (SQLite) | Rules, attempts, sessions |
| App widgets (`RemoteViews`) | Widgets |

**Accessibility (decided).** The service sets `canRetrieveWindowContent="false"`: it gets the name of the app in front, not what is on the screen. Trade-off: Google asks for [narrower APIs when possible](https://support.google.com/googleplay/android-developer/answer/9888170), so a later Play Store review may reject it.

- Rule: the strictest one wins. Limit reached, focus or schedule → Block.
- One open = one `Attempt`, ending in Close, Continue, or leaving for another app (counts as closed). Second screens, links and notifications from the same app do not start a new one.
- "Continue" asks "How long?" (1, 3, 5, 10, 15 or 30 min). Leaving the app or locking the phone ends it, so every new visit is paused. When the time is up, the pause returns, also while the app is open.
- Daily limit per app, counted from Android's usage log. At the limit the app is blocked until midnight, even mid-session, even in Allow mode. Usage access is asked when the first limit is set.
- Never paused or blocked: home screen, phone, Settings, Altius.
- Data: `AppRule(package, mode: ALLOW|PAUSE|BLOCK, dailyLimitMin)`, `Attempt(id, package, at, mode, outcome, chosenMin)`. `DailyUsage(date, package, millis, limitMin)` keeps finished days for apps in Rules, because Android forgets its usage log after a few days. Later: `delaySec`.
- App list: launcher `<queries>`, without `QUERY_ALL_PACKAGES`.
- Packages: `core/`, `blocker/`, `rules/`, `usage/`, `stats/`, `widgets/`, `settings/`; later `focus/`, `gym/`, `health/`.
- `minSdk 33` (Android 13), so we can generate dither with AGSL shaders.

## 10. Distribution

| Route | Cost | For whom | What it takes |
|---|---|---|---|
| Install over cable (ADB) | 0 | You | Turn off Samsung [Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) |
| APK + [limited distribution account](https://developer.android.com/developer-verification/guides/limited-distribution) | 0 | Up to 50 devices | [Google verification goes global in 2027](https://developer.android.com/blog/posts/android-developer-verification-2027); friends allow [restricted settings](https://support.google.com/android/answer/12623953) |
| Google Play | $25 once | Anyone | [12 testers, 14 days](https://support.google.com/googleplay/android-developer/answer/14151465) + [Accessibility declaration and consent screen](https://support.google.com/googleplay/android-developer/answer/10964491) |

**Decided:** ADB for now. We write the consent screen from the start, so Play stays possible.

## 11. Phases

One phase per session (or several sessions for big phases), one commit per step, push when you allow it. Thresholds are proposals.

| Phase | Output | Done when |
|---|---|---|
| 0 (built 26 Dec) | Project skeleton, style, `v1` icon | The app starts on your phone |
| 1 (built 27 Dec) | Accessibility service; Allow/Pause/Block per app; log; consent screen | The screen appears under 0.5 s; 3 days without a crash |
| 2 (built 27 Dec) | "How long?" and daily limits | The pause returns on expiry; over the limit means Block |
| 3 (built 27 Dec) | Home: statistics, dots, heatmap | Within 5% of Digital Wellbeing |
| 4 (built 28 Dec) | Widgets: heatmap, used today, closed | They update after every stop |
| 5 (v1.1) | Focus, schedules, delay on loosening rules | Rules start on their own at the set time |
| 6 (v1.1) | Recap and animated intro | Looks like the mockup |

Version 1 = phases 0–4.

**Gate to part 2:** 14 days of daily use, the service never dies, battery under 2% per day. On 28 Dec you chose to start part 2 earlier; the gate still applies to version 1.

### Part 2: gym

| Stage | Output | Done when |
|---|---|---|
| 1 (built 28 Dec) | Gym tab, editable split, set logging, records, recovery body, backup and CSV | A real workout is logged without pen or notes |
| 2 | Health Connect: sleep, protein, body weight; write the workout | Numbers match Samsung Health and Lifesum |
| 3 | Heatmap layers, weekly streak, gym widget | The widget updates after each workout |
| 4 | Charts per exercise, plateau alert, weekly recap | Looks like the mockup |

Mockup with sample numbers:

![Gym screens](../design/mockups/gym.png)

## 12. Risks

| Risk | Answer |
|---|---|
| Samsung stops the service in the background | Battery "Unrestricted"; the app tells you if the service is off |
| [Android 17 Advanced Protection](https://thehackernews.com/2026/10/android-17-advanced-protection-locks.html) blocks the service | With that mode on, Altius does not work |
| Some banking apps refuse to run with accessibility services | We test with your bank in phase 1 |
| Video or sound keeps playing behind | Opaque screen; we test TikTok and YouTube in phase 1 |
| You turn the service off yourself | The app warns you; loosening a rule waits 24 h (v1.1) |
| Data about which apps you use | Stays on the phone; no internet permission |

## 13. Notes for part 2 (from your prompt)

- The data model is good and moves to Room.
- Monochrome like part 1, with no emerald or cyan accent. The split is editable. No old history is imported.
- Recovery is an estimate from sets and effort: about two days after four hard sets, three at most ([Morán-Navarro et al., 2017](https://pubmed.ncbi.nlm.nih.gov/28965198/) found sets to failure slow recovery).
- A workout keeps its own exercises, so changing the split or swapping an exercise leaves history alone.
- `streakFreezeWeeks` deserves its own table.
- Samsung Health and Lifesum stay the sources; Altius only reads from Health Connect and writes the workout.

## 14. Decisions

| Decision | Status |
|---|---|
| Stack: Kotlin + Compose | Decided |
| Distribution: ADB, personal | Decided |
| Blocking: whole apps (Allow, Pause, Block) | Decided |
| Widgets in version 1 | Decided |
| Style: dots and pixels, monochrome | Decided |
| Logo: `v1` everywhere | Decided |
| Files and app in English | Decided |
| Detection: `AccessibilityService` | Decided |
| Application id: `io.github.robertflorin15.altius` | Decided (permanent once on Play) |
