---
title: ParkPin Privacy Policy
permalink: /privacy/
---

# ParkPin Privacy Policy

**Effective date:** 5 December 2026
**App:** ParkPin: Where Did I Park? (Android package `com.realworldmagic.parkpin`)
**Developer:** nikhil914 (GitHub), publishing as "Real-World Magic"
**Contact:** open an issue at <https://github.com/nikhil914/Car-park-locator/issues>

This policy describes what ParkPin does with your data. It is based on the app's source code, which is public at <https://github.com/nikhil914/Car-park-locator>.

## Summary

- ParkPin has **no accounts, no ads, no analytics and no crash reporting**.
- Your parking spots, notes, photos and settings are stored **only on your phone**. The developer has no server and never receives them.
- The only network traffic is the **map**: tiles are loaded from OpenFreeMap, which sees your IP address and the area of the map you look at.
- You can delete any spot, or everything, inside the app.

## Data the app handles

| Data | Why | Where it is kept | Leaves your phone? |
|---|---|---|---|
| Precise or approximate location | Save where you parked; show distance and direction back | App database on your phone, only for spots you save | No. See "Map" for tile requests. |
| Altitude, air pressure, GPS accuracy | Estimate the floor of a car park and show how exact the fix is | App database | No |
| Compass, motion and step sensors | Point the arrow and estimate your position without GPS | Memory only, not stored | No |
| Camera image | Live view behind the AR arrow | Not stored or recorded | No |
| Photos you take of your spot | Help you recognise the spot | App-private storage | Only if you share them |
| Notes, floor label, meter time | Your own reminders | App database | Only if you share or export them |
| Your car's Bluetooth device address | Notice when you leave the car (optional "Car Bluetooth" feature) | App-private settings | No |
| Settings (units, theme, reminders) | Remember your choices | App-private settings | No |

ParkPin does not read your contacts, files, photos gallery, accounts or other apps.

## Location

- ParkPin uses location **while you use the app**, and when you start a quick save from the Quick Settings tile, the home-screen widget or a ParkPin notification. Android shows a notification while a quick save runs.
- ParkPin does **not** request "Allow all the time" (background) location.
- Optional car Bluetooth feature: when your car's Bluetooth disconnects, ParkPin shows a notification. The spot is saved only when you tap it.
- On phones with Google Play services, ParkPin uses Google's Fused Location Provider. Google may process location under your device's location settings and the [Google Privacy Policy](https://policies.google.com/privacy). ParkPin does not send location to Google itself. On other phones, ParkPin uses the phone's own GPS.

## Map

When the map is open and you are online, ParkPin loads map styles, fonts and tiles from **OpenFreeMap** (`tiles.openfreemap.org`), served through Cloudflare. Like any web request, this shows them your **IP address**, the **map tiles requested** (which reveal the approximate area you are viewing) and the app's user-agent. ParkPin sends no account, device ID or advertising ID. See the [OpenFreeMap terms](https://openfreemap.org/tos/). Map data © OpenStreetMap contributors.

If you tap "Save offline area", the tiles for about 1 km around your car are downloaded and stored on your phone.

You can avoid all network use by not opening the map, or by using flight mode. Saving and finding your car work offline.

## Sharing and export

ParkPin shares nothing by itself. When **you** tap Share or Export (CSV or GPX), Android's share sheet opens and the data goes only to the app you pick.

## Notifications

Meter reminders and quick-save messages are local notifications created on your phone. No push service is used.

## Backups

ParkPin excludes its data from Google cloud backup. If you move to a new phone with a direct device-to-device transfer, your spots, settings and photos can be copied to the new phone.

## Keeping and deleting data

- Data stays on your phone until you delete it.
- Delete one spot in **History**, or everything in **Settings > Delete all history**.
- Uninstalling ParkPin, or **Android Settings > Apps > ParkPin > Storage > Clear storage**, removes all its data, including photos and cached map tiles.
- The developer holds no copy, so there is nothing to request from us. OpenFreeMap's and Google's own retention is described in their policies.

## Children

ParkPin is meant for drivers and is not directed at children under 13.

## Security

Data is kept in Android's app-private storage, which other apps cannot read. All network requests use HTTPS. Use a screen lock to protect your phone.

## Changes

This policy is published at <https://nikhil914.github.io/Car-park-locator/privacy/>. Changes are published at this address with a new effective date and noted in the release notes.

## Contact

Open an issue at <https://github.com/nikhil914/Car-park-locator/issues>. For a private question, use the developer contact email on the ParkPin Google Play listing.
