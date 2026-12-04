# info.md — LLM context dump (ParkPin / car-park-locator). Snapshot 2026-12-04, main=06b8c09. Dense; (v)=verified (u)=unverified (est)=estimate (?)=unknown.

## U
user=GitHub nikhil914 | email=private, not stored here | git author used: name=nikhil914
goal: Android app "Where Did I Park?" offline locator, part of "Real-World Magic" AR Toolbox; asked for deep research + own suggestions + roadmap + start building
prefs: wants heavy parallelism ("multi thread", "consume a lot of tokens") → many parallel subagents OK | short replies (caveman/terse mode active in session) | wants Claude to act directly ("do it yourself")
decisions: build in repo nikhil914/Car-park-locator (main) | no ACCESS_BACKGROUND_LOCATION by default (Claude decided, user did not object; auto-save falls back to one-tap notif) | user asked Claude to GENERATE release keystore and give it to them (done; user added 4 GH secrets themselves) | user created releases manually in GH UI
rejected/none explicit
user habits: makes typos in tags (created release tags "releasse" and "0.1" instead of v0.1.0-beta.1)

## P
app=ParkPin "Where Did I Park?" | applicationId/namespace=com.realworldmagic.parkpin | versionName 0.1.0 versionCode 1 | minSdk26 targetSdk36 compileSdk37
features done(code, CI-built, NOT device-tested): one-tap save (best-of-N GPS fix, accuracy, barometer pressure) | Guide screen (compass arrow, distance, ETA, cardinal+clock dir, arrival haptic, GPS-weak, calibration prompt, mock-location warn, floor hint "~N floors below", PDR "Estimated (no GPS) ±N m", Enable step tracking btn) | AR guide (CameraX + overlay pin, roll-aware projection, horizon line, edge arrows, centered haptic tick ±5°, sonar vibration option) | Map (MapLibre+OpenFreeMap, user dot, car pin, dashed line, FABs, offline banner, save ~1km offline area z14-17, list/delete regions) | History (list, guide, swipe/delete+a11y action) | Spot edit (note, floor label, photo via FileProvider, meter timer 15/30/60/120/custom, share geo: + OSM link) | Settings (units, reminder lead, AR toggle, keep screen on, delete all, quick-save section: add QS tile (API33+ requestAddTileService), add widget (requestPinAppWidget), pick car BT bonded device or CDM chooser API33+, forget car) | Quick Settings tile | home widget (RemoteViews) | car BT disconnect → save / one-tap notif | meter reminders exact alarm | TalkBack semantics
scope out / not done: Activity Recognition IN_VEHICLE→WALKING, ARCore Geospatial, generic pin-anything, Wear OS, Android Auto, other AR tools (ruler/level/star-finder), Play App Signing setup, Play location declaration

