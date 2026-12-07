# 0020. Funnel steps, recorded on the phone

Date: 7 December 2026. Status: **accepted**. Part 1 (recording on the phone) is built. Part 2 was decided by the founder on 7 Dec 2026: D now, then A at the first public release.

## Context
The commercial audit (`docs/research/commercial-audit-2026-12.md`, P2) found that Yoga can't see any of these:
- onboarding completion;
- activation;
- retention;
- trial-to-paid conversion.

The privacy policy promises no analytics SDK, and that nothing Yoga measures leaves the phone.

## Decision, part 1
Yoga records a fixed list of funnel steps on the phone (`analytics/Funnel.kt`, `analytics/FunnelStore.kt`).

- **Each step is recorded once**, together with the day since install it was first reached. There are no app names, usage numbers, identifiers or timestamps.
- **The steps:**
  - opened, onboarding done, Usage Access, guard on, first block, default home;
  - active on day 1, in week 1 (days 7–13) and in week 4 (days 28–34);
  - paywall seen, trial ended;
  - purchased, by plan.
- **A `FunnelSink` is the only way out, and none is installed**, so the privacy policy stays true as written.
- **Steps waiting to be sent are kept** (`unsent`). A sink added later delivers the history from the first install of that version onward.

## Part 2: how steps leave the phone (decided: D now, A at the first public release)
| Option | Data volume | Privacy promise | Work |
|---|---|---|---|
| A. Opt-in "Share anonymous setup steps" toggle with a tiny Firebase endpoint (counts only, no IDs) | Low (opt-in) | Policy gains one optional, off-by-default line | Endpoint (function in yogaphone-c3901) + toggle + Data safety "App interactions, optional" |
| B. Same endpoint, on by default, with a clear switch in onboarding and Privacy | High | Policy changes from "nothing leaves" to "anonymous setup steps, switch off any time" | Same as A |
| C. Firebase Analytics SDK | High | Breaks "no analytics SDK" | google-services.json, SDK, consent, Data safety (device IDs) |
| D. Play Console only (no sending) | Store → install → uninstall, subscriptions, cancel survey | Unchanged | None |

Recommendation: **D now** (it costs nothing), then **A at the first public release**. A keeps the privacy promise as a selling point. B gives more data, but it weakens that promise just as the Accessibility review is in progress.
