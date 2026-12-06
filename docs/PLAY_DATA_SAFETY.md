# Play Console: Data safety form (draft)

Console path: **Policy and programmes > App content > Data safety**. Drafted 5 December 2026 from the code at the head of the release branch. Re-check this file whenever a dependency, permission or network call changes. It must match the privacy policy at https://nikhil914.github.io/parkpin/privacy/.

## How Google defines the terms

- **Collected** means data leaves the device (to the developer or a third party). Data that only stays on the device is not collected.
- **Shared** means data goes to a third party. A transfer the user starts and expects (share sheet, export) is not sharing. Data handled by a service provider for the developer is not sharing.
- **Ephemeral** processing means the data is used only in memory to serve the request, and not kept.

## What ParkPin sends off the device

| Flow | Data | Who receives it | Started by |
|---|---|---|---|
| Map tiles, style, fonts | IP address, tile coordinates (the map area on screen), user-agent | OpenFreeMap (through Cloudflare) | Opening the map, or "Save offline area" |
| Fused Location Provider | Location, handled by Google Play services on the device | Google, under the device's own Google location settings | Saving or guiding |
| Share spot / Export CSV or GPX | Location, time, note, floor, photo | The app the user picks | The user |

Nothing else. No analytics, crash reporting, ads, accounts or backend.

## Recommended answers

| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **Yes** (conservative), declaring Approximate location only. See the alternative below. | Map tile requests show OpenFreeMap the approximate area being viewed, usually near the user. |
| Is all user data encrypted in transit? | **Yes** | All requests are HTTPS. Cleartext is denied. |
| Do you provide a way for users to request that their data is deleted? | **Yes** | Delete spots or all history in the app. Clear storage or uninstall. The developer holds no copy. |

### Data types

| Category / type | Collected | Shared | Ephemeral | Required or optional | Purpose |
|---|---|---|---|---|---|
| Location > Approximate location | Yes | No (OpenFreeMap acts as the tile provider for the app) | Yes | Optional (only when the map is used) | App functionality |
| Location > Precise location | No | No | | | Stays on the device |
| Photos and videos > Photos | No | No | | | Stays on the device; shared only by the user |
| App activity, App info and performance, Device or other IDs, Personal info, Financial info, Health, Messages, Contacts, Calendar, Audio, Files, Web browsing | No | No | | | |

### Alternative (OWNER decision)

Answer **"No data collected"**. The argument: ParkPin sends no user data in a tile request, only the tile address, and the IP address is a by-product of any network request. Many map apps answer this way. It is weaker if a reviewer treats tile coordinates as approximate location. The conservative answer above costs nothing but one line on the store listing.

### Google Play services location

Google's Data safety guidance says you must declare data that your app's SDKs collect. The Fused Location Provider runs inside Google Play services, under the user's own Google settings, and does not send data on ParkPin's behalf. Recommended: do not declare it as collected by ParkPin, and keep the sentence about it in the privacy policy. **OWNER ACTION:** after the first upload, check **Console > App content > Data safety** for any SDK hint Google pre-fills, and **Policy and programmes > SDK Index** for warnings.

## Security practices section

- Data is encrypted in transit: **Yes**.
- Users can request deletion: **Yes** (in-app deletion).
- Committed to the Families policy: **No** (not a children's app).
- Independent security review (MASA): **No**.
