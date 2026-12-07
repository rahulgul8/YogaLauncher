# ADR 0021: the night shop

## Status

Accepted (7 Dec 2026). First version on branch `claude/the-shop`.

## Context

The way through a block (ADR 0015) is a breathing clock that counts down 15 to 120 seconds, a minutes choice and a 1.5 s hold. It works, but it is empty time: nothing about it makes people proud, curious or want to show a friend. On 7 Dec 2026 the founder chose a hybrid of ideas from a wow-factor review: a sleepy shopkeeper behind a shutter, a swipe feed about you in place of the wait, "Later" in place of "Not now", one line of a serial story per skipped Reel, small learning cards, an evening ledger with an invoice to the platforms, and later an urge forecast, a "retrain" way through and a city-wide 9:09 phone-down moment.

## Decision

The way-through screen becomes **the night shop**:

1. **Shutter and keeper.** The screen shows a rolling shutter with a small hatch. The keeper sleeps behind it. Drawn in Compose, no image assets, tinted by the current look; reduced motion shows still poses.
2. **The wait is a feed about you.** The existing `ResistanceLadder.waitSeconds` stays the authority. It is split into 3 to 8 cards, each with a minimum time on screen. Swiping up moves to the next card once its time is up. Card types: today (your blocks, laters, story progress), a letter of a script you are learning, a small sum, and the next line of the story. After the last card: "That's everything."
3. **"Later", never "no".** "Not now" becomes "Later" on this screen. Each "Later" is saved as a ticket (time and surface) and reveals the next story line. A pass taken after a ticket counts as "came back" for one ticket. "Later" stays unspecific: nothing promises a time to watch (Mead & Patrick 2016 found only unspecific postponement lowered desire).
4. **Three knocks.** The way through is knocking three times on the shutter once the feed is done. The hatch opens, the keeper asks "What do you need?" with the minutes choice and an optional reason (recent reasons as chips). Choosing opens the shutter with a tired grin; the pass starts as today. The knock replaces the hold; ladder rules, strict mode and walking stay as they are.
5. **Evening ledger.** From 7 pm a home prompt opens tonight's ledger: tickets and how many you came back for, tonight's chapter (revealed lines bright, the rest dim), and an attention invoice per company (Google for Shorts, Meta for Reels and Status) with estimated minutes and ads kept, every number marked "≈". It can be shared as an image. Brand names appear in text only, never logos, and not in the store listing.
6. **Learning.** Guard settings choose a script (Hiragana, Devanagari or Greek) and whether sums appear. Letters use a simple Leitner deck stored on the phone.
7. **Retrain experiment.** An optional "way through opens a topic" setting: after a pass on Shorts or Reels, YouTube opens on a search or Instagram on a hashtag. It is an experiment until the device study in `docs/plans/retrain-spike.md` passes.
8. A Guard setting "The night shop" (on by default) keeps the old screen one tap away.

Everything is on the phone. No new permission, no server.

## Later phases

- **Urge weather** (morning forecast of likely slip hours with an if-then plan) after one to two weeks of block history exist.
- **9:09** (city-wide phone-down count) with the counts-only endpoint planned for public release (TODO P2).

## Consequences

The wait is no longer dead time, which may make it feel shorter; minimum times per card keep the ladder's cost real. Story and letters are content that must be correct and good: one 30-chapter story ships in assets, letter tables are reviewed by hand. The invoice numbers are estimates by design and say so. The commercial audit asked to pause decoration until P1–P5 ship; this is the founder's call of 7 Dec 2026 to build the retention hook in parallel.
