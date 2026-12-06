## Context

- Min SDK 35, so Android 15 is the floor. `WallpaperManager.setBitmap(bitmap, visibleCrop, allowBackup, which)` is
  available; `SET_WALLPAPER` is a normal permission. Android 15 and 16 give apps no read access to the current
  wallpaper without `READ_EXTERNAL_STORAGE`-style access that no longer exists, so Yoga cannot back up the user's old
  wallpaper before replacing it. (`getDrawable()` can return it only through the old storage permission or the
  `MANAGE_EXTERNAL_STORAGE` route; do not rely on it.)
- Olauncher (`reference/.../helper/Utils.kt`, `WallpaperWorker.kt`): `setPlainWallpaper()` renders a 1000x2000 solid
  bitmap (black or white by theme) and sets it for both `FLAG_SYSTEM` and `FLAG_LOCK`; `setPlainWallpaperByTheme()`
  picks black/white from the in-app theme or system dark mode. `WallpaperWorker` is a `CoroutineWorker` that runs only
  when Olauncher is the default launcher, downloads a "daily wallpaper" and sets it, and retries on failure. It needs
  `SET_WALLPAPER` and `INTERNET`. Lessons: solid bitmap works everywhere and is tiny; do the work in a worker; skip
  when not the default home; tie the choice to the theme. Yoga differs in two ways: three looks (accent and surface
  tokens, not just black/white) and no network.
- Yoga renders its own UI with `Surface(color = colorScheme.background)` (MainActivity.kt:364) over the window
  background, so home is never transparent today. App-switch animations and Recents thumbnails of Yoga show that flat
  colour, and any other app opening over Yoga reveals it during the transition.
- `Palette` enum: OBSIDIAN_BRASS, STONE_SAFFRON, MIDNIGHT_SAGE. `ui/theme/Color.kt` holds light and dark `Tokens`
  (`background`, `raised`, `accent`, `text`, `muted`). Looks beyond Obsidian are a Pro feature (`ProFeature.LOOKS`), and
  the worker must fall back to Obsidian when Pro is off, as the guard overlay does.
- Existing patterns to reuse: `MorningNoteController` (note content and "closed on" date), `UsageWorker` (periodic
  work), `focus/BreakSystem.kt` notification channel creation, `data/Prefs.kt` DataStore keys.
- There is no "today's intention" in the code today (no matches for intention). B1 either adds a one-line intention
  prompt (see open questions) or uses the morning note and date only.

## Part A: wallpaper options

