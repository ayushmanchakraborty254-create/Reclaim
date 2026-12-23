# ReClaim for iOS — Architecture & Roadmap

Android `.apk` binaries **cannot** run on iPhones or iPads. Supporting iOS natively requires a separate Apple app built on **macOS with Xcode**.

## Recommended Native iOS Stack
- **UI:** SwiftUI (mirroring ReClaim's OLED dark design tokens from `replica/design/tokens.json` and the 7 bundled wallpapers in `app/src/main/res/drawable-nodpi/`).
- **App & Website Blocking:** Apple **Screen Time Frameworks**:
  - `FamilyControls` (authorization & app/category picker)
  - `ManagedSettings` (shielding blocked apps & websites)
  - `DeviceActivity` (daily limits & recurring focus schedules)
- **Ambient Audio:** `AVAudioEngine` (reusing the same procedural Lofi/Rain/Noise/Binaural math) with background audio capability.
- **Widgets & Themes:** WidgetKit (matching `ReClaimFocusWidget`).
- **Sync (Planned):** Shared **Supabase** Postgres schema (`replica/schema.sql`) + Sign in with Google / Apple.

## Distribution Options
1. **TestFlight** (easiest beta install for friends — requires an Apple Developer Program account).
2. **App Store** (public release; requires `FamilyControls` entitlement approval from Apple).
3. **Note on YouTube Shorts / Reels internal UI:** iOS sandboxing does **not** allow third-party apps to read or intercept buttons inside the native YouTube/Instagram apps like Android's `AccessibilityService` can; on iOS, app/web shielding is handled system-wide through `ManagedSettings` instead.
