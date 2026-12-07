# ADR 0019: earn your scroll

## Status

Accepted

## Context

Yoga's guard already gives a resisted, time-bounded way through Shorts, Reels and WhatsApp Status. Walking can add a positive way through without weakening "Not now" or making the existing wait-and-hold path easier. Android's cumulative step counter is on-device and needs only the activity-recognition runtime permission on Android 10 and later.

## Decision

Use a pure `StepBank` as the authority for one local day's baseline, reboot carry, earned minutes, spending, caps and implausible-jump guard. Read `TYPE_STEP_COUNTER` only through short registrations that stop after one event or two seconds. Sample while the resisted screen is visible and, at most every fifteen minutes, from the existing guard tick and launcher resume. Do not add a service or polling loop.

Persist the bank and a seven-day aggregate history beside guard preferences. The free rate is 500 steps for 10 minutes. Pro can choose the rate, a daily cap and walking-only strict mode. A walked pass spends the bank and opens the whole surface family, but has its own daily counter and does not increase the resistance ladder's pass count.

Ask for activity recognition only after the person chooses to count steps. A denied permission hides the block on the resisted screen and leaves recovery in Guard settings. Devices without a step-counter sensor show no walking controls. Step data stays on the phone.

## Consequences

Steps already taken after the day's first baseline can fund a later pass, including across a phone reboot. Sampling is intentionally opportunistic, so steps before the first sample of a day cannot be reconstructed from the cumulative sensor. A physical-device pass remains necessary for OEM sensor delivery, permission and reboot behavior. Shaking is not policed; only jumps above 15,000 steps inside ten minutes are discarded.
