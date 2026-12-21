# ShieldNova API

Cloudflare Worker for licensing and order management. APK malware scanning is proxied to a separate ClamAV container; the Worker does not execute or inspect uploaded APK bytes itself.

## APK scan route

`POST /scan/apk` accepts multipart form data with one `file` field. It requires `X-Scan-Consent: true`, accepts only `.apk` files up to 30 MiB, and applies a five-requests-per-minute per-source-IP limit. D1 stores only a salted SHA-256 hash of the source IP and the rolling window counter, not the raw IP or file contents. Hashed rate-limit rows older than 24 hours are purged during subsequent scan requests.

The Worker forwards the selected APK to the isolated scanner over HTTPS using a server-side `SCANNER_TOKEN`. It renames the forwarded multipart filename to `selected.apk`. The token is never shipped in the Android client.

### Required deployment configuration

1. Apply D1 migration `migrations/0002_scan_rate_limits.sql`.
2. Set the non-secret Worker variable `SCANNER_URL` to the HTTPS base URL of the scanner container.
3. Set the Worker secret `SCANNER_TOKEN` to the same unique random value used by the scanner container:
   `wrangler secret put SCANNER_TOKEN`
4. Deploy the scanner container separately and verify its `/health` endpoint before enabling the Worker route.

Until both scanner settings are configured, `POST /scan/apk` returns HTTP 503. It must never return a clean verdict when the scanner is unavailable.

## Privacy and limitations

- Upload occurs only after the user explicitly confirms in the Android app.
- Only the selected APK is uploaded. Installed apps, private app data, messages, and other files are not uploaded by this route.
- The scanner temporarily writes the file to a private temporary directory and deletes it after scanning. It does not retain an upload archive or a filename.
- A ClamAV clean result means no match in the currently loaded signatures; it does not certify the file as safe.
- A separate container keeps antivirus CPU and memory use away from license and order handling.
