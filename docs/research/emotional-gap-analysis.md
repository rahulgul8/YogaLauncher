# What users feel, and where Yoga falls short

Written 22 Nov 2026. It builds on `competitors.md` (13 apps, 7 Nov) and `feature-roadmap.md`, rechecked against `main` at 6b09916. Two apps are new since then: BePresent (iOS; friend groups, leaderboards, points you can redeem) and ScreenZen's launcher (listed on Play, not yet reviewed). The tracker items are in TODO.md, section M.

## The short version

Yoga is already strong at the **moment of temptation**: the growing pause, holding to open, the cost line, passes, urgent access, resistance when loosening a rule, and the value-of-time pill. Few competitors handle that moment as well.

The gaps are **before and after** that moment, which is where people decide whether to keep a screen-time app:

1. **After a bad day there's only silence.** The morning note shows only when there were achievements (`MorningNotePolicy.shouldShow` needs `hasContent`). The day someone slips, Yoga says nothing, and that's the day they're most likely to give up and uninstall. Most adults who quit wellbeing apps do so within 100 days ([scoping review](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC11694054/)). Guilt about screen time feeds more screen time ([LJMU study](https://researchonline.ljmu.ac.uk/id/eprint/28901/1/Why%20we%20feel%20regret%20and%20guilt%20about%20using%20digital%20technology%20in%20our%20free%20time%20%E2%80%93%20A%20European%20perspective.pdf)).
2. **The time people win back has nowhere to go.** Yoga resists the craving but doesn't offer anything better to do instead. Habits change when a routine is **replaced**, not just blocked.
3. **Progress isn't visible.** Yoga has no running total of time taken back, no milestones (no code mentions either), and its streak is one sentence inside the focus card. Opal, ScreenZen, Regain and BePresent all make progress visible, though mostly in ways that punish.
4. **The pause asks "What for?" and then forgets the answer.** The answer is saved as a chip, but the time-up notification says only "Your N minutes on X are up" (`FocusSystem.kt:146`).
5. **The end of the trial is a cliff.** I24 (the end-of-trial recap) isn't built. Paywall surprises are the category's top complaint (minimalist phone, Opal, one sec, Regain, BePresent).

## The emotional journey

Each row is a moment a user goes through, the feeling behind it, and the need underneath. Ratings: ● strong, ◐ partial, ○ missing.

