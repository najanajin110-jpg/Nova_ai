import hashlib
import hmac
import os
import tempfile
from pathlib import Path
from threading import BoundedSemaphore

import clamd
from fastapi import FastAPI, File, Header, HTTPException, UploadFile
from fastapi.responses import JSONResponse
from starlette.concurrency import run_in_threadpool

MAX_FILE_BYTES = 30 * 1024 * 1024
UPLOAD_DIR = Path("/tmp/clamav-upload")
TOKEN = os.environ.get("SCANNER_TOKEN", "")
SCAN_SLOTS = BoundedSemaphore(2)

app = FastAPI(title="ShieldNova ClamAV Scanner", docs_url=None, redoc_url=None, openapi_url=None)


def scanner_client():
    return clamd.ClamdNetworkSocket(host="127.0.0.1", port=3310, timeout=180)


@app.get("/health")
def health():
    try:
        client = scanner_client()
        client.ping()
        version = client.version()
        if "/" not in version:
            raise RuntimeError("ClamAV signature database is not loaded")
        return {"ok": True, "engine": "ClamAV", "version": version}
    except Exception:
        return JSONResponse(
            status_code=503,
            content={"ok": False, "engine": "ClamAV", "status": "unavailable"},
        )


@app.post("/scan")
async def scan_apk(
    file: UploadFile = File(...),
    authorization: str | None = Header(default=None),
    x_scan_consent: str | None = Header(default=None),
):
    if not TOKEN or not authorization or not hmac.compare_digest(
        authorization, f"Bearer {TOKEN}"
    ):
        raise HTTPException(status_code=401, detail="Unauthorized")
    if x_scan_consent != "true":
        raise HTTPException(status_code=400, detail="Explicit scan consent is required")
    if not file.filename or Path(file.filename).suffix.lower() != ".apk":
        raise HTTPException(status_code=415, detail="Only user-selected APK files are accepted")
    if not SCAN_SLOTS.acquire(blocking=False):
        raise HTTPException(status_code=429, detail="Scanner is busy; retry later")

    temp_path: Path | None = None
    digest = hashlib.sha256()
    total = 0
    try:
        UPLOAD_DIR.mkdir(mode=0o700, parents=True, exist_ok=True)
        with tempfile.NamedTemporaryFile(
            prefix="sn-", suffix=".apk", dir=UPLOAD_DIR, delete=False
        ) as temp:
            temp_path = Path(temp.name)
            while True:
                chunk = await file.read(1024 * 1024)
                if not chunk:
                    break
                total += len(chunk)
                if total > MAX_FILE_BYTES:
                    raise HTTPException(status_code=413, detail="APK exceeds the 30 MiB limit")
                digest.update(chunk)
                temp.write(chunk)

        if total == 0:
            raise HTTPException(status_code=400, detail="Empty APK")
        try:
            client = scanner_client()
            result = await run_in_threadpool(client.scan, str(temp_path))
            version = await run_in_threadpool(client.version)
        except Exception:
            raise HTTPException(status_code=503, detail="ClamAV engine unavailable")

        sha256 = digest.hexdigest()
        if not result:
            return {
                "ok": True,
                "status": "clean",
                "engine": "ClamAV",
                "engineVersion": version,
                "sha256": sha256,
                "bytesScanned": total,
                "message": "No detection in the current ClamAV signatures. This is not a guarantee that the APK is safe.",
            }

        outcome = next(iter(result.values()))
        state, signature = outcome[0], outcome[1]
        if state == "FOUND":
            return {
                "ok": True,
                "status": "infected",
                "engine": "ClamAV",
                "engineVersion": version,
                "sha256": sha256,
                "bytesScanned": total,
                "detection": str(signature)[:160],
            }
        if state == "OK":
            return {
                "ok": True,
                "status": "clean",
                "engine": "ClamAV",
                "engineVersion": version,
                "sha256": sha256,
                "bytesScanned": total,
                "message": "No detection in the current ClamAV signatures. This is not a guarantee that the APK is safe.",
            }
        raise HTTPException(status_code=503, detail="Scanner returned an unknown result")
    finally:
        if temp_path is not None:
            try:
                temp_path.unlink(missing_ok=True)
            except OSError:
                pass
        try:
            await file.close()
        finally:
            SCAN_SLOTS.release()
