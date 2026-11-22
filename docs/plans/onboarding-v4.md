# Onboarding v4: engaging, interactive, under two minutes (TODO N3)

Status: **plan, waiting for the founder's OK.** Builds on onboarding v3 (`ui/OnboardingScreen.kt`, `OnboardingSteps.kt`) and the emotional gap analysis (`docs/research/emotional-gap-analysis.md`).

## What's wrong with v3

Twelve steps in a row (welcome, home, apps, usage, week, blocks, allowance, value, display, nudges, look, done). It mostly asks for permissions and settings. People see their numbers before they're told why they're here, make about six separate decisions, and never feel what Yoga does until it first stops them, which is the moment most likely to feel like a trap.

## Principles

1. **Start with them, not with us.** The first question is what they want their time for. Everything after points back to it.
2. **Show, then ask.** Each permission comes right after the moment that shows why it's needed.
3. **One decision, not six.** Pick a pace (Gentle, Balanced or Strong); "Customise" is there for those who want it.
4. **Feel it before it happens for real.** Try the pause on a pretend app, so the first real one is familiar and not a surprise.
5. **Freedom is planned in.** Show planned breaks early: Yoga isn't a cage.
6. **End with a promise, not a settings summary.** A small commitment ("hold to begin") makes people more likely to follow through.
7. **Never shame.** Numbers are framed as "time you can take back", with no red, no "wasted", and every step skippable.

## The flow (9 screens; about 90 seconds; a progress hairline at the top)

| # | Screen | What happens | Why (psychology) | Reuses |
|---|---|---|---|---|
| 1 | **Hello** | Brand clock; "Your phone, on your terms." Hold the colon mark for 1 s to begin; it fills with brass. | A tiny bodily commitment, and the first taste of "hold to open" | Welcome image, `HoldButton` |
| 2 | **What for?** | "With an hour back each day, you'd…" Chips: Read · Family · Sleep · Learn · Move · Create · Rest, plus free text. Choose up to 3. | Turns shame into a goal; feeds the M5 *Instead* list and morning-note copy | `RecentEntries` chips |
| 3 | **The mirror** | Ask for Usage Access ("see your real week · stays on this phone"). On return, an animated reveal: hours a day, top 3 apps, pickups, then the "year view": "At this pace, 38 days a year on Instagram." Then "You keep 24 days if you take back half." | Hope after awareness, with no blame; the hook | Your week step, value of time |
| 4 | **Pick your pace** | Three cards. **Gentle**: reminders and the pause. **Balanced** (preselected): an allowance prefilled at 80% of their average, Shorts and Reels blocked, the pause. **Strong**: 60% allowance, Shorts and Reels blocked, greyscale past the limit, strict mode. "Customise" opens today's detailed steps. | Removes decision fatigue; the default does the work | Allowance, blocks, nudges steps |
| 5 | **Feel it** | A pretend home with "Instagram". Tap it: the real pause screen (breathing, the "What for?" chips, hold to open), in demo mode. Then: "That's all. A moment to choose." | Practising the moment makes the first real one feel familiar | `MindfulDelayScreen` with a demo flag |
| 6 | **Breaks are allowed** | "Want a movie night? Plan it ahead." Chips: Sat 8–11 pm · Sun afternoon · Not now. | Autonomy; heads off "it's a prison" fears and the uninstall | N2 planner sheet |
| 7 | **Make it yours** | Live previews: 3 looks, the home display style, and monochrome icons on or off, on one screen. | Ownership: people value what they've shaped themselves | Look and Display steps, N1 |
| 8 | **Switch it on** | One checklist with a reason per row: Default home · Block Shorts (guard, with its full disclosure as today) · Greyscale (Modes access) · Notifications. Each row asks only when tapped; done rows get a check. "Later" is allowed. | Shows progress and gives control; follows Play's prominent-disclosure rule | Home-role prompt, guard disclosure, N4 |
| 9 | **Your promise** | A card: "45 min a day back for reading and family · Balanced." Hold for 2 s to commit; a brass ring fills, the phone gives a soft tick, then home with 3 one-time tips (search, long-press, the usage line). | Commitment and consistency; a calm sense of arrival | Done step |

Existing users don't see it again. Help → Replay setup runs it, and the "What for?" step appears once as a What's-new moment for v3 users.

## Measures (on the phone only, no analytics server)

A local onboarding record, shown in Help → Diagnostics: the steps reached, the time spent, the pace chosen, and the permissions granted. Feedback emails can include it with consent. Goals: Yoga set as default home ≥ 80%, guard on ≥ 50% of people with YouTube or Instagram, and under 2 minutes median.

## Build pieces

| Piece | Grade | Who |
|---|---|---|
| O1 Step model and progress hairline; Pace presets as a pure `PacePreset.apply()` with tests | C2 | opencode |
| O2 Screens 1, 2 and 9 (hold interactions, chips, promise card) | C3 | Claude (design) |
| O3 Screen 3 mirror animation and year view | C3 | Codex |
| O4 Screen 5 demo pause (demo flag on `MindfulDelayScreen`) | C2 | opencode |
| O5 Screens 6–8 (reuse N1, N2 and N4 pieces) | C2 | opencode, after N1, N2 and N4 merge |
| O6 Screenshot tests for all screens in the 3 looks | C1 | opencode |

Order: after N1, N2 and N4 merge, because screens 6–8 depend on them.

## Questions for the founder
1. Should Strong include strict mode by default, or only offer it? (Recommended: offer it, unticked.)
2. Should the year view be in days or in money (value of time)? (Recommended: days. Money only when value of time is on.)
