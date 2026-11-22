# ADR 0017: One daily short-video count

Date: 2026-11-22. Status: accepted.

## Context

Yoga guard already recognises YouTube Shorts, Instagram Reels, WhatsApp Status and their supported browser surfaces, but its daily records describe blocks and allowance time rather than the videos that were allowed to play. A useful count must continue across apps, survive service restarts and reset at the same local-day boundary as the rest of guard accounting without retaining captions or author names.

## Decision

The accessibility service takes an in-memory fingerprint from the first few text nodes under the detected short-video pager after scroll and content-change events. `ShortsCounter` counts the first allowed item on entry and later non-empty fingerprint changes, with a 1.5-second per-surface debounce. A tick that produces a guard block is not offered to the counter. Fingerprints are hashed, kept only in memory and never logged or persisted.

Daily per-surface counts and hourly totals live on `GuardDaily`, use the guard's atomic merge and local-midnight rollover, and are stored with the existing guard aggregates. The live pill shows the combined daily count while an allowed short-video surface is visible and opens the Usage screen's Shorts today section. Its flame is the animated `FlameDrawable` compound drawable; disabling system animations leaves its still frame. Usage groups native YouTube, native Instagram, WhatsApp Status and both supported browser families, and shows the day's hourly distribution.

## Consequences

Counts are best-effort because supported apps and web pages can change their accessibility trees, captions can be absent, and rapid changes inside the debounce window are intentionally ignored. No viewed text is recoverable from stored data. The service performs one additional bounded accessibility-tree read only for relevant events on an already detected surface, while aggregate persistence remains on the existing daily guard path.
