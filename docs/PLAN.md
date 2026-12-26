# Altius: plan v1 (26 decembrie 2026)

## 1. Ce facem

- **Partea 1 (acum):** aplicație Android care blochează sau pune pe pauză aplicațiile alese.
- **Partea 2 (mai târziu):** sală și rutine. Începe doar după ce partea 1 e complet funcțională (vezi poarta din §11).
- **Principii:** fără cont, fără server, fără permisiunea de internet. Datele stau pe telefon.

## 2. De ce Altius, dacă există deja altele

Piața e plină. [Curbox](https://github.com/curbox-app/curbox-android) face deja aproape tot, gratis. Altius are sens prin:

1. Un singur loc pentru atenție, sală și rutine.
2. Legătura dintre ele (idee pentru partea 2): antrenamentul sau pașii îți dau minute de scroll.
3. Design propriu, calm, cu widgeturi.

## 3. Rivali

### Ascent (capturile tale + [pagina din magazin](https://play.google.com/store/apps/details?id=com.ascent))

| Funcție | Ce face | În Altius |
|---|---|---|
| Ecran de pauză | Închide / Continuă după 5 s | Da |
| Blocare completă | Fără „Continuă” | Da, mod **Blocat** pe aplicație |
| „De cât timp ai nevoie?” | 1–90 min | Da, apoi pauza revine |
| Limite zilnice | Blochează după limită | Da |
| Statistici | Timp, focus, intenții | Da |
| Comenzi rapide | Kindle, Duolingo în loc de Instagram | Da (cost mic) |
| Sesiune de concentrare | Blocare totală, cu cronometru | Versiunea 1.1 |
| Programări | Ex. 9–11 studiu | Versiunea 1.1 |
| Intenții | „De ce deschizi?” | Poate, opțional |
| Blocare Reels/Shorts | Blochează doar o parte din aplicație | **Nu.** Blocăm aplicații întregi |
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

## 5. Stil și ecrane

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

**Limbajul vizual (confirmat):** negru, alb, gri; puncte, pixeli, dither; fontul Inter; un singur accent (chihlimbar), doar pentru limite și alerte.

Imaginile din foldere sunt ale altora. Le folosim ca inspirație; animațiile le generăm din cod.

Mockup-uri cu numere de exemplu:

![Pauză, acasă, recap](../design/mockups/screens.png)

![Reguli, blocat, widgeturi](../design/mockups/widgets.png)

## 6. Logo și nume

- `logo/v1.webp` peste tot, inclusiv ca icon (semnul „A”, fără text). Detaliile fine pot dispărea la mărime mică; e în regulă.
- Există deja aplicații numite „Altius” (fitness, sănătate). Pentru Play Store ar trebui un nume ca „Altius Focus”. Pentru tine nu contează.

## 7. Stack (decis): Kotlin + Compose

| Criteriu | Kotlin + Compose | Flutter |
|---|---|---|
| Blocare | Nativ | Tot Kotlin, plus o punte |
| Widgeturi | Jetpack Glance, oficial | Pachet `home_widget` + cod Kotlin |
| Health Connect (sala) | Biblioteca Google | Pachet `health` |
| Limbaje | 1 | 2 |

Planul tău de sală rămâne valabil: Drift → Room, Riverpod → ViewModel + Flow, `fl_chart` → Canvas/Vico, `go_router` → Navigation Compose.

## 8. Widgeturi

Da, Kotlin permite. Folosim [Jetpack Glance](https://developer.android.com/develop/ui/compose/glance) (versiunea stabilă [1.2.0](https://developer.android.com/jetpack/androidx/releases/glance)).

| Widget | Arată | Faza |
|---|---|---|
| Heatmap | Zilele sub limită | 4 |
| Scroll azi | Minute + ultimele 7 zile | 4 |
| Închise | Câte deschideri ai oprit azi | 4 |
| Focus | Buton „30 min” | 5 |

Limite: un widget [nu e un ecran Compose obișnuit](https://developer.android.com/develop/ui/compose/glance/create-app-widget). Punctele le desenăm ca imagine, fără animații. Widgetul se actualizează când aplicația îi trimite date noi.

## 9. Arhitectură (partea 1)

| Piesă | Rol |
|---|---|
| Serviciu permanent (`specialUse`) | La ~0,5 s verifică ce aplicație e în față, doar cu ecranul pornit |
| `UsageStatsManager` | Aplicația din față și timpul pe aplicație (permisiunea „Acces la utilizare”) |
| Ecran opac pe tot display-ul (Activity) | Pauză sau Blocat; permisiunea „Afișare peste alte aplicații” îl lasă să pornească |
| Room (SQLite) | Reguli, încercări, sesiuni |
| Glance | Widgeturi |

**Fără Accesibilitate.** Google cere [API-uri mai restrânse când se poate](https://support.google.com/googleplay/android-developer/answer/9888170), iar pentru aplicații întregi se poate ([exemplu de implementare](https://dev.to/rexa/how-to-block-apps-on-android-without-an-accessibilityservice-5gog)). Altius nu poate citi ecranul. Prețul: ecranul apare în cel mult ~1 s, nu instant, și există o notificare permanentă.

- Regulă: câștigă cea mai strictă. Limită atinsă, focus sau programare → Blocat.
- Date: `AppRule(package, mode: FREE|PAUSE|BLOCK, delaySec, dailyLimitMin)`, `Attempt(id, package, at, outcome, chosenMin)`, `DailyUsage(date, package, minutes)`.
- Lista de aplicații: `<queries>` pe launcher, fără `QUERY_ALL_PACKAGES`.
- Pachete: `core/`, `blocker/`, `stats/`, `widgets/`, `settings/`; mai târziu `focus/`, `gym/`, `health/`.
- `minSdk 33` (Android 13), ca să putem genera dither cu shadere AGSL.

## 10. Distribuție

| Cale | Cost | Pentru cine | Ce trebuie |
|---|---|---|---|
| Instalare prin cablu (ADB) | 0 | Tu | Oprești [Auto Blocker](https://www.samsung.com/us/support/answer/ANS10003636/) pe Samsung |
| APK + [cont de distribuție limitată](https://developer.android.com/developer-verification/guides/limited-distribution) | 0 | Până la 50 de dispozitive | [Verificarea Google devine globală în 2027](https://developer.android.com/blog/posts/android-developer-verification-2027); prietenii permit [setările restricționate](https://support.google.com/android/answer/12623953) |
| Google Play | 25 $ o dată | Oricine | [12 testeri, 14 zile](https://support.google.com/googleplay/android-developer/answer/14151465) + justificare pentru serviciul permanent |

**Decis:** ADB acum. Scriem ecranul de consimțământ de la început, ca Play să rămână posibil.

## 11. Plan pe faze

O fază pe sesiune (sau mai multe sesiuni pentru fazele mari), commit local, tu verifici și dai push. Pragurile sunt propuneri.

| Faza | Ce iese | Gata când |
|---|---|---|
| 0 | Schelet, stil, icon `v1` | Aplicația pornește pe telefonul tău |
| 1 | Liber/Pauză/Blocat pe aplicație; jurnal; ecran de consimțământ | Ecranul apare sub 1 s; 3 zile fără crash |
| 2 | „Cât timp?” și limite zilnice | Pauza revine la expirare; peste limită e Blocat |
| 3 | Acasă: statistici, puncte, heatmap | Diferență sub 5% față de Digital Wellbeing |
| 4 | Widgeturi: heatmap, scroll azi, închise | Se actualizează după fiecare oprire |
| 5 (v1.1) | Focus, programări, întârziere la slăbit reguli | Regulile pornesc singure la ora setată |
| 6 (v1.1) | Recap și intro animat | Arată ca mockup-ul |

Versiunea 1 = fazele 0–4.

**Poarta spre partea 2:** 14 zile de folosit zilnic, serviciul nu moare, baterie sub 2% pe zi.

## 12. Riscuri

| Risc | Răspuns |
|---|---|
| Samsung oprește serviciul în fundal | Baterie „Nerestricționată”; aplicația te anunță dacă e oprit |
| Aplicația se vede o clipă înainte de pauză | Dacă deranjează, trecem pe `AccessibilityService` |
| Video sau sunet continuă în spate | Ecran opac; testăm TikTok și YouTube în faza 1 |
| Îți scoți singur permisiunile | Aplicația te avertizează; slăbirea unei reguli așteaptă 24 h (v1.1) |
| Date despre ce aplicații folosești | Rămân pe telefon; fără permisiunea de internet |

## 13. Note pentru partea 2 (din promptul tău)

- Modelul de date e bun și se mută în Room.
- `streakFreezeWeeks` merită tabel separat.
- Samsung Health și Lifesum rămân sursele; Altius doar citește din Health Connect și scrie antrenamentul.

## 14. Decizii

| Decizie | Stare |
|---|---|
| Stack: Kotlin + Compose | Decis |
| Distribuție: ADB, personal | Decis |
| Blocare: aplicații întregi (Liber, Pauză, Blocat) | Decis |
| Widgeturi în versiunea 1 | Decis |
| Stil: puncte și pixeli, monocrom | Decis |
| Logo: `v1` peste tot | Decis |
| Detectare fără Accesibilitate | Recomandat; spune dacă vrei altfel |
