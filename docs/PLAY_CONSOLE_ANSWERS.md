# Play Console: App content answers (draft)

Drafted 5 December 2026. Console path for most items: **Policy and programmes > App content**. Items marked **OWNER** need a fact or decision only Nikhil has.

| Section | Draft answer | Notes |
|---|---|---|
| **Privacy policy** | https://nikhil914.github.io/parkpin/privacy/ | Hosted on the nikhil914.github.io site (`parkpin/privacy/index.html`). The same URL is in the app (`SettingsScreen.kt`, `PRIVACY_POLICY_URL`). |
| **App access** | "All functionality is available without special access." | Reviewer note: "No login. Tap 'I parked here' on Home to save a spot. Walk or use a mock-location app to see guidance. AR view: Guide > AR (needs camera). Quick save: add the 'Save parking' Quick Settings tile or widget from Settings > Quick save." |
| **Ads** | No, my app does not contain ads. | No ads SDK in the dependency tree. |
| **Content rating** (IARC questionnaire) | Category: Utility, productivity, communication or other. Violence, sexuality, language, controlled substances, gambling: all No. User interaction: users do not interact or exchange content. Shares user location with other users: **No**. Digital purchases: No. | Expected result: Everyone / PEGI 3 / USK 0. Location sharing is only through the system share sheet, started by the user. |
| **Target audience and content** | **OWNER**. Recommended: 18 and over (the app is for drivers). Appeals to children: No. | Choosing under-13 brings in the Families policy. |
| **News app** | No | |
| **Data safety** | See `docs/PLAY_DATA_SAFETY.md` | |
| **Government app** | No | |
| **Financial features** | My app doesn't provide any financial features. | Parking meter timer is a reminder only; no payment. |
| **Health apps** | My app does not have any health features. | No health permissions. Steps are counted from the accelerometer only to estimate walking position, not for fitness. `ACTIVITY_RECOGNITION` was removed in v1.0.1. |
| **Advertising ID** | No, my app does not use an advertising ID. | `AD_ID` is not in the merged manifest. |
| **Foreground service permissions** | Type `location`: "Quick save. When the user taps the Quick Settings tile, the home-screen widget or a ParkPin notification, ParkPin starts a short foreground service that gets one GPS fix (up to 15 seconds), saves the parking spot and stops. A notification is shown while it runs." Type `shortService`: "Fallback that only lets the same service post its result if Android refuses the location type; it does no location work." | Use case: **Other** (none of the location presets fit a one-off save). A video link is required for each declared type. Record: pull down Quick Settings, tap "Save parking", show the notification and the saved spot. Upload it unlisted to YouTube and paste the link. |
| **Location permissions** (mandatory by **27 Jan 2027**) | Core feature: "Find my parked car." Why precise: "The app saves the car's position and guides the user back on foot, often in car parks where cars are a few metres apart. Approximate location is about 2 km, which cannot find a car. The guide updates distance and direction continuously as the user walks, so a one-time location button is not enough. Location is used only while the app is visible or in a quick save the user started; ParkPin does not request background location." | When ParkPin targets API 37, move the one-tap Save to the Android location button. |
| **Exact alarm** | No declaration needed. | ParkPin uses `SCHEDULE_EXACT_ALARM` (user-granted), not `USE_EXACT_ALARM`. |
| **Photo and video permissions** | Not needed. | No READ_MEDIA_* permissions. Photos are taken through the camera app into app storage. |
| **EU Digital Services Act: trader status** | **OWNER**. A free hobby app with no income from it is usually "not a trader". Choosing "trader" shows your address and phone number on the listing in the EU. | Console > **Account details** or the trader banner in **App content**. |
| **Developer verification / package registration** | Play distribution is registered automatically. **OWNER:** because ParkPin is also distributed as an APK on GitHub, register `com.realworldmagic.parkpin` and the GitHub signing key for distribution outside Play when the Console offers it (enforcement worldwide in 2027). | See `RELEASE_READINESS.md`, item I-5. |
| **App signing** | Use Play App Signing with a Google-generated app signing key. Upload with the new upload key. | See `docs/RELEASING.md`. |
| **Countries** | **OWNER** | Console > Production (or testing track) > Countries / regions. |
| **Pricing** | Free | Cannot change from free to paid later. |
