# Brief 29: planned breaks (TODO N2)

Android, Kotlin, Compose. Package `in.tuwi.yogaphone`; sources in `app/src/main/java/in/tuwi/yogaphone/`. ADR number: **0018** (`docs/adr/0018-planned-breaks.md`). Use the UI kit (`ui/YogaComponents*`, `YogaScreen`, `YogaRow`, `YogaSwitchRow`, chips) and `YogaIcons`; no Material icons.

## Why
Yoga blocks and limits well, but a person who wants to watch a film on Saturday night has no honest way to do it. A break is **planned ahead, never on impulse**.

## Rules (put them in a pure `focus/BreakPolicy.kt` with unit tests)
- A break has a name ("Movie night"), a start, an end, and the apps it frees: all distracting apps by default, or chosen apps. A switch "Include Shorts and Reels" is off by default.
- It must start **at least 2 hours after it's created** and last **at most 4 hours**.
- **2 breaks a week** for free users (Monday-based week), unlimited with Pro. Use `ProGate`/`ProFeature`; add `ProFeature.MORE_BREAKS`.
- Allowed changes: cancel or end early, any time; make it shorter, any time; rename. **Longer or more apps while it's planned or running** goes through `ResistanceLadder` like loosening a rule (copy how `ui/LoosenSheet.kt` is used for loosening guard surfaces).
- One break at a time; breaks can't overlap.

## What a running break does
- `FocusViewModel.decide` (`focus/FocusViewModel.kt:102`): return `LaunchDecision.Open` for an app the break frees. Focus sessions still win: during focus, the break doesn't apply.
- App and category limits: in `YogaGuardService` (around lines 304–330), skip `AppLimitPolicy.blockingRule` for freed apps, and skip the usage-threshold reminders (`usage/UsageNotifications.kt`) for them.
- Shorts and Reels: only when "Include Shorts and Reels" is on, treat the surfaces as passed until the break ends (copy how passes work, `passUntil` / `GuardPreferences.passExpiry`).
- Usage still counts. The Usage screen marks break time ("Movie night · 2 h 40 m"), and it doesn't count against the forgiving streak or the morning note.
- Home: a line under the clock, "Break · Movie night · until 11 pm", using the same slot as the update line (`ui/HomePrompts.kt`). Ten minutes before the end, a quiet notification: "Movie night ends at 11 pm". At the end, everything is as before; no "time's up" screen for the break itself.

## Planning screen
- Settings → Focus and timebox → **Planned breaks**: the list (upcoming, this week's count "1 of 2 this week") and "Plan a break".
- The sheet: name chips (the last 3 names typed plus "Movie night", "Match", "Gaming", "Family call"; copy `ui/RecentEntries.kt`), a day picker (the next 7 days), start and end times, apps (All distracting · Choose), and the Shorts switch. Prefill: the next Saturday 20:00–23:00, or the last used day and time. Show the rule plainly: "Breaks start at least 2 hours from now."

## Suggest it where it's needed (one line plus a "Plan a break" button; each at most once a day)
1. `TimeUpScreen` (`ui/MindfulDelayScreen.kt:144`): "Want time for this later? Plan a break".
2. The pause (`MindfulDelayScreen`) after the 3rd resist today.
3. The guard block card for Shorts and Reels: as the card's detail line, "Plan a break for a movie night", with a tap that opens Yoga at the planner (`MainActivity.ACTION_PLAN_BREAK`).
4. An introduction (`intro/IntroEngine.kt`, new id I25): Friday 17:00–21:00 when last weekend's distracting time was 3 h or more.

## Persistence
A Room entity `PlannedBreakEntity(id, name, startMillis, endMillis, apps (comma list or "ALL"), includeShorts, createdAt, endedEarlyAt?)` with a DAO in `data/db`. Add a migration from the current DB version: no destructive migrations, and keep the schema export (look at the existing `AutoMigration`s or `Migration`s in `data/db/YogaDatabase.kt`). Include breaks in backup (`privacy/BackupCodec.kt`).

## Done when
- `BreakPolicyTest` covers the 2 h lead, 4 h maximum, weekly quota for free and Pro, no overlap, and shorter-is-free versus longer-needs-resistance.
- `./gradlew.bat :app:testDebugUnitTest :app:compileReleaseKotlin` passes, including the Room schema export.
- Don't touch the Shorts count, the flame, or the pill text (another task changes them).
