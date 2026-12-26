# Altius: plan v0 (26 decembrie 2026)

## 1. Ce facem

- **Partea 1 (acum):** aplicație Android care oprește deschiderea din obișnuință a video-urilor scurte.
- **Partea 2 (mai târziu):** sală și rutine. Începe doar după ce partea 1 e complet funcțională (vezi poarta din §10).
- **Principii:** fără cont, fără server, fără permisiunea de internet. Datele stau pe telefon.

## 2. De ce Altius, dacă există deja altele

Piața e plină. [Curbox](https://github.com/curbox-app/curbox-android) face deja aproape tot, gratis. Altius are sens prin:

1. Un singur loc pentru atenție, sală și rutine.
2. Legătura dintre ele (idee pentru partea 2): antrenamentul sau pașii îți dau minute de scroll.
3. Design propriu, calm.

## 3. Rivali

### Ascent (capturile tale + [pagina din magazin](https://play.google.com/store/apps/details?id=com.ascent))

| Funcție | Ce face | În Altius |
|---|---|---|
| Ecran de pauză | Închide / Continuă după 5 s | Da |
| „De cât timp ai nevoie?” | 1–90 min | Da, apoi pauza revine |
| Limite zilnice | Blochează după limită | Da |
| Statistici | Timp, focus, intenții | Da |
| Blocare Reels/Shorts | Restul aplicației merge | Da |
| Comenzi rapide | Kindle, Duolingo în loc de Instagram | Da (cost mic) |
| Sesiune de concentrare | Blocare totală, cu cronometru | Versiunea 1.1 |
| Programări | Ex. 9–11 studiu | Versiunea 1.1 |
| Intenții | „De ce deschizi?” | Poate, opțional |
| Blocare site-uri | Linkuri în browser | Mai târziu |
| Personalizare culori și mesaje | Teme | Nu (vezi §4) |
| Semne de carte, reclame | Conținut salvat, PushUp | Nu |

Preț Ascent pe iOS: 2,99 $/lună, 9,99 $/an, 17,99 $ pe viață ([App Store](https://apps.apple.com/us/app/ascent-screen-time-control/id6670786673)).

### Alții

| Aplicație | Ce are bun | De luat |
|---|---|---|
| [one sec](https://one-sec.app/research/) | Pauză cu întârziere, studiată științific | Întârzierea |
| [ScreenZen](https://pausegadget.com/best-app-blockers/) | Gratis | Simplitatea |
| [AppBlock](https://pausegadget.com/best-app-blockers/) | Mod strict | Mod strict |
| [BlockR](https://dev.to/bellum_studio/how-android-instagram-reels-youtube-shorts-blockers-work-under-the-hood-2026-engineering--1lb9) | Lasă un Reel primit în DM, oprește la următorul | Exact asta |
| [Curbox](https://github.com/curbox-app/curbox-android) (GPL-3.0, Kotlin) | Offline; slăbirea unei reguli așteaptă o zi | Întârzierea la slăbit reguli |
| [Mindful](https://github.com/akaMrNagar/Mindful) (GPL-2.0, Flutter + Kotlin) | Limite, somn, focus | Referință |

**Licență:** nu copiem cod din Curbox sau Mindful, decât dacă Altius devine și el GPL.

## 4. Ce spune cercetarea

[Studiul one sec (PNAS 2023)](https://www.pnas.org/doi/10.1073/pnas.2213114120): 280 de oameni, 6 săptămâni, deschideri reale cu 57% mai puține. Un experiment separat (N = 500) a testat piesele:

| Piesă | Efect |
|---|---|
| Opțiunea de a renunța | Cel mai mare |
| Întârzierea | Ajută |
| Mesajul de reflecție | Fără efect |

De aici: butonul **Închide** e mare, **Continuă** e mic și întârziat, iar pe mesaje nu pierdem timp.

## 5. Ideile tale de UI

| Imagine | Ce luăm | Unde |
|---|---|---|
| `1.jpg` (Life Dots) | Puncte = timp | Heatmap, widget |
| `2.jpg` (Revenue) | Coloane de puncte, Zi/Săpt./Lună | Grafic de scroll |
| `3.jpg` (Increase) | Munte de pixeli + umbra perioadei trecute | Recap („altitudine”) |
| `concept1.jpg` (saltul) | Eliberare | Sesiune terminată |
| `concept2.jpg` (silueta în furtună) | Calm în zgomot | Onboarding |
| `concept3.jpg` (chip în mișcare) | Scroll-ul te șterge | Limită atinsă |
| `intro_animation.jpg` (Swirl) | Dither în cerc | Animația de pauză și intro |
| `another_animation.jpg` (Park) | Dither + text mare | Onboarding |
| `recaps_animation.jpg` (Weiden Haus) | Puncte tip ziar | Recap săptămânal |

**Limbajul vizual:** negru, alb, gri; puncte, pixeli, dither; fontul Inter; un singur accent (chihlimbar), doar pentru limite și alerte.

Imaginile din foldere sunt ale altora. Le folosim ca inspirație; animațiile le generăm din cod.

Mockup cu numere de exemplu:

![Mockup](../design/mockups/screens.png)

## 6. Logo și nume

- `logo/v1.webp` e elegant și unic. Vârful spune „mai sus”.
- Vârfurile și bara sunt prea subțiri: la 48 px dispar.
- Propunere: `v1` rămâne logo mare; iconul folosește [varianta groasă](../design/icon/altius-icon.svg).

![Comparație](../design/icon/compare.png)

- Există deja aplicații numite „Altius” (fitness, sănătate). Pentru Play Store ar trebui un nume ca „Altius Focus”. Pentru tine nu contează.

## 7. Stack

| Criteriu | Kotlin + Compose | Flutter |
|---|---|---|
| Blocare (serviciu, ecran peste aplicații) | Nativ | Tot Kotlin, plus o punte |
| Ecran de pauză instant | Da | Trebuie scris nativ oricum, sau pornit motorul Flutter |
| Health Connect și widget (sala) | Bibliotecile Google | Pachete `health`, `home_widget` |
| iOS mai târziu | Rescrii | Păstrezi UI; blocarea se rescrie în Swift |
| Limbaje | 1 | 2 (Mindful: 65% Dart, 35% Kotlin) |

**Recomandare: Kotlin + Compose.** Planul tău de sală rămâne valabil, cu echivalentele: Drift → Room, Riverpod → ViewModel + Flow, `fl_chart` → Canvas/Vico, `go_router` → Navigation Compose.

Calculatorul tău are deja Android Studio, SDK până la 37 și Flutter 3.44.8, deci ambele variante sunt posibile.

## 8. Arhitectură (partea 1)

| Piesă | Rol |
|---|---|
| `AccessibilityService` | Vede ce aplicație e în față și dacă ești în Reels/Shorts |
| Fereastră `TYPE_ACCESSIBILITY_OVERLAY` | Ecranul de pauză, fără permisiunea „peste alte aplicații” |
| `UsageStatsManager` | Timp pe aplicație (permisiunea „Acces la utilizare”) |
| Room (SQLite) | Reguli, încercări, sesiuni |
| Glance | Widget cu heatmap (mai târziu) |

- Pachete: `core/`, `blocker/`, `stats/`, `focus/`, `settings/`; mai târziu `gym/`, `health/`.
- Date: `AppRule(package, pauseOn, delaySec, dailyLimitMin, blockShorts)`, `Attempt(id, package, at, outcome, chosenMin)`, `DailyUsage(date, package, minutes)`.
- `minSdk 33` (Android 13), ca să putem genera dither cu shadere AGSL.

## 9. Distribuție

| Cale | Cost | Pentru cine | Ce trebuie |
|---|---|---|---|
| Instalare prin cablu (ADB) | 0 | Tu | Oprești [Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) pe Samsung |
| APK + [cont de distribuție limitată](https://developer.android.com/developer-verification/guides/limited-distribution) | 0 | Până la 50 de dispozitive | [Verificarea Google devine globală în 2027](https://developer.android.com/blog/posts/android-developer-verification-2027); prietenii permit [setările restricționate](https://support.google.com/android/answer/12623953) |
| Google Play | 25 $ o dată | Oricine | [12 testeri, 14 zile](https://support.google.com/googleplay/android-developer/answer/14151465) + [declarație și consimțământ Accessibility](https://support.google.com/googleplay/android-developer/answer/10964491) |

**Recomandare:** ADB acum. Scriem ecranul de consimțământ de la început, ca Play să rămână posibil.

## 10. Plan pe faze

O fază pe sesiune (sau mai multe sesiuni pentru fazele mari), commit local, tu verifici și dai push. Pragurile sunt propuneri.

| Faza | Ce iese | Gata când |
|---|---|---|
| 0 | Schelet, culori, icon | Aplicația pornește pe telefonul tău |
| 1 | Pauză pentru aplicațiile alese; Închide/Continuă; jurnal; ecran de consimțământ | Apare sub 0,5 s; 3 zile fără crash |
| 2 | „Cât timp?” și limite zilnice | Pauza revine când expiră timpul |
| 3 | Acasă: statistici, puncte, heatmap | Diferență sub 5% față de Digital Wellbeing |
| 4 | Blocare Reels/Shorts; DM-urile rămân | Merge pe versiunile curente de IG și YT |
| 5 | Programări, focus, întârziere la slăbit reguli | Regulile pornesc singure la ora setată |
| 6 | Recap, intro dither, widget | Arată ca mockup-ul |

**Poarta spre partea 2:** 14 zile de folosit zilnic, serviciul nu moare, baterie sub 2% pe zi.

## 11. Riscuri

| Risc | Răspuns |
|---|---|
| Samsung oprește serviciul în fundal | Baterie „Nerestricționată”; aplicația te anunță dacă e oprită |
| Instagram sau YouTube își schimbă ecranele | Blocarea Reels/Shorts se strică; o reparăm |
| [Android 17 Advanced Protection](https://thehackernews.com/2026/10/android-17-advanced-protection-locks.html) taie accesul | Cu acel mod pornit, Altius nu merge |
| Unele aplicații bancare refuză serviciile de accesibilitate | Testăm cu banca ta în faza 1 |
| Ocolești singur regula | Slăbirea unei reguli așteaptă 24 h |
| Aplicația citește ecranul (acces sensibil) | Ascultă doar aplicațiile alese; fără internet; nu salvează text de pe ecran |

## 12. Note pentru partea 2 (din promptul tău)

- Modelul de date e bun și se mută în Room.
- `streakFreezeWeeks` merită tabel separat.
- Samsung Health și Lifesum rămân sursele; Altius doar citește din Health Connect și scrie antrenamentul.

## 13. Decizii deschise

| Decizie | Recomandare |
|---|---|
| Stack | Kotlin + Compose |
| Distribuție | ADB, personal |
| Versiunea 1 | Fazele 0–4; restul în 1.1 |
| Stil | Monocrom, chihlimbar doar la alerte |
| Logo | `v1` mare, icon gros |
