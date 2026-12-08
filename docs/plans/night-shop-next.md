# Night shop: what's next (handover, 8 Dec 2026)

State (8 Dec 2026): everything is on `main` as 1.10 (12), **not yet published**. S7b, S7c and S7d are fixed; TODO section S has the checklist.

## Open work

0. **Publish 1.10 (12) to internal testing.** The Health apps declaration was changed to "Activity and fitness" and sent for review on 8 Dec 2026 (founder's OK). Play still answers 403 ("health features") while it is in review. Once Play Console → Publishing overview shows it approved: `./gradlew.bat :app:bundleRelease --no-daemon --offline` (if the bundle is gone), `node scripts/play-upload.mjs upload --track internal --priority 2` (no `--no-review`: this app sends changes for review automatically), `node scripts/play-upload.mjs check`, then tag `v1.10-12` and push the tag.
1. **Founder phone checks (S7):** reduced motion (animator scale 0), knocks with TalkBack, feed timing at 15 and 60 s by the clock, the Later line, sending an evening share, reading the story, morning weather after 5 days of blocks.
2. **S7c on the phone:** turn Yoga guard off in Android settings; Yoga must not freeze or close.
3. **Breathing screen:** the clock's hand was moved clear of "Breathe"; not seen on the phone.
4. **Before the next open-testing review:** the guard now also reads small floating windows and view descriptions. Check the in-app disclosure, the Play Accessibility declaration and its video, and the declarations for the new physical activity permission.
5. **Retrain:** step 5 (a week) and Instagram. Results so far are in `retrain-spike.md`.
6. **9:09:** stays off until after public release. Deploying the database and adding network code need the founder (ADR 0022).

## Phone testing: how to drive it without breaking the guard

- **Never run `uiautomator dump`** (or anything using UiAutomation). It unbinds the Yoga guard accessibility service, and today it also led to Yoga being killed (S7c, since fixed). Check with `adb shell dumpsys accessibility | grep "Bound services"`; the guard usually rebinds within a minute or two. If it does not, run `adb shell settings put secure enabled_accessibility_services '""'`, then set it back to `com.tuwi.yogaphone/in.tuwi.yogaphone.guard.YogaGuardService`.
- **Check that nobody else is on the phone** (another run was testing a different app on it during this session): `adb logcat -d -v time | grep "adbd service requested" | tail`.
- Use `adb exec-out screencap -p > file.png` and timed `adb shell input tap/swipe`. In Git Bash, prefix commands with `MSYS_NO_PATHCONV=1`.
- To block a Short: open `https://www.youtube.com/` in YouTube (`am start -a VIEW -p com.google.android.youtube`), tap the Shorts tab (405,2232). The card shows "Watch anyway" at about (293,738) for **6 s only**: tap it in the same command, without looking at a screenshot first.
- Knocks must be within 1.2 s of each other: send all three in one `adb shell` command.
- Shop screen (1080x2400): shutter around y 470-950 (knock at 250,650), "Later" (540,2163), cards swipe 540,1700 → 540,1100, "Open up for 5 min" (540,1532).
- Debug build: `adb shell run-as com.tuwi.yogaphone ls files/datastore/` shows stored state.
- Pressing Home while already on Yoga home opens the app list with the keyboard.
- Only tap inside Yoga and YouTube. A missed tap once opened Google Photos backup. Back out of anything else without accepting.
- Each pass or "Later" adds to the founder's real daily numbers. Keep passes at 5 min.

Proving commands: `./gradlew.bat :app:testDebugUnitTest :app:assembleDebug --offline -q`, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Try 9:09 with `-PnineNine=true`.
