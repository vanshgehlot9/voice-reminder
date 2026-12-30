from __future__ import annotations

from functools import lru_cache
from typing import List

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        extra="ignore",
        case_sensitive=False,
    )

    # App
    app_name: str = "RHIVII API"
    app_env: str = "development"
    debug: bool = False
    api_v1_prefix: str = "/api/v1"
    allowed_origins: str = "http://localhost:3000,http://localhost:8080"
    max_upload_mb: int = 15

    # Database (Supabase PostgreSQL in prod, SQLite allowed for local tests)
    database_url: str = "sqlite:///./rhivii_dev.db"

    # Supabase
    supabase_url: str = ""
    supabase_anon_key: str = ""
    supabase_service_role_key: str = ""
    supabase_jwt_secret: str = ""
    supabase_storage_bucket_audio: str = "voice-notes"
    supabase_storage_bucket_avatars: str = "avatars"

    # Cloudinary Media & File Storage (backend-only — NEVER expose secret to Android!)
    cloudinary_cloud_name: str = ""
    cloudinary_api_key: str = ""
    cloudinary_api_secret: str = ""
    cloudinary_url: str = ""
    cloudinary_signed_url_ttl_seconds: int = 900

    # Redis & Celery
    redis_url: str = "redis://localhost:6379/0"
    celery_broker_url: str = "redis://localhost:6379/1"
    celery_result_backend: str = "redis://localhost:6379/2"

    # Firebase Cloud Messaging
    fcm_credentials_json_path: str = ""

    # AI Providers (strictly env-driven, never hardcoded)
    llm_provider: str = "gemini"  # gemini | groq | openai | none
    llm_api_key: str = ""
    llm_model: str = "gemini-3.1-flash-lite"
    gemini_api_key: str = ""
    gemini_model: str = "gemini-3.1-flash-lite"
    stt_provider: str = "gemini"  # gemini | groq | openai | none
    stt_api_key: str = ""
    tts_provider: str = "edge"  # edge | openai | none

    # Rate Limiting
    rate_limit_per_minute: int = 120

    # Admin RBAC
    admin_emails: str = ""

    @property
    def cors_origins_list(self) -> List[str]:
        return [o.strip() for o in self.allowed_origins.split(",") if o.strip()]

    @property
    def admin_emails_set(self) -> set[str]:
        return {e.strip().lower() for e in self.admin_emails.split(",") if e.strip()}


@lru_cache
def get_settings() -> Settings:
    return Settings()