| | 1. Transparent window + `windowShowWallpaper` + scrim | 2. Yoga sets a matching system wallpaper | 3. Both |
|---|---|---|---|
| Home look | User's own wallpaper shows through a scrim tinted from the look | Flat palette colour, identical to Yoga's surface | Own wallpaper if they never opted in, matching colour if they did |
| Transitions and Recents | Wallpaper shows during transitions, no flat-colour flash, but Recents thumbnail of Yoga is the wallpaper plus scrim | No flash, because window and wallpaper are the same colour; fully consistent | Same as 2 once opted in |
| Lock screen | Unchanged (user's old wallpaper) | Matches Yoga; becomes the canvas for Part B | Matches when opted in |
| Readability | Depends on the photo: needs a scrim (about 55 to 75 percent of `background`) and a luminance check; fails on busy or very bright photos in light mode | Full control, contrast is by construction | Scrim path only when not opted in |
| Light and dark | Scrim flips with the theme; wallpaper does not, so a dark photo under a light scrim looks muddy | Re-render on mode change, one extra worker run | Both |
| OEM quirks | Highest risk: `windowShowWallpaper` with a translucent theme is ignored or glitchy on some Samsung One UI, Xiaomi and Huawei builds; some skins draw their own wallpaper layer, parallax or "wallpaper dimming"; edge-to-edge insets and the status-bar scrim interact | Moderate: some skins ignore the lock flag and use their own lock wallpaper, offer separate "lock" ownership (Samsung "wallpaper services", Xiaomi lock magazine), or scale and crop differently; Pixel and Motorola (the founder's moto g31) are fine | Both sets of risks |
| Permissions | None | `SET_WALLPAPER` (normal, install-time) | `SET_WALLPAPER` |
| Effort | Small to medium (theme, transparent root, scrim, per-OEM testing) | Medium (renderer, worker, settings, opt-in, restore note) | Large |
| Reversible? | Fully | Replaces user's wallpaper and Yoga cannot read the old one back; "Restore" means the user picks one again | Same as 2 |
| Fits the brand | Photo behind a minimalist UI works against "calm" | Fully calm and consistent with the 3 looks | Mixed |

Recommendation: **option 2**, opt-in, default on for new installs only after a clear one-card explanation. It fixes all
three complaints (home, transitions, lock) with one mechanism that is OEM-tolerant on stock-like Android and gives
Part B its canvas. Option 1 is the fallback for anyone who declines the wallpaper change and is deferred (small,
separable follow-up) because of the OEM risk and the photo-readability problem. Option 3 doubles the testing for little gain.

Also in A regardless of option, a tiny fix: set `android:windowBackground` per palette at startup is not possible via
XML, so keep `brand_background` as the cold-start colour but make it match the chosen look as far as XML allows (an
`android:windowSplashScreenBackground` is fixed per theme). The default look's colours stay; users of Stone and Sage
see a one-frame cold start in the Obsidian colour. With option 2 the system wallpaper sits behind, so a transparent
cold-start window (`windowShowWallpaper=true`, `windowIsTranslucent=true` on the launcher activity only) would show the
matching wallpaper instead; evaluate on a real device in the spike task and keep only if it does not flicker.

### Renderer (option 2)

- Output 1080x2400 ARGB bitmap per call (scaled to the display via `WallpaperManager.getDesiredMinimumWidth/Height`).
- Home wallpaper: solid `Tokens.background`, optionally a faint radial lift toward `raised` at the top, no text.
- Lock wallpaper: same base plus Part B text, drawn with `Canvas` and the app font (Type.kt), clock area left clear
  (keyguard clock occupies the top 25 to 30 percent; draw text in the lower third above the gesture bar).
- Fixed to the active palette and the system brightness (follow system, or the app's light/dark override).
- `allowBackup = false` so nothing is backed up to the cloud.
- Written for home and lock separately: two `setBitmap` calls with `FLAG_SYSTEM` and `FLAG_LOCK`, so only the lock one
  changes during the day.
- Skip when Yoga is not the default home, as Olauncher does, so Yoga never repaints someone's wallpaper after the role
  is lost.

## Part B: lock screen options ranked

Scores: value to the person, battery cost, privacy exposure on a locked phone, effort. Ranked by overall value.

| Rank | Route | Value | Battery | Privacy | Effort |
|---|---|---|---|---|---|
| 1 | **B1 Lock wallpaper with one line** (date, intention or morning note, allowance left) re-rendered by WorkManager at set times | High: always visible, calm, no notification noise, matches the look | Very low: about 3 renders a day (morning, midday, evening) plus on change; each under a second | Medium: the line is visible to anyone; default to non-sensitive text and make each source opt-in | Medium; reuses part A renderer |
| 2 | **B2 Lock-screen-visible ongoing notification** (low importance, public version with generic text, private version only after unlock) | Medium: familiar and tappable (opens Yoga), but sits in the notification list and can be dismissed or hidden by the OEM; competes with Yoga's own focus notifications | Very low (updated on events) | Controlled: `VISIBILITY_PRIVATE` plus a `setPublicVersion` with a generic line; users already control lock-screen notification visibility | Small |
| 3 | **B3 Android 16+ lock screen widget** | Potentially high: a real interactive tile, per-widget | Low | Needs user opt-in per widget on the lock screen; user-selected | Large and uncertain: launcher-hosted widget host APIs differ, device support limited at first; min SDK 35 means about half of users are on 15 | 
| 4 | Usage or unlock summary as its own wallpaper text | Medium: duplicates B1's allowance line | Low | Higher: usage numbers on a locked phone leak habits | Part of B1 |

Recommendation: ship **B1**, add **B2** as an optional switch that defaults off, park **B3** until the founder has a
supported test device. Keep sensitive items (usage minutes, app names) off by default.

B1 content sources (each opt-in, in this order of default): the date and weekday (default on); the morning note headline
(reuses `MorningNoteController`); today's intention (needs a new one-line input on home, optional); allowance left in
minutes (usage, default off). One line only; the renderer picks the first enabled non-empty source, with a settings
choice to pin one.

### Refresh schedule and cost

- One unique periodic `WorkManager` job (about 6 hours) plus a one-time job after: look change, light/dark change,
  intention saved, morning note available. Constraints: none (no network).
- Skip a render when the line text, palette and brightness are unchanged (hash stored in Prefs); no `setBitmap` call
  means no wallpaper-changed broadcast and no flicker.
- Battery: a single small bitmap and a `setBitmap` call; negligible. Do not use an exact alarm.
- Android notes: `setBitmap` may trigger a brief system wallpaper-changed broadcast and a lock-screen redraw; avoid
  re-rendering while the screen is on and the user is on home.

## Risks and mitigations

- Replaces the user's photo wallpaper: opt-in card, clear wording, can be turned off but not restored (the user picks
  again). Never applied silently on update; only after the introduction.
- OEM ignores `FLAG_LOCK` or overrides with its own lock content: detect failure by checking
  `WallpaperManager.getWallpaperId(FLAG_LOCK)` changes after the call; if not, show "Your phone's lock screen is
  managed by the system" and offer to turn the feature off.
- Light mode readability: lock text uses `Tokens.text`/`muted` from the active brightness; verify contrast at least 4.5:1
  (existing tokens meet it).
- Pro gating: non-Pro always renders Obsidian, matching the rest of the app.

## Decisions (founder, 2026-12-06)

1. Option 2: Yoga sets a palette wallpaper for home and lock, opt-in; the opt-in says the old wallpaper cannot be
   restored on Android 15+. Option 1 stays deferred.
2. Lock-screen lines: date and morning note (default on); a new daily intention (one line, set each morning, last 3
   shown as tap-to-fill chips, newest first, de-duplicated, on device, following Consistor's `RecentTextChips`);
   allowance left (opt-in, default off).
3. No B2 notification for now. B3 stays parked.

Consequences: B2 is removed from the specs and tasks. Line choice: the renderer shows the intention if one was set
today, else the morning note headline if one exists, else the date; allowance left, when on, is appended after that
line as a second short phrase (`"· 42 min left"`), not a separate source.
