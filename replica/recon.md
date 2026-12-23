# Recon Map: Regain (`ai.regainapp`) -> ReClaim

> Clean-room reverse-engineering capture performed via `copycat-adb` on real Android hardware (`Nothing Phone (3a) / A059`, Android 17, `1080×2392`, density `420` / override `375`) on **2026-12-22**.
> Reference screenshots live in `replica/screens/` and UI dumps in `replica/ui_dumps/`. Neither is shipped in the clone.

## 1. Scope

- **Target app & platform:** Regain (`ai.regainapp` v`80.1.2242`, `minSdk 24`, `targetSdk 36`), Android.
- **Core loop slice:** Onboarding -> Daily focus goal -> Home Focus ring -> Select blocked apps (including YouTube/Browser Study Mode) -> Timed Focus session -> Scheduled Focus blocks -> App Limits & Shorts/Reels/Strict Mode blocking -> Accountability Focus Groups.
- **Target audience for ReClaim:** Students & knowledge workers who want distraction blocking, focus timers, schedules, and study accountability without intrusive upsells.

## 2. Sources

| Source | What it provides | Location |
| --- | --- | --- |
| Live Android device (user's own account) | Exact onboarding, permissions, 4 main tabs, Strict Mode toggles, Focus app-picker modal, UI hierarchies | `replica/screens/S01`–`S11`, `replica/ui_dumps/` |
| Non-root `PackageManager` metadata (`app-surface`) | Declared permissions, Activities, BroadcastReceivers, Glance widgets, dynamic streak icons, deep links | `ai.regainapp` v`80.1.2242` |

## 3. Screen Inventory

| ID | Screen | Route / Entry | Purpose | Key Components | States Seen |
| --- | --- | --- | --- | --- | --- |
| S01 | Onboarding Intro | App launch (`ob_intro_screen_root`, `StreakIcon_default`) | Pitch value proposition and start onboarding | Highlighted headline (*"Block distractions and study better with regain"*), animated radar scanning social icons around central hourglass mark, white pill CTA **Get Started** (`short_onboarding_continue`), trust footer (*"Recognized by DPIIT"*) | Default |
| S02 | Notification Permission Prompt | Tap **Get Started** | Request `POST_NOTIFICATIONS` | Android system dialog (`GrantPermissionsActivity`) with **Allow** / **Don't allow** | Prompted (denied cleanly) |
| S03 | Google Sign-In Sheet | After notification prompt | Authenticate user (`login_sign_in_sheet`) | Bottom sheet overlay on dimmed radar, drag handle, *"Welcome to Regain!"*, white pill **Continue with Google** (`login_continue_with_google_button`), Privacy Policy link | Default |
| S04 | Usage Permission Gate | Post-login | Request `PACKAGE_USAGE_STATS` | Top countdown banner (*"2:59:42 left to avail welcome offer"*), mascot speech bubble, **Usage permission** row + **Allow** pill with curved green arrow, DPIIT badge, expandable *"? Why these permissions?"* pill; transitions to Android Settings → *App usage data* | Prompted, Settings transition |
| S05 | Set Daily Focus Goal | Onboarding goal setup | Choose daily study/focus target | Ambient forest-green gradient header, *"Set daily focus goal"*, circular `[ − ]` / `[ + ]` stepper around bold tabular `3h`, full-width white **Save** pill | Filled (`3h` default) |
| S06 | Groups (`Focus Groups`) | Bottom nav → **Groups** (`HomePageActivity`) | Social accountability study rooms | Header + **Help** pill, *Your groups* + `+ Create Group`, dashed empty-state card (*"Create group with friends!"*), *Suggested groups* + `View all`, group cards with icon/title/member count and white **Join** pill | Empty *Your groups*, populated *Suggested groups* |
| S07 | Focus (Home Dashboard) | Bottom nav → **Focus** | Daily focus ring, screen time summary, and timer entry | User avatar pill (`A`), glowing gold streak hourglass badge, circular progress ring (`0m` / `Focus goal 3h` with green arrow handle), amber **PRO Claim 70% off** countdown banner (`02:55:58`), **Screen Time** card (`3h 12m` + segmented horizontal bar), **Upcoming schedule** card (`Evening Study`, `Starts in 19h`), floating white **Start focus timer** bar with lime play button | Default (`0m` focused today) |
| S08 | Schedule (`Focus Schedules`) | Bottom nav → **Schedule** | Recurring automated focus blocks | Header + **Progress** pill, active schedule card (`Evening Study`, `Starts in 19h`, `06:00 PM - 08:00 PM`, green toggle switch), *Suggested schedule* horizontal carousel with `+` quick-add buttons (`Morning Study`, etc.) and page dots, floating white **Create Schedule** pill | 1 active schedule + carousel |
| S09 | Blocks (Top) | Bottom nav → **Blocks** | Daily app limits & distraction blocks | Header + **Help** pill, **App Limits** + `+ Add App` (dashed suggestion rows: `YouTube 2h 40m Limit`, `WhatsApp 40m Limit` with `+ Add`), **Block Shorts `[PRO]`** (`YouTube Shorts`, `IG Reels`), **Other blocks `[PRO]`** (`Block Websites`) | Default |
| S10 | Blocks (Scrolled: Strict Mode) | Scroll down on **Blocks** | Anti-bypass protections (`PRO`) | **Strict mode protections `[PRO]`** cards with toggle switches: *Block Regain app uninstall*, *Block split screen*, *Block floating window* | All toggles off |
| S11 | Select Apps to Block (Timer Setup) | Tap **Start focus timer** on `S07` | Choose apps & rules before starting timer | Bottom sheet, `Search apps` input, selected-app removable icon chip strip, collapsible **Special Apps** with 3-way radios (`Block completely`, `Allow completely`, `Study Mode [PRO]` for YouTube channels & Browser study sites), collapsible **Distracting** category toggle, white **Continue** pill | Pre-selected `YouTube` + `Settings` |

### Additional Screens Declared in `PackageManager` (Not Navigated Live)

- `SubscriptionActivity` — Pro paywall / checkout (Google Play Billing + Razorpay).
- `AccessibilityPermissionActivity` & `PermissionStepsOverlayActivity` — Accessibility/Overlay permission walkthroughs.
- `NotificationListener` — Focus-mode notification silencing.
- `BlockProtectionActivity`, `BlockShortsOverlayActivity`, `OverlayActivity`, `OverlayActivitySupportsLandscape`, `FTOverlayActivity`, `PMTagOverlayActivity` — Real-time blocker overlays & Shorts/Reels interception.
- Glance home-screen widgets: `RegaGoalWidget`, `StudyGoalWidget`, `StudyStreakWidget` (small/medium), `UsageWidget` (small/default).
- Dynamic launcher icons (`StreakIcon_*` aliases): default, inactive variants (`black_and_white`, `blob_fish`, `bone`, `buffering`, `chicken`, `dark`, `horror`, `rock`, `scream`), `streak_frozen_1..3`, `pre_streak_saver_3..9`, `streak_saver_1..7`, `unhinged_cry`.

## 4. Navigation Architecture

**Split floating pill bottom navigation bar** (observed on `S06`, `S07`, `S08`, `S09`, `S10`):
- **Left pill (3 tabs):** `Focus` (hourglass) · `Schedule` (calendar) · `Groups` (users)
- **Detached right pill (1 tab):** `Blocks` (shield/prohibit icon)
- Active tab tinted lime green; inactive tabs crisp white on dark translucent pill (`#0D110D`-ish).

## 5. User Flows

```
F01 First-Run Onboarding & Goal Setup
    S01 Intro -> [Get Started] -> S02 Notification prompt -> S03 Google Sign-In sheet
    -> S04 Usage permission gate (Settings) -> S05 Set daily focus goal [Save] -> S06 Groups / S07 Focus
    happy path clicks: 5-6 taps (+ system permission & Google account picker)
    edge: notification denied, usage stats skipped/delayed, relaunch resumes at S05

F02 Start a Focus Timer Session (Core Loop)
    S07 Focus -> [Start focus timer] -> S11 Select Apps (toggle apps / Study Mode) -> [Continue] -> (Timer duration & active session)
    happy path clicks: 3 taps to enter session
    edge: no apps selected, Study Mode gated behind PRO, overlay/accessibility permission missing

F03 Create or Toggle a Focus Schedule
    S08 Schedule -> [toggle Evening Study] OR [+ Suggested schedule] OR [Create Schedule]
    happy path clicks: 1 tap (toggle or quick-add)

F04 Configure App Limits & Strict Mode
    S09 Blocks -> [+ Add App] / [+ Add on suggested app] -> S10 scroll -> toggle Strict Mode protections
    edge: PRO paywall gate on Block Shorts, Block Websites, Strict Mode; Device Admin needed for uninstall block

F05 Join or Create a Focus Group
    S06 Groups -> [+ Create Group] OR [Join] on suggested group card
    edge: empty "Your groups" state, deep-link invite (regainapp://)
```

## 6. Design System Observations (Preview for `copycat-design`)

- **Theme:** OLED-first pure dark mode (`#050705`–`#0B0E0B` background) with subtle forest-green radial glow at the top of Focus, Schedule, and Goal screens.
- **Primary Accent:** Fresh lime green (radar sweep, active tab, ring handle, toggles, radio dots, play button glow).
- **Secondary Accent:** Warm amber/gold (`PRO` pill badges, streak hourglass badge, welcome-offer promo card).
- **Alert/Usage Accent:** Orange segment in Screen Time bar (distracting apps) vs. green segment (productive apps).
- **Typography:** Clean geometric sans-serif with bold tabular numerals (`3h`, `0m`, `3h 12m`, `02:55:58`).
- **Shapes:** Generous pill CTAs (`border-radius: full`), soft dark card surfaces (`#141614`-ish) with subtle rounded corners and dashed borders on empty/suggested cards.
- **Motion:** Radar sweep animation on `S01`, typewriter mascot speech bubble on `S04`, live countdown timers on `S04`/`S07`.

## 7. Repeated UI Components

- Floating primary white pill CTA (`Get Started`, `Save`, `Continue`, `Create Schedule`, `Join`, `Allow`).
- Split floating pill bottom nav bar.
- Dark rounded section cards with optional yellow `PRO` pill badge.
- Dashed placeholder / quick-add suggestion cards (`Create group with friends!`, `YouTube 2h 40m Limit`).
- Material/custom green toggle switches & 3-state radio groups.
- Countdown timer chip (`02 : 55 : 58`).
- Removable selected-app icon chip with corner `×`.

## 8. Inferred Data Model

```
UserProfile      id, email, display_name, initial, daily_focus_goal_minutes (default 180),
                 streak_count, streak_state (active | frozen | saved | inactive),
                 is_pro, welcome_offer_expires_at
                 evidence: S03, S04, S05, S07, StreakIcon_* aliases   confidence: high

FocusSession     id, user_id, started_at, target_minutes, actual_minutes,
                 blocked_app_packages[], youtube_mode (block | allow | study),
                 browser_mode (block | allow | study), status (running | completed | cancelled)
                 evidence: S07, S11                                   confidence: high

FocusSchedule    id, name, icon, start_time, end_time, days_of_week[], is_enabled,
                 blocked_app_packages[]
                 evidence: S07, S08, ZenModeAlarmReceiver             confidence: high

AppLimitRule     id, package_name, app_name, daily_limit_minutes, is_active
                 evidence: S09                                        confidence: high

BlockRule        id, type (shorts | reels | website), target_pattern, is_enabled
                 evidence: S09, S10, BlockShortsOverlayActivity       confidence: high

StrictModeConfig block_uninstall, block_split_screen, block_floating_window
                 evidence: S10, RegainDeviceAdminReceiver             confidence: high

FocusGroup       id, name, member_count, icon_url, is_joined, is_suggested
                 evidence: S06                                        confidence: high

ScreenTimeDaily  date, total_minutes, productive_minutes, distracting_minutes, per_app_usage[]
                 evidence: S07, PACKAGE_USAGE_STATS                   confidence: high
```

## 9. Android Permissions & Official APIs Required

- `PACKAGE_USAGE_STATS` — Daily Screen Time & app usage tracking (`UsageStatsManager`).
- `SYSTEM_ALERT_WINDOW` — Blocking overlays over distracting apps / Shorts / Reels.
- `AccessibilityService` — In-app Shorts/Reels & split-screen/floating-window detection.
- `QUERY_ALL_PACKAGES` — Listing installed apps for Focus & App Limits pickers.
- `FOREGROUND_SERVICE` (`SPECIAL_USE`, `MEDIA_PLAYBACK`) — Persistent focus timer & enforcement.
- `USE_EXACT_ALARM` + `RECEIVE_BOOT_COMPLETED` — Exact schedule alarms surviving reboot.
- `DeviceAdminReceiver` — Optional Strict Mode uninstall protection.
- `POST_NOTIFICATIONS` — Focus reminders & streak notifications.
- `NotificationListenerService` — Optional notification silencing during focus.
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — Keep blocker alive in background.

## 10. What Cannot / Should Not Be Cloned

- Regain's proprietary brand name, hourglass mascot artwork, `DPIIT` endorsement badge, and third-party community groups (e.g., *Physics Wallah*, *BTS ARMIES FOCUS*).
- Regain's backend, private API endpoints, and existing user network.
- Exact copyrightable promo/copy strings.

## 11. Sizing Estimate

- **Screens captured:** 11 live screens (+ declared overlays, paywall, widgets).
- **Core flows:** 5 (`F01`–`F05`).
- **Entities:** 8.
- **3 Hardest Parts:**
  1. Reliable background app blocking + Shorts/Reels Accessibility interception across OEM skins.
  2. Strict Mode anti-bypass (uninstall protection via Device Admin, split-screen & floating-window blocking).
  3. Accurate `UsageStatsManager` daily aggregation & exact alarm rescheduling across reboots.
- **Size:** **L (a quarter)** for full Android parity including Study Mode & Groups; **M (a few weeks)** for local-first core MVP (Onboarding + Focus ring + Timer + Schedules + App Limits + Screen Time).
- **Next step:** `/copycat-architect` (or `/copycat-design` to extract exact tokens from `replica/screens/`).
