# Architecture Blueprint: ReClaim (Android Focus & Distraction Blocker)

> Derived from `replica/recon.md` and `replica/features.csv`.
> Clean-room design for **ReClaim** — local-first Android core with optional cloud sync for Focus Groups.

## 1. Stack Choices

| Layer | Choice | Why |
| --- | --- | --- |
| Mobile App | **Kotlin + Jetpack Compose** (Material 3, `minSdk 26`, `targetSdk 36`) | Native access to `UsageStatsManager`, `AccessibilityService`, `SYSTEM_ALERT_WINDOW`, `DeviceAdminReceiver`, `AlarmManager`, and `Glance` widgets — no flaky RN bridges for background blocking. |
| DI & Async | **Hilt + Kotlin Coroutines / Flow** | Standard, well-documented, low boilerplate, reactive state streams to Compose UI. |
| Local DB | **Room (SQLite)** | Instant offline-first persistence for sessions, schedules, app limits, and daily usage rollups. |
| Cloud Sync (Phase 3 / Groups) | **Supabase (Postgres + Auth + Realtime)** | Managed Postgres, Google OAuth, Row Level Security (RLS), and Realtime presence for Focus Groups at zero cost initially. |
| Exact Scheduling | **AlarmManager (`setExactAndAllowWhileIdle`) + BootReceiver** | Survives Doze mode and device reboots for `Evening Study` / custom Focus Schedules. |
| Background Timer | **Foreground Service (`specialUse`) + Notification** | Keeps focus countdown and overlay enforcement alive across app switches. |
| Home Widgets | **Jetpack Glance** | Native Compose-like widgets for Goal, Streak, and Screen Time (`S07` companion). |
| Billing (Optional) | **Google Play Billing v7** | Standard Android subscription flow (skip third-party gateways in MVP). |
| Mascot Slot | **Composable `ReClaimMascotSlot(mood)`** | Clean placeholder asset boundary — custom ReClaim mascot illustration drops in later with zero layout rewrites. |

## 2. Database Schema Summary

