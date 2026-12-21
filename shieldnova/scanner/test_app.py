import asyncio
import io
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from fastapi import HTTPException
from starlette.datastructures import UploadFile

import app


class FakeClamAV:
    def __init__(self, result):
        self.result = result
        self.scanned_path = None

    def scan(self, path):
        self.scanned_path = path
        return {path: self.result}

    def version(self):
        return "ClamAV test engine"


class ScannerEndpointTests(unittest.IsolatedAsyncioTestCase):
    async def asyncSetUp(self):
        self.temp_dir = tempfile.TemporaryDirectory()
        self.upload_dir = Path(self.temp_dir.name)
        self.token_patch = patch.object(app, "TOKEN", "test-token-with-more-than-32-characters")
        self.token_patch.start()
        self.dir_patch = patch.object(app, "UPLOAD_DIR", self.upload_dir)
        self.dir_patch.start()

    async def asyncTearDown(self):
        self.dir_patch.stop()
        self.token_patch.stop()
        self.temp_dir.cleanup()

    async def test_requires_authentication(self):
        upload = UploadFile(filename="sample.apk", file=io.BytesIO(b"apk"))
        with self.assertRaises(HTTPException) as raised:
            await app.scan_apk(upload, "Bearer wrong", "true")
        self.assertEqual(raised.exception.status_code, 401)

    async def test_requires_explicit_consent(self):
        upload = UploadFile(filename="sample.apk", file=io.BytesIO(b"apk"))
        with self.assertRaises(HTTPException) as raised:
            await app.scan_apk(upload, "Bearer test-token-with-more-than-32-characters", "false")
        self.assertEqual(raised.exception.status_code, 400)

    async def test_rejects_non_apk(self):
        upload = UploadFile(filename="sample.zip", file=io.BytesIO(b"archive"))
        with self.assertRaises(HTTPException) as raised:
            await app.scan_apk(upload, "Bearer test-token-with-more-than-32-characters", "true")
        self.assertEqual(raised.exception.status_code, 415)

    async def test_clean_scan_deletes_temporary_file(self):
        fake = FakeClamAV(("OK", None))
        with patch.object(app, "scanner_client", return_value=fake):
            upload = UploadFile(filename="sample.apk", file=io.BytesIO(b"apk-content"))
            result = await app.scan_apk(upload, "Bearer test-token-with-more-than-32-characters", "true")
        self.assertEqual(result["status"], "clean")
        self.assertEqual(len(result["sha256"]), 64)
        self.assertFalse(Path(fake.scanned_path).exists())

    async def test_detection_is_reported_and_file_is_deleted(self):
        fake = FakeClamAV(("FOUND", "Eicar-Test-Signature"))
        with patch.object(app, "scanner_client", return_value=fake):
            upload = UploadFile(filename="sample.apk", file=io.BytesIO(b"test-content"))
            result = await app.scan_apk(upload, "Bearer test-token-with-more-than-32-characters", "true")
        self.assertEqual(result["status"], "infected")
        self.assertEqual(result["detection"], "Eicar-Test-Signature")
        self.assertFalse(Path(fake.scanned_path).exists())


if __name__ == "__main__":
    unittest.main()
