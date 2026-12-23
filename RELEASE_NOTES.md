# ReClaim v0.6.0 — Release Notes

**100% Free · Zero Paywalls · Zero Ads · Offline-First**

Download the latest Android APK directly from the **Releases** tab on GitHub:
`https://github.com/ayushmanchakraborty254-create/Reclaim/releases/latest`

## What's New in v0.6.0
- **Custom ReClaim Hourglass App Icon** — Recolored OLED dark forest background (`#0B1608`), lime-emerald frame (`#8CE06C`), and warm gold sand (`#F2C94C`), packaged as a crisp Android adaptive icon (`ic_launcher` + `ic_launcher_round`).
- **In-App GitHub Updater** — Checks `ayushmanchakraborty254-create/Reclaim` directly (`version.json` + Releases API), displays release notes, downloads the APK with live progress, and launches the installer (modeled after Graphite's updater).
- **First-Run Notification Permission Prompt** — Requests `POST_NOTIFICATIONS` cleanly on Android 13+.
- **Native Schedule Pickers** — Added Android `TimePickerDialog` (Start/End) and `Mon–Sun` repeat weekday chips inside **Create Schedule**.
- **Website Blocker** — Browser URL-bar interception across Chrome, Brave, Edge, Firefox, Opera, and Samsung Internet.
- **Strict Mode Split-Screen & Floating Window Guard** — Best-effort multi-window bypass protection during active focus sessions.

## Included From Earlier Builds (`v0.1.0`–`v0.5.0`)
- **7 Photorealistic Focus Themes (all free & offline):** Aurora, Midnight Forest, Deep Ocean, Rainy Window, Cosmic Nebula, Warm Ember, OLED Minimal.
- **12 Layered Offline Ambient Soundscapes (all free):** Lofi Beats, Cafe Jazz, Rain Focus Ambience, Ocean Waves, Cozy Fireplace, Deep Focus Ambience, White/Pink/Brown Noise, Gamma 40Hz, Alpha 10Hz, Theta 6Hz.
- **Redesigned YouTube Study Mode:**
  - *For School/College*: allow only educational channels on your list.
  - *Focus Mode*: disable the bottom Shorts tab, allow **one** chosen Short, and block scrolling to the next.
- **Live Blocking Engine:** `AccessibilityService` + `BlockerOverlayActivity` + `DeviceAdminReceiver` (Uninstall Protection) + `NotificationListenerService` (off by default) + `UsageStatsManager` daily app limits + `AlarmManager` schedules + Home Screen Widget.

## Install Instructions (Android)
1. Download `ReClaim.apk` from the latest GitHub Release.
2. Open the APK on your phone (allow *Install unknown apps* if prompted).
3. Inside ReClaim → **Blocks**, tap **Enable** on **Accessibility Blocker** and **Usage Access** to activate live blocking.

## iOS Status
See [ios/README.md](ios/README.md) — Android `.apk` files cannot run natively on iOS. An iOS companion using SwiftUI + Apple Screen Time API (`FamilyControls` / `ManagedSettings`) is planned separately and requires macOS + Xcode + Apple Developer signing.
