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

## Free-host deployment target: Altare Always Free

The selected free tier currently advertises one always-on server with a shared pool of 4 GiB RAM, 125% CPU, and 15 GiB disk, with no trial expiry or payment details. It has no uptime SLA, and its resource limits or availability can change. Keep the scanner's use modest and never treat an unavailable service as a clean scan.

Altare's terms require a parent or guardian's permission for anyone under 18. A parent or guardian must review and approve the account and service setup before it is used.

### Publish the image

The repository workflow `.github/workflows/scanner-publish.yml` builds the scanner for `linux/amd64` and publishes a private GitHub Container Registry image after changes to `shieldnova/scanner/**` on `shieldnova-completion` (or a manual workflow run):

`ghcr.io/najanajin110-jpg/shieldnova-clamav:latest`

Wait for the **Publish ShieldNova scanner image** workflow to succeed. The package is private; do not make it public just to avoid registry authentication. In GitHub, create a narrowly scoped package-read token for the adult-managed deployment, and enter the GitHub username and that token in Altare's private-registry settings. Never paste registry tokens into chat, source files, or app logs.

### Create the Docker App

In Altare Console, create a Docker App using the image above and the private-registry credentials. Configure:

- Port: `8080` (HTTPS is provided by the platform).
- Memory: the full `4096 MiB` free pool for this one app.
- CPU: up to the included `125%`.
- Disk: leave room for the image and ClamAV signature database within the included `15 GiB`.
- Environment variable: `SCANNER_TOKEN`, a unique random secret of at least 32 characters.

Do not create a paid instance, enable a paid upgrade, or add billing details. If the console does not offer the stated free resources, stop rather than selecting a paid size. Keep `/tmp/clamav-upload` ephemeral; do not persist uploaded APKs.

After creation, wait for the initial ClamAV signature download to finish and confirm `GET /health` returns HTTP 200 with an engine version. The platform's HTTPS app URL becomes `SCANNER_URL` in the Cloudflare Worker.

### Connect Cloudflare

Set the Worker variable `SCANNER_URL` to the app's HTTPS base URL and set the Worker secret `SCANNER_TOKEN` to the exact same secret configured on the scanner. Apply D1 migration `migrations/0002_scan_rate_limits.sql` if it has not already been applied. Only then should `POST /scan/apk` be expected to work.

Never send the secret to anyone or commit it. The scanner must return unavailable until ClamAV signatures are loaded; a failed health check is not a clean verdict.

## Current release status

- The private image publishing workflow has completed successfully for commit `11562173b8315b3e2ca1a33bcce9b907731e9701`.
- Image reference: `ghcr.io/najanajin110-jpg/shieldnova-clamav:latest` (linux/amd64).
- The Scanner service checks workflow passed: Python unit tests, Worker TypeScript type-check and Docker build.
- The production D1 database already contains `scan_rate_limits` and its `idx_scan_rate_limits_window` index; this was verified directly.
- The remaining external step is creating the Docker App in the Altare Console and supplying its HTTPS URL and the same locally generated `SCANNER_TOKEN` to the Worker. No scanner host has been provisioned and no live APK scan has been performed yet.

For the private GHCR image, use a GitHub token with only `read:packages` permission in Altare's private-registry login. Keep that token only in Altare's encrypted registry settings; never add it to this repository or the Android app. Do not change the package visibility to public as a shortcut.
