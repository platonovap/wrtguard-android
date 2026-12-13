<img src="assets/logo.png" alt="Логотип WrtGuard" width="220">

# WrtGuard Android

[Русская версия (README_RU.md)](README_RU.md)

> **Install:** download the latest APK from [GitHub Releases](https://github.com/platonovap/wrtguard-android/releases/latest). The release APK is named [`app-release.apk`](https://github.com/platonovap/wrtguard-android/releases/download/v1.0.4/app-release.apk).

WrtGuard Android is the official Android client for managing **WrtGuard parental controls** on OpenWrt 24/25 routers. It works with the WrtGuard server-side application installed on the router: [platonovap/wrtguard](https://github.com/platonovap/wrtguard). The router applies the policies; this app provides a mobile interface for configuring and monitoring them.

The phone or tablet must be able to reach the router's WrtGuard API. The default router address is `192.168.1.1`. The app supports Android 8.0 (API 26) and later.

## What you can do

### Connect to one or more routers

- Create router profiles with a name, address, port, and HTTP or HTTPS connection.
- Authenticate with an OpenWrt `rpcd` username and password or a static WrtGuard API token. Login sessions are refreshed automatically.
- Test the connection before saving the profile. Switch between saved routers from the dashboard.
- Save profiles securely with Android Keystore-backed encrypted storage and reconnect on later launches without entering credentials again.
- For HTTPS routers with a self-signed certificate, explicitly approve the certificate in the app. Its SHA-256 fingerprint is shown for verification.

### Monitor the home network

The dashboard lists devices discovered by WrtGuard and shows their names and network identifiers, online state, current rule status, and daily time-limit progress. Status indicators distinguish active rules, blocked access, schedule blocks, reached limits, bonus time, paused rules, and emergency blocks. Search and refresh controls help find a device and see current router data; an offline banner offers a retry action.

Use the device cards for common actions without opening the rule editor:

- Enable or disable a device's rule.
- Grant a quick `+30 min` or `+1 hour` extension, or choose a custom bonus from 1 to 1440 minutes.
- Pause or resume a rule.
- Apply an emergency block.

Automatic dashboard refresh can be turned off or set to 15, 30, or 60 seconds.

### Create rules, schedules, presets, and groups

The rule editor supports selecting targets by hostname, MAC address, IP address, or device group. A rule can be enabled or disabled and can control access using:

- **Full internet block** or **category presets**.
- **Domains and URLs**, normalized by the client before submission.
- **Regular expressions**, checked for syntax and unsafe patterns before submission.
- **IP addresses/CIDR ranges and ports**.

Rules can include schedules for selected days and time ranges, including overnight ranges, plus a daily usage limit. Per-rule anti-bypass options include blocking DNS-over-HTTPS (DoH), DNS-over-TLS (DoT), and choosing a QUIC policy. The app validates entries such as domains, MAC/IP addresses, ports, overlapping schedules, and regular expressions before sending changes to the router.

Use built-in WrtGuard presets for common scenarios, or manage custom presets and device groups to reuse configurations. Preset availability depends on the presets provided by the router.

### Review usage statistics

Explore recorded usage for today, yesterday, the last seven days, all available history, or a custom date range. Filter by device and search by service. Summary cards show total time and visual time distributions by service and device, followed by a detailed activity log.

The statistics screen can request that buffered statistics be flushed, or clear records for a selected device, records older than a chosen number of days, or all records. Clearing can optionally reset daily quotas.

### Configure WrtGuard and app preferences

From Settings, manage router profiles and review router details, including WrtGuard/OpenWrt versions and environment checks for `fw4`, `dnsmasq nftset`, and detected `forkop` compatibility. The remote settings editor exposes global WrtGuard enablement, DNS interception, DoH/DoT blocking, `forkop` compatibility, statistics storage limits, and logging level/rotation. Router logs can be viewed, filtered, and cleared.

App preferences include:

- Language: follow the system, Russian, or English.
- Theme: system, light, or dark.
- Dashboard auto-refresh interval.

The app can initiate a WrtGuard update on the router using a direct GitHub source, a configurable mirror, or a configured HTTP/SOCKS5 proxy. It can also check for Android app releases.

## Connection and security notes

The Android app is a client for the router-side WrtGuard service; installing the APK alone does not install or activate parental controls. Install and configure the server component on a supported OpenWrt router first, then connect the app to that router.

HTTPS is recommended, especially when connecting over an untrusted network. HTTP does not encrypt credentials or API traffic. Only approve a self-signed certificate when you trust the router and have checked its displayed fingerprint.

## Build and test

```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Minimum SDK: Android 8.0 (API 26). Target SDK: API 36.

## Technology

- Kotlin, Jetpack Compose, Material 3, adaptive navigation and device grids, and edge-to-edge layouts.
- Clean Architecture / MVVM with `StateFlow`.
- Retrofit, OkHttp, and Kotlinx Serialization.
- AndroidX Security Crypto with Android Keystore-backed encrypted profile storage.
- R8 code shrinking and resource shrinking for release builds.

## CI and releases

Pushes to `main` and pull requests run Android CI. Pushing a `v*` tag runs a separate release workflow, which runs the same tests and build before publishing the APK to GitHub Releases; the tagged commit must contain both workflows. To publish manually, open **Actions → Android Release → Run workflow** and enter an existing `v*` tag. The workflow builds the tagged commit and checks that the tag has not moved before publication.

## License

This project is licensed under the MIT License. See [LICENSE](LICENSE) for details.
