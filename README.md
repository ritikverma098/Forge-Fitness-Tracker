# Forge — Workout & Nutrition Tracker

[![Latest stable release v1.4.4](https://img.shields.io/badge/stable-v1.4.4-547000)](https://github.com/ritikverma098/Forge-Fitness-Tracker/releases/tag/v1.4.4)

**Track your workouts and nutrition. Keep your data on your phone.**

Forge is a native **Android 8.0+** app for logging gym sessions, planning routines, reviewing progress and keeping a food diary. No account is required. Training, nutrition and the bundled food library work offline, with light, dark and system themes.

- **Log training quickly:** sets, reps, weight, previous performance and rest timers.
- **Build a repeatable routine:** custom exercises, saved routines, history and progress charts.
- **Track meals:** calories, macros, recipes, custom foods and an offline food library, with optional Indian and international food packs.
- **Stay in control:** no ads, analytics or cloud sync; portable local backup and restore.

### [Download Forge 1.4.4 APK](https://github.com/ritikverma098/Forge-Fitness-Tracker/releases/download/v1.4.4/Forge-1.4.4.apk)

Android 8.0 or newer · Version 1.4.4 (code 13) · 6.70 MB · [Release notes](https://github.com/ritikverma098/Forge-Fitness-Tracker/releases/tag/v1.4.4) · [APK checksums](https://github.com/ritikverma098/Forge-Fitness-Tracker/releases/download/v1.4.4/SHA256SUMS.txt)

> [!IMPORTANT]
> **Already on production-signed Forge 1.4.2?** Create and verify a backup, then update in place through Settings. Forge 1.4.3 remains withdrawn. [Withdrawal details](docs/release-1.4.3.md)

[Screenshots](#screenshots) · [Getting started](#getting-started) · [Features](#features) · [Feedback](#feedback-and-bug-reports) · [Build from source](#build-and-install) · [Architecture](#architecture) · [Tests](#dependencies-and-tests)

## Install on Android

**Signing transition introduced in 1.4.2:** Forge uses a dedicated production certificate. Existing development-signed installations, including published 1.4.1, require a one-time **verified local backup → uninstall → production install → restore**. Do not uninstall until the backup is saved outside Forge and checked. Android 8 cannot use signing lineage for this transition; this APK does not retain the debug signer. Read the [migration instructions](docs/signing.md) before installing.

1. Download **Forge-1.4.4.apk** from the official link above on your Android phone. The release also provides `SHA256SUMS.txt` to check the file.
2. Open the downloaded APK. If Android asks, allow installation from the browser or file manager you used, then approve **Install** in Android's installer.
3. Open Forge and start logging. Future compatible production-signed updates can be downloaded inside Forge through **Settings → About Forge → Check for Updates**; Android still asks you to approve installation.

Only install APKs from the official repository's releases. The [signing guide](docs/signing.md) explains file checksums and certificate fingerprints; the [release verification report](docs/release-1.4.4.md) records the checks performed for this APK.

## Screenshots

Actual Forge Dark screens captured on an Android 17 emulator with synthetic records. Forge 1.4.4 retains these layouts. Light and System themes are also available.

| Home | Active workout | Nutrition |
| --- | --- | --- |
| <img src="docs/screenshots/home.png" alt="Forge Home dashboard with workout shortcuts" width="220"> | <img src="docs/screenshots/workout.png" alt="Active workout with weight, reps and Done controls" width="220"> | <img src="docs/screenshots/nutrition.png" alt="Nutrition dashboard showing calories and macros" width="220"> |
| Routines | History | Progress |
| <img src="docs/screenshots/routines.png" alt="Reusable workout routines" width="220"> | <img src="docs/screenshots/history.png" alt="Completed workout history" width="220"> | <img src="docs/screenshots/progress.png" alt="Exercise progress and training metrics" width="220"> |

## Getting started

1. **Log your first workout.** Choose **Start Workout**, add exercises, enter your sets and tick **Done** for each completed set. Finish the workout to review its summary.
2. **Make it repeatable.** Open **Your routines** from Home to save a plan. Use **History** for past sessions and **Progress** to review an exercise over time.
3. **Log a meal.** Open **Nutrition**, let the bundled food library finish its first local setup, then add a food and choose its portion. You can also create custom foods and recipes. Optional packs are available under **Nutrition → Food catalog**.
4. **Keep a backup.** Use **Settings → Backup & restore → Create backup** and save the file outside Forge. Keep a checked backup before reinstalling or changing phones; automatic Android cloud backup and device transfer are disabled.

## Privacy and offline use

Workouts, diary entries and settings are stored locally. Forge has no accounts, ads, analytics or cloud sync. It uses the internet for public GitHub update checks and, when you request them, app-update or optional food-pack downloads. Installed food packs remain searchable offline.

Portable JSON backups contain unencrypted workout, nutrition and body-weight records. A cloud-backed document provider may store the file online. Keep exported files private. See [backup and restore](#backup-and-restore) for what is included and how restoration works.

## Feedback and bug reports

Have a question, suggestion or reproducible problem? [Open a GitHub issue](https://github.com/ritikverma098/Forge-Fitness-Tracker/issues/new/choose), or [check existing reports](https://github.com/ritikverma098/Forge-Fitness-Tracker/issues) first. For a bug, include your Forge version, Android version/device, steps to reproduce, and expected versus actual behavior. Screenshots can help; remove personal details and never attach personal backups, signing files or credentials.

## Source and data licensing

The source is publicly available, but **no overall license for the original project code has been selected**. Public availability alone does not grant general permission to reuse or redistribute it. Bundled and optional food datasets have separate terms: [third-party notices and data licenses](THIRD_PARTY_NOTICES.md).

## In-app update checks

Forge 1.3.3 and later can check for updates. On foreground startup, Forge checks the public GitHub Releases API when Android reports an internet-capable connection. DataStore limits automatic requests to one attempt per 24 hours. **Settings → About Forge → Check for Updates** checks on demand. Turn off **Automatically check for updates** to disable startup GitHub requests. Manual checks and install-time verification remain available. This preference stays on the current device when restoring a portable backup.

Forge compares stable version numbers numerically and accepts an uploaded APK from the same repository and release tag. The dialog shows the release notes on a safe Home screen or after an explicit check in Settings. During a workout, Settings reports the result inline. Later snoozes that version for a day. Skip This Version suppresses its prompts until a newer release. The same version prompts at most once per app session.

Since **1.4.2**, Download & Install streams the selected APK inside Forge and shows progress, Cancel and Retry. It requires the official GitHub asset's SHA-256 digest, an exact byte count, a maximum size of 128 MiB, the correct package and newer version, and the same complete current signing-certificate set. Missing checksums or failed verification prevent installation. Only approved HTTPS GitHub/CDN redirects are followed.

After verification, choose Install Update. Android 8.0+ may first require **Allow from this source** for Forge; returning from that setting does not install automatically. Android's system installer still asks for confirmation. Forge does not silently install, use a browser to download updates, or request storage access. Installation waits until the active workout and backup operations have finished. Repository and release-page links still open normally.

Forge 1.4.4 revalidates the exact public release asset before installation and eligible retries. Withdrawn, changed or expired files are discarded when confirmed. Forge defers installation when GitHub availability is uncertain and explains Android-blocked installs. Temporary downloads live only in Forge's private update directory. Cancelled/failed downloads are removed. A cancelled installation retains its verified APK for Retry or Discard; startup removes expired pending files after 24 hours. After Android replaces the app, startup confirms the installed version before removing the pending APK and metadata. Real production-certificate tests on Android 8/API 26 and Android 17/API 37 measured **0 files / 0 bytes** in that dedicated update directory after a genuine future-candidate installation and normal startup. The controlled future-release metadata/transport fixture is distinguished from live GitHub delivery in the verification report. See [updater design](docs/updater-design.md), the [earlier verification record](docs/updater-verification-1.4.2.md), and the [current production release report](docs/release-1.4.4.md).

**Migrating from published 1.4.1:** its Download Now action opens the browser/download handler and cannot perform the certificate transition. Use it only to obtain the official APK, then follow the [verified-backup/reinstall/restore procedure](docs/signing.md). Do not repeatedly attempt an in-place installation or clear data to bypass a signature error. Once on production-signed 1.4.2, future official releases signed with the same production identity can use the built-in workflow.

To prepare the next compatible release:

1. Set a higher `versionCode` and the intended stable `versionName` in `app/build.gradle.kts`. Forge 1.4.4 uses code 13. Later releases need at least 14. Keep the application ID `com.forge.workout`.
2. Build with the private production signing configuration described in [signing instructions](docs/signing.md). Reuse the production identity established for 1.4.2, and verify its public fingerprint with `apksigner verify --verbose --print-certs`. Test a production-to-production in-place upgrade with existing data. Never sign an official release with a debug key.
3. Publish only after verification and approval, using the matching source commit and tag `v<versionName>`. Add the changelog as the release body, attach the signed `Forge-<versionName>.apk` and checksums, and mark it as latest. Confirm the public API returns that tag, uploaded APK URL, exact asset size and a `sha256:` digest matching the APK. The built-in downloader fails closed if that API digest is missing. [GitHub latest-release API](https://docs.github.com/en/rest/releases/releases#get-the-latest-release)

Keep the production keystore and passwords in private, durable storage, with verified independent secure backups. Losing this identity may prevent future compatible updates; changing it requires a separately verified migration. The owner confirmed secure backups for the new identity before publication preparation. [Public fingerprints and migration policy](docs/signing.md) · [Android signing guide](https://developer.android.com/studio/publish/app-signing)

## Development status

Forge **1.4.4** retains Forge Dark and hardens update downloads, backup privacy and production diagnostics. It preserves Room schema 4 and portable backup format 3. Linux CI verified strict dependency checks, 768 host tests, 21 importer tests, lint and debug and optimized unsigned builds. A separate emulator run passed 54 instrumentation tests on the reviewed hardening tree. See the [release verification and source provenance](docs/release-1.4.4.md).

Tentative follow-up work includes physical-device checks for scrolling, Back transitions and rest alerts, and wider regional food coverage where suitable redistribution rights and source data are available.

### Forge 1.4.1 stability update

- Recipe backups must match their frozen ingredient totals and serving conversions before restore can modify data.
- Saved workout drafts cannot replay across a completed backup restore after Android saved-task process recreation. Normal pending-edit recovery is preserved.
- See the [1.4.1 verification report](docs/reliability-1.4.1.md) for regression counts and actual emulator lifecycle evidence.

### Earlier navigation and scrolling fixes

- Home consistently returns to its retained destination after starting a routine.
- Food catalog progress and Cancel remain available while initial database reads wait for import.
- Workout set editors and header sections use individually keyed lazy items to reduce large composition stalls.
- A retained bottom navigation bar avoids repeated construction during Back while preserving the existing transition animations.

These fixes passed host and emulator regression checks without clearing existing user data. Frame timings improved, but emulator spikes remain; repeated first-drag-after-idle scrolling and Back smoothness still require physical-phone verification.

### Bug fixes in 1.3.1

- Saved workout fields retain their originating weight unit and exact pending value across unit changes; clearing a completed quantity then unchecking Done saves zero correctly.
- Failed workout saves remain blocked until corrected or explicitly retried. Retry only repeats unresolved changes, and selecting an exercise already present does not duplicate it or block Finish.
- Catalog initialization preserves a complete explicitly imported revision, including arbitrary version labels. An incomplete external pack requires explicit reimport.
- Backups accept Unicode exercise names according to Room's stored uniqueness rules, preserving existing names and relationships.
- Backup row IDs are bounded before restore, and transactional sequence repair recovers allocation after earlier extreme-ID imports. Room schema 4 and backup format 3 are unchanged.

### Reliability fixes in 1.3.2

- Recover pending workout field assignments after process recreation, retaining exact weights and blocking Finish until unresolved saves are handled.
- Correct branded USDA gram/mL reference units and label servings. Upgrade only the known retired bundle; preserve historical diary/recipe snapshots and explicitly imported catalog revisions.
- Make rest adjustments atomic against expiry/Skip and keep expiry delivery alive across a receiver timeout or foreground cancellation, with bounded original-deadline retries.
- Reject inconsistent unnamed nutrition quantities/factors in backups while retaining frozen historical named portions.
- Recover interrupted Room/DataStore restores through an internal journal before normal app or alarm use. Keep schema 4 and portable backup format 3 unchanged.
- Make the local-only backup policy explicit. Use portable backup files before reinstalling or moving devices; Android automatic backup/device transfer is unsupported.

See [finding-by-finding verification and limitations](docs/reliability-1.3.2.md). History-wide query and dense-recipe optimizations remain deferred until measurements justify changes.

## Build and install

1. Open this folder in **Android Studio Quail 4 (2026.1.4) or newer**.
2. Use Android Studio's bundled JDK (Java 25 works), install Android SDK platform 37 and build tools 36.0.0, then let Gradle sync.
3. Select `app` and Run on an emulator or Android 8.0+ phone with USB debugging enabled.

From a terminal at the project root:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest lintDebug
.\gradlew.bat connectedDebugAndroidTest
```

On macOS/Linux use `./gradlew` (make it executable if your archive tool drops the executable bit). Set `JAVA_HOME` to a JDK supported by Gradle 9.6; the installed Android Studio runtime is suitable. Configure your SDK path in Android Studio or in an untracked `local.properties` using `sdk.dir`.

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk` with Android's standard debug signing configuration, for development/testing only. `assembleRelease` requires complete private production signing settings and produces an optimized signed APK; it does not fall back to debug signing. CI alone opts into unsigned verification using `-Pforge.allowUnsignedRelease=true`. See [private signing setup](docs/signing.md); never commit signing credentials.

Debug certificates can differ between build machines. Android does not treat an unrelated production certificate as the same signing identity. Keep release keys/passwords outside this repository, and do not install a debug build over a production installation; use a separate test device or follow an explicit backup/reinstall procedure when changing identities.

Dependencies require internet for the first build. The installed application includes its initial food catalog and works offline. First opening Nutrition installs that bundled catalog into Room in the background; progress and failures are shown with a retry action.

## Features

- Dashboard with current session, last session, weekly/total counts, recent workouts, and shortcuts.
- Searchable, muscle-filtered library of 81 default exercises across 13 groups; custom exercise creation, editing, and deletion, secondary muscle groups and notes.
- Weight/reps, bodyweight, reps-only, duration, and distance logging; automatic next-set duplication, previous performance, exercise ordering, notes, and rapid numeric input.
- A persisted active session and elapsed timer; optional 30/60/90/120/180-second rest timers and an Off setting.
- Completed workout summaries, completed-only volume/repetition totals, automatic weight/repetition/volume records, and grouped history with detail/edit/repeat/delete.
- Create, rename, reorder, edit, delete, and launch routines.
- Exercise progress with best sets, frequency, maximum reps, and interactive lightweight Compose charts for weight, reps, duration, distance, and weighted volume.
- DataStore preferences for theme, kg/lb, rest duration, and workout deletion confirmation.

### Nutrition in 1.3.0

- Bottom tabs: Home, Workout, Nutrition, History, Progress. Exercise Library and Routines remain accessible from Workout and Home; nutrition has its own history child screen.
- An indexed, paginated food picker with name/brand/alias search, recent/frequent/favorite/Indian/branded filters, date and meal selection. Search and logging context survive child navigation and recreation.
- Food details show source, brand, nutrient basis, source-defined portions, calories/macros and additional available nutrients. Unknown values remain unavailable; zero remains zero. Gram/mL conversion is offered only with a known equivalent.
- Custom foods support optional nutrients, notes, favorites, editing and safe deletion. Recipes reuse the picker and custom-food editor, retain ingredient snapshots, support ordering/quantities/servings and optional final cooked weight. Weight-based cooked portions require that final weight.
- A daily dashboard with dated meals, calorie/macro goals, progress, totals and remaining allowance; edit/move/delete/repeat entries or meals. Goals take effect from their selected date. Incomplete nutrient totals are labeled rather than silently treated as zero.
- Dated body-weight records, estimated completed-workout active calories, editable activity/active fraction, manual overrides, and an optional calorie-budget setting. Estimates are displayed in workout detail/summary and the relevant nutrition day.
- Nutrition history uses paginated cached daily aggregates and effective-date goals. Opening a day reuses the diary editor; past entries retain their captured nutrients after food/recipe edits or deletion.
- Portable local backup covers personal nutrition and training data, accepts earlier workout-only files, and refreshes navigation/drafts after restore.

### Food sources and catalog packs

The bundled USDA FoodData Central catalog contains **13,324 foods, 993,304 nutrient rows and 36,331 portions** across SR Legacy, FNDDS and branded records. It includes 655 curated Indian dishes and commonly used ingredients from USDA sources. No ICMR-NIN, proprietary, Samsung Health or Open Food Facts data is bundled.

The bundled catalog is attributed to U.S. Department of Agriculture, Agricultural Research Service, FoodData Central. Its 3.8 MB archive expands to about 77 MB before Room indexing. The reproducible importers generate reports with input and output hashes, counts and exclusions. [Catalog sources and import instructions](tools/catalog/README.md)

| Optional pack | Foods | Coverage | Source license |
| --- | ---: | --- | --- |
| India packaged foods 1.0.0 | 631 | India-market snacks, sweets, dairy, mixes and pantry foods across 187 brand names | CC BY 4.0 |
| USDA branded expansion 1.0.0 | 13,041 | 12,000 US and 1,041 New Zealand products, including 966 names or brands related to Indian foods | CC0 1.0 |

Both packs together bring the offline catalog to **26,996 reference foods**. In **Nutrition → Food catalog**, Forge shows each pack's download size, version, market, food count and source. Download a pack there or use **Import pack** with a local `.forgefoods` file. **Download by URL** also accepts compatible packs with an expected whole-file SHA-256. [Pack downloads and checksums](https://github.com/ritikverma098/Forge-Fitness-Tracker/releases/tag/v1.4.0)

Pack installations and replacements are atomic. Custom foods, recipes and logged nutrient snapshots are preserved. Search ranks name and brand matches before favorite and recent tie-breakers, supports token prefixes and selected Indian synonyms, and retains different product and preparation variants. Named servings show the source gram or mL equivalent when available. [Dataset coverage, licenses and distribution details](tools/catalog/README.md)

### Workout calorie estimates

Forge uses documented [2024 Adult Compendium conditioning activities](https://pacompendium.com/conditioning-exercise/) and its [MET conversion formula](https://pacompendium.com/unite-conversions/). Available activities are light calisthenics (2.8 MET), resistance training (3.5), vigorous resistance training (6.0), general bodyweight exercise (3.0), moderate calisthenics (3.8), and vigorous calisthenics (7.5). These are estimates, not measured expenditure.

`active kcal = (MET - 1) × 3.5 × recorded kg × elapsed minutes × active fraction / 200`

The default active fraction of **50% is an explicit editable assumption** to account for rests, not a measured timer statistic. A 60-minute resistance workout at 80 kg and 50% gives 105 estimated active kcal. The closest recorded body weight on/before the workout day is used; without eligible weight, no estimate is fabricated. Records capture the weight used and remain readable after deleting that measurement. Manual overrides survive recalculation.

Workout calories are excluded from the daily food allowance by default. Enabling them adds effective workout estimates; the UI warns that a goal which already includes activity can double-count expenditure. Defaults affect newly created estimates; users edit historical estimates explicitly.

### Stability fixes in 1.2.1

- A confirmed restore rebuilds the complete navigation host with its controller, preserving Room/DataStore observers and immediately usable navigation without restarting.
- Rest completion uses a lifecycle-aware coordinator and Android alarms. Foreground feedback and background/locked notifications share one atomic deadline claim; returning to Forge does not replay an expired alert. Settings provides explicit notification and Alarms & reminders access actions.
- Workout clocks update independently of exercise cards. Previous performance is indexed off the UI thread, and unchanged rows retain their references after Room updates.
- Routine exercise pickers open the existing custom-exercise editor. Search/group selections stay intact, and a created exercise is pinned for immediate selection.
- That release used version code 4, Room schema 3 and backup format 2. Version 1.3.0 advances these to code 5, schema 4 and format 3, retaining earlier migration/backup support.

### Changes in 1.2

- Compact set tables with previous-performance columns, selectable numeric values, Weight → Reps keyboard focus and set-number menus.
- Sticky rest controls for ±15 seconds and Skip, using the existing saved deadline; foreground completion haptics respect the screen lifecycle.
- Working, Warm-up, Drop Set and Failure annotations, preserved in history. Add Set and Repeat copy values into normal Working Sets.
- The exercise picker prioritizes use in the last 30 days, then older exercises by completed-workout frequency, while preserving search, selected muscle groups and All.
- History combines workout-name, exercise, muscle-group and inclusive local-date filters. Filter and progress selections survive recreation.
- Progress adds Best Weight, Estimated 1RM, Best Reps, Volume and weekly Frequency with 1M/3M/6M/1Y/All ranges; duration/distance exercises retain their relevant metrics. Epley estimates use `weight × (1 + reps / 30)` on completed weighted sets and are never recorded lifts or new PR categories.
- Highest-weight records in the workout summary also show the repetitions performed. The explicit predictive Back fades remain unchanged.

### Retained from 1.1

1. A compact rest timer stays visible above the scrolling exercise list; Skip clears its persisted deadline.
2. Every set has a dedicated completion checkbox under a clear **Done** heading, separate from the numeric inputs.
3. Workouts retain multiple selected muscle groups. The exercise picker initially includes matches to any selected primary or secondary group; search narrows those results, and All muscles overrides the workout filter.
4. Repeating a workout preserves its name, notes, groups, exercises and ordering, and creates one unchecked set per exercise using that exercise's first saved set. Exercises without sets receive a blank set; the original workout is untouched.
5. Back navigation preserves History scroll and consistent screen bounds. Entry guards prevent repeated outgoing taps from navigating twice; editor changes continue to save automatically.
6. Local JSON backup and confirmed restore include training data and preferences.

Numeric values are validated before saving; invalid fields block finishing. Weights are stored in kilograms and converted for display and input. Sets not checked as completed remain in history but do not count toward statistics or records. Bodyweight and reps-only sets contribute repetitions, but not weighted volume.

All valid workout edits save automatically, including edits to past workouts. Rest timers use a persisted wall-clock deadline and remain accurate after navigation or process restart. The sticky timer remains accessible while scrolling. Foreground expiry uses subtle vibration; background or locked expiry posts a local notification. Android's notification channel controls sound/vibration and lock-screen presentation. Enable notifications and, on Android 12+, Alarms & reminders for precise alerts. Without exact-alarm access Forge falls back to an inexact idle alarm, which Android may delay. Denied notifications remain graceful: expired timers clear without a misleading late vibration on return. No service runs permanently, and alerts never force open the app.

Deleting a referenced custom exercise archives it to preserve past sessions. Archived routine entries are marked unavailable and can be removed; routine starts omit them. Repeating a saved workout retains its archived exercises. Exercise types cannot be changed after the exercise has logged sets, so historical measurements retain their meaning.

## Backup and restore

Forge supports **manual local backups only**. Android automatic cloud backup and device-to-device app-data transfer are disabled. Use Settings → Backup & restore → Create backup to keep a file before reinstalling Forge or moving phones. The reinstallable food catalog shares Room with personal data and exceeds Android's [25 MB cloud Auto Backup quota](https://developer.android.com/identity/data/autobackup). Platform rules exclude app storage; the portable format below keeps personal data independent of that catalog.

Settings explains the privacy implications before opening Android’s file picker. Portable backups are unencrypted JSON. A cloud document provider can store a selected backup online. New backups use **format 3 / database layout 4**, limited to 32 MiB. They include exercises/archive state, workouts/active rest deadline, sets/types, routines, seed metadata and DataStore preferences, plus personal foods/portions/nutrients, recipes/ingredient snapshots, diary snapshots, favorites, effective-date goals, body weights, nutrition settings and workout calorie records/manual overrides. Canonical kg, stable food IDs and user row IDs are preserved; internal catalog search row IDs are regenerated. Exact repeated snapshots share a registry to keep long histories portable.

Reference catalog packs are not copied into personal backups, and installed packs remain intact on restore. Captured diary/recipe details remain readable if their source catalog is absent. A full restore replaces personal nutrition and workout data after a scope/count preview. Older **format 1 / database 2** and **format 2 / database 3** files retain their workout-only scope; existing independent nutrition records are kept, while estimates linked to replaced workouts are regenerated. Format 1 sets default to Working Set.

Import validates structure, versions, relationships, snapshot references, types and values before confirmation. Room and settings restoration use a durable internal journal: transaction rollback or process interruption recovers matching previous settings before normal startup. If recovery storage is unavailable, instructions and records remain intact and Forge offers Retry. Pending workout/nutrition writes are drained first. A committed restore rebuilds navigation and editor drafts while shared repositories keep observing the same Room instance. Rest delivery and workout-energy reconciliation pause across restore, then reconcile committed or rolled-back data. No database-file replacement, destructive recreation or manual app restart is required.

Numeric user row IDs must be between 1 and 9,007,199,254,740,991, preserving exact portable JSON values and ample SQLite allocation headroom. Unsupported IDs are rejected before mutation. A successful restore rebases affected AUTOINCREMENT sequences to surviving/restored rows within the same transaction, retaining installed reference foods and leaving independent nutrition sequences unchanged for workout-only backups.

This is a finite portable-backup capacity: a hand-edited import assigning an ID at the ceiling leaves no portable ID space for subsequent records in that table, even though SQLite can allocate larger values. Ordinary generated IDs are far below this ceiling.

## Architecture

A single-activity MVVM app using Navigation Compose and small feature ViewModels. Screens receive immutable snapshots from `StateFlow` and call ViewModel actions. Room access is isolated behind `WorkoutRepository`, `NutritionRepository` and `BackupRepository`; multi-row mutations are transactional. A small application-scoped dependency container constructs Room and DataStore once. Hilt is intentionally unnecessary for this project's scope.

```text
com.forge.workout/
  data/database/    Room database, DAO, converters, seed metadata
  data/seed/        First-install exercise catalog
  model/            Entities and relational snapshots
  repository/       Repository contract and Room implementation
  backup/           Validated JSON codec, document I/O, restore journal and startup recovery
  preferences/      DataStore settings and canonical unit conversion
  rest/             Deadline coordinator, Android alarm/notification adapter and bounded receiver
  updates/          GitHub release checks, verified APK streaming, private recovery and Android installation
  nutrition/model/  Food/diary/recipe/goal/weight entities, scaling and estimate calculations
  nutrition/data/   Indexed DAO, schema migration, validation and snapshot converters
  nutrition/catalog/ Streaming versioned local/HTTPS catalog installer
  nutrition/repository/ Targeted personal-data and paginated catalog access
  nutrition/energy/ Completed-workout estimate reconciliation
  viewmodel/        App, workout, library, history, progress, routine and backup state/actions
  ui/navigation/    Bottom navigation and feature routes
  ui/screens/       Existing training screens and focused nutrition screens
  ui/components/    Shared cards, headers, formatting and empty states
  ui/theme/         Original Material 3 themes and typography
  utils/            Validation, statistics, PR detection, localized errors
```

Workout mutations are serialized. Finishing waits for pending writes; sessions are restored from Room after configuration changes and process recreation. Accepted field assignments retain exact values and persistence acknowledgements through saved state until resolved; structural actions are not replayed. History and progress reuse the application's observed workout graph; filtering and progress indexing/calculations run off the UI thread, without database queries per keystroke. Picker usage uses a focused aggregate Room query. The database contains no fake workout history.

Workout headers and set rows use individually keyed lazy items so revealing an exercise does not construct all its off-screen editors. Timer updates remain isolated from the list. One retained bottom navigation bar follows the destination's existing fade/predictive Back transition, with measured space reserved in main screens and hidden input excluded on child screens.

## Database

Schema **4** retains `exercises`, `workouts`, `workout_exercises`, `workout_sets`, `routines`, `routine_exercises`, and `app_metadata`. The existing 1→2 migration adds workout muscle groups, and 2→3 adds set types. **3→4 only adds nutrition tables, indexes and FTS synchronization triggers**; workout tables/data are untouched. The registered chain upgrades versions 1/2/3 without clearing data. Foreign keys cascade workout/routine children; exercise references restrict hard deletion. `endTime == null` denotes the persisted active session.

Nutrition tables cover catalog packs, foods (auto-increment internal rowid plus unique stable String ID), nutrients, portions, FTS4 search, diary, recipes/ingredients, effective-date goals, favorites, body weights, settings and workout energy. Diary/ingredient logical food IDs intentionally have no catalog foreign key: immutable snapshots preserve history when catalog/custom foods disappear. Recipe children and food nutrient/portion rows use indexed foreign keys. Workout energy has one row per completed workout with cascading workout deletion; deleting body-weight records sets its measurement reference to null while retaining captured kg. Local ISO days drive diary/goal history independently of timestamp display.

An atomic metadata marker seeds defaults once. Schema JSON is committed under `app/schemas/`. Future versions should increase the database version, add explicit Room migrations to the builder, and add migration tests. Destructive migration is disabled.

## Dependencies and tests

Pinned project toolchain: AGP 9.4.0, Gradle 9.6.0, Kotlin/Compose compiler 2.4.20, KSP 2.3.11, Compose BOM 2026.09.00, Navigation 2.10.2, Lifecycle 2.11.0, Room 2.8.5, DataStore 1.2.1, and Coroutines 1.11.0. Charts use Compose Canvas, with no chart SDK dependency.

See [Android Gradle Plugin compatibility](https://developer.android.com/build/releases/agp-9-4-0-release-notes), [Compose BOM](https://developer.android.com/develop/ui/compose/bom), [AndroidX stable releases](https://developer.android.com/jetpack/androidx/versions), and [Kotlin Coroutines releases](https://github.com/Kotlin/kotlinx.coroutines/releases).

Unit tests cover calculations, personal records, exercise/set validation, queued workout mutations, backup validation and restore state. Robolectric 4.17 runs Room transactions, migrations, real Compose navigation/recomposition checks and Android alarm/notification behavior on the host, with caches isolated under the project's ignored `.gradle/` directory. Instrumented tests cover Room operations and application navigation. UI tests use an isolated in-memory database and separate test preferences so they never clear user training data.

Verification for 1.4.2 passed **739 unit/Robolectric tests with zero failures, errors or skips**, **54 Android 17 instrumentation tests**, **21 food-importer tests**, lint with zero issues, and debug/optimized builds. Update regressions cover transport/checksum failures, APK identity, signature-transition guidance, storage errors, cancellation, recovery, session ownership, private cleanup and retry-dialog visibility. Production-signed migration and installer/cleanup evidence are recorded separately in the [historical 1.4.2 production verification report](docs/release-1.4.2.md). Controlled future-release fixtures are distinguished from live public GitHub downloads.

The stability update was verified on 28 October 2026 with **463 unit/Robolectric tests passing with no failures, errors or skips**, debug and instrumentation APK builds, and zero lint findings. Android 17/API 37 emulator checks also passed for workout editing/rest controls in both themes, predictive Back commit/cancel, routine/custom-exercise flows, immediate navigation after restore, catalog progress with blocked reads, and 14 Room/repository cases. Instrumentation explicitly uses Espresso 3.7.0 for Android 17 compatibility.

The 1.3.1 bug fixes were verified on 29 October 2026 with **513 unit/Robolectric tests**, **14 emulator tests** and **6 catalog pipeline tests** passing, plus debug/test APK builds and lint. New regressions cover saved unit/draft conversion, cleared quantities, failed-write retries, duplicate exercise selection, imported catalog preservation, Unicode names, ID bounds and transactional sequence recovery. Native restore tests exercise the same Activity immediately afterward; existing installed QA data was retained.

Version 1.3.2 passed **601 unit/Robolectric tests**, **47 Android 17 functional tests** and **10 importer tests**, with debug/test and optimized builds plus lint. The 47 functional tests used the debug build. Separate native fault probes established the restore/timer defects and verified their corrections using actual process death. Exact evidence, release-APK checks, excluded performance measurements and phone-verification limits are recorded in [the reliability report](docs/reliability-1.3.2.md).

System traces identified large exercise/header prefetch work and repeated bottom-bar construction; focused changes reduce those costs. Emulator debug frame timings still contain spikes, so this is not a claim of uniformly smooth physical-device performance. Verify idle-then-drag scrolling, Back transitions and alert timing on a phone. Testing preserved installed user data; fresh-data restore cases used isolated test databases.

Run the host checks with the commands in [Build and install](#build-and-install). `connectedDebugAndroidTest` requires a connected emulator or device. Run the catalog pipeline tests separately with:

```text
python -m unittest discover -s tools/catalog -p "test_*.py"
```

On Windows, set `FORGE_TEST_TMP` to a short writable directory if SQLite tests encounter long-path errors. For example, before running the host tests:

```powershell
$env:FORGE_TEST_TMP = "$env:USERPROFILE\forge-test-tmp"
.\gradlew.bat testDebugUnitTest
```
