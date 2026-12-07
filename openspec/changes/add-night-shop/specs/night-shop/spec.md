## ADDED Requirements

### Requirement: The wait is a finite feed

The system SHALL split the resistance-ladder wait into between 3 and 8 cards whose minimum dwell times sum to the wait, SHALL allow moving to the next card only after the current card's dwell, and SHALL enable the way through only after the last card.

#### Scenario: First way through of the day

- **WHEN** the ladder wait is 15 seconds
- **THEN** three cards of 5 seconds each are shown before the shutter can be knocked

### Requirement: Later replaces Not now

The resisted screen SHALL label the refusal "Later", SHALL record a ticket with time and surface for each choice, SHALL reveal the next story line, and SHALL NOT promise a time to watch.

#### Scenario: A pass after a ticket

- **WHEN** a pass starts on a day with more tickets than "came back" marks
- **THEN** one ticket is marked as came back

### Requirement: Three knocks open the way through

The system SHALL open the hatch after three taps on the shutter, each within 1.2 seconds of the previous, SHALL then offer the ladder's minute choices and an optional reason with recent reasons as chips, and SHALL keep strict mode, walking and ladder rules unchanged.

#### Scenario: Strict mode

- **WHEN** strict mode is active and walking-only is off
- **THEN** no knock is offered

### Requirement: Evening ledger

From 19:00 local time the system SHALL offer tonight's ledger with tickets, came-back count, tonight's chapter and an attention invoice whose numbers are marked as estimates, and SHALL let the person share it as an image.

#### Scenario: Nothing happened today

- **WHEN** there are no tickets and no blocks today
- **THEN** no evening prompt is shown

### Requirement: Retrain is opt-in

The system SHALL open a search for the chosen topic in YouTube (Shorts) or a hashtag page in Instagram (Reels) after a pass only when the person set a topic, and SHALL do nothing for WhatsApp Status.

#### Scenario: Topic set

- **WHEN** a Reels pass starts and the topic is "guitar"
- **THEN** Instagram opens `https://www.instagram.com/explore/tags/guitar/`
