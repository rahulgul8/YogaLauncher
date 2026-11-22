# Brief 27: monochrome icons on home and in the drawer (TODO N1)

Android app, Kotlin + Jetpack Compose. Repo root is the current directory. Don't touch anything outside the files named here.

## Goal
Every app row on the home screen and in the app drawer shows a small monochrome app icon to the left of the label. A setting turns icons off.

## Pattern to copy
`app/src/main/java/in/tuwi/yogaphone/ui/HomeDock.kt:169-182`: `AppGlyph` already loads an app icon on IO and draws it desaturated. Generalise it:

1. Create `app/src/main/java/in/tuwi/yogaphone/ui/AppGlyph.kt` and move `AppGlyph` (and the `Monochrome` filter) there. Keep the same public signature, so `HomeDock.kt` keeps compiling; delete the old copy from HomeDock.kt.
2. Load the icon by profile: when `app.isWork` (or `app.user` isn't the current user), use `context.getSystemService(LauncherApps::class.java).getActivityList(app.appPackage, app.user).firstOrNull()?.getIcon(0)`; otherwise `packageManager.getApplicationIcon(app.appPackage)`.
3. On Android 13+ (`Build.VERSION.SDK_INT >= 33`), if the drawable is an `AdaptiveIconDrawable` with a non-null `monochrome` layer, draw that layer (it's a mask): render it to a bitmap and draw it with `ColorFilter.tint(MaterialTheme.colorScheme.onBackground)`. Otherwise keep the desaturated bitmap at alpha 0.85, as today.
4. Cache the bitmaps in a process-wide `LruCache<String, ImageBitmap>` (about 200 entries) keyed by `"${app.user.hashCode()}:${app.appPackage}"`, so scrolling the drawer doesn't reload icons. Size: 96 px.

## Use it
- `ui/AppDrawer.kt`, `DrawerAppRow` (about line 374): put `AppGlyph(app, Modifier.size(24.dp))` and a 16 dp spacer before the label `Text`. Deemphasized rows draw the glyph at alpha 0.4.
- `ui/HomeScreen.kt`, `FavoriteAppRow` (about line 299): turn the `Text` into a `Row` with the glyph (size 24 dp, spacer 16 dp) and the label. Respect `textAlign`: for `TextAlign.Center` centre the row's content (`Arrangement.Center`), for `TextAlign.End` put the glyph after the label.
- Both rows take a new `showIcons: Boolean` parameter; when false they look exactly as today.

## Setting
Copy how `autoOpenSingleMatch` flows end to end:
- `data/Prefs.kt` lines 33, 57, 83 and 99: add `showAppIcons: Boolean = true`, key `show_app_icons`, and `setShowAppIcons`.
- `ui/AppearanceSettingsScreen.kt:119`: add `YogaSwitchRow("App icons", preferences.showAppIcons, onShowAppIcons, …)` with the summary "Small monochrome icons beside app names".
- Follow the callers (grep `onAutoOpenSingleMatch` and `autoOpenSingleMatch`) through `MainActivity.kt` and `MainViewModel.kt`, and pass `showAppIcons` into `HomeScreen` and `AppDrawerLayer`, down to the rows.

## Done when
`./gradlew.bat :app:compileDebugKotlin :app:testDebugUnitTest` passes. Don't change other behaviour; don't reformat untouched code; don't add dependencies.
