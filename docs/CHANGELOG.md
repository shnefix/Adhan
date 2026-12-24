# Changelog

All notable changes, fixes, and milestones across the 10 stages of the Adhan development lifecycle will be recorded here.

---

## [Unreleased]

---

## [Release 1.5 (versionCode 7)] — 2026-12-24

### Added
- **My day** tab: a timeline of the five prayers that fills with gold as the day passes, with your tasks between them. Tap the circle to tick a task, tap its text to rename, move or delete it. An open task stays until it is done; a done one is gone the next day.
- Tasks can repeat every day, or every week on the weekdays you pick, and can come before a prayer as well as after it. The day starts with a "Before Fajr" part. Brushing teeth, before Fajr and before Isha, is there from the start as a daily task.
- A red line at the end of the day, at the time when only 7 hours are left until Fajr. When that is before Isha, the line comes right after Isha.
- **Goals by topic**, on the other side of the same tab. Topics start as Machine learning, Life, Religious and English, and can be renamed, deleted or added. A goal counts up to a target, and its next step shows up in the day after the prayer you choose until the goal is reached. A goal can repeat every day or on chosen weekdays. Ticking the step adds one, once a day; "Done so far" can be corrected by hand.
- Database version 5 (`MIGRATION_3_4`, `MIGRATION_4_5`) with `topics`, `goals` and `tasks`. They are part of Android's backup, like the saved locations.

### Changed
- New logo in the app's navy and gold: the same sunrise with three thick rays, clearer at small sizes.

---

## [Release 1.4 (versionCode 6)] — 2026-12-16

### Changed
- New bottom bar: icons only, on a horizon line, with a gold sun that slides to the open tab. Screen readers still read the tab names.

---

## [Release 1.3.1 (versionCode 5)] — 2026-12-16

### Changed
- The mosque has Tunisian details: arches and battlements along the wall, tile bands, minaret balconies and a framed double door.

---

## [Release 1.3 (versionCode 4)] — 2026-12-16

### Changed
- New home screen: the next prayer in the sky above a mosque, with a crescent at night and a sun that crosses the sky by day. Below it, the five prayers sit on a curve that fills with gold as the day passes.
- Fajr Alarms shows when the alarm rings, one switch, and one choice between Before Fajr, Qiyam and Around Fajr. It asks for the notification permission when the alarm is turned on.
- Settings is a short list; explanations and options open in dialogs. Permission and battery checks are one "Alarm check" row, and prayer times can be adjusted there.
- Locations: search and "Use my current location" are on the screen, and a found city is saved and selected. Edit and Delete are in a menu, and Back returns to Settings.
- All screens share the same titles, cards and spacing, in both themes.

### Fixed
- The "Prayer Times" tab name is no longer cut off with large text.

---

## [Release 1.2 (versionCode 3)] — 2026-12-15

### Added
- Alarms ring after an overnight restart even if the phone has not been unlocked yet (default alarm sound until the first unlock).
- Evening check (around 21:00) that warns when the next alarm would not be heard or seen: alarms not allowed, very low alarm volume, total silence, blocked notifications or full-screen alarms, battery restrictions. The same warnings appear in the app with a Fix button.
- If no alarm sound can be played, the alarm beeps instead of only vibrating.
- Separate switch for the next-prayer countdown notification, which no longer needs Fajr alarms to be on. Until it is used, it follows the alarm switch as before.
- "Short summer nights" setting: which rule limits Fajr and Isha at high latitudes (angle-based by default, 1/7 of the night, middle of the night).

### Fixed
- Summer Fajr and Isha at high latitudes no longer fall on the same minute (Paris, 21 June: Fajr 01:52 is now 03:26). Tunisian times are unchanged.
- When Isha falls after midnight, the countdown no longer skips it at the date change.
- Alarms are no longer skipped or cancelled when the settings can't be read; damaged settings keep alarms on if they were scheduled.
- If Android refuses to start the ringing service, the backup notification now rings, and opening it starts the normal alarm.
- Changing an alarm setting right after opening the app can no longer replace the saved settings with defaults.
- The selected city is kept when the app is restored on another phone.
- Settings buttons no longer crash on phones that lack the system screen they open.
- Umm al-Qura Isha is 120 minutes after Maghrib during Ramadan.
- The home screen scrolls when large text or a warning doesn't fit.
- The Alarms screen shows the next alarm and its day instead of today's past times.
- A Qiyam alarm that rings in the evening counts down to tomorrow's Fajr instead of showing how long ago today's was.
- Screen readers announce what each switch and +/- button changes.
- The alarm plays softly during a phone call and gets loud again when it ends.
- The home screen progress ring now fills up between prayers.
- The Alarms screen no longer says Stop cancels the rest of the day's alarms.
- Alarms are scheduled again as soon as the exact-alarm permission is given back (Android 12).
- Stopping an alarm no longer cancels the later alarms of the same day; only the ringing one stops.
- Leaving the alarm screen no longer leaves the alarm without a stop button: opening the app while it rings returns to the alarm screen, Back no longer closes it, and a screen left in the background can no longer reappear with its stop button disabled.

