## 1. Spike (real device, no emulator)
- [ ] 1.1 On the moto g31: set a solid wallpaper for system and lock with `WallpaperManager`; check the lock flag takes effect, the home transition has no flash, and Recents looks right.
- [ ] 1.2 Decide whether a transparent cold-start window is worth keeping.

## 2. Part A: Yoga wallpaper
- [ ] 2.1 `wallpaper/WallpaperRenderer.kt`: pure bitmap from `Tokens` and a text line (unit-testable colour choice).
- [ ] 2.2 `wallpaper/WallpaperWorker.kt` and controller: default-home check, hash skip, Pro fallback to Obsidian.
- [ ] 2.3 Prefs keys, `SET_WALLPAPER` in the manifest, schedule from `YogaApplication`.
- [ ] 2.4 Appearance settings section and a feature introduction card with the replace warning.
- [ ] 2.5 Trigger re-render on look and brightness change.

## 3. Part B: lock screen line
- [ ] 3.1 Line selection (intention, else morning note, else date; optional allowance suffix) as a pure function with tests.
- [ ] 3.2 Daily intention: Prefs keys (today's text and date, last 3 recents), input on home, chips (copy the Consistor `RecentTextChips` pattern: newest first, de-duplicated).
- [ ] 3.3 Settings: lock-screen line switch (default on once Yoga wallpaper is on), allowance left switch (default off).
- [ ] 3.4 Detect an ignored lock flag and show the explanation.
- [ ] 3.5 No lock-screen notification (B2 is out of scope).

## 4. Validation
- [ ] 4.1 Unit tests: renderer colours per look and brightness, line selection, hash skip.
- [ ] 4.2 `openspec validate add-lock-and-wallpaper --strict`.
- [ ] 4.3 Phone check: all three looks, light and dark, lock screen readability, turning off.
