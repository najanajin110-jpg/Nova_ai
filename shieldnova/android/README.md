# ShieldNova Android

This is the first native Android client for the ShieldNova service.

## Included
- Persian RTL dashboard and navigation
- Local installed-app permission review using Android PackageManager
- Offline URL warning heuristics
- Single-device license activation against the existing Cloudflare Worker API

## Build
Open this `android` folder in Android Studio (JDK 17, Android SDK 35), allow Gradle sync, then run the `app` configuration on an Android device or emulator.

## Important limitations
- The installed-app scan is a **heuristic permission review**, not malware signature detection. Sensitive permissions can be legitimate; results are not proof of infection.
- The URL checker is an offline heuristic only. It does not query a live phishing or malware reputation feed and cannot certify a site as safe.
- No real-time protection, file-content scanning, quarantine, or background monitoring is implemented yet.
- Google Play policy requires the developer to justify the `QUERY_ALL_PACKAGES` permission for a core security/antivirus use case. Store approval is not guaranteed.
- Before production, restrict API CORS to the actual app/web origins, add API rate limits and stronger admin authentication, and perform security testing.
- No admin token or other secret is included in the Android client.

The app deliberately avoids claiming that heuristic findings are confirmed malware.


## Version 0.4.0 — TurboJet Security Center
- Adds a TurboJet screen with quick, deep, and full permission-review modes.
- Adds local suspicious-message and phishing-pattern triage; message content is analyzed on-device and is not uploaded.
- Adds opt-in, foreground-screen-only monitoring of Android package install and removal broadcasts.
- These features are heuristic triage only. They do not constitute malware signature detection, SMS interception, network-wide filtering, or continuous background protection.
- Real-time threat reputation, a vetted malware scanning engine, and persistent monitoring require separately secured threat-intelligence services, platform-compliant permissions, and further testing.

## Version 0.3.0 additions
- Dashboard version label matches the Android package version.
- APK inspection stops reading files larger than 200 MB to limit accidental storage and processing load.
- APK inspection report displays readable line breaks.

## Earlier additions
- Select an APK from device storage using Android's document picker.
- Compute SHA-256 and display package name and requested permissions.
- The APK is copied to app cache for inspection only, never installed or executed, then the temporary copy is deleted.
- Submit a manual subscription order to the existing `POST /orders` API.
- Existing package ID remains `com.shieldnova.app`.

These checks are triage aids, not malware verdicts. A SHA-256 value is useful for matching a file against a trusted threat-intelligence source, but this app currently does not have such a feed or signature engine.


## ShieldNova 0.5.0 — TurboJet expansion

- Nova Security Score: an experimental review score based on flagged permission combinations, not a malware verdict.
- NetShield: displays Android-reported active network transport, validated-internet state, and VPN transport state. It does not inspect packets or certify network safety.
- Link Hunter is available inside TurboJet and uses local URL-pattern heuristics; it does not query a live reputation feed.
- TurboJet keeps local message-pattern analysis, app-permission review, scan history, and opt-in package install/remove event observation while the screen is active.
- This release does not yet include a signature-based malware engine, cloud threat-intelligence service, or persistent background protection.


## Scheduled review (completion branch)

- WorkManager schedules a best-effort installed-app permission review every 24 hours while Android permits background work.
- Results are stored in the existing local scan-history store. Android may defer periodic work due to battery and system scheduling policies.
- This scheduled task reviews package permission metadata only. It does not inspect app-private files, network packets, process behavior, or ransomware activity, and it is not a malware verdict.
- APK selection remains user-initiated through the Android document picker; the archive is inspected statically and never executed.


## Security integration work — completion branch

- Installed-app review now also highlights selected risky permission combinations (for example SMS plus contacts, overlay plus package installation, and camera plus microphone plus location); this remains explainable heuristic triage, not machine-learning malware classification.

- Added an online domain check through Quad9 Secure DNS-over-HTTPS. The app sends the hostname (not the full URL path or message body) to Quad9 and interprets Quad9's documented blocked-domain NXDOMAIN response. A successful DNS resolution is **not** a safety verdict; unknown, unavailable, and non-blocked responses must not be treated as proof that a site is safe.
- Added an optional shortcut to Android Private DNS settings. A user can manually select the provider-hostname mode and enter `dns.quad9.net` to apply Quad9's threat-blocking resolver at the device DNS layer. ShieldNova does not change system DNS settings without user action.
- Added opt-in notification permission flow for scan alerts. Manual and scheduled permission reviews can notify when review findings exist; findings are heuristic and may be false positives.
- Existing WorkManager review remains best-effort and may be deferred by Android. Package install/remove observation remains foreground-only; it is not a continuous VPN or packet-inspection service.
- APK inspection remains bounded static inspection (archive structure, DEX marker strings, requested permissions, SHA-256 and signer-certificate fingerprint). It does not run the APK, match a maintained malware signature database, or establish that the app is safe.
- The local analysis is deterministic heuristic triage, not a trained on-device AI model. No user messages or APK contents are uploaded for this analysis.
- ClamAV is not embedded in this Android client. Its documented/tested platforms are desktop/server operating systems, and libclamav is GPL-2.0 licensed; embedding it in a closed-source distributed Android client requires a separate licensing and architecture review. A production signature engine remains a distinct integration task.
- Quad9 provides domain-level DNS threat blocking, not full URL/path reputation, file scanning, packet inspection, or universal phishing detection. Private DNS setup is optional and must be confirmed by the device owner in Android settings.


## Consent-based cloud APK scanning — completion branch

- Added an isolated ClamAV container under `shieldnova/scanner`; the Android client does not embed the ClamAV engine.
- The APK screen offers a separate cloud-scan action only after the user selects an APK. A disclosure dialog must be confirmed before the file is uploaded.
- The Android client uploads only that selected APK over HTTPS to the existing API proxy. The original filename is replaced before forwarding.
- The proxy requires explicit-consent header, validates APK type and a 30 MiB maximum, applies a five-requests-per-minute per-IP limit, and forwards with a server-only bearer token.
- The scanner requires the same server-side token and consent header, limits concurrent scans, updates ClamAV signatures at startup and checks for updates 12 times per day (approximately every two hours), and deletes its temporary file after scanning.
- The scanner returns the detection status, engine version, SHA-256, and byte count. It does not store APKs, upload them to a third-party malware analysis marketplace, execute them, or scan installed-app private data.
- A clean verdict only means that the currently loaded ClamAV signatures did not detect the APK. It is not proof that the file is safe.
- Cloud scanning remains unavailable until the separate container is deployed, the D1 migration `0002_scan_rate_limits.sql` is applied, and the Cloudflare Worker secrets/variables `SCANNER_TOKEN` and `SCANNER_URL` are configured.
