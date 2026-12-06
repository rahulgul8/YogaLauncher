# Cumulative pass: a pass is minutes of use, not a clock

Today `FocusPrefs.recordPausePass` stores `until = now + minutes` and `FocusRepository.recordPausePass` sets an alarm at `until` (`system.setPausePassAlarm`). Reopening inside the window works, but time spent away still burns the pass.

## Wanted
Asking for 15 min grants 15 min of foreground use of that app. Minimise at 5 min used, reopen later: 10 min left, no pause. Pass ends when the budget is spent, or at an outer cap.

## Design
1. Pure `PausePassBudget` in `focus/FocusLogic.kt` (tested): entry `{budgetMs, usedMs, expiresAt}`; `expiresAt = grantedAt + max(3 * budget, 60 min)` but never later than end of the local day; `active(now) = usedMs < budgetMs && now < expiresAt`; `remaining`; `addUsage(deltaMs)` clamps. Encode/decode as `pkg|budgetMs|usedMs|expiresAt`; decode must still read old `pkg|until` entries (treat as budget = until-now, used 0, expiresAt = until) so an upgrade keeps working passes.
2. `FocusPrefs`: replace the `PausePassGate` pass use (keep `lastPassMinutes`). `recordPausePass(pkg, minutes, purpose, now)` writes a budget entry; `hasActivePausePass` uses `active`; new `suspend fun addPassUsage(pkg, deltaMs)`; `passRemainingMs(pkg, now)`.
3. Counting: in `YogaGuardService`, on each foreground change and on the existing ticker, if the foreground package has a live pass, add the elapsed foreground time since the last tick (screen on, not locked, not obstructed, as `update()` already knows). Flush on leaving the app and when the screen goes off. Guard against double counting and clock jumps (ignore negative or > 2 min deltas). When the budget reaches zero while the app is foreground, do what the pass alarm does today (the "time's up" notification/screen); reuse that path.
4. Alarm: `FocusRepository.recordPausePass` sets the alarm at `now + remaining` while the app is in front; cancel it when the app leaves the front; re-arm on return with the new remaining. Alarm at the `expiresAt` cap as the fallback. Look at `FocusSystem.setPausePassAlarm` and its receiver for the existing shape.
5. Without the accessibility service there is no foreground signal: fall back to the clock (`expiresAt = now + minutes`), as today. Decide this at grant time from a flag the service publishes (e.g. a `guardConnected` boolean in prefs or `YogaApplication`), and say so in the TODO.
6. UI text: wherever a pass shows "until HH:MM" (grep `pausePasses`, pass pill, pause screen wording) show "N min left" instead. Do not add screens.
7. Outside-launch gate already calls `hasActivePausePass`; no change beyond that.

## Proving
Unit tests for `PausePassBudget` (grant, usage across two sessions, clamp, cap, end of day, old-format decode, boundary equals) and for the usage-delta rule if extracted pure. `./gradlew :app:testDebugUnitTest -Pkotlin.daemon.jvmargs=-Xmx3g -Dorg.gradle.jvmargs=-Xmx3g -Pkotlin.compiler.execution.strategy=in-process` and `:app:compileReleaseKotlin` with the same flags (default heap runs out of memory here).

## On-screen time left (added 6 Dec)
Show the remaining pass time while the passed app is in front, animated, so the person sees they must put the phone down.
- **Where:** `YogaGuardService` overlay (TYPE_ACCESSIBILITY_OVERLAY, same as `showPill`). The existing counter pill (`showPill`, Shorts count / value of time) only exists in some contexts, so: when that pill is showing, append " · N min left" to it (it already does this for Shorts passes at `passLeft`; extend `passLeft` to the pause-pass budget for the foreground package); when it is not showing, show a small standalone timer pill with the same look, same drag position (`positionY`), same tokens. Never two pills at once.
- **Animation (cheap, no new deps):** a thin progress arc or bar around/under the text that drains with `remaining/budget`, updated every second from the ticker; colour eases from text colour to the accent/warm token over the last 20%; in the last 2 minutes a slow 2 s pulse (alpha 1.0-0.6) via `ValueAnimator`; last 10 s show seconds ("0:09"). Respect reduced motion (`Settings.Global.ANIMATOR_DURATION_SCALE == 0` -> no pulse, no easing).
- **Rounding:** minutes round up, as today (`+59_999`); under 1 min show seconds.
- **Setting:** on by default; one toggle in Focus settings next to the outside-launch toggle ("Show time left over apps").
- **Counting honesty:** the displayed time is the same `PausePassBudget.remaining` that gates; no separate clock.
- Unit test the text/threshold/colour-phase decisions as a pure function (`PassTimerFormat`).
