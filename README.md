# Stride

Step counter and activity tracker for Android built with Kotlin, Jetpack Compose and Material 3.

Package: com.stride.app
Min SDK 26, target and compile SDK 35.

## Open the project

1. Open this folder in Android Studio Ladybug or newer with JDK 17.
2. Let Gradle sync. The wrapper properties point to Gradle 8.9.
   If the IDE does not download it, run `gradle wrapper --gradle-version 8.9` once.
3. Run on a real device. Emulators usually have no step sensor.
4. Run `./gradlew testDebugUnitTest` for the unit tests.

## Release builds

To sign a release, create `keystore.properties` in the project root with
`storeFile`, `storePassword`, `keyAlias`, and `keyPassword`. The `storeFile` path
can be absolute or relative to the project root. Keep this file and the keystore
private; they are ignored by Git.

Run `./gradlew assembleRelease` to build the APK, or `./gradlew installRelease`
to build and install it on a connected device with USB debugging enabled.
Without `keystore.properties`, release builds remain unsigned and
`installRelease` is not available.

### Startup crash after installing an APK

If Logcat reports `ClassNotFoundException` for `com.stride.app.StrideApplication`,
the installed APK is missing the application entry point. Rebuild without
reusing stale build outputs, then install the newly generated APK:

```sh
./gradlew assembleRelease --rerun-tasks --no-build-cache
adb install -r app/build/outputs/apk/release/app-release.apk
```

The `-r` option updates the app without clearing its saved data. Verify the
release on a device; a successful build alone does not verify startup.
If rebuilding fails with locked cache files on a mounted drive, build from a
local Linux filesystem rather than reusing that drive's build directories.

## Features

Today tab
- All day step counting with a health foreground service and a live progress notification
- Greeting, animated goal ring, distance, calories, steps to go, streak and a 7 day chart with a goal line
- Greeting date and chart day numbers use only the calendar chosen in Settings
- Tap any bar of the 7 day chart to open that day with steps, goal progress, distance and calories
- Streak card with a flame that lights up in the accent color once the goal of today is reached,
  a rolling day count and a strip of the last seven days
- A streak celebration with sparks is shown once on the day the goal is reached
- A notification when the goal is reached (can be turned off)

Settings page
- Profile: name, daily goal, height, weight
- Appearance: light, dark or system theme, dynamic colors, six accent colors, pure black dark theme, font
- Calendar and units: primary calendar (BS or AD, followed by the whole app), week start day, km or miles
- Recording: default activity, keep screen on, map style (standard or topographic), dark map tiles
- Notifications and language (English or Nepali)
- Reset preferences

Home screen widget
- Steps, goal progress, distance, calories and streak, reading saved data so it works offline
- Follows the chosen accent color and theme

Record tab
- Walk, run, ride and hike recording with a live map
- Timer, distance, pace or speed, elevation gain
- Pause, resume and finish from the screen or from the notification
- Very short activities are discarded and open recordings are recovered after a crash

Activities tab
- History list with filters by type and totals
- Detail screen with route map, moving and elapsed time, pace, max speed, elevation gain,
  calories, per kilometer or per mile splits and an elevation chart
- Rename, delete, share a summary, export GPX (can be uploaded to Strava)

Progress tab
- Week, month and year summaries
- Step calendar showing only the selected BS or AD day numbers
- Calendar toggle changes only the step calendar for the current Progress screen session
- Uses the global calendar from Settings by default without changing it
- Tap any past day or today in the step calendar to open its details
- Personal records and ten achievements with progress

## Structure

- core: constants, dispatchers, AD and BS dates, step math, splits, GPX writer
- domain: models, repository interfaces, use cases, pure logic (streaks, records, calendar)
- data: Room (version 2 with a migration from version 1), DataStore, sensors, repositories
- di: Hilt modules
- service: step service (health), recording service (location), notifications
- receiver and worker: boot restart and day rollover safety net
- ui: theme, navigation, and one package per screen (including settings)
- widget: Glance home screen widget


## Versions
- v1.0: Initial build, basic features and customizations, works fine as intended
- v1.1: Updated icons only, fixed bugs, improved animations 