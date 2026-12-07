# Night shop: what's next (handover, 7 Dec 2026, evening)

State: ADR 0021 is on `main` (8426989). Branch `claude/night-shop-rest-87a75b` adds the picture-in-picture fix, an invoice fix, the YouTube retrain results and 9:09 (ADR 0022, flag off). Unit tests and the debug build pass; that build is installed on the founder's phone. **Not merged yet.** TODO section S has the checklist.

## Open work

1. **Merge the branch** into `main`.
2. **Founder phone checks (S7):** reduced motion (animator scale 0), knocks with TalkBack, feed timing at 15 and 60 s by the clock, the Later line, sending an evening share, reading the story, morning weather after 5 days of blocks.
3. **Founder phone checks (S7b):** leave a Short during a pass. When it ends, "Your 5 minutes are up" should show on home (not seen on the phone yet), also while typing in another app (fixed in code, not seen on the phone).
4. **S7c, guard shutdown hang:** `YogaGuardService.onDestroy` blocks the main thread with `runBlocking` (`setUrgentGreyscale(false)`, `cancelUrgentReminders()`) and Android kills Yoga after 20 s. Older than the shop.
5. **S7d, Shorts counter:** stayed at 0 on YouTube 21.47.483. First check whether `ShortsDetector.fingerprint` returns blank (it reads only `TextView` text under the Shorts container).
6. **Retrain:** step 5 (a week) and Instagram. Results so far are in `retrain-spike.md`.
7. **9:09:** stays off until after public release. Deploying the database and adding network code need the founder (ADR 0022).
8. **Small things seen, not touched:** home "New in 1.9 ·" ends in a stray dot; Guard settings draw under the status bar while the keyboard is open; on "A short pause" the needle line crosses the word "Breathe".

## Phone testing: how to drive it without breaking the guard

- **Never run `uiautomator dump`** (or anything using UiAutomation). It unbinds the Yoga guard accessibility service, and today it also led to Yoga being killed (S7c). Check with `adb shell dumpsys accessibility | grep "Bound services"`; the guard usually rebinds within a minute or two. If it does not, run `adb shell settings put secure enabled_accessibility_services '""'`, then set it back to `com.tuwi.yogaphone/in.tuwi.yogaphone.guard.YogaGuardService`.
- **Check that nobody else is on the phone** (another run was testing a different app on it during this session): `adb logcat -d -v time | grep "adbd service requested" | tail`.
- Use `adb exec-out screencap -p > file.png` and timed `adb shell input tap/swipe`. In Git Bash, prefix commands with `MSYS_NO_PATHCONV=1`.
- To block a Short: open `https://www.youtube.com/` in YouTube (`am start -a VIEW -p com.google.android.youtube`), tap the Shorts tab (405,2232). The card shows "Watch anyway" at about (293,738) for **6 s only**: tap it in the same command, without looking at a screenshot first.
- Shop screen (1080x2400): shutter around y 470-950 (knock at 250,650), "Later" (540,2163), cards swipe 540,1700 → 540,1100, "Open up for 5 min" (540,1532).
- Debug build: `adb shell run-as com.tuwi.yogaphone ls files/datastore/` shows stored state.
- Pressing Home while already on Yoga home opens the app list with the keyboard.
- Only tap inside Yoga and YouTube. A missed tap once opened Google Photos backup. Back out of anything else without accepting.
- Each pass or "Later" adds to the founder's real daily numbers. Keep passes at 5 min.

Proving commands: `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug --offline -q`, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Try 9:09 with `-PnineNine=true`.
