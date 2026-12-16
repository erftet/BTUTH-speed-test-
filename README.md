# SpeedTest Liquid Glass – BTUTH Edition

**Developer:** BTUTH  
**Telegram:** [@BTUTH](https://t.me/BTUTH)  
**Copyright:** © 2026 BTUTH. All Rights Reserved.

---

## Overview

**SpeedTest Liquid Glass** is a real-time Android internet speed test and network diagnostics application built in **Kotlin** and **Jetpack Compose (Material 3)** with a multi-layered **Liquid Glass** aesthetic inspired by iOS 27.

All throughput, latency, jitter, packet loss, DNS response, server verification, and Android network telemetry measurements are real—no simulated numbers or placeholder results are used.

---

## Real Speed Test Architecture

### 1. Speed Test Servers
- **Cloudflare Speed Edge (`speed.cloudflare.com`)**
  - Ping / Latency probes: `https://speed.cloudflare.com/__down?bytes=0`
  - Multi-stream Download: `https://speed.cloudflare.com/__down?bytes=...`
  - Multi-stream Upload: `https://speed.cloudflare.com/__up`
- **LibreSpeed Public & Private Servers**
  - Automatic discovery from `https://librespeed.org/backend-servers/servers.php`
  - Supports `garbage.php` (Download) and `empty.php` (Ping & Upload)
  - Supports adding custom/private LibreSpeed or custom HTTP endpoint servers in the **Servers** tab, saved locally in Room Database.
- **Strict Server Verification & Failover**
  - Every server starts `Unverified` and is only marked `Available` after passing real HTTP RTT probes (`ServerVerifier`).
  - If an active server fails mid-run, the engine automatically fails over to the next verified `Available` server.
  - Official Ookla server networks are not claimed without a licensed SDK integration.

### 2. Independent 1.1.1.1 DNS Response Time
- Uses Cloudflare DNS-over-HTTPS (`https://1.1.1.1/dns-query?name=cloudflare.com&type=A` with `Accept: application/dns-json`).
- Explicitly separated from Download/Upload bandwidth measurements—`1.1.1.1` is never treated as a throughput speed server.

### 3. Measurement Engine (`SpeedTestEngine`)
- **Idle Latency, Jitter & Packet Loss:** Sequential RTT probes measuring average latency, mean consecutive delta jitter, and probe failure loss percentage.
- **Download & Upload Throughput:** Multi-connection OkHttp streaming over `Dispatchers.IO`, discarding TCP slow-start warmup and sampling real byte counts against `System.nanoTime()`.
- **Loaded Latency (DL & UL):** Concurrent latency probes executed while download/upload streams are actively saturating the link.

### 4. Local Storage, Privacy & Telemetry
- **Room Database:** Stores test history and user-added custom servers strictly on-device.
- **DataStore Preferences:** Stores UI language (English / العربية), speed units (`Mbps` / `MB/s`), theme mode, accent palette, gauge style, animations/glass toggles, and privacy options.
- **Android Connectivity APIs:** Reads real `ConnectivityManager`, `NetworkCapabilities`, `LinkProperties`, and `WifiInfo` (respecting Android permissions).
- **Exports:** Share test results as CSV, JSON, or a rendered Liquid Glass PNG summary card via `FileProvider`.

---

## Building the Project

1. Open the root directory in **Android Studio** (or build via Gradle CLI).
2. Ensure JDK 11+ and Android SDK 36 are installed (`ANDROID_SDK_ROOT` configured; do not create `local.properties` in containerized builds).
3. Build debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
4. Run unit & Robolectric tests:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
5. Output APK location:
   `app/build/outputs/apk/debug/app-debug.apk`
