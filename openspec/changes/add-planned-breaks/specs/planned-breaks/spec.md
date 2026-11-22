## ADDED Requirements

### Requirement: Breaks are planned and bounded

The system SHALL require a break to start at least two hours after creation, last no more than four hours, not overlap another break, and stay within two breaks per Monday-based week for free users while Pro users have no weekly quota.

#### Scenario: Invalid timing is rejected

- **WHEN** a new break starts less than two hours after creation or ends more than four hours after it starts
- **THEN** the break is not saved and the planner explains the violated rule

### Requirement: Active breaks free only their declared scope

The system SHALL bypass mindful pause and app/category blocking for apps freed by an active break, SHALL leave raw usage counting intact, and SHALL allow Shorts and Reels only when the break explicitly includes them.

#### Scenario: Focus overlaps a break

- **WHEN** a focus session is active during a planned break
- **THEN** focus rules take precedence and the break does not free apps or surfaces

### Requirement: Looser edits require resistance

The system SHALL allow rename, shortening, cancellation, and early ending immediately, and SHALL route longer duration or additional freed apps through the resistance ladder.

#### Scenario: A break is extended

- **WHEN** a person saves an end time later than the existing end time
- **THEN** the existing loosening wait-and-hold interaction is required before saving

### Requirement: Breaks are visible and recoverable

The system SHALL show planned breaks in settings, active breaks on Home, break intervals in Usage, an ending reminder ten minutes before completion, and include them in local backup and restore.

#### Scenario: A break nears its end

- **WHEN** an active break has ten minutes remaining and notifications are allowed
- **THEN** Yoga posts a quiet notification naming the break and its ending time
