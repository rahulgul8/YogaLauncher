## Why

The founder reports that the wallpaper on home, in app-to-app transitions and in Recents, and on the lock screen "need
fixing", and wants something useful on the lock screen. Today `Theme.YogaPhone` sets
`android:windowBackground` to the flat `brand_background` colour (light `#F3F2EF`, dark `#0F0F0E`) and never sets
`windowShowWallpaper`. Home therefore paints a flat colour that ignores the chosen look (Obsidian and Brass, Stone and
Saffron, Midnight Sage), and the system wallpaper only shows on the lock screen and behind other launchers. The result
is a visible colour jump when going home, a lock screen that has nothing to do with Yoga, and no calm moment before the
phone is unlocked.

A launcher cannot draw on the keyguard. Everything useful on the lock screen has to come from the lock wallpaper, a
notification, or (Android 16+) a lock screen widget.

## What Changes

Decided by the founder (see `design.md`, "Decisions"):

- **Part A, wallpaper: option 2.** Opt-in "Yoga wallpaper": a bitmap from the active palette and brightness is set with
  `WallpaperManager.setBitmap(..., FLAG_SYSTEM)` and `FLAG_LOCK`, re-rendered by a worker when the look or light/dark
  mode changes. The opt-in says the current wallpaper is replaced and cannot be restored by Yoga on Android 15+ (no read
  access). Option 1 (transparent window with a scrim) stays deferred.
- **Part B, lock screen: wallpaper line only.** One line is drawn on the lock wallpaper. Sources: the date and the
  morning note (on by default), a new **daily intention** (one line the person sets each morning, with their last 3
  intentions offered as tap-to-fill chips), and **allowance left** (opt-in, off by default because it shows habits).
  No lock-screen notification (B2) for now; the Android 16+ lock screen widget (B3) stays parked.
- Add the `SET_WALLPAPER` permission (normal, install-time, no prompt).
- Add Appearance -> "Wallpaper and lock screen" settings, an introduction card, and the intention input on home.

## Impact

- Affected specs: wallpaper (new), lock-screen (new).
- Affected code: `res/values/themes.xml`, `res/values-night/themes.xml` (only if option 1 is also chosen),
  `AndroidManifest.xml` (permission), a new `wallpaper/` package (renderer, `WallpaperWorker`, controller), `data/Prefs.kt`
  (new keys), `AppearanceSettingsScreen.kt`, `YogaApplication.kt` (schedule worker), `FeatureIntroductions.kt`.
- Dependencies: WorkManager is already present; no new libraries.
- Privacy: nothing leaves the device. Lock-screen text is visible to anyone holding the phone, so the content is opt-in
  per line and defaults to non-sensitive text (date, a fixed phrase).
- Not in this change: a live wallpaper service, remote wallpapers, photo wallpapers, a keyguard overlay.
