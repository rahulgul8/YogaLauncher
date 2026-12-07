# YogaPhone: commercial product audit and market readiness

Date: 7 December 2026. Written as an outside auditor, not as the developer.

**How this was checked**
- **Code:** `main` at a4b72e6 (1.9, version code 11), about 22,800 lines of Kotlin.
- **Project notes:** TODO.md, docs/launch, docs/research and docs/plans.
- **Competitor study:** docs/research/competitors.md from 7 Nov 2026, with fresh web searches on 7 Dec 2026.
- **Not done:** no hands-on device session. This project's rule is no emulator, and the founder's phone is in use. Every statement about behaviour comes from the code, unless it is marked "per notes".

The brief that was pasted stops partway through section 8, at "7. Experiencing the first distraction prevention intervention". Sections 1–8 are covered here. A recommendation and a 90-day plan are added at the end, because the brief's stated goal needs them.

Labels used below:
- **[Observed]** means a source or the code shows it.
- **[Inference]** means my judgement.

---

## 0. The verdict in one page

1. **Yoga has a real selling point, but it is buried.** The guard turns off YouTube Shorts, Instagram Reels and WhatsApp Status, while YouTube, Instagram and WhatsApp keep working. It works anywhere on the phone, not only from Yoga's home screen, and it includes a "way through" that has resistance built in. This is the one feature that solves the customer's problem rather than measuring it. Customers already pay for it elsewhere: minimalist phone, Opal and Pro Launcher all sell short-video blocking [Observed, competitors.md]. Yet the store listing and the website lead with "a calm, minimal home screen" [Observed, docs/launch/play-listing.md, web/site/index.html]. That is the same promise Olauncher makes, and Olauncher is free and open source.

2. **The biggest weakness: a large product with no market evidence.**
   - It has more than 20 features: 3 looks, widgets, profiles, value of time, the live pill, learning videos, wallpaper, five animated counter styles, and more.
   - It has no public users yet. 1.9 (11) is on internal testing, and the first open-testing review was sent on 8 Nov, with no confirmed outcome in the notes.
   - It has **no product analytics at all** [Observed: build.gradle.kts has no analytics or crash-reporting SDK; there is only a local crash log]. Onboarding completion, activation, trial-to-paid conversion and retention are all invisible. The brief's main goal cannot be managed without them.

3. **The free mindful pause is about to be everywhere.** Android 17 adds "Pause Point" to Digital Wellbeing: a 10-second pause before an app opens, with a breathing exercise, a timer and a suggested alternative [Observed, Android Authority / Gadget Hacks, 2026]. Yoga's pause cannot be what people pay for.

4. **Using Yoga as the home screen is a barrier, not the reason to buy.** Asking people to change their default launcher is the largest switching cost in this category. The guard already works without the launcher. Yoga's mindful pause does not: it only fires for apps opened from Yoga's home screen. J5 (pause apps opened anywhere) is still waiting on Play approval. So the strongest feature needs no launcher, and the weakest one does.

**Recommendation:**
- Position Yoga as **"the short-video blocker that keeps your apps"**, with a calm launcher as the optional premium home, not as "a mindful launcher".
- Make the paid tier about **commitment**: strict mode, schedules, open limits, more surfaces, and a "time taken back" report. Stop charging for looks and widgets.
- Before spending on growth, add privacy-first funnel measurement, settle the Play Accessibility review, and clear the name.

---

## 1–2. The task, restated

The goal is installs, then activation, then paid conversion, then retention, then reviews. Each recommendation below names the step it moves.

## 3. What exists today

Status key:
- **Built** means it is in the code and in a release.
- **Phone check open** means it is built but the founder's device checks are still open in TODO.md.
- **Planned** means it is in TODO.md or an OpenSpec change but not built.

