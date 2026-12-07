# Yoga Phone: TODO

This is the single tracker. The plan with the details is in [docs/plans/feature-discovery.md](docs/plans/feature-discovery.md).

- Tick an item when it's merged and checked on the phone.
- Add the commit hash when you tick it.
- Status marks: `[ ]` to do, `[~]` in progress, `[x]` done.
- **Owner** is either the founder or Claude/Codex.

## Decisions needed (founder)

- [x] **D1. Onboarding image style.** Decided 8 Nov 2026: monochrome etched line art, transparent, tinted per look (the recommended option).
- [ ] **D2. Weekly review for free users.** Recommended: a free in-app weekly view; the Sunday notification stays Pro. *Unblocks piece G.*
- [ ] **D3. Guard measure mode (Shorts count).** Recommended: build it after the first Play approval. *Unblocks piece I.*
- [x] **D4–D7. A way through with resistance** Decided 11 Nov 2026: the recommended answers. (docs/plans/bypass-with-resistance.md). Recommended: way through by default (D4), free (D5), strict changes apply tomorrow (D6), pause for apps opened outside Yoga after Play approval (D7). *D4 unblocks piece J.*
- [ ] **Name check:** Lenovo's YOGA trademark, before public launch.
- [ ] **Roadmap order** in docs/research/feature-roadmap.md.
- [x] **Learning videos:** merged in d831010 (12 Nov), shipped in 1.6 (8). Phone check of learning itself still open.

## Usage numbers (branch claude/usage-numbers-7a47fb)

- [~] **U1. Home shows distracting time, total screen time and unlocks; categories drill into apps; clock/alarm apps, Yoga and System UI excluded by default (Settings > "Excluded by default", "Count again" undoes).** Built and unit-tested; phone checks left: 4 home styles x 3 looks, category drill-down, Clock excluded from totals on an existing install.

## Release and Play

- [~] **First Play review of 1.2 (3):** open testing in 178 countries, store listing, and all 12 declarations, Accessibility included. Sent 8 Nov 2026. *Waiting on Google.*
- [ ] **Trader status declaration** (founder, Play Console). Due 1 Feb 2027.
- [x] **When 1.3 ships:** redeployed yogaphone.tuwi.in on 8 Nov (1.3 on internal testing). The policy also covers the update check and stored suggestions. Was: redeploy yogaphone.tuwi.in, because the privacy policy now says guard block counts are kept for 7 days (`firebase deploy --only hosting`).
- [ ] **After approval:** replace "Coming soon to Google Play" and the email CTA on yogaphone.tuwi.in with the store link.
- [ ] **Production release.** Only when the founder asks for production.
- [ ] **Tink Tonk: Music Puzzle** update is approved and waiting to be published (another app, same account).

## P. Commercial audit priorities (7 Dec 2026)

Audit: [docs/research/commercial-audit-2026-12.md](docs/research/commercial-audit-2026-12.md). Ordered by funnel impact. Stop new decoration (looks, styles, wallpaper) until P1–P5 ship.

- [ ] **P1. Accessibility approval with guard narrowed** (founder + C2). Leave learning videos out of what guard reads, refresh the declaration and video, get approval. Moves: everything.
- [~] **P2. Privacy-first funnel analytics** (C2). Part 1 on branch claude/funnel-analytics: steps recorded on the phone (ADR 0020), nothing sent. Part 2 decided 7 Dec 2026: use Play Console reports now (store listing conversion, installs/uninstalls, subscriptions, cancellation survey); at the first public release add an opt-in, off-by-default "Share anonymous setup steps" switch with a counts-only endpoint in yogaphone-c3901, plus one privacy-policy line and the Data safety update. Aggregate events only: install → onboarding done → guard on → first block → day-7 active → trial recap seen → purchase → cancel reason. Update Data safety and the privacy policy. Also read Play Console funnel reports.
- [ ] **P3. Reposition the listing and site** (founder + C1). "Turn off Shorts, Reels & Status. Keep YouTube, Instagram & WhatsApp." First screenshot: Shorts blocked inside YouTube. Settle the name (Lenovo YOGA) first.
- [ ] **P4. Time taken back + end-of-trial recap** (C3). M4 and M6 first; they are the proof and the sale.
- [~] **P5. Onboarding in 5 steps** (C3). Built on claude/onboarding-cut: Your week → Turn off the feed (only when guard can act) → Pace (allowance prefilled; Customise still opens the detail) → Make Yoga your home (optional, with reminders and grey) → Promise. Hello, What for, Feel, Breaks and Yours are gone; looks and home display stay in Settings. Users who finished v1–v3 see only Turn off the feed and the promise. Phone check left: full run, replay from Help, and a phone without YouTube/Instagram/WhatsApp. Your week → turn off Shorts/Reels/Status → allowance (prefilled) → make Yoga your home (optional) → done. Looks and display move to Settings or introductions.
- [ ] **P6. Re-cut Free/Pro around commitment** (C2). Free: blocking with the way through, launcher, one look light/dark, one allowance, weekly letter (decides D2). Pro: strict mode, blocking schedules, opens-per-day limits, browser/site blocking, focus + DND, quiet notifications, full history.
- [ ] **P7. Guard health** (C2). A "guard is off" warning on home; re-check view ids on every YouTube/Instagram/WhatsApp update.
- [ ] **P8. Weekly letter + share card** (M8, C3).
- [ ] **P9. Pause anywhere with reasons and Instead** (J5 + M10 + M5, C3, after approval).
- [ ] **P10. Hide from the default experience** (C1): profiles, widgets, extra counter styles, value of time.
- [ ] **P11. India price test** (founder): ₹499/year, ₹99/month, ₹1,499 lifetime against today's ₹999/₹149/₹2,499, once traffic exists. Also test a Play introductory offer (low first month, then full price); minimalist phone's India price range starts at ₹24.90, which fits an offer like that (see the audit, §13).