Full SQL lives in [schema.sql](file:///c:/Users/ayush/Desktop/Projects/ReClaim/replica/schema.sql) (Postgres/Supabase canonical schema; mirrored 1:1 into Room `@Entity` tables for offline-first storage).

**8 tables:**
1. `user_profiles` — focus goal, streak state, pro flag, onboarding state.
2. `focus_sessions` — active & historical focus timer sessions with app block mode config.
3. `focus_session_apps` — join table of blocked packages per session (normalized for fast lookup).
4. `focus_schedules` — recurring automated focus blocks (`start_time`, `end_time`, `days_mask`, `is_enabled`).
5. `app_limit_rules` — per-app daily quota (`daily_limit_minutes`, `is_active`).
6. `block_rules` — Shorts / Reels / Website pattern blockers.
7. `strict_mode_config` — anti-bypass switches (`block_uninstall`, `block_split_screen`, `block_floating_window`).
8. `focus_groups` & `focus_group_members` — *(9 tables total)* social accountability study groups (Phase 3).
*(Plus local-only `screen_time_daily` cache computed directly from Android `UsageStatsManager`.)*

**Hard constraints:**
- `focus_sessions`: `check (target_minutes between 5 and 720)` and `check (status in ('running','completed','cancelled'))`.
- Unique active session per user via partial unique index (`where status = 'running'`).
- `app_limit_rules`: `unique (user_id, package_name)`.
- `focus_groups`: invite code unique index + RLS ensuring only members read group messages/presence.
- All timestamps stored in UTC (`timestamptz`).

## 3. API & Repository Surface

Because ReClaim is **local-first**, `F01`–`F04` run purely against on-device Repositories (`Room` + Android system services). `F05` (Groups) and optional cloud backup expose Supabase REST/RPC endpoints.

### Local Repositories (`F01`–`F04`)

| Repository Method | What it does | Flow |
| --- | --- | --- |
| `ProfileRepo.setDailyGoal(minutes)` | Saves daily target (`3h` default) and updates Glance widget | F01 |
| `PermissionRepo.checkAll()` | Returns grant status for Usage Stats, Notifications, Overlay, Accessibility, Device Admin | F01, F04 |
| `UsageRepo.getTodaySummary()` | Queries `UsageStatsManager`, returns `total`, `productive`, `distracting`, top apps | F02 |
| `SessionRepo.startSession(targetMin, apps, ytMode, browserMode)` | Inserts `running` session, starts `FocusForegroundService` | F02 |
| `SessionRepo.stopSession(reason)` | Completes/cancels session, updates `streak_count`, stops service | F02 |
| `ScheduleRepo.upsert(schedule)` / `toggle(id, enabled)` | Saves rule & schedules/cancels `AlarmManager` exact alarm | F03 |
| `BlockRepo.upsertAppLimit(pkg, limitMin)` / `toggleRule(id, enabled)` | Updates daily quotas & Shorts/Reels/Website rules | F04 |
| `StrictModeRepo.update(config)` | Persists anti-bypass toggles; prompts Device Admin if uninstall protection enabled | F04 |

### Cloud Endpoints (`F05` — Groups & Optional Sync)

| Method & Path | What it does | Auth | Input | Output | Flow |
| --- | --- | --- | --- | --- | --- |
| `POST /rest/v1/focus_groups` | Create accountability group | User JWT | `{ name, icon_key, is_public }` | Group row + `invite_code` | F05 |
| `POST /rest/v1/rpc/join_group_by_code` | Join private/public group | User JWT | `{ invite_code }` | Membership row | F05 |
| `DELETE /rest/v1/focus_group_members` | Leave group | Member JWT | `group_id` | `204` | F05 |
| `GET /rest/v1/focus_groups?is_public=eq.true` | Browse suggested public groups | User JWT | pagination | Group list + live counts | F05 |
| `PATCH /rest/v1/user_profiles` | Sync goal/streak backup | Owner JWT | `{ daily_focus_goal_minutes, streak_count }` | Updated profile | F01 |

### Background Jobs & Receivers

- `FocusForegroundService`: 1-second timer tick + foreground app polling fallback when Accessibility is off.
- `FocusAccessibilityService`: Detects Shorts/Reels screens, split-screen, and floating-window launches of blocked packages; fires `BlockerOverlayActivity`.
- `ScheduleAlarmReceiver`: Triggered at exact `start_time` / `end_time` to auto-start/stop scheduled blocks.
- `BootCompletedReceiver`: Re-registers all enabled `focus_schedules` alarms after reboot or timezone change.
- `ReClaimDeviceAdminReceiver`: Prevents accidental uninstall while Strict Mode uninstall block is active.

## 4. The Parts That Bite

1. **Time zones & DST:** Store UTC instants for sessions; store `focus_schedules` as local wall-clock (`HH:mm` + `days_mask`) and recalculate next exact alarm on `ACTION_TIMEZONE_CHANGED` / `ACTION_TIME_CHANGED`.
2. **OEM battery killers (Xiaomi/Realme/Nothing/Samsung):** Show clear one-tap battery optimization exemption guidance inside the Permission Gate (`S04`).
3. **Accessibility fragility:** Shorts/Reels view IDs change when YouTube/Instagram updates; isolate selectors in a small config table (`shorts_selectors`) rather than hardcoding across services.
4. **UsageStatsManager quirks:** Midnight bucket rollover varies by OEM; compute today's window using `LocalDate.now().atStartOfDay(ZoneId.systemDefault())` and deduplicate overlapping intervals.
5. **Race condition on rapid stop/start:** Enforce single `running` session with DB constraint and mutex inside `FocusForegroundService`.
6. **Play Store policy compliance:** Prominent disclosure modal *before* requesting `AccessibilityService` or `PACKAGE_USAGE_STATS`.
7. **GDPR / account deletion:** One-tap "Delete local data & account" clearing Room DB and cascading `user_profiles` in Supabase.

## 5. Build Order (Thin Vertical Slice First)

1. **Milestone 1 — Vertical Slice (Core Loop, Local-First)**
   - Screens: `S01` Intro (with mascot placeholder), `S05` Goal stepper, `S07` Focus Home ring, `S11` App picker, Active Timer screen.
   - Tables: `user_profiles`, `focus_sessions`, `focus_session_apps`.
   - Outcome: User picks a goal (`3h`), taps **Start focus timer**, picks apps, runs a live foreground countdown, completes session, and watches the ring fill.
2. **Milestone 2 — Must-Haves (Blocking & Schedules)**
   - Screens: `S02` Notification prompt, `S04` Usage Permission gate, `S08` Schedules, `S09` Blocks (App Limits).
   - Tables: `focus_schedules`, `app_limit_rules`.
   - Services: `UsageRepo`, `ScheduleAlarmReceiver`, `BootCompletedReceiver`, basic `BlockerOverlayActivity`.
3. **Milestone 3 — Should-Haves & Strict Mode**
   - Screens: `S10` Strict Mode toggles, Website blocker, Notification silencing, Settings/Disclosure screens.
   - Tables: `block_rules`, `strict_mode_config`.
   - Services: `FocusAccessibilityService` (Shorts/Reels + split-screen/floating window), `ReClaimDeviceAdminReceiver`.
4. **Milestone 4 — Social & Polish**
   - Screens: `S03` Optional Google Sign-In, `S06` Focus Groups, Glance widgets, custom **ReClaim mascot**, dynamic streak launcher icons.
   - Tables: `focus_groups`, `focus_group_members` (Supabase sync + Realtime).
5. **Milestone 5 — Market Angle (`copycat-entrepreneur`) & Rebrand (`copycat-brand`)**
   - Zero dark-pattern countdown banners (`PRO` promo timer from `S04`/`S07` intentionally omitted or toned down), final palette/mascot swap, Play Store readiness.
