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
