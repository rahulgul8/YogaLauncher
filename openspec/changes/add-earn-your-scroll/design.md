# Design

`StepBank` is an immutable, Android-free daily state machine. `StepSource` owns one short sensor registration, while `WalkRepository` owns availability, permission and the shared fifteen-minute throttle. `GuardPrefs` is the single transactional boundary for bank samples, spending, history and walked-pass creation.

The resisted screen samples live only while started. The launcher and accessibility service reuse their existing lifecycle/tick hooks. Strict mode remains closed unless the Pro walking-only setting is active; in that case the resisted screen contains only the walking path and "Not now". Walked passes are deliberately separate from resisted passes so walking cannot increase the resistance ladder wait.