## ARCH
repo=github.com/nikhil914/Car-park-locator (renamed case; old car-park-locator redirects) | local=/home/user/car-park-locator (/home/user/ParkPin symlink → it) | default branch main | single module :app | manual DI
pkg root app/src/main/java/com/realworldmagic/parkpin/:
 ParkPinApp.kt(Application, container, notif channels) | MainActivity.kt(Compose host, intent extra "spotId" Long → guide, onNewIntent)
 di/AppContainer.kt: parkingRepository, settingsRepository, locationProvider, compassSensor(alias)=headingProvider:HeadingProvider, barometerSensor, database, meterReminderScheduler. Access: (ctx.applicationContext as ParkPinApp).container
 domain/(pure Kotlin, no android.*): GeoPoint(lat,lng; isValid rejects non-finite/out-of-range/null-island 0,0) | LocationFix(point,accuracyM,altitudeM?,timeMs,provider,isMock) | ParkingSpot(id,point,accuracyM,altitudeM?,savedAtMs,note,floorLabel?,photoUri?,meterExpiresAtMs?,isActive,address?,pressureHpa?) | Heading(azimuthDeg,pitchDeg,rollDeg,accuracy; ACCURACY_UNRELIABLE0/LOW1/MEDIUM2/HIGH3; needsCalibration) | GeoMath | ClockDirection.hour() | GuidanceState(+mockLocation) | GuidanceCalculator.calculate() | GuidanceTracker(AccuracyFilter→DeadReckoning fuse→ArrivalDetector) | ArrivalDetector | AccuracyFilter | HeadingSmoother | BarometricFloorEstimator | ArProjection.project(...deviceRollDeg) + horizon() | OrientationMath(quaternion→camera az/elev/roll) | DeadReckoning + fuse() | StepEvent | FixFreshness | OfflineAreaPlanner | AimFeedback | AnnouncementThrottle | SpokenText
 data/: db/ParkingSpotEntity, ParkingDao, ParkPinDatabase(Room v1, exportSchema, schemas at app/schemas), Mappers | ParkingRepository(observeActiveSpot, observeHistory, observeSpot(id), getSpot(id), saveNewSpot(deactivates prev, txn), update, clearActive, delete, deleteAll) | SettingsRepository(DataStore; AppSettings(useMetric=true, meterReminderLeadMinutes=10, arEnabled=true, keepScreenOn=true))
 location/: LocationProvider(locationUpdates(intervalMs), currentFix(timeoutMs), lastKnownFix()) | FusedLocationProvider | PlatformLocationProvider | LocationProviderFactory(GoogleApiAvailability) | LocationMappers | SpotCapture.captureBestFix(provider,maxWaitMs=15000,targetAccuracyM=10f):CaptureResult(fix?,approximate,isMock)
 sensors/: HeadingProvider(headingUpdates(cameraMode), isAvailable, setLastKnownLocation) | FusedHeadingProvider(FusedOrientationProviderClient, fallback CompassSensor if no update in 3000ms) | CompassSensor(TYPE_ROTATION_VECTOR, fallback accel+mag, declination GeomagneticField) | BarometerSensor | StepSensor(TYPE_STEP_DETECTOR)
 reminders/: MeterReminderScheduler(schedule(spotId,expiresAtMs,leadMinutes)→mode; cancel; cancelAll; setAlarmClock if canScheduleExactAlarms else setWindow; WorkManager if due now or SecurityException) | MeterAlarmReceiver | MeterReminderNotifier | MeterReminderRescheduleReceiver(BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED, SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) | MeterReminderWorker(skips deleted spots) | NotificationChannels("meter_reminders")
 quicksave/: QuickSaveService(FGS type location|shortService) | QuickSaveTrampolineActivity(translucent, showWhenLocked; gives WIU location for tile on API30+) | ParkTileService | ParkWidgetProvider | WidgetUpdater.refreshAll(ctx)(widgets + TileService.requestListeningState) | BluetoothCarDisconnectReceiver(ACL_DISCONNECTED) | CarCompanionService(CDM presence API33+) | CarAssociation | CarDisconnectHandler | QuickSaveCore | QuickSaveWorker(expedited) | QuickSavePrefs(SharedPrefs "quicksave_prefs", key car_bt_address, 90s debounce) | QuickSaveNotifications(channel "quick_save") | QuickSavePermissions | QuickSaveTime
 ui/: theme(Color,Theme dynamic color 31+,Type) | navigation/ParkPinNavHost(routes home, guide/{spotId}, ar/{spotId}, map/{spotId}, history, settings, spotEdit/{spotId}; spotId -1=active; bottom bar Home/Map/History/Settings) | components(PermissionGate, DirectionArrow, StatusChips(DistanceText,AccuracyBadge,GpsStatusChip,MeterCountdownChip), CompassCalibrationDialog, Accessibility) | home/ guide/ ar/(ArGuideScreen, ArMath FOV from Camera2CameraInfo) map/(MapScreen, MapViewModel, OfflineRegions: MapStyle.STYLE_URL="https://tiles.openfreemap.org/styles/liberty", ATTRIBUTION="OpenFreeMap © OpenMapTiles © OpenStreetMap contributors") history/ spot/ settings/(+QuickSaveSettingsSection) util/UiUtils | ViewModels via viewModelFactory{initializer{}} + StateFlow + collectAsStateWithLifecycle
 res: strings.xml, quicksave_strings.xml, themes.xml(Theme.ParkPin), colors(+night), adaptive icon, ic_stat_parkpin, quicksave_widget layout/info, file_paths.xml(photos/), backup/data_extraction rules
