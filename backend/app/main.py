from __future__ import annotations

from contextlib import asynccontextmanager

from fastapi import Depends, FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.api.v1 import (
    auth_users,
    companions_chat_voice,
    platform,
    productivity,
    storage,
    wellbeing_notes,
)
from app.core.config import get_settings
from app.core.database import Base, engine
from app.core.exceptions import register_exception_handlers
from app.core.logging import configure_logging
from app.core.security import check_rate_limit

settings = get_settings()
configure_logging(debug=settings.debug)


@asynccontextmanager
async def lifespan(_app: FastAPI):
    # Ensure tables exist in local SQLite dev/test mode; production uses Alembic migrations.
    if settings.database_url.startswith("sqlite"):
        Base.metadata.create_all(bind=engine)
    yield


def create_app() -> FastAPI:
    app = FastAPI(
        title=settings.app_name,
        version="1.0.0",
        openapi_url=f"{settings.api_v1_prefix}/openapi.json",
        docs_url=f"{settings.api_v1_prefix}/docs",
        lifespan=lifespan,
    )

    app.add_middleware(
        CORSMiddleware,
        allow_origins=settings.cors_origins_list,
        allow_credentials=True,
        allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"],
        allow_headers=["Authorization", "Content-Type"],
    )

    register_exception_handlers(app)

    @app.api_route("/", methods=["GET", "HEAD"], tags=["Health"])
    def root() -> dict[str, str]:
        return {
            "status": "ok",
            "service": settings.app_name,
            "docs": f"{settings.api_v1_prefix}/docs",
            "health": "/health",
        }

    @app.get("/health", tags=["Health"])
    def health() -> dict[str, str]:
        return {"status": "ok", "service": settings.app_name, "env": settings.app_env}

    # Compatibility endpoint for Android command bar & voice reminder creation
    @app.post("/api/mobile/command/text", tags=["Mobile Command"])
    async def mobile_command_text(payload: dict) -> dict:
        from app.integrations.ai_providers import get_llm_provider
        from app.services.voice_parser import parse_voice_command

        transcript = str(payload.get("transcript", "")).strip()
        tz_name = str(payload.get("timezone", "Asia/Kolkata")).strip() or "Asia/Kolkata"
        if not transcript:
            return {"success": False, "error": "Transcript is empty.", "reply_text": ""}

        parsed = parse_voice_command(transcript, tz_name=tz_name)
        if parsed.intent in {"create_reminder", "create_task", "create_note"}:
            return {
                "success": True,
                "transcript": transcript,
                "intent": parsed.intent,
                "task": parsed.title,
                "scheduled_at": parsed.scheduled_at_iso,
                "reply_text": (
                    f"Got it — ready to set \"{parsed.title}\"."
                    if parsed.intent == "create_reminder"
                    else f"Got it — \"{parsed.title}\"."
                ),
                "confidence": parsed.confidence,
            }

        # General chat / question → live Gemini LLM response
        provider = get_llm_provider()
        llm_res = await provider.generate(
            "You are RHIVII, a concise, helpful personal AI companion. Reply naturally in 1-3 short sentences.",
            [{"role": "user", "content": transcript}],
        )
        return {
            "success": True,
            "transcript": transcript,
            "intent": "chat",
            "task": None,
            "scheduled_at": None,
            "reply_text": llm_res.content,
            "confidence": 1.0,
        }

    api_deps = [Depends(check_rate_limit)]
    app.include_router(auth_users.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(companions_chat_voice.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(productivity.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(wellbeing_notes.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(platform.router, prefix=settings.api_v1_prefix, dependencies=api_deps)
    app.include_router(storage.router, prefix=settings.api_v1_prefix, dependencies=api_deps)

    return app


app = create_app()
