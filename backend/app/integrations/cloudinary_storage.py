from __future__ import annotations

import logging
import time
import uuid
from dataclasses import dataclass
from typing import BinaryIO, Optional

from app.core.config import get_settings

logger = logging.getLogger(__name__)

# Allowed storage categories mapped strictly to server-controlled Cloudinary folders
# and delivery visibility (never trust user-provided folder paths or public_ids).
CATEGORY_FOLDER_MAP: dict[str, tuple[str, str]] = {
    "profile_image": ("rhivii/users/profile-images", "authenticated"),
    "companion_avatar": ("rhivii/companions/avatars", "public"),
    "voice_recording": ("rhivii/voice/recordings", "authenticated"),
    "voice_response": ("rhivii/voice/responses", "authenticated"),
    "note_attachment": ("rhivii/notes/attachments", "authenticated"),
    "nutrition_food_image": ("rhivii/nutrition/food-images", "authenticated"),
    "devotional_audio": ("rhivii/devotional/audio", "authenticated"),
    "task_attachment": ("rhivii/tasks/attachments", "authenticated"),
    "branding_logo": ("rhivii/branding/logo", "public"),
    "branding_mascot": ("rhivii/branding/mascot", "public"),
}

ALLOWED_MIME_TO_RESOURCE_TYPE: dict[str, str] = {
    # Images
    "image/jpeg": "image",
    "image/png": "image",
    "image/webp": "image",
    "image/heic": "image",
    # Audio (Cloudinary stores audio under resource_type='video')
    "audio/mp4": "video",
    "audio/m4a": "video",
    "audio/x-m4a": "video",
    "audio/mpeg": "video",
    "audio/mp3": "video",
    "audio/wav": "video",
    "audio/ogg": "video",
    "audio/webm": "video",
    # Video
    "video/mp4": "video",
    "video/webm": "video",
    # Documents
    "application/pdf": "raw",
    "text/plain": "raw",
    "text/markdown": "raw",
}

MAX_SIZE_BYTES_BY_TYPE: dict[str, int] = {
    "image": 10 * 1024 * 1024,   # 10 MB
    "video": 50 * 1024 * 1024,   # 50 MB (audio + video)
    "raw": 20 * 1024 * 1024,     # 20 MB (PDF/docs)
}


@dataclass
class CloudinaryUploadResult:
    asset_id: str
    public_id: str
    resource_type: str
    format: str
    file_size: int
    width: Optional[int]
    height: Optional[int]
    duration: Optional[float]
    secure_url: str
    access_type: str


