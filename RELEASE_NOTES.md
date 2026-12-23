# ReClaim v1.2.0 — Banking-Safe Security & Shorts Scroll Fix 🛡️

[![Download ReClaim v1.2.0 APK](https://img.shields.io/badge/Download-ReClaim%20v1.2.0%20APK-8CE06C?style=for-the-badge&logo=android&logoColor=0B1608)](https://raw.githubusercontent.com/ayushmanchakraborty254-create/Reclaim/main/releases/ReClaim.apk)

## What's New in v1.2.0
- **Banking-Safe OS Isolation:** Scoped `accessibility_service_config.xml` strictly with `android:packageNames` to distraction apps, browsers & launchers only — banking, UPI, and ticket-booking apps can **never** send screen events to ReClaim!
- **1-Tap `Banking-Safe Pause` Button:** Added directly inside **Blocks → Live Blocking Engine** (`disableSelf()`) so you can instantly pause Accessibility before opening ultra-strict banking or IRCTC apps!
- **Fixed YouTube Shorts `Focus Mode` Anti-Doomscroll Blocker:**
  - Replaced missing resource IDs with **real verified signals** from live YouTube UI dumps (`TYPE_VIEW_SCROLLED` directly on `reel_recycler` + real `@handle`/description fingerprinting!)
  - Added a 900ms settlement grace window so opening 1 deliberate Short plays cleanly, and the **instant you swipe up to the next Short**, ReClaim immediately blocks & exits!
- **Improved `For School/College` Channel Extraction:** Added `@handle` creator text fallback for newer YouTube watch screens.
