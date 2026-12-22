# Play Store listing (draft)

Console path: **Grow users > Store presence > Main store listing**. Everything here is a draft for the owner to review. Character counts were checked on 5 December 2026.

## Text

**App name (max 30):** `ParkPin: Find My Parked Car` (27)

**Short description (max 80):**
`Save where you parked in one tap and walk back with a compass, map or AR arrow.` (79)

**Full description (max 4,000):**

```
ParkPin remembers where you parked and guides you back on foot, even without signal.

SAVE IN ONE TAP
• Tap "I parked here" and ParkPin keeps the most accurate GPS fix it can get.
• Add a note, the floor or level, and a photo of the nearest pillar sign.
• Save from the Quick Settings tile or the home-screen widget without opening the app.
• Optional: get a one-tap "save" notification when your phone leaves your car's Bluetooth.

FIND YOUR CAR
• A big arrow and live distance point straight at your car.
• Walking time, clock direction ("at 2 o'clock") and a gentle buzz when you arrive.
• AR view: hold up your phone and a pin floats over your car's position.
• Map view with your position, your car and a straight line between them.
• In a car park, ParkPin estimates how many floors up or down your car is, using the barometer on phones that have one.
• Step tracking keeps the estimate going when GPS drops out indoors.

PARKING METER REMINDERS
• Set a timer for 15, 30, 60 or 120 minutes, or your own time.
• Get a reminder before it runs out.

WORKS OFFLINE
• Saving and guiding work without internet.
• Download the map around your car before you walk away.

PRIVATE BY DESIGN
• No account, no ads, no analytics.
• Your spots, notes and photos stay on your phone.
• Export your history as CSV or GPX whenever you like.

ACCESSIBLE
• TalkBack labels, spoken directions, large touch targets, and reduced motion support.

Notes
• Location accuracy depends on your phone and surroundings. Underground car parks may have no GPS.
• Map data © OpenStreetMap contributors, tiles by OpenFreeMap.
```

Rules checked: no "best" or "#1", no prices or promotions, no emoji or capitals gimmick in the title, no keyword lists, no claims that cannot be checked.

## Category and contact

| Field | Value |
|---|---|
| App or game | App |
| Category | Maps & Navigation |
| Tags (pick up to 5 in Console) | Parking, Navigation, Utilities, Maps, GPS |
| Email | [OWNER: support email] (required, shown publicly) |
| Website | https://github.com/nikhil914/Car-park-locator |
| Privacy policy | https://nikhil914.github.io/parkpin/privacy/ (source: `parkpin/privacy/index.html` in the nikhil914.github.io repo) |

## Graphics checklist (OWNER ACTION)

| Asset | Spec | Status |
|---|---|---|
| App icon | 512 x 512 PNG, 32-bit with alpha, max 1 MB | Done: `docs/store/play-icon-512.png` (rendered from the launcher icon vectors) |
| Feature graphic | 1024 x 500 PNG or JPEG, no alpha | Done: `docs/store/feature-graphic-1024x500.png` |
| Phone screenshots | 2 to 8; aim for 4+ at 1080 px or more, 9:16 | Done: `docs/store/screenshots/phone/` (5 at 1080 x 1920: Home, Guide, Map, History, Settings). Captured on an API 36 emulator by the "Store screenshots" workflow; re-run it after UI changes. |
| 7-inch and 10-inch tablet screenshots | Recommended, because target 36 runs resizable on large screens | Done: `docs/store/screenshots/tablet/` (4 at 2560 x 1600 landscape: Home, Map, History, Settings). The tablet emulator has no GPS fix, so there is no Guide shot. |
| Video | Optional YouTube URL | Optional |

Screenshots must show the real app. Do not use device frames with promotional text that covers more than 20% of the image.

## Release notes for the first version (max 500)

```
First release of ParkPin.
• Save your parking spot in one tap, with note, floor and photo.
• Walk back with a compass arrow, map or AR view.
• Parking meter reminders.
• Works offline. No account, no ads.
```

## Release notes for v1.0.4 (max 500)

```
• Meter reminders now ask for notification access when you set a meter right after saving, so the reminder reaches you.
• Saving a new spot clears the old spot's meter alarm.
• Deleting a spot, or all history, now deletes its photos too.
```
