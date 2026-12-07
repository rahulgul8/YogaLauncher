## 1. Step accounting and persistence

- [x] Add the pure step bank, reboot/rollover/jump behavior and unit tests.
- [x] Persist daily bank state and seven-day aggregate history in DataStore.

## 2. Sampling and permission

- [x] Add short step-counter reads, sensor availability and Android 10+ permission handling.
- [x] Sample on the resisted screen, guard tick and launcher resume at the required cadence.

## 3. Pass and experience

- [x] Add the walking block, earned-pass transaction and separate daily walked-pass counter.
- [x] Add free defaults, Pro customization, walking-only strict mode and loosening resistance.
- [x] Add privacy disclosures and ADR 0019.

## 4. Verification

- [ ] Run unit tests and assemble the debug app (blocked in the managed sandbox until Gradle plugin artifacts are available locally).
- [ ] Validate the OpenSpec change (the CLI is not installed in this environment); final diff review completed.