manifest perms: ACCESS_FINE/COARSE_LOCATION, CAMERA, POST_NOTIFICATIONS, INTERNET, ACCESS_NETWORK_STATE, VIBRATE, WAKE_LOCK, ACTIVITY_RECOGNITION, SCHEDULE_EXACT_ALARM, RECEIVE_BOOT_COMPLETED, FOREGROUND_SERVICE, FOREGROUND_SERVICE_LOCATION, BLUETOOTH(max30), BLUETOOTH_CONNECT, REQUEST_OBSERVE_COMPANION_DEVICE_PRESENCE, REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND | NOT: ACCESS_BACKGROUND_LOCATION, USE_EXACT_ALARM | application enableOnBackInvokedCallback=true | MainActivity portrait (ignored sw600dp+ on API36)
tests: app/src/test 219 @Test total incl androidTest(1 smoke MainActivitySmokeTest) (v count in sources) — domain JVM tests + Robolectric (ParkingDao, ParkingRepositoryImpl, SettingsRepository, PlatformLocationProvider, SpotCapture, MeterReminderScheduler/Worker, CompassSensor) + Compose UI (DirectionArrow, PermissionGate, HistoryScreen); test/resources/robolectric.properties; testutil/TestSpots
docs/: ARCHITECTURE.md(contract), ROADMAP.md(20 [x]), RESEARCH.md(~750 lines), BUILD.md, TESTING.md, PRIVACY.md, QUICKSAVE.md(manifest snippets+Android caveats), DEAD_RECKONING.md | README.md, LICENSE MIT 2026 nikhil914 | .github/ISSUE_TEMPLATE(bug,feature), pull_request_template.md
scripts/: jvm-domain-test.sh(domain tests in plain Kotlin/JVM project at /tmp/parkpin-jvm-domain, Kotlin 2.4.21, no AGP) | setup-sdk.sh(builds fake android-35 SDK skeleton; OUTDATED vs compileSdk37)

## DS
palette: deep indigo + teal accent, Material3, dark mode, dynamic color API31+ (exact hex ?: see ui/theme/Color.kt) | huge circular pulsing "I parked here" btn | reduce-motion respected (animator scale 0) | min 48dp targets | TalkBack: ACTIVE label hidden (clearAndSetSemantics), row stateDescription "Active spot", delete btn desc "Delete spot from <time>", custom a11y action "Delete spot", throttled liveRegion distance | hardcoded English strings in Kotlin

## CALC
haversine R=6371008.8 m | initialBearing 0..360 true N | relative=normalize(bearing−heading) −180..180 | ETA speed 1.35 m/s | ft 0.3048, mi 1609.344
save: collect fixes ≤15 s, keep best, stop at ≤10 m; else last-known ≤10 min old flagged approximate (APPROXIMATE_ACCURACY_M=30) | reject fixes older 120 s live, future skew >60 s, null island, invalid
arrival: dist<max(8 m, accuracy capped 30 m) ×3 consecutive → arrived; leave >20 m; reset on spot change; NaN ignored
gpsWeak accuracy>30 m | AccuracyFilter max fix accuracy 100 m in guide
heading smoothing circular exp α≈0.15 | fused heading needsCalibration when headingErrorDegrees>25° | camera-mode north offset learnt while phone flat (u, device check needed)
AR: project via relative bearing, elevation, pitch, FOV (default ~60° h, from Camera2 sensor size), rotate offset by −roll; centered ±5°
floor: pressure-altitude, STANDARD_SEA_LEVEL_HPA=1013.25, floor height 3.0 m, deadband 1.5 m, reliable only if saved<6 h (fresh<1 h)
PDR: step 0.72 m, reset on fix accuracy≤15 m, drift 5% of distance, max useful 600 m, GPS max age 10 s, provider "pdr"
offline area: half-size 500 m (~1 km box), z14-17, MAX_TILES=250
meter reminder: fire at expires−lead(default 10 min); minutes left rounded up
quicksave BT debounce 90 s

## RES
(source=docs/RESEARCH.md by subagent; some via search snippets marked (u) in doc; sites developers.google.com, support.google.com, OSM tile policy, maplibre.org, openfreemap.org unreachable from sandbox)
Play: ACCESS_FINE_LOCATION apps must file Play Console location declaration; form opens Nov 2026, mandatory 2027-01-27 (u) | apps targeting API37 needing one-time location must use new location button (u) | Play requires targetSdk 36 since 2026-08-31 (u) → done
osmdroid archived 2024-11-20 (u) | OSM tile policy forbids bulk/offline download from tile.openstreetmap.org (u) → migrated to MapLibre + OpenFreeMap (claimed offline-friendly, terms NOT verified)
WorkManager delay deferred by Doze → switched to setAlarmClock/setWindow (done)
FusedOrientationProviderClient exists in play-services-location 21.3.0+ (v compiled in CI) → used
competitors: Google Maps Android no auto parking save (u); none combine offline+AR+floor estimation (u)
versions latest stable late 2026 (u, used & CI-v): AGP 9.5.0, Kotlin 2.4.21, KSP 2.3.13, Compose BOM 2026.09.00, Room 2.8.5, CameraX 1.6.2, WorkManager 2.12.0, play-services-location 21.4.0, MapLibre 13.7.1
MapLibre ≥13.1.0 ships Kotlin 2.2 metadata (needs Kotlin ≥2.2) (v CI)
Android FGS/WIU caveats (from QUICKSAVE.md): API31+ bg FGS start restricted (exemptions: widget/notif interaction, CDM + REQUEST_COMPANION_START_FOREGROUND_SERVICES_FROM_BACKGROUND, battery-opt off) | API34+ location FGS needs WIU at creation; tile click not WIU-exempt → trampoline activity | ACL_DISCONNECTED still delivered to manifest receivers, needs BLUETOOTH_CONNECT on 31+ | startActivityAndCollapse(Intent) throws on target34+, use PendingIntent | CDM onDeviceAppeared/Disappeared deprecated API36
RESEARCH.md also has: 12 architecture changes, 21-item feature effort/impact table (not all actioned)

