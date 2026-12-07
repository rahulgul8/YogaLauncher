# Retrain: feasibility study

**Question:** when someone takes the way through, can Yoga open Shorts or Reels on a topic they chose, and does a week of that move their normal feed toward the topic?

**Status:** the experimental setting ships with the night shop (ADR 0021). The study below needs the founder's phone. No emulator.

## What is built

- Guard settings → "Way through opens a topic (experiment)": one topic, recent topics as chips.
- After a pass on Shorts, YouTube opens `https://www.youtube.com/results?search_query=<topic>+shorts`. After a pass on Reels, Instagram opens `https://www.instagram.com/explore/tags/<tag>/` (spaces removed, lowercase). Status: nothing changes.
- Yoga counts launches per day in its own storage, for this study only.

## What only a phone can tell (founder, about 15 minutes, then a week)

1. **Opens at all.** Do both links open inside the apps (not the browser) on your phone and app versions? Note versions.
2. **Stays on topic (YouTube).** Tap a Short from the search results, then swipe 10 times. How many of the 10 are on topic?
3. **Stays on topic (Instagram).** Open a Reel from the hashtag grid, swipe 10 times. How many on topic?
4. **Guard still sees it.** During the pass the counter and pass timer behave as normal; when the pass ends the block returns.
5. **The feed moves (a week).** Day 0 and day 7: open Shorts and Reels from the app icon with no search, swipe 10, count on-topic items. Use the way through only via the topic for the week.

## Pass bar

- Steps 1 and 4 pass on both apps: keep the setting.
- Step 2 or 3 is 5 of 10 or better: the topic way through is worth promoting from experiment.
- Step 5 rises by 3 or more of 10: "retrain" can be a headline claim; otherwise describe it only as "the way through opens on your topic".

## Risks known in advance

- Search and hashtag pages may slide back to the general feed after a few videos.
- Platforms can change these URLs at any time; the launcher falls back to opening nothing extra.
- There is no published evidence that this improves wellbeing.

## Results

### 7 Dec 2026, YouTube (Moto g31, YouTube 21.47.483, Yoga 1.9 debug), topic "guitar"

Run by Claude over wireless adb. Instagram is not installed on this phone, so steps 1 and 3 for Reels are open.

- **Step 1, opens at all: pass.** After the 5 min pass, YouTube itself opened on the search "guitar shorts" (not the browser). Seen on two separate passes.
- **Step 2, stays on topic: 7 of 10, pass.** First search result, then 10 swipes. The 3 off-topic items (swipes 3, 6 and 9) were all ads, so every non-ad Short was on topic. One run only.
- **Step 4, guard still sees it: partly.**
  - The pill's countdown worked ("5 min left", then "4 min left").
  - The pill stayed at "0 Shorts today" although about 11 Shorts were watched. The Shorts counter probably finds no text to tell items apart on this YouTube version (not verified; it is outside this study).
  - A Short sent to picture-in-picture kept playing after the pass ended. That leak predates the night shop and is fixed on this branch (`guard/SmallWindows.kt`).
- **Steps 3 and 5:** not run. Step 5 needs a week of use by the founder.
