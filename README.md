# WrtGuard Android

[Русская версия (README_RU.md)](README_RU.md)

Official Android remote-control client for **WrtGuard** parental control on **OpenWrt 24/25** routers (`https://github.com/platonovap/wrtguard`).

## Features

- **Secure Router Connection (`192.168.1.1` by default):**
  - Supports HTTP & HTTPS (including explicit user-confirmed trust & SHA-256 pinning for self-signed router certificates).
  - Supports OpenWrt `rpcd` login/password authentication (automatic transparent session refresh) and static API tokens.
  - Multi-router profiles ("Home", "Dacha", etc.) encrypted at rest via Android Keystore & `EncryptedSharedPreferences`.
  - Auto-connects on subsequent launches without re-entering credentials.
- **Dashboard:**
  - Discovered LAN devices with online/offline status, rule status badges (`Active`, `Blocked`, `Schedule block`, `Limit reached`, `Bonus +XX min`, `Paused`, `Emergency block`), and daily quota progress bars.
  - Quick 1-tap actions directly on device cards: toggle rule, `+30m`, `+1h`, custom bonus time (`1–1440m`), pause/resume, and emergency block.
  - Pull-to-refresh, configurable auto-refresh polling, and offline retry banner.
- **Rules, Presets & Groups:**
  - Full rule builder: device selection by hostname/MAC/IP/group, rule types (`All Internet`, `Preset`, `Domains & URLs`, `Regex`, `IP/CIDR & Ports`), schedules with day-of-week & time pickers (including overnight ranges and overlap checks), daily time limits, and DoH/DoT/QUIC anti-bypass controls.
  - Client-side validation matching OpenWrt backend rules (URL-to-domain normalization, ReDoS protection, MAC/IP/port/schedule checks).
  - 1-tap scenario presets (`tpl_entertainment_2h`, `tpl_internet_3h`, `tpl_school_mode`, `tpl_entertainment_block`) and custom preset/group management.
- **Statistics:**
  - Filter by date (`Today`, `Yesterday`, `7 days`, `All`, custom date range), device, and service.
  - Visual distribution bars by service and device + detailed activity log.
  - Clear statistics by device, older than N days, or all (with optional daily quota reset).
- **Settings & Updates:**
  - Live UI language switch (`System` / `Русский` / `English`), theme (`System` / `Light` / `Dark`).
  - Remote WrtGuard settings editor and router environment diagnostics (`fw4`, `dnsmasq nftset`, `forkop` compatibility).
  - One-tap WrtGuard update on the router (Direct GitHub, `https://gh-proxy.com/https://github.com` mirror, or HTTP/SOCKS5 proxy) and Android app release checks.

## Tech Stack

- Kotlin, Jetpack Compose, Material 3 (Adaptive `NavigationBar` / `NavigationRail` + `LazyVerticalGrid`), Edge-to-Edge
- Clean Architecture / MVVM (`StateFlow`)
- Retrofit + OkHttp + Kotlinx Serialization
- AndroidX Security Crypto (`EncryptedSharedPreferences` + Android Keystore)
- R8 / ProGuard shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`)

## Build & Test

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Minimum SDK: Android 8.0 (API 26). Target SDK: API 36.

## CI and releases

Pushes to `main` and pull requests run Android CI. Pushing a `v*` tag runs a separate release workflow, which runs the same tests and build before publishing the APK to GitHub Releases; the tagged commit must contain both workflows. To publish manually, open **Actions → Android Release → Run workflow** and enter an existing `v*` tag. The workflow builds the tagged commit and checks that the tag has not moved before publication.
