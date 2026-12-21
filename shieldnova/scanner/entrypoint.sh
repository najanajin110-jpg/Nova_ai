#!/bin/sh
set -eu

: "${SCANNER_TOKEN:?SCANNER_TOKEN must be set to a random secret of at least 32 characters}"
if [ "${#SCANNER_TOKEN}" -lt 32 ]; then
  echo "SCANNER_TOKEN must contain at least 32 characters" >&2
  exit 1
fi

mkdir -p /var/lib/clamav /run/clamav /tmp/clamav-upload
chown -R clamav:clamav /var/lib/clamav /run/clamav /tmp/clamav-upload
chmod 0700 /tmp/clamav-upload

cat > /etc/clamav/clamd.conf <<'EOF'
Foreground yes
User clamav
DatabaseDirectory /var/lib/clamav
TemporaryDirectory /tmp
TCPSocket 3310
TCPAddr 127.0.0.1
LogTime yes
StreamMaxLength 30M
MaxFileSize 30M
MaxScanSize 100M
MaxRecursion 10
MaxFiles 10000
ScanPE yes
ScanELF yes
EOF

echo "Updating ClamAV signatures before accepting scans..."
freshclam --stdout || echo "Initial signature update failed; health endpoint will report scanner availability."

clamd --config-file=/etc/clamav/clamd.conf &
CLAMD_PID=$!

python - <<'PY'
import time
import clamd
for attempt in range(90):
    try:
        client = clamd.ClamdNetworkSocket(host="127.0.0.1", port=3310, timeout=2)
        client.ping()
        print("ClamAV daemon is ready.")
        break
    except Exception:
        time.sleep(2)
else:
    raise SystemExit("ClamAV daemon did not become ready.")
PY

freshclam --daemon --checks=12 --quiet &
FRESHCLAM_PID=$!

cleanup() {
  kill "$FRESHCLAM_PID" "$CLAMD_PID" 2>/dev/null || true
}
trap cleanup EXIT INT TERM

uvicorn app:app --host 0.0.0.0 --port 8080 --no-access-log &
API_PID=$!
wait "$API_PID"
