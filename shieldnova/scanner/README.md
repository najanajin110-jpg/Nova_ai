# ShieldNova isolated APK scanner

This is a separate container service. It is not part of the Cloudflare Worker process and does not share the licensing database.

## Security behavior

- Accepts only one user-selected `.apk` file per request.
- Requires both `Authorization: Bearer <SCANNER_TOKEN>` and `X-Scan-Consent: true`.
- Rejects files larger than 30 MiB; permits at most two concurrent scans.
- ClamAV scans a temporary file. The service deletes that file in a `finally` block after the scan, including error paths.
- The API returns only the result, ClamAV engine version, SHA-256, and byte count. It does not return or persist the original filename.
- No APK is executed, installed, or quarantined. No user messages or installed-app private data are collected.
- A clean result means only that the current ClamAV signatures did not detect the file. It is not a safety guarantee.
- The service has no public CORS policy and must only be exposed over HTTPS behind the Cloudflare API proxy.

## Deploy as a container

Build from the repository root and set the service root directory to `/shieldnova/scanner`, or configure the platform to use `shieldnova/scanner/Dockerfile`.

Required secret:
- `SCANNER_TOKEN`: a unique random value of at least 32 characters. Store it as a secret in both this service and the Cloudflare Worker. Never commit it or put it in the Android app.

The container downloads ClamAV signatures at startup and then checks for updates 12 times per day (approximately every two hours). If the initial update is unavailable, health checks and scans will fail until the engine is ready; do not treat that state as clean.

Expose port `8080`. Configure a persistent volume only for `/var/lib/clamav` if desired to retain signature databases between restarts. Do not mount a volume for `/tmp/clamav-upload`.

## Cloudflare Worker configuration

Set `SCANNER_URL` to the private or HTTPS base URL of this service and add the `SCANNER_TOKEN` secret. Apply migration `0002_scan_rate_limits.sql` to the existing D1 database. The Worker limits each source IP to five scan requests per minute using a salted SHA-256 hash; raw IP addresses are not stored in D1.

## Endpoints

- `GET /health`: engine readiness and version, no secrets.
- `POST /scan`: multipart field `file`; requires the two consent/auth headers.

Do not deploy this scanner publicly without a long random token, HTTPS, resource limits, and a configured Cloudflare proxy.
