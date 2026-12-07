# Design

`ResistanceLadder` stays the only authority for wait, choices and pass rules. `shop/FeedPlan` turns a wait in seconds into 3 to 8 card slots with a minimum dwell each (sum of dwells = wait). Card content comes from pure providers: `learn/LetterDeck`, `learn/MathPuzzle`, `story/StoryProgress`, `later/LaterLedger`. Each has its own DataStore file so the pieces merge without touching `GuardPrefs`.

The keeper and shutter are drawn on a Compose `Canvas` from a small pose enum (asleep, stirring, asking, grinning, closing) so every look tints them and reduced motion shows the pose without movement. Knocks are taps on the shutter; three within 1.2 s of each other open the hatch. Accessibility exposes one "Knock" action that counts.

`AttentionInvoice` is pure: skips times an assumed 5 minutes per reach gives minutes kept; minutes times 0.6 gives ads; Shorts bill Google, Reels and Status bill Meta. All shown with "≈".