## S. The night shop (wow factor, ADR 0021) [~] merged in 8426989 (7 Dec 2026); 430 tests pass; founder phone checks left (S7)

Founder's hybrid of 7 Dec 2026: the way-through screen becomes a sleepy keeper behind a shutter. Plans: docs/codex-briefs/plan-night-shop.json, plan-urge-weather.json.

- [~] **S1. Night shop v1.** Shutter and keeper (Compose drawing), the ladder wait as a swipe feed (today, story line, letters, sums, notes, walk), "Later" with tickets and the next story line, three knocks, the keeper's "What do you need?" with recent reasons, Guard setting to switch back to the classic screen.
- [~] **S2. The Night Shop story.** 30 chapters x 8 lines in assets; one line per "Later". Founder: read it once.
- [~] **S3. Evening ledger.** From 19:00 on home: laters, came back, tonight's chapter, attention invoice (estimates), share as image.
- [~] **S4. Urge weather.** Hourly block log (28 days), morning forecast on home with an if-then plan, the plan shown in the shop feed during a storm hour.
- [~] **S5. Retrain experiment.** Topic setting; after a pass YouTube opens a search, Instagram a hashtag. Founder runs docs/plans/retrain-spike.md on the phone.
- [~] **S6. 9:09.** Design in ADR 0022; app side built behind `NINE_NINE` (off; try with `-PnineNine=true`), nothing sent or deployed. Ships dark until after public release; Firebase deploy and network code still need the founder (ADR 0022).
- [x] **S7a. Phone check by Claude, 7 Dec 2026 (Moto, 1.9 debug, 837a74b).** Block card → shop, 3- and 6-card feeds, Later + story line + auto close, three knocks, hatch question, grin and shutter, 5 min pass, evening ledger, share sheet opens. Fixed: lamp over title, card gap, chip margins, invoice wording, ledger under status bar, share preview permission, home "Â·" mojibake.
- [x] **S7b. Picture-in-picture leak, fixed** (bfd5efb, 7 Dec 2026). Predates the shop: the guard only looked at the app in front. It now reads small windows of watched apps and closes a Short once no pass or allowance covers it (`guard/SmallWindows.kt`). Seen on the phone: an expired Short was closed, a regular video stayed. Checked 8 Dec 2026: with the keyboard open, the floating Short closed when the 5 minutes ended and "Your 5 minutes are up" showed.
- [~] **S7. Phone checks.** Done by Claude 7 Dec 2026: letter (Hiragana) and sum cards work and are saved, Guard settings section, share preview, shop in Midnight Sage dark, Obsidian dark and Stone and Saffron light, 6- and 8-card feeds, three knocks, pass and retrain launch. Fixed: invoice "≈10" read as "≈ 1 0". **Founder:** reduced motion, knocks with TalkBack, feed timing at 15 and 60 s by the clock, the Later line, sending an evening share, reading the story, morning weather after 5 days of blocks.
- [x] **S7c. Guard shutdown hang, fixed** (d29f171, 8 Dec 2026). `onDestroy` blocked the main thread while waiting for Pro state, which loads on that thread. It no longer waits. Not seen on the phone: founder, turn Yoga guard off in Android settings and check Yoga does not freeze or close.
- [x] **S7d. Shorts count stuck at 0, fixed** (d29f171, 8 Dec 2026). YouTube 21.47.483 has no text views under the player, so plain views with a description are used. Checked: 1, 2, 3, 4 over four Shorts, steady while one plays, an ad not counted. YouTube exposed those views only after it was restarted following an app update of Yoga.

