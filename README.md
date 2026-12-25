# FocusAudit

A **privacy-first, offline-first** native Android productivity & anti-doomscrolling app built in **Kotlin + Jetpack Compose + Material 3 (Dark Theme) + Room Database** — with **zero third-party trackers and zero added external SDKs**.

FocusAudit classifies **Kaam vs. Timepass** by **actual activity context** (domain, page/window title, Pinterest board keywords, notification/clipboard/share hints) instead of only the open app package name, supports **one-tap mid-session flipping**, and queues **9:30 PM Night Reality Reports** locally with optional automatic webhook sync when online.

## Key Features

1. **Context-Aware Rule Engine (Browsers & Mixed Apps)**
   - Chrome, Firefox, Edge, Brave, Pinterest, YouTube, Reddit, and X are **never locked** into a static Kaam/Neutral bucket — they default to **Unclassified / Review** until rules or manual overrides match the live context.
   - Pre-seeded + user-editable **domain & keyword allowlists/blocklists** (`ContextRuleEntity` in Room):
     - Kaam domains (`github.com`, `stackoverflow.com`, `developer.android.com`, `figma.com`, `notion.so`, `docs.google.com`, etc.)
     - Timepass domains (`instagram.com`, `netflix.com`, `hotstar.com`, `x.com`, `cricbuzz.com`, etc.)
     - Mixed Pinterest/YouTube keywords (e.g., *wireframe / ui design / moodboard / tutorial* → **Kaam** vs. *meme / shorts / funny / vlog* → **Timepass**).
   - Optional signal collectors (all opt-in, zero external libraries):
     - **Accessibility Context Reader** (`ContextAccessibilityService`) — reads only browser URL-bar domains and safe non-password titles (throttled every 1.5s).
     - **Notification Topic Hints** (`ContextNotificationListenerService`) — extracts safe domain/topic keywords in memory and discards raw message bodies.
     - **Share Intent Target** (`ShareContextActivity`) — share any Chrome/Pinterest link directly to FocusAudit to classify and save as a rule.
     - **User-Triggered Clipboard Tag Check** — reads clipboard only on tap, never silently in background.

2. **Fast Manual Override & Mid-Session Flip**
   - One-tap actions directly on the persistent **"FocusAudit"** notification and on the Home dashboard:
     - **Mark Kaam** — closes the current segment at `now` (preserving prior minutes) and opens a fresh Kaam segment.
     - **Timepass** — splits cleanly into a Timepass segment without losing earlier Kaam minutes.
     - **Flip Last** — toggles the most recent block between Kaam ↔ Timepass.

3. **Offline-First Room Storage + End-of-Day Report Queue**
   - Room Database v2 (`Migration(1, 2)`) stores every event segment with `startTimeMs`, `endTimeMs`, `packageName`, `contextTag`, `category`, `confidence`, and `signalSource`.
   - Daily **9:30 PM Night Reality Report** breaks down **Kaam**, **Timepass**, **Unclassified / Review**, and **Top Domains & Contexts** with match confidence.
   - Reports are always exported locally to JSON/TXT and queued in `pending_reports`. If you configure an optional **Webhook URL** in Settings, `ReportSyncWorker` (`WorkManager` + `NetworkType.CONNECTED` + built-in `HttpURLConnection`) delivers queued reports automatically when connectivity returns.

4. **Privacy & Battery Guardrails**
   - [`ContextSanitizer`](app/src/main/java/com/focusaudit/app/util/ContextSanitizer.kt) strips URL paths/query params/tokens and blocks password fields, OTPs, emails, and numeric secrets.
   - Monitoring pauses automatically when the screen is off; Accessibility tree scanning is throttled and restricted to mixed/browser apps.
   - `INTERNET` and `ACCESS_NETWORK_STATE` are used **only** when a user explicitly configures a webhook URL for queued report delivery.

5. **Redesigned Adaptive App Icon**
   - Luminous emerald-to-cyan focus aperture ring paired with a warm coral-amber awareness arc, dark-glass core, precision audit checkmark, spark accent, and Android 13+ monochrome themed icon layer.

## Build Locally

```bash
./gradlew assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`