## ENV
container: cloud sandbox, JDK21, Gradle 8.14.3 at /opt/gradle (wrapper now 9.6.1), no Android SDK
BLOCKED: dl.google.com (403) → maven.google.com redirects there → AGP/androidx unresolvable → NO local Android build | GitHub Releases API create/edit (HTTP 403 "not permitted for this session type") | git push of tags (HTTP 403) | git push --delete remote branch (auto-mode classifier denied) | GH Actions secrets API (403) | artifact download blob (403) | GraphQL (use gh api REST) | GitHub MCP server
ALLOWED: git push branches/main, gh api REST, gh run list/view/--log-failed, gh workflow run (dispatch worked), maven central, plugins.gradle.org, raw.githubusercontent.com
workaround: GitHub Actions CI = compiler. Push branch → poll `gh run list -R nikhil914/Car-park-locator --branch <b> -L 1` → errors `gh run view <id> -R nikhil914/Car-park-locator --log-failed | grep -E "e: |error:|What went wrong|FAILED"`
local domain tests: `scripts/jvm-domain-test.sh` (v passes)
git: remote.origin.fetch was empty → set `+refs/heads/*:refs/remotes/origin/*` | .gitignore has .gradle/ build/ local.properties .idea/ *.iml .android-sdk/ .claude/ | local.properties sdk.dir=/home/user/android-sdk (fake SDK, gitignored)
CI .github/workflows/android.yml: on push all branches ('**'), PR→main, dispatch; concurrency cancel-in-progress; JDK21; steps: licenses, local.properties from ANDROID_HOME, `./gradlew --no-daemon :app:testDebugUnitTest`, lintDebug(continue-on-error), assembleDebug, assembleRelease (R8 check), upload artifacts app-debug-apk/test-reports/lint-report
instrumented.yml: reactivecircus/android-emulator-runner API34 x86_64 connectedDebugAndroidTest on dispatch + push main (status ok at dbef658)
release.yml: on push tags ['v*','[0-9]*'] + workflow_dispatch(input tag required); RELEASE_TAG=inputs.tag||ref_name; JDK21; decode KEYSTORE_BASE64; testDebugUnitTest; assembleRelease signed via -Pandroid.injected.signing.store.file/store.password/key.alias/key.password; if unsigned also assembleDebug; files dist/*.apk named parkpin-<tag>.apk | -unsigned.apk | -debug.apk; softprops/action-gh-release@v2 tag_name=RELEASE_TAG, prerelease if tag contains '-'
release cmd (works from session): `gh workflow run release.yml -R nikhil914/Car-park-locator --ref main -f tag=<existing-release-tag>` (release+tag must already exist, created by user in UI)
secrets (live in GH repo Settings→Secrets→Actions, added by user, values NOT here): KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS(=parkpin), KEY_PASSWORD | keystore: PKCS12 RSA4096 SHA384withRSA, validity 10000 d, alias parkpin, DN "CN=ParkPin, OU=Real-World Magic, O=nikhil914, C=IN", cert SHA-256 4B:44:81:F7:D7:E4:4C:07:4D:54:B5:B2:84:22:E2:43:2C:A7:E0:80:AF:8E:02:15:14:19:22:8D:DC:90:F1:AF | file was in session scratchpad (ephemeral); user has the .jks + password; password was shown in chat → treat as exposed; use as Play upload key only
build (with real SDK): `./gradlew :app:assembleDebug` | `./gradlew :app:testDebugUnitTest` (no testReleaseUnitTest on AGP 9) | `./gradlew :app:assembleRelease`
AGP9 notes: built-in Kotlin (no org.jetbrains.kotlin.android plugin), `kotlin { compilerOptions { jvmTarget = JVM_17 } }`; plugins: android.application, kotlin.compose, ksp | Robolectric 4.17 SDK36 needs JDK21 + `--add-exports/--add-opens java.base/jdk.internal.access` in unitTests.all | unitTests.isIncludeAndroidResources=true, isReturnDefaultValues=true, maxHeap 2g

## AVOID
dl.google.com blocked → sdkmanager/AGP fetch impossible locally → use CI as compiler
fake SDK (android.jar from raw.githubusercontent Sable/android-platforms, stub build-tools) built but AGP never loaded it (AGP itself unresolvable) → don't retry
Agent worktree "Failed to resolve base branch origin/main" → remote.origin.fetch empty after cloning empty repo → set fetch refspec + git fetch
moving project dir while agents ran → used atomic rename + symlink /home/user/ParkPin
CI runs cancelled by newer push (concurrency) → watch latest run only; use "[skip ci]" for doc-only commits
watched wrong workflow ("Instrumented tests" success) and reported main green → filter `--workflow android.yml`
merge interactions: GeoPoint(0,0) now invalid → OfflineAreaPlannerTest used (0,0) → changed to (0,10) | a11y hid "Active" text + renamed delete desc → HistoryScreenTest updated | worker skips deleted spots → reminder tests failed NoSuchElementException → tests insert real spots
MapLibre 13.1+ unreadable by Kotlin 2.0.21 → pinned 13.0.2 then bumped to 13.7.1 with Kotlin 2.4.21
compileSdk36 checkDebugAarMetadata fail (Compose 1.12/core 1.19/lifecycle 2.11/nav 2.10 need 37) → compileSdk 37, targetSdk 36
Robolectric SDK35+ needs Java 21 → CI JDK 21
lint ProduceStateDoesNotAssignValue SpotEditScreen:157 → fixed | StartActivityAndCollapseDeprecated ParkTileService → @SuppressLint (SDK-guarded)
osmdroid offline download from tile.openstreetmap.org violated OSM policy → replaced by MapLibre OfflineManager + OpenFreeMap
release workflow skipped: tags "releasse" and "0.1" didn't match 'v*' → trigger widened to '[0-9]*' + dispatch tag input
release run 42593776823 failed: "Cannot locate tasks that match ':app:testReleaseUnitTest'" → AGP9 only debug unit tests → use testDebugUnitTest
dispatching workflow on old tag uses old workflow file → dispatch from main with -f tag=
tag push / release create / branch delete / secrets → blocked in session; user does in UI
usage-limit (5h) killed all subagents mid-task once → resume via SendMessage; work in worktrees/branches persisted
background watcher max 2 h then killed; agents die if session/worker restarts

## STATE
DONE (v CI): main 06b8c09 (full sha 06b8c092b01dd25fce7275aa78ac2f40dadff516) CI green run 42595273898: unit tests, lint, assembleDebug, assembleRelease(R8 ok)
RELEASE (v): GH release tag "0.1" (prerelease=true, created by user) has asset parkpin-0.1.apk 53668436 bytes, built by run 42597617003 (dispatch from main, signed path) https://github.com/nikhil914/Car-park-locator/releases/tag/0.1 | signature not inspected locally (?) — verify: `apksigner verify --print-certs parkpin-0.1.apk` expect SHA-256 4B:44:…:F1:AF
leftover: release "releasse" (empty, no assets) + its tag → user should delete | remote branch tmp/lint-dump-review → user should delete | merged feature branches still on remote (chore/sdk36-deps, docs/research, feat/*, fix/*, test/*)
UNTESTED: never run on real device/emulator UI (only 1 instrumented smoke test) | fused heading camera-mode north offset assumption | OpenFreeMap offline terms | APK size 53.7 MB release > 20.6 MB debug (?, maybe MapLibre native ABIs; consider ABI splits/AAB)
OPEN ISSUES: scripts/setup-sdk.sh still android-35 | versionName 0.1.0 vs tag 0.1 mismatch | GuideViewModel unused CompassSensor import (harmless) | RESEARCH.md recommendations not all actioned (location button for in-app save, etc.)
NEXT (priority): 1 user installs parkpin-0.1.apk on device, field test (open lot, urban canyon, garage, airplane mode, permissions denial) | 2 file Play Console location declaration before 2027-01-27; enroll Play App Signing (current key = upload key, exposed) | 3 verify OpenFreeMap terms https://openfreemap.org | 4 consider AAB + ABI splits for size | 5 Activity Recognition parking detection | 6 Android 17 location button | 7 Wear OS / Android Auto / pin-anything / more AR tools | 8 update setup-sdk.sh or drop it
open Qs for user: keep ACCESS_BACKGROUND_LOCATION off? | publish to Play or GitHub-only? | delete leftover release/branches? | bump versionName/versionCode per release?