## W. Earn your scroll (wow factor) [~] merged in 2a0516c; phone check left

Walk to earn the way through: 500 steps = 10 min by default, on-device step counter (ADR 0019, openspec/changes/add-earn-your-scroll). Research: docs/research/market-leaders-and-wow-2026-12.md.

- [x] StepBank, step sampling (resist screen live, guard tick and home resume at most every 15 min), walked passes outside the resistance ladder, walk block on the resist screen, Pro rate/cap/walking-only, privacy line. Unit tests and debug build pass.
- [ ] Phone: grant ACTIVITY_RECOGNITION from the resist screen; walk 500 steps and watch the ring fill; "Use 10 min" opens Shorts; morning steps count later in the day; reboot keeps today's steps; battery saver.
- [ ] Phone: strict mode + walking only (Pro) shows only the walk block and "Not now"; strict without walking only still has no way through.
- [ ] Redeploy yogaphone.tuwi.in for the privacy-policy line before the next open-testing release.
- [ ] Store: first screenshot and a 7-second clip ("Walk 500 steps. Earn 10 minutes of Shorts.").
- [ ] Hook the 7-day walk history into the weekly letter (P8).

## A. Updates: seamless and automatic (ship in 1.3) [~] merged in 0a5421e; phone check left

- [x] OpenSpec change `add-in-app-updates`, ADR 0013.
- [x] Add `app-update-ktx`. Check on home resume, at most once a day.
- [x] **Normal update:** quiet home line, "Update ready · Update". The download is flexible and installs silently while Yoga is in the background.
- [x] **Priority 4:** the flexible Play dialog. **Priority 5:** an immediate update.
- [x] Add `--priority N` to `scripts/play-upload.mjs` (`inAppUpdatePriority`), default 2.
- [x] **What's new:** home line, then a one-screen sheet after a version change.
- [x] Phone, 8 Nov (moto g31, sideloaded): the "New in 1.2" line, the What's new sheet and Done work, and Help → Check now reaches Play and reports "You're up to date". Fixed: the version now sits in the sans eyebrow, because the serif drew "1.2" as "I.2".
- [ ] Controller test with `FakeAppUpdateManager` (policy and What's-new tests done).
- [ ] Check a real download and install through internal app sharing; this needs a Play-installed build.

## B. Onboarding images (Codex imagegen) [x] merged in edd1436 and e249c8e

- [x] Brief Codex with D1, the brand tokens (docs/design/brand.md) and the image list (brief 13).
- [x] Onboarding images: welcome, awareness, shorts, reels, allowance, nudges and done. Reels was regenerated as an open loop of film (brief 13b).
- [x] Spot images (3): shield, hourglass, moon.
- [x] Transparent WebP in `res/drawable-nodpi/`: heroes 1080 px at 15–45 KB, spots 384 px at 2–4 KB (`scripts/onboarding-images.py`).
- [x] Tint test in Obsidian, Stone and Midnight Sage, light and dark (`design/onboarding/contact-sheet.png`).

## C. Feature introductions engine [~] merged in 59da920; phone check left

- [x] OpenSpec change `add-feature-introductions`, ADR 0012.
- [x] `IntroEngine` (pure, unit-tested) with these rules:
  - one per surface and one new a day;
  - none for 24 h after onboarding;
  - "Not now" snoozes for 7 days, and a second "Not now" retires it.
- [x] `IntroState` in DataStore, `IntroSignals` from the existing repositories, and the shared `IntroCard` kit component.
- [x] Surfaces: the Usage screen card, a home line, and the sibling line on the block card.
- [x] Settings → Help → Suggestions: a list of retired introductions.
- [x] **I1 Shorts block:** YouTube ≥ 3 h a week → "6 h 40 m on YouTube this week" → **Turn off Shorts** → disclosure → Android settings → confirmation with Undo.
- [x] **I2 Reels block:** the same for Instagram.
- [x] **I3 Browser surfaces:** at least 5 blocks a week and at least 1 h of browser use.
- [x] **I4 Daily allowance**, prefilled at 80% of their average.
- [x] **I5 Lower allowance**, using `suggestedAllowance`.
- [x] **I8 Grey past limit.**
- [x] Phone, 8 Nov: Suggestions shows "Nothing to suggest right now", and the block card still works with the guard on and Shorts blocked.
- [x] Phone, 8 Nov, with fake evidence (`--es intro_preview "days=7,avg=200"`, debug and profile builds only): the home line "3 h 20 m a day in distracting apps · Set 2 h 30 m a day" and the Usage card both show, and the action sets the allowance.
- [x] Fixed (4a327cd): the action showed a false "Couldn't change that setting", because the card's coroutine was cancelled as the card left the screen. A notice without an action now shows only "OK".
- [x] Re-checked on the phone after 4a327cd (`--es intro_preview "reset=1,instagram=300"`): the Reels introduction shows on home and on Usage. "Turn off Reels" shows "Reels are off. Posts and messages still work." with Undo and no failure notice, and Undo turns Instagram Reels back off. The test allowance was removed, and the preview and introduction history were reset on the moto g31. Also fixed: the allowance evidence now says "outside essential apps" when the allowance counts all apps except essential (868126c).
- [ ] Check the Shorts flow through Android settings and back. This needs the guard turned off first, which is the founder's call on their phone.
- [x] Block-card line checked on the moto g31 (fake evidence `instagram=300`, which also counts Instagram as installed). Opening Shorts shows "Also turn off Reels? · Turn off Reels · Not now", and the card stays up for 8 s. The overlay takes taps: "Turn off Reels" turns Reels on and shows "Reels are off too · Undo", and Undo turns Reels off again. The phone was left as found: Reels off, Shorts blocked, preview cleared.

## D. Home usage display styles [x] merged in a0abda4, shipped in 1.4 (5)

- [ ] OpenSpec change `add-home-usage-styles`, ADR 0014.
- [ ] Styles: Line (default), Number, Ring, Week, Off. "Show value of time" (Pro).
- [ ] Settings → Appearance → "Today on home".
- [ ] Screenshot tests for every style in all 3 looks.

## E. Onboarding v3 [x] merged in b3ccccc, shipped in 1.4 (5); phone checks under "Phone checks still open"

- [ ] Fewer words: titles of 6 words or fewer, and at most one line of 12 words or fewer under each.
- [ ] New step **Your week**: real numbers, with YouTube and Instagram highlighted.
- [ ] New step **Shorts & Reels**, only when YouTube or Instagram is installed: image, one switch per app, and the real number from Your week.
- [ ] New step **On your home**: live previews of the display styles.
- [ ] Prefill the allowance slider from real usage.
- [ ] Move Value of time out of onboarding; it becomes introduction I10.
- [ ] Existing users get a short What's-new run with only the new steps, not the full replay.
- [ ] Check on the phone in all 3 looks.

## F. Review moments and feedback [~] merged in ebd4bc6; phone check left

Built: R1–R4, the guards, Help → Send feedback, and "What didn't work?". R2 runs on leaving Usage → Last 7 days until piece G exists. Queued moments lapse after a day. Still to do: the checks below.


- [ ] Add `review-ktx`. Moments:
  - **R1:** right after turning on Shorts or Reels blocking from usage data;
  - **R2:** a good week;
  - **R3:** the 3rd focus session or timebox;
  - **R4:** the first strong blocking day, asked the next evening.
- [ ] Guards:
  - installed at least 3 days, with at least 5 home sessions;
  - Yoga is the default home;
  - not during onboarding;
  - not within 10 min of a block, pause or limit notice;
  - not over the limit today;
  - at most once per 90 days and 3 times ever.
- [ ] Never ask a question before the review card (Play policy).
- [ ] Help → Send feedback: an email filled in with the version and device.
- [ ] "What didn't work?" with 3 reasons, kept on the phone, shown when someone turns a feature off within 7 days of turning it on.
- [ ] Tests with `FakeReviewManager`, then internal app sharing.

## G. Weekly review screen

- [ ] An in-app weekly view: the week's numbers plus the top introduction. Free or Pro depends on D2.
- [ ] Opens from the Sunday notification (Pro) and from the Usage screen.

## H. Remaining introductions

- [ ] New signals: opens per app per day (`UsageEvents`), and the longest single session.
- [ ] **I6** Reminders, **I7** Mindful pause, **I9** Bedtime greyscale, **I10** Value of time, **I11** Live pill, **I12** Timebox.
- [ ] **I13** Focus schedule, **I14** DND with focus, **I15** Quiet notifications, **I16** Weekly summary.
- [ ] **I17** Hidden apps, **I18** Profiles, **I19** Widgets, **I20** Looks, **I21** Backup.
- [ ] **I22** Learning videos (once shipped), **I23** Home basics hints, **I24** End-of-trial recap.

## K. WhatsApp Status [~] in 1.6 (8); real WhatsApp check left

## J. A way through, with resistance (D4–D7) [~] J1–J4 in 1.5 (7) on internal testing; phone check left

- [x] J1 (522c689) `ResistanceLadder`, Shorts passes in `ShortsGate`, passes and resists in `GuardDaily`.
- [x] J2 (522c689) Resist screen, "Watch anyway" on the block card, pass pill.
- [x] J3 (d1c7c79) Pause screen: growing wait, how-long chips, hold to open, cost line, time-up nudge.
- [x] J4 (aff24c1) Resistance when loosening rules; strict mode.
- [ ] J5 Pause for apps opened outside Yoga (after Play approval, D7).

## I. Guard measure mode (after first approval, D3)

- [ ] Record Shorts and Reels minutes and video count without blocking.
- [ ] Update the disclosure text. Re-check the Play Accessibility declaration and video.
- [ ] Show count or time, whichever lands harder: time if it's 1 h a week or more, otherwise the count if it's 30 or more.

## L. Bugs and feature changes (founder, 17 Nov 2026)

Details: [docs/plans/bugs-and-features-2026-11.md](docs/plans/bugs-and-features-2026-11.md).

- [~] **L-B1** Crash log on the phone (ed4b332). Play vitals: one crash, version 8, Motorola edge 50 pro, Android 16, 3 reports: duplicate drawer row keys when the same app is in more than one other profile (work, clone, Private Space). Fixed by keying rows per profile. **Came back in version 9** (same phone, 2 reports, 21 Nov, `AppDrawer.kt:204`): closing the drawer after a search resets the query and calls `scrollToItem(0)`, which measures the list before recomposition. The list then mixed the new blank query with the old matches, so a work, clone or Private Space app from the search showed both in the list and in the Work section, with the same key. Fixed by building the rows from one snapshot (`drawerRows`, unit-tested) with keys unique across the whole list. Phone check left: the launcher picker should no longer return after crashes. Launcher crashes often; after a crash, Home sometimes shows the launcher picker again (default not kept).
- [~] **L-B2** merged (Codex, reviewed; 4d79e5e): screen-off/lock time excluded, System UI excluded, rounding per subtotal, week re-read once. Phone check left: compare with Digital Wellbeing. Total and distracting-app usage still wrong after the earlier fix.
- [~] **L-B3** merged (Codex, reviewed; 3cd4cb3): app and category limits now close the app (Time's up screen; guard sends it home). Phone check left. App usage limit may not restrict the app when it runs out.
- [~] **L-F1** merged (Claude; 1e6c49d): one sheet per app (type, pause, limit, focus, category), Settings → Your apps, "App settings…" in long-press menus. Chrome to essential: long-press → App settings… → Essential. Phone check left. Simpler Settings: fewer menus and taps.
- [~] **L-F2** merged (Codex, reviewed; 3cd4cb3, ADR 0016). Phone check left, especially greyscale after 5 min. Urgent access: 3 s hold, 5 min of use, 3 a day, tracked separately; no force-close; greyscale after 5 min where supported, else reminder notifications; no DND.
- [~] **L-F3** merged in 929cf88 (opencode, reviewed); phone check left: shows 04:00–14:00, tap opens yesterday, Not now hides it for the day. Yesterday's achievements as a note on home the next morning, like the update message; tap for details. Progress bar unchanged.
- [~] **L-F4** merged (Claude; 48812e0): day stepper, hourly and 7-day charts, Goals done, unlocks; Week display opens the week. Phone check left. Usage details view on tapping a usage indicator: completed goals and their time, Digital Wellbeing as reference.

## N. Founder priorities, 22 Nov 2026: build first, then release to internal testing

These come before section M. Once all of N is merged and checked, release to internal testing.

- [x] **1.8 (10) on internal testing, 23 Nov (v1.8-10):** all of N (built and merged, not yet checked on a phone), priority 2. Before the next open-testing review: update the Play Accessibility declaration and video (guard now reads scroll events to count Shorts) and redeploy the privacy policy.
- [x] **1.9 (11) on internal testing, 6 Dec (v1.9-11):** Recents pause + cumulative pass timer, home usage trio + category drill-down + default exclusions, Yoga wallpaper + lock line + daily intention, animated Shorts counters. Priority 2. Not yet checked on a phone; phone checks are in each section below.

- [~] **N1 Monochrome icons.** Merged (fca11ed, opencode): the app's monochrome layer on Android 13+, otherwise a greyscale icon; per profile; cached; Appearance → App icons; also in onboarding. Phone check left.
- [~] **N2 Planned breaks.** Merged (ad25baa, Codex; finished by Claude): at least 2 h ahead, up to 4 h, 2 a week free, ending early is free and making a break longer costs resistance, Shorts only if included, home line, a notification 10 min before the end, Usage marks break time. Suggested on Time's up, the pause after the 3rd resist, the block card (strict mode only, so Watch anyway stays) and Friday evenings (I25). DB version 9 with a migration. Phone check left, including an upgrade from 1.7 (database 8 to 9).
  - It starts at least 2 h after it's created and lasts at most 4 h. Up to 2 a week (free), more with Pro.
  - During a break, limits and the pause are relaxed for the apps you choose (all distracting apps by default). Shorts and Reels stay blocked unless you include them.
  - You can end a break early at any time. Making it longer while it runs costs resistance, like loosening a rule.
  - Home shows "Break · Movie night · until 11 pm".
  - Suggest a break where it's needed: the Time's-up screen, the block card, the pause after the third resist of the day, and on Friday evening when weekend usage is usually high. The suggestion prefills the next Saturday evening.
- [~] **N3 Onboarding v4** (docs/plans/onboarding-v4.md). Built 22 Nov: Hello (hold to begin), What for (up to 3, saved in `TimeFor`), Mirror (week plus year view), Pace (Gentle, Balanced or Strong; Customise adds allowance and nudges), Feel it (the real pause in demo mode), Make it yours, Switch it on (home, reminders, Modes greyscale for Strong, Shorts), Promise (hold 2 s). People who finished v3 see What for and Promise only. Breaks and the icons switch are wired. Phone check left.
- [~] **N4 Greyscale through Android Modes.** Built (0291278); phone check on Android 15+ left. On Android 15+, a Yoga mode (`AutomaticZenRule` with `ZenDeviceEffects.setShouldDisplayGrayscale`) turns the whole phone grey without a computer. It needs Do Not Disturb access, which the user grants in Settings, and silences nothing. Android 14 and older keep the adb permission or launcher-only grey. Status: docs/plans/greyscale-modes.md.
- [~] **N5 Animated flame.** `FlameDrawable` is in the pill, tinted with the look's ember colour and still when animations are off. Phone check left.
- [~] **N6 Shorts count across apps.** Merged (22195d1, Codex): one count across YouTube, Instagram, WhatsApp Status and browsers, a hashed caption fingerprint (no text kept), 1.5 s between counts, blocked opens not counted. Pill: "14 Shorts today · 6 min left". Tapping it opens Usage → Shorts today (by app and hour). Disclosure and privacy policy updated; **the Play Accessibility declaration must be updated** (it now also listens to scroll events). Phone check left: make sure a like count or a Subscribe button changing within one video doesn't count it twice.
- [~] **N7 Usage screen redesign.** Founder's pick (22 Nov): B's header (all-phone total, then the distracting part, plus the hourly chart); then A (time left against the allowance, where the time went, distracting apps with opens, other apps). An **Insights** chip shows longest stretch, pickups and their spacing, first look, most opened, and the hardest 3 hours (from `UsageMoments`, unit-tested). Built; phone check left.

- [~] **L-bypass. Recents bypass.** Merged (Codex, `OutsideLaunchPolicy`, design in docs/plans/recents-bypass.md): an app opened from Recents, a notification or another app now gets the same pause, pass, urgent and break rules as from the drawer (guard service sends Home, then `ACTION_GATE_APP`). 3 s grace after Yoga launches, 10 s between gates. Toggle: Focus settings. Needs the accessibility service on; with it off there is no gate. Phone check left.

- [~] **L-pass. Cumulative pass + time left.** Built by Claude (Codex was at its limit; docs/plans/cumulative-pass.md): a pause pass is minutes of use, not a clock. Minimise at 5 of 15 min and reopen: 10 left, no pause. Outer cap: 3x the minutes (at least 1 h), never past midnight. A timer pill shows the time left over the app (appended to the Shorts/value pill when that shows), drains, warms in the last 20%, pulses in the last 2 min, seconds in the last 10 s; toggle in Focus settings. Counting needs the accessibility service; without it the pass is a clock as before. When the minutes are spent: notification, and the pause again if "Pause apps opened elsewhere" is on. Phone check left.

## M. Emotional gaps: complete before launch (22 Nov 2026)

Why: [docs/research/emotional-gap-analysis.md](docs/research/emotional-gap-analysis.md). Yoga is strong at the craving moment and weak before and after it. Grades (C1–C4) set who builds each item; see the global delegation rules.

**Ship gates (already tracked above; they come first):** update the Accessibility declaration and video, redeploy the privacy policy, check 1.5–1.7 on a phone, the name check, and D2.

### M-1: ship with 1.8 (small, uses data Yoga already has)

- [ ] **M1 Echo the intention** (C2). When a pass or timebox has a purpose, the time-up notification and the guard card say "Your 10 min for *reply to Priya* are up · Done". Done goes home. No purpose: today's text stays.
- [ ] **M2 Fresh start after a bad day** (C2). The morning note also shows after a heavy day, with one kind line and no numbers in red: "Yesterday ran long. Today starts fresh · 2 h allowance". Never shame words ("failed", "wasted"). The tone rule goes into docs/design/brand.md.
- [ ] **M3 A forgiving streak** (C2). Count "days within allowance, 5 of 7" in place of consecutive days; one missed day a week doesn't break it. Show it on the morning note and on Usage. `InsightEngine` streak.
- [ ] **M4 Time taken back** (C3). Keep the onboarding 7-day average as the baseline. Usage and the morning note show the running total, "14 h back since you started (₹X)", using value of time when it's on. Quiet milestones at 1 h, 10 h, 1 day and 1 week, one line each, never confetti.
- [ ] **M5 Instead** (C3). Pick up to 3 "rather do" items, either apps (Kindle, Duolingo, a call to Mom) or plain text (a walk). They show on the pause and the block card as one-tap choices; choosing one counts as a resist. Prefill from installed reading, music and learning apps; remember recent text entries as chips. Ask once at the end of onboarding, skippable.
- [ ] **M6 End-of-trial recap** (C2, I24). Three days before the end and on the last day: what Pro did ("Blocked Shorts 41 times · 6 h back · 3 focus sessions"), what stays free, and the prices. No countdown pressure. After the trial, free features keep working without nags.
- [ ] **M7 Next event line** (C2, P5). The next calendar event under the date, with optional READ_CALENDAR asked at the moment it's needed. Eases "I'll miss my meeting".

### M-2: right after launch (1.9)

- [ ] **M8 Weekly letter** (piece G plus S4). A Sunday "letter" with time back, the best day, and one suggestion. Free in the app per D2. An optional share card (an image made on the phone).
- [ ] **M9 Buddy share** (C2, S5). Pick one contact; on Sunday Yoga drafts the summary into the share sheet. No accounts and no server.
- [ ] **M10 Pause by reason** (C2). The pause offers "Bored · Stressed · Habit · Need it". Bored offers Instead, Stressed a 30-second breath, Habit a "close" action, Need it the normal hold. Keep the counts on the phone and feed them into the weekly letter.
- [ ] **M11 Opens-per-day limit** (C3, uses piece H signals). For checkers: "Instagram 10 opens a day"; the 11th open gets the pause with the count.
- [ ] **M12 Gestures** (C1, P2). Double-tap to lock (through Accessibility, no device admin) and swipe left or right to a chosen app.
- [ ] **M13 Today's three and the calm first hour** (C3, P4 plus S3). Up to 3 intentions under the clock; for the first 30 min after the first unlock, home shows only these and essentials.
- [ ] **M14 What Yoga read today** (C2). Settings → Privacy: today's guard actions as plain lines ("Blocked Shorts 4×, read nothing else"). It answers the Accessibility worry.

### M-3: later (larger, or needs a new Play declaration)

- [ ] **M15** Facebook Reels and Snapchat Spotlight blocking (needs a declaration update).
- [ ] **M16** Website and adult-content blocker (P6).
- [ ] **M17** Wind-down message at bedtime plus the I9 introduction.
- [ ] **M18** Focus sounds (P9). Skip leaderboards, redeemable points and uninstall locks (see the analysis).

## Phone checks still open

- [x] 1.4 (5) on internal testing, 10 Nov (v1.4-5): onboarding v3, home display styles, work apps.
- [x] 1.4.1 (6) on internal testing, 10 Nov (v1.4.1-6): startup flash and Week bars fixed.
- [x] Onboarding v3 short run for v2 users, checked on the moto g31: "Your last 7 days" and the Shorts step with its image.
- [x] Onboarding v3 short run finished on the moto g31 (10 Nov): the display choice with real numbers, Done, and the chosen style on home.
- [ ] Onboarding v3 still to check: the value-of-time step and the full replay (Help → Replay setup).
- [x] Home display styles checked without an allowance (Number on home, all previews). Fixed: the startup flash of 'Allow Usage Access' and empty '+' dock slots; Week bars readable.
- [ ] Home display styles with an allowance set (Line hairline, Ring fill, Week allowance line).
- [ ] Work apps: needs a phone with a work profile (the moto g31 has none). Check paused, then turn on and open.
- [ ] **Accessibility declaration + video:** learning videos and WhatsApp Status changed what guard reads (disclosure updated in dc4a0e6). Update the Play declaration and video before the next open-testing or production release.

- [x] Home gestures (7f44eec), checked on the moto g31: touch and hold on empty home opens the Home sheet; Home on a calm home opens the drawer with the keyboard; Home with a sheet open only closes it; typing "calc" opens Calculator; Home from an app returns to plain home.
- [ ] Home gestures still to check: the "Add apps to home" picker (check marks, Done, a full-home message) and Appearance → Search → "Open the only match" turned off.

- [x] Sheets opened half-expanded and hid taller sheets' buttons (Timebox Start) below the screen. All sheets now open fully (fde118d).
- [ ] Pause screen, sheets, light mode, and the Stone and Midnight Sage looks on the release build.
- [ ] Usage screen labels (534eef2): "on distracting apps" and "in all apps" lines, Today and Last 7 days.
- [ ] Review moments (ebd4bc6) with `--ez review_fake true`: R1 after turning on Shorts from an introduction; Help → Send feedback; "What didn't work?" after turning the pause off.
- [x] 1.5 (7) on internal testing, 11 Nov (v1.5-7): a way through Shorts/Reels and the pause, resistance when loosening, review moments, feedback. Emulator check: pause wait, chips, hold, pass, Keep-it sheet.
- [ ] 1.5 on a real phone: "Watch anyway" on the block card, the resist screen, a pass on YouTube and on Instagram (pill, expiry, "Your N minutes are up"), strict mode and "ends tomorrow", the pause time-up notification, TalkBack on the hold buttons.
- [ ] Privacy policy now mentions passes and "not now" counts: redeploy yogaphone.tuwi.in before the next open-testing release.
- [x] 1.6 (8) on internal testing, 12 Nov (v1.6-8): WhatsApp Status block, learning videos, plus 1.5's features. Checked on the moto g31: What's new, Status row and loosen sheet, pause (opens, resisted, pass, time-up notification), Send feedback. Fixed on the phone: empty feedback To field; keyboard covering the pause's first hold.
- [ ] WhatsApp Status on a phone with WhatsApp: confirm the Status viewer is blocked and chats, calls and in-chat videos are not; check the real view ids (`ShortsDetector.whatsappStatusIds`).
- [ ] Turn off `svc power stayon` on the founder's phone. Wait until the founder frees up the phone.

## Yoga wallpaper and lock-screen line (openspec/changes/add-lock-and-wallpaper)

- [~] **W1** Yoga wallpaper (home + lock, opt-in), lock-screen line, daily intention with recent chips: implemented by Claude (Codex hit its limit); testDebugUnitTest and assembleRelease pass; phone checks below open.
- [ ] Phone check, W1 (real phone, no emulator): turn on Yoga wallpaper from the card and read the "replaces your wallpaper, can't be restored" wording; home, an app switch and Recents show no colour flash.
- [ ] Phone check, W1: switch look (Obsidian, Stone, Sage) and light/dark; home and lock wallpapers follow once.
- [ ] Phone check, W1: set an intention on home (chips show the last 3, newest first); lock screen shows it below the clock; next day it falls back to the morning note, then the date.
- [ ] Phone check, W1: allowance left is off by default; turning it on adds "· N min left" and nothing else leaks.
- [ ] Phone check, W1: turn the feature off and set another default home: Yoga stops touching the wallpaper. If the lock flag is ignored by the phone, the explanation shows.

## Shorts counter styles

- [ ] Phone-check all five styles animate and match the approved preview.
- [ ] Phone-check the badge count rolls up and the icon flares on every increment.
- [ ] Phone-check milestone cards appear at 10, 25 and 50 once per day, including after a service restart.
- [ ] Phone-check sound is off by default and plays only when the ringer and media volume allow it.
- [ ] Phone-check Android animations off shows a static counter frame.
- [ ] Phone-check the style and Off/Subtle/Full sound picker in onboarding and Guard settings.
