# ParkPin UI/UX research and enhanced feature list

Date: 2026-12-05. Companion to `docs/SELF_PROMPT_UIUX.md` (the machine prompt that drove this work) and `docs/RESEARCH.md` (the earlier technical research).

## 1. What similar apps do

| App | Patterns worth copying | Notes |
|---|---|---|
| Google Maps (parking) | "P" pin, or your custom car icon when you set one. The spot is kept for 48 hours or until you drive again. You can add notes, photos and a meter timer. iOS saves the spot automatically after a Bluetooth or CarPlay disconnect, but Android users still save it by hand. | Spot expiry and "start driving clears it" set users' expectations. [9to5Google, Dec 2025](https://9to5google.com/2025/12/09/google-maps-parking-location-updates-automatic-icons/) |
| FindMyPark (iOS) | Timer presets from 30 min to 4 h, plus a "location only" mode. A large live countdown turns red when time is low, with reminders 5, 10 or 15 min before expiry. Optional floor, zone and spot fields, plus a photo. Compass with distance. Widgets and Live Activity. History with durations, one-tap re-park at favorite spots, and a summary when parking ends. Animated timer ring and spring-animated arrow. Haptics, larger touch targets and animated empty states. | Closest to ParkPin's feature set. Its polish comes from motion and status color. [App Store](https://apps.apple.com/app/id6758561070) |
| Parkify (Android) | Bluetooth detects when you walk away from the car. Multiple spots, and sharing a spot with others. | [Android Authority](https://androidauthority.com/best-parking-apps-android-1043717) |
| ParKing (Android) | One-tap save and auto-detection (reported as unreliable). Wear OS, a home widget and indoor parking support. | Unreliable auto-detection hurts trust, so it should only *suggest* a save. |
| Parked Car Locator | History, several map modes, and a distance-to-car estimate. | |
| SpotAngels / SpotHero / Parkopedia | Crowdsourced parking rules, prices and reservations. | Online only, so out of scope for an offline app. |

## 2. Ideas taken from the rocket.new prompt guide

Source: [Best AI prompts to refine and iterate your AI-built app](https://www.rocket.new/blog/best-ai-prompts-to-refine-and-iterate-your-ai-built-app).

- Isolate scope: give each commit one concern and say what must not change.
- Write expected results that can be tested, and use exact values instead of "bigger".
- Work in dependency order, data before UI. (Here: domain logic and tests first, then settings, theme and screens.)
- Give empty states a friendly message and a clear call to action.
- Multi-step flows get a progress indicator and back navigation that keeps entered data. That is how the onboarding pager is built.
- Test edge cases such as special characters (CSV/GPX escaping), missing photos and empty notes.
- Offer a CSV export with filtering. Here that became CSV and GPX export through the share sheet.
- Audit the whole flow: save, add details, guide, found, history, re-park.

## 3. Look-and-feel recommendations ("Night Garage" design system v2)

1. **Brand first.** Keep the indigo night, teal signal and magenta accent palette, and turn dynamic (wallpaper) color off by default so ParkPin looks like itself. Both dynamic color and a System, Light or Dark mode are switchable in Settings.
2. **Status color ramp.** Green means OK, amber means soon (under 15 min on the meter), and red means urgent or expired. Use it on the meter ring, accuracy badge and stale-spot banner.
3. **Softer shapes.** Corner radii are 8/12/20/28/36 dp. Cards use tonal surfaces instead of shadows, and the hero card uses the brand gradient.
4. **Single focus per screen.** When idle, Home shows one huge button. When parked, Home shows one hero card with one primary action ("Guide me back") and a small grid of secondary actions.
5. **Live numbers.** "Parked for 1 h 23 min" ticks live, and the meter is a ring that drains and changes color.
6. **Capture details right after saving.** A bottom sheet with floor chips, meter presets and a note field lets you add details in two taps, and you can skip it.
7. **Motion with restraint.** The pulse only runs on the idle button, state changes use springs, and every infinite animation respects the system "remove animations" setting.
8. **Accessibility.** Touch targets are at least 48 dp, the primary button is 64 dp, every icon-only control has a label, and the countdowns speak full words.

## 4. Enhanced feature list

Implemented in this PR (★) and proposed next (☆):

| # | Feature | Status |
|---|---|---|
| 1 | Theme mode (System, Light, Dark) and a dynamic color toggle | ★ |
| 2 | Refreshed shapes, palette and status colors | ★ |
| 3 | First-run onboarding (3 pages, skippable, can be replayed from Settings) | ★ |
| 4 | Home hero card with a live "parked for" timer, floor badge, note and actions | ★ |
| 5 | Meter ring countdown with color states | ★ |
| 6 | "Add details" sheet after saving (floor chips, meter presets, note) | ★ |
| 7 | Stale-spot banner when the spot is over 48 h old ("Still parked here?") | ★ |
| 8 | History search, day groups and a stats strip | ★ |
| 9 | Re-park at a past spot (handy for regular garages) | ★ |
| 10 | Share any history spot | ★ |
| 11 | Export history as CSV or GPX (offline, through the share sheet) | ★ |
| 12 | Settings split into sections, plus About (version, privacy, map credits, replay intro) | ★ |
| 13 | Activity Recognition "looks like you parked" suggestion | ☆ needs a new permission and field testing |
| 14 | Favorites and labels for regular spots | ☆ needs a database migration (v2) |
| 15 | Parking session duration and "found at" time, with a summary card | ☆ needs a database migration (v2) |
| 16 | Multiple vehicles | ☆ needs a database migration (v2) |
| 17 | Meter Live Update notification (Android 16 ProgressStyle) | ☆ |
| 18 | Widget redesign with distance and countdown | ☆ |
| 19 | Wear OS wrist arrow and Android Auto save | ☆ needs new modules |
| 20 | Localization (move strings to resources) | ☆ |

None of these add a new dependency, new permission or network call, so the APK size should not change noticeably.
