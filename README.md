# ReClaim

**100% Free · Zero Paywalls · Zero Ads · Offline-First Android Focus & Distraction Blocker**

<p align="center">
  <img src="app/src/main/res/drawable-nodpi/ic_reclaim_full.png" width="120" alt="ReClaim App Icon" />
</p>

## Download Latest APK (Android)

[![Download ReClaim v0.8.0 APK](https://img.shields.io/badge/Download-ReClaim%20v0.8.0%20APK-8CE06C?style=for-the-badge&logo=android&logoColor=0B1608)](https://raw.githubusercontent.com/ayushmanchakraborty254-create/Reclaim/main/releases/ReClaim.apk)

- **Direct APK download:** [`releases/ReClaim.apk`](https://raw.githubusercontent.com/ayushmanchakraborty254-create/Reclaim/main/releases/ReClaim.apk)
- **Latest version metadata:** [`version.json`](version.json)
- **Full changelog:** [`RELEASE_NOTES.md`](RELEASE_NOTES.md)
- **In-app updater:** Tap the update icon on the top-right of **Focus Home** to check, download, and install updates right inside ReClaim!

---

## Key Features (ALL Unlocked & Free)

- **Real App, Shorts, Reels & Website Blocker** (`AccessibilityService` + `BlockerOverlayActivity`)
- **Daily App Limits** (`UsageStatsManager` automatic blocking)
- **Redesigned YouTube Study Mode:**
  - *For School/College* — allow only educational & study channels
  - *Focus Mode* — disable the bottom Shorts tab, allow **one** chosen Short, and block scrolling to the next
- **Ultra Focus Lock (`🔒`):** Strict mode, YouTube Study Mode, Uninstall Protection (`DeviceAdminReceiver`), Notification silencing (`NotificationListenerService`, **off by default**), and Block Home Screen
- **Weekly Focus Report & Friend Comparison (`Compare` tab):**
  - Real 7-day focus bar chart (`Mon–Sun`) with daily goal line
  - Improvement / depreciation trend badge (`↑ +X% vs last week` / `↓ −X%`)
  - Share & import `RECLAIM_REPORT` codes to compare progress side by side with friends
- **7 Photorealistic Offline Focus Themes:** *Aurora, Midnight Forest, Deep Ocean, Rainy Window, Cosmic Nebula, Warm Ember, OLED Minimal*
- **Lush Zero-Noise Stereo Focus Music (`res/raw/` + `MediaPlayer`):**
  - *Lofi Beats, Deep Focus Ambience, Cafe Jazz, Midnight Piano, Zen Singing Bowls, Ambient Synth Pad, Calm Guitar, Warm Low Drone* + pure sine *Gamma 40Hz / Alpha 10Hz / Theta 6Hz* binaural focus beats
- **Focus Schedules:** Native `TimePickerDialog`, `Mon–Sun` repeat chips, exact `AlarmManager` scheduling & reboot recovery
- **Home Screen Widget:** `ReClaimFocusWidget` showing today's focused minutes, goal & streak
- **One-Tap JSON Backup Export** inside `Schedule → Progress`

## Install Instructions (Android)
1. Download [`ReClaim.apk`](https://raw.githubusercontent.com/ayushmanchakraborty254-create/Reclaim/main/releases/ReClaim.apk) on your Android phone.
2. Open the downloaded file (enable *Install unknown apps* if asked).
3. Inside **ReClaim → Blocks**, tap **Enable** on **Accessibility Blocker** and **Usage Access** to activate live blocking.

## iOS Support
Android `.apk` files cannot run natively on iPhones/iPads. See [`ios/README.md`](ios/README.md) for the planned SwiftUI + Apple Screen Time API (`FamilyControls` / `ManagedSettings`) roadmap.

## Tech Stack
- Kotlin · Jetpack Compose · Material 3 · `AccessibilityService` · `UsageStatsManager` · `DeviceAdminReceiver` · `NotificationListenerService` · `AlarmManager` · `MediaPlayer` · `AppWidgetProvider`
