# ParkPin: Google Play release readiness

- **Audit date:** 5 December 2026
- **Code audited:** branch `claude/project-thread-7idqik` (PR #1, UI/UX refresh, head `fb61841`) on top of `main` (`011636d`). PR #1 does not change the manifest or Gradle files, so the build findings apply to both.
- **Binary audited:** `parkpin-0.1.apk` from GitHub release `0.1` (53,668,436 bytes, built from `main` `06b8c09`). The merged manifest, native libraries and signature below come from this APK, read with androguard.
- **Limits:** this environment cannot build Android code (dl.google.com is blocked), so nothing was compiled or run here. GitHub Actions is the build. The release dependency tree could not be resolved locally; see section 3.
- **Phase:** 3 of 3. Phase 1 audit, Phase 2 fixes and this report are all in PR #2 (branch `claude/project-thread-if1hoc`). PR #2 also contains PR #1, because the fixes build on the UI refresh; once PR #1 merges, PR #2 shows only its own changes.
- **Phase 2 verification:** Android CI run [47551522616](https://github.com/nikhil914/Car-park-locator/actions/runs/47551522616) on `f64eb63`: unit tests, blocking release lint, debug and release APK, release .aab, `zipalign -c -P 16` ("Verification successful"), merged-manifest dump (no Vulkan feature, no `ACCESS_WIFI_STATE`). Nothing was run on a device.

Status key: **PASS** meets the requirement. **FIX** needs a code or CI change. **OWNER ACTION** needs Nikhil (Play Console, accounts, decisions). **N/A** does not apply.

## 0. Verdict

**Not ready to publish yet, but the code side is close.** Phase 2 fixed every code and CI blocker the audit found: CI now builds a signed .aab with a versionCode it owns, resource shrinking is on, release lint blocks, the 16 KB check passes, MapLibre no longer requires Vulkan, the spot-photo crash is fixed, the privacy policy matches the code and is linked in the app, and car-Bluetooth auto-save always asks first. What remains is owner work, in order: (1) the owner facts (account type and date, ages, support email, legal name, countries, trader status), (2) a new upload key and Play App Signing, (3) a public privacy-policy URL, (4) a real-device test, (5) the Play Console declarations, above all **precise location by 27 Jan 2027** and foreground service, (6) store graphics, and (7) the 12-tester, 14-day closed test if the account is personal and was created after 13 Nov 2023. Not done in code, and not blocking: landscape and tablet layout checks, a Baseline Profile, a splash screen for Android 8 to 11, and automated accessibility checks, because each needs a device or emulator run.

## 0a. Phase 2 changes

| Commit | Change | Items |
|---|---|---|
| [ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707) | versionCode/versionName from CI; .aab in release.yml; mapping.txt attached; resource shrinking; native symbol level; release lint gate; 16 KB zipalign check; dependency tree and merged manifest artifact; keystore patterns in `.gitignore` | A-6, A-8, A-11, A-13, A-14, F-6, H-1, J-1 |
| [4485916](https://github.com/nikhil914/Car-park-locator/commit/4485916) | MapLibre `android-sdk` (Vulkan, required) replaced by `android-sdk-opengl` | A-7, B-1 |
| [949eaa8](https://github.com/nikhil914/Car-park-locator/commit/949eaa8) | Ask for CAMERA before the spot photo; explain a denial; catch a missing camera app | B-4 |
| [4ce110d](https://github.com/nikhil914/Car-park-locator/commit/4ce110d) | `docs/PRIVACY_POLICY.md` rewritten from the code; accurate privacy text, a "Privacy policy" link and OpenFreeMap attribution in Settings | C-1, C-2 |
| [f64eb63](https://github.com/nikhil914/Car-park-locator/commit/f64eb63) | Car disconnect posts the one-tap notification on every API level (Nikhil chose this on 5 Dec 2026) | B-3 |
| this commit | `docs/PLAY_DATA_SAFETY.md`, `docs/PLAY_LISTING.md`, `docs/PLAY_CONSOLE_ANSWERS.md`, `docs/RELEASING.md` (signing, rollout, halt rule, tester plan, feedback form); removed a no-op manifest line | C-3, I-1, I-3, J-2, J-3, A-9 docs |

## 0b. Phase 1 summary (5 Dec 2026, before the fixes)

**Not ready for Play yet.** Nothing here is a large rewrite, but these block a first submission:

1. **No .aab.** CI builds APKs only. Play needs an App Bundle, Play App Signing and a new (unexposed) upload key.
2. **Device reach.** The default MapLibre artifact adds `uses-feature android.hardware.vulkan.version required="true"`. Play will hide the app from every phone without Vulkan, even though `minSdk` is 26.
3. **Crash risk.** The spot-photo button starts the camera intent without the `CAMERA` permission. Because the app declares `CAMERA`, Android throws `SecurityException` when it is not granted.
4. **Privacy text is out of date.** `docs/PRIVACY.md` still names OpenStreetMap tile servers (the app now uses OpenFreeMap) and gets backups wrong. The in-app text says data "never leaves this device", but map tiles go to OpenFreeMap. There is no public privacy-policy URL and no link to it in the app.
5. **Play Console declarations.** Needed: the precise-location declaration (mandatory 27 Jan 2027), the foreground-service declaration (`location`, `shortService`), Data safety, content rating, target audience and trader status.
6. **Release pipeline.** versionCode is hard-coded to 1. Resource shrinking is off. mapping.txt is not archived. Lint failures do not fail the build.
7. **Owner facts unknown:** account type and creation date (decides the 12-tester closed test), target ages, support email, privacy-policy URL and countries.

## 1. App facts

| Fact | Value | Source |
|---|---|---|
| App name | ParkPin ("Where Did I Park?") | `info.md`, `strings.xml` |
| applicationId | `com.realworldmagic.parkpin` | `app/build.gradle.kts:12` |
| versionCode / versionName | 1 / 0.1.0 | `app/build.gradle.kts:15-16` |
| SDK levels | min 26, target 36, compile 37 | `app/build.gradle.kts:9-14` |
| Developer account type, created before or after 13 Nov 2023 | **OWNER ACTION** | not in the repo |
| Target audience ages | **OWNER ACTION** (`docs/PRIVACY.md` says the app is not aimed at under-13s) | |
| Monetisation | Free. No billing or ads SDKs. | dependency list |
| Accounts / login | None | code |
| Backend / network | No own backend. Map style, tiles and fonts from `tiles.openfreemap.org`. Fused location goes through Google Play services. | `OfflineRegions.kt:30` |
| Third-party SDKs | Google Play services location, MapLibre Native (pulls in OkHttp), AndroidX (CameraX, Room, WorkManager, DataStore, Compose) | `gradle/libs.versions.toml` |
| Countries / EU | **OWNER ACTION** | |
| Privacy policy URL | **OWNER ACTION** (none public; draft at `docs/PRIVACY.md`) | |
| Support email | **OWNER ACTION** | |
| Leave alone | Background location stays off (earlier decision) | `info.md` |
| Other distribution | Signed APK on GitHub Releases | release `0.1` |

## 2. Merged release manifest (from `parkpin-0.1.apk`)

### Permissions

| Permission | Added by | Runtime? | Justification | Status |
|---|---|---|---|---|
| ACCESS_FINE_LOCATION | app | yes | Save the car to within about 10 m and guide back. Coarse location (about 2 km) is useless for this. | needs Play declaration |
| ACCESS_COARSE_LOCATION | app | yes | Required alongside fine; the user can grant approximate only. | PASS |
| CAMERA | app | yes | AR guide preview. Also makes the spot-photo intent need it (B-4, fixed in 949eaa8). | PASS |
| POST_NOTIFICATIONS | app | yes (33+) | Meter reminders and quick-save results | PASS |
| ACTIVITY_RECOGNITION | app | yes (29+) | Step detector for dead reckoning, asked only on "Enable step tracking" | PASS |
| BLUETOOTH_CONNECT | app | yes (31+) | Pick the car's Bluetooth device and see it disconnect | PASS |
| BLUETOOTH (max 30) | app | no | Same, API 30 and lower | PASS |
| SCHEDULE_EXACT_ALARM | app | special access | Meter reminder at the exact time, with an inexact fallback. `USE_EXACT_ALARM` is not declared. | PASS |
| FOREGROUND_SERVICE, FOREGROUND_SERVICE_LOCATION | app | no | Quick save from the tile, widget or notification | needs Play FGS declaration |
| REQUEST_OBSERVE_COMPANION_DEVICE_PRESENCE, REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND | app | no | Car presence through CompanionDeviceManager (33+) | PASS (see B-3) |
| RECEIVE_BOOT_COMPLETED | app + WorkManager | no | Re-arm the meter reminder after a reboot | PASS |
| INTERNET, ACCESS_NETWORK_STATE | app + MapLibre/WorkManager | no | Map tiles, offline banner | PASS |
| ACCESS_WIFI_STATE | **library** (MapLibre `android-sdk`) | no | Not used | **Fixed** [4485916](https://github.com/nikhil914/Car-park-locator/commit/4485916): the OpenGL artifact does not declare it (checked in the CI merged manifest) |
| VIBRATE, WAKE_LOCK | app + WorkManager | no | Haptics; WorkManager | PASS |
| `com.realworldmagic.parkpin.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | androidx.core | signature | Internal to the app | PASS |
| `com.google.android.gms.permission.AD_ID` | not present | | No ads SDK | PASS. Answer "No" to the Advertising ID question. |
| ACCESS_BACKGROUND_LOCATION | not present | | Kept off on purpose | PASS |

### Features

| Feature | required | Note |
|---|---|---|
| camera, camera.any, compass, barometer, location, gps, network location, bluetooth, wifi, companion_device_setup | false | PASS |
| **android.hardware.vulkan.version 0x00400003 (Vulkan 1.0.3)** | **true** | **Fixed** [4485916](https://github.com/nikhil914/Car-park-locator/commit/4485916); gone from the CI merged manifest. Was: Added by `org.maplibre.gl:android-sdk`, whose default renderer is Vulkan. Play filters out devices without Vulkan. Switch to `android-sdk-opengl` (widest reach, smaller) or `android-sdk-vulkan-opengl` (picks at runtime, about 10 MB larger). |

### Components

| Component | exported | Guard | Status |
|---|---|---|---|
| MainActivity (launcher) | true | none (launcher). The `spotId` extra is validated (> 0) and only opens a local spot. | PASS |
| ParkTileService | true | `BIND_QUICK_SETTINGS_TILE` | PASS |
| CarCompanionService | true | `BIND_COMPANION_DEVICE_SERVICE` | PASS |
| BluetoothCarDisconnectReceiver | true | none. `ACL_DISCONNECTED` is a protected broadcast. | PASS. Optional hardening: add `android:permission="android.permission.BLUETOOTH_CONNECT"`. |
| WorkManager SystemJobService | true | `BIND_JOB_SERVICE` | PASS |
| WorkManager DiagnosticsReceiver, ProfileInstallReceiver | true | `DUMP` | PASS |
| All others (FileProvider, QuickSaveService, trampoline, widget, alarm receivers, GoogleApiActivity, InitializationProvider, Room, CameraX) | false | | PASS |

Application flags in the APK: no `debuggable`, no `testOnly`, no `usesCleartextTraffic`, no network security config (cleartext is denied by default at target ≥ 28), `extractNativeLibs=false`, `enableOnBackInvokedCallback=true`, `allowBackup=true` with rules.

## 3. Release dependency tree and SDK data collection

The full transitive tree cannot be resolved here (Google Maven is blocked). Phase 2 adds a CI step that saves `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` as an artifact. Direct dependencies from `gradle/libs.versions.toml`:

| SDK | Version | Collects or sends data? | Play SDK Index |
|---|---|---|---|
| com.google.android.gms:play-services-location | 21.4.0 | Fused location runs inside Google Play services on the device. Google may process location under the user's Google Location Accuracy setting. ParkPin sends nothing to Google itself. | Listed (Google). Could not read the index page (it renders with JavaScript only). **To check in Console → Android vitals → SDK.** |
| org.maplibre.gl:android-sdk (+ OkHttp, geojson, turf) | 13.7.1 | Sends HTTP requests to the style URL (`tiles.openfreemap.org`): IP address, tile coordinates (the area on screen), User-Agent. No telemetry in MapLibre. | Not checked (same reason) |
| androidx.camera:* | 1.6.2 | On device only. Frames are not stored. | Google, AndroidX |
| androidx.room, datastore, work, compose, navigation, lifecycle, activity, core | see toml | On device only | AndroidX |
| kotlinx-coroutines | 1.11.0 | none | n/a |

No analytics, crash reporting, ads, billing or AI SDKs.

## 4. Network endpoints

| Endpoint | When | What is sent |
|---|---|---|
| `https://tiles.openfreemap.org/styles/liberty` plus the tile, glyph and sprite URLs the style names (all `tiles.openfreemap.org`) | Map screen is open and online; "Save offline area" | IP, tile z/x/y (the approximate area viewed), User-Agent |
| Google Play services location (on device, IPC) | Saving, guide, map | Handled by Play services, not by the app |
| `https://www.openstreetmap.org/?mlat=…` | Only inside the text the user shares (`UiUtils.kt:107`). The app does not call it. | nothing |

OpenFreeMap terms (read 5 Dec 2026, <https://openfreemap.org/tos/>): offline downloads are allowed up to 3,000 tiles and 50 MB each, with at most 4 parallel requests and a unique User-Agent that identifies the app. ParkPin caps a download at 250 tiles (`OfflineAreaPlanner.kt:30`), which fits. **Still to verify:** MapLibre's parallel request count during an offline download, and whether its User-Agent names ParkPin. Requests go through Cloudflare. No SLA.

## 5. User and device data

| Data | Read from | Stored | Sent off the device? |
|---|---|---|---|
| Precise and approximate location | Fused or platform provider | Room DB (spots), only when the user saves | No (tile requests show the viewed area to OpenFreeMap) |
| Altitude, barometric pressure, accuracy | GPS, barometer | Room DB | No |
| Compass / orientation, step events | Sensors | Memory only | No |
| Camera frames (AR) | CameraX | Not stored | No |
| Spot photos | Camera app via FileProvider | `files/photos/` | No (only if the user shares) |
| Notes, floor label, meter time | User | Room DB | No (only if the user shares or exports) |
| Paired car Bluetooth MAC address, CDM association | Bluetooth / CDM | SharedPreferences `quicksave_prefs` | No |
| Settings | User | DataStore | No |
| CSV / GPX export (PR #1) | DB | `cache/exports/`, then the share sheet | Only to the app the user picks |
| Backups | | Cloud backup excludes everything. Device-to-device transfer copies the DB, DataStore and photos. | |

## 6. Audit table

### A. Build, SDK levels, packaging

| # | Requirement | Current state (evidence) | Status | Fix |
|---|---|---|---|---|
| A-1 | targetSdk meets the Play minimum (API 36 since 31 Aug 2026; no API 37 date announced as of 5 Dec 2026) | `targetSdk = 36`, `compileSdk = 37` (`app/build.gradle.kts:9,14`) | PASS | Watch for the API 37 deadline (usually August of the next year). |
| A-2 | minSdk chosen on purpose | 26 (Android 8.0), about 98% of devices. The Vulkan requirement (A-6) cuts that in practice. | PASS | Document it in RELEASING.md. |
| A-3 | Edge-to-edge | `enableEdgeToEdge()` with insets (`MainActivity.kt:35,49`, `ParkPinNavHost.kt:84,110`, `ArGuideScreen.kt:468`) | PASS (untested on a device) | Check on a gesture-nav and a 3-button-nav device. |
| A-4 | Predictive back | `enableOnBackInvokedCallback="true"` (`AndroidManifest.xml:52`). Navigation-Compose handles back. | PASS | Test the onboarding and dialog back paths. |
| A-5 | Large screens: orientation lock ignored at ≥ 600dp | `screenOrientation="portrait"` (`AndroidManifest.xml:62`). The AR screen swaps axes in landscape (`ArGuideScreen.kt:208`). Other screens use no window size classes. | FIX | Test every screen in landscape and resized on a tablet emulator. Add scrolling or two-pane where it clips. |
| A-6 | 16 KB page size | All 64-bit `.so` files (arm64-v8a, x86_64) have 16 KB LOAD alignment and are stored uncompressed. 32-bit `libmaplibre.so` is 4 KB, which is allowed. | PASS (ELF check; CI `zipalign -c -P 16` passes, [ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707)) | Done: `zipalign -c -P 16 -v 4` in CI for the universal APK, and check APK Analyzer on the .aab. |
| A-7 | Device reach not narrowed by accident | `vulkan.version required="true"` from MapLibre (section 2) | PASS ([4485916](https://github.com/nikhil914/Car-park-locator/commit/4485916)) | Now `org.maplibre.gl:android-sdk-opengl`. |
| A-8 | Ship an .aab | CI runs `assembleRelease` only (`release.yml:84,92`, `android.yml`). No `bundleRelease`. | PASS ([ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707)) | `bundleRelease` in both workflows; the APK stays for GitHub. |
| A-9 | Play App Signing and upload key | One key (`parkpin`, SHA-256 `4B:44:81:F7:…:F1:AF`) signs the GitHub APK. Its password was shown in an earlier chat, so treat it as exposed. | **OWNER ACTION** (steps in `docs/RELEASING.md`) | Recommended: make a **new** upload key for Play, let Google create the app signing key, and keep the old key for GitHub builds only. GitHub-installed copies then cannot update from Play (different signer); say so in the README. Document the Console → Setup → App signing → "Request upload key reset" steps. |
| A-10 | R8 minify | `isMinifyEnabled = true` (`app/build.gradle.kts:23`). CI builds release with R8. | PASS | |
| A-11 | Resource shrinking | `isShrinkResources` not set | PASS ([ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707)) | Set. |
| A-12 | Keep rules | `proguard-rules.pro` has only `-dontwarn` lines. Room and WorkManager ship consumer rules. No reflection or serialisation in app code. | PASS (verify with the pre-launch report) | |
| A-13 | Archive mapping.txt | Not uploaded anywhere | PASS ([ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707)) | Attached to each GitHub release and kept 90 days as an artifact. Play reads it from the .aab. |
| A-14 | versionCode strictly increases, set by CI | Hard-coded `versionCode = 1`, `versionName = "0.1.0"` (`app/build.gradle.kts:15-16`). The tag was `0.1`. | PASS ([ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707)) | Now: 100 + run number, and the tag. Was: take both from the tag or the run number in CI (for example `-PversionCode=${{ github.run_number }}`), defaulting to 1 locally. |
| A-15 | No debug leftovers | No StrictMode, no test endpoints, no cleartext, not debuggable (APK checked). 25 `Log.w/d/e` calls with no personal data (for example `QuickSaveService.kt:165`). | PASS | Optional: strip `Log.d` with R8 `-assumenosideeffects`. |
| A-16 | Explicit `android:exported` | Every component has it (section 2) | PASS | |
| A-17 | Backups | `dataExtractionRules` keeps everything out of the cloud and allows device transfer. `fullBackupContent` excludes everything (`res/xml/*`). | PASS | Fix the backup text in the privacy policy (C-1). |
| A-18 | APK size | 53.7 MB universal APK. 49.9 MB of it is native libraries for 4 ABIs. | PASS once A-8 is done | An .aab cuts the download to one ABI (about 15 to 20 MB est.). |

### B. Permissions

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| B-1 | Every permission justified; library extras removed | Section 2. `ACCESS_WIFI_STATE` came from a library. | PASS ([4485916](https://github.com/nikhil914/Car-park-locator/commit/4485916)) | Gone with the OpenGL artifact. |
| B-2 | Precise location declaration (Location Permissions policy, mandatory **27 Jan 2027**) | `ACCESS_FINE_LOCATION` (`AndroidManifest.xml:5`) | **OWNER ACTION** | Console → App content → Location permissions. Draft justification: "Saves the parked car within about 10 m and guides the user back with continuous distance and direction updates. Coarse location (about 2 km) cannot find a car in a car park. A one-time location button cannot drive a live guide." When targeting API 37, the Save action itself should move to the Android location button. |
| B-3 | Foreground service with location only continues a direct user action | Tile, widget and notification starts are user actions. But on API 26-29, a Bluetooth disconnect starts the location FGS with no user tap (`CarDisconnectHandler.kt:45`). On API 30+ it only posts a "tap to save" notification. | PASS ([f64eb63](https://github.com/nikhil914/Car-park-locator/commit/f64eb63), approved by Nikhil) | Done: the disconnect path posts the tap-to-save notification on every API level. This changes the feature on Android 8-10, so it needs your OK. |
| B-4 | Runtime permissions in context; app usable when denied | `PermissionGate` shows a rationale (`PermissionGate.kt:47-93`). But the spot photo calls `TakePicture` without asking for `CAMERA` (`SpotEditScreen.kt:179-182`). With `CAMERA` declared and not granted, that throws `SecurityException`. | PASS ([949eaa8](https://github.com/nikhil914/Car-park-locator/commit/949eaa8)) | Asks first, explains a denial, catches a missing camera app. Needs a device check. |
| B-5 | FGS types declared in Console (target 34+) | `location|shortService` (`AndroidManifest.xml:87`), WorkManager `location` (`:165`) | **OWNER ACTION** | Console → App content → Foreground service permissions. Describe quick save. A short video of the tile flow may be asked for. |
| B-6 | Exact alarms | `SCHEDULE_EXACT_ALARM` with a fallback, no `USE_EXACT_ALARM` | PASS | |
| B-7 | Advertising ID | Not declared by any library | PASS | Console answer: does not use an Advertising ID. |
| B-8 | Background location | Not requested | N/A | |

### C. Privacy and user data

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| C-1 | Privacy policy: public, accurate, names the developer, gives a contact | `docs/PRIVACY.md` exists but: it names "OpenStreetMap tile servers" (`:12,45`), the app uses OpenFreeMap; it says Google Drive backup may include data (`:56`), the rules exclude it; it says location is used only in the foreground, not true for B-3 on API 26-29; no contact email; developer is a GitHub handle; it does not cover the Bluetooth address, export or Cloudflare. No public URL. | Draft PASS ([4ce110d](https://github.com/nikhil914/Car-park-locator/commit/4ce110d)) + **OWNER ACTION** | Done: rewritten as `docs/PRIVACY_POLICY.md` from the code. Host it on a public page (GitHub Pages works). Owner supplies the legal name or trader name and the email. |
| C-2 | Privacy policy link inside the app | Settings shows only "Your data never leaves this device" (`SettingsScreen.kt:204`, PR #1). That is inaccurate because tiles go to OpenFreeMap. | PASS ([4ce110d](https://github.com/nikhil914/Car-park-locator/commit/4ce110d)) | Text corrected; link opens `PRIVACY_POLICY_URL` (GitHub file now; change it when the policy has its own site). |
| C-3 | Data safety form matches behaviour | Drafted | OWNER ACTION | See `docs/PLAY_DATA_SAFETY.md`. Expected answer: no data collected or shared by the developer; data encrypted in transit (HTTPS); deletion in the app. Owner decision: whether to treat OpenFreeMap tile requests as "Approximate location, shared, ephemeral". Recommended: disclose them in the policy and answer conservatively. |
| C-4 | Prominent disclosure | Location use is the core function and is explained in onboarding and the permission rationale | PASS | |
| C-5 | Account deletion | No accounts | N/A | |
| C-6 | AI features | None | N/A | |
| C-7 | No personal data in logs; HTTPS only | Logs hold no personal data; the only URL is HTTPS | PASS | |

### D. Audience, content and age

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| D-1 | Target audience | Unknown. A parking app suggests 18+ or 13+. | OWNER ACTION | Console → App content → Target audience and content. Recommend 18+ (drivers) to stay out of the Families programme. |
| D-2 | Content rating (IARC) | Not done | OWNER ACTION | Expected rating: Everyone / 3+. Answer "shares location with other users: No" (sharing is user-initiated through the share sheet). |
| D-3 | Play Age Signals | No age-sensitive features | N/A | |
| D-4 | UGC, gambling, health, finance | None. Notes and photos stay private. | N/A | |
| D-5 | Store listing does not appeal mainly to children | Draft in `docs/PLAY_LISTING.md` is aimed at drivers | PASS | |

### E. Monetisation

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| E-1 | Billing, subscriptions, ads | None | N/A | Console: Ads = No. |

### F. Stability, performance, quality

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| F-1 | Vitals thresholds (checked 5 Dec 2026): crash 1.09% overall / 8% per phone; ANR 0.47% / 8%; excessive partial wake locks 5%. New from **Feb 2027**: memory limits per RAM tier, and at least 25% DEX optimisation for apps with more than 10 MB of DEX. | DEX is 4.5 MB, so the DEX rule does not apply. No field data yet. | PASS so far | Watch Android vitals after the closed test. |
| F-2 | Main-thread work and Application.onCreate | `ParkPinApp.onCreate` builds the container and notification channels only. Room and DataStore are used through coroutines. | PASS (from code review) | Confirm with StrictMode in debug only, and with the pre-launch report. |
| F-3 | Baseline Profile | None (ProfileInstaller is present through Compose) | FIX | Add a `:baselineprofile` module (startup, Home, Map). This needs a device in CI. |
| F-4 | State survives process death, rotation, dark mode, font scale, language | ViewModels plus `rememberSaveable` in places. Never tested. Strings are hard-coded English (no localisation). | FIX (test) | Run the instrumented checks and a manual pass. |
| F-5 | Device matrix: minSdk 26, API 36, tablet, 16 KB image, low RAM; Play pre-launch report | Only one instrumented smoke test on API 34. The app has never run on a real device. | **OWNER ACTION + FIX** | Field test the GitHub APK on a phone. Add a CI emulator matrix (26, 36, 36 with 16 KB). Read the pre-launch report from the internal track. |
| F-6 | Lint with warnings as errors; tests | 232 tests, run in CI. Lint was `continue-on-error`. | PASS, partly ([ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707)) | Done: `lintRelease` blocks in CI and in release.yml; NewApi, MissingPermission and UnspecifiedRegisterReceiverFlag are errors. Not done: warnings as errors, because that needs a lint baseline generated on a machine that can build. |

### G. Accessibility and UX

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| G-1 | TalkBack labels, 48dp targets | Semantics work on History, Guide and Home (PR #1). Four `contentDescription = null` cases look decorative. `heightIn(min = 48.dp)` is used. | PASS (from code) | Run Accessibility Scanner on a device. |
| G-2 | Contrast ≥ 4.5:1, text at 200%, colour not the only signal | Not measured | FIX (test) | Add Compose accessibility checks to the UI tests. Test at the largest font size. |
| G-3 | No flashing above 3 Hz; respects reduce motion | Pulse animation respects the animator scale (`info.md`) | PASS | |
| G-4 | Timed interactions | Meter timer can be edited and the reminder lead time set | PASS | |
| G-5 | Adaptive icon with monochrome layer | Foreground, background and monochrome are present (`mipmap-anydpi-v26/ic_launcher.xml`). Monochrome reuses the coloured foreground. | PASS (check themed look) | |
| G-6 | Splash screen | No `core-splashscreen`. Android 12+ shows the system splash with the icon. API 26-30 shows the window background. | FIX (minor) | Add `androidx.core:core-splashscreen`. |
| G-7 | App name fits under the icon | "ParkPin" | PASS | |

### H. Security

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| H-1 | No secrets in the repo | Keystore and passwords live in GitHub secrets. `.gitignore` covers `local.properties`. No API keys (OpenFreeMap needs none). | PASS | Done ([ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707)): keystore and service-account patterns in `.gitignore`. |
| H-2 | Cleartext denied | Default at target 36, no override | PASS | |
| H-3 | Intents and deep links validated; FLAG_IMMUTABLE | No deep links. `spotId` is validated. Every PendingIntent uses `FLAG_IMMUTABLE` (`ParkTileService.kt:107`, `QuickSaveNotifications.kt:61,141`, `WidgetUpdater.kt:107`, `MeterReminderScheduler.kt:129,137`, `MeterReminderNotifier.kt:80`). | PASS | |
| H-4 | Play Integrity | No backend, no purchases | N/A | |
| H-5 | Dependencies current; SDK Index warnings | Versions are from late 2026. SDK Index not checked (see section 3). | OWNER ACTION | Check Console → Policy and programmes → SDK Index after the first upload. |
| H-6 | Exposed signing key | See A-9 | OWNER ACTION | |

### I. Store listing and Console

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| I-1 | `docs/PLAY_LISTING.md`: title ≤ 30, short ≤ 80, full ≤ 4000, assets, category, release notes | Drafted | OWNER ACTION (review) | `docs/PLAY_LISTING.md`. Title "ParkPin: Find My Parked Car" (27 characters). Category: Maps & Navigation. |
| I-2 | Assets: 512 px icon, 1024x500 feature graphic, 2 to 8 phone screenshots, tablet screenshots (large screens are supported at target 36) | Icon and feature graphic done in `docs/store/`. Screenshots not done. | OWNER ACTION (screenshots) | Screenshots need a device or emulator run. I can script the emulator ones in CI. |
| I-3 | `docs/PLAY_CONSOLE_ANSWERS.md` | Drafted | OWNER ACTION (review) | |
| I-4 | EU DSA trader status (Console declaration from Nov 2026) | Unknown | OWNER ACTION | Console → Account details or Policy → Trader status. A free hobby app with no income is usually "not a trader". Your call. |
| I-5 | Developer verification / package registration | Play-only distribution is registered automatically. **ParkPin is also on GitHub Releases.** Enforcement outside Play starts in Brazil, Indonesia, Singapore and Thailand (30 Sep 2026), then worldwide in 2027. | OWNER ACTION | In Play Console, register `com.realworldmagic.parkpin` and the GitHub signing key for distribution outside Play. Otherwise certified devices will block GitHub installs. |

### J. Release process

| # | Requirement | Current state | Status | Fix |
|---|---|---|---|---|
| J-1 | CI builds a signed .aab from a tag, runs tests and lint, stores the .aab, mapping and symbols | Signed .aab and APK from a tag, unit tests, release lint, mapping, 16 KB check ([ae8a707](https://github.com/nikhil914/Car-park-locator/commit/ae8a707)) | PASS (runs on the next tag) | Extend `release.yml`. Native debug symbols: set `ndk.debugSymbolLevel = "SYMBOL_TABLE"` (MapLibre ships stripped libraries, so there may be nothing to add). |
| J-2 | `docs/RELEASING.md`: internal, closed, then production with a staged rollout and halt rule | `docs/RELEASING.md` | PASS | Internal → closed → production at 5% / 20% / 50% / 100%. Halt if crash rate goes above 1% or a new top crash appears. |
| J-3 | 12 testers for 14 days in a row (personal accounts created after 13 Nov 2023) | Depends on the account | OWNER ACTION | Tester plan and feedback form in `docs/RELEASING.md`. |
| J-4 | Reviewer notes | None needed (no login) | PASS | Explain in App access how to reach the AR and quick-save features. |

## 7. OWNER ACTION list (in order)

1. **Review and merge** PR #1, then PR #2.
2. **Fill the placeholders** marked `[OWNER: …]` in `docs/PLAY_LISTING.md` (support email). The privacy policy names the developer as nikhil914 with GitHub issues as contact; change it if you want a legal name or email there. Decide account type and creation date, target ages, countries and DSA trader status.
3. **Field test** the current APK on your phone (open lot, garage, airplane mode, permissions denied).
4. **Make a new upload key** on your own machine. Keep it out of the chat. Add it as new GitHub secrets (Settings → Secrets and variables → Actions). Steps in `docs/RELEASING.md`.
5. **Play Console → Create app** (`com.realworldmagic.parkpin`). Enrol in Play App Signing and upload the first .aab (from a `v…` tag) to Internal testing.
6. **Turn on GitHub Pages** (Settings → Pages → Deploy from a branch → `main`, `/docs`) after merging, check <https://nikhil914.github.io/Car-park-locator/privacy/>, and paste that URL into Console → App content → Privacy policy. The app already links to it.
7. **Console → App content** (answers in `docs/PLAY_CONSOLE_ANSWERS.md`): App access, Ads, Content rating, Target audience, Data safety, Government app, Financial features, Health, Advertising ID, **Foreground service permissions**, **Location permissions (by 27 Jan 2027)**.
8. **Console → Store presence → Main store listing:** text from `PLAY_LISTING.md`, icon, feature graphic, screenshots.
9. **Closed test** with at least 12 testers for 14 days (if the account rule applies), then **apply for production access**.
10. **Developer verification:** register the package and GitHub key for distribution outside Play.

## 8. Risks and recommendations (not strict requirements)

- **Device checks still owed:** landscape and resizable layout on a tablet (A-5), process death and font scale (F-4), contrast and 200% text (G-2), the camera permission flow (B-4), and a 16 KB emulator image. Play's pre-launch report on the internal track covers part of this for free.
- **Baseline Profile** (F-3) and **splash screen for Android 8 to 11** (G-6): not done. Both need a build machine with an emulator; Android 12+ already shows the system splash.
- **Lint warnings as errors:** needs a baseline file generated by a real build first.

- **API 37 location button:** when targeting Android 17, a one-time precise fix has to use the location button. Plan to put the Save action on it.
- **OpenFreeMap:** free, no SLA, served through Cloudflare. If it goes down, the map breaks but saving and guiding still work offline. Consider a style URL that can be changed remotely, or a fallback provider.
- **Signer split:** after Play App Signing, GitHub and Play builds have different signers and cannot update each other. Tell GitHub users.
- **Localisation:** English only. Fine for launch, but it limits reach.
- **Old GitHub releases and tags** (`releasse`, `0.1`): clean them up so the versioning story stays clear.
- **`scripts/setup-sdk.sh`** is outdated (android-35).

## 9. Official pages checked (all on 5 December 2026)

| Page | What it confirmed |
|---|---|
| <https://developer.android.com/google/play/requirements/target-sdk> | API 36 for new apps and updates since 31 Aug 2026. No API 37 date listed. |
| <https://support.google.com/googleplay/android-developer/answer/18100766> | Policy update of 29 Oct 2026: location policy mandatory 27 Jan 2027, fine-location declaration, location button for API 37+, trader status from Nov 2026, memory and code-optimisation requirements from Feb 2027. |
| <https://support.google.com/googleplay/android-developer/answer/16909972> | Location policy text: a FGS may access location only to continue a direct user action, and must stop after it. |
| <https://support.google.com/googleplay/android-developer/answer/14151465> | 12 testers, 14 consecutive days, personal accounts created after 13 Nov 2023. |
| <https://developer.android.com/google/play/vitals> | Crash 1.09% / 8%, ANR 0.47% / 8%, wake locks 5%. Memory and DEX thresholds from Feb 2027. |
| <https://developer.android.com/developer-verification/guides> | Play-only distribution is auto-registered. Distribution outside Play must be registered. Enforcement timeline. |
| <https://maplibre.org/maplibre-native/android/examples/artifacts/> | `android-sdk` is Vulkan by default. OpenGL and dual artifacts exist. |
| <https://openfreemap.org/tos/> | Offline download limits: 3,000 tiles, 50 MB, 4 parallel requests, unique User-Agent. |
| Google Play SDK Index (play.google.com/sdks) | Could not be read without JavaScript. Check it in Console. |