---

## [Release 1.1 (versionCode 2)] — 2026-11-11

### Added
- **Alarm ringing screen** redesigned with a dawn theme.
- **Calculated Hijri date** (Umm al-Qura via `java.time`) replacing the hardcoded one, with a ±2 day adjustment in Settings and a note that the date changes at midnight.
- **Backup rules** (`backup_rules.xml`, `data_extraction_rules.xml`): preferences, DataStore and imported alarm sounds are no longer restored onto another phone, where alarms would not match.

- **Theme setting** (System / Dark / Light) in Settings; Dark stays the default and the alarm ringing screen is always dark. Colours now come from a palette (`ui/theme/Color.kt`).
- **String resources**: UI text moved to `strings.xml` (79 strings plus a few formatted ones), ready for translation.

### Changed
- Dependencies updated (AGP 8.9.2, Compose BOM 2025.06, Room 2.7.1, Navigation 2.9, Lifecycle 2.9, DataStore 1.1.7); `compileSdk`/`targetSdk` 36.
- Countdown shown in hours and minutes, with less background work.
- R8 code and resource shrinking enabled for release builds.
- APKs are named `Adhan-<version>.apk`.

### Fixed
- The countdown notification no longer disappears.
- Lint `MissingPermission` error: posting the countdown notification now handles a revoked permission.
- Remaining `!!` calls in the location form and view model replaced with safe returns.
- Missing-timetable lookups fail with a clear message instead of `!!`; ringing-service errors are logged instead of swallowed.

---

## [Locations: exact times per city] — 2026-11-03

### Added
- **Per-location minute adjustments** (`PrayerTimeAdjustments`): signed offsets per prayer (±60 min) so a city's times can match its mosque or official timetable. Applied once in `PrayerTimeCalculator`, so the home screen, countdown notification and Fajr alarms agree.
- **Per-location calculation method**: optional override of the Settings method (`SavedLocation.calculationMethod`, NULL = follow Settings).
- **Location form**: "Use my current location" (LocationManager, approximate permission is enough), city search (platform `Geocoder`, no API key), timezone suggestions while typing, the device timezone as default, and a live preview of today's times.
- **Decimal commas** accepted in coordinates (`34,7406`).
- Room schema export (`app/schemas/`) and on-device migration tests (`androidTest/.../PrayerAlarmDatabaseMigrationTest.kt`).

### Changed
- Database version 3: `MIGRATION_2_3` adds five `*_adjustment` columns (default 0) and a nullable `calculation_method` column.
- `kotlin.daemon.jvmargs=-Xmx2048m` in `gradle.properties` (the compiler ran out of memory).

### Fixed
- Prayer times carried random wall-clock milliseconds from the adhan-java library, so identical inputs gave slightly different instants (countdowns/alarms off by up to a minute). Times are now truncated to whole seconds.
- After Isha, the fallback calculation of tomorrow's Fajr ignored the user's calculation method and madhab.
- Polar day/night (no sunrise or sunset) produced 12:00 placeholders. Times now come from the nearest latitude where the sun rises and sets (65°), flagged by `CalculatedTimetable.usedNearestLatitude`.

### Removed
- Committed build logs, dumps and temp files; they are now covered by `.gitignore`.

---

## [Stage 3: Location Management with Room] — 2026-10-29

### Status: Complete & Verified
- **Build Status**: Verified compiling with Room KSP, DataStore, and Unit Tests.
- **Unit Tests**: 11 unit tests passed across validation and repository behavior.
- **Architectural Scope**: Complete implementation of data persistence and location management.

### Added
- **Room SQLite Persistence**:
  - `data/local/entity/LocationEntity.kt`: Room `@Entity(tableName = "saved_locations")` mapping `id`, `name`, `latitude`, `longitude`, and `timeZoneId` with bidirectional mapper extensions to `SavedLocation`.
  - `data/local/dao/LocationDao.kt`: `@Dao` defining reactive `getAllLocations(): Flow<List<LocationEntity>>` queries and coroutine `suspend` CRUD methods.
  - `data/local/PrayerAlarmDatabase.kt`: Room database builder seeding Mahdia, Kelibia, and Ariana on a fresh database, with migration support for existing installations.
- **DataStore Active Location Management**:
  - `data/preferences/UserPreferencesManager.kt`: Key-value persistence using Jetpack DataStore Preferences for decoupled, atomic `selected_location_id` tracking.
- **Repository Abstraction**:
  - `data/repository/LocationRepository.kt`: Repository interface defining business contracts.
  - `data/repository/LocationRepositoryImpl.kt`: Implemented repository combining Room `Flow` and DataStore `Flow` using Kotlin's `combine` operator.
- **Input Validation**:
  - `util/LocationValidator.kt`: Enforces latitude `[-90.0, 90.0]`, longitude `[-180.0, 180.0]`, name lengths, and IANA timezone ID resolution via `java.time.ZoneId`.
