## ADDED Requirements

### Requirement: Matching system wallpaper
When the person has turned on "Yoga wallpaper" and Yoga is the default home, Yoga SHALL render a wallpaper from the
active look and brightness and set it for the home screen with `WallpaperManager`, so the home surface, app
transitions and Recents show the same colour as Yoga's background.

#### Scenario: Turned on
- **WHEN** the person turns on Yoga wallpaper from the introduction or Appearance settings
- **THEN** Yoga renders the palette background for the current brightness and sets it as the home wallpaper

#### Scenario: Look or brightness changes
- **WHEN** the person selects a different look or the system switches between light and dark
- **THEN** Yoga re-renders and sets the wallpaper once, without changing it when nothing differs

#### Scenario: Pro is off
- **WHEN** Pro is not active
- **THEN** Yoga renders the Obsidian and Brass look

### Requirement: Explicit opt-in and no silent replacement
Yoga SHALL replace the system wallpaper only after an explicit action that states the current wallpaper will be
replaced, SHALL NOT change it on app update, and SHALL stop updating it when the person turns the feature off or Yoga
stops being the default home.

#### Scenario: Update without opt-in
- **WHEN** an existing install updates to the version that adds the feature
- **THEN** Yoga does not change the wallpaper until the person opts in

#### Scenario: Yoga is no longer home
- **WHEN** the worker runs and Yoga is not the default home
- **THEN** Yoga leaves the wallpaper unchanged and does nothing else

### Requirement: Permission
Yoga SHALL declare `android.permission.SET_WALLPAPER` and SHALL NOT request any runtime permission for wallpaper work.

#### Scenario: First use
- **WHEN** the person opts in
- **THEN** no permission prompt is shown
