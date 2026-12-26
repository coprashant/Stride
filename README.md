# Stride

![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/Min%20SDK-26-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Target SDK](https://img.shields.io/badge/Target%20SDK-35-3DDC84?style=for-the-badge&logo=android&logoColor=white)

A modern, privacy-focused step counter and GPS activity tracker for Android. Built natively with **Kotlin**, **Jetpack Compose**, and **Material 3**, Stride features full support for both Gregorian (AD) and Bikram Sambat (BS) calendars, offline home screen widgets, and GPX exports.

---

## Table of Contents

- [Features](#-features)
- [Tech Stack & Architecture](#-tech-stack--architecture)
- [Getting Started](#-getting-started)
- [Building Releases](#-building-releases)
- [Troubleshooting](#-troubleshooting)
- [Release History](#-release-history)

---

## Features

### Today Dashboard
* **Continuous Step Tracking:** Uses the hardware step counter when available, with step-detector and accelerometer fallbacks on less common devices, all coordinated by a health foreground service.
* **Interactive Goal Ring:** Animated progress ring displaying daily steps, distance, calories burned, remaining steps, and current streak.
* **7-Day History Chart:** Visualizes weekly progress against your daily goal line; tap any bar to inspect that day's detailed metrics.
* **Streak Tracking & Celebrations:** Features a dynamic streak flame that ignites upon hitting your daily target, a 7-day rolling strip, a one-time spark celebration animation, and optional goal-completion notifications.
* **Calendar Aware:** Dates and chart labels strictly adhere to the primary calendar (AD or BS) selected in Settings.

### Live Activity Recording
* **Multi-Sport Support:** Track walks, runs, rides, and hikes on a live map.
* **Real-Time Telemetry:** Monitor elapsed time, distance, current pace/speed, and elevation gain.
* **Background Controls:** Pause, resume, or finish workouts directly from the app or the persistent notification shade.
* **Smart Failsafes:** Automatically discards accidental, ultra-short recordings and recovers active sessions in the event of an unexpected crash or reboot.

### Activity History & Details
* **Filterable Log:** Browse past workouts filtered by activity type alongside cumulative totals.
* **Deep-Dive Analytics:** View route maps, moving vs. elapsed time, average pace, max speed, elevation gain, calories, elevation charts, and per-kilometer/mile splits.
* **Export & Share:** Rename or delete activities, share customizable summary cards (with camera/photo backgrounds), or export standard **GPX** files compatible with Strava and other platforms.

### Long-Term Progress
* **Macro Summaries:** Track step trends across weekly, monthly, and yearly views.
* **Interactive Step Calendar:** Inspect historical step counts day-by-day. Includes a session-only AD/BS toggle to cross-reference dates without altering your global app settings.
* **Gamification:** Unlock 10 progressive achievements and track all-time personal records.

### Home Screen Widget
* **Glance Integration:** Displays real-time steps, goal progress, distance, calories, and streaks directly on your home screen.
* **Offline-First & Adaptive:** Reads directly from local storage and automatically matches your chosen theme and accent color.

### Extensive Customization
* **Profile & Targets:** Configure personal metrics (height, weight, daily step goal) for accurate calorie and distance calculations.
* **Theming:** Choose between Light, Dark, System, or Pure Black (AMOLED) themes, Material You dynamic colors, six custom accent palettes, and custom typography.
* **Localization & Units:** Switch seamlessly between **English** and **Nepali**, toggle **AD** or **BS** calendars globally, set your preferred start of the week, and choose between metric (`km`) or imperial (`miles`).
* **Map Preferences:** Customize default activity types, screen wake-lock behavior, map styles (Standard or Topographic), and dark map tiles.

---

## Tech Stack & Architecture

Stride follows Clean Architecture principles with MVVM and a unidirectional data flow:

* **UI:** Jetpack Compose, Material 3, Jetpack Glance (Home Screen Widget)
* **Dependency Injection:** Hilt
* **Persistence:** Room Database (v2 with automated migration from v1), Jetpack DataStore (Preferences)
* **Background Processing:** Foreground Services (Health & Location), WorkManager & BroadcastReceivers (Boot recovery and midnight day-rollover safety net)
* **Localization & Dates:** Custom AD/BS calendar engine and localized resource strings

### Project Structure

```text
com.stride.app
├── core/        # Constants, coroutine dispatchers, AD/BS date logic, step math, splits, GPX writer
├── domain/      # Domain models, repository interfaces, use cases, streak/record business logic
├── data/        # Room database, DataStore, hardware sensor listeners, repository implementations
├── di/          # Hilt dependency injection modules
├── service/     # Foreground services for step counting, GPS recording, and notification managers
├── receiver/    # BroadcastReceivers & WorkManager workers for boot persistence and day rollovers
├── ui/          # Theme definitions, navigation graph, and feature-specific screen packages
└── widget/      # Jetpack Glance home screen widget implementation
```

---

## Getting Started

### Prerequisites
* **Android Studio Ladybug** (or newer)
* **JDK 17**
* **Physical Android Device** running Android 8.0 (API 26) or higher *(Recommended: emulators typically lack realistic motion-sensor input).*

### Installation & Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com/yourusername/stride.git
   cd stride
   ```
2. **Open in Android Studio:**
   Open the root project directory and allow Gradle to sync. The project uses **Gradle 8.9** via the wrapper. If Android Studio fails to download it automatically, run:
   ```bash
   gradle wrapper --gradle-version 8.9
   ```
3. **Run the App:**
   Connect your physical device via USB (with USB Debugging enabled) and click **Run** (`Shift + F10`).
4. **Run Unit Tests:**
   Execute the local unit test suite via the terminal:
   ```bash
   ./gradlew testDebugUnitTest
   ```

---

## Building Releases

To generate a signed release APK, configure your signing credentials:

1. Create a `keystore.properties` file in the project root directory (this file is git-ignored):
   ```properties
   storeFile=path/to/your/release.keystore
   storePassword=your_store_password
   keyAlias=your_key_alias
   keyPassword=your_key_password
   ```
   *(Note: `storeFile` can be an absolute path or relative to the project root).*

2. Build or install the release APK:
   ```bash
   # Build the release APK
   ./gradlew assembleRelease

   # Or build and install directly to a connected device
   ./gradlew installRelease
   ```
   > **Note:** If `keystore.properties` is omitted, Gradle will output an unsigned APK and the `installRelease` task will be disabled.

---

## Troubleshooting

### `ClassNotFoundException` on Release Startup
If Logcat reports `ClassNotFoundException` for `com.stride.app.StrideApplication` after installing a release APK, stale build caches may have omitted the application entry point. Perform a clean, non-cached rebuild and reinstall:

```bash
./gradlew assembleRelease --rerun-tasks --no-build-cache
adb install -r app/build/outputs/apk/release/app-release.apk
```
*(The `-r` flag updates the existing installation while preserving local user data).*

> **WSL / Network Drive Users:** If Gradle fails due to locked cache files on a mounted drive (e.g., `/mnt/c`), move the repository to a native Linux filesystem directory before building.

---

## Release History

* **v1.1**
  * Refreshed app iconography and UI animations.
  * Added support for custom camera and gallery photo backgrounds on activity share cards.
  * General bug fixes and stability improvements.
* **v1.0**
  * Initial release featuring all-day step counting, GPS activity tracking, AD/BS calendar integration, Glance widget, and GPX exports.