- **Location Management Presentation**:
  - `ui/locations/LocationsUiState.kt`: Immutable UI state container for locations, active selection, dialogs, and deletion confirmations.
  - `ui/locations/LocationsViewModel.kt`: ViewModel handling coordinate validation, CRUD operations, active selection, and dialog state.
  - `ui/locations/LocationsScreen.kt`: Material 3 Compose screen with Floating Action Button, LazyColumn of saved locations, and empty state placeholder.
  - `ui/locations/components/LocationItemRow.kt`: Individual location card with active gold badge, radio selection indicator, edit, and delete action triggers.
  - `ui/locations/components/AddEditLocationDialog.kt`: Add/Edit dialog with validation error messages.
  - `ui/locations/components/DeleteConfirmationDialog.kt`: Confirmation prompt preventing accidental deletion.
- **App Service Locator / Dependency Injection**:
  - `PrayerAlarmApplication.kt`: Application class providing lazy singleton instances of database, preferences, and repository.
  - `ui/navigation/MainScreen.kt`: Integrated `LocationsScreen` into the navigation graph and wired ViewModel factories.
  - `ui/home/HomeViewModel.kt`: Updated to dynamically observe the active `SavedLocation` from `LocationRepository` and update the Home header location pill.
- **Unit Tests**:
  - `util/LocationValidatorTest.kt`: Unit tests verifying coordinate limits, IANA timezone parsing, and name boundaries.
  - `data/repository/LocationRepositoryTest.kt`: Unit tests verifying add, update, delete, default fallback, and active selection.
- **Comprehensive Documentation Suite**:
  - Updated `DATA_AND_PERSISTENCE.md`, `ARCHITECTURE.md`, `PROJECT_STRUCTURE.md`, `TESTING_AND_DEBUGGING.md`, and `LEARNING_NOTES.md`.

---

## [Stage 2: Home Screen UI] — 2026-10-29

### Status: Complete & Verified
- **Build Status**: Verified passing (`BUILD SUCCESSFUL in 1m 7s`, 36 tasks executed).
- **Output Artifact**: Generated updated `app-debug.apk` (17.58 MB).

### Added
- **Domain Models**:
  - `domain/model/PrayerType.kt`: Enum defining Fajr, Dhuhr, Asr, Maghrib, Isha with English and Arabic names.
  - `domain/model/SavedLocation.kt`: Domain model for coordinates and timezones.
- **Home Screen Presentation Components**:
  - `ui/home/PrayerScheduleItem.kt`: UI timetable item model with notification toggle status.
  - `ui/home/HomeUiState.kt`: Complete immutable UI state model with sample data disclosure flag.
  - `ui/home/HomeViewModel.kt`: ViewModel exposing `StateFlow<HomeUiState>` with active countdown coroutine loop.
  - `ui/home/components/HomeHeader.kt`: Header with interactive location pill, Gregorian & Hijri dates, and settings shortcut.
  - `ui/home/components/NextPrayerCard.kt`: Hero gradient card displaying next prayer name, Arabic text, exact time badge, and 3-unit live countdown.
  - `ui/home/components/PrayerTimetable.kt`: Daily 5-prayer timetable highlighting upcoming prayer with gold accents, badge, and alert toggles.
  - `ui/home/HomeScreen.kt`: Scrollable container integrating all home components with Compose `@Preview` support.
- **Navigation Architecture**:
  - `ui/navigation/Screen.kt`: Navigation routes for Home, Locations, Alarms, and Settings.
  - `ui/navigation/MainScreen.kt`: `Scaffold` hosting `NavigationBar` and `NavHost` with placeholder screens for future stages.

---

## [Stage 1: Project Initialization] — 2026-10-29

### Status: Complete & Verified
- Initial Gradle setup, AGP 8.7.3, Kotlin 2.0.21, KSP, Material 3 Dark Navy & Gold theme, and `docs/` documentation suite.
# Changelog

## 2026-10-29

- Added Room migration `1 -> 2` for the preferred Mahdia, Kelibia, and Ariana
  default locations.
- Preserved existing saved locations and the DataStore active-location selection
  during migration.
- Fresh databases now select Mahdia and seed the three preferred locations.
- Exact duplicate location inserts are now reused, and deleting the active
  location selects a remaining location or clears the selection when empty.
- Added a deterministic, Android-independent Fajr alarm-plan generator with
  before, at/after, combined, disabled, validation, and midnight coverage.
- Added a permission-aware exact-alarm scheduler, notification channel setup,
  and a manifest-registered prayer alarm receiver.
- Replaced the Alarms placeholder with a live Fajr alarm-plan preview using
  Compose state and the calculated Home timetable.
- Persisted alarm-plan enabled state, count, interval, and timing mode through
  DataStore and moved authoritative UI state into `AlarmPlanViewModel`.
- Added a deterministic `PrayerAlarmCoordinator` that filters past alarms,
  cancels obsolete identities, and delegates desired schedules to a fakeable
  scheduler.
- Connected active-location and persisted alarm-setting flows to scheduling for
  today and tomorrow, with explicit scheduler failure results.
- Added broadcast recovery for boot, date/time/timezone changes, and package
  replacement using the bounded reconciliation horizon.
- Replaced the Settings placeholder with exact-alarm and notification
  permission status and actionable system-settings links.
