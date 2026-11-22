# Design

`BreakPolicy` contains only time windows and sets of package identifiers. `BreakRepository` adapts Room entities, Pro state, notification scheduling, and recent defaults to that policy. Every enforcement surface reads the same active entity; none duplicates the timing rules.

Focus is checked before a break in both launcher and accessibility-service paths. Raw usage accounting is unchanged. Derived forgiving summaries apply a duration-capped exemption because the existing persisted aggregate is daily rather than interval-level.
