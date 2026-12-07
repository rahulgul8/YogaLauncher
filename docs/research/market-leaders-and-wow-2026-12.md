# Market leaders, gamified entrants, and one wow factor

Date: 7 December 2026. Read first, not repeated here: `commercial-audit-2026-12.md`, `competitors.md` (7 Nov), `emotional-gap-analysis.md`, `feature-roadmap.md`, TODO.md section P.

Labels: **[Observed]** = a cited source says it. **[Inference]** = my judgement. **[Not found]** = searched, nothing reliable. No installs, revenue or conversion figure is estimated by me.

Search limits: web search only (no Reddit, TikTok, Play chart or Sensor Tower access). So "growing fast" is judged from press, Product Hunt and store listings, not from chart ranks. Several fetches failed (Fast Company 403, Play listing is JavaScript-only). Vendor blogs (Habit Doom, Unstar) are competitors; treated as weak.

---

## 1. Recommendation in one paragraph

Build **"Earn your scroll"**: when Yoga's guard blocks Shorts/Reels/Status, the "way through" can be paid for with **steps** (walk 500 steps, get 10 minutes) instead of only waiting and holding. Steps come from the phone's own step counter, on-device, with one ordinary runtime permission. It makes the guard demo in seven seconds, it is the one gamified idea that reuses what Yoga already built (the resisted way through), the pattern is proven by a wave of 2026 apps but is almost all iOS, and the Android entries I found are whole-app blockers rather than "keep the app, kill the feed" [Inference]. Free: walk-to-unlock at the default rate for the three surfaces. Pro: your own rates, a daily "feed bank" cap, strict mode that makes walking the only way through, and history. Two weeks, C2–C3. Keep the "Not today" way through so it never traps anyone. Do not add leaderboards; a two-person pact is the only social piece worth building later.

---

## 2. Top players by traction

All counts are ranges from Play unless said. For the table of prices, see `competitors.md`; only new or changed facts are added here.

