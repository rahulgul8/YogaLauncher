# Brief 28: one Shorts count across apps, and the drawn flame in the pill (TODO N5 + N6)

Android, Kotlin, Compose. Package `in.tuwi.yogaphone`; sources in `app/src/main/java/in/tuwi/yogaphone/`. ADR number: **0017**. Write `docs/adr/0017-shorts-count.md` (copy the shape of the newest ADR in docs/adr).

## What the user sees
- A single count of short videos **watched today**, across YouTube Shorts, Instagram Reels and WhatsApp Status, including the browser surfaces. It continues across apps: 6 Shorts on YouTube, then Reels on Instagram counts on from 7. It resets at local midnight, like `GuardDaily`.
- The live pill (guard) shows it while a short-video surface is on screen and playing (a pass, an allowance, or a planned break let it through): `▲ 14 Shorts today · ₹42 burning`. The ▲ is the flame drawable described below, not text; the money part stays exactly as today's text minus the emoji. With the GENTLE style: `14 Shorts today · ₹42 of time past your limit`.
- Tapping the pill opens Yoga's Usage screen on a new "Shorts today" section. Copy how the pill already sets `pillAction` and starts `MainActivity` with an action (`YogaGuardService.kt` around lines 320–330, `ACTION_TIME_UP`): add `MainActivity.ACTION_SHORTS_TODAY`, which navigates to the usage details screen and scrolls to the section.
- The **"Shorts today"** section (usage details, `ui/UsageDashboardScreen.kt` or the details view from L-F4) shows the total, a row per app (YouTube, Instagram, WhatsApp Status, Browser) with its count, and the count by hour as a small bar row (copy the hourly chart in `ui/UsageChart.kt`). Plus one line: "Resisted N times today" from `GuardDaily.resisted` and `blocks`.

## How to count
- A video counts when a short-video surface is detected **and** guard lets it play (no block action that tick).
- A **new** video: on each `TYPE_VIEW_SCROLLED` or `TYPE_WINDOW_CONTENT_CHANGED` while on the surface, take a cheap fingerprint of the current item: the text of the first few `TextView` nodes under the pager (channel or author name plus caption), using the existing `NodeView` abstraction in `guard/ShortsDetector.kt`. When the fingerprint changes and is non-empty, and at least 1.5 s have passed since the last count on that surface, count one. The first video on entering a surface counts once.
- Make the counting a pure class, `guard/ShortsCounter.kt`, which takes `(surface, fingerprint, nowMillis, date)` and holds the state, like `ShortsGate` does (`guard/ShortsGate.kt`). Put the counts on `GuardDaily` as `watched: Map<GuardSurface, Int>` plus `watchedByHour: Map<Int, Int>`, persisted the way `blocks` is (`saveDailyIfChanged`, `canonical`, `mergeGuardDaily` in `guard/GuardModels.kt`: the gate owns `watched`).
- The fingerprint is used in memory only. Never store or log caption text.

## The flame
`guard/FlameDrawable.kt` already exists (Claude wrote it). It's an animated `Drawable` with `start()`/`stop()` and a `flameColor` set from the pill's colours. In `showPill` (`YogaGuardService.kt` around 533–575), remove the 🔥 emoji from all three strings and the alpha `ValueAnimator` (`flame`). Instead set the drawable as the TextView's start compound drawable (size: the text's line height), call `start()` when the pill animates and `stop()` in `hidePill`. The collapsed pill shows the flame alone. Respect `Settings.Global.ANIMATOR_DURATION_SCALE == 0` (call `stop()` and show the still frame).

## Disclosure
Add "the number of Shorts, Reels and Status videos you watch each day" to the saved-data sentence in `ui/GuardDisclosureDialog.kt`, and the same in `docs/launch/privacy-policy.md`.

## Done when
- `ShortsCounterTest`: a new fingerprint counts; the same fingerprint doesn't; changes within 1.5 s don't; the count continues across surfaces; a new date resets it; blocked ticks don't count.
- `./gradlew.bat :app:testDebugUnitTest :app:compileReleaseKotlin` passes.
- Don't touch planned breaks or any other feature.
