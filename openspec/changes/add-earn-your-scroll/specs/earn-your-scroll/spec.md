## ADDED Requirements

### Requirement: Steps earn bounded feed time

The system SHALL bank complete walking blocks for the current local day, use a default rate of 500 steps for 10 minutes, preserve completed steps across a sensor reset, reset at a date change, and discard a jump above 15,000 steps observed less than ten minutes after the preceding sample.

#### Scenario: The phone reboots during the day

- **WHEN** the cumulative step counter becomes lower than its preceding value on the same local date
- **THEN** the system preserves steps accumulated before the reset and re-baselines the counter

### Requirement: Step reads are short and local

The system SHALL read the phone's step-counter sensor through a registration that ends after its first event or two seconds, SHALL keep step data on the device, and SHALL hide walking controls when the sensor is absent.

#### Scenario: Background sampling is eligible

- **WHEN** walking is on, permission is granted and the guard tick or launcher resume occurs at least fifteen minutes after the previous sample
- **THEN** the system takes one short sensor sample without starting a new always-on service

### Requirement: Walking remains an additional way through

The system SHALL retain "Not now" and the resisted wait-and-hold path, SHALL spend banked minutes before opening a walked pass for the whole surface family, and SHALL count walked passes separately from passes that drive the resistance ladder.

#### Scenario: Enough minutes are banked

- **WHEN** the bank contains at least the configured pass length and the person chooses to use it
- **THEN** the minutes are spent and the selected Shorts, Reels or Status family receives a pass without a wait or hold

### Requirement: Permission is requested in context

The system SHALL request activity recognition only after the person chooses "Count my steps", explain that steps stay on the phone, and hide the resisted-screen walking block after denial while retaining a Guard settings recovery entry.

#### Scenario: Permission is denied

- **WHEN** the activity-recognition request is denied
- **THEN** the walking block is hidden and the person can open Android app settings from Guard settings

### Requirement: Custom walking rules are Pro

The system SHALL offer walking at the free default rate and SHALL reserve steps per block, minutes per block, daily cap and walking-only strict mode for Pro. Lower steps, higher minutes, a higher or removed cap, and disabling walking-only SHALL use the existing loosening resistance.

#### Scenario: Strict walking-only is active

- **WHEN** strict mode blocks a feed and a Pro user has walking-only enabled
- **THEN** the resisted screen shows only the walking path and "Not now"

### Requirement: Walking history is retained for seven days

The system SHALL retain at most seven local-date aggregates containing steps, earned minutes and spent minutes for future weekly reporting.

#### Scenario: A new local day is sampled

- **WHEN** a sample arrives on a new local date
- **THEN** the new day starts at zero and history older than six preceding dates is removed
