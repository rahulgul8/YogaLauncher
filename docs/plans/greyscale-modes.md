# Greyscale through Android Modes (TODO N4)

## Where it stood (22 Nov 2026)

- **Yoga's own screens** turn grey on three triggers: past today's limit, during focus, and on a bedtime schedule (`GreyscalePolicy`).
- **The rest of the phone** turned grey only with `WRITE_SECURE_SETTINGS`, which has to be granted from a computer over adb (`QuietRepository.applyDeviceGreyscale`, colour correction). Almost nobody does that, so in practice the phone never went grey, and "Use device-wide greyscale" sat hidden under "For advanced users". That's why it looked broken.

## What changed

- `quiet/GreyMode.kt`: on Android 15+ (API 35), Yoga owns one mode, "Yoga greyscale". It's an `AutomaticZenRule` whose only effect is `ZenDeviceEffects.setShouldDisplayGrayscale(true)`, with `INTERRUPTION_FILTER_ALL`, so nothing is silenced. It's the same pattern as Tuwi Kids (`kidGuardian/.../GrayscaleManager.kt`), including creating a fresh rule each time greyscale turns on, which Tuwi Kids found was needed for it to take effect reliably.
- It needs Do Not Disturb access (notification policy). The person grants it in Android settings; no computer is involved. Focus already asks for this access for Priority mode.
- `applyDeviceGreyscale` tries Modes first, then falls back to colour correction when the adb permission exists.
- Greyscale screen, Android 15+: the explanation, an "Allow Modes access" row, and a "Turn the whole phone grey" switch. Android 14 and older keep the old text and adb instructions.

## Still to check (on an Android 15+ phone: the edge 50 pro)

- Turn the switch on, go past the limit: the phone turns grey. Snooze 30 min: colour returns. Focus on and off. Bedtime schedule.
- Settings → Modes shows "Yoga greyscale". Notifications and calls still come through while it's on.
- Urgent access (L-F2) greys after 5 minutes through the mode.
- Onboarding or the I8 introduction: offer Modes access at the moment greyscale is first turned on.
