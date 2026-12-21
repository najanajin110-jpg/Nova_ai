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
