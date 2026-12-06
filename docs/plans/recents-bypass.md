# Recents bypass: gate apps opened outside Yoga (D7 / J5)

Bug: minimise a distracting app, reopen it from Recents, a notification or another app: no pause. The pause (`FocusViewModel.decide` -> `MindfulDelayScreen`) only runs from `MainActivity.requestLaunch`.

## What exists
- Pass record: `FocusPrefs.recordPausePass/hasActivePausePass(pkg, now)` (per package, until-time). `pauseOutcome(continued=true, minutes)` writes it.
- Urgent window: `UrgentAccessRepository.current().windows[pkg]` + `UrgentWindowPolicy.isLive`.
- Break freeing: `focusState.activeBreak?.frees(pkg, isDistracting)`.
- Time's-up pattern to copy: `YogaGuardService` ~l.334 (`performGlobalAction(HOME)` + `startActivity(MainActivity, ACTION_TIME_UP, extras, token)`), read by `MainActivity.readLimitRequest` / `externalLimitRequest`.
- Service runs only when `serviceActive()` (Shorts guard on or learning on). No usage-stats foreground poll exists, so with the accessibility service off there is no gate (document it; Settings text says so).

## Design
1. `YogaGuardService.onAccessibilityEvent`, TYPE_WINDOW_STATE_CHANGED, when `pkg != foreground` (a real app switch): call a new `OutsideLaunchGate` check. This must also run when `!serviceActive()` is false-path only if a new pref `pauseOutsideLaunches` (default on when delay is enabled) is set; add it to the early-return branch condition so the gate works even when Shorts guard is off.
2. Pure policy `guard/OutsideLaunchPolicy.kt` (unit-tested):
   `shouldGate(pkg, now, ownPkg, homePackages, keyboards, isDistractingOrFocusPaused, delayEnabled, delayOptOut, hasPausePass, urgentLive, breakFrees, lastYogaLaunchAt[pkg], lastGateAt[pkg]) -> Boolean`.
   Never gate: own package, launchers, keyboards, systemui, the phone/dialer/emergency apps, non-distracting apps.
   Grace: skip when Yoga itself launched the pkg within 3 s (`requestLaunch`/`urgentOpen`/pause continue record `lastYogaLaunchAt` in an in-memory object `LaunchLedger`), and when the gate fired for the pkg within 10 s (no double fire).
3. If gated: `performGlobalAction(GLOBAL_ACTION_HOME)`, then `startActivity(MainActivity, action ACTION_GATE_APP, extra EXTRA_GATE_PACKAGE)` with the same flags as time's-up. `MainActivity` reads it like `readLimitRequest` and calls `requestLaunch(app)` for that package (so allowances, focus, ladder, pass, urgent all apply as from the drawer). Continue launches the app and records the pass; Go back stays home.
4. Reuse `FocusViewModel.decide` unchanged. Pass expiry is already in `hasActivePausePass`.
5. A pass or urgent window means no gate while live; when the pass lapses the next foreground event gates again.

## Gap to document
Accessibility service off (or Play-declaration not approved build): no gate for outside launches. Note in TODO and the Settings description.

## Proving
`./gradlew :app:testDebugUnitTest`, `./gradlew :app:compileReleaseKotlin` (or assembleRelease). Unit tests for `OutsideLaunchPolicy` covering each skip rule, grace windows, and pass/urgent expiry boundaries.
