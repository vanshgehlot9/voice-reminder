from __future__ import annotations

import base64
import hashlib
import hmac
import json
import time
from collections import defaultdict, deque
from dataclasses import dataclass
from typing import Optional

from fastapi import Depends, HTTPException, Request, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer

from app.core.config import get_settings

bearer_scheme = HTTPBearer(auto_error=False)


@dataclass(frozen=True)
class AuthenticatedUser:
    user_id: str
    email: str = ""
    role: str = "authenticated"
    is_admin: bool = False


def _b64url_decode(segment: str) -> bytes:
    padding = "=" * (-len(segment) % 4)
    return base64.urlsafe_b64decode(segment + padding)


def verify_supabase_jwt(token: str, jwt_secret: str) -> dict:
    """
    Verifies an HS256 JWT issued by Supabase Auth using stdlib HMAC-SHA256
    (zero extra binary dependency required; swap to python-jose/JWKS for RS256).
    """
    parts = token.split(".")
    if len(parts) != 3:
        raise ValueError("Malformed JWT token")

    header_b64, payload_b64, signature_b64 = parts
    header = json.loads(_b64url_decode(header_b64))
    if header.get("alg") != "HS256":
        raise ValueError("Unsupported JWT algorithm")

    signing_input = f"{header_b64}.{payload_b64}".encode("ascii")
    expected_sig = hmac.new(jwt_secret.encode("utf-8"), signing_input, hashlib.sha256).digest()
    actual_sig = _b64url_decode(signature_b64)
    if not hmac.compare_digest(expected_sig, actual_sig):
        raise ValueError("Invalid JWT signature")

    payload = json.loads(_b64url_decode(payload_b64))
    exp = payload.get("exp")
    if exp is not None and time.time() > float(exp):
        raise ValueError("JWT token has expired")
    if not payload.get("sub"):
        raise ValueError("JWT missing sub claim")
    return payload


def _verify_via_supabase_api(token: str, supabase_url: str, anon_key: str) -> dict:
    """
    Fallback verifier for ES256/RS256/rotated Supabase Auth JWTs.
    Validates the token directly with Supabase Auth `/auth/v1/user`.
    """
    import urllib.error
    import urllib.request

    url = f"{supabase_url.rstrip('/')}/auth/v1/user"
    req = urllib.request.Request(
        url,
        headers={
            "Authorization": f"Bearer {token}",
            "apikey": anon_key,
        },
    )
    try:
        with urllib.request.urlopen(req, timeout=8.0) as resp:
            if resp.status != 200:
                raise ValueError(f"Supabase rejected token ({resp.status})")
            data = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        raise ValueError(f"Supabase rejected token ({exc.code})") from exc
    if not data.get("id"):
        raise ValueError("Supabase user payload missing id")
    return {
        "sub": str(data["id"]),
        "email": str(data.get("email", "")),
        "role": str(data.get("role", "authenticated")),
    }


def get_current_user(
    credentials: Optional[HTTPAuthorizationCredentials] = Depends(bearer_scheme),
) -> AuthenticatedUser:
    settings = get_settings()
    if credentials is None or not credentials.credentials:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Missing bearer access token.",
        )

    token = credentials.credentials.strip()
    payload: Optional[dict] = None

    # 1. Fast local HS256 verification when SUPABASE_JWT_SECRET matches
    if settings.supabase_jwt_secret:
        try:
            payload = verify_supabase_jwt(token, settings.supabase_jwt_secret)
        except Exception:
            payload = None

    # 2. Secure live verification via Supabase Auth (supports ES256/RS256/rotated keys)
    if payload is None and settings.supabase_url and settings.supabase_anon_key:
        try:
            payload = _verify_via_supabase_api(
                token,
                settings.supabase_url,
                settings.supabase_anon_key,
            )
        except Exception:
            payload = None

    if payload is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired access token.",
        )

    email = str(payload.get("email", "")).lower()
    role = str(payload.get("role", "authenticated"))
    is_admin = role == "service_role" or (email and email in settings.admin_emails_set)
    return AuthenticatedUser(
        user_id=str(payload["sub"]),
        email=email,
        role=role,
        is_admin=is_admin,
    )


def require_admin(user: AuthenticatedUser = Depends(get_current_user)) -> AuthenticatedUser:
    if not user.is_admin:
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Administrator privileges required.",
        )
    return user


# Simple in-memory sliding-window rate limiter per client IP / path.
_rate_buckets: dict[str, deque[float]] = defaultdict(deque)


def check_rate_limit(request: Request) -> None:
    limit = get_settings().rate_limit_per_minute
    if limit <= 0:
        return
    ip = request.client.host if request.client else "unknown"
    key = f"{ip}:{request.url.path}"
    now = time.monotonic()
    bucket = _rate_buckets[key]
    while bucket and (now - bucket[0]) > 60.0:
        bucket.popleft()
    if len(bucket) >= limit:
        raise HTTPException(
            status_code=status.HTTP_429_TOO_MANY_REQUESTS,
            detail="Rate limit exceeded. Please try again shortly.",
        )
    bucket.append(now)
