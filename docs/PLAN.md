# Wi-Fi Doctor Implementation Plan
> Native execution, local test-first, no subagents.
Goal: Build a signed Android test APK with genuine diagnostics and an original responsive GUI.
Architecture: android Activity screens, pure Core metric helpers, NetProbe for bounded active diagnostics, History shared local JSON, Android auth-backed Vault, periodic JobService, AppWidgetProvider. No external dependencies. SDK 36, min API 30.
Review focus: missing signal, no connection, failed test, stale scan, unsupported router firmware, credential cancellation, background metered data.
1. Write failing CoreTest for RSSI/channel mapping, latency variation, missing inputs, plan ratio, grade, private LAN router address and data cap. Compile/run, implement Core and re-run.
2. Implement NetProbe using measured bytes/elapsed, finite timeouts, external services only with test start or explicit scheduled opt-in; label proxy metrics and failures. Build after syntax verification.
3. Implement local history, room comparison, report export, UI and diagnostics, local NSD service discovery, scan permission handling.
4. Implement secure credential setup via Android Keystore plus system biometric/device credentials. Lock unknown firmware operations; explicit browser handoff. Implement opt-in JobScheduler unmetered periodic test and widget.
5. Compile resources, dex, align and sign APK; verify signature, package/perms, run pure tests again. Device lab test and actual local router validation unavailable; document limitations.
