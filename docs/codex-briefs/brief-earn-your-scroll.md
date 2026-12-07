You are working in a git worktree of the repo YogaLauncher, an Android launcher (Kotlin, Jetpack Compose, Material 3, minSdk 26, namespace `in.tuwi.yogaphone`). Work on the current branch, commit there, and don't push.

ADR number: **0019**. OpenSpec change: `add-earn-your-scroll`.

## Goal: "Earn your scroll"
When Yoga's guard blocks Shorts, Reels or WhatsApp Status, the user can **walk to earn the way through**: by default, 500 steps earn 10 minutes. Steps taken earlier in the day count, so the bank may already be full when they open Shorts. Walking is an extra path. It never replaces "Not now" or today's resisted "Watch anyway".

The full product reasoning is in `docs/research/market-leaders-and-wow-2026-12.md`, section 5. Read it first.

## Read before coding
- `ResistActivity.kt` and `ui/ResistScreen.kt`: the way-through screen opened from the block card.
- `guard/GuardPrefs.kt`: `startPass`, `recordResisted`, `GuardDaily` storage. `startPass` requires minutes in `ResistanceLadder.PASS_MINUTES` and refuses in strict mode.
- `guard/GuardModels.kt`: `isStrict`, `GuardDaily`, `GuardPreferences`.
- `resist/ResistanceLadder.kt`: leave its rules unchanged.
- `pro/ProState.kt`: `ProFeature`, `ProGate`.
- `ui/GuardSettingsScreen.kt`: where the guard settings live.
- `docs/adr/0018-planned-breaks.md` and `openspec/changes/add-planned-breaks/`: the format for the ADR and change.
- `docs/codex-briefs/brief9.md`, section **Rules**: UI kit only, `YogaIcons` only, tone, and the rest. They apply here.

## What to build
1. **`walk/StepBank.kt`: pure Kotlin, no Android.** It holds the state for one local day:
   - `date`, `baseline` (the sensor counter at the first sample of the day), `last` (the last sample) and `carried` (steps from before a reboot);
   - `spentMinutes`.

   Functions:
   - `sample(counter: Long, date: String)`: rolls over at a date change. If `counter < last`, the phone rebooted: add `last - baseline` to `carried` and re-baseline.
   - `stepsToday`
   - `earnedMinutes(rate)`, where `rate` holds steps per block and minutes per block. Default `500` and `10`.
   - `balance(rate, dailyCapMinutes?)`
   - `spend(minutes)`: fails if the balance is too low.
   - `progressToNext(rate)`: a value from 0 to 1, plus the steps still needed.

   Ignore impossible jumps: more than 15,000 steps between two samples less than 10 minutes apart counts as 0. Don't police shaking the phone.

   Write thorough JUnit tests in `app/src/test`: rollover, reboot, rate, cap, spend, a too-low balance, and the jump guard.
2. **`walk/StepSource.kt`.** It reads `Sensor.TYPE_STEP_COUNTER` with a short registration:
   - register a listener;
   - take the first event or time out after 2 s;
   - unregister.

   No new always-on service, and no polling loop. Take samples:
   - (a) when ResistScreen opens, and live every second while it is visible;
   - (b) on the guard service's existing tick at most once every 15 minutes, while the user has the feature on and permission is granted, so morning steps get a baseline;
   - (c) on home resume, at most once every 15 minutes.

   It needs `ACTIVITY_RECOGNITION` on API 29 and up. Add the permission to the manifest (on API 28 and below the sensor works without it). If the device has no step-counter sensor, hide the feature everywhere.
3. **Persistence:** DataStore keys next to the guard prefs: the StepBank state, plus a 7-day history of `(date, steps, earnedMinutes, spentMinutes)` for the weekly letter later.
4. **ResistScreen.** Add a "Walk to earn it" block between the wait and the "Watch anyway" hold:
   - a ring for progress to the next block, and "Feed bank: 7 min earned · 3 min left";
   - when the balance is at least the chosen pass length, a **"Use 10 min"** button. It needs no wait and no hold, because the minutes were earned.
   - If permission is missing: "Count my steps", which asks for `ACTIVITY_RECOGNITION` with one line of explanation: "Steps stay on this phone."
   - If permission is denied: hide the block and leave a Settings entry.

   Copy: "Walk to earn it", "Nothing earned yet", "412 of 500 steps". Never use "lazy", "failed" or "you didn't". Respect reduced motion: when animations are off, the ring stays static.
5. **Granting a walked pass.** Add `GuardPrefs.startWalkedPass(surface, minutes, now)`:
   - it spends from the StepBank and sets `passUntil` for the whole family, like `startPass`;
   - it counts the pass in `GuardDaily` as a walked pass, a new counter. It does **not** raise the `passes` count that drives the ResistanceLadder wait;
   - **it is allowed in strict mode only when "Walking only" is on.**

   Today `ResistActivity` finishes immediately in strict mode. When strict mode and walking-only are both on, show the ResistScreen with only the walk block and "Not now".
6. **Settings → Guard → "Earn your scroll".**
   - Free: an on/off switch, on by default when the sensor exists. The permission is asked only when the user acts.
   - Pro (new `ProFeature.WALK_CUSTOM`): steps per block (250, 500 or 1000), minutes per block (5, 10 or 15), a daily cap (off, 20, 30 or 60 min), and "Walking only", which keeps strict mode's way through to walking.
   - Follow the existing loosening resistance: loosening a rule (lower steps, more minutes, a higher cap, walking-only off) uses the same wait as other loosening settings.
7. **Privacy.** Add one sentence to `docs/launch/privacy-policy.md` and to the website's privacy page if one exists under `web/site`: step counts are read from the phone's step sensor, kept on the phone, and never sent anywhere.
8. **Docs.**
   - ADR `docs/adr/0019-earn-your-scroll.md`.
   - OpenSpec change `openspec/changes/add-earn-your-scroll/` with proposal, tasks and spec deltas. Validate it with `openspec validate add-earn-your-scroll --strict` if the CLI is available.

## Out of scope
- The weekly letter and share card.
- Health Connect and Google Fit.
- Any server.
- Analytics.

## Prove it
- `./gradlew testDebugUnitTest`
- `./gradlew assembleDebug`

Fix until both pass. If the sandbox can't run Gradle, say so clearly in your final message. Don't use an emulator.

Commit in small, logical commits on this branch, with the message prefix "Earn your scroll:". No BOMs, and UTF-8 without mojibake.