| App | Traction [Observed unless marked] | Hook in one line | Praised for | Uninstall / complaint | Price | Works on Android without heavy permissions? |
|---|---|---|---|---|---|---|
| **minimalist phone** | 5M+ Play installs, 51.6K ratings (competitors.md, Play, 7 Nov); 4.6 from 52K reviews US, updated 30 Nov 2026 (audit §13). Revenue **[Not found]** | Text launcher plus short-video, app and site blocking that works even if not your launcher | Sharp cut in screen time; "works because it's boring" | Paywall early, features removed until you pay | ~$4.99/mo, ~$21 yr, ~$30 lifetime on Android in Mar 2025; iOS $19.99/$39.99 yr, $59.99/$89.99 lifetime | No: Accessibility |
| **Opal** | Android app first uploaded 30 Apr 2026 ([APKMirror](https://www.apkmirror.com/apk/opal-the-focus-company/opal-screen-time-limit-timer/opal-screen-time-limit-timer-2-07-00-release/)); Play 500K+ installs ([AppBrain](https://www.appbrain.com/dev/Opal%3A+The+Focus+Company/), Apr 2026). Own claim "500 Million hours saved" as of Aug 2026 ([App Store](https://apps.apple.com/app/1497465230)), unverified. Revenue: only unverified third-party estimates (audit §4) | Uninterruptible focus sessions, polish, score | Strong blocking, brand | Price; Android is new | US$19.99/mo, $99.99/yr, $399 lifetime (iOS/web) | No: Accessibility + usage |
| **one sec** | 1M+ Play, 46.5K ratings (7 Nov) | A breath before an app opens | Simple, cross-platform | Tapped through as habit; $20/yr feels steep; sometimes stops intercepting until reopened ([Unstar blog](https://unstar.app/fr/blog/opal-forest-freedom-one-sec-jomo-screen-time-apps-ranked-2026), competitor, unverified quotes) | Free for 1 app; ~$19.99/yr | No: Accessibility |
| **ScreenZen** | 1M+ Play, 35.8K ratings (7 Nov) | Free friction: growing wait, limits | Free, clean | Delay can be waited out | Free, tips | No: Accessibility |
| **Regain** | 5M+ Play, 228K ratings (7 Nov) | Study timer, blocking, focus rooms | India reach | See `regain.md` | ₹199/mo, ₹999/yr list | No |
| **Niagara** | 10M+, 261K ratings (7 Nov) | Polished one-handed launcher | Polish, small price | Charging for looks "feels egregious" (audit) | ₹140/yr, ₹420 lifetime | Yes (launcher) |
| **Olauncher** | 1M+, 84.6K ratings, free (7 Nov) | Free, text-only, open source | Free, calm | Missing widgets | Free; Pro Launcher ₹499–1,999 | Yes |
| **AppBlock** | **[Not found]** this round. Audit lists $89.99 lifetime | General configurable blocker | — | — | — | No |
| **Jomo** | **[Not found]** | Screen-time limits (iOS first) | — | A $34.99 charge after trial and a setup bug (Unstar blog, weak) | ~$35/yr | n/a |
| **Brick (hardware)** | Sales **[Not found]**. $59 NFC puck ([Fortune, 13 Feb 2026](https://fortune.com/2026/02/13/analog-gen-z-phone-addiction-bloom-brick-app-blockers-dumb-phones-social-media/)); "Brick" reviewed by Tom's Guide, NBC, Vice | Tap a physical object to lock/unlock your distractions | Adds a real obstacle vs a passcode; keeps calls/messages | Efficacy doubts; skepticism of influencer posts (Fortune) | $59 | Mostly iOS-first [Inference] |
| **Bloom (hardware)** | Cofounder says 60,000+ sold (Fortune, **self-reported**) | $39 steel card you tap to lock apps | Same | Same | $39 | — |
| **Android 17 Pause Point** | Stable Android 17 shipped 16 Jun 2026 without it; arrived in QPR1 on Pixels 15 Sep 2026; an August report said Pixel 11 only, later coverage says wider ([Beebom](https://gadgets.beebom.com/news/android-17-qpr1-stable-update-rolls-out-to-eligible-googe-pixel-phones), [Android Authority](https://androidauthority.com/android-17-pause-point-digital-wellbeing-pixel-11-exclusive-3700872)); scope **unconfirmed** | 10-second delay before "distracting" apps | Free, built in | Pixel/OEM-limited for now | Free | Yes (OS) |

Reading: the paid, Android-proven categories are **blocking that holds** and **short-video blocking** [Inference, consistent with the audit]. The physical-key devices show people will pay $39–59 for an obstacle they chose, and that the obstacle is itself the thing they film.

New "keep Reels, kill the feed" Android apps also exist: Scrolln't (free, Accessibility, escalating delay, math challenge to give up, "roast" lines; [Product Hunt](https://www.producthunt.com/products/scrolln-t)), Shortstop (free, open source, five surfaces), Scrolless, Focsy, Decafly ([Play listings](https://play.google.com/store/apps/details?id=com.scrolless.app), [roundup](https://dev.to/astraedus/best-free-app-blockers-for-android-2026-2eo2)). No independent review data for them. **The wedge alone is getting crowded**; it needs a second hook [Inference].

---

## 3. Gamified and new entrants, 2025–2026

| App | Platform | Hook | Traction evidence | Why people share it | Complaints | Price | Android-light? |
|---|---|---|---|---|---|---|---|
| **Focus Friend** (Hank Green) | iOS + Android | Cute creature; focus timer blocks distractions while it runs | Reached #1 on the US App Store; 740K downloads at time of Fast Company writing (date not shown); 100K+ Play at the time of the surge ([Fast Company](https://www.fastcompany.com/91388304/focus-friend-app-store-hank-green-bria-sullivan), [AOL/Independent](https://www.aol.com/youtuber-hank-green-adorable-app-190736202.html)) | Creator with a big audience, adorable creature, cheap to screenshot | **[Not found]** | Free + IAP | Needs blocking permissions on Android |
| **Island** | Platform not stated | Farming game; meeting screen-time goals raises a "credit score" and grows the farm; does **not** block ([TechCrunch, 16 Nov 2026](https://techcrunch.com/2026/11/16/island-is-a-new-screen-time-app-that-turns-staying-off-your-phone-into-a-game/)) | YC company, launched Oct 2026. Company-reported: DAU/MAU 51%, day-30 retention 49%, 82% stop at the limit. No installs given. Marketing planned | Visit friends' islands, group challenges, pair with a friend (both suffer if one goes over). "Carrot not stick" | None reported | Free; $39.99/yr for per-app limits | Not stated |
| **Mochiverse, Uuumi, Palli, ZenPaw** | mostly iOS | Pet/creature grows with phone-free time; Mochi dies if starved ([Product Hunt](https://www.producthunt.com/products/mochiverse)) | Product Hunt listings only; no traction numbers | Cute, collectible | **[Not found]** | — | — |
| **Walk/rep-to-unlock apps**: Digital Carrot, StepBloc, Steppin, TouchGrass, WalkLock, **Walkly**, WeWard (Walking Mode, Jul 2026), FitScroll, EarnScroll, DoomStroll, 2fit2scroll | Mostly iOS; **Walkly, Digital Carrot, WeWard and 2fit2scroll are on Android** ([TechCrunch, 1 Aug 2026](https://techcrunch.com/2026/08/01/apps-that-help-you-break-free-from-doomscrolling-and-get-active/), [App Store search](https://apps.apple.com/us/app/id6762100402)) | "Move to unlock": 100 steps = 1 minute (Steppin); 500 steps = 15 min (DoomStroll); photo of grass (TouchGrass) | Press roundup only; no ranks or installs. At least a dozen near-identical iOS listings in 2026 suggest a copycat wave [Inference] | Physical, visible, funny to film (grass photo, push-ups on the floor) [Inference] | **[Not found]** | Free to $5.99/mo or $49.99/yr (TouchGrass) | Steps: yes. Reps by camera: heavier |
| **Bloom / Brick** | iOS + Android | See §2 | See §2 | Physical object; Gen Z "analog" trend (Fortune) | Efficacy doubts | $39–59 | NFC |
| **BePresent** | iOS (App Store) | Friend groups, challenges, redeemable points | In emotional-gap-analysis | — | Pressure fades, invites cheating | — | — |
| **Habit Doom, Unstar, CursedScreen, Blank Spaces, Clearspace** | Mostly iOS | Various | Habit Doom and Unstar are vendor blogs. CursedScreen **[Not found]**. Blank Spaces is iOS only (competitors.md). Clearspace: reviews on a third-party aggregator say it asks for reviews in place of the pause and the free version lets users switch apps in strict mode (one source, weak) | — | — | — | — |
| **AI-coach apps** | — | — | **[Not found]** a screen-time product with traction; not recommended | | | | |

Why people share (pattern across the evidence) [Inference from the above]:
1. **A cute or funny object you can film**: a creature, a grass photo, a physical card.
2. **A creator or story** (Hank Green; two students and a steel card).
3. **A visible, bounded rule**: "500 steps = 15 minutes" is a sentence that fits in a caption.
4. **Kindness**: Island markets "carrot, not stick" and explicitly contrasts it with lockouts.

Why users leave (limited evidence) [Inference]: lockouts that interrupt real tasks (Island's own pitch), paywalls and surprise charges (Jomo, minimalist phone), rituals that become tap-throughs (one sec), pets that die (guilt).

**TikTok, Reddit and Play-chart virality: [Not found]** for every app above except Focus Friend's App Store #1. Treat "growing fast" for the others as unproven.

---

## 4. Five candidate wow factors

Scores 1 (poor) to 5 (best). Build size is C-grade (lower is cheaper). Risk: higher score = safer. All judgements are [Inference] except where cited.

| # | Candidate | 7-sec demo | Shareable | Fits guard | Build | Play risk (safe=5) | Pay | Total (build inverted) |
|---|---|---|---|---|---|---|---|---|
| A | **Earn your scroll**: pay the way through with steps | 5 | 4 | 5 | C2–C3 (4) | 4 | 3 | 25 |
| B | **Feed-free companion** that grows (Island / Focus Friend style) | 5 | 5 | 3 | C3, needs art (3) | 5 | 2 | 23 |
| C | **Yoga Key**: tap any NFC sticker/card to arm or release strict mode (Brick/Bloom, no hardware to sell) | 5 | 5 | 4 | C2 (4) | 4 | 4 | 26 |
| D | **Time taken back receipt + share card** (audit P4/P8) | 3 | 4 | 5 | C3 (3) | 5 | 3 | 23 |
| E | **Pact**: one friend, shared streak, no server (invite and weekly check through share sheet) | 3 | 4 | 3 | C3–C4 (2) | 4 | 2 | 18 |

Notes:
- **C scores highest on paper but has a hardware gap**: NFC is absent from many mid-range Indian phones (the founder's test phone is a moto g31; I did not verify its NFC) [Inference, unverified]. It needs the user to own a tag. It also leans toward "can't be undone" locks, which the earlier notes rejected. Keep it as a **later Pro add-on**, not the headline.
- **B** has the best press evidence (Focus Friend #1, Island's retention claims) but the audit said stop decoration, it needs art, and Island's pet loop is the most copied thing in the field. Its payment case is weakest.
- **D is already planned** and is the *proof* layer; A feeds it (steps earned and minutes spent become the receipt).
- **A vs C**: A works on every phone, needs no purchase, demos in one clip, and uses code that exists (the resist screen and 5/10/15-minute pass).

## 5. Pick: A, "Earn your scroll"

### What the user sees
1. They open YouTube Shorts. Yoga's block card appears as today.
2. The card gains a second path: **"Walk 500 steps → 10 minutes"** with a live ring that fills as they move (phone in pocket). Beside it, today's balance: **"Feed bank: 7 min earned, 3 min left"**.
3. Steps taken earlier in the day count. Walk to the shop and your bank is full when you sit down. This is the part people will film.
4. Reaching the target plays a short sound, the card opens the pass, and the existing counter shows minutes left.
5. **Always present**: "Not today" and the current resisted way through. Walking is an option, never a cage. Copy never says "lazy", "failed" or "you didn't": "Walk to earn it" and "Nothing earned yet".
6. Weekly line (feeds P8): "You walked 31,200 steps and spent 42 minutes in the feed."

### Free vs Pro
- **Free:** walk-to-pass for all three surfaces at the default rate (500 steps = 10 min), the daily step total, and the existing resisted way through.
- **Pro (commitment, as the audit prescribes):** set your own rate and daily cap; **walking-only mode** (strict: no other way through); schedules ("after 9 pm walk double"); history and the weekly letter; Pro makes the receipt shareable.

### Store line and screenshot
- Tagline: **"Walk 500 steps. Earn 10 minutes of Shorts."** Sub-line: "Turn off the feed, not the app."
- Screenshot 1: YouTube Shorts blocked, ring filling, "412 / 500 steps". Screenshot 2: feed bank. Screenshot 3: weekly receipt.
- 7-second clip: open Shorts → blocked → shoe-tap/walk → ring completes → Shorts plays with the counter.

### On-device, permissions, policy
- Source: the Android step-counter sensor, which needs the `ACTIVITY_RECOGNITION` runtime permission on Android 10+ and is not a restricted permission **[from Android documentation knowledge; not re-fetched this session. Verify in week 1]**. No Health Connect, Google Fit, GPS, camera, or account.
- Steps stay on the device. Add one line to the privacy policy and "no data collected" stays true for Data safety; confirm in Play Console before release.
- Accessibility declaration is **not widened** (guard reads nothing new). Ship after P1 is settled.
- Cheating (shaking the phone): do not police it. Use a plausible rate cap; the user is only fooling themselves, and policing creates the shame the founder rejects.

### Two-week plan (C2–C3, one Codex piece plus review)
| Days | Work |
|---|---|
| 1–2 | Design note + OpenSpec change. `StepBank` (pure Kotlin: baseline per day, earned minutes, spent minutes, reboot handling for the sensor counter, daily reset). Unit tests. |
| 3–5 | Sensor listener in an existing foreground/long-running component or periodic reads at guard events (avoid a new always-on service); permission flow in the "way through" and Settings. |
| 6–8 | Block card UI: ring, bank, "Walk" path beside the existing pass; wire to the pass system (5/10/15 min). |
| 9–10 | Pro gating (rate, cap, walking-only), settings, copy pass for tone. |
| 11–12 | Weekly line + share card hook into P4/P8; store screenshots and a 7-second clip. |
| 13–14 | Device checks on the founder's phone (guard on YouTube, Instagram, WhatsApp; reboot; battery saver), Data-safety and privacy-policy text, internal-testing release. |

Proving commands: the project's unit tests for `StepBank`; guard flows verified by the founder on a real device (no emulator).

### Leaderboard stance
Keep it: **no public leaderboards, no points with real rewards** (emotional-gap-analysis). The evidence for social pull is Island's friend pairing, not rankings. If a social piece is wanted after launch, build the one-friend **pact** (candidate E) with no server: the weekly receipt shared through the share sheet.

### Risks
- Press and Play evidence for walk-to-unlock is on iOS and is a **copycat wave** [Inference]; the differentiator must be "only the feed, not the app" and the free default.
- Sensor drift after reboot and battery savers on Xiaomi/Samsung; the same background-kill issue Scrolln't documents.
- Weak spot in this research: no data on whether walk-to-unlock users keep the app after the novelty. Island's day-30 figure is the company's own claim for a different loop.
- Instrument it: P2 analytics events (`walk_pass_started`, `walk_pass_earned`) decide whether to keep the feature after the first cohort.

---

## 6. Sources (all read or returned by search on 7 Dec 2026)

- [TechCrunch, Island, 16 Nov 2026](https://techcrunch.com/2026/11/16/island-is-a-new-screen-time-app-that-turns-staying-off-your-phone-into-a-game/)
- [TechCrunch, apps to break free from doomscrolling and get active, 1 Aug 2026](https://techcrunch.com/2026/08/01/apps-that-help-you-break-free-from-doomscrolling-and-get-active/)
- [Fortune, Bloom and Brick, 13 Feb 2026](https://fortune.com/2026/02/13/analog-gen-z-phone-addiction-bloom-brick-app-blockers-dumb-phones-social-media/)
- [Fast Company, Focus Friend](https://www.fastcompany.com/91388304/focus-friend-app-store-hank-green-bria-sullivan); [AOL/Independent](https://www.aol.com/youtuber-hank-green-adorable-app-190736202.html)
- [Product Hunt: Mochiverse](https://www.producthunt.com/products/mochiverse); [Scrolln't](https://www.producthunt.com/products/scrolln-t)
- [AppBrain: Opal](https://www.appbrain.com/dev/Opal%3A+The+Focus+Company/); [APKMirror: Opal 2.07.00](https://www.apkmirror.com/apk/opal-the-focus-company/opal-screen-time-limit-timer/opal-screen-time-limit-timer-2-07-00-release/); [Opal on the App Store](https://apps.apple.com/app/1497465230)
- [Beebom: Android 17 QPR1](https://gadgets.beebom.com/news/android-17-qpr1-stable-update-rolls-out-to-eligible-googe-pixel-phones); [Android Authority: Pause Point and Pixel 11](https://androidauthority.com/android-17-pause-point-digital-wellbeing-pixel-11-exclusive-3700872)
- [DEV: best free app blockers 2026](https://dev.to/astraedus/best-free-app-blockers-for-android-2026-2eo2) (vendor-written); [Unstar blog](https://unstar.app/fr/blog/opal-forest-freedom-one-sec-jomo-screen-time-apps-ranked-2026) (competitor)
- Earlier repo studies: `competitors.md` (Play data, 7 Nov 2026), audit §13 (minimalist phone, 7 Dec 2026).

**Not done / worth a browser-capable pass:** Play chart ranks, Reddit and TikTok traction, fresh 1-star reviews for Opal/Clearspace/Walkly, Play listing details for Walkly and 2fit2scroll, Android docs check on `ACTIVITY_RECOGNITION`, NFC coverage on target phones.
