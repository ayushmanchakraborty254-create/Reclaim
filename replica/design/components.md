# ReClaim Component Specs

> Derived from `replica/recon.md` (`S01`–`S11`) and `replica/design/tokens.json`.
> Icons: **Lucide** (MIT). Mascot artwork: deferred to **`ReClaimMascotSlot(mood)`**.

## PillButton
- **variants:** `primary` (white pill, dark text), `secondary` (dark elevated pill, white text), `accent` (lime pill, dark text), `ghost` (transparent, muted text)
- **sizes:** `sm` 36dp (`Join`, `Add`, `Help`), `md` 44dp (`Allow`), `lg` 56dp (`Get Started`, `Save`, `Continue`, `Create Schedule`)
- **states:** default, pressed (scale `0.98`), focus-visible (2dp `accent` ring), disabled (`40%` opacity), loading (inline spinner keeping label for screen readers)
- **tokens:** `cta-bg` / `cta-text` (primary), `radius-pill`, `label`/`body` bold
- **a11y:** min 48×48dp touch target, clear `contentDescription`, high contrast verified
- **used on:** `S01`, `S03`, `S04`, `S05`, `S06`, `S08`, `S09`, `S11`

## SplitFloatingNavBar
- **layout:** Left pill (`Focus`, `Schedule`, `Groups`) + 8dp gap + detached right pill (`Blocks`), anchored 16dp above system nav bar
- **states:** active (icon + label in `accent`), inactive (`text` / `text-muted`), pressed ripple
- **tokens:** `surface-pill`, `border` hairline, `radius-pill`, `caption`
- **a11y:** `Role.Tab`, `selected` semantics, 48dp minimum height per item
- **used on:** `S06`, `S07`, `S08`, `S09`, `S10`

## FocusProgressRing
- **purpose:** Circular hero goal progress gauge (`0m` / `Focus goal 3h`) with optional start handle indicator
- **sizes:** 220dp outer diameter, 22dp stroke track
- **states:** empty (`0m`), in-progress (`arc sweep` in `accent`), goal-reached (full ring + subtle glow), running timer (live countdown center)
- **tokens:** `usage-track`, `accent`, `text` (`display` tabular numerals), `text-muted` (`label`)
- **a11y:** `progressBarRangeInfo` announcement + combined label *"0 minutes of 3 hour focus goal"*
- **used on:** `S07`

## SegmentedUsageBar
- **purpose:** Horizontal Screen Time summary card with `productive` (green) + `distracting` (orange) + remaining track
- **states:** loading skeleton, no-permission prompt (`Enable usage access`), filled
- **tokens:** `surface`, `usage-productive`, `usage-distracting`, `usage-track`, `radius-pill`
- **a11y:** semantic summary string (*"Screen time 3 hours 12 minutes"*)
- **used on:** `S07`

## StartTimerBar
- **purpose:** Full-width floating white pill with `"Start focus timer"` label on left and circular glowing lime play button on right
- **states:** idle, pressed, active-session (`"Focusing · 24:10"` with pause/stop icon)
- **tokens:** `cta-bg`, `cta-text`, `accent`, `on-accent`, `radius-pill`
- **a11y:** single clickable action container with clear state description
- **used on:** `S07`

## SectionCard & DashedSuggestionCard
- **variants:** `solid` (`surface` + hairline `border`), `dashed` (`bg` + dashed `border-dashed` for empty groups & suggested limits)
- **optional slots:** leading icon/avatar, title + subtitle, trailing `PillButton` / `Switch` / `Chevron`
- **tokens:** `surface`, `border`, `border-dashed`, `radius-md`
- **used on:** `S06`, `S07`, `S08`, `S09`, `S10`

## ProBadge
- **purpose:** Compact pill badge highlighting gated features (used sparingly, zero dark-pattern spam)
- **tokens:** `pro-bg`, `pro-text`, `radius-pill`, `caption` bold
- **used on:** `S07`, `S09`, `S10`, `S11`

## ToggleSwitch
- **states:** off (`surface-elevated` track, muted thumb), on (`accent` track, dark thumb), disabled, locked (`PRO` sheet trigger)
- **a11y:** `Role.Switch`, `stateDescription` ("On" / "Off")
- **used on:** `S08`, `S10`, `S11`

## AppPickerSheet & ModeRadioGroup
- **parts:** drag handle, search input (`Search apps`), horizontal removable selected-app icon chip strip (`×`), collapsible category headers (`Special Apps`, `Distracting`), 3-way radio rows (`Block completely`, `Allow completely`, `Study Mode [PRO]`), sticky bottom white `Continue` pill
- **states:** empty search result, pre-selected apps, scrolling list, modal dismiss
- **tokens:** `surface-elevated`, `border-input`, `accent`, `radius-lg`
- **a11y:** `Role.RadioButton` grouped semantically per app
- **used on:** `S11`

## HourStepper
- **purpose:** Large centered numeric stepper (`[ − ]  3h  [ + ]`) for daily focus goal
- **states:** min bound (`−` disabled at `1h`), max bound (`+` disabled at `12h`), normal
- **tokens:** `surface-elevated` circular buttons, `text` `display` tabular numeral
- **a11y:** `contentDescription` *"Decrease focus goal"* / *"Increase focus goal"*
- **used on:** `S05`

## ReClaimMascotSlot (Placeholder)
- **purpose:** Clean layout reservation for the custom ReClaim mascot we will design later
- **props:** `mood` (`idle`, `focus`, `cheer`, `encourage`, `sleep`), `sizeDp`
- **temporary visual:** Minimal monochrome geometric hourglass/shield placeholder in `accent-muted` so onboarding & permission screens layout cleanly until the final mascot art arrives
- **used on:** `S01`, `S04` (and future streak states)
