<div align="center">

<img src="docs/images/logo.svg" alt="Adhan logo" width="128" height="128">

# Adhan

**Accurate prayer times and Fajr alarms for Android.**

Free and open source. No login, no subscription, no ads.

[![License: MIT](https://img.shields.io/badge/license-MIT-66D6AC.svg)](LICENSE)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-F4B24F.svg)
![No internet permission](https://img.shields.io/badge/internet%20permission-none-66D6AC.svg)

</div>

---

## Why Adhan

- **100% free.** No subscription, no in-app purchases, no premium tier. Every feature is for everyone.
- **No account.** Nothing to sign up for or log in to. Install it and it works.
- **No ads, no tracking.** The app doesn't even have the internet permission, so Android
  itself prevents it from sending your data anywhere.
- **Open source.** All the code is here under the [MIT license](LICENSE): read it, check it,
  improve it, share it.
- **Works offline.** Prayer times are calculated on your phone, so alarms ring even in airplane mode.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/images/screenshot-home.png" width="220" alt="The next prayer above a mosque, and the five prayers on a curve that fills with gold"><br><sub>Today's times and countdown</sub></td>
    <td align="center"><img src="docs/images/screenshot-myday.png" width="220" alt="Tasks on a timeline of the five prayers that fills with gold"><br><sub>Your day around the prayers</sub></td>
    <td align="center"><img src="docs/images/screenshot-goals.png" width="220" alt="Topics as circles, and the goals of the English topic with their progress"><br><sub>Goals by topic</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screenshot-alarms.png" width="220" alt="Fajr alarm settings"><br><sub>Fajr alarms</sub></td>
    <td align="center"><img src="docs/images/screenshot-settings.png" width="220" alt="Settings: location, calculation method, Asr"><br><sub>Settings</sub></td>
    <td align="center"><img src="docs/images/screenshot-light.png" width="220" alt="The home screen in the light theme"><br><sub>Light theme</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screenshot-locations.png" width="220" alt="Saved locations list"><br><sub>Saved locations</sub></td>
    <td align="center"><img src="docs/images/screenshot-adjust.png" width="220" alt="Adjusting each prayer by a few minutes"><br><sub>Fine-tune times to your mosque</sub></td>
  </tr>
</table>

## Features

- **Prayer times calculated on your phone** with the
  open-source [adhan-java](https://github.com/batoulapps/adhan-java) astronomical library
  by Batoul Apps. Choose the method
  (Tunisia 18°/18° by default, Muslim World League, Egyptian, Karachi, Umm al-Qura, ISNA)
  and Shafi'i or Hanafi Asr.
- **Next-prayer countdown** on the home screen, plus an optional notification.
- **Hijri date** calculated on the phone (Umm al-Qura), with a ±2 day adjustment in Settings for
  countries that announce the month by moon sighting. It changes at midnight, not at Maghrib.
- **Saved locations** (Mahdia, Ariana and Kelibia included). Add a new one by:
  - tapping **Use my current location** (one tap, approximate location is enough),
  - **searching a city** by name, or
  - typing latitude, longitude and timezone yourself.
- **Exact times for each location.** Give a location its own calculation method and adjust
  each prayer by a few minutes (for example Fajr +2, Isha −3) to match your mosque or official
  timetable. A live preview shows today's times while you edit.
- **Fajr alarms**: wake up before Fajr, for Qiyam al-Layl, or with a series of alarms around
  Fajr. They use exact alarms and come back after a restart.
- **My day**: your tasks on a timeline of the five prayers. An open task stays until you do it,
  and daily or weekly ones come back by themselves. A red line shows when 7 hours are left until Fajr.
- **Goals by topic** (Machine learning, Life, Religious and English to start with; change them or add
  your own). Each goal puts its next step before or after the prayer you choose, every
  day or every week, until you reach it.
- **Works everywhere,** including far north and south: when the sun doesn't rise or set,
  times follow the nearest latitude where it does.

## Install

1. Download the latest `Adhan-<version>.apk` (for example `Adhan-1.5.apk`) from the
   [Releases page](https://github.com/shnefix/Adhan/releases).
2. Open it on your phone. If asked, allow your browser or file manager to "install unknown apps".
3. Open **Adhan**, pick or add your location, and turn on Fajr alarms if you want them.

Requires Android 8.0 or newer. Dark theme by default, with System and Light options in Settings.

## Privacy

| The app… | |
| :--- | :--- |
| Needs an account | No |
| Shows ads | No |
| Has the internet permission | No |
| Collects or shares data | No |
| Uses location | Only when you tap "Use my current location" (once, approximate is enough) |

Everything you save (locations, alarm settings, tasks and goals) stays on your phone. If Android's own
backup is turned on, it also includes your locations, tasks and goals.

## Build from source

Requirements: Android Studio (or the Android SDK) and JDK 17.

```bash
./gradlew assembleDebug
```

```bash
./gradlew installDebug
```

To build a signed release APK, copy `keystore.properties.example` to `keystore.properties`,
point it at your signing key, then:

```bash
./gradlew assembleRelease
```

### Tests

```bash
./gradlew testDebugUnitTest
```

On-device tests (database migrations) need an emulator or a connected phone:

```bash
./gradlew connectedDebugAndroidTest
```

### Project layout

```
app/src/main/java/com/example/prayeralarm/
  domain/       prayer time calculation, alarm planning, models
  data/         Room database, DataStore preferences, repositories, location lookup
  alarm/        AlarmManager scheduling, ringing service, notifications, boot recovery
  ui/           Jetpack Compose screens (home, my day and goals, locations, alarms, settings)
app/schemas/    exported Room schemas, one JSON file per database version (commit these)
docs/           detailed documentation, start at docs/README.md
```

When you change a Room entity, bump the database version in `PrayerAlarmDatabase`, add a
`Migration`, and extend `PrayerAlarmDatabaseMigrationTest`.

More in [docs/README.md](docs/README.md) (architecture, calculation, design decisions) and
[docs/CHANGELOG.md](docs/CHANGELOG.md).

## Contributing

Issues and pull requests are welcome, especially corrections to prayer times for your city.
If you report a time difference, please include the location, the date, the official
timetable you compared with, and the calculation method you used.

## License

[MIT](LICENSE). Free to use, change and share.
