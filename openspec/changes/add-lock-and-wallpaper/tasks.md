## 1. Spike (real device, no emulator)
- [ ] 1.1 On the moto g31: set a solid wallpaper for system and lock with `WallpaperManager`; check the lock flag takes effect, the home transition has no flash, and Recents looks right.
- [ ] 1.2 Decide whether a transparent cold-start window is worth keeping.

## 2. Part A: Yoga wallpaper
- [ ] 2.1 `wallpaper/WallpaperRenderer.kt`: pure bitmap from `Tokens` and a text line (unit-testable colour choice).
- [ ] 2.2 `wallpaper/WallpaperWorker.kt` and controller: default-home check, hash skip, Pro fallback to Obsidian.
- [ ] 2.3 Prefs keys, `SET_WALLPAPER` in the manifest, schedule from `YogaApplication`.
- [ ] 2.4 Appearance settings section and a feature introduction card with the replace warning.
- [ ] 2.5 Trigger re-render on look and brightness change.

## 3. Part B: lock screen
- [ ] 3.1 Lock-line sources (date, morning note, allowance) and the pin-a-source setting.
- [ ] 3.2 Intention source, only if the founder wants a daily intention (new one-line input on home).
- [ ] 3.3 Optional notification with a public version; channel with low importance.
- [ ] 3.4 Detect an ignored lock flag and show the explanation.

## 4. Validation
- [ ] 4.1 Unit tests: renderer colours per look and brightness, line selection, hash skip.
- [ ] 4.2 `openspec validate add-lock-and-wallpaper --strict`.
- [ ] 4.3 Phone check: all three looks, light and dark, lock screen readability, turning off.