| # | Moment | What the user feels | How competitors answer it | How Yoga answers it | Gap |
|---|---|---|---|---|---|
| 1 | **Deciding to install** | Shame ("4 hours again"), loss of control, hope | one sec cites a PNAS study; minimalist phone's reviews say "halved my usage"; Opal shows a score | Onboarding v3 shows your real week, with YouTube and Instagram highlighted ● | ◐ The numbers confront without offering hope. No question about **what you want the time for**, so the shame isn't turned into a goal. |
| 2 | **First days** | Fear of missing out and of being unreachable (TechRadar's reviewer missed meetings) | Niagara and Before filter notifications; Opal has an allow-only list; Niagara has a calendar widget | Quiet notifications with a digest, essential apps, urgent access (3 a day) ● | ◐ No next-event line (P5), so the fear of missing a meeting stays. Digest exists. |
| 3 | **The craving** (boredom, stress, habit) | An impulse; wanting to escape | one sec: a breath and a count of attempts. ScreenZen: a growing wait and custom prompts. Blank Spaces: push-ups. BePresent: per-app intentions | Growing pause, hold, cost line, "What for?" with chips, "Resisted N today" (more positive than one sec's attempt count) ● | ◐ **No alternative to choose**, and the pause is the same whatever the reason (bored, stressed or lonely). |
| 4 | **Losing track while in the app** | Time blindness | ScreenZen: short bursts. one sec: "don't get lost" (iOS only). minimalist phone: a progress bar | Live time-value pill, passes with expiry, reminders, limits that close the app ● | ◐ The purpose isn't echoed back ("You came to reply to Priya. Done?"). |
| 5 | **After a bad day** | Guilt, "what's the point", ready to uninstall | Mostly **punishment**: broken streaks, Opal's score dropping, Forest's dead trees, strict modes you can't undo | "What didn't work?" when a feature is turned off ◐ | ○ **No compassionate recovery.** The morning note stays silent and the streak simply resets. This is the biggest opportunity to stand out: nobody does it well. |
| 6 | **Progress** (competence) | Pride, wanting proof it works | Opal: score and weekly report. Regain and ScreenZen: streaks. BePresent: points and real rewards | Morning note, usage details, insights, value of time ◐ | ○ No total of time taken back (Yoga is the only app that can also put a price on it), no milestones, no weekly review (piece G waits on D2). |
| 7 | **Being seen** (relatedness) | Wanting support; feeling alone with it | BePresent: friend groups and challenges. Regain: focus rooms. one sec: a family plan | Nothing ○ | ○ A lightweight buddy share (S5) and a share card (S4). No server, no leaderboards. |
| 8 | **Feeling controlled** (autonomy) | Pushback, feeling trapped, distrust | Complaints: ScreenZen's lock traps the curious, Opal moved rules behind the paywall, one sec interrupts mid-typing, Regain's strict mode can't be undone | A way through with resistance, strict changes apply tomorrow, urgent access, honest prices, everything on the phone ● | ◐ **Trial end** (I24) and a graceful drop to free aren't built. People worry about Accessibility (one sec's reviews), and Yoga has no plain answer to "what did Yoga read today?". |
| 9 | **Meaning and identity** (long term) | "Who I want to be" | Pro Launcher and Indistract: tasks on home. Regain: a study planner | Learning videos (only productive YouTube) ◐ | ○ No Today's three (P4) and no calm first hour (S3). The phone doesn't reflect what the user wants to do today. |
| 10 | **Night** (willpower at its lowest) | Tired, can't stop scrolling | Digital Wellbeing's bedtime mode; Opal schedules | Bedtime greyscale, focus schedules ● | ◐ Not introduced to users (intro I9); no message to wind down. |
| 11 | **A dull launcher** | Friction: "I can't find my apps", "my phone feels slower" | Niagara's polish; Olauncher's gestures; Olauncher and Niagara wallpapers and weather | 3 looks, dock, search with auto-launch, Home-button gestures, widgets ● | ◐ No double-tap to lock or swipe gestures (P2). |

## Small differences that still count

- **Counting opens, not only time.** ScreenZen limits how many times a day you can open an app. Compulsive checking (many short opens) is a different habit from binge sessions, and Yoga limits only minutes. The open-count signal is already planned in piece H.
- **Which short-video surfaces are blocked.** Competitors also block Facebook Reels and Snapchat Spotlight; Yoga blocks YouTube Shorts, Instagram Reels and WhatsApp Status. Each new surface changes what guard reads, so it needs the Accessibility declaration updated.
- **How attempts are framed.** one sec says "you tried 7 times"; Yoga says "Resisted 7 times". Yoga's framing is better; keep it everywhere.
- **Websites.** minimalist phone, Opal, ScreenZen, one sec and Regain block websites (P6), and most offer an adult-content filter. That's a sensitive need; it's for later, because it's large and needs a new declaration.
- **Rewards.** BePresent's redeemable points and Regain's leaderboards create pressure from outside, which fades and invites cheating (Regain's reviews mention fake 20-hour days). **Don't copy them.** Rewards that come from inside last longer: proof of progress, milestones, and meaning.
- **Streaks.** Consecutive-day streaks punish a single slip. A **"5 of 7 days"** rhythm, or one forgiven day a week, keeps the motivation without the shame.

## What makes Yoga complete

Four ideas sit under the list in TODO.md section M:

1. **Turn the craving into a choice:** remember the intention, and offer what to do instead.
2. **Turn a slip into a fresh start:** a forgiving streak, and a kind morning note after a bad day.
3. **Make progress feel real:** a total of time taken back, priced in value of time, with quiet milestones.
4. **Keep trust at the money moment:** a trial-end recap that shows what Pro did, and a free tier that keeps working.

These come mostly from data Yoga already has (the purpose chips, the onboarding week, `InsightEngine`, `DayAchievements`, value of time), so most are small or medium.

## Deliberately not copying

Leaderboards; points with real-world rewards; dead-tree or score-drop guilt; uninstall locks or device admin; "can't be undone" blocks. They work against autonomy and against Yoga's calm, honest brand.

## Sources (new for this note)

- [BePresent review, Plugged In](https://www.pluggedin.com/blog/bepresent-screen-time-app-review/) · [BePresent on the App Store](https://apps.apple.com/US/app/id1644737181) · [BePresent on Trustpilot](https://ca.trustpilot.com/review/www.bepresentapp.com)
- [ScreenZen on Play](https://play.google.com/store/apps/details?id=com.screenzen) · [Best screen-time apps for Android, Habit Doom](https://habitdoom.com/blog/best-screen-time-apps-android)
- [Why we feel regret and guilt about digital free time (LJMU)](https://researchonline.ljmu.ac.uk/id/eprint/28901/1/Why%20we%20feel%20regret%20and%20guilt%20about%20using%20digital%20technology%20in%20our%20free%20time%20%E2%80%93%20A%20European%20perspective.pdf) · ["In my defense, only three hours on Instagram" (arXiv 2509.21860)](https://arxiv.org/html/2509.21860v1) · [The UX behind screen-time guilt](https://uxdesign.cc/the-ux-behind-screen-time-guilt-f4d4dfaca1e8) · [When and why adults abandon lifestyle and mental-health apps (JMIR)](https://www.ncbi.nlm.nih.gov/pmc/articles/PMC11694054/)