| Area | What it does | Status |
|---|---|---|
| Launcher | Text-first home, search drawer, recent searches, open-on-single-match, hide and rename, dock, gestures, work profile, 3 looks × light/dark | Built |
| Usage | Usage Access dashboard: distracting time, total time, unlocks, categories with drill-down, defaults that exclude clock apps | Built; U1 phone check open |
| Allowances | Daily allowance; free gets 1, Pro gets more; reminders; greyscale past the limit | Built |
| Mindful pause | Growing wait, how-long chips, hold to open, a cost line, a time-up nudge (J3) | Built; **only for launches from Yoga's home** (J5 planned) |
| Guard (Accessibility) | Blocks Shorts, Reels and WhatsApp Status; "Watch anyway" pass of 5/10/15 min; resist screen; strict mode; browser surfaces; animated counter with milestones and sound | Built; phone checks open; **Play Accessibility declaration must be updated** (TODO, "Phone checks still open") |
| Focus / Timebox | Focus sessions with schedules and DND, timebox as a foreground service | Built, Pro |
| Quiet notifications | Notification digest through a notification listener | Built, Pro |
| Profiles, widgets, value of time, live pill, learning videos, wallpaper + lock line, daily intention | As named | Built, mostly Pro |
| Insights / weekly | Insights screen; the weekly review (G) and weekly letter (M8) | Insights built; weekly letter planned |
| Introductions engine | Data-triggered suggestions, e.g. "6 h 40 m on YouTube this week · Turn off Shorts" | Built (I1–I5, I8); 15 more planned |
| Review asks | In-app review at good moments, with guards | Built; check open |
| Monetisation | 14-day reverse trial, then Free. Pro is ₹149/month, ₹999/year, ₹2,499 lifetime (US$3.99 / $24.99 / $59.99) | Built; products live in Play (per notes) |
| Free tier (`ProGate`) | Launcher, themes, today's screen time, **Shorts blocking**, basic pause, first allowance | Built |
| Analytics | None | **Absent** |
| Onboarding | 11 steps: Hello, What for, Mirror (your week), Pace, Allowance, Nudges, Feel, Breaks, Yours (look + display), Switch on (guard + default home), Promise | Built |

**Customer journey as built:**
1. Install.
2. 11 onboarding steps. Usage data appears at step 3. The default-home request and guard enabling come at step 10 of 11.
3. A 14-day trial with everything unlocked.
4. A trial-ending card on days 5 to 1.
5. Free tier after that.

---

## 4. Market research (7 Dec 2026; base study 7 Nov 2026)

### Direct competitors: same job, "stop me wasting time on my phone"

