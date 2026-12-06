## ADDED Requirements

### Requirement: Lock-screen wallpaper line
When Yoga wallpaper is on and the person enables a lock-screen line, Yoga SHALL render one line of text onto the lock
wallpaper below the keyguard clock area, using the active look's text colour and the chosen source (date, morning
note, intention, or allowance left), and SHALL refresh it at most about every six hours and on relevant changes.

#### Scenario: Morning note available
- **WHEN** a morning note exists for the day and its source is selected
- **THEN** the lock wallpaper shows the note headline and the home wallpaper stays plain

#### Scenario: Nothing changed
- **WHEN** the worker runs and the line, look and brightness equal the last render
- **THEN** Yoga does not call the wallpaper manager

#### Scenario: Private by default
- **WHEN** the person first enables the lock-screen line
- **THEN** only the date is shown until they choose another source

### Requirement: Optional lock-screen notification
Yoga SHALL offer a low-importance ongoing notification, off by default, whose public version shows only generic text and
whose private version shows the chosen line after unlock.

#### Scenario: Turned on
- **WHEN** the person turns on the notification
- **THEN** a low-importance notification appears with a public version that contains no usage numbers or app names

#### Scenario: Notification permission denied
- **WHEN** notifications are not allowed
- **THEN** the switch explains this and the wallpaper line still works
