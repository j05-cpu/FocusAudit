# FocusAudit

A **100% offline**, native Android productivity & anti-doomscrolling app built in **Kotlin + Jetpack Compose + Material 3 (Dark Theme) + Room Database**.

FocusAudit tracks real foreground app usage in the background, interrupts mindless scrolling (Instagram Reels, YouTube Shorts, games) with a smart **"Kispe & Kyun?"** floating dialog, logs manual **Offline Kaam**, and delivers an honest **Daily Night Reality Report at 9:30 PM**.

## Key Features

1. **Onboarding & Permissions Setup (`OnboardingScreen`)**
   - Step-by-step live-checked setup cards for:
     - **Usage Access** (`PACKAGE_USAGE_STATS` → `Settings.ACTION_USAGE_ACCESS_SETTINGS`)
     - **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW` → `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`)
     - **Post Notifications** (`POST_NOTIFICATIONS` on Android 13+)
     - **Battery Optimization Exemption** (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) with Vivo / Funtouch OS background power & autostart guidance.

2. **Real-Time Background Usage & Category Engine**
   - Foreground service [`UsageMonitorService`](app/src/main/java/com/focusaudit/app/service/UsageMonitorService.kt) using `foregroundServiceType="specialUse"` with a persistent minimal notification displaying live **Kaam vs. Timepass**.
   - Polls `UsageStatsManager.queryEvents()` every **5 seconds** (screen-on aware, midnight rollover safe).
   - Smart default classification for Indian/Android apps (Chrome, Termux, GitHub, Antigravity, Notes → **Work**; Instagram, YouTube, Facebook, Snapchat, BGMI, Free Fire → **Timepass**; Phone, Settings, UPI → **Neutral**), plus a searchable **App Categories** editor.
   - Manual **Offline Kaam Timer** on the dashboard with quick tags (*Field/Delivery Work*, *Study/Reading*, *Planning*, *Other*) and quick reason tagging for Work sessions.

3. **Smart "Kispe & Kyun" Interruption Overlay (`OverlayManager`)**
   - Triggers a floating `WindowManager` overlay after **5 / 10 / 15 minutes** (default 10m) of continuous Timepass usage:
     > *"10 mins of Timepass on [App Name]! Yeh kyun kar rahe ho?"*
   - 1-tap reason chips: **Bore ho raha hoon**, **Thak gaya hoon / Stress**, **Aadat se khul gaya**, or **Kaam ki research hai** (reclassifies that session as **Work**).
   - **Stop & Close App** button sends the user straight back to the Home screen.
   - Safe notification fallback when overlay permission is not enabled.

4. **Daily Night Reality Report (9:30 PM)**
   - Scheduled via `AlarmManager` exact alarms + `WorkManager` periodic fallback.
   - Notification title: *"Aaj ka Hisab Taiyar Hai — Dekho kitna kaam aur kitna timepass kiya"*.
   - Report includes **Total Kaam vs. Total Timepass**, **Productivity Score (%)** with Hinglish verdict, **Kispe & Kyun Breakdown**, **7-Day Streak & History**, and **1-Tap Copy / Share Report** for WhatsApp/Notes.

5. **100% Offline & GitHub Actions Build**
   - Zero internet permission, zero backend, zero API keys — everything stored locally in **Room**.
   - `compileSdk 35`, `minSdk 26`, Java 17, Gradle Kotlin DSL.
   - Push to GitHub to automatically build and download `app-debug.apk` from `.github/workflows/build-apk.yml`.

## Build Locally

```bash
./gradlew assembleDebug
```

Output APK:
```
app/build/outputs/apk/debug/app-debug.apk
```
