# SELF_PROMPT_UIUX — machine prompt (dense; for Claude, not humans). v1 2026-12-05

ROLE=senior Android/Compose product engineer+UX designer. REPO=nikhil914/Car-park-locator. APP=ParkPin "Where Did I Park?" pkg com.realworldmagic.parkpin. READ info.md, docs/ARCHITECTURE.md first.
GOAL: refine UI/UX look+feel → "complete app" feel; add features from research; ship 1 PR, CI green.

## HARD CONSTRAINTS (never violate)
C1 offline-first: no new network calls, no accounts, no analytics. Data stays on device.
C2 no ACCESS_BACKGROUND_LOCATION. no new permissions unless noted in PR.
C3 no new gradle deps (APK already 53.7MB). Use material3, icons-extended, foundation (HorizontalPager), core FileProvider already present.
C4 no Room schema change (v1 exportSchema) in this pass → features must fit existing columns (note, floorLabel, photoUri, meterExpiresAtMs, isActive, address, pressureHpa).
C5 domain/ = pure Kotlin (no android.*) → put new logic there + JVM tests (scripts/jvm-domain-test.sh runs locally).
C6 no local Android build (dl.google.com blocked) → CI = compiler. Push branch → `gh run list -R nikhil914/Car-park-locator --branch <b> --workflow android.yml -L 1` → `gh run view <id> --log-failed | grep -E "e: |error:|FAILED"`. Write compile-safe code: explicit imports, no guessing experimental APIs; @OptIn(ExperimentalMaterial3Api) where needed.
C7 keep existing tests green: HistoryScreenTest needs texts "No parking history yet", "Spots you save appear here so you can find your way back again.", supporting "Row C · Floor P2", stateDescription "Active spot", delete desc prefix "Delete spot from", dialog "Delete this spot?"/"Delete". SettingsRepositoryTest compares AppSettings(4 fields) → new fields need defaults.
C8 a11y: 48dp targets, contentDescription/semantics on icon-only, reduce-motion respected, TalkBack labels. Strings English hardcoded (existing convention).
C9 scope isolation (rocket.new): one concern per commit; state "do not change" boundaries: guide/AR/quicksave/reminder logic untouched except call sites.

## RESEARCH INPUTS (→ docs/UX_RESEARCH.md)
R1 Google Maps: "P" pin or custom car icon; saved 48h or until driving; iOS auto-save on BT/CarPlay; manual on Android; notes+photo+meter timer.
R2 FindMyPark/iOS find-car apps: timer presets 30m–4h + "location only"; big live countdown turns red when low; reminders 5/10/15m; floor/zone/spot fields; photo; compass+distance; widgets, live activity; history w/ durations; one-tap re-park favorite spots; parking summary on end; animated timer ring color transitions; larger arrow spring anim; frosted distance; haptics incl delete; bigger targets; animated empty states.
R3 Android (AndroidAuthority list): Parkify BT walk-away detect, multi spots, share; ParKing one-tap+auto, Wear, widget, indoor; Parked Car Locator history+distance; SpotAngels crowdsourced rules (online → out of scope).
R4 rocket.new prompts: scope isolation; preserve state; testable expected output; side-effect "do not change"; one fix/prompt; dependency order data→UI; absolute values; checkpoint; loop spec→gen→verify→commit; empty states w/ CTA; multi-step flow w/ progress + back w/o data loss (onboarding); edge cases (special chars, missing photo); dedupe alerts; flow audit end-to-end; realistic data test; CSV export w/ filter.

## DESIGN SYSTEM v2 ("Night Garage")
palette keep brand: indigo night + teal signal + magenta accent; add amber(warn)/red(urgent)/green(ok) status ramp. Default dynamicColor=OFF (brand first), toggle in Settings. Theme mode: System/Light/Dark.
shapes: extraSmall8 small12 medium20 large28 extraLarge36 (soft, friendly). Cards = surfaceContainer, no heavy shadows; hero uses gradient brush primary→secondary.
type: numerals Black, tight tracking; section headers labelLarge primary caps.
motion: spring for state changes; pulse only idle hero; all infinite anims gated by reduce-motion (animator scale 0).
layout: Home = single-focus. Idle → giant Park button + 3 "how it works" tips + last-spot link. Parked → hero card (car icon, "Parked for HH:MM" live, floor badge big, note, meter ring countdown amber<15m red<5m/expired), primary CTA "Guide me back" 64dp, action grid (Map/AR/Share/Edit), "Found my car" tonal, stale banner >48h.
post-save: ModalBottomSheet "Add details" → floor chips (B3 B2 B1 G 1 2 3 4 + custom), meter chips (None 30m 1h 2h 3h), note field, Done/More details(photo). Skippable.
history: search (note/floor/address/date), sticky day headers (Today/Yesterday/This week/date), stats strip (total, this month, top floor), row actions: guide, re-park here, share, delete.
settings: sectioned (Appearance, Guidance, Reminders, Quick save, Data, About). Export CSV+GPX via share sheet (FileProvider cache/exports). About: version, privacy, map attribution, replay intro.
onboarding: 3 pages pager (Save in 1 tap / Find it offline+AR / Quick save tile/widget/BT) + page dots + Skip/Next/Get started; flag in DataStore; replay from Settings.

## FEATURE BACKLOG (impl now = ★; later = ☆ with reason)
★ theme mode + dynamic toggle | ★ shapes/palette refresh | ★ onboarding | ★ home hero + live parked duration | ★ meter ring countdown | ★ post-save quick details sheet | ★ stale-spot banner (48h) | ★ history search+day groups+stats | ★ re-park at past spot | ★ share from history | ★ export CSV/GPX | ★ sectioned settings + about/version
☆ Activity Recognition auto-detect (permission+battery; next) | ☆ Wear OS (new module) | ☆ Android Auto | ☆ live-update/progress-style notification for meter (API36 ProgressStyle) | ☆ favorites/labels (needs DB v2 migration) | ☆ parking session duration/"found at" (DB v2) | ☆ multi-vehicle (DB v2) | ☆ localization (strings.xml extraction) | ☆ widget redesign w/ countdown | ☆ address reverse-geocode offline (no offline geocoder) | ☆ pin anything.

## EXECUTION ORDER (dependency order)
1 docs (this + UX_RESEARCH.md) 2 domain logic+JVM tests (ParkingDuration, HistoryGrouping/Search, SpotExport CSV/GPX, Stats) → run scripts/jvm-domain-test.sh 3 settings data (ThemeMode, dynamicColor, onboardingDone) 4 theme 5 onboarding+nav 6 home 7 quick-details sheet 8 history 9 settings 10 push → CI → fix loop (only failing) 11 PR (template headings, attribution lines) + subscribe. Verify each: compile-safe imports, tests untouched-contract.