| App | Model | What drives it [Observed] | Main complaint [Observed] |
|---|---|---|---|
| minimalist phone | Paywall after a 7-day trial; about $4.99/month, ~$21–30/year, lifetime | Text launcher **plus** short-video, app and site blocking that **also works without the launcher**; 5M+ installs | "I have to pay now?"; features removed step by step until you pay |
| Opal | Subscription; $19.99/month, $99.99/year (iOS); Android version is new | Strong blocking ("uninterruptible sessions"), polish, brand; estimated ~$400–500K a month, **unverified** third-party figures (Adapty, ScreensDesign) | Price; Android is "the first version" |
| ScreenZen | Free, tips only | Free friction on many apps, strict blackout schedules | The delay can be waited out |
| one sec | Freemium, 1 app free; $19.99/year | Intention prompt before opening an app; cross-platform | Low bypass difficulty |
| Regain (India) | Subscription; ₹999/year list price, often discounted to ₹299 | Study timer plus blocking, aimed at Indian students; 5M+ installs | (No India complaint data found) |
| Pro Launcher (Olauncher's developer) | Paid; ₹499–₹1,999 | "Interrupt" plus short-video blocking in a minimal launcher | (Not enough data) |
| **Android Digital Wellbeing** | Free, built in | App timers, Focus mode, Bedtime; **Pause Point in Android 17**; a weekly wrap being tested | Easy to bypass; not available on every OEM's Android |

### Indirect competitors: launchers people choose for looks or calm

- Olauncher: free, 1M+ installs.
- Niagara: freemium at ₹140/year, 10M+ installs.
- Before Launcher: one-time ~$6, with a notification filter.
- KISS and Indistract.

These set the **price anchor for launcher features at near zero, or ₹140–₹420**.

### Patterns across the category

| Pattern | Evidence | What it means for Yoga |
|---|---|---|
| People pay for **blocking that holds**, not for awareness | Opal's revenue estimates; minimalist phone's paywall sits on blocking; trends.vc summarises a field experiment where forced blocking raised output and opt-in blocking showed no effect (teaser only, study not verified) | Pro should sell commitment: strict, scheduled, harder to undo |
| Short-video blocking is now expected | minimalist phone, Pro Launcher, Opal, and Regain's "Strict Mode" | Yoga's "keep the app, lose only the feed" design is good but not unique. Execution and reliability decide it. |
| Paywalls that take features away cause anger | minimalist phone reviews; r/minimalist_phone "I have to pay now?" | Yoga's reverse trial carries the same risk. The end-of-trial recap (M6) is a must, not a nice-to-have. |
| Lifetime plans are wanted, and lifetime buyers fear being cut off | minimalist phone reviews; AppBlock $89.99 lifetime; Unscreen $17.99 | Keep lifetime and promise "lifetime means lifetime" in writing |
| The OS keeps catching up | Pause Point in Android 17; a multi-app timer and weekly wrap in testing | Pauses and reports alone are commodities by 2027 |
| Launcher switching is a barrier | Inference; minimalist phone markets that "blockers work even if not your launcher" | Separate the value from the launcher |

**Not found:** reliable install or revenue numbers for Yoga's segment in India, independent bypass-rate tests, or Brick's revenue. None of these is estimated here.

---

## 5. Target customer

| Segment | Problem severity | How often | Willingness to pay | How easy to reach | Fit with Yoga |
|---|---|---|---|---|---|
| **18–30 heavy short-video users (students and early-career), India first, English-speaking globally** | High: hours a day on Shorts/Reels | Daily | Low to medium in India, medium globally | High: Reels, Shorts, YouTube creators, college groups | **Best**: guard, intro I1/I2, the Mirror step |
| Professionals distracted at work | Medium to high | Daily | **Highest** | Medium: LinkedIn, newsletters | Good: focus, quiet notifications, schedules |
| Exam students | High but seasonal | During exam season | Low; parents pay | High | Regain owns it; founder ruled out study rooms |
| Minimalism enthusiasts | Medium | Daily | Pays one-time, dislikes subscriptions | High: r/minimalist_phone, r/digitalminimalism | Good launcher, but they choose free Olauncher |
| Parents (their own habits) | Medium | Daily | Medium | Medium | Weak: no family features |

**Primary segment: people aged 18–30 who lose an hour or more a day to Shorts, Reels or Status, and who do not want to delete those apps** because they need YouTube, Instagram and WhatsApp for real work. The job they hire Yoga for: *"Kill the endless feed, keep the app."*

**Secondary segment: working professionals** who pay for focus schedules, quiet notifications and strict mode. This is where most of the revenue will come from.

**Category:** don't sell Yoga as a launcher. Sell it as **a short-video and distraction blocker with a calm home screen included.** The launcher is retention glue (a home screen is used 50 or more times a day) and a premium layer, not the reason to install.

---

## 6. Product-market fit: the critical questions

| Question | Honest answer today |
|---|---|
| Why install Yoga over minimalist phone or ScreenZen? | Nothing in the listing tells people. The real reasons are "keep YouTube, lose only Shorts", WhatsApp Status blocking (rare elsewhere, inference), and a way through that is kind, not shaming. |
| Why switch the default launcher? | Weak reason. The calm home screen is pleasant but free elsewhere. Don't make switching a condition for getting value. |
| Why keep using it after 7 days? | The guard keeps working silently. But planned features (weekly letter, "time taken back", forgiving streak, M2–M4, M8) would supply the visible progress, and none is built. **Today Yoga has no felt reason for day 7.** |
| Why pay? | Pro today is mostly comfort: looks, widgets, profiles, value of time, insights. The must-have (Shorts blocking) is free. **The paid tier has no single must-have.** |
| Why recommend it? | "It turned off Reels and I still use Instagram for DMs" is a sentence people share. A share card (M8) would carry it. |
| Better than free alternatives? | Per-surface blocking inside an app beats Digital Wellbeing, which can only time or pause the whole app. That is the defensible part. |
| Solving or tracking? | The guard solves. Most other features track or decorate. |
| Measurable improvement? | Not yet shown to the user. M4 "time taken back" is the missing proof. |

- **Strongest selling point:** surface-level blocking (Shorts, Reels, Status) with a resisted way through, working anywhere on the phone.
- **Biggest weakness:** no evidence loop. There are no analytics, no public users, and no visible progress for the user.
- **Does it deserve to exist in its current form?** As "a mindful launcher", it barely does against free Olauncher and Niagara, and the free Android pause makes it worse. As "keep the app, kill the feed, prove the hours you got back", it does.

---

## 7. Feature audit

Columns:
- **Value:** customer value.
- **Conv.:** effect on conversion to paid.
- **Ret.:** effect on retention.
- **H/M/L:** high, medium or low.

| Feature | Value | Conv. | Ret. | Verdict | Why |
|---|---|---|---|---|---|
| Guard: Shorts / Reels / Status block | H | M (as the hook) | H | **KEEP, lead with it** | The real job. Reliability on each app update is the main risk: view IDs change. |
| Way through with resistance + strict mode | H | **H** (strict) | H | **IMPROVE**: make strict mode, schedules and "no way through after 10 pm" Pro | Commitment is what people pay for |
| Browser surfaces (Shorts in Chrome) | M | M | M | KEEP | Closes the obvious loophole |
| Text launcher, search, dock, gestures | M | L | H (glue) | KEEP, free | Parity. Retention glue, not a selling point. |
| Mindful pause (launcher-only) | M → L (OS has it) | L | M | **REDESIGN**: build J5 so it works anywhere, and add pause-by-reason (M10) and "Instead" (M5). Otherwise demote it. | Android 17 Pause Point makes the bare pause a commodity |
| Usage dashboard and categories | M | L | M | KEEP, simplify | Tracking only. Use it to power M4. |
| Allowance + reminders + greyscale past the limit | M | M | M | KEEP | Clear promise ("2 h a day") |
| Introductions engine (I1–I5) | H | M | H | **KEEP, extend** | Data-triggered offers are good activation design |
| Review asks at good moments | M | – | – | KEEP | Reviews drive installs |
| 14-day reverse trial | – | H | – | **IMPROVE**: ship M6 recap; consider 7 days | Category anger at features being taken away |
| Focus / Timebox / DND schedules | M–H (pros) | M | M | KEEP as Pro, **merge into one "Focus" concept** | Two near-identical concepts confuse people |
| Quiet notifications | M | M | M | KEEP Pro | Before Launcher's best-praised feature |
| Profiles | L–M | L | L | DEFER (hide) | Complexity; few people use profiles |
| Widgets | L | L | L | DEFER (hide) | Contradicts the calm promise |
| Value of time / burning pill (₹) | L–M | L | L | **REMOVE from Pro; keep as an opt-in line inside M4** | Impressive, but can feel stressful (launch-audit asks the same question); hard to explain |
| Shorts counter styles (5 animated, sound, milestones) | L | L | L–M | **REMOVE** to 1 style | Technically impressive, commercially minor; more for Play reviewers to question |
| Three premium looks | L–M | L | L | KEEP 1 + dark/light free; looks are not worth paying for | Niagara's experience: charging for looks feels "egregious" |
| Yoga wallpaper + lock-screen line + daily intention | L–M | L | M | KEEP the intention (M13), DEFER the wallpaper | "Can't be restored" wallpaper is a support risk |
| Learning videos (YouTube channel allowlist) | M (students) | L | L | **DEFER** | Widens what guard reads, so Accessibility review risk; niche |
| Insights screen | M | L | M | REDESIGN into the weekly letter (M8) | Reports need a story, not charts |
| Backup / restore | L | – | L | KEEP | Hygiene |
| **ADD: time taken back (M4)** | H | **H** | **H** | **ADD first** | The proof. Feeds the trial recap, the store and sharing. |
| **ADD: end-of-trial recap (M6)** | H | **H** | M | **ADD first** | Turns the reverse trial into a sale |
| **ADD: weekly letter + share card (M8)** | H | M | H | ADD | Retention plus organic growth |
| **ADD: opens-per-day limit (M11)** | M–H | M | M | ADD (Pro) | For compulsive checkers |
| **ADD: privacy-first funnel analytics** | – | – | – | **ADD before launch** | See §9 |
| ADD: Facebook Reels / Snapchat Spotlight (M15) | M | M | M | ADD after the declaration is settled | Coverage claim parity with minimalist phone |
| ADD: site / adult blocker (M16) | M | M | M | DEFER until after launch | Parity, not differentiation |

**Technically impressive but commercially insignificant:** the animated counter styles, value of time and the live pill, the three full looks, wallpaper generation, profiles, widgets, and learning videos. Together they are a large share of the codebase and of Play-review surface, and almost none of the purchase reason.

---

## 8. Usability audit, stage by stage

| Stage | Finding | Fix |
|---|---|---|
| 1. Discovery in Play | Title "Yoga Phone: Mindful Launcher" and short text "A calm, minimal home screen…" put Yoga in the launcher category against free giants. The name collides with Lenovo's YOGA trademark (check still open) and with yoga apps in search. | Short description: *"Turn off Shorts, Reels & Status. Keep YouTube, Instagram & WhatsApp."* First screenshot: Shorts blocked inside YouTube. Clear the name **before** any marketing spend. |
| 2. Decision to install | The listing lists features rather than outcomes; no social proof yet. | Lead with one outcome and one number once you have one ("people got back X h a week", only from real data). |
| 3. Onboarding | 11 steps. Value (blocking) is switched on at step 10. The "Feel", "Breaks", "Yours" and "Promise" steps are emotional design but add drop-off points. | Cut to 5: **Your week (real numbers) → Turn off Shorts/Reels/Status → Daily allowance (prefilled) → Make Yoga your home (optional, skippable) → Done.** Move looks and display into Settings or introductions. |
| 4. Permissions | Usage Access, the Accessibility service (heavy disclosure; on Android 13+ sideloads it hits restricted settings), notifications, and optional DND/notification listener. | Ask for Accessibility right after showing the user's own Shorts hours, which the code already does in intro I1; that is the strongest moment. Show "What Yoga read today" (M14) to earn trust. |
| 5. Default launcher | Asked at step 10, and again on home later (`homeRoleAsked`). Pressing Home shows a system chooser some users find alarming. | Make it optional and frame it as "the calm home that goes with your blocker". Never gate blocking on it. |
| 6. Classifying apps | Categories plus distracting/essential lists, with the allowance prefilled from real use. Sensible. | Keep the automatic defaults. Show only the top 5 suspects, with "looks right" as the single action. |
| 7. First intervention | Guard: immediate and convincing (Shorts card). Pause: **does not fire** for apps opened from notifications or Recents (J5 pending). The user reads this as "it doesn't work". | Ship J5 after approval, or stop claiming the pause covers distracting apps in general. |

*(The brief stopped here.)*

---

## 9. Readiness gaps that block commercial launch

1. **Play Accessibility review.** Guard *is* the product, and a rejection removes the wedge. The declaration and video are out of date (learning videos and WhatsApp Status widened what guard reads), and the open-testing review sent on 8 Nov has no recorded result. **Narrow what guard reads to the minimum (defer learning videos) and get approval first.**

2. **Measurement.** Add privacy-first funnel events: aggregate counters, no content, no IDs beyond what Play requires, and disclosed in Data safety.
   - Events: install → onboarding done → guard enabled → first block → day-7 active → trial-recap viewed → purchase → cancel reason.
   - Option A: Firebase Analytics with consent and no ad ID. The project already uses Firebase for hosting.
   - Option B: a tiny self-hosted counter.
   - Also read Play Console's store-listing conversion, uninstall and subscription reports, which need no SDK.

3. **Name / trademark.** Settle it before any public launch spend.

4. **Device reliability.** The device matrix in docs/launch/launch-audit.md is unticked. A blocker that silently stops working (an OEM kills the service, YouTube changes view IDs) earns 1-star reviews. Add a "guard is off" warning on home, plus a rule that view IDs are re-checked whenever YouTube or Instagram updates.

---

## 10. Monetisation recommendation

- **Free, the hook, generous:**
  - Shorts, Reels and Status blocking with the way through.
  - The launcher, with one look in light and dark.
  - One allowance.
  - Today's numbers.
  - Weekly letter in the app (decides D2 in favour of free).
- **Pro, the commitment:**
  - Strict mode.
  - Blocking schedules ("no Reels 10 pm–7 am, no way through").
  - Opens-per-day limits.
  - Browser, site and adult blocking.
  - Focus with DND.
  - Quiet notifications.
  - Full "time taken back" history.
  - More allowances.
- **Pricing:**
  - India: ₹999/year is above Regain's real (discounted) price and 7× Niagara. Test **₹499/year, ₹99/month, ₹1,499 lifetime** in India [Inference].
  - US: keep about $24.99/year, in line with minimalist phone and one sec.
  - Use Play's price experiments once traffic exists.
- **Trial:** keep the reverse trial, but end it with the M6 recap ("Pro blocked Shorts 41 times and kept your 10 pm rule; that stops tomorrow") and **never take away the free blocking**.

---

## 11. Priorities, ordered by impact on the funnel

| # | Action | Moves | Size |
|---|---|---|---|
| 1 | Get the Accessibility declaration approved with guard narrowed (defer learning videos) | Everything | Founder + C2 |
| 2 | Privacy-first funnel analytics + Data safety update | Ability to manage all metrics | C2 |
| 3 | Rewrite the listing and website around "kill the feed, keep the app"; new first screenshot; clear the name | Installs, store conversion | Founder + C1 |
| 4 | M4 time taken back + M6 end-of-trial recap | Conversion, day-7 retention | C3 |
| 5 | Onboarding cut to 5 steps; blocking on by step 2; launcher optional | Onboarding completion, activation | C3 |
| 6 | Re-cut Free/Pro around commitment (strict, schedules, opens limit) | Willingness to pay | C2 |
| 7 | Guard health: "guard off" warning, view-ID regression checks | Reviews, retention | C2 |
| 8 | Weekly letter + share card (M8) | Retention, referrals | C3 |
| 9 | J5 pause anywhere, with reasons and "Instead" (M10, M5) | Effectiveness | C3 (after approval) |
| 10 | Hide profiles, widgets, the extra counter styles and value of time from the default experience | Simplicity | C1 |

**Stop building** new decoration (looks, styles, wallpaper) until steps 1–5 ship and the funnel numbers exist.

## 12. Proposed 90 days

- **Weeks 1–3:** items 1–3, then ship to open testing.
- **Weeks 4–8:** items 4–7.
  - Recruit 100–200 testers from r/digitalminimalism, r/nosurf and Indian college groups.
  - Read the funnel weekly.
- **Weeks 9–12:**
  - Item 8.
  - A pricing experiment in India.
  - A production launch once day-7 retention and guard reliability hold at levels the founder sets in advance.
  - Do not adopt benchmarks from blogs; set targets from your own first cohort.

---

## 13. minimalist phone: pricing and release track (7 Dec 2026)

**What the listings show [Observed, Play pages read in Chrome on 7 Dec 2026]**
- Both the India and US listings are full production releases: 50L+ / 5M+ downloads, 4.6 from 52K reviews in the US, updated 30 Nov 2026. Neither shows an "Early access" or beta label. India hides the rating.
- The US title is now "minimalist phone® Screen Time", and the description compares it with Opal ("unlike opal").
- What's new is all about blocking: short videos, stricter schedules, websites and exit-and-block.
- The developer's FAQ (updated 11 Nov 2025) only says pricing "varies by region" and that you open the app to see it. No price change is announced anywhere.
- Price points over time:
  - Android in March 2025: about US$4.99 a month, $21.43 a year and $29.99 one-time.
  - iOS now: $19.99 or $39.99 a year, and $59.99 or $89.99 lifetime.
  - The India Play range starts at ₹24.90.

**Likely reasons for the rise [Inference]**
1. **The ~₹30 a month was probably an introductory or promotional price.** Play lets a subscription run a low first period and then renew at full price. That fits the ₹24.90 low end of the range.
2. **They moved up-market.** Renaming to "Screen Time", comparing against Opal (US$99.99 a year) and adding blocking all put them in a higher price class than launchers.
3. **They are testing prices.** Prices appear only inside the app, and several price points exist at once. Both point to ongoing price experiments.
4. **Lifetime was cutting into recurring revenue.** Lifetime went from $29.99 to $59.99–$89.99.
5. **The paywall got stricter** at the same time; see the reviews on features being taken away.

**On "still in open testing":** the public listing is not in open testing. A Play app can keep a beta track running next to production. Testers who joined it see "You're a beta tester" when signed in. Big apps do this to try risky changes first: blocking breaks with YouTube and Instagram updates, and tester feedback goes to the developer privately rather than into public reviews. The open-testing label may also have come from another app with a similar name.

**For Yoga:** try an introductory offer and a price experiment (P11). Price against blockers, not launchers. Keep a beta track after production for guard changes.

## Sources (searched 7 Dec 2026 unless noted)

- [minimalist phone on Play, India](https://play.google.com/store/apps/details?id=com.qqlabs.minimalistlauncher&hl=en_IN&gl=IN) and [US](https://play.google.com/store/apps/details?id=com.qqlabs.minimalistlauncher&hl=en_US&gl=US)
- [minimalist phone FAQ: pricing](https://faq.minimalistphone.com/en/article/what-is-the-price-of-minimalist-phone-how-much-will-i-pay-cygfyp/)
- [minimalist phone on the App Store](https://apps.apple.com/us/app/minimalist-phone-block-apps/id6742103871)

- Base competitor study, 7 Nov 2026, with Play listings and pricing sources: `docs/research/competitors.md`
- [Android Authority: Pause Point for Android](https://www.androidauthority.com/pause-point-for-android-3664886/)
- [Android Authority: Digital Wellbeing redesign, app timers, bedtime](https://www.androidauthority.com/google-digital-wellbeing-redesign-app-timers-bedtime-mode-3707329/)
- [Gadget Hacks: Android 17 Pause Point](https://android.gadgethacks.com/news/android-17-pause-point-feature-googles-10-second-anti-doomscrolling-fix/)
- [trends.vc: forced vs opt-in blocking, lifetime pricing](https://trends.vc/screen-time-blocking-apps-forced-versus-opt-in-the-licence-fence-lifetime-pricing/) (paywalled teaser only)
- [Adapty paywall library: Opal](https://adapty.io/paywall-library/opal-screen-time-for-focus/) and [ScreensDesign: Opal](https://screensdesign.com/discover/apps/opal-screen-time-control/), both unverified revenue estimates
- [Habit Doom: Opal vs ScreenZen, Jomo, one sec](https://habitdoom.com/blog/opal-vs-screenzen-jomo-one-sec), written by a competitor, so treat with caution
- [GearBrain: app-blocking gadgets](https://www.gearbrain.com/amp/app-blocking-gadgets-screen-time-2676900617)
- [Dumbify on Google Play](https://play.google.com/store/apps/details?id=com.app.dumbify), a review comparing its price with minimalist phone
- [Indus App Store: Regain reviews](https://www.indusappstore.com//ratings-and-reviews/ai.regainapp/)

**Limits of this research:**
- No Reddit thread was read directly this round. The Reddit evidence comes from the 7 Nov study.
- Recent one- and two-star reviews for each competitor were not freshly sampled.
- Worth doing next with a browser-capable delegate: Antigravity can read Play reviews filtered to India and the US.
