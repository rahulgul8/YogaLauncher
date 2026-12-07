# ADR 0022: 9:09, nine phone-down minutes together

## Status

Proposed (7 Dec 2026). The phone side is built behind the build flag `NINE_NINE` (off in every build type). Nothing is sent: there is no network code and nothing is deployed. The founder decides the points under "Open" first.

## Context

ADR 0021 left one later phase that needs more than one phone: a moment at 9:09 pm when people in a city put their phones down, and each of them can see how many others did. Yoga promises that no analytics SDK is in the app and that what it measures stays on the phone (ADR 0020). ADR 0020 already plans an opt-in, counts-only endpoint in Firebase project `yogaphone-c3901`.

## Decision

### The ritual

- **9:09 to 9:18 pm, local time.** Nine minutes.
- **Kept** means the phone was not unlocked during those minutes. Glancing at the lock screen is fine. A phone still in use at 9:09 has one minute to be put down.
- **Joining is per person, off by default.** A home line from 8 pm offers it. Joining asks for a city once and says exactly what leaves the phone.
- **Copy never shames.** A missed night says nothing, or "Tomorrow, 9:09." There is no streak.
- **No new permission.** Unlocks are read from Android's usage events, which need the Usage Access some people have already given. Without it, 9:09 is not offered. Nothing runs in the background: Yoga checks the window the next time home is opened.

### What leaves the phone

One message per kept night: **the date, the city, +1**. No account, no device or install identifier, no times, no app names.

- The city is picked from a fixed list in the app (plus "Somewhere else"). No location permission, no free text.
- The message is sent at a random moment after the window, so its arrival time says little about the sender.
- The phone remembers that it has reported a date, so it reports each night once.

### The endpoint

Firebase **Realtime Database** in `yogaphone-c3901`, used over plain HTTPS. No Firebase SDK and no server code, so the free plan is enough.

```
PATCH /nine/2026-12-07.json   {"bengaluru": {".sv": {"increment": 1}}}
GET   /nine/2026-12-07.json   → {"bengaluru": 214, "chennai": 88}
```

Draft rules (not deployed):

```json
{
  "rules": {
    "nine": {
      "$date": {
        ".read": true,
        "$city": {
          ".write": "$city.matches(/^[a-z_]{3,24}$/)",
          ".validate": "newData.isNumber() && newData.val() === (data.exists() ? data.val() : 0) + 1"
        }
      }
    }
  }
}
```

Before deploying: check these rules against the emulator or the rules playground, limit `$date` to today and yesterday, and set a daily budget alert.

### Showing the count

A city's number is shown only when it is **20 or more**. Below that, Yoga says nothing about other people: no invented or rounded-up numbers.

## Alternatives

- **Cloud Function** in front of a database: can validate more, but needs the paid plan and keeps request logs with IP addresses unless excluded.
- **Firestore over REST:** works too, but one counter document takes about one write per second.
- **Firebase Analytics SDK:** ruled out (ADR 0020).

## Consequences

- The count can be inflated by anyone who copies the request. It is a mood, not a measurement, and nothing is paid or unlocked by it. App Check would help, but brings an SDK and attestation, so it waits for evidence of abuse.
- The privacy policy gains one line, and the Play Data safety form must say that an optional city and an app interaction are sent.
- It is only worth turning on when enough people share a city; until then most would see no number.
- The funnel sink (ADR 0020 part 2) can use the same database with its own path and rules.

## What is built now

`nine/NineNine.kt` (window, kept rule, city list, 20-person floor, `NineSink`), `nine/NinePrefs.kt`, and the home line in `ui/nine/NineNineLine.kt`, all reached only when `BuildConfig.NINE_NINE` is true (`./gradlew.bat :app:assembleDebug -PnineNine=true`). **No `NineSink` is installed**, so no report leaves the phone and no count is shown.

## Decided by recommendation (7 Dec 2026)

The founder said to take the recommendations rather than wait.

1. **It ships dark.** The flag stays off until after the first public release, which is also when the counts endpoint is due (TODO P2).
2. **The city list** is the draft of India's largest cities, plus "Somewhere else".
3. **Data safety** will declare "Approximate location, optional" for the self-chosen city.

## Open (founder)

- Deploying the Realtime Database and its rules to `yogaphone-c3901`, and adding the network code. Not done; needs your go-ahead at release time.
