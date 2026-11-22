# ADR 0018: planned breaks

## Status

Accepted

## Context

Yoga's limits are deliberately hard to loosen in the moment, but planned leisure is different from an impulsive bypass. A person needs a bounded way to decide ahead of time that selected distracting apps, and optionally Shorts and Reels, will be available.

## Decision

Store planned breaks in Room and make `BreakPolicy` the pure authority for the two-hour lead time, four-hour maximum, Monday-based free quota, overlap checks, and whether an edit needs resistance. `BreakRepository` is the application boundary for validation, persistence, defaults, early ending, and the ten-minute ending notification.

An active break is consulted at each enforcement point. Focus always takes precedence. Outside focus, freed apps bypass mindful pauses and app/category limit blocking while usage continues to be recorded. The guard treats Shorts and Reels as passed only for a break that explicitly includes them. Break minutes remain visible in Usage but are exempted from forgiving allowance summaries and the next morning's note.

Extending a break or freeing more apps uses the existing `LoosenSheet` resistance interaction. Renaming, shortening, cancelling, and ending early remain immediate. Free users may schedule two breaks per Monday-based week; `ProFeature.MORE_BREAKS` removes that quota.

## Consequences

Break behavior is consistent across the launcher and guard because both read the same entity and policy. The Room schema advances from 8 to 9 with an explicit migration and exported schema. Backup includes planned breaks. Daily usage aggregates do not contain interval-level per-app detail, so forgiving summaries cap the exemption by both the break duration and the app's recorded daily minutes; raw Usage totals are unchanged.
