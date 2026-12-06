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

Two independent parts, each approved or rejected on its own. See `design.md` for the options, ranking and trade-offs.

- **Part A, wallpaper (recommended: option 2, "Yoga wallpaper")**: render a plain bitmap from the active palette and
  brightness and set it with `WallpaperManager.setBitmap(..., FLAG_SYSTEM | FLAG_LOCK)`, re-rendered by a worker when
  the look, light/dark mode or a dynamic setting changes. Opt-in. A "restore my old wallpaper" button is not
  possible on Android 15+ (no read access), so the opt-in says the old wallpaper is replaced.
- **Part B, lock screen (recommended: B1 then B2)**: B1 puts one line on the lock-screen wallpaper (today's date, the
  intention or the morning note, the allowance left) rendered by the same worker; B2 is an optional low-priority
  lock-screen-visible notification with privacy-safe public text. B3 (Android 16+ lock screen widget) is parked.
- Add the `SET_WALLPAPER` permission (normal, install-time, no prompt).
- Add a Settings -> Appearance -> "Wallpaper" section and an onboarding-free introduction card.

## Impact

- Affected specs: wallpaper (new), lock-screen (new).
- Affected code: `res/values/themes.xml`, `res/values-night/themes.xml` (only if option 1 is also chosen),
  `AndroidManifest.xml` (permission), a new `wallpaper/` package (renderer, `WallpaperWorker`, controller), `data/Prefs.kt`
  (new keys), `AppearanceSettingsScreen.kt`, `YogaApplication.kt` (schedule worker), `FeatureIntroductions.kt`.
- Dependencies: WorkManager is already present; no new libraries.
- Privacy: nothing leaves the device. Lock-screen text is visible to anyone holding the phone, so the content is opt-in
  per line and defaults to non-sensitive text (date, a fixed phrase).
- Not in this change: a live wallpaper service, remote wallpapers, photo wallpapers, a keyguard overlay.
