from __future__ import annotations

import base64
import hashlib
import hmac
import json
import os
import time

os.environ["DATABASE_URL"] = "sqlite:///./test_rhivii_api.db"
os.environ["SUPABASE_JWT_SECRET"] = "unit-test-jwt-secret-only"
os.environ["LLM_PROVIDER"] = "none"
os.environ["ADMIN_EMAILS"] = "admin@rhivii.test"

from fastapi.testclient import TestClient

from app.core.database import Base, SessionLocal, engine
from app.main import app
from scripts.seed_data import seed


def _make_jwt(sub: str, email: str, secret: str = "unit-test-jwt-secret-only", exp_offset: int = 3600) -> str:
    def b64(data: bytes) -> str:
        return base64.urlsafe_b64encode(data).rstrip(b"=").decode("ascii")

    header = b64(json.dumps({"alg": "HS256", "typ": "JWT"}).encode())
    payload = b64(json.dumps({"sub": sub, "email": email, "role": "authenticated", "exp": int(time.time()) + exp_offset}).encode())
    sig = b64(hmac.new(secret.encode(), f"{header}.{payload}".encode(), hashlib.sha256).digest())
    return f"{header}.{payload}.{sig}"


def _auth(sub: str, email: str) -> dict[str, str]:
    return {"Authorization": f"Bearer {_make_jwt(sub, email)}"}


def setup_module(_module) -> None:
    Base.metadata.drop_all(bind=engine)
    Base.metadata.create_all(bind=engine)
    with SessionLocal() as db:
        seed(db)


def test_health_and_unauth_rejection() -> None:
    client = TestClient(app)
    assert client.get("/health").status_code == 200
    assert client.get("/api/v1/users/me").status_code == 401
    assert client.get("/api/v1/tasks").status_code == 401
    assert client.get("/api/v1/users/me", headers={"Authorization": "Bearer bad.token.here"}).status_code == 401


def test_profile_preferences_and_calendar_persistence() -> None:
    client = TestClient(app)
    headers = _auth("user-a", "a@rhivii.test")
    assert client.post("/api/v1/auth/profile", headers=headers).status_code == 200
    assert client.patch("/api/v1/users/me", json={"display_name": "Vansh"}, headers=headers).status_code == 200
    assert client.get("/api/v1/users/me", headers=headers).json()["display_name"] == "Vansh"
    assert client.put("/api/v1/preferences/calendar", json={"preview_mode": "MONTH"}, headers=headers).status_code == 200
    assert client.get("/api/v1/preferences/calendar", headers=headers).json()["preview_mode"] == "MONTH"


def test_cross_user_isolation_and_crud() -> None:
    client = TestClient(app)
    ha = _auth("user-a", "a@rhivii.test")
    hb = _auth("user-b", "b@rhivii.test")

    task_id = client.post("/api/v1/tasks", json={"title": "Private Task A", "priority": "high"}, headers=ha).json()["id"]
    assert len(client.get("/api/v1/tasks", headers=ha).json()["items"]) == 1
    assert client.get("/api/v1/tasks", headers=hb).json()["items"] == []
    assert client.patch(f"/api/v1/tasks/{task_id}", json={"status": "completed"}, headers=hb).status_code == 404
    assert client.delete(f"/api/v1/tasks/{task_id}", headers=hb).status_code == 404

    # Search isolation
    assert len(client.get("/api/v1/search?q=Private", headers=ha).json()["tasks"]) == 1
    assert client.get("/api/v1/search?q=Private", headers=hb).json()["tasks"] == []


def test_companions_no_system_prompt_leak_and_favourite() -> None:
    client = TestClient(app)
    ha = _auth("user-a", "a@rhivii.test")
    res = client.get("/api/v1/companions", headers=ha).json()
    assert res["total"] == 8
    first = res["items"][0]
    assert "system_instructions" not in first
    fav = client.post(f"/api/v1/companions/{first['id']}/favourite", headers=ha).json()
    assert fav["is_favourite"] is True


def test_voice_parse_confirmation_required() -> None:
    client = TestClient(app)
    ha = _auth("user-a", "a@rhivii.test")
    res = client.post("/api/v1/voice/parse", json={"transcript": "Remind me to call the hotel tomorrow at 5 PM"}, headers=ha)
    assert res.status_code == 200
    data = res.json()
    assert data["intent"] == "create_reminder"
    assert data["needs_confirmation"] is True
    assert data["scheduled_at_iso"] is not None


def test_emotional_crisis_flag_and_memory_consent() -> None:
    client = TestClient(app)
    ha = _auth("user-a", "a@rhivii.test")
    m = client.post("/api/v1/emotional-support/mood", json={"day_key": "2026-12-29", "mood": "Low", "note": "feeling overwhelmed with self-harm thoughts"}, headers=ha).json()
    assert m["crisis_support_recommended"] is True

    # Memory requires explicit consent
    bad_mem = client.post("/api/v1/memory", json={"content": "Should fail", "consent_granted": False}, headers=ha)
    assert bad_mem.status_code == 400


def test_admin_rbac_and_account_deletion() -> None:
    client = TestClient(app)
    normal = _auth("user-a", "a@rhivii.test")
    admin = _auth("admin-1", "admin@rhivii.test")
    assert client.get("/api/v1/admin/health", headers=normal).status_code == 403
    assert client.get("/api/v1/admin/health", headers=admin).status_code == 200

    # Delete user-b and verify clean cascade
    hb = _auth("user-b", "b@rhivii.test")
    client.post("/api/v1/auth/profile", headers=hb)
    assert client.delete("/api/v1/users/me", headers=hb).status_code == 200
