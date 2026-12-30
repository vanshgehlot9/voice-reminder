from __future__ import annotations

import base64
import hashlib
import hmac
import io
import json
import os
import time

os.environ["DATABASE_URL"] = "sqlite:///./test_rhivii_storage.db"
os.environ["SUPABASE_JWT_SECRET"] = "storage-test-jwt-secret"
os.environ["CLOUDINARY_CLOUD_NAME"] = "demo-cloud"
os.environ["CLOUDINARY_API_KEY"] = "123456"
os.environ["CLOUDINARY_API_SECRET"] = "test-secret"

from fastapi.testclient import TestClient

from app.core.config import get_settings
from app.core.database import Base, engine
from app.integrations.cloudinary_storage import CloudinaryStorageService, CloudinaryUploadResult, get_storage_service
from app.main import app


def _make_jwt(sub: str, email: str, role: str = "authenticated") -> str:
    def b64(data: bytes) -> str:
        return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")

    secret = get_settings().supabase_jwt_secret.encode()
    h = b64(json.dumps({"alg": "HS256", "typ": "JWT"}).encode())
    p = b64(json.dumps({"sub": sub, "email": email, "role": role, "exp": int(time.time()) + 3600}).encode())
    s = b64(hmac.new(secret, f"{h}.{p}".encode(), hashlib.sha256).digest())
    return f"{h}.{p}.{s}"


class _FakeStorage(CloudinaryStorageService):
    def __init__(self) -> None:
        self.cloud_name = "demo-cloud"
        self.api_key = "123456"
        self.api_secret = "test-secret"
        self.signed_ttl = 900
        self._configured = True
        self.deleted: list[str] = []

    def upload_stream(self, file_obj, category, user_id, mime_type, size_bytes, is_admin=False, existing_public_id=None):
        _folder, access = self.validate_category(category, is_admin=is_admin)
        rtype = self.validate_file(mime_type, size_bytes)
        pid = existing_public_id or self._build_public_id(category, user_id)
        return CloudinaryUploadResult(
            asset_id=f"aid_{abs(hash(pid)) % 100000}",
            public_id=pid,
            resource_type=rtype,
            format="png" if rtype == "image" else "m4a",
            file_size=size_bytes,
            width=100 if rtype == "image" else None,
            height=100 if rtype == "image" else None,
            duration=12.5 if rtype == "video" else None,
            secure_url=f"https://res.cloudinary.com/demo-cloud/{rtype}/authenticated/{pid}",
            access_type=access,
        )

    def generate_access_url(self, public_id, resource_type, access_type, fmt="", expires_in_seconds=None):
        exp = int(time.time()) + (expires_in_seconds or 900) if access_type == "authenticated" else None
        return f"https://res.cloudinary.com/demo-cloud/{resource_type}/{access_type}/{public_id}?exp={exp}", exp

    def delete_asset(self, public_id, resource_type, access_type):
        self.deleted.append(public_id)
        return True


def setup_module(_module) -> None:
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)


def test_storage_upload_isolation_replace_delete_and_validation() -> None:
    fake = _FakeStorage()
    app.dependency_overrides[get_storage_service] = lambda: fake
    try:
        client = TestClient(app)
        ha = {"Authorization": f"Bearer {_make_jwt('u1', 'u1@test.com')}"}
        hb = {"Authorization": f"Bearer {_make_jwt('u2', 'u2@test.com')}"}

        # Reject unauthenticated upload
        assert client.post("/api/v1/storage/upload", data={"category": "profile_image"}, files={"file": ("a.png", b"img", "image/png")}).status_code == 401

        # Reject invalid MIME type
        assert client.post("/api/v1/storage/upload", data={"category": "profile_image"}, files={"file": ("bad.exe", b"MZ", "application/x-msdownload")}, headers=ha).status_code == 400

        # Reject non-admin upload to public shared branding category
        assert client.post("/api/v1/storage/upload", data={"category": "branding_logo"}, files={"file": ("l.png", b"img", "image/png")}, headers=ha).status_code == 403

        # Valid upload for u1
        res = client.post("/api/v1/storage/upload", data={"category": "profile_image"}, files={"file": ("avatar.png", b"123456", "image/png")}, headers=ha)
        assert res.status_code == 201
        asset_id = res.json()["asset_id"]
        assert res.json()["access_type"] == "authenticated"
        assert res.json()["expires_at"] is not None

        # Cross-user access blocked
        assert client.get(f"/api/v1/storage/assets/{asset_id}", headers=hb).status_code == 404
        assert client.get(f"/api/v1/storage/assets/{asset_id}/url", headers=hb).status_code == 404
        assert client.delete(f"/api/v1/storage/assets/{asset_id}", headers=hb).status_code == 404

        # Replace & usage
        rep = client.patch(f"/api/v1/storage/assets/{asset_id}", files={"file": ("avatar2.png", b"1234567890", "image/png")}, headers=ha)
        assert rep.status_code == 200
        assert rep.json()["file_size"] == 10
        assert client.get("/api/v1/storage/usage", headers=ha).json()["total_bytes"] == 10

        # Delete cleans up Cloudinary + DB
        assert client.delete(f"/api/v1/storage/assets/{asset_id}", headers=ha).status_code == 200
        assert len(fake.deleted) == 1
        assert client.get(f"/api/v1/storage/assets/{asset_id}", headers=ha).status_code == 404
    finally:
        app.dependency_overrides.clear()
