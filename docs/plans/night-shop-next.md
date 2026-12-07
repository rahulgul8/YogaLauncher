# Night shop: what's next (handover, 7 Dec 2026)

State: ADR 0021 is merged to `main` (8426989, TODO 4582152). 430 unit tests pass. The debug build is installed on the founder's phone over wireless adb. TODO section S has the checklist.

## Phone testing: how to drive it without breaking the guard

- **Never run `uiautomator dump`** (or anything using UiAutomation). It unbinds the Yoga guard accessibility service. If that happens, restore it with `adb shell settings put secure enabled_accessibility_services '""'`, then set it back to `com.tuwi.yogaphone/in.tuwi.yogaphone.guard.YogaGuardService`. Check the result with `adb shell dumpsys accessibility | grep "Bound services"`.
- Use `adb exec-out screencap -p > file.png` and timed `adb shell input tap/swipe`. In Git Bash, prefix commands with `MSYS_NO_PATHCONV=1`.
- To block a Short: open `https://www.youtube.com/` in YouTube (`am start -a VIEW -p com.google.android.youtube`), tap the Shorts tab (405,2232). The card shows "Watch anyway" at about (293,738) for **6 s only**: tap it in the same command, without looking at a screenshot first.
- Shop screen (1080x2400): shutter around y 470-950 (knock at 300,520), "Later" (540,2163), cards swipe 540,1700 → 540,1100.
- Debug build: `adb shell run-as com.tuwi.yogaphone ls files/datastore/` shows stored state.
- Only tap inside Yoga and YouTube. A missed tap once opened Google Photos backup. Back out of anything else without accepting.
- Each pass or "Later" adds to the founder's real daily numbers. Keep passes at 5 min.

## Open work, in order

1. **S7 checks on the phone.** Guard settings → "The night shop" section renders. Turn on a script (Hiragana) and sums, then block once and confirm the letter and sum cards work and are saved. Share preview after the clipData fix. Light theme and another look. Animations off (Developer options animator scale 0: ask before changing system settings). Then turn learning back to how the founder had it (off).
2. **S7b. Picture-in-picture leak.** A Short in YouTube's PiP kept playing after the pass ended. Find out whether the guard sees PiP windows (`YogaGuardService`, pass expiry path) and whether this predates the shop (check on `2a0516c`). Fix with a test if the guard can detect it.
3. **Retrain on YouTube** (Instagram isn't installed): set topic "guitar", take a 5 min way through, confirm YouTube opens the search, run steps 1-2 of `docs/plans/retrain-spike.md`, and write the results into that file.
4. **9:09** (TODO S6). Needs the opt-in counts-only endpoint in Firebase project `yogaphone-c3901` (see memory `yoga-funnel-analytics`). Write the design (ADR 0022) and the app side behind a flag. **Ask the founder before deploying anything to Firebase or adding a network call.**

Proving commands: `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug --offline -q`, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
