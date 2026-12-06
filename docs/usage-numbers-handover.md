# Usage numbers handover

Branch `claude/usage-numbers-7a47fb`. `testDebugUnitTest` and `assembleRelease` pass (offline, with `-Pkotlin.daemon.jvmargs=-Xmx3g -Dorg.gradle.jvmargs=-Xmx3g`; the default 2 GB heap ran out of memory).

- Home: `HomeUsageNumbers` has `totalMinutes` and `unlocks`; all four styles show a muted line; `accessibilityLabel()` covers all three.
- Dashboard: `categoryBreakdown()` groups apps per category; categories expand to apps.
- Exclusions: `usage/UsageExclusions.kt` (defaults + once-only migration), persisted in `UsagePrefs`, applied in `UsageRepository`/reader/moments; Settings section "Excluded by default" with "Count again".
- Codex hit its usage limit mid-run; Claude finished verification, TODO and this note.
- Open: phone checks (see TODO U1). Old stored rows for excluded apps stay in the database but are filtered on read.
