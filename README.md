<div align="center">

<img src="docs/branding/wifi-doctor-banner.svg" alt="Wi-Fi Doctor" width="880"/>

<i>Understand your Wi-Fi. Find the weak spots. Take control of your home network.</i>

[![Android](https://img.shields.io/badge/Android-API%2030%2B-033236?logo=android&logoColor=white)](https://developer.android.com/about/versions/11)
[![Build](https://github.com/mathishagammanpila91-eng/wifi-doctor-public/actions/workflows/android-build.yml/badge.svg)](https://github.com/mathishagammanpila91-eng/wifi-doctor-public/actions)
[![Version](https://img.shields.io/badge/version-1.3-033236)](https://github.com/mathishagammanpila91-eng/wifi-doctor-public/actions/workflows/android-build.yml)
[![MIT](https://img.shields.io/badge/license-MIT-319D74)](LICENSES/MIT.txt)
[![Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-319D74)](LICENSES/Apache-2.0.txt)
[![Local first](https://img.shields.io/badge/privacy-local--first-4E6662)](#limitations-deliberately-honest)

[Download test APK](https://github.com/mathishagammanpila91-eng/wifi-doctor-public/actions/workflows/android-build.yml) · [Getting started](#start-here) · [Verification](#verification) · [Licenses](#license)

</div>

---

Native Android app (API 30+, target API 36). An owner-signed 1.3 APK and separately signed CI test APKs are distinct distributions. Install on a personal S26 Ultra using normal Android installation prompts. The owner should verify the app permissions and keep Play Protect enabled. No phone/emulator was attached, so UI, biometrics, network measurement and Huawei router access are not physically verified.

## Version 1.3: Mint and teal redesign, measurement fixes and advanced diagnostics
- **Appearance:** soft mint gradient, rounded white cards, deep teal #033236 accents, matching pill tab bar and app icon. All six feature areas remain.
- **Speed:** matching mint/teal UI, visible Start button, elapsed-time and failure feedback. Download rejects unstable short samples; upload counts only completed server-acknowledged chunks, rejecting impossible rates. No arbitrary plan-speed cap.
- **Router:** actual current Wi-Fi configuration and biometric-gated router admin handoff appear first; topology and telemetry below. Direct writes remain disabled until real firmware verified.
- **Home:** opt-in automated fault detection, approximately every 30 minutes on the selected unmetered Wi-Fi. Three tiny HTTPS requests, no payload speed test. Repeated failures or significant sustained latency deterioration trigger a deduplicated local notification. Android may delay or skip checks when asleep, disconnected or when SSID access is restricted; never claims continuous uptime.
- **Diagnostics:** [manual multi-device comparison](docs/multi-device.md) of contemporaneous measured results. No new PC/Windows monitor, account or background companion is necessary. The existing optional LAN test server is unchanged.
- **Rooms:** mesh/Ethernet scenario investment calculator based on actual room baseline and explicitly user-entered costs and hypothetical speeds. Not a coverage guarantee.
- **History:** paired, comparable before/after repair records, transparent median observed changes, with number of comparisons. Not a causal guarantee.
- **Router:** read-only IGD WAN/link status and uptime, only when supported. Actual private Wi-Fi gateway is verified in code; no credentials, redirects, writes or port forwarding. Unencrypted read-only UPnP is narrowly allowed for the known default gateway 192.168.1.1, with cleartext blocked for all other hosts. User can paste labelled optical/firmware/connected-count fields locally. Authenticated Huawei optical levels and true client inventory still need a verified SLT firmware adapter.

## Version 1.2: Advanced diagnostics
- Dedicated light Wi-Fi Doctor speed-test dashboard with live measured dial, download/upload, idle and loaded HTTPS response, jitter and service suitability. The speed-test interface is original Wi-Fi Doctor branding, ad-free.
- Interactive multi-floor layout with user-drawn rooms, measured signal points, explicitly labelled approximate interpolation and mesh placement advice.
- [LAN companion and measured path analyser](docs/lan-test.md): compare phone-to-PC throughput on your trusted home LAN, independent of ISP; no invented traceroute hops.
- Foreground two-minute network timeline, observed AP changes, HTTPS response samples; Wi-Fi 6 / 7 negotiated standard and MLO information on supported hardware.
- Router topology and drag-to-rotate schematic 3D router; advertised network services only, not an authenticated device inventory.
- Read-only security audit and **manual** optical RX/TX, uptime, error and firmware readings while the Huawei SLT firmware adapter remains unverified.
- Smart diagnosis, sample-based reliability trends, service-specific estimates, guided before/after repair and redacted ISP complaint export.

## Start here
1. Connect to home Wi-Fi. Open app > Home > allow Wi-Fi readings if you want channel/room signal. Android requests location for scans; the app does not collect GPS coordinates.
2. In Router & settings, enter the advertised download speed if desired. The local address defaults to 192.168.1.1 (common default, configurable for your router); don't enter your password into chat or source.
3. Open Speed for the new gauge. Run a test near the router, then in the bedroom; label each location. Rooms lets you save measurements and draw a floor plan. Diagnostics includes LAN and path checks, smart diagnosis, service tests and the foreground timeline.
4. Use History for comparisons and CSV/PDF/TXT export. Add the widget manually from Android home screen.
5. Optional daily sampling, disabled by default: bounded 2 MiB payload on unmetered Wi-Fi; approximate timing and subject to Android background restrictions.
6. Secure vault: enter credentials directly on the phone, stored in Android Keystore-protected encrypted preferences. Fresh biometric or device credential confirmation is needed to save/view/erase them. No credentials baked into the app.
7. Local device discovery is limited to advertised services; it is not an exhaustive connected-client list.

## Limitations, deliberately honest
- Speed estimates use bounded Cloudflare HTTPS transfers; latency and response variation are application-level, failure percentage is **not** ICMP packet loss. The gateway probe measures reachable TCP admin services, not ICMP. Loaded download and upload response are approximate HTTPS samples only shown when the probe overlaps the transfer, not a certified bufferbloat benchmark.
- Actual file transfers depend on server reachability and phone/network state. A changing network invalidates throughput, and tests are bound to the active network at test start. No raw or confidential router data is uploaded.
- Floor plan is manually sketched, not a scaled architectural drawing. Signal estimates between measured points are explicitly marked; the foreground observation does not provide continuous roaming coverage. Channel scan data may be stale because Android throttles scans. Mesh recommendations are guidance; no mesh device is remotely configured.
- Nearby-device discovery shows only advertised services; complete router clients and unknown-device alerts require a verified authenticated firmware adapter.
- The HG8245H5 model and management address are recorded. The exact SLT firmware and its authenticated endpoints are unverified. In-app router writes (channel, password, guest network, reboot, device blocks, rollback) remain disabled. The external admin webpage is a separate browser flow, and its settings are outside the app's authentication enforcement. The vault does not auto-fill a local HTTP login. Never reset fibre credentials.
- No live automated router changes, external account required, ad, cloud AI, or subscription. Results stay on device; external speed and DNS endpoints are used only during initiated tests or explicit sampling.
- No formal production security audit. Maintain the same owner signing key for future updates; CI test APKs use a different key.
## Verification
Core, advanced diagnostic, LAN, gauge, fault trend, multi-device, router parser/security, upgrade/repair and throughput JVM checks plus Python LAN, accessibility-colour and signing-gate checks passed. The resources, Java and DEX compiled; APK alignment and cryptographic signature were verified. The owner requested no emulator run for this build. Device UI, measured throughput, biometric prompts and Huawei firmware interoperability still require real device validation.

## GitHub Actions
The repository workflow compiles/tests/signs an APK on pushes to main and when manually dispatched. The workflow uses an ephemeral test signing key; CI APKs are for clean test installs and are not necessarily compatible as updates to earlier APKs. Do not upload or commit any signing keys or router credentials. The Actions artifact is attached to each successful run.

### Owner release signing and recovery
For a release, supply an existing password-protected PKCS#12 key, its password in a separate protected local file, and the alias. The script refuses release signing if the key or password file is missing, rather than generating a different key. Never place either file in this repository or a public artifact.

```sh
RELEASE_SIGNING=1 \
SIGNING_KEYSTORE=/private/path/release-key.p12 \
SIGNING_PASSWORD_FILE=/private/path/recovery.txt \
SIGNING_KEY_ALIAS=wifi-doctor-release bash build.sh
```

Keep the encrypted signing key and password in separate secure backups; verify recovery and the public certificate SHA-256 before signing a new APK. Use version codes above the installed release. If coming from an earlier, differently signed build, Android requires a one-time uninstall and fresh install. Export CSV/PDF/TXT history from the old app first, record the settings and retain the old APK; exports are archival, not automatically imported, and saved credentials and local settings must be re-entered. Do not remove the old app until its exports are saved.

## License
Wi-Fi Doctor and its APK are available under **MIT OR Apache-2.0**, at your option. See [MIT](LICENSES/MIT.txt) and [Apache 2.0](LICENSES/Apache-2.0.txt). Both full license texts and the notice appear in the app under Router & settings → About & licenses.
