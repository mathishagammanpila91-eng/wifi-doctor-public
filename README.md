<div align="center">

<img src="docs/branding/wifi-doctor-banner.svg" alt="Wi-Fi Doctor" width="880"/>

<i>Understand your Wi-Fi. Find the weak spots. Take control of your home network.</i>

[![Android](https://img.shields.io/badge/Android-API%2030%2B-1489C8?logo=android&logoColor=white)](https://developer.android.com/about/versions/11)
[![Build](https://github.com/mathishagammanpila91-eng/wifi-doctor-public/actions/workflows/android-build.yml/badge.svg)](https://github.com/mathishagammanpila91-eng/wifi-doctor-public/actions)
[![Version](https://img.shields.io/badge/version-1.1%20test-167FC1)](https://github.com/mathishagammanpila91-eng/wifi-doctor-public/actions/runs/53174711448)
[![MIT](https://img.shields.io/badge/license-MIT-319D74)](LICENSES/MIT.txt)
[![Apache 2.0](https://img.shields.io/badge/license-Apache%202.0-319D74)](LICENSES/Apache-2.0.txt)
[![Local first](https://img.shields.io/badge/privacy-local--first-577F99)](#limitations-deliberately-honest)

[Download test APK](https://github.com/mathishagammanpila91-eng/wifi-doctor-public/actions/runs/53174711448) · [Getting started](#start-here) · [Verification](#verification) · [Licenses](#license)

</div>

---

Native Android app (API 30+, target API 36), signed for testing. Install on a personal S26 Ultra using normal Android installation prompts. The owner should verify the app permissions and keep Play Protect enabled. No phone/emulator was attached, so UI, biometrics, network measurement and Huawei router access are not physically verified.

## Start here
1. Connect to home Wi-Fi. Open app > Home > allow Wi-Fi readings if you want channel/room signal. Android requests location for scans; the app does not collect GPS coordinates.
2. In Router & settings, enter the advertised download speed if desired. The local address defaults to 192.168.1.1 (common default, configurable for your router); don't enter your password into chat or source.
3. Run a test near the router, then in the bedroom. Name each location. Use Rooms to save separate signal measurements.
4. Use History for comparisons and CSV/PDF/TXT export. Add the widget manually from Android home screen.
5. Optional daily sampling, disabled by default: bounded 2 MiB payload on unmetered Wi-Fi; approximate timing and subject to Android background restrictions.
6. Secure vault: enter credentials directly on the phone, stored in Android Keystore-protected encrypted preferences. Fresh biometric or device credential confirmation is needed to save/view/erase them. No credentials baked into the app.
7. Local device discovery is limited to advertised services; it is not an exhaustive connected-client list.

## Limitations, deliberately honest
- Speed estimates use bounded Cloudflare HTTPS transfers; latency and response variation are application-level, failure percentage is **not** ICMP packet loss. The gateway probe measures reachable TCP admin services, not ICMP. Loaded response is a single approximate sample, not a certified bufferbloat benchmark.
- Actual file transfers depend on server reachability and phone/network state. A changing network invalidates throughput, and tests are bound to the active network at test start. No raw or confidential router data is uploaded.
- Coverage cards are room measurements, not a scaled floor plan or continuous roaming heatmap. Channel scan data may be stale because Android throttles scans. Mesh recommendations are guidance; no mesh device is remotely configured.
- Nearby-device discovery shows only advertised services; complete router clients and unknown-device alerts require a verified authenticated firmware adapter.
- The HG8245H5 model and management address are recorded. The exact SLT firmware and its authenticated endpoints are unverified. In-app router writes (channel, password, guest network, reboot, device blocks, rollback) remain disabled. The external admin webpage is a separate browser flow, and its settings are outside the app's authentication enforcement. The vault does not auto-fill a local HTTP login. Never reset fibre credentials.
- No live automated router changes, external account required, ad, cloud AI, or subscription. Results stay on device; external speed and DNS endpoints are used only during initiated tests or explicit sampling.
- No formal production security audit. Test-only signing and build; maintain the same signing key for future updates.
## Verification
Core JVM checks (channel, signal, speed, jitter, plan ratio, data bounds, address guard, health and suitability) passed; resources, Java, DEX compiled, APK aligned, signing verified. Small public Cloudflare endpoint check returned exactly 1,024 bytes and an HTTP 200 upload response from the build computer. No device test or router access.

## GitHub Actions
The repository workflow compiles/tests/signs an APK on pushes to main and when manually dispatched. The workflow uses an ephemeral test signing key; CI APKs are for clean test installs and are not necessarily compatible as updates to earlier APKs. Do not upload or commit any signing keys or router credentials. The Actions artifact is attached to each successful run.

## License
Wi-Fi Doctor and its APK are available under **MIT OR Apache-2.0**, at your option. See [MIT](LICENSES/MIT.txt) and [Apache 2.0](LICENSES/Apache-2.0.txt). Both full license texts and the notice appear in the app under Router & settings → About & licenses.
