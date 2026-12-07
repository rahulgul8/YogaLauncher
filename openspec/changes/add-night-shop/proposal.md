# Change: Add the night shop

## Why

The way through a block is dead waiting time. The founder chose (7 Dec 2026) to make it a moment people like: a sleepy shopkeeper behind a shutter, a short feed about you in place of the countdown, "Later" in place of "Not now", a serial story and small learning cards, and an evening ledger. ADR 0021.

## What changes

- The resisted screen becomes a shutter with a keeper, a swipe feed that carries the ladder wait, and a three-knock way through.
- "Later" tickets, a serial story revealed one line per skip, script letters and sums.
- An evening ledger with an estimated attention invoice that can be shared.
- An experimental "way through opens a topic" setting (retrain).
- A Guard setting to switch back to the classic screen.

## Impact

- Affected code: `ui/ResistScreen.kt`, `ResistActivity.kt`, Guard settings, home prompts; new packages `shop`, `learn`, `story`, `later`, `retrain`.
- Affected data: new DataStore files for tickets, story progress, letter deck and retrain topic. No server, no permission, no Room migration.
