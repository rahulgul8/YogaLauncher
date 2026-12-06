## ADDED Requirements

### Requirement: Lock-screen wallpaper line
When Yoga wallpaper is on and the lock-screen line is enabled, Yoga SHALL render one line of text onto the lock
wallpaper below the keyguard clock area, in the active look's text colour. The line SHALL be today's intention if one
was set today, otherwise the morning note headline if one exists, otherwise the date. Yoga SHALL refresh it at most
about every six hours and when the intention, look or brightness changes.

#### Scenario: Intention set
- **WHEN** the person saves today's intention
- **THEN** the lock wallpaper shows that intention within one render

#### Scenario: Morning note only
- **WHEN** no intention was set today and a morning note exists
- **THEN** the lock wallpaper shows the note headline

#### Scenario: Nothing to say
- **WHEN** there is no intention and no morning note
- **THEN** the lock wallpaper shows the date

#### Scenario: Nothing changed
- **WHEN** the worker runs and the line, look and brightness equal the last render
- **THEN** Yoga does not call the wallpaper manager

### Requirement: Allowance left is opt-in
Yoga SHALL append the minutes left in today's allowance to the lock line only when the person has turned that option
on, and SHALL default it to off.

#### Scenario: Default
- **WHEN** the person enables the lock-screen line for the first time
- **THEN** no usage numbers appear on the lock screen

#### Scenario: Turned on
- **WHEN** the person turns on allowance left and an allowance is set
- **THEN** the line ends with the minutes left, and re-renders when they change by five minutes or more

### Requirement: Daily intention
Yoga SHALL let the person set one line of up to 60 characters as today's intention from home, SHALL offer their last
three distinct intentions as tap-to-fill chips, newest first, and SHALL treat an intention as expired at local midnight.

#### Scenario: Recent chips
- **WHEN** the person opens the intention input and has used intentions before
- **THEN** up to three distinct previous intentions appear as chips, newest first, and tapping one fills the field

#### Scenario: New day
- **WHEN** the local date changes
- **THEN** yesterday's intention is no longer shown on the lock screen