class CloudinaryStorageService:
    def __init__(self) -> None:
        settings = get_settings()
        self.cloud_name = settings.cloudinary_cloud_name
        self.api_key = settings.cloudinary_api_key
        self.api_secret = settings.cloudinary_api_secret
        self.signed_ttl = settings.cloudinary_signed_url_ttl_seconds
        self._configured = bool(self.cloud_name and self.api_key and self.api_secret)
        if self._configured:
            import cloudinary

            cloudinary.config(
                cloud_name=self.cloud_name,
                api_key=self.api_key,
                api_secret=self.api_secret,
                secure=True,
            )

    @property
    def is_configured(self) -> bool:
        return self._configured

    def validate_category(self, category: str, is_admin: bool = False) -> tuple[str, str]:
        if category not in CATEGORY_FOLDER_MAP:
            raise ValueError(f"Invalid storage category: {category}")
        if category.startswith("branding_") or category == "companion_avatar":
            if not is_admin:
                raise PermissionError("Administrator privileges required for public shared categories.")
        return CATEGORY_FOLDER_MAP[category]

    def validate_file(self, mime_type: str, size_bytes: int) -> str:
        norm = mime_type.lower().strip()
        resource_type = ALLOWED_MIME_TO_RESOURCE_TYPE.get(norm)
        if not resource_type:
            raise ValueError(f"Unsupported MIME type: {mime_type}")
        if size_bytes <= 0:
            raise ValueError("Uploaded file is empty.")
        limit = MAX_SIZE_BYTES_BY_TYPE[resource_type]
        if size_bytes > limit:
            raise ValueError(f"File exceeds maximum size limit of {limit // (1024 * 1024)} MB for {resource_type}.")
        return resource_type

    def _build_public_id(self, category: str, user_id: str) -> str:
        folder, access_type = CATEGORY_FOLDER_MAP[category]
        owner_segment = "shared" if access_type == "public" else user_id
        return f"{folder}/{owner_segment}/{uuid.uuid4().hex}"

    def _require_configured(self) -> None:
        if not self._configured:
            raise RuntimeError(
                "Cloudinary is not configured. Set CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY, and CLOUDINARY_API_SECRET."
            )

    def upload_stream(
        self,
        file_obj: BinaryIO,
        category: str,
        user_id: str,
        mime_type: str,
        size_bytes: int,
        is_admin: bool = False,
        existing_public_id: Optional[str] = None,
    ) -> CloudinaryUploadResult:
        self._require_configured()
        _folder, access_type = self.validate_category(category, is_admin=is_admin)
        resource_type = self.validate_file(mime_type, size_bytes)
        public_id = existing_public_id or self._build_public_id(category, user_id)

        import cloudinary.uploader

        upload_opts: dict = {
            "public_id": public_id,
            "resource_type": resource_type,
            "type": "authenticated" if access_type == "authenticated" else "upload",
            "overwrite": existing_public_id is not None,
            "unique_filename": False,
            "use_filename": False,
        }
        if resource_type == "image":
            upload_opts["transformation"] = [{"quality": "auto", "fetch_format": "auto"}]

        res = cloudinary.uploader.upload(file_obj, **upload_opts)
        return CloudinaryUploadResult(
            asset_id=str(res.get("asset_id") or uuid.uuid4().hex),
            public_id=str(res["public_id"]),
            resource_type=str(res.get("resource_type", resource_type)),
            format=str(res.get("format", "")),
            file_size=int(res.get("bytes", size_bytes)),
            width=res.get("width"),
            height=res.get("height"),
            duration=res.get("duration"),
            secure_url=str(res.get("secure_url", "")),
            access_type=access_type,
        )

    def generate_upload_signature(
        self,
        category: str,
        user_id: str,
        mime_type: str,
        is_admin: bool = False,
    ) -> dict:
        self._require_configured()
        _folder, access_type = self.validate_category(category, is_admin=is_admin)
        resource_type = ALLOWED_MIME_TO_RESOURCE_TYPE.get(mime_type.lower().strip())
        if not resource_type:
            raise ValueError(f"Unsupported MIME type: {mime_type}")

        import cloudinary.utils

        timestamp = int(time.time())
        public_id = self._build_public_id(category, user_id)
        delivery_type = "authenticated" if access_type == "authenticated" else "upload"
        params_to_sign = {
            "public_id": public_id,
            "timestamp": timestamp,
            "type": delivery_type,
        }
        signature = cloudinary.utils.api_sign_request(params_to_sign, self.api_secret)
        return {
            "cloud_name": self.cloud_name,
            "api_key": self.api_key,
            "timestamp": timestamp,
            "signature": signature,
            "public_id": public_id,
            "resource_type": resource_type,
            "type": delivery_type,
            "upload_url": f"https://api.cloudinary.com/v1_1/{self.cloud_name}/{resource_type}/upload",
        }

    def generate_access_url(
        self,
        public_id: str,
        resource_type: str,
        access_type: str,
        fmt: str = "",
        expires_in_seconds: Optional[int] = None,
    ) -> tuple[str, Optional[int]]:
        self._require_configured()
        import cloudinary.utils

        if access_type == "public":
            url, _ = cloudinary.utils.cloudinary_url(
                public_id,
                resource_type=resource_type,
                type="upload",
                secure=True,
                format=fmt or None,
            )
            return url, None

        ttl = expires_in_seconds or self.signed_ttl
        expires_at = int(time.time()) + ttl
        url, _ = cloudinary.utils.cloudinary_url(
            public_id,
            resource_type=resource_type,
            type="authenticated",
            sign_url=True,
            secure=True,
            format=fmt or None,
            expires_at=expires_at,
        )
        return url, expires_at

    def delete_asset(self, public_id: str, resource_type: str, access_type: str) -> bool:
        self._require_configured()
        import cloudinary.uploader

        res = cloudinary.uploader.destroy(
            public_id,
            resource_type=resource_type,
            type="authenticated" if access_type == "authenticated" else "upload",
            invalidate=True,
        )
        return res.get("result") in {"ok", "not found"}


def get_storage_service() -> CloudinaryStorageService:
    return CloudinaryStorageService()
