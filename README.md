<div align="center">

# DoIt Reminder — Time is now.

**A fast, privacy-first, 100% offline native Android reminder, voice & media memory, recurring task manager, aesthetic widget, and countdown timer app.**

[![Platform](https://img.shields.io/badge/Android-8.0%20to%2017%20(API%2026--36)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20%2B%20M3-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Offline](https://img.shields.io/badge/Offline-100%25%20No%20INTERNET%20Permission-0EA5E9)](#strict-offline--privacy-architecture)
[![Latest Release](https://img.shields.io/badge/APK-v1.3.0%20(Build%205)-16A34A)](https://github.com/VaibhavSeth1/DoIt-Reminder/releases/download/v1.3.0/DoIt-Reminder-v1.3.0-release.apk)
[![License](https://img.shields.io/badge/License-Apache%202.0%20%2B%20NOTICE-F59E0B)](LICENSE)

<br/>

[![Download Release APK](https://img.shields.io/badge/DIRECT%20DOWNLOAD-Release%20APK%20(Recommended%20%E2%80%A2%203.3%20MB)-16A34A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/VaibhavSeth1/DoIt-Reminder/releases/download/v1.3.0/DoIt-Reminder-v1.3.0-release.apk)
[![Download Debug APK](https://img.shields.io/badge/DIRECT%20DOWNLOAD-Debug%20APK%20(Testing%20%E2%80%A2%2022.9%20MB)-2563EB?style=for-the-badge&logo=android&logoColor=white)](https://github.com/VaibhavSeth1/DoIt-Reminder/releases/download/v1.3.0/DoIt-Reminder-v1.3.0-debug.apk)

<br/>

**Created & Authored by [Vaibhav Seth](https://github.com/VaibhavSeth1)**  
[Instagram `@_zenron_`](https://www.instagram.com/_zenron_/) · [GitHub `@VaibhavSeth1`](https://github.com/VaibhavSeth1) · [LinkedIn](https://www.linkedin.com/in/vaibhav2001seth?utm_source=share_via&utm_content=profile&utm_medium=member_android) · [vaibhav2001seth@gmail.com](mailto:vaibhav2001seth@gmail.com)

</div>

---

> [!IMPORTANT]
> **1-Click Direct APK Downloads (Downloads immediately — no extra pages):**
> - **Normal / Signed Release APK (Recommended — 3.3 MB):**  
>   **[Direct Download `DoIt-Reminder-v1.3.0-release.apk`](https://github.com/VaibhavSeth1/DoIt-Reminder/releases/download/v1.3.0/DoIt-Reminder-v1.3.0-release.apk)**
> - **Debug APK (For Testing — 22.9 MB):**  
>   **[Direct Download `DoIt-Reminder-v1.3.0-debug.apk`](https://github.com/VaibhavSeth1/DoIt-Reminder/releases/download/v1.3.0/DoIt-Reminder-v1.3.0-debug.apk)**

---

## Overview

**DoIt Reminder** (launcher display name: **DoIt**) is built from scratch in **Kotlin + Jetpack Compose + Material 3** for users who want a fast, reliable, completely private personal reminder system that never connects to the internet, never shows ads, never runs analytics, and keeps every note, reminder, audio recording, photo, and video strictly on the device.

---

## Download Prebuilt APK (`v1.3.0`)

Click either link below to download the `.apk` file directly to your Android phone or PC:

| Build | Direct Download Link | Size | Notes |
| --- | --- | --- | --- |
| **Normal / Signed Release APK (Recommended)** | [**Download `DoIt-Reminder-v1.3.0-release.apk`**](https://github.com/VaibhavSeth1/DoIt-Reminder/releases/download/v1.3.0/DoIt-Reminder-v1.3.0-release.apk) | ~3.3 MB | R8-minified, APK Signature Scheme v2 signed, ready for daily use on Android 8.0–17 |
| **Debug APK (Testing)** | [**Download `DoIt-Reminder-v1.3.0-debug.apk`**](https://github.com/VaibhavSeth1/DoIt-Reminder/releases/download/v1.3.0/DoIt-Reminder-v1.3.0-debug.apk) | ~22.9 MB | Unminified debug build for testing (`com.vaibhavseth.doit.debug`) |

### Manual Installation Guide
1. Tap [**Download `DoIt-Reminder-v1.3.0-release.apk`**](https://github.com/VaibhavSeth1/DoIt-Reminder/releases/download/v1.3.0/DoIt-Reminder-v1.3.0-release.apk) to save it directly onto your Android phone.
2. Open it in your **Files** app and allow **Install unknown apps** if prompted by Android Package Installer.
3. Install and open **DoIt**.
4. Open **Settings → Privacy & Security** inside the app to enable recommended permissions for maximum reliability on locked screens:
   - **Notifications** (`POST_NOTIFICATIONS`)
   - **Exact Alarms** (`SCHEDULE_EXACT_ALARM`)
   - **Lock-Screen Full-Screen Alerts** (`USE_FULL_SCREEN_INTENT` — required on Android 14–17 for sideloaded APKs to wake locked screens on High Priority alarms)
   - **Battery Optimization → Unrestricted** (prevents OEM background killers from delaying alarms)

---

## Features

### Priority-Aware Lock-Screen Alerts & Repeated Notifications
- **High Priority Reminders:** Scheduled via `AlarmManager.setAlarmClock(...)`, wakes locked screens using `ReminderAlertActivity` (`showWhenLocked`, `turnScreenOn`), loops alarm audio (`USAGE_ALARM`), and provides instant **DONE**, **I SAW IT**, and **SNOOZE** buttons right over the lock screen.
- **Medium Priority Reminders:** Delivered via `VISIBILITY_PUBLIC` high-importance channel with the standard notification sound (`USAGE_NOTIFICATION`) and vibration on both unlocked and locked screens.
- **Low Priority Reminders:** Delivered silently as a persistent notification with no sound.
- **Repeated Alerts:** Configurable repeat intervals (**1m, 2m, 5m, 10m, 15m, 30m, 1h, or custom**) that keep alerting until you tap **I SAW IT** (stops repeats without completing), **DONE** (completes occurrence & advances recurrence), or **SNOOZE**.

### Smart Snooze & Full Recurrence Engine
- **Smart Snooze:** 5m, 10m, 15m, 30m, 1h, Tonight, Tomorrow morning, Next Monday, or custom date/time picker.
- **Recurring Schedules:** Daily, Weekly, Selected Weekdays, Monthly, Yearly, Custom Intervals, Multiple Times Per Day, Repeat Until Date, and Repeat Until Completed (preserving future occurrences cleanly).

### Instant Quick Capture, Media & Voice Reminders
- **Quick Capture:** Save ideas to the local **Inbox** immediately with or without setting a date/time, or schedule directly with time & priority.
- **Voice Reminders & Voice Notes Library:** Record audio with pause/resume, replay, rename, delete, attach to reminders, or convert standalone voice notes into scheduled reminders.
- **Photo & Video Reminders:** Built-in camera capture dialog + offline media & file browser + system Photo Picker fallback, multi-attachment support, local thumbnail previews, and full video playback—all stored privately inside app storage (`filesDir/media/`).

### Home Dashboard, Productivity & Organization
- **Dashboard Sections:** Today, Upcoming, Overdue, Inbox, Recurring, Completed, and Archived with live task counts and quick add.
- **Checklists:** Individual subtasks with completion tracking inside every reminder.
- **Categories, Tags & Priority:** Built-in categories (*Personal, Work, Shopping, Health, Finance, Important, Ideas, Other*) plus custom categories, custom color/icons, tags, and High/Medium/Low priorities.
- **Monthly Calendar & Full Search:** Color-coded calendar view across upcoming/overdue/completed/recurring tasks, plus instant search, filtering, sorting, pin, duplicate, archive, bulk actions, and undo deletion.

### Aesthetic Home Screen Widgets & Customization
- **3 Cute Aesthetic Widgets (Jetpack Glance):**
  - **Mini Cute Pill (`4x1`)** — quick glance + Text, Voice, and Media capture shortcuts.
  - **Medium Aesthetic Card (`4x2`)** — Today count, upcoming tasks, + Reminder & quick capture actions.
  - **Custom Aesthetic Widget (`4x2+`)** — live-configurable inside **Widget Studio** (theme palettes, custom header text, compact mode, toggleable quick-action buttons, task count, and timer shortcut). Updates reliably across reboots via `BootAndTimeReceiver`.
- **3 Switchable App Launcher Icons:** Change how **DoIt** looks on your home screen right inside **Settings → DoIt App Icon** (*Check Ring*, *Pulse Bell*, *DoIt Mono*) without writing external files.
- **Quick Settings Tile & Share Sheet:** Tap the DoIt Quick Capture tile in Android Quick Settings or share text/images/videos/audio from any app straight into your local Inbox.
- **Countdown Timer:** Start, pause, resume, reset, presets, custom duration, and completion alerts.

### Privacy Lock, Quiet Hours & Offline ZIP Backup
- **Biometric App Lock:** Optional fingerprint/face/device-PIN lock (`androidx.biometric`) plus lock-screen content masking (*"You have an active reminder"*).
- **Quiet Hours & Android DND:** Schedule silent hours with optional High Priority overrides and respect system Do Not Disturb.
- **Encrypted-Hash Verified Local Backup:** Export all reminders, occurrences, checklists, categories, tags, voice notes, and attachments into a single offline `.zip` archive with SHA-256 manifest verification and instant restore.

---

## Strict Offline & Privacy Architecture

- `android.permission.INTERNET` and `android.permission.ACCESS_NETWORK_STATE` are explicitly **stripped** in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) via `tools:node="remove"`.
- Zero cloud servers, zero Firebase, zero analytics, zero ads, zero Google Play Services dependencies.
- Runs identically in **Airplane Mode**.
- Permissions (`POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `CAMERA`, `RECORD_AUDIO`, media read access) are requested contextually only when you use the related feature.

---

## Tech Stack & Project Structure

- **UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Persistence:** Room Database (11 entities + tag cross-reference, indexed queries, transactional writes, schema migrations), Jetpack DataStore Preferences
- **Background & Alarms:** `AlarmManager` (`setAlarmClock`, `setExactAndAllowWhileIdle`, `setAndAllowWhileIdle`), `BroadcastReceiver` (`ReminderAlarmReceiver`, `NotificationActionReceiver`, `TimerAlarmReceiver`, `BootAndTimeReceiver`), `NotificationManager`
- **Widgets & OS Integration:** Jetpack Glance (`AppWidget`), `TileService`, `BiometricPrompt`, `FileProvider`

```text
DoIt/
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/vaibhavseth/doit/
│   │   │   ├── alarm/          # AlarmScheduler, NotificationHelper
│   │   │   ├── backup/         # Local ZIP BackupManager + SHA-256 integrity checks
│   │   │   ├── data/           # Room entities, DAOs, database, DataStore, repository
│   │   │   ├── domain/         # RecurrenceCalculator, SmartSnoozeCalculator
│   │   │   ├── receiver/       # Alarm, NotificationAction, Timer & Boot receivers
│   │   │   ├── security/       # BiometricLockHelper, PermissionHelper
│   │   │   ├── service/        # QuickCaptureTileService
│   │   │   ├── ui/             # Compose screens, Lock-screen ReminderAlertActivity,
│   │   │   │                   # In-app Camera/Media pickers, Theme, AppIconManager, ViewModel
│   │   │   └── widget/         # Mini, Medium & Custom Glance Widgets
│   │   └── res/                # Adaptive icon sets, XML configs, themes, strings
│   └── src/test/               # Unit tests (ManifestAndSafetyTest, RecurrenceAndSnoozeTest)
├── releases/                   # Prebuilt Signed Release & Debug APKs (v1.3.0)
├── LICENSE                     # Apache License 2.0
├── NOTICE                      # Mandatory Attribution & Creator Credits Notice
├── CONTRIBUTING.md             # Contribution & Attribution Guidelines
└── keystore.properties.example # Template for local release signing
```

---

## Building from Source

### Prerequisites
- JDK 17
- Android SDK Platform 36 (`compileSdk = 36`, `minSdk = 26`, `targetSdk = 36`)
- Android Studio Ladybug+ or Gradle 8.13+

### Build Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build Debug APK
./gradlew assembleDebug

# Optional: configure keystore.properties from keystore.properties.example, then build Signed Release APK
./gradlew assembleRelease
```

---

## Open-Source License & Mandatory Creator Attribution

This project is open source under the **[Apache License 2.0](LICENSE)** with a mandatory **[`NOTICE`](NOTICE)** file.

> **Attribution Requirement (Apache-2.0 Sections 4(c) & 4(d)):**  
> **DoIt Reminder — Time is now.** was originally designed and built by **Vaibhav Seth**.  
> Anyone who forks, modifies, redistributes, publishes, or builds derivative works from this source code or its APKs **must retain the copyright and attribution notices** to **Vaibhav Seth** in [`LICENSE`](LICENSE), [`NOTICE`](NOTICE), documentation, and user-facing credits, and must clearly indicate any modifications made.

### Creator & Contact
- **Creator:** Vaibhav Seth
- **GitHub:** [https://github.com/VaibhavSeth1](https://github.com/VaibhavSeth1)
- **Instagram:** [@_zenron_](https://www.instagram.com/_zenron_/)
- **LinkedIn:** [Vaibhav Seth](https://www.linkedin.com/in/vaibhav2001seth?utm_source=share_via&utm_content=profile&utm_medium=member_android)
- **Email:** [vaibhav2001seth@gmail.com](mailto:vaibhav2001seth@gmail.com)
